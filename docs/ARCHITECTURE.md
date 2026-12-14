# Architecture

This document explains how the code is split and the non-obvious decisions
behind the root backend. The app is intentionally not a set of Gradle modules:
it is a single Android module with deep Java packages so on-device builds stay
fast.

## Layers

```
MainActivity / Activities
        │  (UI + navigation + selection)
        ▼
BrowserPane / adapters / dialogs
        │  (per-pane state, tree flattening)
        ▼
FileRepository  ── ListingCache
        │
        ├── RootFileSystem ── RootShell (persistent su, queries)
        │                  └─ RootCommand (one-shot su, operations/streams)
        └── JavaFileSystem (android.system.Os, MANAGE_EXTERNAL_STORAGE)
```

- `util` and `model` have no UI dependencies.
- `fs` has no Activity dependencies; it can be unit-tested except RootShell.
- UI classes never build shell commands; only `fs` does, and every argument is
  quoted with `ShellQuote`.

## Pane model

The user asked for X-plore's **single-pane** behaviour: one list visible at a
time, but two independent pane states that you swipe between.

Each `BrowserPane` owns:

- `path` (current folder / tree root focus),
- `mode` (`TREE` or `FILES`),
- `SortMode`, ascending, folders-first,
- list/tree adapter data and scroll position,
- selection `Set<path>`,
- history stack for the nav buttons.

A `ViewPager` (androidx) hosts the two pane views; the pane tab strip and
`onPageSelected` stay in sync. `ClipboardStore` is global so copy in pane 1 and
paste in pane 2 works.

### Tree mode

Tree mode is lazy. A node stores a `FileEntry`, depth, parent, children and
`expanded/loading` flags. Flattening produces a list of visible rows with:

- `depth` (indent),
- `ancestorContinues[]` (which vertical branch lines run through this row),
- `isLast` (draw an elbow instead of a T).

`TreeIndentView` draws the lines with a 1 dp paint. Expanding a folder:

1. sets `loading` and asks `FileRepository.list(path)`,
2. filters hidden names according to settings,
3. sorts folders/files with `SortMode`,
4. inserts the visible rows and updates the pane's focused path.

Folders are expanded by tapping the row; files open the viewer. Long-press
starts multi-selection in both modes.

## Root shell protocol

`RootShell` starts one `su` process and keeps it open:

```
su
  ├─ writer:  ( <command> ) 2>&1
  │           printf '\n__reich_<token>__:%d\n' $?
  └─ reader thread → BlockingQueue<String>
```

The caller reads lines until the random marker line, then parses the exit code.
A reader thread is required: if stdout is read inline while stderr fills, the
pipe can block. Commands are serialized because there is one shell.

Why not `su -c` for everything?

- 30–150 ms launch cost per command makes tree browsing sluggish.
- Some root managers show a prompt per new process.
- A persistent shell keeps KernelSU's grant alive while the app is open.

Operations that can be long or need cancellation use `RootCommand`, which
starts a separate `su -c` process and exposes `cancel()` (destroy process).
Listings and stats never block behind a large copy.

Startup states: `UNKNOWN → STARTING → ROOT | DENIED | NO_SU | ERROR`. A denied
prompt is sticky; only the explicit **Retry/Grant** action calls
`RootShell.retry()`. Background listings must never pop a root prompt.

## Listing strategy

`ls -la` is used instead of per-file `stat`:

```
drwxrws--- 2 u0_a446 media_rw 3452 2026-12-10 17:34 AirLink
lrwxrwxrwx 1 root    root      21 2026-12-13 22:00 link -> /data/stuff
```

- Split limit 8 keeps names with spaces intact.
- Filenames containing newlines are not representable; they are skipped rather
  than shown with a wrong path.
- Toybox emits ISO timestamps, so parsing is stable across locales (LC_ALL=C).
- If any symlink is present, one `find -L ... -type d` call marks links that
  point at directories, so the tree can expand `/sdcard` etc. without a `stat`
  per row.
- `stat` supplies properties (mode/owner/group/SELinux/size); if an older
  toybox lacks a format specifier, `ls -ld` is the fallback.

The Java backend uses `android.system.Os.lstat` for real modes/owners and
`Os.getxattr(path, "security.selinux")` for context. It needs All files access
for shared storage; root-only paths fail with EACCES and are retried via su when
root is already granted.

## File operations

- Copy/move/delete/mkdir/rename/chmod/`du`/tar run through one-shot `su -c`
  processes, or Java streams when no root is needed.
- Names are validated (`/`, `.`, `..`, NUL) before use.
- Destructive operations confirm first (setting can disable confirmation).
- Long operations run in `OperationService` (foreground, `dataSync`) with a
  cancel action that destroys the process. The activity shows a progress dialog
  and refreshes both panes when finished.
- Move clears the clipboard after a successful paste; copy keeps it.

## Viewers / sharing

- Text: up to 2 MB, monospace read-only by default, explicit Edit toggle, save
  through `RootCommand.writeBytes` (so root-only files are editable).
- Images: streamed from root into memory, decoded with sampling to screen size,
  custom pinch/pan/double-tap view.
- Other files: materialise into `cache/shared/<hash>/<name>` (app-owned) and
  share via the cache-only FileProvider. A root-only file is never exposed by
  URI directly.
- APK: materialise, then `ACTION_VIEW` with the package-archive MIME type;
  `REQUEST_INSTALL_PACKAGES` is declared.

## Search

Root search runs `find <path> -iname <quoted-pattern>` and a shell loop marks
directories (`[ -d "$f" ]`) so result rows know whether tapping navigates or
opens. It is capped at 1,000 results and is cancellable. Non-root search walks
`File.listFiles()` on the IO pool with the same cap.

The user query is never interpolated raw: `ShellQuote.escapeGlob` escapes glob
metacharacters, then the whole pattern is single-quoted.

## UI design system

- No Material Components: AppCompat + RecyclerView + custom XML shapes/vectors.
- Palette: `#0B0E13` background, `#10151D` surface, `#E8B15C` Reich gold,
  semantic green/red/blue, per-type icon tints.
- Typography: system sans-serif; overline labels use letterSpacing 0.14.
- Icons: 24 dp white vectors tinted at bind time, so one asset serves every
  color state.
- Layout plan: top brand bar + root pill + search/overflow, pane tab strip,
  breadcrumb/nav row, content, contextual bottom bar, status footer.
- Edge cases: landscape, 523 dp width, large font, keyboard open, empty and
  permission-denied folders.

## Testing plan

Unit tests (pure Java):

- `LsParser`: spaces, symlink arrow, ACL suffix, ISO date, hidden files.
- `StatParser`: modes, octal, type bits, `|` in names.
- `Humanize`: byte boundaries, octal/setuid, relative dates.
- `ShellQuote`: quotes, embedded `'`, glob escaping.
- `NaturalOrder`: file2/file10, leading zeros, case ties.
- `Mounts`: duplicate paths, octal escapes, filtering.

Device smoke tests:

1. root prompt + state pill; deny then retry.
2. `/`, `/data`, `/system`, `/storage/emulated/0`; symlink dirs.
3. tree expand/collapse, sort, hidden toggle, refresh.
4. copy/move/delete/rename/chmod with root and without.
5. text edit, image zoom, APK install, share.
6. tar.gz compress/extract, search, cancel long op.
7. rotation, process death, both panes restore.
8. swipe vs vertical scroll gesture conflict.
