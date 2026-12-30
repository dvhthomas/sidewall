package dev.sidewall.core

import kotlinx.serialization.json.Json

data class GarageMutationResult(
    val snapshot: BikeGarageSnapshot,
    val bike: BikeProfile
)

data class GarageDeleteResult(
    val snapshot: BikeGarageSnapshot,
    val deletedBike: BikeProfile
)

data class GarageImportResult(
    val snapshot: BikeGarageSnapshot,
    val importedCount: Int
)

data class GarageMoveWheelResult(
    val snapshot: BikeGarageSnapshot,
    val sourceBike: BikeProfile,
    val targetBike: BikeProfile,
    val movedWheel: WheelSpecRecord
)

/**
 * Pure-Kotlin (KMP) state engine for local bike garage mutations, wheel merging,
 * snapshot JSON serialization, and photo filename safety.
 *
 * Platform repositories (Android `File` / iOS `FileManager`) only supply atomic disk persistence,
 * wall-clock epoch milliseconds, and UUID strings.
 */
object GarageStateEngine {

    const val MIN_CONFIRMED_WIDTH_MM: Int = 18
    const val MAX_CONFIRMED_WIDTH_MM: Int = 150

    private val snapshotJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeSnapshot(snapshot: BikeGarageSnapshot): String =
        snapshotJson.encodeToString(BikeGarageSnapshot.serializer(), snapshot)

    fun decodeSnapshot(jsonText: String): BikeGarageSnapshot =
        snapshotJson.decodeFromString(BikeGarageSnapshot.serializer(), jsonText)

    fun listBikesSorted(snapshot: BikeGarageSnapshot): List<BikeProfile> =
        snapshot.bikes.sortedByDescending { it.updatedAtEpochMs }

