# Spec 003: Training Photo Donations (GCP Proxy) & Multi-Model Quality Benchmarks

- **Status**: `DRAFT`
- **Date**: 2026-12-29
- **Target Platforms**: Android (Pixel & Fold) / `:core-tire` (KMP-ready) / GCP Cloud Run (`sidewall` project)

## Goal

Create a closed-loop improvement flywheel for Sidewall so tire-reading accuracy improves measurably over time across real-world sidewalls and on-device models:

1. **1-Tap GitHub Issue Photo Donation**: Let riders donate an EXIF/GPS-stripped tire, rim, or valve photo directly from the app via a tiny stateless serverless proxy in the GCP `sidewall` project. The proxy automatically opens a GitHub Issue on `dvhthomas/sidewall` with the photo attached, the `training-donation` label, structured metadata, and an explicit MIT open-source donation notice, returning a clickable link to the created GitHub Issue inside the app.
2. **Multi-Model Side-by-Side Quality Assessment**: Upgrade the in-app Validation Bench so any rider or maintainer can run all available on-device engines (`ML Kit OCR`, `Pixel Gemini Nano`, `LiteRT-LM`, `Auto`) side-by-side on the canonical dataset, inspect exact match rates, wheel-diameter (BSD) accuracy, negative-trap false positives, latency, and engine disagreements, and export a Markdown/JSON scorecard.
3. **Continuous Parser & Corpus Improvement**: Provide a 1-command ingestion script (`scripts/ingest_sample.py`) and CI Golden Transcript Replay tests so donated photos continuously strengthen `:core-tire` parsing, `ImageEnhancer` preprocessing, VLM prompts/fusion, and future LiteRT-LM model selection.

> **Why this improves accuracy:** Frozen on-device models (ML Kit OCR, Pixel Gemini Nano) do not automatically retrain on the phone. Accuracy improves by turning real donated failure cases into permanent parser rules, preprocessing improvements, VLM prompt/fusion upgrades, and benchmarked model choices.

## Decisions

- Decision (2026-12-29): Photo donations use a dedicated in-app flow that automatically posts a GitHub Issue with the photo attached—not email and not a generic Share Sheet workflow.
- Decision (2026-12-29): The donation relay is a stateless serverless proxy hosted in the GCP `sidewall` project (Cloud Run / Cloud Functions Gen 2, scale-to-zero), holding a repo-scoped GitHub token in GCP Secret Manager so no secret is ever embedded in the Android APK.
- Decision (2026-12-29): Every donated issue is tagged with the standard `training-donation` label and includes mandatory MIT open-source donation text matching the repository's MIT License.
- Decision (2026-12-29): After a donation succeeds, the app displays a small, clickable link pointing directly to the created GitHub Issue (e.g., `https://github.com/dvhthomas/sidewall/issues/<N>`).
- Decision (2026-12-29): Core scanning, on-device AI inference, and local bike garage storage remain 100% offline. Network access is opt-in and triggered only when a user explicitly submits a photo donation.
- Decision (2026-12-29): Keep a curated ~20-photo Core Bench bundled in `app/src/main/assets/samples/` to avoid APK bloat; store the larger growing corpus (50–500+ photos) outside the bundled APK for offline ADB/eval runs and CI transcript replay.
- Decision (2026-12-29): Deferred for implementation until the GCP `sidewall` proxy service is ready to be provisioned.

## Non-Goals

- On-device model weight fine-tuning or federated learning on user phones.
- User accounts, login screens, or persistent cloud storage of a rider's bike garage.
- Background telemetry, crash reporting, or automatic photo uploads without explicit per-photo consent.
- Bundling hundreds of high-resolution donated photos inside the Play Store AAB.

## Architecture Overview

