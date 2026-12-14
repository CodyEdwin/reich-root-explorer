# MIGRATION — moving to a different filesystem

The project was paused on 2026-12-14 so it can be moved to a different
filesystem and resumed in a new session. This file is the handoff contract.

## What to copy

Copy the whole project directory, including `.git`:

```
/root/Projects/reich-root-explorer
```

or use the generated archive + manifest:

```
/sdcard/Download/reich-root-explorer-src-YYYYMMDD-HHMM.tar.gz
/sdcard/Download/reich-root-explorer-src-YYYYMMDD-HHMM.tar.gz.sha256
/sdcard/Download/reich-root-explorer-src-YYYYMMDD-HHMM.sha256
```

The archive excludes:

- `.gradle/`, `build/`, `app/build/` — regenerate locally;
- `local.properties` — machine-specific SDK path;
- no keystores or secrets exist in the repo (debug uses the standard
  `~/.android/debug.keystore`).

The Gradle wrapper JAR **is** included; do not drop it.

## Verify the copy

```sh
sha256sum -c reich-root-explorer-src-YYYYMMDD-HHMM.tar.gz.sha256
tar -xzf reich-root-explorer-src-YYYYMMDD-HHMM.tar.gz
cd reich-root-explorer
sha256sum -c ../reich-root-explorer-src-YYYYMMDD-HHMM.sha256
```

If the manifest was generated from the project root, checksums are relative to
that root; run the check from inside the extracted project.

## New environment checklist

1. **Project path** — any path works. Avoid spaces if possible; if not, the
   scripts quote paths.
2. **Android SDK** — platform `android-34` and build-tools (35.0.1 known good).
   Set `ANDROID_SDK_ROOT` or run:
   ```sh
   scripts/setup-env.sh --write
   ```
   This writes `local.properties` with `sdk.dir=...`; it is gitignored.
3. **JDK** — 17 or 21. On this device:
   ```sh
   export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64
   ```
4. **aapt2** — AGP bundles only an x86_64 binary. On an arm64 host, export the
   SDK's arm64 aapt2 or let `scripts/build.sh` auto-detect it:
   ```sh
   export AAPT2=/path/to/sdk/build-tools/35.0.1/aapt2
   scripts/build.sh
   ```
   Never commit this path; it belongs in `gradle.properties` only as a local
   override, or better, pass it with
   `-Pandroid.aapt2FromMavenOverride=...`.
5. **adb** — for the phone:
   ```sh
   adb connect 127.0.0.1:5555
   adb devices
   ```
6. **Git remote** — the repo is already on GitHub:
   ```sh
   git remote -v   # origin https://github.com/CodyEdwin/reich-root-explorer
   git pull --ff-only
   ```

## First commands after moving

```sh
cd reich-root-explorer
scripts/setup-env.sh --write
scripts/build.sh
```

At the pause point the build will fail intentionally: the manifest references
Activities/layouts that are not written yet. Resume from the checklist in
[`STATE.md`](STATE.md#exact-next-steps-resume-here) and [`AGENTS.md`](AGENTS.md).

## If the new filesystem is not the Android device

The project also builds on a normal Linux host with an SDK + JDK 17/21. The
phone-specific parts (KernelSU root, on-device aapt2) are only needed to run
and smoke-test the app. Keep the device connected via adb to install.

## If `local.properties` survives the copy

It will contain the old SDK path. `scripts/build.sh` detects a missing SDK and
reruns `scripts/setup-env.sh --write`. You can also delete it manually:

```sh
rm local.properties
scripts/setup-env.sh --write
```

## Secrets / state not in git

- `local.properties`
- release `keystore.properties` and keystores (none created yet)
- `~/.android/debug.keystore` (device-specific debug signing key)
- build outputs and caches

Bookmarks/settings live in the app's SharedPreferences and are only present
after installation; they are not part of this source migration.
