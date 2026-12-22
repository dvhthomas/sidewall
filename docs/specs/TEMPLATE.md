# Spec NNN: <Short Feature or Fix Title>

- **Status**: `DRAFT` | `APPROVED` | `SHIPPED`
- **Date**: YYYY-MM-DD
- **Target Platforms**: Android (Pixel) / `:core-tire` (KMP-ready)

## Goal
One-paragraph neutral description of the user problem and desired behavior.

## Decisions
Record every product decision from the owner interview neutrally (never quote chat transcripts):
- Decision (YYYY-MM-DD): ...
- Decision (YYYY-MM-DD): ...

## Non-Goals
Explicitly list what is out of scope for this spec so the swarm stays focused:
- ...

## Acceptance Criteria
Each user-visible behavior must include a concrete example and how it will be proven:

1. **<Behavior name>**
   - **Example**: Input `<...>` → Output `<...>`
   - **Proven by**: `<TestClass.testMethod>` / `fixtures/sidewall/<file>` / `./scripts/verify.sh`

2. **<Behavior name>**
   - **Example**: Input `<...>` → Output `<...>`
   - **Proven by**: `<...>`

## Challenges (Pre-Build Adversarial Review)
Filled out before owner approval by each reviewer role:
- **Architect**: <potential boundary/lifecycle risks & mitigations>
- **Tester / QA**: <edge cases, untestable assumptions, fixture needs>
- **Designer / UX**: <mobile layout, low-light, accessibility considerations>
- **Security**: <permission, URI/file handling, offline privacy checks>

## Must Not Break
Existing behaviors and invariants that must stay green:
- Pure Kotlin `:core-tire` (`KMP_PURE_CORE`)
- Zero `INTERNET` permission (`OFFLINE_NO_INTERNET_PERMISSION`)
- `:core-tire` JaCoCo ≥ 85% line / ≥ 75% branch
- All 14+ canonical fixtures in `fixtures/sidewall/manifest.json`
