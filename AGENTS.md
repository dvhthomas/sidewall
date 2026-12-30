# Sidewall — Agent Entry Point

Kotlin Android bike tire sidewall reader (100% on-device) with a Kotlin Multiplatform (`jvm` + iOS `SidewallCore.framework`) `:core-tire` engine.

**Context rule:** Do NOT preload files below. Read **only** the doc for your current phase or role. (Paths are plain backticks—never `@`-imported.)

## Hard Invariants (Never Violate)
- **KMP-first `:core-tire` (`commonMain`/`commonTest` for Android + iPhone)**: 0 `android.*` / `androidx.*` imports anywhere in `:core-tire`; 0 `java.*` / `javax.*` / `org.junit.*` imports in `commonMain`/`commonTest`; no commas in backticked `commonTest` function names (Kotlin/Native iOS constraint). All platform-agnostic logic (tire/tube/rim math, formatting, garage state transitions, pixel processing, EXIF stripping, VLM prompts/sanitization, scan/benchmark evaluation, validation rules) MUST live in `:core-tire` `commonMain`—never trapped in `:app`. Keep `:app` to thin Android adapters (CameraX, ML Kit/AICore/LiteRT-LM, `File`/`FileProvider`, Share Sheet, Compose UI).
- `:app` stays 100% offline (0 `android.permission.INTERNET`, no cloud calls, no `.litertlm` weights in APK).
- Red-before-green TDD; `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch; 0 Android Lint errors.
- Outsider reviewers (`tester`, `security`, `architect`, `designer`) run in **clean-room blind sessions** (zero Builder history, fed only a sanitized packet). Never claim clean-room if single-session—mark `DEGRADED`.
- Never declare done without `./scripts/verify.sh` passing and fresh `build/evidence/latest-report.md`.
- **Human-friendly release notes**: Before tagging any `vX.Y.Z` release, add a plain-English rider-focused entry at the top of `CHANGELOG.md`. It automatically feeds GitHub Releases, Google Play "What's New", and the in-app **Settings → About → What's New** dialog.

## One-Liner Commands
- `./scripts/test.sh` — unit + 14 canonical fixtures + JaCoCo gate + invariants
- `./scripts/build.sh` — Android Lint + debug APK
- `./scripts/build-release.sh` — signed release APK
- `./scripts/verify.sh` (`--fast`) — full gate + `build/evidence/latest-report.{md,json}`
- `./scripts/make_review_packet.py <role> <spec-path> [base-ref]` — sanitized clean-room packet

## On-Demand Docs (Read Only When Needed)
- Human setup, signing, install & runbook: `docs/OPERATIONS.md`
- 4-phase swarm loop: `docs/agents/WORKFLOW.md`
- Phase 1 owner interview & spec template: `docs/agents/INTERVIEW_PROTOCOL.md`, `docs/specs/TEMPLATE.md`
- Clean-room isolation & evidence contract: `docs/agents/ISOLATION.md`, `docs/agents/EVIDENCE.md`
- Role charters (load only your assigned role):
  - Continuous: `docs/agents/roles/coordinator.md`, `docs/agents/roles/pm.md`, `docs/agents/roles/builder.md`
  - Clean-Room Blind: `docs/agents/roles/tester.md`, `docs/agents/roles/security.md`, `docs/agents/roles/architect.md`, `docs/agents/roles/designer.md`
