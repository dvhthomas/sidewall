# Sidewall Operations Manual

This manual covers every repeatable step to build, verify, sign, release, install, and evolve **Sidewall**—whether you are working manually on your laptop or running an autonomous agent swarm.

---

## 1. One-Time Workstation Setup

**Prerequisites**: JDK 21, Android SDK (API 35+ & build-tools 35.0.0), Python 3.10+, Git.

```bash
git clone https://github.com/dvhthomas/sidewall.git
cd sidewall
./scripts/setup-hooks.sh   # Wires .githooks/pre-commit and marks all scripts executable
```

Verify everything works on your machine:

```bash
./scripts/verify.sh
```

This runs unit tests, all 14 canonical tire fixture tests, the JaCoCo coverage gate (`≥ 85%` line, `≥ 75%` branch), Android Lint, debug APK packaging, and architecture/privacy invariants, writing a timestamped report to `build/evidence/latest-report.md`.

---

## 2. Everyday Commands (Local & CI One-Liners)

Every GitHub Actions workflow calls these exact scripts—no build logic is trapped inside YAML.

| Script | What It Does | When to Run |
|---|---|---|
| `./scripts/test.sh` | Runs `:core-tire` & `:app` unit tests, 14 canonical fixture tests, JaCoCo gate, and architecture/privacy invariants (`--instrumented` adds connected device tests) | During development & CI |
| `./scripts/build.sh` | Runs Android Lint (`:app:lintDebug`) and builds `app/build/outputs/apk/debug/app-debug.apk` | Quick test builds |
| `./scripts/build-release.sh` | Builds a signed release APK at `build/release/sidewall-<version>-release.apk` + `SHA256SUMS.txt` | Phone releases & CI tags |
| `./scripts/verify.sh` | Full quality gate + writes `build/evidence/latest-report.{md,json}` (`--fast` skips lint & APK) | Pre-commit (`--fast`), PR gate, handoffs |
| `./scripts/make_review_packet.py <role> <spec> [base]` | Generates a clean-room review packet (`build/review-packets/<role>-packet.md`) | Before spawning isolated reviewers |

---

## 3. Release Signing & Cutting a New Release APK

Android requires every release APK to be signed with a consistent private key so updates install cleanly over previous versions without losing app data.

### How Signing Works
`app/build.gradle.kts` reads signing credentials automatically from either:
1. **GitHub Actions Secrets** (in CI):
   - `ANDROID_KEYSTORE_BASE64` — base64-encoded `.keystore` binary
   - `ANDROID_KEYSTORE_PASSWORD` — keystore password
   - `ANDROID_KEY_ALIAS` — key alias (`sidewall`)
   - `ANDROID_KEY_PASSWORD` — key password
2. **Local gitignored files** (on your machine): `release.keystore` + `keystore.properties` at the repo root (both are in `.gitignore` and enforced by `SECRETS_HYGIENE`).

### First-Time Local Keystore Setup (or Rotation)
```bash
./scripts/init-keystore.sh
```
This creates a gitignored `release.keystore` and `keystore.properties` and prints the exact 4 secret names for GitHub Actions. Back up `release.keystore` and `keystore.properties` in your password manager.

> **Lost your keystore?** Because Sidewall is distributed directly (not locked to Google Play App Signing), recovery is simple: run `./scripts/init-keystore.sh` to create a new key, update the 4 GitHub Secrets, uninstall the old app from your phone once, and install the newly signed APK.

### Publishing a Release APK via GitHub Actions
1. Add a human-friendly section for the new version at the top of `CHANGELOG.md` (plain-English bullets for riders, not raw commit hashes) and commit it on `main`.
2. Push the matching version tag (e.g., `v0.10.0`):

```bash
git tag v0.10.0
git push origin v0.10.0
```

