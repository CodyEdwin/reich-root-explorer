# STATE — current truth

Last updated: **2026-12-14 03:15 UTC**
Status: **PAUSED FOR FILESYSTEM MIGRATION — scaffold + backend only, not yet buildable**

This file describes what actually exists. History lives in `LEDGER.md`; the
user-facing summary lives in `CHANGELOG.md`; instructions for the paused
migration live in `MIGRATION.md`.

## One-line summary

Java-only Android root file manager for a rooted moto g play 2026. Single
visible pane, swipe between two independent panes (X-plore single-pane mode),
with expandable Tree mode + classic Files mode, root browsing via a persistent
KernelSU `su` shell, modular packages, and a custom dark design system.

## Repository

| Item | Value |
| --- | --- |
| Local path | `/root/Projects/reich-root-explorer` |
| Package | `com.reich.rootexplorer` |
| App name | Reich Root Explorer |
| Version | `0.1.0` (versionCode 1), **not released** |
| Git | local WIP commit only; remote **not created yet** |
| Planned remote | `github.com/CodyEdwin/reich-root-explorer` |
| License | MIT |

## What is done

### Build scaffold

- Gradle 8.13 wrapper, AGP 8.6.1, Java 17 source/target.
- `compileSdk 34`, `targetSdk 34`, `minSdk 26`, `arm64-v8a`.
- Dependencies: AppCompat 1.6.1, RecyclerView 1.3.2, SwipeRefreshLayout 1.1.0,
  ViewPager 1.0.0, core 1.12.0, annotation 1.7.1, JUnit 4.13.2.
- `scripts/setup-env.sh`, `build.sh`, `install.sh`, `note.sh`,
  `package-migration.sh`.
- `local.properties` is gitignored; no SDK path is committed.

### Design system (resources)

- `colors.xml`: dark graphite surfaces, Reich gold accent, semantic colors,
  file-type tints.
- `themes.xml` + `values-v31/themes.xml`: AppCompat NoActionBar dark theme,
  dialog theme, Android 12 splash, typography styles, widget styles.
- 24 shape/ripple drawables (cards, pills, tabs, selection, input, icon tiles,
  dialog, top/bottom bars, logo square).
- 51 vector icons, adaptive launcher icon, monochrome themed icon, splash mark,
  notification icon.
- Strings/dimens cover the planned UI.
- `file_paths.xml` (cache-only FileProvider) and `shortcuts.xml`
  (Internal storage / Root).
- **No `layout/` files yet.** That is intentional at this pause point.

### Java backend (24 files, ~3,100 lines)

- `util/Paths`: lexical POSIX path normalise/join/parent/ancestor/validation.
- `util/ShellQuote`: safe single-quote escaping + find-glob escaping.
- `util/Humanize`: sizes, dates, relative times, modes/octal, setuid bits.
- `util/NaturalOrder`: file2 < file10.
- `util/MimeTypes`: extension→MIME/kind routing.
- `util/Async`: IO pool + main-thread callbacks.
- `fs/FileEntry`, `fs/FileKind`: immutable entry + icon/viewer categories.
- `fs/LsParser`: parses Android toybox `ls -la`, spaces in names, symlinks,
  ISO dates, mode→octal, ACL suffix.
- `fs/StatParser`: parses `stat -c '%A|%s|%Y|%a|%U|%G|%C|%F|%n'`.
- `fs/FileSystem` + `JavaFileSystem`: `android.system.Os.lstat`, real modes,
  owners, symlink targets, SELinux xattr, passwd/group name mapping.
- `fs/RootShell`: one persistent `su` shell, marker-delimited protocol,
  queue-based reader thread, timeouts, root-manager detection, state listeners.
- `fs/RootCommand`: cancellable one-shot `su -c` processes, byte streaming
  in/out, streaming reads/writes for root-only files.
- `fs/RootFileSystem`: root `ls`/`stat`/`readlink`/`test`, batch symlink-dir
  resolution with `find -L`.
- `fs/FileRepository`: root/Java selection, 2.5 s listing cache, fallback,
  read/write bytes, `du -sk` size calculation, StatFs free/total space.
- `fs/ListingCache`: TTL + parent invalidation.
- `fs/Mounts`, `fs/MountPoint`: `/proc/mounts` parsing/unescaping.
- `model/PaneState`: persisted path/mode/sort/ascending/folders/expanded.
- `model/Settings`: SharedPreferences wrapper.
- `model/SortMode`: name/size/date/type, direction, folders-first.
- `model/ClipboardStore`: cross-pane copy/move clipboard.

### Manifest

Declares permissions, activities, dataSync `OperationService`, cache-only
FileProvider, shortcuts and package queries. Classes referenced but **not yet
written**:

