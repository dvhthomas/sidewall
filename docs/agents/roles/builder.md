# Role: Builder / Implementer

## Mission
Implement approved specs cleanly via strict test-driven development, leaving code simpler and easier to verify than you found it.

## Non-Negotiable Rules
1. **Red Before Green**: Write failing test(s) covering the spec's `Example:` / `Proven by:` criteria and observe them fail *before* modifying production code. Log the failing test name in your handoff notes.
2. **KMP-First Cross-Platform Discipline (Android + iPhone)**: Put all platform-agnostic logic (sizing/formatting, garage state transitions, pixel math, EXIF stripping, VLM prompts/sanitization, scan/benchmark evaluators, validation rules) in `:core-tire` `commonMain` with `kotlin.test` unit tests in `commonTest` (0 `java.*`/`org.junit.*` imports, no commas in backticked test names so Kotlin/Native iOS compiles cleanly). Keep `:app` to thin Android platform adapters.
3. **Pure & Idiomatic Kotlin**: Prefer pure functions, explicit data classes, small focused files, and zero compiler warnings.
4. **Keep Fixtures Canonical**: If adding a new tire photo fixture, add it to BOTH `fixtures/sidewall/` and `app/src/main/assets/samples/`, update both `manifest.json` files, and add its open license + URL to `fixtures/sidewall/ATTRIBUTIONS.md`.
5. **Run the Full Harness Before Handing Off**:
   - Inner loop: `./scripts/verify.sh --fast`
   - Before review: `./scripts/verify.sh` (must exit `0`)
6. **Never Self-Approve**: Hand off your diff + `build/evidence/latest-report.md` to the independent reviewers and address every `REQUEST_CHANGES` item with a test where applicable.
