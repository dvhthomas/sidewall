#!/usr/bin/env sh
# Cross-platform full verification harness & evidence gate.
# Composes ./scripts/test.sh, ./scripts/build.sh, and scripts/generate_evidence.py.
set -eu

ROOT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$ROOT_DIR"

MODE="full"
if [ "${1:-}" = "--fast" ]; then
  MODE="fast"
fi

echo "==> Sidewall verification harness (mode: $MODE)"

if [ "$MODE" = "fast" ]; then
  ./scripts/test.sh
else
  SKIP_EVIDENCE=1 ./scripts/test.sh
  ./scripts/build.sh
  echo "==> Checking architecture/security invariants & generating evidence bundle..."
  python3 scripts/generate_evidence.py --mode full
fi

echo ""
echo "==> Verification PASSED. Evidence written to:"
echo "    build/evidence/latest-report.md"
echo "    build/evidence/latest-report.json"
