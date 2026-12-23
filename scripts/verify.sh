#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# Restart the Gradle daemon with this shell's environment so test workers do not
# inherit a polluted Windows PATH from an older daemon.
./gradlew --stop >/dev/null 2>&1 || true

echo "== AGENTS.md length =="
lines=$(wc -l < AGENTS.md | tr -d ' ')
echo "AGENTS.md: $lines lines (limit 75)"
if [ "$lines" -gt 75 ]; then
    echo "AGENTS.md is too long (max 75 lines)." >&2
    exit 1
fi

echo "== File sizes =="
./scripts/check-file-size.sh

echo "== Security audit =="
./scripts/security-audit.sh

echo "== Debug build =="
./gradlew --console=plain :app:assembleDebug

echo "== Unit tests =="
./gradlew --console=plain :app:testDebugUnitTest

echo "verify.sh passed."