```mermaid
flowchart LR
    A["Rider taps Donate Photo\n(ResultScreen or BikeDetailScreen)"] --> B["DonateSampleDialog\n(EXIF-free preview, size, verdict, MIT consent)"]
    B --> C["HTTPS POST multipart\n(EXIF-stripped JPEG <= 2 MB + JSON metadata)"]
    C --> D["GCP Cloud Run Proxy\n(GCP project: sidewall)"]
    D --> E["Validate JPEG, re-strip EXIF,\nrate-limit, read GitHub token\nfrom Secret Manager"]
    E --> F["Commit photo to donations branch\n& create GitHub Issue\n(label: training-donation + MIT text)"]
    F --> G["Return JSON {issueNumber, issueUrl}"]
    G --> H["Sidewall shows clickable link:\n'View your donation on GitHub (#N)'"]
```

### GCP Serverless Proxy (`proxy/` — deployed to GCP project `sidewall`)
- **Runtime**: Stateless Go or Node.js HTTP service on **Cloud Run** (`min-instances=0`, `max-instances=3`, memory 256 MiB, region `us-central1`).
- **Endpoint**: `POST /v1/donate` (`multipart/form-data`: `photo` JPEG ≤ 2 MB + `metadata` JSON).
- **Security & Abuse Controls**:
  - Strict JPEG magic-byte validation + server-side EXIF/GPS/XMP re-strip as defense-in-depth.
  - Per-IP sliding-window rate limit (e.g., 5 donations/hour) + daily global circuit breaker (e.g., 100 issues/day) to prevent spam or GitHub API exhaustion.
  - Scoped GitHub fine-grained PAT or GitHub App installation token stored in **GCP Secret Manager** with permissions limited strictly to `dvhthomas/sidewall` (`issues: write`, `contents: write` on `donations` branch only).
  - Never stores photos or IP addresses on disk or in logs.
- **GitHub Issue Format**:
  - **Label**: `training-donation`
  - **Title**: `Training donation: <etrtoCode or rawText> (<verdict>)`
  - **Body**: Embedded image from `donations/<sha256_prefix>.jpg`, structured table (`photoKind`, `reportedSize`, `userVerdict`, `engineUsed`, `appVersion`, `difficultyHint`), and verbatim MIT License donation text:
    > *Open-Source Donation (MIT License): This photo had EXIF/GPS metadata removed prior to upload and is donated under the MIT License of `dvhthomas/sidewall` for public testing and improving Sidewall's tire-reading accuracy.*

### Multi-Model Quality Assessment (`:core-tire` + `:app`)
- **`BenchmarkScorer.kt` (`:core-tire`, pure Kotlin)**:
  - **Exact Match Rate**: BSD matches exactly AND width within ±2 mm (or correctly returns `null` on negative/PSI-trap fixtures).
  - **Wheel Diameter (BSD) Accuracy**: Safety-critical match rate on positive fixtures.
  - **Trap False-Positive Count**: Number of negative/PSI-trap photos that erroneously returned a tire size.
  - **Difficulty Breakdown**: `EASY`, `MEDIUM`, `HARD`, `VERY_HARD`, `NEGATIVE`.
  - **Latency**: Median (`p50`) and `p95` ms per engine.
  - **Disagreements**: Exact list of fixture IDs where engines disagreed (e.g., Gemini Nano passed while ML Kit OCR failed).
  - **Export**: `toMarkdownReport(deviceLabel, appVersion)` and JSON for archiving in `docs/benchmarks/`.
- **`ValidationBenchSheet.kt` (`:app`)**:
  - Adds **"Compare All Models"** running every available on-device engine (`ML Kit OCR`, `Pixel Gemini Nano`, `LiteRT-LM`, `Auto`) on identical `raw` + `enhanced` bitmaps.
  - Renders a side-by-side comparison table + **"Disagreements Only"** filter + **"Share Scorecard"** button.

### Repo Ingestion & CI Regression (`scripts/` + `:core-tire` tests)
- **`scripts/ingest_sample.py`**: Pulls a `training-donation` GitHub Issue via `gh`, downloads the attached photo, verifies SHA-256 deduplication, records ground-truth size and MIT attribution, and adds it to the evaluation corpus.
- **`GoldenTranscriptReplayTest.kt` (`:core-tire`)**: Replays saved raw OCR and Gemini Nano transcripts from donated photos in CI (< 1s) so parser changes are regression-tested against every historical messy scan.

## Acceptance Criteria

