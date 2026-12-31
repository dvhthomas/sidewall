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
    val replacementTireGuidance: String = "",
    val warnings: List<TireWarning>,
    val shoppingSearchQuery: String,
    val shopChecklistLines: List<String>,
    val activeSystem: MeasurementSystem = MeasurementSystem.ISO,
    val availableSystems: List<MeasurementSystem> = emptyList(),
    val isRimOnly: Boolean = false,
    val rimValidated: Boolean = false,
    val tubeBuyingGuide: TubeBuyingGuide? = null,
    val rimSummary: String? = null,
    val frameClearanceSummary: String? = null,
    val innerRimWidthMm: Int? = null,
    val rimDepthMm: Int? = null,
    val preferredStemLengthMm: Int? = null,
    val maxFrameClearanceMm: Int? = null,
    val hasFendersOrRack: Boolean = false,
    val bsdMm: Int? = null,
    val inferredRimInfo: InferredRimInfo? = null
)

/**
 * Rim facts that can be reliably inferred from a tire marking alone (before scanning,
 * photographing, or typing rim measurements), plus a suggestion to add rim details for
 * extra certainty on inside width and rim height.
 */
data class InferredRimInfo(
    val bsdMm: Int,
    val wheelClass: String,
    val summaryLine: String,
    val detailLine: String,
    val addDetailsSuggestion: String
)

/**
 * Pure-Kotlin display rule for wheelset rim badges so rim dimensions inferred solely
 * from a tire sidewall are never shown as validated rim measurements.
 */
object WheelRimDisplayPolicy {
    fun isRimValidated(wheel: WheelSpecRecord, hasRimPhoto: Boolean): Boolean =
        wheel.innerRimWidthMm != null || wheel.rimDepthMm != null || hasRimPhoto

    /**
     * Returns the rim badge label to show on a wheelset card, or `null` when the rim
     * diameter is only inferred from a confirmed tire size without a rim measurement or photo.
     */
    fun badgeText(wheel: WheelSpecRecord, hasRimPhoto: Boolean): String? = when {
        wheel.innerRimWidthMm != null -> "Rim ${wheel.bsdMm}×${wheel.innerRimWidthMm}"
        wheel.rimDepthMm != null -> "Rim ${wheel.rimDepthMm} mm tall"
        hasRimPhoto -> "Rim ${wheel.bsdMm} mm"
        wheel.etrtoCode == null -> "Rim ${wheel.bsdMm} mm (inferred)"
        else -> null
    }

    /**
     * Builds the known rim diameter and wheel class inferred from a tire's bead seat diameter
     * (BSD), paired with a plain-English nudge to scan, photograph, or type rim details for
     * extra certainty (inside rim width & rim height are not printed on the tire).
     */
    fun inferFromTire(bsdMm: Int): InferredRimInfo {
        val wheelClass = TireStandards.byBsdMm[bsdMm]?.commonName ?: "ISO $bsdMm mm"
        return InferredRimInfo(
            bsdMm = bsdMm,
            wheelClass = wheelClass,
            summaryLine = "$bsdMm mm rim (from tire)",
            detailLine = wheelClass,
            addDetailsSuggestion = "Scan, photo, or type rim details to confirm"
        )
    }
}

object MechanicCardFormatter {

    fun fromSidewallAnalysis(
        analysis: SidewallAnalysis,
        valveType: ValveType = ValveType.UNKNOWN,
        bikeName: String? = null,
        preferredSystem: MeasurementSystem? = null,
        rimValidated: Boolean = false,
        innerRimWidthMm: Int? = null,
        rimDepthMm: Int? = null,
        preferredStemLengthMm: Int? = null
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
                replacementTireGuidance = "",
                warnings = analysis.warnings,
                shoppingSearchQuery = buildShoppingQuery(sizeToken = null, valveType = valveType, preferredStemLengthMm = preferredStemLengthMm),
                shopChecklistLines = listOf("Bike: $title", "Valve: ${valveType.displayName}"),
                rimValidated = rimValidated,
                preferredStemLengthMm = preferredStemLengthMm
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
            preferredSystem = preferredSystem ?: MeasurementSystem.FRENCH,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm
        )
        val primaryTube = rawTopTubes.firstOrNull()?.let(::cleanShoppingTubeLabel) ?: tire.etrtoCode
        val pressureLabel = if (preferredSystem == null) {
            formatPressure(analysis.pressure)
        } else {
            TireDisplayFormatter.formatPressure(analysis.pressure, preferredSystem)
        }
        val rimSummary = buildRimSummary(
            bsdMm = tire.bsdMm,
            innerRimWidthMm = innerRimWidthMm,
            rimDepthMm = rimDepthMm,
            valveType = valveType,
            preferredStemLengthMm = preferredStemLengthMm
        )

