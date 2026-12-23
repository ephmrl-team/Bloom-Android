#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LIMIT=250
ALLOWLIST="$ROOT_DIR/scripts/file-size-allowlist.txt"
failed=0

is_allowed() {
    local file="$1" lines="$2"
    [ -f "$ALLOWLIST" ] || return 1
    while IFS=' ' read -r pattern max; do
        [ -z "${pattern:-}" ] && continue
        case "$pattern" in \#*) continue ;; esac
        if [[ "$file" == *"$pattern"* ]] && [ "$lines" -le "${max:-$LIMIT}" ]; then
            return 0
        fi
    done < "$ALLOWLIST"
    return 1
}

scan_dir() {
    local dir="$1"
    [ -d "$dir" ] || return 0
    while IFS= read -r -d '' file; do
        local lines
        lines=$(wc -l < "$file")
        local rel="${file#"$ROOT_DIR"/}"
        if [ "$lines" -gt "$LIMIT" ]; then
            if is_allowed "$rel" "$lines"; then
                echo "ALLOWED $rel ($lines lines)"
            else
                echo "TOO LONG $rel ($lines lines, limit $LIMIT)"
                failed=1
            fi
        fi
    done < <(find "$dir" -type f \( -name '*.kt' -o -name '*.kts' \) -print0)
}

scan_dir "$ROOT_DIR/app/src"
scan_dir "$ROOT_DIR/materialglass/src"

if [ "$failed" -ne 0 ]; then
    echo "File size check failed." >&2
    exit 1
fi
echo "File size check passed."
