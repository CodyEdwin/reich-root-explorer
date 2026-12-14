# Reich Root Explorer

A **Java-only Android root file manager** built for a rooted Motorola moto g play
2026, in the spirit of **X-plore File Manager**.

Repository: <https://github.com/CodyEdwin/reich-root-explorer>

> **Status: scaffold + backend. No APK yet.**
> The project is paused for a filesystem migration. The design system, manifest
> and the complete file-system/root backend exist; the Activities, layouts,
> adapters, dialogs, viewers, search and operation service are next — see
> [`STATE.md`](STATE.md) and [`AGENTS.md`](AGENTS.md).

## The idea

- **Single visible pane.** Two independent panes are switched with a horizontal
  swipe or the compact pane tabs — X-plore's one-pane mode rather than two
  side-by-side lists.
- **Tree mode** with lazy folder expansion and branch lines, plus a classic
  **Files mode** for each pane.
- **Root browsing** through a persistent KernelSU/Magisk `su` shell, with a
  Java file-API fallback for shared storage.
- **Cross-pane workflow:** select in pane 1, swipe, paste into pane 2.
- A custom dark UI (gold accent, no Material dependency) designed for the
  device's 720×1604 / 220 dpi panel.

## Current source layout

```
app/src/main/java/com/reich/rootexplorer/
├── fs/       file entries, ls/stat parsers, Java + root providers,
│             persistent RootShell, cancellable RootCommand, repository, mounts
├── model/    pane state, sorting, clipboard, settings
└── util/     paths, quoting, humanize, MIME, natural sort, async
```

Planned UI packages (`ui/`, `ui/dialog/`, `viewer/`, `search/`, `settings/`,
`ops/`) are documented in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) and
tracked in [`STATE.md`](STATE.md).

## Build (once the UI lands)

```sh
scripts/setup-env.sh --write
scripts/build.sh
scripts/install.sh
```

Requirements: Android SDK platform 34 + build-tools, JDK 17/21, and an arm64
`aapt2` when building on the phone. `local.properties` is generated and
gitignored; no machine paths are committed.

## Device

- moto g play 2026, Android 16 (SDK 36), arm64-v8a, 720×1604 @ 220 dpi.
- KernelSU root (`/system/bin/su`).
- Package: `com.reich.rootexplorer`.

## Documentation

| File | Purpose |
| --- | --- |
| [`AGENTS.md`](AGENTS.md) | Rules and build commands for AI/code agents |
| [`STATE.md`](STATE.md) | Current truth, what works, exact next steps |
| [`LEDGER.md`](LEDGER.md) | Append-only chronological history |
| [`CHANGELOG.md`](CHANGELOG.md) | User-facing changes |
| [`MIGRATION.md`](MIGRATION.md) | Filesystem-move / environment migration |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Design and implementation notes |

## License

MIT © 2026 Cody Edwin. See [`LICENSE`](LICENSE).