        val query = buildShoppingQuery(
            sizeToken = primaryTube,
            valveType = valveType,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm
        )

        val checklist = buildList {
            add("Bike: $title")
            add("Tire Size: $primaryHeadline ($secondary)")
            add("ISO / ETRTO: ${tire.etrtoCode}")
            add("Ask for: ${buyingGuide.askForLine}")
            add("Valve: ${valveType.displayName}")
            if (formattedTopTubes.isNotEmpty()) add("Compatible Tubes: ${formattedTopTubes.joinToString(" / ")}")
            add("Box Check: ${buyingGuide.anyBoxRule}")
            rimSummary?.let { add("Wheel Rim: $it") }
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
            replacementTireGuidance = rimSummary.orEmpty(),
            warnings = analysis.warnings,
            shoppingSearchQuery = query,
            shopChecklistLines = checklist,
            activeSystem = display.activeSystem,
            availableSystems = display.availableSystems,
            isRimOnly = false,
            rimValidated = rimValidated || innerRimWidthMm != null || rimDepthMm != null,
            tubeBuyingGuide = buyingGuide,
            rimSummary = rimSummary,
            innerRimWidthMm = innerRimWidthMm,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm,
            bsdMm = tire.bsdMm,
            inferredRimInfo = WheelRimDisplayPolicy.inferFromTire(tire.bsdMm)
        )
    }

    fun fromRimAnalysis(
        rimAnalysis: RimAnalysis,
        valveType: ValveType = ValveType.UNKNOWN,
        bikeName: String? = null,
        rimDepthMm: Int? = null,
        preferredStemLengthMm: Int? = null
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
                replacementTireGuidance = "",
                warnings = rimAnalysis.warnings,
                shoppingSearchQuery = buildShoppingQuery(sizeToken = null, valveType = valveType, preferredStemLengthMm = preferredStemLengthMm),
                shopChecklistLines = listOf("Bike: $title", "Valve: ${valveType.displayName}"),
                preferredStemLengthMm = preferredStemLengthMm
            )
        }

        val stdName = rim.matchedStandard?.commonName ?: "${rim.beadSeatDiameterMm}mm"
        val topTubes = rimAnalysis.tubeRecommendations.map { it.boxLabel }.take(3)
        val buyingGuide = TubeBuyingGuideBuilder.forRim(
            rim = rim,
            recommendations = rimAnalysis.tubeRecommendations,
            valveType = valveType,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm
        )
        val rimSummary = buildRimSummary(
            bsdMm = rim.beadSeatDiameterMm,
            innerRimWidthMm = rim.innerRimWidthMm,
            rimDepthMm = rimDepthMm,
            valveType = valveType,
            preferredStemLengthMm = preferredStemLengthMm,
            explicitWidthRange = rim.recommendedTireWidthRangeMm
        ) ?: "Rim ${rim.etrtoRimCode} supports ~${rim.recommendedTireWidthRangeMm.first}–${rim.recommendedTireWidthRangeMm.last} mm wide tires."
        val rimSearchToken = stdName.substringBefore(" ").ifBlank { "${rim.beadSeatDiameterMm}mm" }
        val query = buildShoppingQuery(
            sizeToken = rimSearchToken,
            valveType = valveType,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm
        )

        val checklist = buildList {
            add("Bike: $title")
            add("Rim Marking: ${rim.etrtoRimCode} • $stdName")
            add("Note: Tire width not confirmed from rim alone")
            add("Ask for: ${buyingGuide.askForLine}")
            add("Valve: ${valveType.displayName}")
            if (topTubes.isNotEmpty()) add("Likely Tubes: ${topTubes.joinToString(" / ")}")
            add("Wheel Rim: $rimSummary")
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
            replacementTireGuidance = rimSummary,
            warnings = rimAnalysis.warnings,
            shoppingSearchQuery = query,
            shopChecklistLines = checklist,
            isRimOnly = true,
            rimValidated = true,
            tubeBuyingGuide = buyingGuide,
            rimSummary = rimSummary,
            innerRimWidthMm = rim.innerRimWidthMm,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm,
            bsdMm = rim.beadSeatDiameterMm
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
            val base = fromRimAnalysis(
                rimAnalysis = rimAnalysis,
                valveType = wheel.valveType,
                bikeName = title,
                rimDepthMm = wheel.rimDepthMm,
                preferredStemLengthMm = wheel.preferredStemLengthMm
            )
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
            rimValidated = rimValidated,
            innerRimWidthMm = wheel.innerRimWidthMm,
            rimDepthMm = wheel.rimDepthMm,
            preferredStemLengthMm = wheel.preferredStemLengthMm
        ).copy(widthConfirmed = wheel.widthConfirmed)
        val effectiveGapMm = wheel.maxFrameClearanceMm ?: bike.maxFrameClearanceMm
        return applyFrameClearance(
            card = applySavedPressure(base, wheel.pressureSummary, preferredSystem),
            maxFrameClearanceMm = effectiveGapMm,
            hasFendersOrRack = wheel.hasFendersOrRack
        )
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
        card.rimSummary?.takeIf { it.isNotBlank() }?.let { add("Wheel rim: $it") }
        card.frameClearanceSummary?.takeIf { it.isNotBlank() }?.let { add("Frame clearance: $it") }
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

    private fun buildRimSummary(
        bsdMm: Int,
        innerRimWidthMm: Int?,
        rimDepthMm: Int?,
        valveType: ValveType,
        preferredStemLengthMm: Int? = null,
        explicitWidthRange: IntRange? = null
    ): String? {
        if (innerRimWidthMm == null && rimDepthMm == null) return null
        val parts = buildList {
            if (innerRimWidthMm != null) {
                val widthRange = explicitWidthRange
                    ?: RimMarkingParser.analyze("${bsdMm}x${innerRimWidthMm}").rimSpec?.recommendedTireWidthRangeMm
                val rangeNote = widthRange?.let { " — supports ~${it.first}–${it.last} mm tires" }.orEmpty()
                add("Rim ${bsdMm}×${innerRimWidthMm} (${innerRimWidthMm} mm inside width)$rangeNote")
            }
            if (rimDepthMm != null) {
                val stemNote = if (valveType == ValveType.PRESTA || valveType == ValveType.UNKNOWN) {
                    " → ${TubeBuyingGuideBuilder.recommendedPrestaStemLabel(rimDepthMm, preferredStemLengthMm)}"
                } else {
                    ""
                }
                add("Rim height: $rimDepthMm mm$stemNote")
            }
        }
        return parts.joinToString("\n").ifBlank { null }
    }

    private fun applyFrameClearance(
        card: MechanicCardModel,
        maxFrameClearanceMm: Int?,
        hasFendersOrRack: Boolean = false
    ): MechanicCardModel {
        val eval = TireClearanceCalculator.evaluate(maxFrameClearanceMm, hasFendersOrRack) ?: return card
        val sentence = TireClearanceCalculator.summarySentence(eval.measuredGapMm, eval.hasFendersOrRack) ?: return card
        val combinedGuidance = listOfNotNull(
            card.rimSummary?.takeIf { it.isNotBlank() },
            sentence
        ).joinToString("\n")
        return card.copy(
            maxFrameClearanceMm = eval.measuredGapMm,
            hasFendersOrRack = eval.hasFendersOrRack,
            frameClearanceSummary = sentence,
            replacementTireGuidance = combinedGuidance,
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
            .replace(Regex("(\\d+\\.\\d*?[1-9])0+\\b"), "$1")
            .replace(Regex("(\\d+)\\.00\\b"), "$1.0")
            .replace(Regex("\\s+"), " ")
            .trim()

    internal fun shortValveSearchTerm(valveType: ValveType): String? = when (valveType) {
        ValveType.PRESTA -> "Presta"
        ValveType.SCHRADER -> "Schrader"
        ValveType.DUNLOP -> "Dunlop"
        ValveType.UNKNOWN -> null
    }

    internal fun explicitPrestaSearchStem(rimDepthMm: Int?, preferredStemLengthMm: Int?): String? =
        if (preferredStemLengthMm != null || (rimDepthMm != null && rimDepthMm > 30)) {
            TubeBuyingGuideBuilder.recommendedPrestaSearchStem(rimDepthMm, preferredStemLengthMm)
        } else {
            null
        }

    private fun buildShoppingQuery(
        sizeToken: String?,
        valveType: ValveType,
        rimDepthMm: Int? = null,
        preferredStemLengthMm: Int? = null
    ): String =
        buildList {
            sizeToken?.takeIf { it.isNotBlank() }?.let { add(it) }
            shortValveSearchTerm(valveType)?.let { add(it) }
            if (valveType == ValveType.PRESTA) {
                explicitPrestaSearchStem(rimDepthMm, preferredStemLengthMm)?.let { add(it) }
            }
            add("bike inner tube")
        }.joinToString(" ")
}
