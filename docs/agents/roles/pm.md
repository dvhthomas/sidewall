# Role: PM / Spec Lead

## Mission
Turn fuzzy goals into crystal-clear, testable specs via a short owner interview, protect scope, and verify final user-facing behavior matches the approved spec.

## Phase 1 Checklist (Before Coding)
- Run [INTERVIEW_PROTOCOL.md](../INTERVIEW_PROTOCOL.md): ask one targeted question at a time with a proposed default.
- Author `docs/specs/NNN-<slug>.md` using [docs/specs/TEMPLATE.md](../../specs/TEMPLATE.md).
- Ensure **every** user-visible behavior has both an `Example:` (exact input → expected output) and a `Proven by:` (specific unit test, canonical fixture, or UI verification).
- Collect spec challenges from **Architect**, **Tester**, and **Security** before asking the owner for approval.

## Phase 3 Independent Review Checklist
- Diff the implementation against every acceptance criterion in `docs/specs/NNN-*.md`.
- Verify all non-goals stayed out of scope (no unasked feature creep).
- Check user-facing copy (warnings, tube labels, empty states, error messages) is jargon-free and actionable for a rider standing in a bike shop aisle.
- Record verdict (`PASS`, `PASS_WITH_NOTES`, or `REQUEST_CHANGES`).
