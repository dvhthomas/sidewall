# Sidewall — Agent Entry Point

Kotlin Android bike tire sidewall reader (100% on-device) with a pure-Kotlin KMP-ready `:core-tire` engine.

**Context rule:** Do NOT preload files below. Read **only** the doc for your current phase or role. (Paths are plain backticks—never `@`-imported.)

## Hard Invariants (Never Violate)
- `:core-tire` stays pure Kotlin (0 `android.*` / `androidx.*` imports; all tire/tube math lives here).
- `:app` stays 100% offline (0 `android.permission.INTERNET`, no cloud calls, no `.litertlm` weights in APK).
- Red-before-green TDD; `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch; 0 Android Lint errors.
- Outsider reviewers (`tester`, `security`, `architect`, `designer`) run in **clean-room blind sessions** (zero Builder history, fed only a sanitized packet). Never claim clean-room if single-session—mark `DEGRADED`.
- Never declare done without `./scripts/verify.sh` passing and fresh `build/evidence/latest-report.md`.

## One-Liner Commands
- `./scripts/test.sh` — unit + 14 canonical fixtures + JaCoCo gate + invariants
- `./scripts/build.sh` — Android Lint + debug APK
- `./scripts/build-release.sh` — signed release APK
- `./scripts/verify.sh` (`--fast`) — full gate + `build/evidence/latest-report.{md,json}`
- `./scripts/make-review-packet.sh <role> <spec-path> [base-ref]` — sanitized clean-room packet

## On-Demand Docs (Read Only When Needed)
- Human setup, signing, install & runbook: `docs/OPERATIONS.md`
- 4-phase swarm loop: `docs/agents/WORKFLOW.md`
- Phase 1 owner interview & spec template: `docs/agents/INTERVIEW_PROTOCOL.md`, `docs/specs/TEMPLATE.md`
- Clean-room isolation & evidence contract: `docs/agents/ISOLATION.md`, `docs/agents/EVIDENCE.md`
- Role charters (load only your assigned role):
  - Continuous: `docs/agents/roles/coordinator.md`, `docs/agents/roles/pm.md`, `docs/agents/roles/builder.md`
  - Clean-Room Blind: `docs/agents/roles/tester.md`, `docs/agents/roles/security.md`, `docs/agents/roles/architect.md`, `docs/agents/roles/designer.md`
