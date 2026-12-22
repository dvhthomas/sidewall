#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODE="full"
if [[ "${1:-}" == "--fast" ]]; then
  MODE="fast"
fi

echo "==> Sidewall verification harness (mode: $MODE)"

if [[ "$MODE" == "fast" ]]; then
  echo "==> Running :core-tire tests + JaCoCo coverage verification..."
  ./gradlew :core-tire:check :app:testDebugUnitTest --console=plain
else
  echo "==> Running unit tests, JaCoCo coverage gate, Android Lint, and Pixel APK build..."
  ./gradlew :core-tire:check :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
fi

echo "==> Checking architecture/security invariants & generating evidence bundle..."
python3 scripts/generate_evidence.py --mode "$MODE"

echo ""
echo "==> Verification PASSED. Evidence written to:"
echo "    build/evidence/latest-report.md"
echo "    build/evidence/latest-report.json"
