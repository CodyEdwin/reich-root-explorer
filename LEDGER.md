# LEDGER — append-only history

Rules: append only, newest at the bottom. One entry per meaningful change.
Use `scripts/note.sh "message"`. Never rewrite or delete entries.

Format: `- **YYYY-MM-DD HH:MM** — what changed; files/commands; result.`

---

## 2026-12-14 — bootstrap, backend, pause for migration

- **2026-12-14 02:56** — Confirmed target: moto g play 2026, Android 16/SDK 36,
  arm64-v8a, 720×1604 @ 220 dpi, KernelSU root, adb 127.0.0.1:5555. Decided:
  Java-only, no Material dependency, single visible pane with swipe between two
  X-plore-style panes, Tree + Files modes.
- **2026-12-14 02:58** — Scaffolded `/root/Projects/reich-root-explorer` from
  the `runelite-mobile` Gradle setup (wrapper 8.13, AGP 8.6.1, on-device aapt2
  override moved out of `gradle.properties` into portable build scripts).
- **03:00** — Added manifest, permissions, FileProvider paths, shortcuts,
  adaptive/monochrome launcher icon and Android 12 splash theme.
- **03:03** — Built the custom design system: dark surfaces/gold accent,
  dialog/typography/widget styles, 24 shape/ripple drawables and 51 vector
  icons; no Material Components dependency.
- **03:07** — Wrote the file-system backend: `FileEntry`, `FileKind`,
  `LsParser`, `StatParser`, `JavaFileSystem` (Os.lstat/xattr), `RootShell`
  (persistent su + marker protocol), `RootCommand` (cancellable one-shot su,
  byte streaming), `RootFileSystem`, `FileRepository` with root/Java fallback,
  `ListingCache`, `Mounts`.
- **03:12** — Wrote model/util layer: `Paths`, `ShellQuote`, `Humanize`,
  `NaturalOrder`, `MimeTypes`, `Async`, `PaneState`, `Settings`, `SortMode`,
  `ClipboardStore`.
- **03:15** — **Paused feature work at the user's request** for a filesystem
  migration. Current state: 24 Java files (~3,100 lines) + resources; no
  Activities/layouts yet, so the project intentionally does not build.
  Added `AGENTS.md`, `STATE.md`, `CHANGELOG.md`, `MIGRATION.md`, architecture
  notes, portable setup/build/install/note/package scripts.
- **2026-12-14 03:22** — Initialized local git and committed the WIP scaffold;
  created `CodyEdwin/reich-root-explorer` and pushed `main` so the source can be
  cloned on the new filesystem. Generated a source migration archive + SHA-256
  manifest under `/sdcard/Download`.
