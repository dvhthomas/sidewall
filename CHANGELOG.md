# Sidewall Release Notes

Human-friendly summary of what changed in each release. This file is the single source of truth for GitHub Releases, Google Play "What's New", and the in-app **Settings → About → What's New** screen.

## v0.9.28 — 2026-12-31
- **Known rim diameter from your tire**: When you only have a tire size saved or scanned, Sidewall now shows the wheel rim diameter inferred from your tire (such as `622 mm rim (from tire)`) instead of "Not added", along with a brief prompt to scan, photograph, or type rim details to confirm inside width and height.

## v0.9.27 — 2026-12-30
- **Smarter camera hints & rim-sticker scanning**: Removed the misleading "hold steady" prompt when clear text doesn't contain a size—the viewfinder now tells you when it spots bike/rim text without a size or a tire size instead of a rim width, lets you tap the shutter anytime, shows rim-specific framing tips, and now reads width-first rim stickers like `29C × 622` (common on Ryde rims).
- **Backup & Restore review picker**: After selecting a backup file or pasting backup text, Sidewall now shows a summary of the bikes, wheelsets, sizes, and existing garage matches so you can restore all bikes or pick just the ones you want.
- **Valve-width scale guidance & official ISO 5775 links**: On phones with on-device vision AI (Gemini Nano or a local model), the Valve step now explains how a side-on photo uses the valve stem's standard width as a scale bar to estimate rim height and stem length. **Sizing Basics** also now links directly to the official **ISO 5775-1** (tires) and **ISO 5775-2** (rims) standards.

## v0.9.26 — 2026-12-30
- **Fixed Shop Online search links**: Fixed BikeTiresDirect's search URL (`?kw2=`) so it no longer lands on "No Results Found", simplified strict bike-shop queries (BikeTiresDirect, Jenson USA, Universal Cycles, Evans Cycles) so they return real matching tubes and tires instead of zero results, and made EU store searches brand-agnostic using ETRTO + valve type instead of locking to a single brand.

## v0.9.25 — 2026-12-30
- **Per-wheelset frame clearance & fenders/racks**: Moved frame clearance onto each wheelset (since smaller wheels like `27.5" / 650B` sit lower where stays are wider than `29" / 700c`), added a **Fenders or rack installed** toggle, added a concise clearance reminder when shopping for **Replacement Tires**, and added a new side-by-side **Wheel Size & Fenders** measurement diagram in **Sizing Basics**.

## v0.9.24 — 2026-12-30
- **Clean release with Cobalt Blue theme, Shop Online & Play Store sync**: Ships the refreshed Cobalt Blue UI, matching app icon, multi-store **Shop Online** sheet (Inner Tubes & Replacement Tires), and resilient automated Play Store listing image sync.

## v0.9.23 — 2026-12-30
- **Live Google Play graphics sync**: Published the new Cobalt Blue app icon, feature banner, and real app screenshots directly to the Google Play listing alongside the release build.

## v0.9.22 — 2026-12-30
- **Reliable Google Play store-listing image sync**: Improved Google Play edit commit handling (including automatic `changesNotSentForReview` fallback and diagnostic reporting) so updated icons, feature banners, and screenshots publish cleanly on every release.

## v0.9.21 — 2026-12-30
- **Fresh real app screenshots & Play Store graphics**: Updated the GitHub README and Google Play listing with real Cobalt Blue screenshots, a new `512 × 512` app icon, and a `1024 × 500` feature banner—plus automatic SHA-256-diffed Play Store image syncing on every release.

## v0.9.20 — 2026-12-30
- **New Cobalt Blue accent & matching app icon**: Switched the app's single accent color and launcher icon from forest green to crisp mechanic-tool Cobalt Blue (`#1D5FD6`) paired with clean cool neutrals across Light and Dark mode.

## v0.9.19 — 2026-12-30
- **Calm, purposeful color & typography system**: Replaced the competing multi-color badges, rainbow bike medallions, decorative card stripes, and tinted banners with a restrained architectural neutral palette and a single forest-emerald accent reserved strictly for primary actions, active selections, and actionable links (with amber and red used only for genuine cautions and errors). Added a unified typographic scale across every screen for crisp, effortless scanning.

