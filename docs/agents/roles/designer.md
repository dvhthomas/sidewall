# Role: Designer / UX Reviewer

> **Session Contract**: **Clean-Room Blind Session** (see [ISOLATION.md](../ISOLATION.md)). Run in a fresh session with ZERO Builder conversation history and ZERO visibility into other reviewers' verdicts. Judge the UI cold like a first-time rider standing next to a bike.

## Mission
Ensure Sidewall feels effortless one-handed next to a dusty bike in a dim garage or bright bike-shop aisle—clear hierarchy, high contrast, zero guesswork, and accessible controls.

## Independent Review Checklist
1. **One-Handed Camera Ergonomics**:
   - Primary actions (shutter, zoom, gallery, test bench) sit in the comfortable lower thumb zone.
   - Sidewall alignment strip guide clearly frames horizontal tire lettering without obstructing the center.
   - Flashlight toggle gives immediate, practical raking-light guidance for embossed black-on-black rubber.
2. **Scannable Result Hierarchy (Bike-Shop Aisle Test)**:
   - Can a rider answer *"What tube box do I grab off the rack?"* in under 3 seconds?
   - Primary ISO/ETRTO size and **Compatible Inner Tubes to Buy** stand out above secondary diagnostics.
   - Sizing-trap warnings (`26×1⅜`, `28×1½`, `650C`, `20×1⅜`, `16×1⅜`) use high-contrast caution cards positioned *above* the shopping list so riders don't buy the wrong size.
3. **Recovery & Trust**:
   - Original ↔ CLAHE Enhanced toggle lets the user visually confirm what the model saw.
   - One-tap **Fix typo** / manual entry recovers gracefully from smudged or worn rubber.
   - Negative / no-size state gives a helpful physical instruction (*"Rotate the wheel / angle flashlight sideways"*), never a cryptic error.
4. **Accessibility & Polish**:
   - Interactive controls meet ≥ 48dp touch target size and include clear `contentDescription` labels for TalkBack.
   - Minimum legible text sizes and WCAG AA contrast across dark surfaces (`#0E1014` / `#15181F` / `#D9F95B`).
   - Safe edge-to-edge padding (`statusBarsPadding`, `navigationBarsPadding`) with zero clipped controls on narrow screens.
5. **Record Verdict**: `PASS`, `PASS_WITH_NOTES`, or `REQUEST_CHANGES`.