1. **1-Tap EXIF-Free GitHub Donation with MIT Notice & Live Issue Link**
   - **Example**: Rider taps **Donate Photo** on `ResultScreen` (or `BikeDetailScreen`), confirms actual size `"37-622"`, selects verdict `"Wrong size"`, checks the MIT open-source donation consent, and taps **Donate to GitHub** → Proxy strips EXIF/GPS, opens `dvhthomas/sidewall` issue `#N` with label `training-donation`, attached photo, and MIT text → App displays clickable link `"View your donation on GitHub (#N)"`.
   - **Proven by**: `GitHubDonationFormatterTest`, `DonationClientTest`, proxy unit/integration tests, and manual verification on Pixel Fold.

2. **EXIF/GPS Metadata Never Leaves the Device**
   - **Example**: Input JPEG containing GPS coordinates + camera serial EXIF tags → Client strips metadata via `JpegExifStripper` + `Bitmap.compress` before upload AND proxy re-strips before committing → Output JPEG has 0 EXIF/GPS/XMP segments.
   - **Proven by**: `TrainingSampleExporterTest` / `JpegExifStripperTest` + proxy JPEG-strip test.

3. **Multi-Model Side-by-Side Scorecard & Disagreement View**
   - **Example**: Tap **Compare All Models** in Validation Bench on Pixel → Runs `ML Kit OCR`, `Gemini Nano`, and `Auto` on all canonical fixtures → Displays Exact Match %, BSD Accuracy %, Trap False Positives, p50/p95 ms, and filters to photos where engines disagreed; **Share Scorecard** exports Markdown + JSON.
   - **Proven by**: `BenchmarkScorerTest` in `:core-tire` + manual verification on Pixel Fold.

4. **CI Golden Transcript Replay**
   - **Example**: Donated photo's raw OCR + Gemini Nano transcripts are saved in `GoldenTranscriptReplayTest` → `./scripts/verify.sh` fails immediately if a parser refactor regresses any previously solved real-world sidewall transcript.
   - **Proven by**: `GoldenTranscriptReplayTest` + `./scripts/verify.sh`.

## Challenges (Pre-Build Adversarial Review)

- **Architect**: Adding `INTERNET` permission changes Sidewall's historical `OFFLINE_NO_INTERNET_PERMISSION` invariant. Mitigation: keep all scanning, AI, and garage storage strictly offline; isolate network code to a single `DonationClient` targeting only the configured `BuildConfig.DONATION_ENDPOINT_URL`; update `scripts/generate_evidence.py` and `docs/privacy.html` (and Google Play Data Safety form) explicitly when this spec is implemented.
- **Tester / QA**: On-device model comparison requires real hardware for `Gemini Nano` and `ML Kit OCR`. Mitigation: keep all scoring, disagreement math, and report formatting in pure-Kotlin `:core-tire` (`BenchmarkScorer`) with deterministic unit tests; mock the HTTP proxy in `:app` unit tests.
- **Designer / UX**: Donation prompts must never nag or block the primary **Save to Bike** / **Shop Card** flow. Mitigation: keep **Donate Photo** as a calm secondary action (and a gentle optional link when a scan misses or is manually edited), with a single uncluttered dialog and a clear clickable GitHub link on completion.
- **Security**: Public unauthenticated POST endpoints are targets for spam/abuse and oversized payloads. Mitigation: enforce ≤ 2 MB payload limit, strict JPEG header verification, server-side EXIF stripping, per-IP rate limiting + daily issue cap on Cloud Run, and least-privilege Secret Manager GitHub credentials scoped only to `dvhthomas/sidewall`.

## Must Not Break

- Pure Kotlin `:core-tire` (`KMP_PURE_CORE`: 0 `android.*` / `androidx.*` imports in `core-tire/src/main`).
- Core scanning, on-device AI, and My Bikes garage work 100% offline with Airplane Mode enabled.
- `allowBackup=false`, zero tracked secrets/keystores (`SECRETS_HYGIENE`).
- `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch and 0 Android Lint errors.
- All canonical fixtures in `app/src/main/assets/samples/manifest.json` remain SHA-256 verified.