`.github/workflows/release.yml` automatically runs `./scripts/test.sh`, `./scripts/build-release.sh`, and `scripts/extract_release_notes.py`, then publishes `sidewall-v0.10.0-release.apk`, `SHA256SUMS.txt`, and the human-friendly release notes to **GitHub → Releases**, **Google Play Internal Testing ("What's New")**, and inside the APK itself (**Settings → About → What's New**).

You can also trigger a manual release build anytime from **GitHub → Actions → Release APK → Run workflow**.

---

## 4. Installing & Updating on Your Pixel (or Emulator)

### Option A: Google Play Internal Testing (Required if Work Policy Blocks Sideloading)
If your phone has an enterprise/MDM policy blocking "Install unknown apps", distribute Sidewall through the official Google Play Store's **Internal Testing** track (available in minutes, zero public review, zero 14-day closed-testing requirement):

1. **One-time Google Play Developer registration** (in your browser, signed into your Google account):
   - Sign up at `https://play.google.com/console/signup` (one-time $25 fee + Google identity verification).
2. **Create the app & upload the first `.aab` once**:
   - In Play Console → **Create app** (`Sidewall`, Free, App, package `me.bitsby.sidewall`).
   - Open **Testing → Internal testing → Testers** → create a tester list with your Gmail address (e.g. `you@gmail.com`).
   - Open **Releases → Create new release** and upload `sidewall-<version>-release.aab` from **GitHub → Releases** (Play Console requires the very first `.aab` upload in the web UI; Google Play App Signing will manage signing from that point forward).
3. **Install from Google Play**:
   - Open the Internal Testing opt-in URL on your Pixel → tap **Download it on Google Play**.
4. **Automate all future uploads from GitHub Actions** *(optional)*:
   - In Google Cloud Console IAM + **Play Console → Users and permissions**, create a service account with **Release to testing tracks** permission, download its JSON key, and add it to **GitHub → Settings → Secrets → Actions** as `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`.
   - Every future `git tag v0.x.y && git push origin v0.x.y` will then automatically publish to Google Play Internal Testing.

### Option B: Direct APK Download on Your Pixel (Personal Phones Without MDM)
1. Open `https://github.com/dvhthomas/sidewall/releases` in Chrome on your Pixel.
2. Download `sidewall-<version>-release.apk` and tap it.
3. The first time only, allow **Install unknown apps** for Chrome / Files.

### Option C: Automatic One-Tap Updates via Obtainium
1. Install [Obtainium](https://github.com/ImranR98/Obtainium) on your Pixel.
2. Tap **Add App**, paste `https://github.com/dvhthomas/sidewall`, and save.
3. Obtainium watches GitHub Releases and notifies you whenever you push a new tag.

### Option D: Install Over USB or Wireless Debugging
```bash
# Enable Developer Options (tap Build Number 7x) + USB/Wireless Debugging on Pixel
adb install -r build/release/sidewall-0.1.0-release.apk
```

### Option E: Preview Without a Phone (Android Studio Emulator)
1. Open the repo in **Android Studio → Tools → Device Manager → Create Virtual Device**.
2. Choose **Pixel 9 / Pixel 9 Pro** with **API 35 (Google Play)** and boot it.
3. Click **Run** (or drag the `.apk` onto the emulator window).
4. Tap **Test (14) → Run All** inside the app to test all 14 real tire photos without needing a physical camera.

---

## 5. On-Device AI Models on Your Pixel

Sidewall carries **zero `INTERNET` permission**—all vision inference runs locally on the phone. Tap the engine pill (`✦ Auto`) at the top-left of the camera screen to switch or check status:

1. **Pixel Gemini Nano (via Android AICore)** — Built into Pixel 9 / 10 / 11+ with zero extra APK size. If AICore reports `DOWNLOADABLE`, tap **Download Gemini Nano via AICore** inside the engine sheet. *(Not available in desktop emulators or unlocked bootloaders.)*
2. **LiteRT-LM (Local `.litertlm` VLM)** — Download a quantized multimodal `.litertlm` model (e.g., **Gemma 4 E2B** or **Gemma 3n** from Hugging Face `litert-community`) onto your phone, then open the engine pill and tap **Import local .litertlm model file**.
3. **ML Kit OCR (Fast Fallback)** — Bundled directly inside the APK; runs 3 passes (raw + CLAHE contrast-enhanced + cropped strip) immediately on any Android 8+ device or emulator.

---

## 6. Working With AI Agents & Clean-Room Verification

Sidewall uses an **agent-agnostic** operating system so any coding agent or multi-agent swarm can build features safely and prove its work with objective evidence:

- **[AGENTS.md](../AGENTS.md)** — Root operating manual and hard quality gates.
- **[docs/agents/INTERVIEW_PROTOCOL.md](agents/INTERVIEW_PROTOCOL.md)** — Phase 1 owner interview (1 question at a time with proposed defaults → writes a spec under `docs/specs/`).
- **[docs/agents/WORKFLOW.md](agents/WORKFLOW.md)** — 4-phase autonomous loop (Interview & Spec → Red-Green TDD Build → Clean-Room Blind Reviews → Evidence & Handoff).
- **[docs/agents/ISOLATION.md](agents/ISOLATION.md)** — Clean-room blind session rules: **Tester**, **Security**, **Architect & Code Quality**, and **Designer** run in separate fresh sessions fed only sanitized packets (`./scripts/make_review_packet.py`), with zero Builder chat history.
- **[docs/agents/EVIDENCE.md](agents/EVIDENCE.md)** — Required machine-generated report (`build/evidence/latest-report.md`) + independent role verdicts.
- **[docs/specs/TEMPLATE.md](specs/TEMPLATE.md)** — Spec template (`Decisions`, `Non-Goals`, `Example:` / `Proven by:` acceptance criteria, `Challenges`, `Must Not Break`).

---

## 7. Adding New Canonical Tire Sidewall Photos

To add a real tire photo (e.g., a tough black-on-black tire from your own bike) to the permanent test & validation suite:

1. Save the photo (public domain / CC-licensed or your own photo) into **both**:
   - `fixtures/sidewall/<difficulty>_<short_name>.jpg`
   - `app/src/main/assets/samples/<difficulty>_<short_name>.jpg`
2. Add the matching ground-truth entry to **both** `fixtures/sidewall/manifest.json` and `app/src/main/assets/samples/manifest.json`.
3. Add its license/credit line to `fixtures/sidewall/ATTRIBUTIONS.md`.
4. Run `./scripts/verify.sh` — `FIXTURE_PARITY` checks byte-for-byte SHA-256 parity and `SidewallParserTest` validates your new fixture automatically.

## Versioning policy

Releases use `MAJOR.MINOR.PATCH`. Each spec/milestone ships as a minor bump (`0.2.0`, `0.3.0`, ...). Minor numbers run up to `99` before a major release is forced (`0.99.x` is followed by `1.0.0`). Fixes that add no new feature ship as patch releases (`0.2.1`). Tag `vX.Y.Z` on `main` to trigger the release workflow.

## Optional store / affiliate link

The **Show Mechanic** screen includes a **Search Online** button that opens the user's browser with the cleaned shopping query (Sidewall itself stays 100% offline with zero `INTERNET` permission).

By default it opens a plain, non-tracking search link. To point it at a bike-shop affiliate program (such as AvantLink, Impact, REI, Jenson USA, or Competitive Cyclist) without touching code, set these optional GitHub repository variables (or local build env vars):

- `SHOPPING_STORE_NAME` — Button label store name (e.g. `Jenson USA` → **Search on Jenson USA**).
- `SHOPPING_URL_TEMPLATE` — HTTPS URL template containing `{query}` (e.g. `https://www.jensonusa.com/search?q={query}&...`). Non-HTTPS or templates missing `{query}` safely fall back to the default plain search.
- `SHOPPING_IS_AFFILIATE` — Set to `true` to show the FTC disclosure line directly beneath the button.

