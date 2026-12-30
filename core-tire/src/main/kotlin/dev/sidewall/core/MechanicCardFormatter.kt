package dev.sidewall.core

/**
 * High-contrast, shop-ready summary shown to a bike mechanic or copied when shopping online.
 */
data class MechanicCardModel(
    val title: String,
    val primaryHeadline: String,
    val secondaryLabel: String,
    val widthConfirmed: Boolean,
    val valveLabel: String,
    val valveType: ValveType = ValveType.UNKNOWN,
    val pressureLabel: String?,
    val tubeBoxLabels: List<String>,
    val replacementTireGuidance: String,
    val warnings: List<TireWarning>,
    val shoppingSearchQuery: String,
    val shopChecklistLines: List<String>
)

object MechanicCardFormatter {

    fun fromSidewallAnalysis(
        analysis: SidewallAnalysis,
        valveType: ValveType = ValveType.UNKNOWN,
        bikeName: String? = null
    ): MechanicCardModel {
        val tire = analysis.primaryTire
        val title = bikeName?.takeIf { it.isNotBlank() } ?: "Tire & Tube Card"
        if (tire == null) {
            return MechanicCardModel(
                title = title,
                primaryHeadline = "Size not yet read",
                secondaryLabel = "Try checking the wheel rim or entering the size manually",
                widthConfirmed = false,
                valveLabel = valveType.displayName,
                valveType = valveType,
                pressureLabel = formatPressure(analysis.pressure),
                tubeBoxLabels = emptyList(),
                replacementTireGuidance = "Read the 3-digit ISO bead-seat diameter on the tire or rim first.",
                warnings = analysis.warnings,
                shoppingSearchQuery = buildShoppingQuery(sizeToken = null, valveType = valveType),
                shopChecklistLines = listOf("Bike: $title", "Valve: ${valveType.displayName}")
            )
        }

        val labels = tire.equivalentLabels
        val secondary = listOfNotNull(labels.french, labels.imperial).joinToString(" • ")
        val topTubes = analysis.tubeRecommendations.map { it.boxLabel }.take(3)
        val primaryTube = topTubes.firstOrNull()?.let(::cleanShoppingTubeLabel) ?: tire.etrtoCode
        val pressureLabel = formatPressure(analysis.pressure)
        val replacementMin = (tire.widthMm - 3).coerceAtLeast(18)
        val replacementMax = tire.widthMm + 3
        val replacementGuidance =
            "Fits ${tire.bsdMm} mm wheels (${labels.wheelClass}); similar replacement widths: ${replacementMin}–${replacementMax} mm."

        val query = buildShoppingQuery(sizeToken = primaryTube, valveType = valveType)

        val checklist = buildList {
            add("Bike: $title")
            add("Tire Size (ISO/ETRTO): ${tire.etrtoCode} ($secondary)")
            add("Valve: ${valveType.displayName}")
            if (topTubes.isNotEmpty()) add("Compatible Tubes: ${topTubes.joinToString(" / ")}")
            add("Replacement Tire: $replacementGuidance")
            pressureLabel?.let { add("Sidewall Pressure: $it") }
            if (analysis.warnings.isNotEmpty()) {
                add("Watch Out: ${analysis.warnings.joinToString("; ") { it.title }}")
            }
        }

        return MechanicCardModel(
            title = title,
            primaryHeadline = tire.etrtoCode,
            secondaryLabel = secondary,
            widthConfirmed = !tire.isEstimatedWidth,
            valveLabel = valveType.displayName,
            valveType = valveType,
            pressureLabel = pressureLabel,
            tubeBoxLabels = topTubes,
            replacementTireGuidance = replacementGuidance,
            warnings = analysis.warnings,
            shoppingSearchQuery = query,
            shopChecklistLines = checklist
        )
    }

    fun fromRimAnalysis(
        rimAnalysis: RimAnalysis,
        valveType: ValveType = ValveType.UNKNOWN,
        bikeName: String? = null
    ): MechanicCardModel {
        val rim = rimAnalysis.rimSpec
        val title = bikeName?.takeIf { it.isNotBlank() } ?: "Wheel Rim Card"
        if (rim == null) {
            return MechanicCardModel(
                title = title,
                primaryHeadline = "Rim marking not read",
                secondaryLabel = "Look for a stamp like 622x19C or 559-21 on the rim sticker or metal",
                widthConfirmed = false,
                valveLabel = valveType.displayName,
                valveType = valveType,
                pressureLabel = null,
                tubeBoxLabels = emptyList(),
                replacementTireGuidance = "Read the 3-digit rim diameter first.",
                warnings = rimAnalysis.warnings,
                shoppingSearchQuery = buildShoppingQuery(sizeToken = null, valveType = valveType),
                shopChecklistLines = listOf("Bike: $title", "Valve: ${valveType.displayName}")
            )
        }

        val stdName = rim.matchedStandard?.commonName ?: "${rim.beadSeatDiameterMm}mm"
        val topTubes = rimAnalysis.tubeRecommendations.map { it.boxLabel }.take(3)
        val widthRange = rim.recommendedTireWidthRangeMm
        val replacementGuidance =
            "Rim ${rim.etrtoRimCode} supports ~${widthRange.first}–${widthRange.last} mm wide tires (check frame clearance & current tire width)."
        val rimSearchToken = stdName.substringBefore(" ").ifBlank { "${rim.beadSeatDiameterMm}mm" }
        val query = buildShoppingQuery(sizeToken = rimSearchToken, valveType = valveType)

        val checklist = buildList {
            add("Bike: $title")
            add("Rim Marking: ${rim.etrtoRimCode} • $stdName")
            add("Note: Tire width not confirmed from rim alone")
            add("Valve: ${valveType.displayName}")
            if (topTubes.isNotEmpty()) add("Likely Tubes: ${topTubes.joinToString(" / ")}")
            add("Replacement Tire Range: $replacementGuidance")
        }

        return MechanicCardModel(
            title = title,
            primaryHeadline = "ISO ${rim.beadSeatDiameterMm} mm Rim",
            secondaryLabel = "${rim.etrtoRimCode} • $stdName (width unconfirmed)",
            widthConfirmed = false,
            valveLabel = valveType.displayName,
            valveType = valveType,
            pressureLabel = null,
            tubeBoxLabels = topTubes,
            replacementTireGuidance = replacementGuidance,
            warnings = rimAnalysis.warnings,
            shoppingSearchQuery = query,
            shopChecklistLines = checklist
        )
    }

