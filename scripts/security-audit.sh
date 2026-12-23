#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
failed=0

scan() {
    local label="$1" pattern="$2" include="$3"
    local hits
    hits=$(grep -rnE "$pattern" app/src materialglass/src --include="$include" 2>/dev/null || true)
    if [ -n "$hits" ]; then
        echo "FAIL [$label]"
        echo "$hits"
        failed=1
    fi
}

scan "println / print" '(^|[^A-Za-z0-9_.])(println|print)\(' '*.kt'
scan "System.out / Log.d / Log.v" 'System\.out|android\.util\.Log\.[dv]\(' '*.kt'
scan "secret-looking literal" '(api[_-]?key|secret|password)[[:space:]]*[:=][[:space:]]*"[^"]+"' '*.kt'
scan "cleartext traffic" 'usesCleartextTraffic="true"' 'AndroidManifest.xml'
scan "backup enabled" 'allowBackup="true"' 'AndroidManifest.xml'
scan "syncable keystore / backup" 'setBackupEnabled\(true\)|kSecAttrSynchronizable' '*.kt'
scan "material-icons-extended" 'material-icons-extended|material.icons\.extended' '*.kts'

# Kotlin files must not contain bare !! assertions.
if [ -d app/src ]; then
    bad=$(grep -rnE '[A-Za-z0-9_\)\]]!!' app/src materialglass/src --include='*.kt' 2>/dev/null || true)
    if [ -n "$bad" ]; then
        echo "FAIL [non-null assertion !!]"
        echo "$bad"
        failed=1
    fi
fi

if [ "$failed" -ne 0 ]; then
    echo "Security audit failed." >&2
    exit 1
fi
echo "Security audit passed."