    fun wheelKey(wheel: WheelSpecRecord): String =
        wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }

    fun findWheel(bike: BikeProfile, wheelId: String): WheelSpecRecord? =
        bike.wheels.firstOrNull { w -> wheelKey(w) == wheelId || w.id == wheelId }

    fun isSafeRelativePhotoFileName(name: String): Boolean =
        name.isNotBlank() && !name.contains('/') && !name.contains('\\') && !name.contains("..")

    fun buildPhotoFileName(bikeName: String, kind: BikePhotoKind, photoId: String): String {
        val safePrefix = GarageNaming.sanitizeFileComponent(bikeName)
        val kindSlug = kind.name.lowercase()
        return "${safePrefix}_${kindSlug}_${photoId.take(8)}.jpg"
    }

    fun mergeWheel(
        existing: List<WheelSpecRecord>,
        incoming: WheelSpecRecord,
        addAsSeparateSet: Boolean
    ): List<WheelSpecRecord> {
        if (addAsSeparateSet) {
            return existing + incoming
        }
        val incomingGroup = incoming.label.trim().lowercase()
        val otherGroups = existing.filter { it.label.trim().lowercase() != incomingGroup }
        val sameGroup = existing.filter { it.label.trim().lowercase() == incomingGroup }
        val mergedGroup = when (incoming.position) {
            WheelPosition.BOTH -> listOf(incoming)
            WheelPosition.FRONT, WheelPosition.REAR -> {
                sameGroup.filterNot { it.position == incoming.position || it.position == WheelPosition.BOTH } + incoming
            }
        }
        return otherGroups + mergedGroup
    }

    fun saveBikeWheel(
        snapshot: BikeGarageSnapshot,
        bikeId: String?,
        bikeName: String,
        wheel: WheelSpecRecord,
        savedPhoto: BikePhotoRecord? = null,
        notes: String = "",
        addAsSeparateSet: Boolean = false,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageMutationResult {
        val trimmedName = bikeName.trim().ifEmpty { "My Bike" }
        val existing = bikeId?.let { id -> snapshot.bikes.firstOrNull { it.id == id } }
            ?: GarageNaming.findBikeByName(snapshot.bikes, trimmedName)

        val targetId = existing?.id ?: idGenerator()
        val normalizedIncoming = wheel.copy(
            id = wheel.id.ifBlank { idGenerator() },
            label = wheel.label.trim()
        )
        val existingWithIds = existing?.wheels.orEmpty().map { w ->
            if (w.id.isBlank()) w.copy(id = idGenerator()) else w
        }
        val updatedWheels = mergeWheel(existingWithIds, normalizedIncoming, addAsSeparateSet)
        val updatedPhotos = buildList {
            if (existing != null) addAll(existing.photos)
            if (savedPhoto != null) add(savedPhoto)
        }

        val updatedBike = BikeProfile(
            id = targetId,
            name = trimmedName,
            notes = notes.ifBlank { existing?.notes.orEmpty() },
            maxFrameClearanceMm = existing?.maxFrameClearanceMm,
            wheels = updatedWheels,
            photos = updatedPhotos,
            createdAtEpochMs = existing?.createdAtEpochMs ?: nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )

        val nextBikes = snapshot.bikes.filterNot { it.id == targetId } + updatedBike
        return GarageMutationResult(snapshot.copy(bikes = nextBikes), updatedBike)
    }

    fun attachPhoto(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        photo: BikePhotoRecord,
        nowEpochMs: Long
    ): GarageMutationResult? {
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val updated = existing.copy(
            photos = existing.photos + photo,
            updatedAtEpochMs = nowEpochMs
        )
        return GarageMutationResult(
            snapshot = snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }),
            bike = updated
        )
    }

    fun renameBike(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        newName: String,
        nowEpochMs: Long
    ): GarageMutationResult? {
        val clean = newName.trim()
        if (clean.isEmpty()) return null
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val updated = existing.copy(name = clean, updatedAtEpochMs = nowEpochMs)
        return GarageMutationResult(
            snapshot = snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }),
            bike = updated
        )
    }

    fun updateFrameClearance(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        maxFrameClearanceMm: Int?,
        nowEpochMs: Long
    ): GarageMutationResult? {
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val normalized = TireClearanceCalculator.evaluate(maxFrameClearanceMm)?.measuredGapMm
        val updated = existing.copy(maxFrameClearanceMm = normalized, updatedAtEpochMs = nowEpochMs)
        return GarageMutationResult(
            snapshot = snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }),
            bike = updated
        )
    }

    fun updateWheelClearance(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        maxFrameClearanceMm: Int?,
        hasFendersOrRack: Boolean = false,
        nowEpochMs: Long,
        idGenerator: () -> String = { "" }
    ): GarageMutationResult? {
        val normalized = TireClearanceCalculator.evaluate(maxFrameClearanceMm)?.measuredGapMm
        return updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
            wheel.copy(
                maxFrameClearanceMm = normalized,
                hasFendersOrRack = if (normalized != null) hasFendersOrRack else false
            )
        }
    }

    fun deleteBike(
        snapshot: BikeGarageSnapshot,
        bikeId: String
    ): GarageDeleteResult? {
        val target = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        return GarageDeleteResult(
            snapshot = snapshot.copy(bikes = snapshot.bikes.filterNot { it.id == bikeId }),
            deletedBike = target
        )
    }

    fun renameWheel(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        newLabel: String,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageMutationResult? = updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
        wheel.copy(label = newLabel.trim())
    }

    fun updateWheelValve(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        valveType: ValveType,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageMutationResult? = updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
        wheel.copy(valveType = valveType)
    }

    fun updateWheelValveAndStem(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        valveType: ValveType,
        rimDepthMm: Int?,
        preferredStemLengthMm: Int?,
        nowEpochMs: Long,
        idGenerator: () -> String = { "" }
    ): GarageMutationResult? {
        val validDepth = rimDepthMm?.takeIf { it in 10..120 }
        val validStem = preferredStemLengthMm?.takeIf { it in 25..120 }
        return updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
            wheel.copy(
                valveType = valveType,
                rimDepthMm = validDepth ?: wheel.rimDepthMm,
                preferredStemLengthMm = if (valveType == ValveType.PRESTA) validStem else null
            )
        }
    }

    fun updateWheelTireSize(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        widthMm: Int,
        bsdMm: Int,
        sourceMarking: String,
        nowEpochMs: Long,
        idGenerator: () -> String = { "" }
    ): GarageMutationResult? {
        if (widthMm !in MIN_CONFIRMED_WIDTH_MM..MAX_CONFIRMED_WIDTH_MM) return null
        if (bsdMm !in 100..900) return null
        val cleanMarking = sourceMarking.trim().ifBlank { "$widthMm-$bsdMm" }
        return updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
            val updatedTires = if (wheel.tires.isNotEmpty()) {
                val activeId = wheel.activeTire?.id
                wheel.tires.map { t ->
                    if (t.id == activeId) {
                        t.copy(
                            widthMm = widthMm,
                            bsdMm = bsdMm,
                            widthConfirmed = true,
                            sourceMarking = cleanMarking
                        )
                    } else t
                }
            } else {
                wheel.tires
            }
            wheel.copy(
                etrtoWidthMm = widthMm,
                bsdMm = bsdMm,
                widthConfirmed = true,
                sourceMarking = cleanMarking,
                tires = updatedTires
            )
        }
    }

    fun updateWheelWidth(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        widthMm: Int,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageMutationResult? {
        if (widthMm !in MIN_CONFIRMED_WIDTH_MM..MAX_CONFIRMED_WIDTH_MM) return null
        return updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
            val updatedTires = if (wheel.tires.isNotEmpty()) {
                val activeId = wheel.activeTire?.id
                wheel.tires.map { t ->
                    if (t.id == activeId) t.copy(widthMm = widthMm, widthConfirmed = true) else t
                }
            } else {
                wheel.tires
            }
            wheel.copy(etrtoWidthMm = widthMm, widthConfirmed = true, tires = updatedTires)
        }
    }

    fun updateWheelRim(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        innerRimWidthMm: Int?,
        rimDepthMm: Int?,
        nowEpochMs: Long,
        idGenerator: () -> String = { "" }
    ): GarageMutationResult? {
        val validInner = innerRimWidthMm?.takeIf { it in 8..100 }
        val validDepth = rimDepthMm?.takeIf { it in 10..120 }
        return updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
            wheel.copy(
                innerRimWidthMm = validInner,
                rimDepthMm = validDepth
            )
        }
    }

    fun addTireToWheel(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        tire: TireMountRecord,
        makeActive: Boolean = true,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageMutationResult? = updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
        val incoming = tire.copy(
            id = tire.id.ifBlank { idGenerator() },
            label = tire.label.trim(),
            isMounted = makeActive
        )
        val baseTires = wheel.effectiveTires.map { existing ->
            if (makeActive) existing.copy(isMounted = false) else existing
        }
        val nextTires = baseTires.filterNot { it.id == incoming.id } + incoming
        syncWheelSummaryFromTires(wheel, nextTires)
    }

    fun selectActiveTire(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        tireId: String,
        nowEpochMs: Long,
        idGenerator: () -> String = { "" }
    ): GarageMutationResult? = updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
        val existing = wheel.effectiveTires
        if (existing.none { it.id == tireId }) return@updateWheel wheel
        val nextTires = existing.map { it.copy(isMounted = it.id == tireId) }
        syncWheelSummaryFromTires(wheel, nextTires)
    }

    fun removeTireFromWheel(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        tireId: String,
        nowEpochMs: Long,
        idGenerator: () -> String = { "" }
    ): GarageMutationResult? = updateWheel(snapshot, bikeId, wheelId, nowEpochMs, idGenerator) { wheel ->
        val remaining = wheel.effectiveTires.filterNot { it.id == tireId }
        val normalized = if (remaining.isNotEmpty() && remaining.none { it.isMounted }) {
            remaining.mapIndexed { idx, t -> t.copy(isMounted = idx == 0) }
        } else {
            remaining
        }
        syncWheelSummaryFromTires(wheel, normalized)
    }

    private fun syncWheelSummaryFromTires(
        wheel: WheelSpecRecord,
        nextTires: List<TireMountRecord>
    ): WheelSpecRecord {
        val active = nextTires.firstOrNull { it.isMounted } ?: nextTires.firstOrNull()
        return if (active != null) {
            wheel.copy(
                etrtoWidthMm = active.widthMm,
                bsdMm = active.bsdMm,
                widthConfirmed = active.widthConfirmed,
                sourceMarking = active.sourceMarking,
                pressureSummary = active.pressureSummary,
                tires = nextTires
            )
        } else {
            wheel.copy(
                etrtoWidthMm = null,
                widthConfirmed = false,
                pressureSummary = null,
                tires = emptyList()
            )
        }
    }

    fun updateWheelFromRescan(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        targetWheelId: String?,
        updatedWheel: WheelSpecRecord,
        photoId: String? = null,
        updatedRawText: String? = null,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageMutationResult? {
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val normalizedIncoming = updatedWheel.copy(
            id = updatedWheel.id.ifBlank { idGenerator() },
            label = updatedWheel.label.trim()
        )
        var replaced = false
        val nextWheels = if (targetWheelId != null) {
            existing.wheels.map { wheel ->
                if (wheelKey(wheel) == targetWheelId || wheel.id == targetWheelId) {
                    replaced = true
                    normalizedIncoming.copy(id = wheel.id.ifBlank { normalizedIncoming.id })
                } else {
                    wheel
                }
            }.let { list -> if (replaced) list else list + normalizedIncoming }
        } else {
            existing.wheels + normalizedIncoming
        }
        val nextPhotos = if (photoId != null && updatedRawText != null) {
            existing.photos.map { p -> if (p.id == photoId) p.copy(parsedRawText = updatedRawText) else p }
        } else {
            existing.photos
        }
        val updated = existing.copy(
            wheels = nextWheels,
            photos = nextPhotos,
            updatedAtEpochMs = nowEpochMs
        )
        return GarageMutationResult(
            snapshot = snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }),
            bike = updated
        )
    }

    fun deleteWheel(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        nowEpochMs: Long
    ): GarageMutationResult? {
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val nextWheels = existing.wheels.filterNot { wheel ->
            wheelKey(wheel) == wheelId || wheel.id == wheelId
        }
        if (nextWheels.size == existing.wheels.size) return null
        val updated = existing.copy(wheels = nextWheels, updatedAtEpochMs = nowEpochMs)
        return GarageMutationResult(
            snapshot = snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }),
            bike = updated
        )
    }

    fun moveWheel(
        snapshot: BikeGarageSnapshot,
        sourceBikeId: String,
        wheelId: String,
        targetBikeId: String,
        addAsSeparateSet: Boolean = true,
        movePhotos: Boolean = false,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageMoveWheelResult? {
        if (sourceBikeId == targetBikeId) return null
        val sourceBike = snapshot.bikes.firstOrNull { it.id == sourceBikeId } ?: return null
        val targetBike = snapshot.bikes.firstOrNull { it.id == targetBikeId } ?: return null
        val sourceIndex = sourceBike.wheels.indexOfFirst { wheel ->
            wheelKey(wheel) == wheelId || wheel.id == wheelId
        }
        if (sourceIndex < 0) return null
        val sourceWheel = sourceBike.wheels[sourceIndex]
        val remainingSourceWheels = sourceBike.wheels.filterIndexed { index, _ -> index != sourceIndex }

        val targetWheelsWithIds = targetBike.wheels.map { w ->
            if (w.id.isBlank()) w.copy(id = idGenerator()) else w
        }
        val existingTargetIds = targetWheelsWithIds.map { it.id }.toSet()
        val movedWheelId = if (sourceWheel.id.isBlank() || sourceWheel.id in existingTargetIds) {
            idGenerator()
        } else {
            sourceWheel.id
        }
        val movedWheel = sourceWheel.copy(
            id = movedWheelId,
            label = sourceWheel.label.trim()
        )
        val nextTargetWheels = mergeWheel(targetWheelsWithIds, movedWheel, addAsSeparateSet)

        val shouldMovePhotos = movePhotos && sourceBike.photos.isNotEmpty()
        val nextSourcePhotos = if (shouldMovePhotos) emptyList() else sourceBike.photos
        val nextTargetPhotos = if (shouldMovePhotos) {
            val existingPhotoIds = targetBike.photos.map { it.id }.toSet()
            targetBike.photos + sourceBike.photos.filterNot { it.id in existingPhotoIds }
        } else {
            targetBike.photos
        }

        val updatedSource = sourceBike.copy(
            wheels = remainingSourceWheels,
            photos = nextSourcePhotos,
            updatedAtEpochMs = nowEpochMs
        )
        val updatedTarget = targetBike.copy(
            wheels = nextTargetWheels,
            photos = nextTargetPhotos,
            updatedAtEpochMs = nowEpochMs
        )
        val nextBikes = snapshot.bikes.map { bike ->
            when (bike.id) {
                sourceBikeId -> updatedSource
                targetBikeId -> updatedTarget
                else -> bike
            }
        }
        return GarageMoveWheelResult(
            snapshot = snapshot.copy(bikes = nextBikes),
            sourceBike = updatedSource,
            targetBike = updatedTarget,
            movedWheel = movedWheel
        )
    }

    fun importBikes(
        snapshot: BikeGarageSnapshot,
        imported: List<ImportedBike>,
        nowEpochMs: Long,
        idGenerator: () -> String
    ): GarageImportResult {
        if (imported.isEmpty()) return GarageImportResult(snapshot, 0)
        var bikes = snapshot.bikes
        var count = 0
        for (incoming in imported) {
            val cleanName = incoming.name.trim()
            if (cleanName.isEmpty()) continue
            val existing = GarageNaming.findBikeByName(bikes, cleanName)
            var mergedWheels = existing?.wheels.orEmpty().map { w ->
                if (w.id.isBlank()) w.copy(id = idGenerator()) else w
            }
            for (w in incoming.wheels) {
                val normalized = w.copy(
                    id = w.id.ifBlank { idGenerator() },
                    label = w.label.trim()
                )
                mergedWheels = mergeWheel(mergedWheels, normalized, addAsSeparateSet = false)
            }
            val updated = BikeProfile(
                id = existing?.id ?: idGenerator(),
                name = cleanName,
                notes = incoming.notes.ifBlank { existing?.notes.orEmpty() },
                maxFrameClearanceMm = incoming.maxFrameClearanceMm ?: existing?.maxFrameClearanceMm,
                wheels = mergedWheels,
                photos = existing?.photos.orEmpty(),
                createdAtEpochMs = existing?.createdAtEpochMs ?: nowEpochMs,
                updatedAtEpochMs = nowEpochMs
            )
            bikes = bikes.filterNot { it.id == updated.id } + updated
            count++
        }
        return GarageImportResult(snapshot.copy(bikes = bikes), count)
    }

    private fun updateWheel(
        snapshot: BikeGarageSnapshot,
        bikeId: String,
        wheelId: String,
        nowEpochMs: Long,
        idGenerator: () -> String,
        transform: (WheelSpecRecord) -> WheelSpecRecord
    ): GarageMutationResult? {
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        var changed = false
        val nextWheels = existing.wheels.map { wheel ->
            if (wheelKey(wheel) == wheelId || wheel.id == wheelId) {
                changed = true
                transform(wheel.copy(id = wheel.id.ifBlank { idGenerator() }))
            } else {
                wheel
            }
        }
        if (!changed) return null
        val updated = existing.copy(wheels = nextWheels, updatedAtEpochMs = nowEpochMs)
        return GarageMutationResult(
            snapshot = snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }),
            bike = updated
        )
    }
}
