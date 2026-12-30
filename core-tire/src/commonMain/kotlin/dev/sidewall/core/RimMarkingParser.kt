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

    // Some rim makers (notably Ryde, e.g. "29C x 622") print inner width + profile suffix first.
    // Requiring an explicit C/TC/TSS suffix and x/×/* separator prevents colliding with tire ETRTO like "29-622".
    private val widthFirstRimStampRegex = Regex(
        """(?i)(?:etrto\s*)?(?<![0-9A-Za-z-])(\d{2})(?:\.\d)?\s*(tc|tss|c)\s*[x×*]\s*(\d{3})(?![0-9A-Za-z])"""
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

            matched = buildRimSpec(bsd, innerWidth, m.groupValues[3], m.value.trim())
            break
        }

        if (matched == null) {
            for (m in widthFirstRimStampRegex.findAll(scrubbed)) {
                val innerWidth = m.groupValues[1].toIntOrNull() ?: continue
                val bsd = m.groupValues[3].toIntOrNull() ?: continue
                if (!TireStandards.isKnownBicycleBsd(bsd)) continue
                if (innerWidth !in 12..85) continue

                matched = buildRimSpec(bsd, innerWidth, m.groupValues[2], m.value.trim())
                break
            }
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
                detail = "Rim ${matched.etrtoRimCode} tells us your wheel size (${matched.beadSeatDiameterMm} mm), but we couldn't read the tire width from the rubber. A ${matched.innerRimWidthMm} mm rim usually fits ${matched.recommendedTireWidthRangeMm.first}–${matched.recommendedTireWidthRangeMm.last} mm tires — check the tire width visually or with a quick ruler.",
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

    private fun buildRimSpec(bsd: Int, innerWidth: Int, rawSuffix: String, sourceMarking: String): RimSpec {
        val suffix = when (rawSuffix.uppercase()) {
            "TSS" -> "TSS"
            "TC" -> "TC"
            "C" -> "C"
            else -> ""
        }
        return RimSpec(
            beadSeatDiameterMm = bsd,
            innerRimWidthMm = innerWidth,
            sourceMarking = sourceMarking,
            matchedStandard = TireStandards.byBsdMm[bsd],
            recommendedTireWidthRangeMm = recommendedTireWidthsForInnerRim(innerWidth),
            widthConfirmed = false,
            rimProfileSuffix = suffix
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
