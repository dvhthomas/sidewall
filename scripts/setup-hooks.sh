#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
git -C "$ROOT_DIR" config core.hooksPath .githooks
chmod +x "$ROOT_DIR/.githooks/pre-commit" "$ROOT_DIR/scripts/verify.sh" "$ROOT_DIR/scripts/generate_evidence.py" "$ROOT_DIR/scripts/make-review-packet.sh" "$ROOT_DIR/scripts/make_review_packet.py"
echo "Git hooks configured: core.hooksPath=$(git -C "$ROOT_DIR" config core.hooksPath)"
