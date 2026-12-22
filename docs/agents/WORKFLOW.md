# Autonomous Agent Swarm Workflow

This workflow is **harness-agnostic**: it works identically whether orchestrated by parallel subagents, a swarm message board, CI pipelines, or a single agent stepping through each role sequentially.

```
┌───────────────────────┐     ┌───────────────────────┐     ┌──────────────────────────┐     ┌─────────────────────────┐
│ 1. INTERVIEW & SPEC   │ ──► │ 2. RED-GREEN BUILD    │ ──► │ 3. INDEPENDENT REVIEWS   │ ──► │ 4. EVIDENCE & HANDOFF   │
│ (PM + Owner)          │     │ (Builder)             │     │ (Tester, Arch, UX, Sec)  │     │ (Coordinator)           │
│                       │     │                       │     │                          │     │                         │
│ • Ask 1 Q at a time   │     │ • Failing tests first │     │ • Fresh context per role │     │ • Run ./scripts/verify  │
│ • Propose default     │     │ • Minimal clean code  │     │ • Adversarial checks     │     │ • Attach latest-report  │
│ • Lock spec doc       │     │ • Keep :core-tire pure│     │ • Must pass ALL roles    │     │ • Record role verdicts  │
└───────────────────────┘     └───────────────────────┘     └──────────────────────────┘     └─────────────────────────┘
```

## Phase 1 — Goal Interview & Spec Approval (Owner Involved)

1. Coordinator activates the **PM** role using [INTERVIEW_PROTOCOL.md](INTERVIEW_PROTOCOL.md).
2. PM interviews the owner **one question at a time** (3–6 focused questions max) to remove ambiguity around:
   - Who the change is for and the exact user workflow
   - Exact inputs, outputs, and edge cases
   - Non-goals (what we explicitly will *not* build now)
   - Device / offline / accuracy / latency bar
3. PM writes `docs/specs/NNN-<slug>.md` from [docs/specs/TEMPLATE.md](../specs/TEMPLATE.md).
4. **Architect**, **Tester**, and **Security** each review the draft spec and add a **Challenges** section (what could break, what's untestable, any privacy risk).
5. Owner approves the spec. **From this point on, do not interrupt the owner** unless a genuine unresolvable product decision arises.

## Phase 2 — Autonomous Build (Builder Role)

1. Builder creates a feature branch (`feat/<slug>` or `fix/<slug>`).
2. Builder writes failing tests mapped 1-to-1 to the spec's `Proven by:` lines and records the red test failure.
3. Builder implements the minimal, readable solution cleanly respecting `AGENTS.md` architecture rules.
4. Builder runs `./scripts/verify.sh --fast` during iteration and `./scripts/verify.sh` when ready for review.

## Phase 3 — Independent Multi-Role Verification (Clean-Room Blind Swarm)

Follow [ISOLATION.md](ISOLATION.md). Before launching reviewers, Coordinator generates one sanitized packet per role (`./scripts/make_review_packet.py <role> <spec-path> [base-ref]`).

Outsider-looking-in roles MUST run in **separate, clean-slate sessions** (no Builder chat history, no conversation `fork`, and blind to peer reviewers' verdicts):

| Role | Session Mode | What They Independently Verify | Can Block? |
|---|---|---|---|
| **Tester / QA & ML Eval** | **Clean-Room Blind** | Coverage gaps, edge/adversarial cases, regex traps, canonical 14-photo fixture regressions | **Yes** |
| **Security & Privacy** | **Clean-Room Blind** | Zero `INTERNET` permission, safe URI/stream handling for `.litertlm` & gallery imports, no data leaks, dependency hygiene | **Yes** |
| **Architect & Code Quality** | **Clean-Room Blind** | Maintainability cold-read, pure-Kotlin `:core-tire` KMP boundary, single state ownership, clean `SidewallReader` & native lifecycles | **Yes** |
| **Designer / UX** | **Clean-Room Blind** | First-time-rider clarity, one-handed Pixel ergonomics, 48dp touch targets, TalkBack labels, prominent trap warnings | **Yes** |
| **PM / Spec Lead** | Spec-Continuous | Every acceptance criterion in `docs/specs/NNN-*.md` has concrete evidence and matches agreed UX | **Yes** |

### Dispute & Rework Loop
- Any `REQUEST_CHANGES` verdict returns directly to **Builder** with concrete, file-and-line actionable findings (max 3 autonomous rework cycles).
- If a blocker requires changing an approved product decision (not an engineering bug), Coordinator escalates a single concise decision question to the owner.

## Phase 4 — Machine-Verified Evidence & Handoff

1. After all reviewer findings are resolved, Coordinator runs `./scripts/verify.sh` on the final commit.
2. Coordinator compiles the handoff using [EVIDENCE.md](EVIDENCE.md), embedding:
   - The verbatim machine-generated `build/evidence/latest-report.md`
   - Each independent role's verdict (`PASS` / `PASS_WITH_NOTES`) and what they actually checked
   - Any manual on-device Pixel checks still recommended (e.g., testing live camera focus on physical tires)
