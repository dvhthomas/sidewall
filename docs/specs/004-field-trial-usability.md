# Spec 004: Field-Trial Usability — Measurement Flipper, Shop Card Share, Photo Re-Scan & Input Polish

- **Status**: `APPROVED`
- **Date**: 2026-12-29
- **Target Platforms**: Android (Pixel) / `:core-tire` (KMP-ready)

## Goal
Address four high-friction usability gaps surfaced during multi-bike field testing:
1. Let riders flip the primary displayed measurement system (`French` / `Imperial` / `ISO (mm)`) on Scan Result and Shop Card—syncing the Tube to Buy box label and pressure unit (`PSI` / `BAR`) while keeping all equivalent labels and all captured sidewall markings visible and remembering the preferred system across sessions.
2. Replace the missing user-facing Share flow with a one-tap **Share** action on Shop Card, Scan Result, and Bike Detail that sends a rendered high-contrast Shop Card PNG alongside copyable shop/buying text via Android's native Share Sheet (100% offline).
3. Allow riders who switch to a better on-device AI model to **Re-scan** any saved bike photo in Bike Detail and review a non-destructive **Current vs. New Scan** comparison before choosing to update the saved wheel record or keep the existing one.
4. Polish text input dialogs so bike/wheelset/rim names auto-capitalize the first letter and dialog `OutlinedTextField` boxes maintain stable height without shrinking when typing begins.

## Decisions
- Decision (2026-12-29): Provide an on-card pill toggle on both `ResultScreen` (`YOUR TIRE` card) and `ShowMechanicScreen` (Shop Card) to switch between `French` (shown only when the rim BSD has a French family), `Imperial`, and `ISO (mm)`. The toggle also updates the `TUBE TO BUY` primary label and pressure display (`PSI` vs `BAR`), keeps non-selected equivalents visible underneath, displays all `parsedMarkings` captured from the sidewall, and persists the user's preferred `MeasurementSystem` locally via `SharedPreferences`.
- Decision (2026-12-29): One-tap **Share** button on `ShowMechanicScreen`, `ResultScreen`, and `BikeDetailScreen` shares a rendered high-contrast Shop Card PNG (`EXTRA_STREAM` via `FileProvider` from `cacheDir/exports/`) together with the structured shop checklist + online search terms/URL (`EXTRA_TEXT`) in a single `ACTION_SEND` intent. The existing privacy-safe training sample `.zip` export remains separate.
- Decision (2026-12-29): Tapping **Re-scan** on a saved Tire or Wheel Rim photo in `BikeDetailScreen` runs the currently selected AI engine on the saved photo file without duplicating the image, then displays a **Current vs. New Scan** comparison dialog where the user explicitly chooses **Update bike record** (updating the matching wheel spec in place, with wheel selector if multiple wheels exist) or **Keep existing**.
- Decision (2026-12-29): All bike name and wheelset/rim label `OutlinedTextField` inputs use `KeyboardCapitalization.Sentences` and concise single-line labels/placeholders (with examples moved to `supportingText` where needed) so the box height never shrinks when the user starts typing.
- Decision (2026-12-29): All measurement formatting, tube unit presentation, pressure unit formatting, and rescan diff summary logic live in pure Kotlin `:core-tire` (zero Android imports). App remains 100% offline with zero `INTERNET` permission.

## Non-Goals
- Adding cloud sync, online price fetching, or network-backed sharing.
- Replacing or removing the existing EXIF-stripped training sample `.zip` exporter.
- Automatically overwriting saved bike records on re-scan without user confirmation.
- Adding a Settings-only global unit toggle that removes the quick on-card flipper.

## Acceptance Criteria

