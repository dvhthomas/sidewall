#!/usr/bin/env python3
"""Generate an HTML gallery for rendered Jetpack Compose previews and append
an inline preview section to GITHUB_STEP_SUMMARY when running in Actions."""

from __future__ import annotations

import html
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PREVIEW_DIR = ROOT / "app" / "build" / "reports" / "ui-previews"
COMMITTED_DIR = ROOT / "docs" / "previews"

SCREENS = [
    ("00-welcome-first-run.png", "Welcome", "Clean first-run screen with 3-step overview"),
    ("06-show-mechanic.png", "Bike → Tire → Inner Tube", "Calm unified setup card with tappable Size explainer & Shop Online"),
    ("09-scan-flow-step2-valve-light.png", "Valve & Stem Picker", "Visual Presta / Schrader / Dunlop & rim height selector"),
    ("11-shop-online-sheet.png", "Shop Online", "Regional store picker for Inner Tubes & Replacement Tires"),
    ("05-garage-my-bikes.png", "My Bikes", "Saved bikes and wheelsets with quick scan button"),
    ("10-unified-bike-to-tube-dark.png", "Setup Card (Dark Mode)", "High-contrast obsidian & Cobalt Blue dark theme"),
    ("01-camera-portrait.png", "Camera (Portrait)", "Live viewfinder with size-lock pill"),
    ("08-help-sizing-basics.png", "Sizing Basics", "Cross-section diagram, rim bead width & fork clearance guide"),
    ("02-camera-landscape.png", "Camera (Landscape)", "96dp right rail with text-spotted pill"),
]


def write_html_gallery(out_dir: Path) -> None:
    cards = []
    for filename, title, caption in SCREENS:
        img_path = out_dir / filename
        if not img_path.is_file():
            continue
        size_kb = img_path.stat().st_size / 1024.0
        cards.append(
            f"""
            <figure class="card">
              <figcaption>
                <strong>{html.escape(title)}</strong>
                <span>{html.escape(caption)} ({size_kb:.0f} KB)</span>
              </figcaption>
              <img src="{html.escape(filename)}" alt="{html.escape(title)}" loading="lazy" />
            </figure>
            """
        )

    doc = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Sidewall — Actual Compose UI Previews</title>
<style>
  body {{ background: #0e1014; color: #f1f4f8; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; margin: 0; padding: 24px; }}
  h1 {{ margin: 0 0 6px; font-size: 22px; color: #d9f95b; }}
  p {{ margin: 0 0 20px; color: #9aa4b2; font-size: 14px; }}
  .grid {{ display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 18px; align-items: start; }}
  .card {{ margin: 0; background: #15181f; border: 1px solid #2c3342; border-radius: 16px; padding: 14px; }}
  figcaption {{ display: flex; flex-direction: column; gap: 4px; margin-bottom: 10px; }}
  figcaption strong {{ font-size: 14px; color: #f1f4f8; }}
  figcaption span {{ font-size: 12px; color: #9aa4b2; }}
  img {{ width: 100%; height: auto; border-radius: 12px; border: 1px solid #2c3342; display: block; }}
</style>
</head>
<body>
  <h1>Sidewall — Rendered Jetpack Compose UI Previews</h1>
  <p>Rendered headlessly from the actual Android Compose screens via Robolectric Native Graphics.</p>
  <div class="grid">
    {''.join(cards)}
  </div>
</body>
</html>
"""
    (out_dir / "index.html").write_text(doc, encoding="utf-8")


def append_step_summary() -> None:
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if not summary_path:
        return

    repo = os.environ.get("GITHUB_REPOSITORY", "")
    sha = os.environ.get("GITHUB_SHA", "")
    lines = [
        "",
        "## Actual App UI Previews (Jetpack Compose)",
        "",
        "Rendered headlessly from the real Compose screens in `ScreenPreviewRenderTest`. "
        "Download the **`sidewall-ui-previews`** workflow artifact for the full-resolution PNGs and HTML gallery from this run.",
        "",
    ]

    if repo and sha and COMMITTED_DIR.is_dir():
        portrait = [s for s in SCREENS if "landscape" not in s[0]]
        landscape = [s for s in SCREENS if "landscape" in s[0]]

        # Portrait screens in a compact 3-column table
        lines.append("| " + " | ".join(title for _, title, _ in portrait[:3]) + " |")
        lines.append("| :---: | :---: | :---: |")
        row1 = [
            f'<img src="https://raw.githubusercontent.com/{repo}/{sha}/docs/previews/{fn}" alt="{title}" width="240" />'
            for fn, title, _ in portrait[:3]
        ]
        lines.append("| " + " | ".join(row1) + " |")
        lines.append("")

        if len(portrait) > 3:
            rest = portrait[3:]
            lines.append("| " + " | ".join(title for _, title, _ in rest) + " |")
            lines.append("| " + " | ".join(":---:" for _ in rest) + " |")
            row2 = [
                f'<img src="https://raw.githubusercontent.com/{repo}/{sha}/docs/previews/{fn}" alt="{title}" width="240" />'
                for fn, title, _ in rest
            ]
            lines.append("| " + " | ".join(row2) + " |")
            lines.append("")

        for fn, title, caption in landscape:
            lines.append(f"### {title}")
            lines.append(
                f'<img src="https://raw.githubusercontent.com/{repo}/{sha}/docs/previews/{fn}" alt="{title}" width="640" />'
            )
            lines.append("")
    else:
        for fn, title, caption in SCREENS:
            exists = (PREVIEW_DIR / fn).is_file()
            status = "rendered" if exists else "missing"
            lines.append(f"- **{title}** (`{fn}`): {caption} — {status}")
        lines.append("")

    with open(summary_path, "a", encoding="utf-8") as fh:
        fh.write("\n".join(lines) + "\n")


def main() -> int:
    if not PREVIEW_DIR.is_dir():
        print(f"No UI previews found at {PREVIEW_DIR}", file=sys.stderr)
        return 0
    write_html_gallery(PREVIEW_DIR)
    append_step_summary()
    print(f"Published UI preview gallery to {PREVIEW_DIR / 'index.html'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
