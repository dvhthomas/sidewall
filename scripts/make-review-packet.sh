#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ $# -lt 2 ]]; then
  echo "Usage: ./scripts/make-review-packet.sh <role> <spec-path> [base-ref]" >&2
  echo "Roles: tester | security | architect | designer | pm" >&2
  exit 2
fi

python3 scripts/make_review_packet.py "$@"
