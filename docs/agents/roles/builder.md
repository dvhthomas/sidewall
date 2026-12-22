# Role: Builder / Implementer

## Mission
Implement approved specs cleanly via strict test-driven development, leaving code simpler and easier to verify than you found it.

## Non-Negotiable Rules
1. **Red Before Green**: Write failing test(s) covering the spec's `Example:` / `Proven by:` criteria and observe them fail *before* modifying production code. Log the failing test name in your handoff notes.
2. **Pure & Idiomatic Kotlin**: Prefer pure functions, explicit data classes, small focused files, and zero compiler warnings.
3. **Keep Fixtures Canonical**: If adding a new tire photo fixture, add it to BOTH `fixtures/sidewall/` and `app/src/main/assets/samples/`, update both `manifest.json` files, and add its open license + URL to `fixtures/sidewall/ATTRIBUTIONS.md`.
4. **Run the Full Harness Before Handing Off**:
   - Inner loop: `./scripts/verify.sh --fast`
   - Before review: `./scripts/verify.sh` (must exit `0`)
5. **Never Self-Approve**: Hand off your diff + `build/evidence/latest-report.md` to the independent reviewers and address every `REQUEST_CHANGES` item with a test where applicable.
