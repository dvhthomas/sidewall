#!/usr/bin/env sh
# Cross-platform debug APK + Android Lint builder (macOS, Linux, Git Bash/WSL, CI).
set -eu

ROOT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$ROOT_DIR"

echo "==> Running Android Lint and building debug APK..."
./gradlew :app:lintDebug :app:assembleDebug --console=plain

APK="app/build/outputs/apk/debug/app-debug.apk"
echo "==> Built: $APK"
ls -lh "$APK"
