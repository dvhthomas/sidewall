#!/usr/bin/env python3
"""Generate Play Store graphics (512x512 icon, 1024x500 feature graphic, and real
Jetpack Compose phone screenshots) and sync them to Google Play via the Android
Publisher API v3 ONLY when their SHA-256 hashes have changed.

Usage:
  python3 scripts/sync_play_store_images.py                # Generate & validate locally (dry run)
  python3 scripts/sync_play_store_images.py --upload       # Sync changed images to Google Play
"""

from __future__ import annotations

import argparse
import hashlib
import json
import math
import os
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
PREVIEW_DIR = ROOT / "app" / "build" / "reports" / "ui-previews"
COMMITTED_DIR = ROOT / "docs" / "previews"
OUT_DIR = ROOT / "build" / "play-assets"

PACKAGE_NAME = "me.bitsby.sidewall"
LANGUAGE = "en-US"

# Palette matching SidewallTheme.kt (Cobalt Blue #1D5FD6)
COBALT = (0x1D, 0x5F, 0xD6, 255)
COBALT_DARK = (0x13, 0x3E, 0x8C, 255)
WHITE = (0xF7, 0xF8, 0xFA, 255)
ICE = (0xBF, 0xD7, 0xFF, 255)
PURE_WHITE = (255, 255, 255, 255)

# Ordered Play Store phone screenshots (up to 8, Google Play max)
PHONE_SCREENSHOTS = [
    "00-welcome-first-run.png",
    "06-show-mechanic.png",
    "09-scan-flow-step2-valve-light.png",
    "11-shop-online-sheet.png",
    "05-garage-my-bikes.png",
    "01-camera-portrait.png",
    "08-help-sizing-basics.png",
    "10-unified-bike-to-tube-dark.png",
]


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def render_wheel_icon(size: int) -> Image.Image:
    """Render the exact Cobalt Blue Sidewall wheel icon at 4x supersampling."""
    scale = 4
    S = size * scale
    img = Image.new("RGBA", (S, S), COBALT)
    draw = ImageDraw.Draw(img)

    cx = cy = S / 2.0
    u = S / 72.0

    r_inner = 16.5 * u
    spoke_w = max(1, int(round(1.3 * u)))
    for deg in (0, 45, 90, 135):
        rad = math.radians(deg)
        dx, dy = math.cos(rad) * r_inner, math.sin(rad) * r_inner
        draw.line((cx - dx, cy - dy, cx + dx, cy + dy), fill=ICE, width=spoke_w)

    rim_w = max(1, int(round(1.9 * u)))
    draw.ellipse((cx - r_inner, cy - r_inner, cx + r_inner, cy + r_inner), outline=ICE, width=rim_w)

    r_outer = 25.0 * u
    tire_w = max(2, int(round(6.2 * u)))
    draw.ellipse((cx - r_outer, cy - r_outer, cx + r_outer, cy + r_outer), outline=WHITE, width=tire_w)

    vw = 2.4 * u
    vh = 7.2 * u
    vy0 = cy + (63.5 - 54.0) * u
    draw.rectangle((cx - vw / 2, vy0, cx + vw / 2, vy0 + vh), fill=WHITE)

    r_hub = 4.8 * u
    draw.ellipse((cx - r_hub, cy - r_hub, cx + r_hub, cy + r_hub), fill=WHITE)
    r_hub_in = 2.0 * u
    draw.ellipse((cx - r_hub_in, cy - r_hub_in, cx + r_hub_in, cy + r_hub_in), fill=COBALT)

    return img.resize((size, size), Image.Resampling.LANCZOS).convert("RGB")


