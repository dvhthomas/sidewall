package dev.sidewall.core

/**
 * Pure-Kotlin helper that bounds replacement tire width recommendations using a rider's
 * measured narrowest frame/fork gap (in mm), leaving safe side clearance for wheel flex and debris.
 */
data class FrameClearanceResult(
    val measuredGapMm: Int,
    val maxDryTireWidthMm: Int,
    val maxMudTireWidthMm: Int
)

object TireClearanceCalculator {
    const val MIN_VALID_GAP_MM = 20
    const val MAX_VALID_GAP_MM = 140
    const val DRY_SIDE_MARGIN_MM = 4
    const val MUD_SIDE_MARGIN_MM = 6

    fun evaluate(measuredGapMm: Int?): FrameClearanceResult? {
        if (measuredGapMm == null || measuredGapMm !in MIN_VALID_GAP_MM..MAX_VALID_GAP_MM) {
            return null
        }
        val dryMax = (measuredGapMm - DRY_SIDE_MARGIN_MM * 2).coerceAtLeast(18)
        val mudMax = (measuredGapMm - MUD_SIDE_MARGIN_MM * 2).coerceAtLeast(18)
        return FrameClearanceResult(
            measuredGapMm = measuredGapMm,
            maxDryTireWidthMm = dryMax,
            maxMudTireWidthMm = mudMax
        )
    }

    /**
     * Intersects a rim's recommended tire width range with the bike's measured frame clearance.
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

    fun summarySentence(measuredGapMm: Int?): String? {
        val c = evaluate(measuredGapMm) ?: return null
        return "Frame/fork gap ${c.measuredGapMm} mm → up to ~${c.maxDryTireWidthMm} mm tires (dry) or ~${c.maxMudTireWidthMm} mm (gravel/mud)."
    }
}
