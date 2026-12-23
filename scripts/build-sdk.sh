#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BLOOM_KIT_DIR="${BLOOM_KIT_DIR:-$ROOT_DIR/../bloom-root}"

if [ -z "${ANDROID_HOME:-}" ]; then
    if [ -n "${LOCALAPPDATA:-}" ] && [ -d "$LOCALAPPDATA/Android/Sdk" ]; then
        ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"
    else
        ANDROID_HOME="$HOME/Library/Android/sdk"
    fi
fi
ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$(find "$ANDROID_HOME/ndk" -maxdepth 1 -mindepth 1 -type d | sort -V | tail -1)}"

export ANDROID_HOME
export ANDROID_NDK_HOME

if ! command -v gomobile >/dev/null 2>&1; then
    echo "gomobile not found. Install it with: go install golang.org/x/mobile/cmd/gomobile@latest" >&2
    exit 1
fi

if [ ! -d "$BLOOM_KIT_DIR" ]; then
    echo "bloom-root checkout not found at $BLOOM_KIT_DIR (set BLOOM_KIT_DIR)" >&2
    exit 1
fi

mkdir -p "$ROOT_DIR/app/libs"
cd "$BLOOM_KIT_DIR"

# Android x86_64 emulator seccomp blocks raw lstat/stat; modernc.org/libc needs newfstatat.
if [ -z "${PYTHON_BIN:-}" ]; then
    if [ -x /c/Python312/python.exe ]; then
        PYTHON_BIN=/c/Python312/python.exe
    else
        PYTHON_BIN="$(command -v python3 || command -v python)"
    fi
fi
"$PYTHON_BIN" "$ROOT_DIR/scripts/patch-libc-android.py" "$BLOOM_KIT_DIR"

gomobile bind \
    -target=android/arm,android/arm64,android/amd64 \
    -androidapi 33 \
    -ldflags="-s -w" \
    -o "$ROOT_DIR/app/libs/BloomRoot.aar" \
    github.com/ephmrl-team/bloom-root/client

echo "Built $ROOT_DIR/app/libs/BloomRoot.aar"