## v0.9.18 — 2026-12-30
- **Shop Online for inner tubes & replacement tires**: Tap **Shop Online** on your setup card to open a clean store picker with an **Inner Tube** / **Replacement Tire** toggle and a copyable search query. Stores are automatically ordered for your region (BikeTiresDirect, REI, Jenson USA, Universal Cycles in the US; BIKE24 & bike-components in Europe with native ETRTO & Schwalbe codes; Evans Cycles in the UK; plus Google Shopping, Amazon, and **Find a Local Bike Shop** on Maps).

## v0.9.17 — 2026-12-30
- **Guided 3-step scan flow**: Scanning now walks you through **1. Tire → 2. Valve & Stem → 3. Rim (optional)** with clear diagrams showing where to look on your bike, plus a **Skip to Tube** shortcut if you just want the inner tube size in one photo.
- **Working valve & Presta stem length picker**: Tap to pick **Presta**, **Schrader**, or **Dunlop / Woods** and tap your rim height picture (`48 mm`, `60 mm`, or `80 mm` stem) to save both together—both during scanning and when editing any saved bike later. Phones with Gemini Nano or a local model can also suggest the valve type from a photo.
- **Cleaner Bike → Wheelset → Tire → Inner Tube layout**: Replaced nested cards and walls of text with a calm, scannable layout using collapsible expandos for extra tube options, shop codes, and saved photos, plus tappable **Size** links with a brief picture guide explaining the universal two-number standard.

## v0.9.16 — 2026-12-30
- **Sunlit bike-shop look & illustrations**: Refreshed the app with a warm cream-and-emerald palette, a rolling illustrated cruiser bike on the welcome screen, color-coded bike medallions in **My Bikes**, and bike-shop ticket accents on the **Inner Tube** card.
- **Presta stem length in online search & ETRTO help**: **Search Online** now includes Presta stem length (`48mm`, `60mm`, or `80mm`), and **Sizing Basics** clarifies tire ETRTO vs. rim width vs. rim depth.

## v0.9.15 — 2026-12-30
- **Honest Wheel Rim & Frame Clearance cards**: Removed guessed replacement tire widths on single-tire scans—scanning one tire now fills only your tire and inferred inner tube, leaving **Wheel Rim** and **Frame Clearance** cleanly empty until you measure or add them.
- **Automatic Presta stem length & richer bike model**: Add your wheel's optional inside rim width or rim height (depth) to see compatible tire widths and automatically pick `40–48 mm`, `60 mm`, or `80 mm` Presta stems; each wheelset now supports multiple tires while sharing your bike's single frame clearance.
- **Studio rim-depth pictures & linkable Sizing Help**: Added two zoomable rim-height diagrams and an online buying cheat sheet in **Sizing Basics**, with direct deep-links from the Shop Card, rim dialog, and search results.

## v0.9.14 — 2026-12-30
- **Visual Rim Depth & Stem Length guide**: Tap **See rim depth pictures** on the Inner Tube card (or open **Sizing Help** / the Presta valve picker) to compare Standard (`40–48 mm`), Deep (`60 mm`), and Very tall (`80 mm`) rims side by side.
- **Plain-English stem wording**: Replaced cycling jargon ("aero") with clear "tall/deep rims" phrasing across the app.

## v0.9.13 — 2026-12-30
- **Best-fit tube box size front and center**: The **Ask for or search online** callout on the Shop Card now shows the best-fit inner tube box range (for example, `700 × 35–45c Schrader tube`) instead of a single tire width, making it clear what to buy in-store or online.
- **Pinch-to-zoom on saved photos**: Pinch to zoom (up to 5×), drag to pan, and double-tap to zoom or reset on any enlarged tire, rim, or valve photo across Show Mechanic, Bike Detail, My Bikes, and scan results.

## v0.9.12 — 2026-12-30
- **Shop-ready Inner Tube Buying Card**: Shows what to ask for at the bike shop (including valve stem length guidance), real shelf box labels instead of confusing converted inch sizes, **Best fit** vs. **Also fits** rankings, ETRTO box-check rules, and common Schwalbe & Continental tube codes.
- **Cleaner Shop Card layout**: Removed the redundant unit toggle, tucked the tire photo right onto the verified Tire card (tap to zoom), and moved the Inner Tube card front and center above the fold.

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