def load_font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    candidates = (
        [
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
        ]
        if bold
        else [
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
        ]
    )
    for path in candidates:
        if Path(path).is_file():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def render_feature_graphic(hero_screenshot: Path | None) -> Image.Image:
    """Render a crisp 1024x500 Play Store feature graphic in Cobalt Blue with a live screen preview."""
    W, H = 1024, 500
    img = Image.new("RGBA", (W, H), COBALT)
    draw = ImageDraw.Draw(img)

    # Subtle architectural diagonal accent panel on the right
    draw.polygon([(620, 0), (W, 0), (W, H), (540, H)], fill=COBALT_DARK)

    # Crisp wheel icon on top-left
    icon = render_wheel_icon(92).convert("RGBA")
    mask = Image.new("L", (92, 92), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, 91, 91), radius=22, fill=255)
    # Subtle white ring around icon
    draw.rounded_rectangle((62, 66, 158, 162), radius=24, outline=ICE, width=2)
    img.paste(icon, (64, 68), mask)

    # Title & tagline
    title_font = load_font(58, bold=True)
    sub_font = load_font(26, bold=False)
    pill_font = load_font(20, bold=True)

    draw.text((64, 186), "Sidewall", fill=PURE_WHITE, font=title_font)
    draw.text((64, 264), "Snap any bike tire sidewall.", fill=ICE, font=sub_font)
    draw.text((64, 300), "Know your tire & inner tube instantly.", fill=ICE, font=sub_font)

    # 100% Offline badge pill (auto-sized with exact textbbox, opaque dark cobalt fill)
    pill_text = "100% Offline  ·  Zero Cloud"
    tb = draw.textbbox((0, 0), pill_text, font=pill_font)
    tw, th = tb[2] - tb[0], tb[3] - tb[1]
    pad_x, pad_y = 22, 12
    px0, py0 = 64, 368
    px1, py1 = px0 + tw + pad_x * 2, py0 + th + pad_y * 2
    draw.rounded_rectangle((px0, py0, px1, py1), radius=(py1 - py0) // 2, fill=COBALT_DARK, outline=ICE, width=1)
    draw.text((px0 + pad_x - tb[0], py0 + pad_y - tb[1]), pill_text, fill=PURE_WHITE, font=pill_font)

    # Real app screenshot framed cleanly on the right
    if hero_screenshot and hero_screenshot.is_file():
        shot = Image.open(hero_screenshot).convert("RGBA")
        target_w = 290
        aspect = shot.height / shot.width
        target_h = int(round(target_w * aspect))
        shot = shot.resize((target_w, target_h), Image.Resampling.LANCZOS)

        # Crop bottom slightly to fit cleanly inside 500px height with top margin
        crop_h = min(target_h, H - 52)
        shot = shot.crop((0, 0, target_w, crop_h))

        px = 655
        py = 36
        # Phone bezel frame
        bezel = 10
        draw.rounded_rectangle(
            (px - bezel, py - bezel, px + target_w + bezel, py + crop_h + bezel),
            radius=32,
            fill=(0x16, 0x18, 0x1D, 255),
            outline=(0x7A, 0xB2, 0xFF, 180),
            width=2,
        )
        shot_mask = Image.new("L", (target_w, crop_h), 0)
        ImageDraw.Draw(shot_mask).rounded_rectangle((0, 0, target_w - 1, crop_h - 1), radius=24, fill=255)
        img.paste(shot, (px, py), shot_mask)

    return img.convert("RGB")


def resolve_screenshot(filename: str) -> Path | None:
    for base in (PREVIEW_DIR, COMMITTED_DIR):
        p = base / filename
        if p.is_file():
            return p
    return None


def fit_play_store_aspect(im: Image.Image) -> Image.Image:
    """Google Play requires phone screenshot aspect ratio <= 2:1 (max_dim <= 2 * min_dim).
    If taller than 2:1, gently pad left/right with the screen's own background color so
    zero UI content is ever cropped."""
    rgb = im.convert("RGB")
    w, h = rgb.size
    if h <= w * 2:
        return rgb
    target_w = math.ceil(h / 2)
    edge_bg = rgb.getpixel((0, h - 1))
    canvas = Image.new("RGB", (target_w, h), edge_bg)
    canvas.paste(rgb, ((target_w - w) // 2, 0))
    return canvas


def prepare_assets(also_copy_to_docs: bool = False) -> dict[str, list[Path]]:
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    icon_path = OUT_DIR / "icon.png"
    render_wheel_icon(512).save(icon_path, format="PNG")

    hero = resolve_screenshot("06-show-mechanic.png")
    feature_path = OUT_DIR / "feature-graphic.png"
    render_feature_graphic(hero).save(feature_path, format="PNG")

    if also_copy_to_docs and COMMITTED_DIR.is_dir():
        render_wheel_icon(512).save(COMMITTED_DIR / "app-icon.png", format="PNG")
        render_feature_graphic(hero).save(COMMITTED_DIR / "feature-graphic.png", format="PNG")

    screenshots: list[Path] = []
    for name in PHONE_SCREENSHOTS:
        src = resolve_screenshot(name)
        if src is None:
            print(f"Warning: screenshot {name} not found, skipping", file=sys.stderr)
            continue
        dst = OUT_DIR / name
        fit_play_store_aspect(Image.open(src)).save(dst, format="PNG")
        screenshots.append(dst)

    return {
        "icon": [icon_path],
        "featureGraphic": [feature_path],
        "phoneScreenshots": screenshots,
    }


def upload_changed_images(assets: dict[str, list[Path]]) -> None:
    sa_json = os.environ.get("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON", "").strip()
    if not sa_json:
        print("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON is not set; skipping Play Store image sync.")
        return

    import requests
    from google.auth.transport.requests import Request
    from google.oauth2 import service_account

    info = json.loads(sa_json)
    client_email = info.get("client_email", "<unknown>")
    print(f"Authenticating as service account: {client_email}")
    creds = service_account.Credentials.from_service_account_info(
        info,
        scopes=["https://www.googleapis.com/auth/androidpublisher"],
    )
    creds.refresh(Request())
    headers = {"Authorization": f"Bearer {creds.token}"}
    base_url = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE_NAME}"
    upload_base = f"https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PACKAGE_NAME}"

    # 1. Create edit
    r = requests.post(f"{base_url}/edits", headers=headers, json={}, timeout=30)
    r.raise_for_status()
    edit_id = r.json()["id"]
    print(f"Opened Google Play edit {edit_id} for {PACKAGE_NAME}")

    any_changed = False
    for image_type, files in assets.items():
        if not files:
            continue
        local_hashes = [sha256_file(f) for f in files]

        # Fetch currently live image hashes on Google Play
        list_url = f"{base_url}/edits/{edit_id}/listings/{LANGUAGE}/{image_type}"
        lr = requests.get(list_url, headers=headers, timeout=30)
        lr.raise_for_status()
        remote_images = lr.json().get("images", [])
        remote_hashes = [img.get("sha256", "") for img in remote_images]

        if local_hashes == remote_hashes:
            print(f"  [UNCHANGED] {image_type}: {len(files)} image(s) already match Google Play")
            continue

        print(f"  [UPDATING]  {image_type}: {len(remote_hashes)} remote -> {len(local_hashes)} new image(s)")
        any_changed = True

        # Clear existing images of this type so order & count match exactly
        dr = requests.delete(list_url, headers=headers, timeout=30)
        if dr.status_code not in (200, 204, 404):
            dr.raise_for_status()

        for path in files:
            up_url = f"{upload_base}/edits/{edit_id}/listings/{LANGUAGE}/{image_type}?uploadType=media"
            up_headers = {**headers, "Content-Type": "image/png"}
            payload = path.read_bytes()
            for attempt in range(1, 4):
                ur = requests.post(up_url, headers=up_headers, data=payload, timeout=60)
                if ur.status_code >= 500 and attempt < 3:
                    print(f"    Transient HTTP {ur.status_code} uploading {path.name}; retrying ({attempt}/3)...")
                    continue
                if not ur.ok:
                    print(f"ERROR uploading {path.name} (HTTP {ur.status_code}):\n{ur.text}", file=sys.stderr)
                ur.raise_for_status()
                break
            print(f"    Uploaded {path.name} ({path.stat().st_size // 1024} KB)")

    if any_changed:
        cr = requests.post(f"{base_url}/edits/{edit_id}:commit", headers=headers, timeout=30)
        if cr.status_code in (400, 403):
            print(
                f"Commit returned HTTP {cr.status_code}; retrying with changesNotSentForReview=true..."
            )
            cr = requests.post(
                f"{base_url}/edits/{edit_id}:commit",
                headers=headers,
                params={"changesNotSentForReview": "true"},
                timeout=30,
            )
        if not cr.ok:
            print(
                f"ERROR: Google Play edit commit failed (HTTP {cr.status_code}):\n{cr.text}",
                file=sys.stderr,
            )
            if cr.status_code == 403:
                print(
                    f"HINT: Verify '{client_email}' has 'Manage store presence' enabled for "
                    f"{PACKAGE_NAME} in Google Play Console -> Users and permissions "
                    "(new Play Console permission changes can also take a few minutes to propagate).",
                    file=sys.stderr,
                )
            cr.raise_for_status()
        print(f"Committed Google Play edit {edit_id} with updated store listing images.")
    else:
        requests.delete(f"{base_url}/edits/{edit_id}", headers=headers, timeout=30)
        print("All Play Store listing images are already up to date; no edit committed.")


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate & sync Sidewall Play Store images")
    parser.add_argument("--upload", action="store_true", help="Upload changed images to Google Play")
    parser.add_argument("--sync-docs", action="store_true", help="Also write app-icon.png and feature-graphic.png to docs/previews/")
    args = parser.parse_args()

    assets = prepare_assets(also_copy_to_docs=args.sync_docs)
    for image_type, files in assets.items():
        print(f"{image_type}: {len(files)} file(s)")
        for f in files:
            im = Image.open(f)
            print(f"  - {f.name} ({im.width}x{im.height}, sha256={sha256_file(f)[:12]}...)")

    if args.upload:
        upload_changed_images(assets)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
