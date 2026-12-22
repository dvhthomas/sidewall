#!/usr/bin/env sh
# Cross-platform test runner (macOS, Linux, Git Bash/WSL, CI).
# Usage:
#   ./scripts/test.sh                 # Unit tests, canonical fixture tests, JaCoCo gate, invariants
#   ./scripts/test.sh --instrumented  # Also run on-device Android instrumentation tests (requires adb device)
set -eu

ROOT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$ROOT_DIR"

echo "==> Running unit tests, canonical fixture tests, and JaCoCo coverage gate..."
./gradlew :core-tire:check :app:testDebugUnitTest --console=plain

if [ "${1:-}" = "--instrumented" ]; then
  echo "==> Running connected Android instrumentation tests..."
  ./gradlew :app:connectedDebugAndroidTest --console=plain
fi

if [ "${SKIP_EVIDENCE:-0}" != "1" ]; then
  echo "==> Checking architecture, privacy, and fixture invariants..."
  python3 scripts/generate_evidence.py --mode fast
fi
