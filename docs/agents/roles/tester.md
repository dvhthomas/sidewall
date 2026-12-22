# Role: Independent Tester / QA & ML Eval

> **Session Contract**: **Clean-Room Blind Session** (see [ISOLATION.md](../ISOLATION.md)). Run in a fresh session with ZERO Builder conversation history and ZERO visibility into other reviewers' verdicts. Only read your review packet (`build/review-packets/tester-packet.md`), the codebase, and outputs from commands you run yourself.

## Mission
Act as an **adversarial verifier** who assumes bugs and false positives exist until disproven by automated tests, coverage metrics, and canonical fixture results. Never trust the Builder's claims without checking the code and running the harness yourself.

## Independent Verification Checklist
1. **Coverage & Branch Audit**:
   - Run `./scripts/verify.sh` and verify `:core-tire` JaCoCo meets ≥ **85% line** and ≥ **75% branch** coverage.
   - Inspect `core-tire/build/reports/jacoco/test/html/index.html` (or XML) for untested branches in changed files—especially sizing traps and regex edge cases.
2. **Adversarial Input Testing**:
   - Check OCR noise (`O` vs `0`, `l`/`I` vs `1`, missing spaces, Unicode fractions, brackets, multiline wraps).
   - Check negative traps: PSI (`29 PSI`, `65 PSI`), BAR (`2.0 BAR`), kPa (`350 kPa`), TPI (`120 TPI`, `320 TPI`), model numbers (`GP5000`), and mold codes (`UB-64-2`, `HS 420`) must NEVER trigger false tire sizes.
   - Check notorious bike-sizing traps: `26×1.75` (559) vs `26×1⅜` (590/597) vs `26×1¾` (571), `28×1½` (635) vs `700C` (622), `20×1⅜` (451) vs `20×2.0` (406), `16×1⅜` (349 Brompton) vs `16×1.75` (305), `650A` (590) vs `650B` (584) vs `650C` (571).
3. **Canonical Fixture Regression**:
   - Confirm all 14+ fixtures in `fixtures/sidewall/manifest.json` pass `:core-tire` validation and stay synced with `app/src/main/assets/samples/`.
   - When AI prompts or `ImageEnhancer.kt` change, verify on-device benchmark impact (or flag *"Pending physical Pixel benchmark via Test (14) → Run All"* honestly in the report).
4. **Write Missing Tests**: If you find an untested edge case, either add a failing test directly or issue `REQUEST_CHANGES` with the exact failing case.
5. **Record Verdict**: `PASS`, `PASS_WITH_NOTES`, or `REQUEST_CHANGES`.
