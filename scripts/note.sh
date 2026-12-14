#!/usr/bin/env bash
# Append one entry to LEDGER.md (append-only project history).
# Usage: scripts/note.sh "what changed and why"
set -eu
ROOT=$(cd "$(dirname "$0")/.." && pwd)
if [ "$#" -lt 1 ] || [ -z "${1:-}" ]; then
    echo "usage: $0 \"what changed\"" >&2
    exit 1
fi
STAMP=$(date '+%Y-%m-%d %H:%M')
printf -- '- **%s** — %s\n' "$STAMP" "$*" >> "$ROOT/LEDGER.md"
echo "ledger: $STAMP — $*"
