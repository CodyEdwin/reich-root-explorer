#!/usr/bin/env bash
# Install the newest debug APK and launch it on the connected device.
set -eu
ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

APK=$(find app/build/outputs/apk/debug -name '*.apk' -type f 2>/dev/null | sort | tail -n 1 || true)
if [ -z "$APK" ]; then
    echo "No debug APK found. Run scripts/build.sh first." >&2
    exit 1
fi

adb wait-for-device
adb install -r -d "$APK"
adb shell am force-stop com.reich.rootexplorer
adb shell am start -n com.reich.rootexplorer/.MainActivity
echo "installed: $APK"
