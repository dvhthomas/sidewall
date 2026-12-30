package dev.sidewall.core

import kotlin.math.roundToInt

/**
 * Pure-Kotlin helper that bounds replacement tire width recommendations using a rider's
 * measured narrowest frame/fork gap (in mm), leaving safe side clearance for wheel flex and debris.
 */
enum class ClearanceUnit(val shortLabel: String) {
    MM("mm"),
    INCHES("in")
}

data class FrameClearanceResult(
    val measuredGapMm: Int,
    val maxDryTireWidthMm: Int,
    val maxMudTireWidthMm: Int,
    val hasFendersOrRack: Boolean = false
)

object TireClearanceCalculator {
    const val MIN_VALID_GAP_MM = 20
    const val MAX_VALID_GAP_MM = 140
    const val DRY_SIDE_MARGIN_MM = 4
    const val MUD_SIDE_MARGIN_MM = 6
    const val MM_PER_INCH = 25.4

    val quickInchToMmReference: List<Pair<String, Int>> = listOf(
        "1½\"" to 38,
        "1¾\"" to 44,
        "2\"" to 51,
        "2¼\"" to 57,
        "2½\"" to 64
    )

    private val MIXED_FRACTION_REGEX = Regex("""^(\d+)\s*[-\s]\s*(\d+)\s*/\s*(\d+)$""")
    private val SIMPLE_FRACTION_REGEX = Regex("""^(\d+)\s*/\s*(\d+)$""")

    /**
     * Parses a user-entered narrowest-gap measurement in either millimeters or inches
     * (supporting decimals like `1.75` and tape-measure fractions like `1 3/4` or `1-3/4"`),
     * returning the rounded millimeter integer when within [MIN_VALID_GAP_MM]..[MAX_VALID_GAP_MM].
     */
    fun parseGapToMm(rawInput: String, unit: ClearanceUnit): Int? {
        val cleaned = rawInput
            .trim()
            .removeSuffix("\"")
            .removeSuffix("in")
            .removeSuffix("mm")
            .trim()
        if (cleaned.isEmpty()) return null

        val mmValue: Double = when (unit) {
            ClearanceUnit.MM -> cleaned.toDoubleOrNull() ?: return null
            ClearanceUnit.INCHES -> {
                val inches = parseInches(cleaned) ?: return null
                inches * MM_PER_INCH
            }
        }
        if (!mmValue.isFinite() || mmValue <= 0.0) return null
        val rounded = mmValue.roundToInt()
        return rounded.takeIf { it in MIN_VALID_GAP_MM..MAX_VALID_GAP_MM }
    }

    private fun parseInches(cleaned: String): Double? {
        MIXED_FRACTION_REGEX.matchEntire(cleaned)?.let { m ->
            val whole = m.groupValues[1].toDoubleOrNull() ?: return null
            val num = m.groupValues[2].toDoubleOrNull() ?: return null
            val den = m.groupValues[3].toDoubleOrNull() ?: return null
            if (den <= 0.0) return null
            return whole + (num / den)
        }
        SIMPLE_FRACTION_REGEX.matchEntire(cleaned)?.let { m ->
            val num = m.groupValues[1].toDoubleOrNull() ?: return null
            val den = m.groupValues[2].toDoubleOrNull() ?: return null
            if (den <= 0.0) return null
            return num / den
        }
        return cleaned.toDoubleOrNull()
    }

    fun evaluate(measuredGapMm: Int?, hasFendersOrRack: Boolean = false): FrameClearanceResult? {
        if (measuredGapMm == null || measuredGapMm !in MIN_VALID_GAP_MM..MAX_VALID_GAP_MM) {
            return null
        }
        val dryMax = (measuredGapMm - DRY_SIDE_MARGIN_MM * 2).coerceAtLeast(18)
        val mudMax = (measuredGapMm - MUD_SIDE_MARGIN_MM * 2).coerceAtLeast(18)
        return FrameClearanceResult(
            measuredGapMm = measuredGapMm,
            maxDryTireWidthMm = dryMax,
            maxMudTireWidthMm = mudMax,
            hasFendersOrRack = hasFendersOrRack
        )
    }

    /**
     * Intersects a rim's recommended tire width range with the wheelset's measured frame clearance.
     * Returns null if the frame gap is narrower than the rim's minimum safe tire width.
     */
    fun effectiveWidthRange(
        rimRecommendedRangeMm: IntRange,
        measuredGapMm: Int?
    ): IntRange? {
        val clearance = evaluate(measuredGapMm) ?: return rimRecommendedRangeMm
        val cappedMax = minOf(rimRecommendedRangeMm.last, clearance.maxDryTireWidthMm)
        if (cappedMax < rimRecommendedRangeMm.first) return null
        return rimRecommendedRangeMm.first..cappedMax
    }

    fun summarySentence(measuredGapMm: Int?, hasFendersOrRack: Boolean = false): String? {
        val c = evaluate(measuredGapMm, hasFendersOrRack) ?: return null
        val fenderNote = if (c.hasFendersOrRack) " (with fenders/rack)" else ""
        return "Frame/fork gap ${c.measuredGapMm} mm$fenderNote → up to ~${c.maxDryTireWidthMm} mm tires (dry) or ~${c.maxMudTireWidthMm} mm (gravel/mud)."
    }
}
