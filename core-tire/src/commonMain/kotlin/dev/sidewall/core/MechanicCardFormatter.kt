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
    val shopChecklistLines: List<String>,
    val activeSystem: MeasurementSystem = MeasurementSystem.ISO,
    val availableSystems: List<MeasurementSystem> = emptyList(),
    val isRimOnly: Boolean = false,
    val rimValidated: Boolean = false,
    val tubeBuyingGuide: TubeBuyingGuide? = null
)

/**
 * Pure-Kotlin display rule for wheelset rim badges so rim dimensions inferred solely
 * from a tire sidewall are never shown as validated rim measurements.
 */
object WheelRimDisplayPolicy {
    fun isRimValidated(wheel: WheelSpecRecord, hasRimPhoto: Boolean): Boolean =
        wheel.innerRimWidthMm != null || hasRimPhoto

    /**
     * Returns the rim badge label to show on a wheelset card, or `null` when the rim
     * diameter is only inferred from a confirmed tire size without a rim measurement or photo.
     */
    fun badgeText(wheel: WheelSpecRecord, hasRimPhoto: Boolean): String? = when {
        wheel.innerRimWidthMm != null -> "Rim ${wheel.bsdMm}×${wheel.innerRimWidthMm}"
        hasRimPhoto -> "Rim ${wheel.bsdMm} mm"
        wheel.etrtoCode == null -> "Rim ${wheel.bsdMm} mm (inferred)"
        else -> null
    }
}

object MechanicCardFormatter {

