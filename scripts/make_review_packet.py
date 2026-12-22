#!/usr/bin/env python3
"""
Generates a sanitized, clean-room review packet for an independent reviewer session.

The packet intentionally contains ONLY objective artifacts:
  - Role charter
  - Approved spec
  - Machine-generated verification report (build/evidence/latest-report.md)
  - Objective git diff (against base-ref, if provided)

It excludes Builder conversation history, rationalizations, and peer reviewer verdicts.
"""

from __future__ import annotations

import argparse
import datetime as dt
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

VALID_ROLES = {
    "tester": ("Tester / QA & ML Eval", True),
    "security": ("Security & Privacy Researcher", True),
    "architect": ("Architect & Code Quality", True),
    "designer": ("Designer / UX Reviewer", True),
    "pm": ("PM / Spec Lead", False),
}


def run_git(args: list[str]) -> str:
    try:
        out = subprocess.check_output(["git", *args], cwd=ROOT, stderr=subprocess.DEVNULL)
        return out.decode("utf-8", errors="replace").strip()
    except Exception:
        return ""


def main() -> int:
    parser = argparse.ArgumentParser(description="Build a sanitized clean-room review packet")
    parser.add_argument("role", choices=sorted(VALID_ROLES.keys()))
    parser.add_argument("spec_path", help="Path to approved spec markdown file (e.g. docs/specs/001-mvp-sidewall-reader.md)")
    parser.add_argument("base_ref", nargs="?", default="", help="Optional git base ref (e.g. main or HEAD~1)")
    args = parser.parse_args()

    role_title, is_clean_room = VALID_ROLES[args.role]
    charter_path = ROOT / "docs" / "agents" / "roles" / f"{args.role}.md"
    spec_path = Path(args.spec_path)
    if not spec_path.is_absolute():
        spec_path = ROOT / spec_path
    evidence_path = ROOT / "build" / "evidence" / "latest-report.md"

    if not charter_path.exists():
        print(f"ERROR: Missing role charter: {charter_path}", file=sys.stderr)
        return 1
    if not spec_path.exists():
        print(f"ERROR: Missing spec file: {spec_path}", file=sys.stderr)
        return 1

    head_sha = run_git(["rev-parse", "--short", "HEAD"])
    branch = run_git(["rev-parse", "--abbrev-ref", "HEAD"])
    now_utc = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    diff_stat = ""
    diff_body = ""
    if args.base_ref:
        diff_stat = run_git(["diff", "--stat", f"{args.base_ref}...HEAD"])
        diff_body = run_git(["diff", f"{args.base_ref}...HEAD"])
        if len(diff_body) > 40000:
            diff_body = diff_body[:40000] + "\n\n... [diff truncated at 40,000 chars — inspect files directly in repo] ..."
    else:
        diff_stat = run_git(["log", "--stat", "-n", "3"])

    evidence_text = (
        evidence_path.read_text(encoding="utf-8")
        if evidence_path.exists()
        else "_No `build/evidence/latest-report.md` found yet. Run `./scripts/verify.sh` first._"
    )

    session_banner = (
        "**CLEAN-ROOM BLIND SESSION**: You have ZERO access to the Builder's conversation history "
        "or other reviewers' verdicts. Do not assume anything works because a doc or commit message says so. "
        "Verify directly against the files on disk, the spec, and `./scripts/verify.sh`."
        if is_clean_room
        else "**SPEC-VERIFICATION SESSION**: Verify user-facing behavior strictly against the approved spec."
    )

    packet_lines = [
        f"# Review Packet — {role_title}",
        "",
        f"- **Generated (UTC)**: `{now_utc}`",
        f"- **Target Commit**: `{branch}@{head_sha}`",
        f"- **Role**: `{args.role}` ({'Clean-Room Isolated' if is_clean_room else 'Spec-Continuous'})",
        f"- **Spec**: `{spec_path.relative_to(ROOT)}`",
        "",
        f"> {session_banner}",
        "",
        "---",
        "",
        "## 1. Your Role Charter",
        "",
        charter_path.read_text(encoding="utf-8").strip(),
        "",
        "---",
        "",
        "## 2. Approved Spec",
        "",
        spec_path.read_text(encoding="utf-8").strip(),
        "",
        "---",
        "",
        "## 3. Machine-Generated Evidence Report",
        "",
        evidence_text.strip(),
        "",
        "---",
        "",
        f"## 4. Objective Change Scope ({f'diff vs {args.base_ref}' if args.base_ref else 'recent commits'})",
        "",
        "```text",
        diff_stat or "(no diff)",
        "```",
        "",
    ]

    if diff_body:
        packet_lines += [
            "```diff",
            diff_body,
            "```",
            "",
        ]

    packet_lines += [
        "---",
        "",
        "## 5. Required Output Format",
        "",
        "Return your independent review using this exact structure:",
        "",
        "```markdown",
        f"### Verdict: {role_title}",
        "- **Decision**: PASS | PASS_WITH_NOTES | REQUEST_CHANGES",
        f"- **Session Mode**: {'Clean-Room (isolated, blind)' if is_clean_room else 'Spec-Continuous'}",
        f"- **Commit Reviewed**: `{head_sha}`",
        "- **Checks Independently Executed**:",
        "  - <exact files inspected or commands run>",
        "- **Findings** (use `file:line` and severity `BLOCKER` / `SUGGESTION`, or `None`):",
        "  - ...",
        "- **Hardware / Manual Gaps** (honest list of anything not verifiable without a physical Pixel):",
        "  - ...",
        "```",
        "",
    ]

    out_dir = ROOT / "build" / "review-packets"
    out_dir.mkdir(parents=True, exist_ok=True)
    out_path = out_dir / f"{args.role}-packet.md"
    out_path.write_text("\n".join(packet_lines), encoding="utf-8")
    print(f"Wrote clean-room review packet: {out_path.relative_to(ROOT)} ({out_path.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
