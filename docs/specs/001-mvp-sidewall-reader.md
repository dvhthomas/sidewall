# Spec 001: On-Device Bike Tire Sidewall Reader & Inner Tube Matcher (MVP)

- **Status**: `SHIPPED`
- **Date**: 2026-12-22
- **Target Platforms**: Android (Pixel first, minSdk 26) with pure-Kotlin KMP-ready `:core-tire`

## Goal
Let a cyclist point their Pixel camera (or pick a gallery/test photo) at any bicycle tire sidewall—including faint raised black-on-black molded rubber—and immediately learn their canonical tire size, equivalent French/Imperial labels, sizing-trap warnings, compatible bike-shop inner tubes, and valve type guide, running 100% locally on-device.

## Decisions
- Decision (2026-12-22): Build native Kotlin on Android (Pixel first) while keeping `:core-tire` 100% pure Kotlin with zero `android.*` dependencies so iOS/Kotlin Multiplatform sharing is clean later.
- Decision (2026-12-22): Split vision reading from tire math — on-device AI only transcribes literal sidewall markings, while `:core-tire` deterministically computes ETRTO/ISO, French, Imperial, fractional warnings, and inner tube compatibility.
- Decision (2026-12-22): Support three pluggable local readers (`GeminiNanoReader` via Pixel AICore, `LiteRtLmReader` for local `.litertlm` multimodal models, and bundled `MlKitOcrReader`) paired with tiled CLAHE + unsharp mask contrast enhancement (`ImageEnhancer`) for embossed rubber.
- Decision (2026-12-22): Bundle 14 real open-licensed Wikimedia Commons tire photos spanning EASY, MEDIUM, HARD, VERY_HARD, and NEGATIVE/PSI-trap cases as canonical tests in both `fixtures/sidewall/` and the in-app Validation Bench.
- Decision (2026-12-22): Enforce 100% offline privacy by prohibiting `android.permission.INTERNET` in `AndroidManifest.xml`.

## Non-Goals (v0.1.0)
- Training a custom fine-tuned vision model (deferred until Pixel Validation Bench scorecard on real embossed photos proves off-the-shelf local VLMs fall short or APK/model size requires it).
- Saved "My Bikes" garage persistence or cloud sync.
- iOS `.ipa` packaging (deferred until Pixel validation succeeds).

## Acceptance Criteria
1. **Multi-standard sidewall parsing**
   - **Example**: `28-622 / 700x28C` → ISO `28-622`, French `700×28C`, Tube `700 × 25–32c`
   - **Proven by**: `SidewallParserTest`
2. **Notorious sizing traps caught explicitly**
   - **Example**: `26 x 1 3/8` → ISO `37-590` with Schwinn `597` caution; `28 x 1 1/2` → ISO `40-635` (700B Roadster, NOT 700C); `20 x 1 3/8` → ISO `451` (NOT BMX `406`); `16 x 1 3/8` → ISO `349` (Brompton, NOT kids `305`)
   - **Proven by**: `SidewallParserTest`
3. **Zero false positives on pressure or mold codes**
   - **Example**: `REC. PRESSURE: TUBETYPE 2.0 BAR (29 PSI)` → `primaryTire = null`, `maxPsi = 29`; `26 X 1.90 UB-64-2` → `48-559` (ignores `UB-64-2`)
   - **Proven by**: `SidewallParserTest` + `fixtures/sidewall/manifest.json`
4. **Canonical 14-photo fixture validation & in-app benchmark**
   - **Example**: All 14 fixtures load from `fixtures/sidewall/manifest.json` and `app/src/main/assets/samples/manifest.json`, with attribution in `fixtures/sidewall/ATTRIBUTIONS.md`
   - **Proven by**: `SidewallParserTest.validates every canonical fixture in fixtures_sidewall_manifest` + `./scripts/verify.sh`
5. **Installable Pixel Debug APK with 100% offline guarantee**
   - **Example**: `./scripts/verify.sh` builds `app-debug.apk`, passes JaCoCo coverage and Android Lint, and verifies zero `INTERNET` permission
   - **Proven by**: `./scripts/verify.sh` (`build/evidence/latest-report.md`)

## Must Not Break
- Pure Kotlin `:core-tire` (0 `android.*` imports)
- Zero `INTERNET` permission in `AndroidManifest.xml`
- `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch
- All 14 canonical fixtures passing
