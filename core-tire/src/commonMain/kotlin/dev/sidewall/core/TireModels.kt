package dev.sidewall.core

import kotlinx.serialization.Serializable

/**
 * Naming system detected on a bicycle tire sidewall.
 */
enum class TireSystem(val displayName: String) {
    ISO_ETRTO("ISO / ETRTO"),
    FRENCH("French"),
    IMPERIAL_DECIMAL("Imperial (Decimal)"),
    IMPERIAL_FRACTIONAL("Imperial (Fractional)"),
    GERMAN_THREE_PART("European 3-Part Fractional"),
    EURO_HYBRID("European Hybrid (in × mm)")
}

enum class WarningSeverity {
    INFO,
    CAUTION
}

data class TireWarning(
    val title: String,
    val detail: String,
    val severity: WarningSeverity = WarningSeverity.CAUTION
)

/**
 * Canonical bicycle Bead Seat Diameter (BSD) standard per ISO 5775 / ETRTO.
 */
data class BeadSeatStandard(
    val bsdMm: Int,
    val commonName: String,
    val frenchFamily: String?,
    val imperialFamily: String,
    val typicalBikes: String
)

data class EquivalentLabels(
    val etrto: String,
    val french: String?,
    val imperial: String,
    val wheelClass: String
)

enum class MatchConfidence(val label: String) {
    EXACT("Confirmed from Sidewall"),
    HEURISTIC("Best Guess — Double-Check"),
    DIAMETER_ONLY("Wheel Size Only — Width Unsure")
}

data class TireSize(
    val widthMm: Int,
    val bsdMm: Int,
    val sourceMarking: String,
    val sourceSystem: TireSystem,
    val isEstimatedWidth: Boolean = false,
    val confidence: MatchConfidence = MatchConfidence.EXACT,
    val equivalentLabels: EquivalentLabels,
    val warnings: List<TireWarning> = emptyList()
) {
    val etrtoCode: String get() = "$widthMm-$bsdMm"
}

data class PressureRating(
    val minPsi: Int?,
    val maxPsi: Int?,
    val minBar: Double?,
    val maxBar: Double?,
    val rawText: String
)

enum class TubeFitQuality(val label: String) {
    EXACT("Best Match"),
    COMPATIBLE_ALIAS("Also Fits (Same Rim Size)"),
    EMERGENCY_STRETCH("Close Stretch Fit")
}

data class TubeRecommendation(
    val boxLabel: String,
    val etrtoRange: String,
    val fitQuality: TubeFitQuality,
    val notes: String,
    val shelfAliases: List<String> = emptyList(),
    val brandCodes: List<String> = emptyList(),
    val isSweetSpot: Boolean = false
)

data class ValveGuideItem(
    val name: String,
    val aliases: String,
    val rimHoleMm: String,
    val howToSpot: String,
    val tip: String
)

data class SidewallAnalysis(
    val rawInput: String,
    val primaryTire: TireSize?,
    val alternateTires: List<TireSize>,
    val pressure: PressureRating?,
    val tubeRecommendations: List<TubeRecommendation>,
    val warnings: List<TireWarning>,
    val parsedMarkings: List<String>,
    val tubelessMarkingDetected: Boolean = false
) {
    val hasTireSize: Boolean get() = primaryTire != null
}

/**
 * Schema shared between fixtures/sidewall/manifest.json and the Android validation bench.
 */
@Serializable
data class CanonicalFixture(
    val id: String,
    val file: String,
    val difficulty: String,
    val style: String,
    val visibleText: String,
    val expectedIsoWidthMm: Int? = null,
    val expectedIsoBsdMm: Int? = null,
    val expectedPressurePsiMin: Int? = null,
    val expectedPressurePsiMax: Int? = null,
    val notes: String = "",
    val license: String = "",
    val sourceTitle: String = "",
    val sourceUrl: String = ""
)
