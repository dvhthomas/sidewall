package dev.sidewall.core

data class RimDepthGuideItem(
    val name: String,
    val rimHeightLabel: String,
    val recommendedStem: String,
    val typicalBikes: String
)

/**
 * Single ranked inner-tube box option shown on the Tube Buying Card.
 */
data class TubeOptionDisplay(
    val primaryBoxLabel: String,
    val etrtoRange: String,
    val fitBadge: String,
    val isBestFit: Boolean,
    val fitReason: String,
    val alternateBoxLabels: List<String> = emptyList()
)

/**
 * Shop-ready inner-tube buying guide derived from a verified tire size (or rim spec).
 *
 * Keeps real bike-shop shelf labels (never fabricates fake Imperial strings like "28 × 1.1–1.5\""),
 * ranks sweet-spot fits ahead of range-edge fits, explains the universal "any box covering …" rule,
 * adds valve stem-length guidance, and lists common Schwalbe/Continental model codes.
 */
data class TubeBuyingGuide(
    val askForLine: String,
    val anyBoxRule: String,
    val valveStemGuidance: String,
    val options: List<TubeOptionDisplay>,
    val commonCodes: List<String>,
    val buyingCaution: String? = null
)

object TubeBuyingGuideBuilder {

    private val etrtoRangeRegex = Regex("""^(\d{2,3})/(\d{2,3})-(\d{3})$""")

    fun forTire(
        tire: TireSize,
        recommendations: List<TubeRecommendation>,
        valveType: ValveType,
        preferredSystem: MeasurementSystem = MeasurementSystem.FRENCH,
        rimDepthMm: Int? = null,
        preferredStemLengthMm: Int? = null
    ): TubeBuyingGuide {
        val topRecs = recommendations.take(3)
        val options = topRecs.mapIndexed { index, rec ->
            val primaryLabel = TireDisplayFormatter.formatTubeLabel(rec, tire, preferredSystem)
            val isBest = rec.isSweetSpot || (index == 0 && rec.fitQuality == TubeFitQuality.EXACT)
            val badge = when {
                isBest -> "Best fit"
                rec.fitQuality == TubeFitQuality.EMERGENCY_STRETCH -> "Close stretch"
                else -> "Also fits"
            }
            val aliases = rec.shelfAliases.filter { !it.equals(primaryLabel, ignoreCase = true) }
            TubeOptionDisplay(
                primaryBoxLabel = primaryLabel,
                etrtoRange = rec.etrtoRange,
                fitBadge = badge,
                isBestFit = isBest,
                fitReason = buildFitReason(tire, rec, isBest),
                alternateBoxLabels = aliases
            )
        }

        val askSizeToken = buildAskSizeToken(tire, options.firstOrNull()?.primaryBoxLabel)
        val askForLine = buildAskForLine(
            sizeToken = askSizeToken,
            valveType = valveType,
            widthConfirmed = !tire.isEstimatedWidth,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm
        )
        val anyBoxRule = buildAnyBoxRule(tire)
        val commonCodes = resolveBrandCodes(topRecs.flatMap { it.brandCodes }, valveType)
        val caution = buildBuyingCaution(tire, preferredSystem)

        return TubeBuyingGuide(
            askForLine = askForLine,
            anyBoxRule = anyBoxRule,
            valveStemGuidance = valveStemGuidance(valveType, rimDepthMm, preferredStemLengthMm),
            options = options,
            commonCodes = commonCodes,
            buyingCaution = caution
        )
    }

    fun forRim(
        rim: RimSpec,
        recommendations: List<TubeRecommendation>,
        valveType: ValveType,
        rimDepthMm: Int? = null,
        preferredStemLengthMm: Int? = null
    ): TubeBuyingGuide {
        val topRecs = recommendations.take(3)
        val options = topRecs.map { rec ->
            val primaryLabel = rec.boxLabel.replace(Regex("""\s*\([^)]*\)"""), "").trim()
            TubeOptionDisplay(
                primaryBoxLabel = primaryLabel,
                etrtoRange = rec.etrtoRange,
                fitBadge = "Possible fit",
                isBestFit = false,
                fitReason = "Matches ${rim.beadSeatDiameterMm} mm rim — confirm tire width first",
                alternateBoxLabels = rec.shelfAliases.filter { !it.equals(primaryLabel, ignoreCase = true) }
            )
        }

        val family = rimFamilyLabel(rim.beadSeatDiameterMm, rim.recommendedTireWidthRangeMm.last)
        val askForLine = when (valveType) {
            ValveType.PRESTA -> "$family Presta tube (${recommendedPrestaStemLabel(rimDepthMm, preferredStemLengthMm)}, confirm tire width)"
            ValveType.SCHRADER -> "$family Schrader tube (confirm tire width first)"
            ValveType.DUNLOP -> "$family Dunlop / Woods tube (confirm tire width first)"
            ValveType.UNKNOWN -> "$family tube (check valve & confirm tire width)"
        }
        val widthRange = rim.recommendedTireWidthRangeMm
        val anyBoxRule =
            "Match rim diameter ${rim.beadSeatDiameterMm} mm ($family) first, then pick a tube covering your tire width (~${widthRange.first}–${widthRange.last} mm)."
        val commonCodes = resolveBrandCodes(topRecs.flatMap { it.brandCodes }, valveType)

        return TubeBuyingGuide(
            askForLine = askForLine,
            anyBoxRule = anyBoxRule,
            valveStemGuidance = valveStemGuidance(valveType, rimDepthMm, preferredStemLengthMm),
            options = options,
            commonCodes = commonCodes,
            buyingCaution = null
        )
    }

