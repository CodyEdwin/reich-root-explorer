# Changelog

All notable changes to Reich Root Explorer are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/);
versioning follows [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Gradle 8.13 / AGP 8.6.1 Android project (`com.reich.rootexplorer`),
  Java 17, compileSdk 34, targetSdk 34, minSdk 26, arm64-v8a.
- Portable build tooling: `scripts/setup-env.sh`, `build.sh`, `install.sh`,
  `note.sh`, `package-migration.sh`; no committed SDK paths.
- Custom dark design system: graphite surfaces + Reich gold accent, dialog and
  typography styles, Android 12 splash theme, 24 shape/ripple drawables,
  51 vector icons, adaptive/monochrome launcher icon.
- Manifest for a root file manager: All files access, install packages,
  notification/FGS permissions, cache-only FileProvider, dataSync operation
  service, launcher shortcuts.
- File-system backend:
  - immutable `FileEntry` / `FileKind`;
  - toybox `ls -la` parser (spaces, symlinks, ISO dates, ACL suffix);
  - `stat -c` parser with octal/mode/SELinux support;
  - `android.system.Os` Java backend with real modes/owners/xattrs;
  - persistent marker-delimited `RootShell` with reader thread, timeouts and
    KernelSU/Magisk detection;
  - cancellable one-shot `RootCommand` with byte streaming for root-only files;
  - `RootFileSystem` with batch symlink-to-directory resolution;
  - `FileRepository` with root/Java fallback, listing cache, `du` sizes and
    StatFs free space;
  - mount table parser.
- Model/util layer: pane state persistence, sort modes, cross-pane clipboard,
  settings, path utilities, shell quoting/globbing, humanized sizes/dates/modes,
  natural ordering, MIME routing, IO threading helper.
- Project governance: `AGENTS.md`, `STATE.md`, `LEDGER.md`, `MIGRATION.md`,
  architecture notes, README, MIT license.

### In progress

- Single-pane, two-panel swipe UI (X-plore one-pane mode).
- Lazy Tree mode with branch lines and classic Files mode.
- Selection/action bottom bar, copy/move/delete/rename/new file/folder,
  properties and permissions.
- Text editor/viewer, zoomable image viewer, share/install.
- Recursive search, bookmarks, storage/mount sheet, settings.
- Foreground operation service with cancellable notifications.
- Unit tests for parsers and utilities.

### Not yet available

- No runnable APK; the manifest references Activities that are not written yet.
- No release, screenshots or GitHub release artifacts.

## [0.1.0] — not released

Initial scaffold. This section will be dated and expanded when the first debug
APK is built and smoke-tested on the moto g play 2026.
