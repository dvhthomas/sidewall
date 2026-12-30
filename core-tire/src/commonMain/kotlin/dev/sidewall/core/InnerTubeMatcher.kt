package dev.sidewall.core

import kotlin.math.roundToInt

/**
 * Deterministic bike-shop inner tube matcher.
 *
 * Maps a canonical (widthMm, bsdMm) tire size to real inner tube box labels sold in bike shops,
 * including cross-compatible aliases (e.g., 29er <-> 700C, 27.5" <-> 650B, 27" <-> 700C).
 */
object InnerTubeMatcher {

    private data class TubeSpec(
        val bsdMm: Int,
        val minWidthMm: Int,
        val maxWidthMm: Int,
        val boxLabel: String,
        val notes: String,
        val altBsdCompat: Set<Int> = emptySet(),
        val altNotes: String? = null,
        val shelfAliases: List<String> = emptyList(),
        val brandCodes: List<String> = emptyList()
    )

    private val catalog: List<TubeSpec> = listOf(
        // 622 mm (700C / 29" / 28") — also stretches cleanly onto 630 (27") and 635 (700B)
        TubeSpec(
            622, 18, 25, "700 × 18–25c", "Narrow road racing tube",
            brandCodes = listOf("Schwalbe {VALVE}15", "Continental Race 28")
        ),
        TubeSpec(
            622, 25, 32, "700 × 25–32c", "Standard endurance road & cyclocross tube",
            altBsdCompat = setOf(630),
            altNotes = "700c tubes stretch easily onto 27\" (630mm) rims — standard shop substitution.",
            brandCodes = listOf("Schwalbe {VALVE}15", "Continental Race 28 Wide")
        ),
        TubeSpec(
            622, 28, 38, "700 × 28–38c (or 700 × 32–42c)", "Commuter, touring & gravel tube",
            altBsdCompat = setOf(630, 635),
            altNotes = "Fits 27\" (630mm) and 28×1½\" (635mm) rims cleanly when exact tubes are hard to find.",
            shelfAliases = listOf("700 × 32–42c"),
            brandCodes = listOf("Schwalbe {VALVE}17", "Continental Tour 28 All")
        ),
        TubeSpec(
            622, 35, 45, "700 × 35–45c (28 × 1.40–1.75)", "Wide hybrid, gravel & trekking tube",
            altBsdCompat = setOf(635),
            altNotes = "Commonly used as a replacement for 40-635 (28 × 1½ / 700B) Roadster tires.",
            shelfAliases = listOf("28 × 1.40–1.75"),
            brandCodes = listOf("Schwalbe {VALVE}17", "Continental Tour 28 All")
        ),
        TubeSpec(
            622, 45, 54, "29 × 1.75–2.125 (or 700 × 45–54c)", "29er & wide 700C trekking/gravel share the exact same 622mm rim",
            shelfAliases = listOf("700 × 45–54c"),
            brandCodes = listOf("Schwalbe {VALVE}19", "Continental MTB 29")
        ),
        TubeSpec(
            622, 54, 62, "29 × 2.10–2.40", "Standard 29er trail/XC mountain bike tube",
            brandCodes = listOf("Schwalbe {VALVE}19", "Continental MTB 29")
        ),
        TubeSpec(622, 62, 72, "29 × 2.40–2.80", "Wide 29er enduro / 29+ tube"),
        TubeSpec(622, 72, 82, "29 × 2.80–3.25 (29+)", "29+ plus-size mountain bike tube"),

        // 630 mm (27" vintage road)
        TubeSpec(
            630, 25, 35, "27 × 1⅛–1¼ (or 27 × 1¼–1⅜)", "Dedicated vintage 27\" road tube",
            shelfAliases = listOf("27 × 1¼–1⅜"),
            brandCodes = listOf("Schwalbe {VALVE}17")
        ),

        // 635 mm (28 x 1 1/2 / 700B Roadster)
        TubeSpec(
            635, 35, 47, "28 × 1½ (40-635 / 700B)", "Dedicated Dutch/English Roadster tube (often Schwalbe #19 or #17)",
            brandCodes = listOf("Schwalbe {VALVE}17", "Schwalbe {VALVE}19")
        ),

        // 584 mm (650B / 27.5")
        TubeSpec(
            584, 28, 42, "650B × 28–42 (27.5 × 1.10–1.65)", "650B gravel & randonneur tube",
            shelfAliases = listOf("27.5 × 1.10–1.65")
        ),
        TubeSpec(
            584, 42, 54, "27.5 × 1.75–2.125 (650B × 44–54)", "650B wide gravel & 27.5\" MTB share the exact same 584mm rim",
            shelfAliases = listOf("650B × 44–54"),
            brandCodes = listOf("Schwalbe {VALVE}21", "Continental MTB 27.5")
        ),
        TubeSpec(
            584, 54, 62, "27.5 × 2.10–2.40", "Standard 27.5\" mountain bike tube",
            brandCodes = listOf("Schwalbe {VALVE}21", "Continental MTB 27.5")
        ),
        TubeSpec(584, 62, 75, "27.5 × 2.40–2.80 (27.5+)", "27.5+ plus-size MTB & e-bike tube"),
        TubeSpec(584, 90, 125, "27.5 × 3.80–4.80 (Fat)", "27.5\" fat bike tube"),

        // 590 mm (26 x 1 3/8 / 650A / EA3)
        TubeSpec(
            590, 32, 42, "26 × 1⅜ (37-590 / 650A)",
            "Dedicated English 3-speed / 650A tube — do NOT buy 26×1.75 (559mm) unless stretching in an emergency",
            altBsdCompat = setOf(597),
            altNotes = "Close enough in diameter (590 vs 597mm) that a 26×1⅜ (590) tube also works inside a vintage Schwinn S-6 (597) tire."
        ),

        // 597 mm (26 x 1 1/4 & Schwinn S-6)
        TubeSpec(597, 28, 38, "26 × 1¼ / 1⅜ (Schwinn S-6, 597mm)", "Rare exact-size tube; a standard 26 × 1⅜ (590mm) tube stretches cleanly to fit"),

        // 571 mm (650C & Schwinn S-7)
        TubeSpec(571, 20, 28, "650C × 20–25c (or 23–28c)", "Triathlon & small-frame 650C road tube", shelfAliases = listOf("650C × 23–28c")),
        TubeSpec(571, 40, 50, "26 × 1¾ (Schwinn S-7, 47-571)", "Dedicated Schwinn S-7 tube (a 26 × 1.75 [559mm] tube also works in a pinch)"),

        // 559 mm (26" standard decimal)
        TubeSpec(
            559, 25, 35, "26 × 1.00–1.25 (or 26 × 1.25–1.50)", "Narrow 26\" slick/commuter tube",
            shelfAliases = listOf("26 × 1.25–1.50"),
            brandCodes = listOf("Schwalbe {VALVE}12A")
        ),
        TubeSpec(
            559, 35, 47, "26 × 1.50–1.75", "26\" hybrid & city commuter tube",
            brandCodes = listOf("Schwalbe {VALVE}13")
        ),
        TubeSpec(
            559, 45, 55, "26 × 1.75–2.125", "Most common 26\" MTB & cruiser tube",
            brandCodes = listOf("Schwalbe {VALVE}13", "Continental MTB 26")
        ),
        TubeSpec(
            559, 54, 62, "26 × 2.125–2.40", "Wide 26\" MTB / balloon cruiser tube",
            brandCodes = listOf("Schwalbe {VALVE}13", "Continental MTB 26")
        ),
        TubeSpec(
            559, 62, 75, "26 × 2.40–2.80", "26\" downhill / extra-wide cruiser tube",
            brandCodes = listOf("Schwalbe {VALVE}13F")
        ),
        TubeSpec(
            559, 90, 125, "26 × 3.80–4.80 (Fat)", "26\" fat bike tube",
            brandCodes = listOf("Schwalbe {VALVE}13J")
        ),

        // 587 mm (700D GT hybrid — 650B/584mm tubes stretch cleanly)
        TubeSpec(587, 38, 52, "700D (or 650B / 27.5 × 1.50–1.95)", "Rare 587 mm GT rim — standard 650B/27.5\" (584 mm) tubes stretch 3 mm cleanly"),

        // 540 mm (24 x 1 3/8) & 547 mm (Schwinn 24")
        TubeSpec(
            540, 32, 42, "24 × 1⅜ (37-540 / 600A)", "Wheelchair & vintage 24\" fractional tube",
            altBsdCompat = setOf(547), altNotes = "Also fits vintage Schwinn 24\" S-5/S-6 (547mm) tires."
        ),

        // 520 mm (24 x 1 / 24 x 1 1/8 junior road & Terry)
        TubeSpec(520, 23, 30, "24 × 1 / 24 × 1⅛ (25/28-520)", "Narrow 24\" road/racing tube — verify 520 mm vs. 540 mm before buying"),

        // 507 mm (24" decimal MTB)
        TubeSpec(
            507, 38, 54, "24 × 1.50–2.125", "Standard 24\" kids MTB & cruiser tube",
            brandCodes = listOf("Schwalbe {VALVE}10")
        ),
        TubeSpec(
            507, 54, 65, "24 × 2.125–2.50", "Wide 24\" MTB / fat-junior tube",
            brandCodes = listOf("Schwalbe {VALVE}10")
        ),
        TubeSpec(507, 90, 115, "24 × 3.80–4.50 (Fat)", "24\" fat bike tube"),

        // 490 mm (22 x 1 3/8 / 550A)
        TubeSpec(490, 30, 42, "22 × 1⅜ (37-490 / 550A)", "Juvenile & wheelchair 550A tube"),

        // 457 mm (22" decimal)
        TubeSpec(457, 40, 56, "22 × 1.75–2.125 (457mm)", "22\" BMX / youth decimal tube"),

        // 451 mm (20 x 1 3/8 BMX race / minivelo)
        TubeSpec(451, 23, 37, "20 × 1⅛–1⅜ (451mm)", "BMX race / minivelo / recumbent tube — larger than standard 20\" (406mm)"),

        // 406 mm (20" standard BMX / folding / cargo)
        TubeSpec(
            406, 28, 42, "20 × 1.10–1.50", "Narrow 20\" folding / commuter tube",
            brandCodes = listOf("Schwalbe {VALVE}6")
        ),
        TubeSpec(
            406, 40, 56, "20 × 1.75–2.125", "Standard 20\" BMX, kids & folding bike tube",
            brandCodes = listOf("Schwalbe {VALVE}7")
        ),
        TubeSpec(
            406, 56, 70, "20 × 2.125–2.50", "Wide 20\" BMX & cargo bike tube",
            brandCodes = listOf("Schwalbe {VALVE}7")
        ),
        TubeSpec(406, 70, 110, "20 × 3.00–4.00 (Fat)", "20\" fat-tire e-bike / cargo folder tube"),

        // 369 mm (17 x 1 1/4 Moulton)
        TubeSpec(369, 28, 36, "17 × 1¼ (32-369 / Moulton)", "Dedicated Moulton 17\" tube"),

        // 355 mm (18")
        TubeSpec(355, 38, 55, "18 × 1.75–2.125", "18\" kids & Birdy folding bike tube"),

        // 349 mm (16 x 1 3/8 Brompton)
        TubeSpec(
            349, 28, 38, "16 × 1⅜ (35-349 / Brompton)", "Brompton & 349mm folder tube (Schwalbe AV4 / SV4) — NOT kids 16\" (305mm)!",
            brandCodes = listOf("Schwalbe {VALVE}4")
        ),

        // 317 mm (16 x 1 3/4 Schwinn S-7)
        TubeSpec(317, 42, 52, "16 × 1¾ (47-317 / Schwinn S-7)", "Vintage Schwinn 16\" S-7 tube — standard 16 × 1.75 (305mm) stretches in a pinch"),

        // 305 mm (16" kids)
        TubeSpec(
            305, 40, 56, "16 × 1.75–2.125", "Standard 16\" kids bike & trailer tube",
            brandCodes = listOf("Schwalbe {VALVE}3")
        ),

        // 254 mm (14" kids)
        TubeSpec(254, 40, 56, "14 × 1.75–2.125", "Standard 14\" kids bike tube"),

        // 203 mm (12.5" balance bike / stroller)
        TubeSpec(203, 44, 62, "12½ × 1.75–2.25", "Balance bike, kids 12\" & jogging stroller tube")
    )

