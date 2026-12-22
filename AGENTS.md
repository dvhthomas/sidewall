# Sidewall — Agent & Harness Operating Manual

This repository is designed to be developed by **any coding agent or multi-agent swarm** (Claude Code, Antigravity, Codex, Cursor, Gemini CLI, OpenCode, or human engineers) with **independent verification** and **machine-generated proof of quality**.

No agent may declare work complete on trust alone. Every change must pass the portable verification harness (`./scripts/verify.sh`) and produce an auditable evidence bundle (`build/evidence/latest-report.md`).

---

## Core Operating Loop

Follow [docs/agents/WORKFLOW.md](docs/agents/WORKFLOW.md) for every feature, bug fix, or architectural change:

1. **Interview & Spec (Human-in-the-Loop, Once)**
   - Before writing code for a new goal or user-visible change, the **PM** role runs [docs/agents/INTERVIEW_PROTOCOL.md](docs/agents/INTERVIEW_PROTOCOL.md): ask the owner targeted questions **one at a time**, each with a concrete proposed default.
   - Capture all decisions neutrally in a spec under `docs/specs/NNN-<slug>.md` using [docs/specs/TEMPLATE.md](docs/specs/TEMPLATE.md).
   - Every user-visible behavior must have an explicit `Proven by:` test or fixture.
   - Once the owner approves the spec, the swarm owns execution end-to-end without stopping for routine permission.

2. **Autonomous Swarm Execution (Builder + TDD)**
   - **Failing tests first**: write or update unit/fixture tests proving the spec requirement or bug *before* changing production code.
   - Respect hard module boundaries:
     - `:core-tire` is **pure Kotlin** (zero `android.*` imports — KMP-ready for future iOS sharing). All tire sizing math, ISO/ETRTO/French/Imperial parsing, trap warnings, and inner tube matching live here.
     - `:app` owns CameraX, CLAHE image preprocessing (`ImageEnhancer`), pluggable on-device AI readers (`SidewallReader`), and Jetpack Compose UI.
   - Never bundle `.litertlm` weights inside the APK, and never add `android.permission.INTERNET` to `app/src/main/AndroidManifest.xml` (100% on-device offline privacy guarantee).

3. **Independent Verification (Clean-Room Blind Sessions)**
   - **Builders never grade their own homework, and outsider reviewers never see Builder chat history.** Follow [docs/agents/ISOLATION.md](docs/agents/ISOLATION.md).
   - Generate a sanitized review packet per role with `./scripts/make-review-packet.sh <role> <spec-path> [base-ref]` and spawn **separate, clean-slate sessions** (no conversation `fork`, blind to each other) for all outsider-looking-in roles:
     - [Tester / QA & ML Eval](docs/agents/roles/tester.md) — **Clean-Room Blind Session**
     - [Security & Privacy Researcher](docs/agents/roles/security.md) — **Clean-Room Blind Session**
     - [Architect & Code Quality](docs/agents/roles/architect.md) — **Clean-Room Blind Session**
     - [Designer / UX Reviewer](docs/agents/roles/designer.md) — **Clean-Room Blind Session**
   - [PM / Spec Lead](docs/agents/roles/pm.md) keeps spec continuity from the owner interview and signs off acceptance criteria against the final output.
   - If a harness cannot spawn separate sessions, it must disclose `DEGRADED (same session — not isolated)` in the evidence verdict table rather than claiming clean-room independence.

4. **Machine-Verified Evidence Bundle (Hard Gate)**
   - Run `./scripts/verify.sh` and inspect `build/evidence/latest-report.md` (and `.json`).
   - Follow [docs/agents/EVIDENCE.md](docs/agents/EVIDENCE.md): attach the generated evidence summary and each reviewer's verdict to the PR or final handoff.

---

## Non-Negotiable Quality Gates

Enforced automatically by `./scripts/verify.sh`, `.githooks/pre-commit`, and `.github/workflows/ci.yml`:

| Gate | Requirement | Enforced By |
|---|---|---|
| Unit & Fixture Tests | 100% pass across `:core-tire` and `:app` | `./gradlew :core-tire:test :app:testDebugUnitTest` |
| Core Test Coverage | `:core-tire` ≥ **85% line**, ≥ **75% branch** | JaCoCo `jacocoTestCoverageVerification` |
| Static Analysis | 0 Android Lint errors | `./gradlew :app:lintDebug` |
| Buildability | Pixel Debug APK compiles & packages cleanly | `./gradlew :app:assembleDebug` |
| KMP-Ready Boundary | 0 `android.*` imports in `core-tire/` | `scripts/verify.sh` invariant check |
| Offline Privacy | 0 `android.permission.INTERNET` in `AndroidManifest.xml` | `scripts/verify.sh` security check |
| Canonical Fixtures | `fixtures/sidewall/` and `app/src/main/assets/samples/` stay in sync with `manifest.json` & `ATTRIBUTIONS.md` | `scripts/verify.sh` fixture check |
| Secrets Hygiene | No `.jks`, `.keystore`, `.litertlm`, or API keys tracked in git | `scripts/verify.sh` + `.gitignore` |

---

## Quick Commands

```bash
./scripts/setup-hooks.sh                                         # One-time after clone: wire .githooks/
./scripts/test.sh                                                # Unit + fixture tests, JaCoCo gate, invariants
./scripts/build.sh                                               # Android Lint + debug APK
./scripts/build-release.sh                                       # Signed release APK (env vars or keystore.properties)
./scripts/verify.sh                                              # Full verification + build/evidence/latest-report.{md,json}
./scripts/verify.sh --fast                                       # Inner-loop check (tests + JaCoCo + invariants)
./scripts/make-review-packet.sh <role> <spec-path> [base-ref]    # Build sanitized clean-room packet for an isolated reviewer
```

## Role Directory

- [Context Isolation & Clean-Room Rules](docs/agents/ISOLATION.md)
- [Coordinator / Harness](docs/agents/roles/coordinator.md)
- [PM / Spec Lead](docs/agents/roles/pm.md)
- [Architect & Code Quality](docs/agents/roles/architect.md) *(Clean-Room Blind Session)*
- [Builder / Implementer](docs/agents/roles/builder.md)
- [Independent Tester / QA & ML Eval](docs/agents/roles/tester.md) *(Clean-Room Blind Session)*
- [Designer / UX Reviewer](docs/agents/roles/designer.md) *(Clean-Room Blind Session)*
- [Security & Privacy Researcher](docs/agents/roles/security.md) *(Clean-Room Blind Session)*
