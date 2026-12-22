# Spec 002: Guided Tire & Rim Hunt, My Bikes Garage, and Show-Mechanic Card

- **Status**: `APPROVED`
- **Date**: 2026-12-22
- **Target Platforms**: Android (Pixel) / `:core-tire` (KMP-ready)

## Goal

Help everyday riders who are unfamiliar with bicycle tire standards go from a flat tire or an uncertain bike-shop visit to buying the exact right inner tube or replacement tire. Sidewall guides riders on how to find and reveal hard-to-read sidewall text (with a wheel-rim fallback when tire markings are gone), lets them save named bikes for themselves and family members ("Peter's bike", "My green bike") with attached tire, rim, or tube-box photos, and displays a one-tap "Show Mechanic" card they can pull up in a shop without bringing the bike.

## Decisions

- Decision (2026-12-22): **Offline-first, zero-login-wall guarantee (permanent).** Installing and opening Sidewall works completely offline with zero account required—riders can immediately point the camera at a tire and get canonical size and compatible inner-tube recommendations on first launch. Spec 002 keeps `:app` at zero `INTERNET` permission. Local garage records use stable UUIDs, schema versioning, and `updatedAtEpochMs` timestamps behind a clean repository interface so Milestone 003 can add **strictly optional** social login for cross-device backup without ever gating core scanning or local bike storage.
- Decision (2026-12-22): **Guided Tire Hunt.** The camera and failed/uncertain scan flows provide clear, beginner-friendly guidance explaining what sidewall markings look like (showing real printed vs. faint black-on-black embossed examples) plus practical field tips: spin the wheel slowly, check the other tire (front vs. rear), and wipe dusty raised rubber with a wet finger to boost contrast.
- Decision (2026-12-22): **Wheel Rim Fallback.** When tire sidewall markings are worn off or absent, the app guides the rider to scan or enter markings stamped on the wheel rim (e.g., `622x19c`, `ETRTO 559-21`, `584×25`). `:core-tire` parses rim markings to lock in the canonical Bead Seat Diameter (BSD) and compatible inner-tube diameters while explicitly warning that exact tire width must still be confirmed visually or with a quick ruler check.
- Decision (2026-12-22): **My Bikes (Multi-Bike Garage).** Riders can save, rename, edit, and delete named bike profiles (e.g., `"Peter's bike"`, `"My green bike"`) stored locally on-device. Each bike supports front and rear wheel slots (or a single matched pair), valve type (Presta/Schrader/Dunlop), compatible tube/tire summary, and attached photos tagged by kind (`SIDEWALL`, `RIM`, or `TUBE_BOX`).
- Decision (2026-12-22): **Show Mechanic & Shopping Card.** Both fresh scan results and saved bikes offer a one-tap, high-contrast "Show Mechanic" view designed to be handed across a bike-shop counter—showing canonical ISO/ETRTO size, common French/Imperial labels, valve type, compatible inner-tube box ranges, compatible replacement tire widths, sizing-trap warnings, **the saved tire/rim/tube-box photos right on screen** (so the mechanic can verify visually), and a one-tap **"Copy Shopping Spec"** button (exact search string for local bike shops or online retailers while keeping `:app` at zero `INTERNET` permission).
- Decision (2026-12-22): **Offline-Safe Training Sample Export.** Any saved photo (sidewall, rim, or tube box) can be optionally exported via Android's native Share Sheet (`FileProvider`) with all EXIF/GPS metadata stripped and a JSON label sidecar attached, enabling future model training without requiring `INTERNET` permission or a backend in this milestone.
- Decision (2026-12-22): **Sheldon Brown Standards Alignment.** `:core-tire` expands its ISO/ETRTO table to include additional canonical Sheldon Brown bead-seat diameters (`520 mm`, `490 mm / 550A`, `587 mm / 700D`, `457 mm`, `369 mm`, `317 mm`) and explicit `24 × 1⅛"` (520 mm vs. 540 mm) trap warnings.
- Decision (2026-12-22): **Messy Real-World Text Heuristics & Pluggable Specialized Interpreter.** Real tire sidewalls rarely match clean standard formatting once weathered or read by OCR/VLM. `:core-tire` provides a multi-stage fuzzy/heuristic recovery layer (`SidewallHeuristics`) for OCR-garbled digits (`52-SS9`, `37-62Z`), missing/weird separators (`700c 28`, `29er 2.25`, `26x1-3/8`, `47 559`, `622x37`), and partial diameter clues (`"29er"`, `"27.5"`), tagging every result with `MatchConfidence` (`EXACT`, `HEURISTIC`, `DIAMETER_ONLY`) behind a pluggable `TireTextInterpreter` interface so a future fine-tuned local model can drop in cleanly.

## Non-Goals (Deferred to Future Milestones)

- **No camera-based valve stem length estimation.** A phone camera cannot measure millimetres on a stem. The rider taps the valve type and keeps a photo; stem length stays a human judgment from rim depth and how much stem shows.
- **Optional Social Login & Cloud Backup (Milestone 003)**: Strictly optional (and potentially paid/Pro) Google/Apple sign-in for cross-device syncing of My Bikes and photos when switching phones—never required for instant offline tire scanning or local bike storage (adds `INTERNET` permission and cloud backend only in Milestone 003).
- **Opt-In Crowdsourced Training Photo Upload (Milestone 003+)**: Server-side upload pipeline for anonymized training photos.
- **Bike-Shop Shelf Scanner (Stretch Goal / Phase 2)**: Live camera recognition of a bike-shop wall of inner-tube/tire boxes to identify brands and highlight compatible boxes on the rack.
- **iOS UI**: Only `:core-tire` remains KMP-ready pure Kotlin; iOS UI is deferred.

