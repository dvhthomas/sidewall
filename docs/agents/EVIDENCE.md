# Evidence Standard — Proving the Harness Did Good Work

Prose claims like *"I tested it and everything looks good"* are **not evidence**.

Every completed milestone, PR, or autonomous swarm run must present **two layers of proof**:

## Layer 1 — Machine-Generated Verification Report (Objective)

Generated automatically by running:

```bash
./scripts/verify.sh
```

This writes `build/evidence/latest-report.md` and `build/evidence/latest-report.json` containing:

1. **Git Provenance**: commit SHA, branch, dirty/clean working tree status, timestamp (UTC).
2. **Test Execution Proof**: exact test suite counts (passed / failed / skipped) for `:core-tire` and `:app`.
3. **Code Coverage Proof (JaCoCo)**: real instruction, line, and branch coverage percentages parsed directly from `core-tire/build/reports/jacoco/test/jacocoTestReport.xml`, plus pass/fail against the enforced thresholds (≥ 85% line, ≥ 75% branch).
4. **Static Analysis Proof**: Android Lint error & warning counts parsed from `app/build/reports/lint-results-debug.xml`.
5. **Build Artifact Proof**: compiled APK path, byte size, and SHA-256 hash.
6. **Hard Invariant Checks**:
   - `KMP_PURE_CORE`: 0 `android.*` imports in `core-tire/src/`
   - `OFFLINE_NO_INTERNET_PERMISSION`: 0 `android.permission.INTERNET` entries in `app/src/main/AndroidManifest.xml`
   - `FIXTURE_PARITY`: 100% file & SHA-256 match between `fixtures/sidewall/` and `app/src/main/assets/samples/`, plus attribution coverage in `ATTRIBUTIONS.md`
   - `SECRETS_HYGIENE`: 0 tracked `.jks`, `.keystore`, `.litertlm`, or secret patterns
7. **Canonical Fixture Matrix**: table showing every canonical fixture ID, difficulty, expected ISO size, and parser verification status.

## Layer 2 — Independent Role Verdicts (Clean-Room Adversarial)

Every reviewer role appends a structured sign-off block to the PR description or handoff report, explicitly declaring its **Session Mode** per [ISOLATION.md](ISOLATION.md):

```markdown
### Independent Role Verdicts

| Role | Session Mode | Verdict | Key Verification Performed | Findings / Notes |
|---|---|---|---|---|
| **PM** | Spec-Continuous | PASS | Verified all acceptance criteria in `docs/specs/NNN-*.md` | None |
| **Architect & Code Quality** | Clean-Room (isolated, blind) | PASS | Cold-read diff; checked `:core-tire` purity, complexity, native lifecycles | None |
| **Tester / QA** | Clean-Room (isolated, blind) | PASS | Added adversarial tests for X; verified JaCoCo ≥ 85% line / ≥ 75% branch | None |
| **Designer / UX** | Clean-Room (isolated, blind) | PASS | Checked Camera/Result hierarchy, 48dp targets, dark contrast, trap banners | None |
| **Security** | Clean-Room (isolated, blind) | PASS | Audited Manifest permissions, URI stream handling, no cloud endpoints | None |
```

### Hard Rules
- **Red-before-green log**: For every bug fix or feature, the Builder records the failing test output *before* the fix alongside the passing output *after* the fix.
- **No fake isolation**: Clean-room roles (`Architect & Code Quality`, `Tester / QA`, `Designer / UX`, `Security`) MUST run in separate fresh sessions without Builder history via `./scripts/make-review-packet.sh`. If a single-session harness cannot spawn separate sessions, it MUST write `DEGRADED (same session — not isolated)` in the `Session Mode` column so the owner knows the review was not truly independent.
- **Honest gaps**: Any behavior that requires physical hardware (e.g., live Pixel AICore Gemini Nano latency or physical macro camera autofocus) must be explicitly marked **"Pending on-device Pixel test"** rather than implied as verified in CI.
