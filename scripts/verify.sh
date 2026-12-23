#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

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