    fun fromSidewallAnalysis(
        analysis: SidewallAnalysis,
        valveType: ValveType = ValveType.UNKNOWN,
        bikeName: String? = null,
        preferredSystem: MeasurementSystem? = null,
        rimValidated: Boolean = false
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
                shopChecklistLines = listOf("Bike: $title", "Valve: ${valveType.displayName}"),
                rimValidated = rimValidated
            )
        }

        val labels = tire.equivalentLabels
        val effectivePref = preferredSystem ?: MeasurementSystem.ISO
        val display = TireDisplayFormatter.formatTireDisplay(tire, effectivePref, analysis.parsedMarkings)
        val primaryHeadline = if (preferredSystem == null) tire.etrtoCode else display.primaryLabel
        val secondary = if (preferredSystem == null) {
            listOfNotNull(labels.french, labels.imperial).joinToString(" • ")
        } else {
            display.secondaryLabel
        }
        val rawTopTubes = analysis.tubeRecommendations.map { it.boxLabel }.take(3)
        val formattedTopTubes = if (preferredSystem == null) {
            rawTopTubes
        } else {
            analysis.tubeRecommendations.take(3).map { tube ->
                TireDisplayFormatter.formatTubeLabel(tube, tire, preferredSystem)
            }.distinct()
        }
        val buyingGuide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = valveType,
            preferredSystem = preferredSystem ?: MeasurementSystem.FRENCH
        )
        val primaryTube = rawTopTubes.firstOrNull()?.let(::cleanShoppingTubeLabel) ?: tire.etrtoCode
        val pressureLabel = if (preferredSystem == null) {
            formatPressure(analysis.pressure)
        } else {
            TireDisplayFormatter.formatPressure(analysis.pressure, preferredSystem)
        }
        val replacementMin = (tire.widthMm - 3).coerceAtLeast(18)
        val replacementMax = tire.widthMm + 3
        val replacementGuidance = if (rimValidated) {
            "Fits ${tire.bsdMm} mm wheels (${labels.wheelClass}); similar replacement widths: ${replacementMin}–${replacementMax} mm."
        } else {
            "Inferred ${tire.bsdMm} mm rim (${labels.wheelClass}) from tire size; similar replacement widths: ${replacementMin}–${replacementMax} mm."
        }

        val query = buildShoppingQuery(sizeToken = primaryTube, valveType = valveType)

        val checklist = buildList {
            add("Bike: $title")
            add("Tire Size: $primaryHeadline ($secondary)")
            add("ISO / ETRTO: ${tire.etrtoCode}")
            add("Ask for: ${buyingGuide.askForLine}")
            add("Valve: ${valveType.displayName}")
            if (formattedTopTubes.isNotEmpty()) add("Compatible Tubes: ${formattedTopTubes.joinToString(" / ")}")
            add("Box Check: ${buyingGuide.anyBoxRule}")
            add("Replacement Tire: $replacementGuidance")
            pressureLabel?.let { add("Sidewall Pressure: $it") }
            if (analysis.warnings.isNotEmpty()) {
                add("Watch Out: ${analysis.warnings.joinToString("; ") { it.title }}")
            }
        }

        return MechanicCardModel(
            title = title,
            primaryHeadline = primaryHeadline,
            secondaryLabel = secondary,
            widthConfirmed = !tire.isEstimatedWidth,
            valveLabel = valveType.displayName,
            valveType = valveType,
            pressureLabel = pressureLabel,
            tubeBoxLabels = formattedTopTubes,
            replacementTireGuidance = replacementGuidance,
            warnings = analysis.warnings,
            shoppingSearchQuery = query,
            shopChecklistLines = checklist,
            activeSystem = display.activeSystem,
            availableSystems = display.availableSystems,
            isRimOnly = false,
            rimValidated = rimValidated,
            tubeBuyingGuide = buyingGuide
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
        val buyingGuide = TubeBuyingGuideBuilder.forRim(
            rim = rim,
            recommendations = rimAnalysis.tubeRecommendations,
            valveType = valveType
        )
        val widthRange = rim.recommendedTireWidthRangeMm
        val replacementGuidance =
            "Rim ${rim.etrtoRimCode} supports ~${widthRange.first}–${widthRange.last} mm wide tires (check frame clearance & current tire width)."
        val rimSearchToken = stdName.substringBefore(" ").ifBlank { "${rim.beadSeatDiameterMm}mm" }
        val query = buildShoppingQuery(sizeToken = rimSearchToken, valveType = valveType)

        val checklist = buildList {
            add("Bike: $title")
            add("Rim Marking: ${rim.etrtoRimCode} • $stdName")
            add("Note: Tire width not confirmed from rim alone")
            add("Ask for: ${buyingGuide.askForLine}")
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
            shopChecklistLines = checklist,
            isRimOnly = true,
            rimValidated = true,
            tubeBuyingGuide = buyingGuide
        )
    }

    fun fromBikeWheel(
        bike: BikeProfile,
        wheel: WheelSpecRecord,
        preferredSystem: MeasurementSystem? = null
    ): MechanicCardModel {
        val title = if (wheel.position == WheelPosition.BOTH) {
            bike.name
        } else {
            "${bike.name} — ${wheel.position.displayName}"
        }
        val hasRimPhoto = bike.photos.any { it.kind == BikePhotoKind.RIM }
        val rimValidated = WheelRimDisplayPolicy.isRimValidated(wheel, hasRimPhoto)

        // True wheel-rim fallback record (has measured internal rim width, unconfirmed tire width)
        if (!wheel.widthConfirmed && wheel.innerRimWidthMm != null) {
            val rimAnalysis = RimMarkingParser.analyze(wheel.sourceMarking)
                .takeIf { it.rimSpec?.beadSeatDiameterMm == wheel.bsdMm }
                ?: RimMarkingParser.analyze("${wheel.bsdMm}x${wheel.innerRimWidthMm}")
            val base = fromRimAnalysis(rimAnalysis, wheel.valveType, title)
            return applyFrameClearance(applySavedPressure(base, wheel.pressureSummary, preferredSystem), bike.maxFrameClearanceMm)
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
        val base = fromSidewallAnalysis(
            analysis = analysis,
            valveType = wheel.valveType,
            bikeName = title,
            preferredSystem = preferredSystem,
            rimValidated = rimValidated
        ).copy(widthConfirmed = wheel.widthConfirmed)
        return applyFrameClearance(applySavedPressure(base, wheel.pressureSummary, preferredSystem), bike.maxFrameClearanceMm)
    }

    /**
     * Builds a concise, copy-and-buy friendly share message for Android's Share Sheet
     * alongside the rendered Shop Card PNG.
     */
    fun buildShareText(card: MechanicCardModel, shoppingUrl: String? = null): String = buildList {
        add("${card.title} — ${card.primaryHeadline}")
        if (card.secondaryLabel.isNotBlank()) add(card.secondaryLabel)
        if (card.tubeBoxLabels.isNotEmpty()) {
            add("Tube to buy: ${card.tubeBoxLabels.joinToString(" / ")}")
        }
        add("Valve: ${card.valveLabel}")
        card.pressureLabel?.takeIf { it.isNotBlank() }?.let { add("Pressure: $it") }
        add("Replacement tire: ${card.replacementTireGuidance}")
        if (card.warnings.isNotEmpty()) {
            add("Watch out: ${card.warnings.joinToString("; ") { it.title }}")
        }
        val cleanUrl = shoppingUrl?.takeIf { it.isNotBlank() }
        if (cleanUrl != null) {
            add("Search online: $cleanUrl")
        } else if (card.shoppingSearchQuery.isNotBlank()) {
            add("Search online: ${card.shoppingSearchQuery}")
        }
    }.joinToString("\n")

    private fun applyFrameClearance(card: MechanicCardModel, maxFrameClearanceMm: Int?): MechanicCardModel {
        val sentence = TireClearanceCalculator.summarySentence(maxFrameClearanceMm) ?: return card
        return card.copy(
            replacementTireGuidance = "${card.replacementTireGuidance}\n$sentence",
            shopChecklistLines = card.shopChecklistLines + sentence
        )
    }

    private fun applySavedPressure(
        card: MechanicCardModel,
        savedPressure: String?,
        preferredSystem: MeasurementSystem? = null
    ): MechanicCardModel {
        val raw = savedPressure?.takeIf { it.isNotBlank() }
        val pressure = when {
            raw == null -> card.pressureLabel
            preferredSystem != null -> {
                val parsed = SidewallParser.extractPressure(raw)
                TireDisplayFormatter.formatPressure(parsed, preferredSystem) ?: raw
            }
            else -> raw
        } ?: return card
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
