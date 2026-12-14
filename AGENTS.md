# AGENTS.md — Reich Root Explorer

Read this file, then `STATE.md` and `MIGRATION.md`, before changing anything.
`LEDGER.md` is append-only history; `CHANGELOG.md` is user-facing changes.

## What this repo is

`reich-root-explorer` is a **Java-only Android root file manager** in the spirit
of **X-plore File Manager**. The requested UX is:

- **single visible pane** (not two panes side by side),
- **swipe left/right to switch between pane 1 and pane 2**, exactly like
  X-plore's one-pane mode,
- **Tree mode** with expandable folders and branch lines, plus a classic
  **Files mode** list per pane,
- root browsing through `su` (KernelSU on the target device), with a
  non-root fallback for shared storage,
- extremely modular Java packages, meaningful comments, and a professional
  dark UI.

No Kotlin. No Material Components dependency; the design system is made of
plain XML shapes/vectors and AppCompat/RecyclerView widgets.

## Current state (snapshot 2026-12-14)

This is a **scaffold + backend**, not yet a runnable APK. The Gradle project,
design system, manifest and the entire `fs`/`util`/`model` backend are written.
The Activities, layouts, adapters, dialogs, viewers, search, settings and the
operation service are still to be implemented. The manifest references classes
that do not exist yet, so `assembleDebug` will fail until those are added.
See `STATE.md` for the exact checklist.

## Build and run

```sh
scripts/setup-env.sh --write     # detects SDK/JDK/aapt2, writes local.properties
scripts/build.sh                 # debug APK
scripts/install.sh               # adb install -r -d + launch
```

- Gradle wrapper: 8.13. AGP: 8.6.1. Java 17 source/target; JDK 17 or 21.
- compileSdk 34, targetSdk 34, minSdk 26, arm64-v8a.
- `local.properties` is gitignored and must not be committed.
- On arm64 hosts, the SDK's arm64 `aapt2` is required. `scripts/build.sh`
  passes `-Pandroid.aapt2FromMavenOverride=...`; never hardcode the path in
  `gradle.properties`.
- Debug signing uses the standard `~/.android/debug.keystore`. Release signing
  reads an optional gitignored `keystore.properties` (see `app/build.gradle`).

## Target device

- Motorola moto g play 2026, Android 16 (SDK 36), arm64-v8a.
- 720×1604 px, density override 220 dpi (~523×1166 dp).
- Rooted with **KernelSU**; `su` is available at `/system/bin/su`.
- adb: `adb connect 127.0.0.1:5555` (already connected in the dev chroot).
- The app is `com.reich.rootexplorer`; debug APK path:
  `app/build/outputs/apk/debug/app-debug.apk`.

## Hard rules

1. **Java only.** Do not add Kotlin sources or Kotlin plugins.
2. **One visible pane.** Do not turn the layout back into a permanent
   side-by-side dual pane. Use a pager/swipe container and preserve each pane's
   path, mode, selection and sort state independently.
3. **Tree mode is a first-class mode**, not a drawer. It must expand lazily and
   draw connector lines.
4. **Shell safety:** every user-controlled path/name/search term must go through
   `ShellQuote`. Never concatenate raw input into su commands.
5. **Never trigger silent root prompts** from background listing calls. Only
   explicit user actions (`Grant root` / `Retry`, a root-only operation) may
   call `RootShell.retry()`.
6. Root-only files must be streamed into app-owned cache before being shared
   with other apps. `FileProvider` must not expose `/`, `/data`, `/system`.
7. Do not commit keystores, `keystore.properties`, tokens, or `local.properties`.
8. Keep `CHANGELOG.md` current and append to `LEDGER.md` with
   `scripts/note.sh "message"`. Update `STATE.md` in place when the truth
   changes.

## Architecture in one screen

```
com.reich.rootexplorer
├── ReichApp                  Application; owns Settings + FileRepository
├── MainActivity              top bar, pane tabs, swipe pager, bottom actions
├── fs/                       FileEntry, parsers, Java + root providers,
│                             RootShell (persistent su), RootCommand (ops),
│                             FileRepository (fallback/cache), mounts
├── model/                    PaneState, SortMode, ClipboardStore, Settings
├── ui/                       BrowserPane, TreeAdapter, FileListAdapter,
│                             BreadcrumbBar, PaneTabStrip, IconResolver, Ui
├── ui/dialog/                properties, permissions, sort, storage, bookmarks,
│                             about, input/confirm dialogs
├── viewer/                   text editor/reader, zoomable image viewer
├── search/                   recursive search activity
├── settings/                 settings activity
├── ops/                      OperationManager + foreground OperationService
└── util/                     Paths, MimeTypes, Humanize, ShellQuote,
                              NaturalOrder, Async
```

Detailed root-shell protocol, tree flattening and planned UI wiring are in
`docs/ARCHITECTURE.md`.

## Repo / publication

- Local project: `/root/Projects/reich-root-explorer` (pre-migration).
- GitHub repo: `CodyEdwin/reich-root-explorer` (public, branch `main`).
- The repo currently contains the WIP scaffold and is intentionally not
  buildable; push UI work to `main` (or a feature branch) as it lands.
- `gh` is authenticated on the dev machine.

## Migration

The project is being paused for a filesystem move. `MIGRATION.md` has the exact
copy/verify/build steps; `scripts/package-migration.sh` produces a source
archive, SHA-256 manifest and archive checksum under `/sdcard/Download`.