- `ReichApp`
- `MainActivity`
- `search.SearchActivity`
- `viewer.TextViewerActivity`
- `viewer.ImageViewerActivity`
- `settings.SettingsActivity`
- `ops.OperationService`

## What does NOT work yet

- **No APK can be built**: manifest/classes/resources are incomplete.
- No Activities, layouts, adapters, pager, tree UI, bottom bar, dialogs,
  viewers, search, settings or operation service.
- RootShell / RootFileSystem / parsers have **not been compiled or device-tested**
  yet. Expect small compile fixes on first build.
- No unit tests have been written (only the dependency is declared).
- No GitHub repo, release APK, screenshots or README feature screenshots.

## Locked product decisions

- Single visible pane; two panes are switched by horizontal swipe and by the
  two compact pane tabs. Each pane keeps its own path/mode/sort/history/selection.
- Default pane 1: `/storage/emulated/0`, Tree mode.
- Default pane 2: `/`, Tree mode.
- Tree mode: lazy expandable folders with indentation/branch lines; tapping a
  folder expands and focuses it; file tap opens.
- Files mode: classic single-folder list with breadcrumbs.
- Shared clipboard: select in pane A, swipe to pane B, Paste.
- Root-only file previews stream through `su cat` into app-owned cache or
  directly into the viewer; never through FileProvider from `/`.
- No Material Components; custom dark UI. Accent gold `#E8B15C`.
- All destructive operations use a foreground `dataSync` service with a cancel
  notification; operations use one-shot `su -c` processes so they can be killed.

## Environment at pause time

| Item | Value |
| --- | --- |
| Device | moto g play - 2026 |
| Android | 16 / SDK 36 / arm64-v8a |
| Display | 720×1604, density override 220 (~523×1166 dp) |
| Root | KernelSU, `su` → uid 0 |
| adb | `127.0.0.1:5555`, device connected |
| JDK | 21 (default `java` is 25; use `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64`) |
| SDK | `/root/android-sdk`, platform android-34, build-tools 35.0.1 |
| aapt2 | `/root/android-sdk/build-tools/35.0.1/aapt2` (arm64) |
| Free disk | ~4.4 GB on the dev filesystem |

## Exact next steps (resume here)

1. Read `AGENTS.md`, `MIGRATION.md`, `docs/ARCHITECTURE.md`.
2. Run `scripts/setup-env.sh --write`, then create the missing Activities and
   layouts in this order:
   a. `ReichApp`, minimal `MainActivity` + `activity_main.xml` (compile checkpoint).
   b. `PaneTabStrip`, `BreadcrumbBar`, `BrowserPane`, `item_file.xml`,
      `FileListAdapter` — get Files mode browsing shared storage working.
   c. `TreeAdapter`, `item_tree.xml`, tree indent view — lazy Tree mode.
   d. `ViewPager` wiring + swipe/tab sync + per-pane state persistence.
   e. Selection/context bottom bar, new folder/file, rename, delete, copy/move,
      clipboard paste.
   f. Properties/permissions/sort/quick-jump/storage/bookmark/about dialogs.
   g. `OpenHelper`, text viewer/editor, zoomable image viewer, APK install/share.
   h. Recursive `SearchActivity`.
   i. `OperationService`/`OperationManager` with foreground notification/cancel.
   j. `SettingsActivity`, hidden-files toggle, cache clear/reset panes.
   k. Unit tests for `LsParser`, `StatParser`, `Humanize`, `ShellQuote`,
      `NaturalOrder`, `Mounts`.
3. Build with `scripts/build.sh`; fix compile errors.
4. Install with `scripts/install.sh`; grant KernelSU root on first prompt; test:
   `/`, `/data`, `/system`, `/storage/emulated/0`, symlinks, empty/denied
   folders, copy/move/delete/rename/chmod, text edit, image view, APK install,
   tar.gz, search, rotation, process death/restore, both panes and swipe.
5. Take screenshots to `docs/images/`, update README/CHANGELOG/STATE/LEDGER.
6. Create `CodyEdwin/reich-root-explorer` with `gh repo create` and push.

## Risks / known pitfalls

- `RootShell` protocol not compiled yet; verify marker handling and no deadlock
  on a failed KernelSU prompt. The first root check may wait up to 45 s.
- `stat -c` `%C`/`%F` support varies by toybox version; fallback to `ls -ld` is
  implemented but untested.
- Toybox `find -L` prints "loop detected" for recursive links; stderr is
  redirected, but the directory-link resolution should be checked on `/dev`.
- `ls`-line parsing cannot represent filenames containing newlines; document
  rather than pretending otherwise.
- Android 16 may enforce edge-to-edge/foreground-service rules differently from
  the targetSdk 34 assumptions. Test notifications and FGS on the device.
- On-device Gradle builds need the arm64 aapt2 override; do not commit the path.
- Root operations on `/data` can break Android if misused. Never add remount or
  partition operations casually.
