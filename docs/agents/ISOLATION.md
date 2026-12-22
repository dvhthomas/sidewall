# Context Isolation & Clean-Room Review Rules

To prevent **confirmation bias**, **self-justification**, and **reviewer anchoring**, Sidewall separates roles that need conversational continuity from **outsider-looking-in** roles that must inspect the work cold in a brand-new session.

---

## Role Isolation Matrix

| Role | Session Type | Sees Builder Chat? | Sees Other Reviewers? | Why |
|---|---|---|---|---|
| **Coordinator** | Continuous | Yes (orchestrator) | Yes (aggregates verdicts) | Sequences phases, builds clean-room packets, enforces gates. Never edits production code. |
| **PM / Spec Lead** | Continuous (interview) / Fresh (optional sign-off) | Spec & decisions only | Only after reviews finish | Owns continuity from the owner interview into `docs/specs/NNN-*.md`. |
| **Builder** | Task-scoped | Own session | Only `REQUEST_CHANGES` findings during rework | Needs full context to write tests and code cleanly. Never approves its own work. |
| **Tester / QA & ML Eval** | **Clean-Room (Fresh Session)** | **NO** | **NO (Blind)** | Outsider adversarial mindset: catches untested edge cases, regex traps, and coverage gaps without inheriting Builder assumptions. |
| **Security & Privacy Researcher** | **Clean-Room (Fresh Session)** | **NO** | **NO (Blind)** | Treats every diff as untrusted code from an unknown contributor; audits permissions, URIs, and data flows cold. |
| **Architect & Code Quality** | **Clean-Room (Fresh Session)** | **NO** | **NO (Blind)** | If code requires Builder's chat history to understand, that is itself a maintainability defect. Guards KMP purity & clean lifecycles. |
| **Designer / UX Reviewer** | **Clean-Room (Fresh Session)** | **NO** | **NO (Blind)** | Evaluates the UI like a first-time rider standing next to a bike—not someone who already knows how the developer meant it to work. |

---

## What a Clean-Room Reviewer Receives (and Nothing Else)

Generate a sanitized packet with:

```bash
./scripts/make_review_packet.py <role> <spec-path> [base-ref]
# Example:
./scripts/make_review_packet.py security docs/specs/001-mvp-sidewall-reader.md main
```

A clean-room session receives **only** `build/review-packets/<role>-packet.md` plus read-only access to the repository (and `./scripts/verify.sh` if it wants to re-run checks itself):

**Included in packet:**
1. The role's charter (`docs/agents/roles/<role>.md`)
2. The approved spec (`docs/specs/NNN-*.md`)
3. The machine-generated evidence report (`build/evidence/latest-report.md`)
4. The objective `git diff --stat` and `git diff` (or repository tree summary)
5. The required verdict template

**Explicitly excluded from packet:**
- Builder's conversation history, chain-of-thought, or "why I skipped X" rationalizations
- Verbal summaries from the Coordinator praising the implementation
- Other reviewers' findings or verdicts (all 4 clean-room reviewers run **blind** and in parallel so they cannot anchor on each other)

---

## Agent-Agnostic Enforcement Across Harnesses

| Harness Type | How to Run Clean-Room Reviewers |
|---|---|
| **Multi-agent / Subagent IDE** (Antigravity, Claude Code, Cursor, etc.) | Spawn a **fresh** subagent/worker per role with conversation forking **OFF** (`fork` omitted/false). Pass ONLY the path to `build/review-packets/<role>-packet.md` and ask it to inspect the repo and return its structured verdict. |
| **CLI Agents / CI Runners** (Codex CLI, Claude CLI, Gemini CLI, OpenCode, etc.) | Launch a fresh stateless CLI process per role: e.g. `<agent-cli> --prompt-file build/review-packets/security-packet.md` (with read-only / no-write mode where supported). |
| **Single-Session Fallback (Degraded)** | If the current environment literally cannot spawn separate sessions, the agent **must not** claim clean-room independence. It must record `DEGRADED (same session — not isolated)` in the `Session Mode` column of the evidence table so the owner sees the exact trust level honestly. |

---

## Rework & Re-Verification Rule

If any clean-room reviewer returns `REQUEST_CHANGES`:
1. Coordinator passes **only** the structured findings (`file:line` + concrete issue) to Builder.
2. Builder fixes the issue (adding a failing test first for any bug/edge case) and re-runs `./scripts/verify.sh`.
3. Coordinator generates a **fresh** review packet on the new commit and spawns a **new** clean-room session for every reviewer whose domain was touched.
