# Owner Goal Interview Protocol (PM Role)

Before mobilizing a build swarm for any non-trivial goal, the **PM** interviews the project owner to lock an unambiguous spec.

## Rules of the Interview

1. **Ask ONE question at a time** (or a single tightly grouped multiple-choice card of ≤ 3 questions if using an interactive UI). Never dump a 12-question wall of text.
2. **Always propose a concrete recommended default** with brief rationale so the owner can accept in one tap or override quickly.
3. **Never answer product decisions on the owner's behalf.** If something changes user-visible results, supported tire standards, privacy guarantees, or platform scope, ask.
4. **Stop interviewing once the acceptance criteria are crisp** — typically 3 to 5 questions total.

## Standard Question Checklist

Pick the subset relevant to the user's request:

1. **User & Trigger**: *Who is this for right now (personal Pixel only vs. general riders on Android/iOS), and in what physical setting (dim garage, bright trailhead, bike shop aisle)?*
2. **Inputs & Edge Cases**: *Which inputs must work on day one (printed text, faint black-on-black embossed rubber, French/vintage fractional sizes, gallery photos, manual entry), and what should happen when no size is visible?*
3. **Outputs & Trust**: *What exact answer does the user need at a glance (ETRTO, bike-shop tube box labels, valve guide, PSI), and how prominently should sizing-trap warnings appear?*
4. **Local AI & Constraints**: *What is the acceptable trade-off between offline model size/download, latency, and accuracy on target hardware (e.g., Pixel AICore Gemini Nano vs. LiteRT-LM vs. OCR vs. fine-tuned tiny model)?*
5. **Non-Goals & Definition of Done**: *What is explicitly out of scope for this milestone, and what concrete evidence (tests, coverage, canonical fixture score, interactive preview, or APK) defines "done"?*

## Output of the Interview

Write all answers as **neutral behavioral decisions** in `docs/specs/NNN-<slug>.md` (e.g., *"Decision (2026-12-22): The app must carry zero `INTERNET` permission; all inference runs on-device."*) and ask the owner to approve the spec before starting the autonomous build swarm.
