# Sidewall

**Point your phone at any bike tire sidewall and instantly know what tire you have and what inner tube to buy.**

![Sidewall feature banner](docs/previews/feature-graphic.png)

Bicycle tire sizing is famously messy: the same wheel can be labeled in ISO/ETRTO (`37-622`), French (`700×35C`), or Imperial (`28 × 1⅝ × 1⅜`), while nearly identical-looking numbers mean completely incompatible rims (`26 × 1.75` is ISO `559 mm`, `26 × 1⅜` is `590 mm` or vintage Schwinn `597 mm`, and `28 × 1½` is `635 mm` Roadster—*not* `700C`). On top of that, most sidewalls have tiny, low-contrast black-on-black raised rubber lettering that's painful to squint at in a dim garage or bike-shop aisle.

> **New here?** See the **[Operations Manual](docs/OPERATIONS.md)** for setup, testing, release APK signing, Pixel/emulator installation, and agent workflows.

---

## Screenshots

All screenshots below are rendered directly from the real Jetpack Compose app screens (`docs/previews/`):

| Welcome | Bike → Tire → Inner Tube | Guided Valve & Stem Picker |
| :---: | :---: | :---: |
| ![Welcome screen](docs/previews/00-welcome-first-run.png) | ![Bike to inner tube setup card](docs/previews/06-show-mechanic.png) | ![Valve and Presta stem length picker](docs/previews/09-scan-flow-step2-valve-light.png) |

| Shop Online (Tubes & Tires) | My Bikes | Dark Mode |
| :---: | :---: | :---: |
| ![Shop Online store picker](docs/previews/11-shop-online-sheet.png) | ![My Bikes garage](docs/previews/05-garage-my-bikes.png) | ![Dark mode setup card](docs/previews/10-unified-bike-to-tube-dark.png) |

---

## What the App Does

1. **Camera Designed for Embossed Rubber**
   - Live CameraX viewfinder with a horizontal sidewall alignment strip, tap-to-focus, zoom slider, and a **flashlight toggle** with raking-light guidance (angling light sideways casts shadows across raised black-on-black letters).
   - Built-in **tiled CLAHE + unsharp mask contrast filter** (`ImageEnhancer`) boosts faint molded rubber before reading—and lets you toggle **Original ↔ CLAHE Enhanced** on screen to verify what the reader saw.
   - Also supports picking a photo from your gallery, typing a marking manually, or fixing a single OCR typo with one tap.

2. **100% On-Device Vision Reading (Zero Cloud, Zero `INTERNET` Permission)**
   - Your photos never leave your phone—`AndroidManifest.xml` declares **no `INTERNET` permission** at all.
   - Pluggable local readers: **Pixel Gemini Nano** (built-in via Android AICore), **LiteRT-LM** (for user-imported local `.litertlm` models like Gemma 4 E2B / Gemma 3n), and **bundled 3-pass ML Kit OCR** (works offline out of the box on any Android 8+ phone or emulator).

3. **Deterministic Bike-Mechanic Sizing & Inner Tube Matcher (`:core-tire`)**
   - AI only transcribes literal text off the rubber; all sizing math runs deterministically in a pure-Kotlin (KMP-ready) engine so the app never hallucinates a tube size:
     - **Canonical ISO / ETRTO** width & bead-seat diameter (`28-622`, `47-559`, `40-635`, `37-590`, etc.)
     - **All equivalent labels**: French (`700C`, `700B`, `650B`, `650C`, `650A`, `600A`, `500A`), Imperial decimal & fractional, European 3-part fractional, and Euro cyclocross (`28"×33`)
     - **Compatible bike-shop inner tube boxes** (including cross-fits like `29er ↔ 700C`, `27.5" ↔ 650B`, and `27" ↔ 700C`)
     - **High-contrast sizing-trap warnings** (`26 × 1⅜` 590 vs. Schwinn 597, `28 × 1½` 635 ≠ 700C, `20 × 1⅜` 451 ≠ BMX 406, `16 × 1⅜` 349 Brompton ≠ kids 305)
     - **Pressure rating** (PSI & BAR) and a **Presta / Schrader / Dunlop valve guide** (with rim-hole sizes and aero stem length tips)

4. **Built-In Canonical Validation Bench (14 Real Tire Photos)**
   - Bundles 14 real open-licensed Wikimedia Commons tire photos (from crisp printed `700×28C` to dirty black-on-black `26 X 1.90` & `52-559` plus false-positive `29 PSI` and mold-code traps). Tap **Test (14) → Run All** inside the app to benchmark local engines on your phone or emulator.

---

## Documentation & Operations

- **[Operations Manual](docs/OPERATIONS.md)** — Complete step-by-step guide: local setup, testing, release APK signing, GitHub Releases, Pixel & emulator installation, on-device AI models, and adding test photos.
- **[Agent Operating Manual](AGENTS.md)** — Agent-agnostic workflow: owner interview → approved spec → red-green TDD build → clean-room blind reviewer sessions → machine-verified evidence report.
- **[Baseline Spec 001](docs/specs/001-mvp-sidewall-reader.md)** — MVP acceptance criteria and invariants.
- **[Fixture Attributions](fixtures/sidewall/ATTRIBUTIONS.md)** — Licenses and Wikimedia Commons credits for all 14 canonical tire photos.

---

## Quick Start

```bash
./scripts/setup-hooks.sh    # One-time after clone: wire pre-commit verification gate
./scripts/test.sh           # Unit + 14 canonical fixture tests + JaCoCo coverage gate + invariants
./scripts/build.sh          # Android Lint + installable debug APK
./scripts/build-release.sh  # Signed release APK (uses GitHub Secrets or gitignored keystore.properties)
./scripts/verify.sh         # Full verification + generates build/evidence/latest-report.{md,json}
```

---

## Project Layout

```
sidewall/
├── core-tire/              # Pure Kotlin (zero Android deps — KMP-ready for future iOS)
├── app/                    # Android app (Jetpack Compose, Material 3, CameraX, on-device AI)
├── fixtures/sidewall/      # 14 canonical open-licensed tire photos + manifest.json + ATTRIBUTIONS.md
├── scripts/                # Cross-platform test, build, release, verification, & review-packet scripts
└── docs/
    ├── OPERATIONS.md       # Complete setup, release, install, and maintenance runbook
    ├── specs/              # Versioned feature specs with Example / Proven-by criteria
    └── agents/             # Agent-agnostic interview, workflow, clean-room isolation, & role charters
```

---

## License

[MIT](LICENSE)
