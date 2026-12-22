package dev.sidewall.core

/**
 * Parsed wheel rim specification (used as fallback when tire sidewall markings are unreadable).
 *
 * Rim stamps follow ISO/ETRTO `BBB x WWc` (e.g. `622x19C`, `559-21`, `584×25`, `622x21TC`, `622x25TSS`),
 * where `BBB` is the exact Bead Seat Diameter (BSD) in mm and `WW` is the internal rim width in mm.
 */
data class RimSpec(
    val beadSeatDiameterMm: Int,
    val innerRimWidthMm: Int,
    val sourceMarking: String,
    val matchedStandard: BeadSeatStandard?,
    val recommendedTireWidthRangeMm: IntRange,
    val widthConfirmed: Boolean = false,
    val rimProfileSuffix: String = ""
) {
    val etrtoRimCode: String get() = "${beadSeatDiameterMm}×${innerRimWidthMm}$rimProfileSuffix"
}

data class RimAnalysis(
    val rawInput: String,
    val rimSpec: RimSpec?,
    val tubeRecommendations: List<TubeRecommendation>,
    val warnings: List<TireWarning>
) {
    val hasRimSize: Boolean get() = rimSpec != null
}

/**
 * Pure-Kotlin wheel rim marking parser.
 *
 * Scrubs pressure ranges (PSI/BAR/kPa), TPI, mold codes (`UB-622-19`, `K-559-21`), aluminum
 * alloy grades (`6061`, `7005`), and spoke-length ERD values (`ERD 599`) before matching rims.
 */
object RimMarkingParser {

    private val rimStampRegex = Regex(
        """(?i)(?:etrto\s*)?(?<![0-9A-Za-z-])(\d{3})\s*[x×*\-–—/]\s*(\d{2})(?:\.\d)?\s*(tc|tss|c|mm)?\b"""
    )

    /**
     * Returns true when an explicit rim stamp (`622x19C`, `584x25TSS`) should supersede a tire
     * parse that either found nothing or only guessed an unconfirmed width (`700C`, `29er`, `27.5`).
     */
    fun shouldPreferRimOverTire(tireAnalysis: SidewallAnalysis, rimAnalysis: RimAnalysis): Boolean {
        if (!rimAnalysis.hasRimSize) return false
        val primary = tireAnalysis.primaryTire ?: return true
        return primary.isEstimatedWidth || primary.confidence == MatchConfidence.DIAMETER_ONLY
    }

    /** Outcome of reading one piece of text: a tire result, or a rim result that replaced a weak tire guess. */
    data class ScanReading(val analysis: SidewallAnalysis, val rim: RimAnalysis?)

    /**
     * Reads [text] as tire first, then lets a rim sticker win over a weak tire guess. When the rim
     * wins, the tire guess is dropped so callers show the rim card.
     */
    fun resolveTireOrRim(tireAnalysis: SidewallAnalysis, text: String): ScanReading {
        val rim = analyze(text)
        if (!shouldPreferRimOverTire(tireAnalysis, rim)) return ScanReading(tireAnalysis, null)
        return ScanReading(tireAnalysis.copy(primaryTire = null, alternateTires = emptyList()), rim)
    }

    fun analyze(rawText: String): RimAnalysis {
        val bounded = if (rawText.length > 4096) rawText.take(4096) else rawText
        val normalized = bounded
            .replace('×', 'x')
            .replace('–', '-')
            .replace('—', '-')
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()

        val scrubbed = SidewallParser.scrubNonSizeTokens(normalized)
            .let { SidewallHeuristics.alloyNoiseRegex.replace(it, " ") }
            .let { SidewallHeuristics.erdNoiseRegex.replace(it, " ") }
            .let { SidewallHeuristics.spokeCountRegex.replace(it, " ") }

        var matched: RimSpec? = null
        for (m in rimStampRegex.findAll(scrubbed)) {
            val bsd = m.groupValues[1].toIntOrNull() ?: continue
            val innerWidth = m.groupValues[2].toIntOrNull() ?: continue
            if (!TireStandards.isKnownBicycleBsd(bsd)) continue
            if (innerWidth !in 12..85) continue

            val suffix = when (m.groupValues[3].uppercase()) {
                "TSS" -> "TSS"
                "TC" -> "TC"
                "C" -> "C"
                else -> ""
            }
            matched = RimSpec(
                beadSeatDiameterMm = bsd,
                innerRimWidthMm = innerWidth,
                sourceMarking = m.value.trim(),
                matchedStandard = TireStandards.byBsdMm[bsd],
                recommendedTireWidthRangeMm = recommendedTireWidthsForInnerRim(innerWidth),
                widthConfirmed = false,
                rimProfileSuffix = suffix
            )
            break
        }

        if (matched == null) {
            return RimAnalysis(
                rawInput = rawText,
                rimSpec = null,
                tubeRecommendations = emptyList(),
                warnings = emptyList()
            )
        }

        val tubes = InnerTubeMatcher.matchForRim(
            bsdMm = matched.beadSeatDiameterMm,
            widthRangeMm = matched.recommendedTireWidthRangeMm
        )
        val warnings = listOf(
            TireWarning(
                title = "Tire width not confirmed (rim-only reading)",
                detail = "Rim ${matched.etrtoRimCode} locks in wheel diameter (ISO ${matched.beadSeatDiameterMm} mm) for buying tubes, but exact tire width couldn't be read from the rubber. This ${matched.innerRimWidthMm} mm rim normally runs ${matched.recommendedTireWidthRangeMm.first}–${matched.recommendedTireWidthRangeMm.last} mm tires—confirm width visually or with a quick ruler check.",
                severity = WarningSeverity.CAUTION
            )
        )

        return RimAnalysis(
            rawInput = rawText,
            rimSpec = matched,
            tubeRecommendations = tubes,
            warnings = warnings
        )
    }

    /**
     * ETRTO / Sheldon Brown practical tire-width compatibility range for an internal rim width.
     */
    internal fun recommendedTireWidthsForInnerRim(innerWidthMm: Int): IntRange = when {
        innerWidthMm <= 13 -> 18..25
        innerWidthMm <= 15 -> 23..32
        innerWidthMm <= 17 -> 25..50
        innerWidthMm <= 19 -> 28..62
        innerWidthMm <= 21 -> 35..64
        innerWidthMm <= 23 -> 38..66
        innerWidthMm <= 25 -> 42..72
        innerWidthMm <= 35 -> 52..80
        else -> 62..120
    }
}