    fun fromBikeWheel(bike: BikeProfile, wheel: WheelSpecRecord): MechanicCardModel {
        val title = if (wheel.position == WheelPosition.BOTH) {
            bike.name
        } else {
            "${bike.name} — ${wheel.position.displayName}"
        }

        // True wheel-rim fallback record (has measured internal rim width, unconfirmed tire width)
        if (!wheel.widthConfirmed && wheel.innerRimWidthMm != null) {
            val rimAnalysis = RimMarkingParser.analyze(wheel.sourceMarking)
                .takeIf { it.rimSpec?.beadSeatDiameterMm == wheel.bsdMm }
                ?: RimMarkingParser.analyze("${wheel.bsdMm}x${wheel.innerRimWidthMm}")
            val base = fromRimAnalysis(rimAnalysis, wheel.valveType, title)
            return applyFrameClearance(applySavedPressure(base, wheel.pressureSummary), bike.maxFrameClearanceMm)
        }

        // Tire record (either confirmed width or diameter-only sidewall clue such as "29er" / "650B")
        val fromSource = SidewallParser.analyze(wheel.sourceMarking)
            .takeIf {
                it.primaryTire?.bsdMm == wheel.bsdMm &&
                    (wheel.etrtoWidthMm == null || it.primaryTire.widthMm == wheel.etrtoWidthMm)
            }
        val analysis = when {
            fromSource != null -> fromSource
            wheel.etrtoWidthMm != null -> SidewallParser.analyze("${wheel.etrtoWidthMm}-${wheel.bsdMm}")
            else -> SidewallParser.analyze(wheel.sourceMarking)
        }
        val base = fromSidewallAnalysis(analysis, wheel.valveType, title)
            .copy(widthConfirmed = wheel.widthConfirmed)
        return applyFrameClearance(applySavedPressure(base, wheel.pressureSummary), bike.maxFrameClearanceMm)
    }

    private fun applyFrameClearance(card: MechanicCardModel, maxFrameClearanceMm: Int?): MechanicCardModel {
        val sentence = TireClearanceCalculator.summarySentence(maxFrameClearanceMm) ?: return card
        return card.copy(
            replacementTireGuidance = "${card.replacementTireGuidance}\n$sentence",
            shopChecklistLines = card.shopChecklistLines + sentence
        )
    }

    private fun applySavedPressure(card: MechanicCardModel, savedPressure: String?): MechanicCardModel {
        val pressure = savedPressure?.takeIf { it.isNotBlank() } ?: card.pressureLabel
        if (pressure == null) return card
        val lines = if (card.shopChecklistLines.none { it.contains(pressure) }) {
            card.shopChecklistLines + "Sidewall Pressure: $pressure"
        } else {
            card.shopChecklistLines
        }
        return card.copy(pressureLabel = pressure, shopChecklistLines = lines)
    }

    fun formatPressure(pressure: PressureRating?): String? {
        if (pressure == null) return null
        val psi = if (pressure.minPsi != null && pressure.maxPsi != null) {
            "${pressure.minPsi}–${pressure.maxPsi} PSI"
        } else {
            (pressure.maxPsi ?: pressure.minPsi)?.let { "Max $it PSI" }
        }
        val bar = if (pressure.minBar != null && pressure.maxBar != null) {
            "${pressure.minBar}–${pressure.maxBar} BAR"
        } else {
            (pressure.maxBar ?: pressure.minBar)?.let { "$it BAR" }
        }
        return listOfNotNull(psi, bar?.let { "($it)" }).joinToString(" ").ifBlank { null }
    }

    internal fun cleanShoppingTubeLabel(rawLabel: String): String =
        rawLabel
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .replace('×', 'x')
            .replace('–', '-')
            .replace('—', '-')
            .replace(Regex("\\s*x\\s*", RegexOption.IGNORE_CASE), "x")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun buildShoppingQuery(sizeToken: String?, valveType: ValveType): String =
        buildList {
            sizeToken?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (valveType != ValveType.UNKNOWN) add(valveType.searchTerm)
            add("bike inner tube")
        }.joinToString(" ")
}
