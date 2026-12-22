# Sidewall

An on-device AI bicycle tire sidewall reader and inner tube compatibility finder for Android (Pixel-first, built in Kotlin with a platform-independent `:core-tire` module ready for future Kotlin Multiplatform / iOS support).

Point your phone at printed or faint raised black-on-black molded rubber markings on any bike tire to decode:

- Canonical **ISO / ETRTO** size (e.g., `28-622`, `47-559`, `40-635`, `37-590`)
- Equivalent **French** (`700×28C`, `650B`, `650C`, `650A`, `700B`) and **Imperial** (`26 × 1.90`, `26 × 1⅜`, `27 × 1¼`, `28 × 1½`, `27.5 × 2.25`, `29 × 2.2`, `28"×33`) names
- Exact **inner tube box sizes** to buy at a bike shop (including cross-compatible aliases like `29er ↔ 700C`, `27.5" ↔ 650B`, and `27" ↔ 700C`)
- Explicit **sizing-trap warnings** (`26 × 1⅜` ISO 590 vs. vintage Schwinn 597; `28 × 1½` ISO 635 Roadster ≠ 700C; `20 × 1⅜` ISO 451 ≠ BMX 406; `16 × 1⅜` ISO 349 Brompton ≠ kids 305)
- **Sidewall pressure rating** (PSI / BAR) and a **Presta / Schrader / Dunlop valve guide**

---

## Architecture

```
sidewall/
├── core-tire/              # Pure Kotlin (zero Android deps — KMP-ready)
│   ├── TireModels.kt       # Domain types + CanonicalFixture schema
│   ├── TireStandards.kt    # ISO 5775 / ETRTO bead-seat table + valve guide
│   ├── SidewallParser.kt   # Multi-standard parser, OCR cleanup, trap/mold-code rejection
│   └── InnerTubeMatcher.kt # Real-world bike shop tube matcher
├── app/                    # Android app (Jetpack Compose, Material 3, CameraX)
│   ├── vision/
│   │   └── ImageEnhancer.kt          # Tiled CLAHE + unsharp mask for embossed black rubber
│   ├── ai/
│   │   ├── SidewallReader.kt         # Pluggable 100%-local vision reader contract
│   │   ├── GeminiNanoReader.kt       # Pixel built-in Gemini Nano via ML Kit GenAI Prompt API (AICore)
│   │   ├── LiteRtLmReader.kt         # Local .litertlm multimodal VLM (Gemma 4 E2B / Gemma 3n)
│   │   ├── MlKitOcrReader.kt         # Instant bundled 3-pass ML Kit OCR fallback
│   │   └── SidewallReaderCoordinator.kt
│   ├── data/
│   │   └── SampleFixtureRepository.kt # Loads canonical test suite from assets/samples/
│   └── ui/
│       ├── CameraScreen.kt           # Viewfinder strip guide, zoom, tap-to-focus, torch raking-light tip
│       ├── ResultScreen.kt           # Tire/tube breakdown, CLAHE toggle, typo editor, valve guide
│       ├── ValidationBenchSheet.kt   # Run all 14 canonical photos on-device & view scorecard
│       └── EngineSettingsSheet.kt    # Switch engines, download Gemini Nano, or import .litertlm
└── fixtures/sidewall/      # 14 canonical open-licensed tire photos + manifest.json + ATTRIBUTIONS.md
```

### Why AI + Deterministic Rules?
On-device vision models only transcribe characters off the rubber (`28-622`, `26 x 1 3/8`, `45-70 PSI`). All bead-seat diameter math, French/Imperial conversions, ambiguity warnings, and inner tube matching run deterministically in `:core-tire` so the app never hallucinates a tube size.

---

## Canonical Validation Suite (14 Real Photos)

`fixtures/sidewall/` (also bundled in `app/src/main/assets/samples/`) contains 14 open-licensed Wikimedia Commons tire photos spanning:

- **EASY**: High-contrast printed `28-622 / 700x28C` and `23-622 / 700x23C`, plus curved multi-notation `37-622 (28 x 1⅝ x 1⅜ - 700 x 35C)`, `40-635 (28 x 1½ - 700 x 38B)`, and `47-622 (28 x 1.75 - 700 x 45C)`
- **MEDIUM**: Full-wheel outdoor `47-559 26x1.75` and angled cyclocross `28"x33`
- **HARD / VERY HARD**: Embossed cream-on-cream `47-622 [28 x 1.75] 3.0-5.0 bar, 45-70 psi`, black-on-black `26 X 1.90 UB-64-2` (mold code trap), scuffed black-on-black `26 x 2.00` and `52-559`, and faint corner `40-622`
- **NEGATIVE**: Embossed `ROTATION / MADE IN GERMANY` (no size) and `2.0 BAR (29 PSI)` (must NOT mistake `29 PSI` for a 29" wheel!)

Open the app on your Pixel and tap **Test (14) → Run All** to benchmark **Auto**, **Gemini Nano**, **LiteRT-LM**, and **ML Kit OCR** directly on your phone.

---

## Build, Test & Install on Your Pixel

All commands are simple cross-platform scripts (the same one-liners run in GitHub Actions):

```bash
# One-time after clone: wire local pre-commit hook
./scripts/setup-hooks.sh

# Run all unit tests, canonical 14-photo fixture tests, JaCoCo coverage gate, and invariants
./scripts/test.sh

# Run Android Lint + build installable debug APK (app/build/outputs/apk/debug/app-debug.apk)
./scripts/build.sh

# Full verification + generate build/evidence/latest-report.{md,json}
./scripts/verify.sh
```

### Building a Signed Release APK for Your Phone

```bash
# 1. One-time: create your personal gitignored release.keystore + keystore.properties
./scripts/init-keystore.sh

# 2. Build a signed, installable release APK -> build/release/sidewall-0.1.0-release.apk
./scripts/build-release.sh

# 3. Install on your Pixel over USB / Wireless Debugging (or copy the APK to your phone and tap it)
adb install -r build/release/sidewall-0.1.0-release.apk
```

To build signed release APKs automatically on GitHub Releases whenever you push a `v*` tag, add the 4 `ANDROID_KEYSTORE_*` secrets printed by `./scripts/init-keystore.sh` in your repository settings.

### Using Local VLM Models on Pixel
- **Pixel 9 / 10 / 11+ (Gemini Nano via AICore)**: Works out of the box with zero extra APK size. Tap the engine pill at the top-left of the camera screen to check AICore status or trigger the one-time Gemini Nano download.
- **LiteRT-LM (Gemma 4 E2B / Gemma 3n)**: Download a multimodal `.litertlm` file from Hugging Face (`litert-community`) onto your phone, then open the engine pill and tap **Import local .litertlm model file**.
- **ML Kit OCR**: Bundled directly in the APK and runs immediately on any Android 8+ phone (3 passes: raw + CLAHE-enhanced + cropped strip).

---

## License

[MIT](LICENSE)