    fun recommendedPrestaStemLabel(rimDepthMm: Int?, preferredStemLengthMm: Int? = null): String = when {
        preferredStemLengthMm != null -> "$preferredStemLengthMm mm stem"
        rimDepthMm == null -> "40–48 mm stem"
        rimDepthMm <= 30 -> "40–48 mm stem"
        rimDepthMm <= 48 -> "60 mm stem"
        rimDepthMm <= 68 -> "80 mm stem"
        else -> "80 mm stem + valve extender"
    }

    fun recommendedPrestaSearchStem(rimDepthMm: Int?, preferredStemLengthMm: Int? = null): String = when {
        preferredStemLengthMm != null -> "${preferredStemLengthMm}mm"
        rimDepthMm == null || rimDepthMm <= 30 -> "48mm"
        rimDepthMm <= 48 -> "60mm"
        else -> "80mm"
    }

    fun valveStemGuidance(
        valveType: ValveType,
        rimDepthMm: Int? = null,
        preferredStemLengthMm: Int? = null
    ): String = when (valveType) {
        ValveType.PRESTA -> when {
            preferredStemLengthMm != null && rimDepthMm != null ->
                "$preferredStemLengthMm mm stem selected for your $rimDepthMm mm rim"
            preferredStemLengthMm != null ->
                "$preferredStemLengthMm mm Presta stem selected"
            rimDepthMm == null -> "40–48 mm fits most everyday rims · tall rims need 60–80 mm"
            rimDepthMm <= 30 -> "40–48 mm fits your $rimDepthMm mm rim with room for a pump"
            rimDepthMm <= 48 -> "60 mm recommended for your $rimDepthMm mm rim (~${60 - rimDepthMm} mm pump grip)"
            rimDepthMm <= 68 -> "80 mm recommended for your $rimDepthMm mm rim (~${80 - rimDepthMm} mm pump grip)"
            else -> "Your $rimDepthMm mm rim is taller than an 80 mm stem — add a valve extender"
        }
        ValveType.SCHRADER -> "Standard 35–40 mm Schrader stem fits most rims"
        ValveType.DUNLOP -> "Standard 40 mm Dunlop / Woods (DV) stem — common on Dutch & city bikes"
        ValveType.UNKNOWN -> "Pick Presta or Schrader (or Dunlop) — wrong valve won't fit your rim hole"
    }

    val rimDepthGuide: List<RimDepthGuideItem> = RimDepthTier.entries.map { tier ->
        RimDepthGuideItem(
            name = tier.displayName,
            rimHeightLabel = tier.rimHeightLabel,
            recommendedStem = tier.recommendedStemLabel,
            typicalBikes = tier.typicalBikes
        )
    }

    fun resolveBrandCodes(rawCodes: List<String>, valveType: ValveType): List<String> {
        val valveToken = when (valveType) {
            ValveType.PRESTA -> "SV"
            ValveType.SCHRADER -> "AV"
            ValveType.DUNLOP -> "DV"
            ValveType.UNKNOWN -> "SV/AV"
        }
        return rawCodes
            .map { code ->
                if (code.contains("{VALVE}")) {
                    if (valveType == ValveType.UNKNOWN) {
                        val suffix = code.substringAfter("{VALVE}")
                        val prefix = code.substringBefore("{VALVE}")
                        "${prefix}SV$suffix / AV$suffix"
                    } else {
                        code.replace("{VALVE}", valveToken)
                    }
                } else {
                    code
                }
            }
            .distinct()
            .take(3)
    }