    fun match(tire: TireSize): List<TubeRecommendation> {
        val results = mutableListOf<TubeRecommendation>()

        // 1. Exact BSD + exact width range, ranked by sweet-spot margin (distance from range edges)
        val exactSpecs = catalog
            .filter { it.bsdMm == tire.bsdMm && tire.widthMm in it.minWidthMm..it.maxWidthMm }
            .sortedByDescending { edgeMargin(tire.widthMm, it) }
        exactSpecs.forEachIndexed { index, spec ->
            val margin = edgeMargin(tire.widthMm, spec)
            val isSweetSpot = margin >= 2 || (exactSpecs.size == 1 && margin >= 0)
            results += TubeRecommendation(
                boxLabel = spec.boxLabel,
                etrtoRange = "${spec.minWidthMm}/${spec.maxWidthMm}-${spec.bsdMm}",
                fitQuality = TubeFitQuality.EXACT,
                notes = spec.notes,
                shelfAliases = spec.shelfAliases,
                brandCodes = spec.brandCodes,
                isSweetSpot = isSweetSpot && index == 0
            )
        }

        // 2. Compatible alternate BSD (e.g., 700C tube in 27"/630 or 635 rim)
        catalog.filter { tire.bsdMm in it.altBsdCompat && tire.widthMm in (it.minWidthMm - 3)..(it.maxWidthMm + 3) }
            .forEach { spec ->
                results += TubeRecommendation(
                    boxLabel = spec.boxLabel,
                    etrtoRange = "${spec.minWidthMm}/${spec.maxWidthMm}-${spec.bsdMm}",
                    fitQuality = TubeFitQuality.COMPATIBLE_ALIAS,
                    notes = spec.altNotes ?: spec.notes,
                    shelfAliases = spec.shelfAliases,
                    brandCodes = spec.brandCodes,
                    isSweetSpot = false
                )
            }

        // 3. Same BSD within ±5 mm stretch tolerance (helpful if tire sits right on a range edge)
        if (results.none { it.fitQuality == TubeFitQuality.EXACT }) {
            catalog.filter {
                it.bsdMm == tire.bsdMm &&
                    (tire.widthMm in (it.minWidthMm - 5)..(it.maxWidthMm + 5))
            }.forEach { spec ->
                results += TubeRecommendation(
                    boxLabel = spec.boxLabel,
                    etrtoRange = "${spec.minWidthMm}/${spec.maxWidthMm}-${spec.bsdMm}",
                    fitQuality = TubeFitQuality.EMERGENCY_STRETCH,
                    notes = "${spec.notes} (butyl rubber stretches comfortably within a few mm).",
                    shelfAliases = spec.shelfAliases,
                    brandCodes = spec.brandCodes,
                    isSweetSpot = false
                )
            }
        }

        // 4. Fallback synthesized guidance if an exotic width wasn't in our catalog
        if (results.isEmpty()) {
            val lo = (tire.widthMm - 4).coerceAtLeast(18)
            val hi = tire.widthMm + 6
            val inchesLo = ((lo / 25.4) * 10).roundToInt() / 10.0
            val inchesHi = ((hi / 25.4) * 10).roundToInt() / 10.0
            results += TubeRecommendation(
                boxLabel = "ISO $lo–$hi × ${tire.bsdMm}mm (~$inchesLo–$inchesHi\" wide)",
                etrtoRange = "$lo/$hi-${tire.bsdMm}",
                fitQuality = TubeFitQuality.EXACT,
                notes = "Match BSD ${tire.bsdMm} mm first, then pick a tube whose width range covers ${tire.widthMm} mm.",
                isSweetSpot = true
            )
        }

        return results.distinctBy { it.boxLabel }
    }

