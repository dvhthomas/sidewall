# Sidewall Release Notes

Human-friendly summary of what changed in each release. This file is the single source of truth for GitHub Releases, Google Play "What's New", and the in-app **Settings → About → What's New** screen.

## v0.9.11 — 2026-12-30
- **Move wheelsets or tires to another bike**: Open a wheelset's **Show Mechanic** menu (`⋮ → Move to another bike`) or tap the move icon on any wheelset in **Bike Detail** to transfer it—along with its saved photos if you choose—to another existing bike without losing the destination bike's existing wheelsets.
- **No unvalidated rim labels**: Wheelset cards no longer display a rim pill when only a tire sidewall was scanned, and the **Show Mechanic** card clearly labels rim diameter as inferred from tire size unless a rim width was measured or a rim photo is saved.

## v0.9.10 — 2026-12-30
- **Search across all your data**: Tap the search icon on **My Bikes** to search bikes, wheelsets, tire & rim sizes (including equivalents like `700C` or `650B`), valves, saved photo notes/OCR text, wheel standards, and sizing guide topics—100% offline.
- **Aligned wheel & valve pills**: Tire, Valve, and Rim pills now sit cleanly on the same horizontal line in Bike Detail and My Bikes.

## v0.9.9 — 2026-12-30
- **Frame & fork clearance photos**: Added annotated choke-point guide photos and automatic mm / inch conversion when entering frame or fork clearance.

## v0.9.8 — 2026-12-30
- **Shared multiplatform core**: Moved the core tire-sizing, garage, and formatting engine into a shared Kotlin Multiplatform module (`:core-tire`) ready for both Android and iPhone.

## v0.9.7 — 2026-12-30
- **Shop Card sharing & re-scan**: Flip between French, Inch, and ETRTO units on the Shop Card, share a ready-to-send Shop Card image + text, and re-scan saved bike photos with newer on-device AI models.

## v0.9.6 — 2026-12-29
- **Actionable valve & fit prompts**: Prompt for valve stem type when saving a bike and tap directly on valve, width, or clearance pills to fill in missing details.

## v0.9.5 — 2026-12-29
- **Dedicated Settings & Home button**: Moved AI engine and backup settings into a dedicated Settings screen and added a quick **Home** pill across sub-screens.
