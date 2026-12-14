#!/usr/bin/env bash
# Create a migration archive + SHA-256 manifest for moving this project to a
# different filesystem / machine. Source-only: build outputs, .gradle and the
# machine-specific local.properties are excluded.
#
#   scripts/package-migration.sh [output-dir]
#   default output: /sdcard/Download
set -eu
ROOT=$(cd "$(dirname "$0")/.." && pwd)
OUT="${1:-/sdcard/Download}"
STAMP=$(date '+%Y%m%d-%H%M')
NAME="reich-root-explorer-src-$STAMP"
ARCHIVE="$OUT/$NAME.tar.gz"
MANIFEST="$OUT/$NAME.sha256"

mkdir -p "$OUT"
PARENT=$(dirname "$ROOT")
BASE=$(basename "$ROOT")

# Include .git when present so the local WIP history travels with the source.
tar -C "$PARENT" \
    --exclude="$BASE/.gradle" \
    --exclude="$BASE/build" \
    --exclude="$BASE/app/build" \
    --exclude="$BASE/local.properties" \
    --exclude="$BASE/captures" \
    -czf "$ARCHIVE" "$BASE"

# A sorted hash manifest of the exact source tree (excluding local.properties
# and build outputs) lets the new machine verify the copy.
(
    cd "$ROOT"
    find . \
        -path './.gradle' -prune -o \
        -path './build' -prune -o \
        -path './app/build' -prune -o \
        -path './local.properties' -prune -o \
        -type f -print0 \
    | sort -z \
    | xargs -0 sha256sum
) > "$MANIFEST"

sha256sum "$ARCHIVE" > "$ARCHIVE.sha256"

echo "archive : $ARCHIVE"
echo "sha256  : $(cut -d' ' -f1 "$ARCHIVE.sha256")"
echo "manifest: $MANIFEST"
echo
echo "On the new machine:"
echo "  tar -xzf $(basename "$ARCHIVE")"
echo "  cd $BASE && scripts/setup-env.sh --write && scripts/build.sh"