    /**
     * Returns inner-tube candidates matching a wheel rim's Bead Seat Diameter (BSD) and
     * recommended tire width range when sidewall tire markings are unavailable.
     */
    fun matchForRim(bsdMm: Int, widthRangeMm: IntRange): List<TubeRecommendation> {
        val exactBsd = catalog.filter { spec ->
            spec.bsdMm == bsdMm &&
                spec.maxWidthMm >= widthRangeMm.first &&
                spec.minWidthMm <= widthRangeMm.last
        }.map { spec ->
            TubeRecommendation(
                boxLabel = spec.boxLabel,
                etrtoRange = "${spec.minWidthMm}/${spec.maxWidthMm}-${spec.bsdMm}",
                fitQuality = TubeFitQuality.COMPATIBLE_ALIAS,
                notes = "${spec.notes} (confirm approximate tire width before buying).",
                shelfAliases = spec.shelfAliases,
                brandCodes = spec.brandCodes,
                isSweetSpot = false
            )
        }
        if (exactBsd.isNotEmpty()) return exactBsd.distinctBy { it.boxLabel }.take(4)

        return listOf(
            TubeRecommendation(
                boxLabel = "ISO ${widthRangeMm.first}–${widthRangeMm.last} × ${bsdMm}mm",
                etrtoRange = "${widthRangeMm.first}/${widthRangeMm.last}-$bsdMm",
                fitQuality = TubeFitQuality.COMPATIBLE_ALIAS,
                notes = "Match rim diameter ($bsdMm mm) first and check your tire's visual width with the mechanic."
            )
        )
    }

    private fun edgeMargin(widthMm: Int, spec: TubeSpec): Int =
        minOf(widthMm - spec.minWidthMm, spec.maxWidthMm - widthMm)
}