    private fun buildAskSizeToken(tire: TireSize, topBoxLabel: String?): String = when {
        !topBoxLabel.isNullOrBlank() -> topBoxLabel
        tire.bsdMm == 622 && tire.widthMm < 48 -> "700×${tire.widthMm}c"
        tire.bsdMm == 622 -> "29 × ${TireDisplayFormatter.formatInchesWidth(tire.widthMm / 25.4)}\""
        tire.bsdMm == 584 && tire.widthMm < 45 -> "650B × ${tire.widthMm}"
        tire.bsdMm == 584 -> "27.5 × ${TireDisplayFormatter.formatInchesWidth(tire.widthMm / 25.4)}\""
        else -> tire.etrtoCode
    }

    private fun buildAskForLine(
        sizeToken: String,
        valveType: ValveType,
        widthConfirmed: Boolean,
        rimDepthMm: Int? = null,
        preferredStemLengthMm: Int? = null
    ): String {
        val widthNote = if (!widthConfirmed) " (confirm tire width)" else ""
        return when (valveType) {
            ValveType.PRESTA -> "$sizeToken Presta tube (${recommendedPrestaStemLabel(rimDepthMm, preferredStemLengthMm)})$widthNote"
            ValveType.SCHRADER -> "$sizeToken Schrader tube$widthNote"
            ValveType.DUNLOP -> "$sizeToken Dunlop / Woods tube$widthNote"
            ValveType.UNKNOWN -> "$sizeToken tube (check valve type)$widthNote"
        }
    }

    private fun buildAnyBoxRule(tire: TireSize): String {
        val family = rimFamilyLabel(tire.bsdMm, tire.widthMm)
        val widthNote = if (tire.bsdMm == 622 && tire.widthMm < 48) {
            "${tire.widthMm} mm"
        } else {
            val inches = TireDisplayFormatter.formatInchesWidth(tire.widthMm / 25.4)
            "${tire.widthMm} mm (~$inches\")"
        }
        return "Any $family (${tire.bsdMm}) tube covering $widthNote fits — verify ${tire.etrtoCode} on the box."
    }

    private fun buildFitReason(tire: TireSize, rec: TubeRecommendation, isBest: Boolean): String {
        if (rec.fitQuality == TubeFitQuality.COMPATIBLE_ALIAS) {
            return "Compatible rim size — standard bike-shop substitute"
        }
        if (rec.fitQuality == TubeFitQuality.EMERGENCY_STRETCH) {
            return "Close stretch fit — butyl rubber stretches a few mm cleanly"
        }
        val match = etrtoRangeRegex.matchEntire(rec.etrtoRange)
        if (match != null) {
            val lo = match.groupValues[1].toInt()
            val hi = match.groupValues[2].toInt()
            if (isBest) {
                return "${tire.widthMm} mm sits in the sweet spot — lighter & easier to install"
            }
            if (tire.widthMm - lo <= 2) {
                return "${tire.widthMm} mm is near the narrow edge — slightly thicker rubber"
            }
            if (hi - tire.widthMm <= 2) {
                return "${tire.widthMm} mm is near the wide edge — stretches slightly thinner"
            }
        }
        return rec.notes
    }

    private fun buildBuyingCaution(tire: TireSize, preferredSystem: MeasurementSystem): String? = when {
        tire.bsdMm == 622 && tire.widthMm < 48 && preferredSystem == MeasurementSystem.IMPERIAL ->
            "Look for 700c boxes on the shelf — avoid 28 × 1½\" (635 mm) roadster tubes."
        tire.bsdMm == 559 ->
            "Decimal 26\" (559 mm) only — not fractional 26 × 1⅜\" (590 mm)."
        tire.bsdMm == 590 ->
            "Fractional 26 × 1⅜\" (590 mm) — do not buy standard 26\" MTB (559 mm)."
        tire.bsdMm == 349 ->
            "Brompton 16 × 1⅜\" (349 mm) — larger than kids 16\" (305 mm)."
        tire.bsdMm == 451 ->
            "BMX race / minivelo 20\" (451 mm) — larger than standard 20\" (406 mm)."
        else -> null
    }

    private fun rimFamilyLabel(bsdMm: Int, widthMm: Int): String = when (bsdMm) {
        622 -> if (widthMm >= 48) "29\"" else "700c"
        584 -> if (widthMm >= 45) "27.5\"" else "650B / 27.5\""
        559 -> "26\" decimal"
        590 -> "26 × 1⅜\""
        630 -> "27\""
        635 -> "28 × 1½\""
        571 -> if (widthMm >= 40) "26 × 1¾\"" else "650C"
        507 -> "24\" decimal"
        406 -> "20\""
        349 -> "16 × 1⅜\" Brompton"
        305 -> "16\""
        else -> "$bsdMm mm"
    }
}