1. **Measurement System Flipper (`:core-tire` + UI)**
   - **Example**: Tire `35-622` (`700×35C`) with `parsedMarkings = ["35-622", "700x35C"]` and pressure `50–85 PSI / 3.5–5.9 BAR`:
     - Available systems: `[FRENCH, IMPERIAL, ISO]`
     - In `FRENCH`: hero `700×35C`, subtitle includes `35-622` & `28 × 1.4"`, tube `700 × 28–38c`, pressure `50–85 PSI`
     - In `IMPERIAL`: hero `28 × 1.4"`, subtitle includes `700×35C` & `35-622`, tube shows inch-formatted range (e.g. `28 × 1.10–1.50"` or `29 × 1.75–2.125"` for wide 622), pressure `50–85 PSI`
     - In `ISO`: hero `35-622`, subtitle includes `700×35C` & `28 × 1.4"`, tube `28/38-622`, pressure `3.5–5.9 BAR` (or converted from PSI if BAR wasn't stamped)
   - **Example (no French family)**: Tire `50-559` (`26 × 2.0"`):
     - Available systems: `[IMPERIAL, ISO]` (French omitted; selecting `FRENCH` falls back cleanly to `IMPERIAL` for display)
   - **Persistence**: Selected `MeasurementSystem` persists across app restarts in `SharedPreferences` and stays synced between `ResultScreen` and `ShowMechanicScreen`.
   - **Captured Markings**: All `analysis.parsedMarkings` are visible in the details drawer (and summarized when multiple markings were read).
   - **Proven by**: `TireDisplayFormatterTest`, `MechanicCardFormatterTest`, `./scripts/verify.sh`

2. **Shop Card Share (PNG + Copyable Text)**
   - **Example**: Tapping **Share** on `ShowMechanicScreen`, `ResultScreen`, or a saved wheel on `BikeDetailScreen` renders a high-contrast PNG card to `cacheDir/exports/sidewall_card_*.png` (pruning old exports), builds a `FileProvider` `ACTION_SEND` intent with `type = "image/png"`, `EXTRA_STREAM = uri`, `EXTRA_TEXT = shopChecklist + shopping query/URL`, `FLAG_GRANT_READ_URI_PERMISSION`, and opens Android's Share Sheet.
   - **Proven by**: `ShopCardShareTest` (pure text/payload builder in `:core-tire` + Android unit test for `ShopCardRenderer` / `ShopCardSharer`), `./scripts/verify.sh`

3. **Re-scan Saved Bike Photo with Comparison Dialog**
   - **Example**: In `BikeDetailScreen`, tapping **Re-scan** on a saved `TIRE_SIDEWALL` or `WHEEL_RIM` photo runs the currently selected `ReaderEngine` on that saved photo file, computes a structured `RescanComparison` (current saved wheel summary vs. newly detected tire/rim summary, engine name, and whether anything changed), and opens a comparison dialog with **Update bike record** and **Keep existing**. Confirming **Update** updates the selected `WheelSpecRecord` in place (preserving bike photos without creating duplicates) and shows a confirmation toast.
   - **Proven by**: `RescanComparisonTest` in `:core-tire`, `BikeGarageRepository` update test, `./scripts/verify.sh`

4. **Text Field Auto-Capitalization & Stable Height**
   - **Example**: All bike name and wheelset/rim label `OutlinedTextField` controls in `SaveToBikeDialog`, `BikeDetailScreen`, and `ShowMechanicScreen` specify `KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)`, single-line `label` (`maxLines = 1`), concise single-line `placeholder` (or `supportingText` for examples), and stable height when transitioning from empty to non-empty text.
   - **Proven by**: Code inspection, Android Lint (`0 errors`), `./scripts/verify.sh`

## Challenges (Pre-Build Adversarial Review)
- **Architect**: Keep all unit conversion, tube label formatting, pressure BAR/PSI formatting, share text formatting, and rescan diff modeling strictly inside `:core-tire` so `:app` only handles Compose UI, Android `Canvas` PNG rendering, `SharedPreferences`, and `FileProvider` intent creation. Ensure `ShopCardRenderer` recycles intermediate bitmaps if any and writes atomically to `cacheDir/exports/`.
- **Tester / QA**: Test tires with and without French families (622, 584, 559, 406, 630, 590), tires with only PSI (must convert to BAR cleanly when ISO selected) and only BAR (must convert to PSI when Imperial/French selected), wide 622 tires (`29er` vs `28"`), rescan returning no match / rim-only match / identical match / improved match, and multi-wheel bikes (Front + Rear).
- **Designer / UX**: Keep the unit flipper compact (Material 3 segmented/filter pills with ≥ 48dp touch target height) so it fits cleanly on narrow 360dp phones without wrapping awkwardly. Ensure Share PNG is legible in both light/dark messaging apps (solid crisp card background, high contrast). Ensure Re-scan comparison dialog clearly flags if the new scan found *less* info or no match so the user never accidentally downgrades a good record.
- **Security**: Share PNG must be written only under `cacheDir/exports/` (already covered by `FileProvider` paths and pruned/cleared alongside exports), never contain EXIF metadata, and use `FLAG_GRANT_READ_URI_PERMISSION` with `ClipData.newRawUri`. Verify zero `INTERNET` permission and no file path traversal in generated export filenames.

## Must Not Break
- Pure Kotlin `:core-tire` (`KMP_PURE_CORE`)
- Zero `INTERNET` permission (`OFFLINE_NO_INTERNET_PERMISSION`)
- `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch
- All 14+ canonical fixtures in `fixtures/sidewall/manifest.json`
