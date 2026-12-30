package dev.sidewall.core

/**
 * Pure-Kotlin comparison model between an existing saved wheel record and a fresh AI re-scan
 * of one of the bike's saved photos.
 */
data class RescanComparison(
    val bikeId: String,
    val bikeName: String,
    val photoId: String,
    val photoKind: BikePhotoKind,
    val engineLabel: String,
    val targetWheelId: String?,
    val currentHeadline: String,
    val currentDetails: String,
    val newHeadline: String,
    val newDetails: String,
    val newRawText: String,
    val hasNewMatch: Boolean,
    val hasChanges: Boolean,
    val isLikelyDowngrade: Boolean,
    val proposedWheel: WheelSpecRecord?
)

object RescanComparisonBuilder {

    fun build(
        bike: BikeProfile,
        photo: BikePhotoRecord,
        engineLabel: String,
        newAnalysis: SidewallAnalysis,
        newRimAnalysis: RimAnalysis?,
        targetWheelIdOverride: String? = null,
        preferredSystem: MeasurementSystem = MeasurementSystem.FRENCH
    ): RescanComparison {
        val targetWheel = when {
            targetWheelIdOverride != null -> bike.wheels.firstOrNull { wheelKey(it) == targetWheelIdOverride }
            else -> bike.wheels.firstOrNull()
        }

        val currentHeadline = formatExistingWheelHeadline(targetWheel, preferredSystem)
        val currentDetails = formatExistingWheelDetails(targetWheel)

        val newTire = newAnalysis.primaryTire
        val newRim = newRimAnalysis?.rimSpec
        val newPressure = MechanicCardFormatter.formatPressure(newAnalysis.pressure)

        val proposedWheel: WheelSpecRecord? = when {
            newTire != null -> WheelSpecRecord(
                id = targetWheel?.id.orEmpty(),
                label = targetWheel?.label.orEmpty(),
                position = targetWheel?.position ?: WheelPosition.BOTH,
                etrtoWidthMm = newTire.widthMm,
                bsdMm = newTire.bsdMm,
                innerRimWidthMm = targetWheel?.innerRimWidthMm,
                widthConfirmed = !newTire.isEstimatedWidth,
                sourceMarking = newTire.sourceMarking,
                valveType = targetWheel?.valveType ?: ValveType.UNKNOWN,
                pressureSummary = newPressure ?: targetWheel?.pressureSummary
            )
            newRim != null -> WheelSpecRecord(
                id = targetWheel?.id.orEmpty(),
                label = targetWheel?.label.orEmpty(),
                position = targetWheel?.position ?: WheelPosition.BOTH,
                etrtoWidthMm = null,
                bsdMm = newRim.beadSeatDiameterMm,
                innerRimWidthMm = newRim.innerRimWidthMm,
                widthConfirmed = false,
                sourceMarking = newRim.sourceMarking,
                valveType = targetWheel?.valveType ?: ValveType.UNKNOWN,
                pressureSummary = targetWheel?.pressureSummary
            )
            else -> null
        }

        val hasNewMatch = proposedWheel != null
        val newHeadline = when {
            newTire != null -> TireDisplayFormatter.formatTireDisplay(newTire, preferredSystem, newAnalysis.parsedMarkings).primaryLabel
            newRim != null -> "${newRim.etrtoRimCode} Rim"
            else -> "No size detected"
        }
        val newDetails = when {
            newTire != null -> buildList {
                add(newTire.etrtoCode)
                add(if (newTire.isEstimatedWidth) "Estimated width" else "Confirmed width")
                newPressure?.let { add(it) }
            }.joinToString(" · ")
            newRim != null -> "${newRim.beadSeatDiameterMm} mm rim · ${newRim.innerRimWidthMm} mm inside"
            else -> "Try a different engine or keep your existing record."
        }

        val hasChanges = when {
            proposedWheel == null -> false
            targetWheel == null -> true
            else -> targetWheel.etrtoWidthMm != proposedWheel.etrtoWidthMm ||
                targetWheel.bsdMm != proposedWheel.bsdMm ||
                targetWheel.innerRimWidthMm != proposedWheel.innerRimWidthMm ||
                targetWheel.widthConfirmed != proposedWheel.widthConfirmed ||
                targetWheel.pressureSummary != proposedWheel.pressureSummary
        }

        val isLikelyDowngrade = when {
            !hasNewMatch && targetWheel != null -> true
            targetWheel != null && targetWheel.widthConfirmed && proposedWheel != null && !proposedWheel.widthConfirmed -> true
            else -> false
        }

        return RescanComparison(
            bikeId = bike.id,
            bikeName = bike.name,
            photoId = photo.id,
            photoKind = photo.kind,
            engineLabel = engineLabel,
            targetWheelId = targetWheel?.let(::wheelKey),
            currentHeadline = currentHeadline,
            currentDetails = currentDetails,
            newHeadline = newHeadline,
            newDetails = newDetails,
            newRawText = newAnalysis.rawInput,
            hasNewMatch = hasNewMatch,
            hasChanges = hasChanges,
            isLikelyDowngrade = isLikelyDowngrade,
            proposedWheel = proposedWheel
        )
    }

    fun wheelKey(wheel: WheelSpecRecord): String =
        wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }

    private fun formatExistingWheelHeadline(
        wheel: WheelSpecRecord?,
        preferredSystem: MeasurementSystem
    ): String {
        if (wheel == null) return "No wheel saved yet"
        val width = wheel.etrtoWidthMm
        if (width != null) {
            val labels = TireStandards.buildEquivalentLabels(width, wheel.bsdMm)
            val synthetic = TireSize(
                widthMm = width,
                bsdMm = wheel.bsdMm,
                sourceMarking = wheel.sourceMarking,
                sourceSystem = TireSystem.ISO_ETRTO,
                isEstimatedWidth = !wheel.widthConfirmed,
                equivalentLabels = labels
            )
            return TireDisplayFormatter.formatTireDisplay(synthetic, preferredSystem).primaryLabel
        }
        return wheel.innerRimWidthMm?.let { "${wheel.bsdMm}×$it Rim" } ?: "ISO ${wheel.bsdMm} mm"
    }

    private fun formatExistingWheelDetails(wheel: WheelSpecRecord?): String {
        if (wheel == null) return "Saving will add this wheel to the bike."
        return buildList {
            wheel.etrtoCode?.let { add(it) } ?: add("${wheel.bsdMm} mm rim")
            add(if (wheel.widthConfirmed) "Confirmed width" else "Estimated width")
            wheel.pressureSummary?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.joinToString(" · ")
    }
}
