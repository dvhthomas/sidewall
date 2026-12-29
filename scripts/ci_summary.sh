#!/usr/bin/env bash
set -euo pipefail

if [ -f build/evidence/latest-report.md ] && [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  cat build/evidence/latest-report.md >> "$GITHUB_STEP_SUMMARY"
fi

python3 scripts/publish_ui_previews.py
