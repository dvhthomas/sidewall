#!/usr/bin/env python3
"""
Extract human-friendly release notes for a given version tag from CHANGELOG.md.

Writes:
  1. <out-dir>/RELEASE_NOTES.md        -> GitHub Release body (markdown)
  2. <out-dir>/whatsnew/whatsnew-en-US -> Google Play "What's New" (plain text, <= 500 chars)
"""
from __future__ import annotations

import argparse
import pathlib
import re
import sys

PLAY_MAX_CHARS = 500


def normalize_version(raw: str) -> str:
    return raw.strip().lower().lstrip("v")


def parse_changelog(text: str) -> list[tuple[str, str | None, list[str]]]:
    entries: list[tuple[str, str | None, list[str]]] = []
    cur_ver: str | None = None
    cur_date: str | None = None
    cur_bullets: list[str] = []

    def flush() -> None:
        nonlocal cur_ver, cur_date, cur_bullets
        if cur_ver and cur_bullets:
            entries.append((cur_ver, cur_date, list(cur_bullets)))
        cur_ver = None
        cur_date = None
        cur_bullets = []

    for raw_line in text.splitlines():
        line = raw_line.strip()
        if line.startswith("## "):
            flush()
            header = line[3:].strip()
            parts = re.split(r"\s+[—–-]\s+", header, maxsplit=1)
            cur_ver = parts[0].strip()
            cur_date = parts[1].strip() if len(parts) > 1 and parts[1].strip() else None
        elif cur_ver and (line.startswith("- ") or line.startswith("* ")):
            bullet = line[2:].strip()
            if bullet:
                cur_bullets.append(bullet)
    flush()
    return entries


def strip_markdown(text: str) -> str:
    return text.replace("**", "").replace("`", "")


def build_play_whatsnew(bullets: list[str], max_chars: int = PLAY_MAX_CHARS) -> str:
    lines: list[str] = []
    total = 0
    for b in bullets:
        plain = f"• {strip_markdown(b)}"
        addition = len(plain) + (1 if lines else 0)
        if total + addition <= max_chars:
            lines.append(plain)
            total += addition
        elif not lines:
            lines.append(plain[: max_chars - 1].rstrip() + "…")
            break
        else:
            break
    return "\n".join(lines) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description="Extract release notes from CHANGELOG.md")
    parser.add_argument("version", help="Release version or tag (e.g. v0.9.10 or 0.9.10)")
    parser.add_argument("--changelog", default="CHANGELOG.md", help="Path to CHANGELOG.md")
    parser.add_argument("--out-dir", default="build/release", help="Output directory")
    args = parser.parse_args()

    changelog_path = pathlib.Path(args.changelog)
    out_dir = pathlib.Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    whatsnew_dir = out_dir / "whatsnew"
    whatsnew_dir.mkdir(parents=True, exist_ok=True)

    entries = parse_changelog(changelog_path.read_text(encoding="utf-8")) if changelog_path.is_file() else []
    target = normalize_version(args.version)

    matched = next((e for e in entries if normalize_version(e[0]) == target), None)
    if matched is None:
        print(
            f"WARNING: No section for '{args.version}' in {changelog_path}; using fallback summary.",
            file=sys.stderr,
        )
        version_label = args.version if args.version.startswith("v") else f"v{args.version}"
        bullets = [f"Bug fixes and improvements in {version_label}."]
    else:
        version_label, _, bullets = matched

    gh_lines = [f"## What's New in {version_label}", ""]
    gh_lines.extend(f"- {b}" for b in bullets)
    gh_lines.extend(["", "---", "See [`CHANGELOG.md`](https://github.com/dvhthomas/sidewall/blob/main/CHANGELOG.md) for full release history."])
    gh_body = "\n".join(gh_lines) + "\n"

    notes_file = out_dir / "RELEASE_NOTES.md"
    notes_file.write_text(gh_body, encoding="utf-8")

    whatsnew_file = whatsnew_dir / "whatsnew-en-US"
    whatsnew_file.write_text(build_play_whatsnew(bullets), encoding="utf-8")

    print(f"==> Extracted release notes for {version_label}:")
    print(f"    GitHub: {notes_file}")
    print(f"    Play:   {whatsnew_file} ({len(whatsnew_file.read_text(encoding='utf-8').strip())} chars)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