## Acceptance Criteria

1. **Wheel Rim Marking Parser (`:core-tire`)**
   - **Example**: Input `"ETRTO 622x19C ALLOY 6061"` → Output `RimSpec(beadSeatDiameterMm = 622, innerRimWidthMm = 19, matchedStandard = 700c / 29", recommendedTireWidthRangeMm = 28..62, widthConfirmed = false)` with compatible 700c / 29" inner tube diameter guidance and an explicit note that tire width was not confirmed from the rim.
   - **Proven by**: `RimMarkingParserTest` (covering `622x19c`, `559-21`, `584×25C`, `ETRTO 406x19`, negative/mold-code rejection) + `./scripts/verify.sh`.

2. **Expanded Sheldon Brown Tire Standards & `24 × 1⅛"` Trap (`:core-tire`)**
   - **Example**: Input `"24 x 1 1/8"` → Output `SidewallParseResult` flagging ambiguity between **520 mm** (24" fractional road/racing) and **540 mm** (24" wheelchair / Terry / Schwinn S-5) with a prominent sizing-trap warning; Input `"28-520"` → resolves unambiguously to 520 mm.
   - **Proven by**: `SidewallParserTest` & `InnerTubeMatcherTest` + `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch.

3. **Guided Tire Hunt & Rim Fallback UI (`:app`)**
   - **Example**: Tapping **"Where to look?"** on the camera screen (or hitting a failed/low-confidence read) opens an illustrated guide showing printed vs. embossed sidewall examples (using bundled sample images), actionable tips (spin wheel, check other tire, wipe with wet finger), and a one-tap **"Check wheel rim instead"** fallback flow.
   - **Proven by**: Pure state/guidance helper unit tests + Compose UI review + `./scripts/verify.sh`.

4. **My Bikes Local Garage with Sync-Ready Schema (`:core-tire` / `:app`)**
   - **Example**: User scans `"37-622"`, taps **Save to My Bikes**, names it `"Peter's bike"` (Front/Rear or Both, Presta valve), attaches the captured photo (`SIDEWALL`), and later adds a `TUBE_BOX` photo. Closing and reopening the app restores `"Peter's bike"` with its specs, compatible tubes, and photos intact.
   - **Proven by**: `BikeGarageRepositoryTest` (create/update/delete/corrupt-file resilience/UUID & timestamp stability) + `./scripts/verify.sh`.

5. **Show Mechanic & Shopping Card (`:app` & `:core-tire`)**
   - **Example**: From either a live scan result or `"Peter's bike"` in My Bikes, tapping **Show Mechanic** opens a clean, high-contrast full-screen card displaying `"37-622 (700 × 35c–38c)"`, valve type, top 2–3 bike-shop inner-tube box labels, compatible replacement tire size guidance, trap warnings, **attached tire/rim/tube-box photos right on screen**, and a one-tap **"Copy Shopping Spec"** button (e.g., `"Bike inner tube 700x35-43c (37-622) Presta valve"`) usable at any bike shop or online store without needing in-app internet access.
   - **Proven by**: Unit-tested `MechanicCardFormatter` in `:core-tire` + Designer clean-room review + `./scripts/verify.sh`.

6. **EXIF/GPS-Stripped Labeled Sample Export (`:app`)**
   - **Example**: User taps **Export Sample** on a saved bike photo → Sidewall re-encodes the image into app cache with EXIF/GPS metadata stripped, packages a small JSON label sidecar (parsed ETRTO, raw text, photo kind, no bike owner name unless opted in), and launches Android's Share Sheet via `FileProvider` with zero `INTERNET` permission.
   - **Proven by**: Unit test verifying JSON sidecar schema & EXIF-strip pipeline + Security clean-room review + `OFFLINE_NO_INTERNET_PERMISSION` invariant in `./scripts/verify.sh`.

## Challenges (Pre-Build Adversarial Review)

- **Architect**: Keep all rim-parsing math, recommended tire-width-for-rim-width ranges (ETRTO / Sheldon Brown table), bike/wheel domain models, and mechanic-card formatting in pure Kotlin `:core-tire`. Keep JSON file persistence, image downscaling, and `FileProvider` export strictly inside `:app` behind a clean `BikeGarageRepository` interface with stable UUIDs + `updatedAtEpochMs` so Milestone 003 cloud sync plugs in cleanly.
- **Tester / QA**: Rim stickers often contain confusing alloy codes (`6061-T6`, `7005`, `ERD 599`) right next to `622x19c`—must include adversarial tests ensuring alloy grades and spoke-length ERD numbers are never misread as tire sizes. Also verify persistence survives missing/deleted photo files gracefully.
- **Designer / UX**: Riders in a bright parking lot or dim garage need a zero-jargon "Where to look?" guide and a giant, glare-proof "Show Mechanic" card (≥ 48dp touch targets, TalkBack labels, clear visual distinction between confirmed tire scans and rim-only diameter estimates).
- **Security**: Maintain zero `INTERNET` and zero broad storage permissions. Scope `FileProvider` exclusively to `cacheDir/exports/`. Re-encode exported images cleanly so GPS coordinates and camera serial EXIF tags cannot leak. Sanitize bike names and filenames against path traversal when saving photos.

## Must Not Break

- Pure Kotlin `:core-tire` (`KMP_PURE_CORE` — 0 `android.*`/`androidx.*` imports)
- Zero `INTERNET` permission (`OFFLINE_NO_INTERNET_PERMISSION`)
- `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch
- Android Lint: 0 errors
- All 14 canonical fixtures in `fixtures/sidewall/manifest.json` pass byte-identical parity and parser tests
