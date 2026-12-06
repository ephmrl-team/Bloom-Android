#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BLOOM_KIT_DIR="${BLOOM_KIT_DIR:-$HOME/dev/bloom-kit}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$(find "$ANDROID_HOME/ndk" -maxdepth 1 -mindepth 1 -type d | sort -V | tail -1)}"

export ANDROID_HOME
export ANDROID_NDK_HOME

if ! command -v gomobile >/dev/null 2>&1; then
    echo "gomobile not found. Install it with: go install golang.org/x/mobile/cmd/gomobile@latest" >&2
    exit 1
fi

mkdir -p "$ROOT_DIR/app/libs"
cd "$BLOOM_KIT_DIR"

gomobile bind \
    -target=android \
    -androidapi 26 \
    -o "$ROOT_DIR/app/libs/BloomRoot.aar" \
    github.com/ephmrl-team/bloom-root/client

echo "Built $ROOT_DIR/app/libs/BloomRoot.aar"
