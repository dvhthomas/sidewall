package dev.sidewall.app.data

import dev.sidewall.core.BikeGarageSnapshot
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.GarageNaming
import dev.sidewall.core.ImportedBike
import dev.sidewall.core.TireClearanceCalculator
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelPosition
import dev.sidewall.core.WheelSpecRecord
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

interface BikeGarageStore {
    fun listBikes(): List<BikeProfile>
    fun getBike(id: String): BikeProfile?
    fun saveBikeWheel(
        bikeId: String?,
        bikeName: String,
        wheel: WheelSpecRecord,
        photoBytes: ByteArray? = null,
        photoKind: BikePhotoKind = BikePhotoKind.SIDEWALL,
        parsedRawText: String = "",
        notes: String = "",
        addAsSeparateSet: Boolean = false
    ): BikeProfile

    fun attachPhoto(
        bikeId: String,
        kind: BikePhotoKind,
        photoBytes: ByteArray,
        caption: String = "",
        parsedRawText: String = ""
    ): BikeProfile?

    fun renameBike(bikeId: String, newName: String): BikeProfile?
    fun updateFrameClearance(bikeId: String, maxFrameClearanceMm: Int?): BikeProfile?
    fun deleteBike(bikeId: String): Boolean
    fun renameWheel(bikeId: String, wheelId: String, newLabel: String): BikeProfile?
    fun updateWheelValve(bikeId: String, wheelId: String, valveType: ValveType): BikeProfile?
    fun updateWheelWidth(bikeId: String, wheelId: String, widthMm: Int): BikeProfile?
    fun updateWheelFromRescan(
        bikeId: String,
        targetWheelId: String?,
        updatedWheel: WheelSpecRecord,
        photoId: String? = null,
        updatedRawText: String? = null
    ): BikeProfile?
    fun deleteWheel(bikeId: String, wheelId: String): BikeProfile?
    fun importBikes(imported: List<ImportedBike>): Int
    fun resolvePhotoFile(photo: BikePhotoRecord): File?
}

/**
 * Local file-backed implementation of [BikeGarageStore].
 *
 * Uses atomic writes (`garage.json.tmp` -> `garage.json`), stable UUIDs, and epoch timestamps
 * so future optional cloud backup can sync cleanly without schema rewrites.
 */
class LocalBikeGarageRepository(
    private val rootDir: File,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : BikeGarageStore {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val garageFile: File get() = File(rootDir, "garage.json")
    private val photosDir: File get() = File(rootDir, "photos")

    @Synchronized
    override fun listBikes(): List<BikeProfile> = loadSnapshot().bikes.sortedByDescending { it.updatedAtEpochMs }

    @Synchronized
    override fun getBike(id: String): BikeProfile? = loadSnapshot().bikes.firstOrNull { it.id == id }

    @Synchronized
    override fun saveBikeWheel(
        bikeId: String?,
        bikeName: String,
        wheel: WheelSpecRecord,
        photoBytes: ByteArray?,
        photoKind: BikePhotoKind,
        parsedRawText: String,
        notes: String,
        addAsSeparateSet: Boolean
    ): BikeProfile {
        val trimmedName = bikeName.trim().ifEmpty { "My Bike" }
        val now = clock()
        val snapshot = loadSnapshot()
        val existing = bikeId?.let { id -> snapshot.bikes.firstOrNull { it.id == id } }
            ?: GarageNaming.findBikeByName(snapshot.bikes, trimmedName)

        val targetId = existing?.id ?: UUID.randomUUID().toString()
        val savedPhoto = if (photoBytes != null && photoBytes.isNotEmpty()) {
            writePhotoFile(trimmedName, photoKind, photoBytes, parsedRawText, now)
        } else {
            null
        }

        val normalizedIncoming = wheel.copy(
            id = wheel.id.ifBlank { UUID.randomUUID().toString() },
            label = wheel.label.trim()
        )
        val existingWithIds = existing?.wheels.orEmpty().map { w ->
            if (w.id.isBlank()) w.copy(id = UUID.randomUUID().toString()) else w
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
            createdAtEpochMs = existing?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now
        )

        val nextBikes = snapshot.bikes.filterNot { it.id == targetId } + updatedBike
        persistOrDiscardPhoto(snapshot.copy(bikes = nextBikes), savedPhoto)
        return updatedBike
    }

    @Synchronized
    override fun attachPhoto(
        bikeId: String,
        kind: BikePhotoKind,
        photoBytes: ByteArray,
        caption: String,
        parsedRawText: String
    ): BikeProfile? {
        if (photoBytes.isEmpty()) return null
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val now = clock()
        val photo = writePhotoFile(existing.name, kind, photoBytes, parsedRawText, now, caption)
        val updated = existing.copy(
            photos = existing.photos + photo,
            updatedAtEpochMs = now
        )
        persistOrDiscardPhoto(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }), photo)
        return updated
    }

    @Synchronized
    override fun renameBike(bikeId: String, newName: String): BikeProfile? {
        val clean = newName.trim()
        if (clean.isEmpty()) return null
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val updated = existing.copy(name = clean, updatedAtEpochMs = clock())
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }))
        return updated
    }

    @Synchronized
    override fun updateFrameClearance(bikeId: String, maxFrameClearanceMm: Int?): BikeProfile? {
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val normalized = TireClearanceCalculator.evaluate(maxFrameClearanceMm)?.measuredGapMm
        val updated = existing.copy(maxFrameClearanceMm = normalized, updatedAtEpochMs = clock())
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }))
        return updated
    }

    @Synchronized
    override fun deleteBike(bikeId: String): Boolean {
        val snapshot = loadSnapshot()
        val target = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return false
        val photoFiles = target.photos.mapNotNull { resolvePhotoFile(it) }
        // Persist first: a crash mid-delete must never leave garage.json pointing at missing photos.
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.filterNot { it.id == bikeId }))
        photoFiles.forEach { it.delete() }
        return true
    }

    @Synchronized
    override fun renameWheel(bikeId: String, wheelId: String, newLabel: String): BikeProfile? {
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        var changed = false
        val nextWheels = existing.wheels.map { wheel ->
            val key = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
            if (key == wheelId || wheel.id == wheelId) {
                changed = true
                wheel.copy(id = wheel.id.ifBlank { UUID.randomUUID().toString() }, label = newLabel.trim())
            } else {
                wheel
            }
        }
        if (!changed) return null
        val updated = existing.copy(wheels = nextWheels, updatedAtEpochMs = clock())
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }))
        return updated
    }

    @Synchronized
    override fun updateWheelValve(bikeId: String, wheelId: String, valveType: ValveType): BikeProfile? {
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        var changed = false
        val nextWheels = existing.wheels.map { wheel ->
            val key = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
            if (key == wheelId || wheel.id == wheelId) {
                changed = true
                wheel.copy(id = wheel.id.ifBlank { UUID.randomUUID().toString() }, valveType = valveType)
            } else {
                wheel
            }
        }
        if (!changed) return null
        val updated = existing.copy(wheels = nextWheels, updatedAtEpochMs = clock())
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }))
        return updated
    }

    @Synchronized
    override fun updateWheelWidth(bikeId: String, wheelId: String, widthMm: Int): BikeProfile? {
        if (widthMm !in 18..150) return null
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        var changed = false
        val nextWheels = existing.wheels.map { wheel ->
            val key = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
            if (key == wheelId || wheel.id == wheelId) {
                changed = true
                wheel.copy(
                    id = wheel.id.ifBlank { UUID.randomUUID().toString() },
                    etrtoWidthMm = widthMm,
                    widthConfirmed = true
                )
            } else {
                wheel
            }
        }
        if (!changed) return null
        val updated = existing.copy(wheels = nextWheels, updatedAtEpochMs = clock())
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }))
        return updated
    }

    @Synchronized
    override fun updateWheelFromRescan(
        bikeId: String,
        targetWheelId: String?,
        updatedWheel: WheelSpecRecord,
        photoId: String?,
        updatedRawText: String?
    ): BikeProfile? {
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val normalizedIncoming = updatedWheel.copy(
            id = updatedWheel.id.ifBlank { UUID.randomUUID().toString() },
            label = updatedWheel.label.trim()
        )
        var replaced = false
        val nextWheels = if (targetWheelId != null) {
            existing.wheels.map { wheel ->
                val key = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
                if (key == targetWheelId || wheel.id == targetWheelId) {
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
            updatedAtEpochMs = clock()
        )
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }))
        return updated
    }

    @Synchronized
    override fun deleteWheel(bikeId: String, wheelId: String): BikeProfile? {
        val snapshot = loadSnapshot()
        val existing = snapshot.bikes.firstOrNull { it.id == bikeId } ?: return null
        val nextWheels = existing.wheels.filterNot { wheel ->
            val key = wheel.id.ifBlank { "${wheel.position.name}_${wheel.sourceMarking}" }
            key == wheelId || wheel.id == wheelId
        }
        if (nextWheels.size == existing.wheels.size) return null
        val updated = existing.copy(wheels = nextWheels, updatedAtEpochMs = clock())
        persistSnapshot(snapshot.copy(bikes = snapshot.bikes.map { if (it.id == bikeId) updated else it }))
        return updated
    }

    @Synchronized
    override fun importBikes(imported: List<ImportedBike>): Int {
        if (imported.isEmpty()) return 0
        val now = clock()
        var bikes = loadSnapshot().bikes
        var count = 0
        for (incoming in imported) {
            val cleanName = incoming.name.trim()
            if (cleanName.isEmpty()) continue
            val existing = GarageNaming.findBikeByName(bikes, cleanName)
            var mergedWheels = existing?.wheels.orEmpty().map { w ->
                if (w.id.isBlank()) w.copy(id = UUID.randomUUID().toString()) else w
            }
            for (w in incoming.wheels) {
                val normalized = w.copy(
                    id = w.id.ifBlank { UUID.randomUUID().toString() },
                    label = w.label.trim()
                )
                mergedWheels = mergeWheel(mergedWheels, normalized, addAsSeparateSet = false)
            }
            val updated = BikeProfile(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = cleanName,
                notes = incoming.notes.ifBlank { existing?.notes.orEmpty() },
                maxFrameClearanceMm = incoming.maxFrameClearanceMm ?: existing?.maxFrameClearanceMm,
                wheels = mergedWheels,
                photos = existing?.photos.orEmpty(),
                createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                updatedAtEpochMs = now
            )
            bikes = bikes.filterNot { it.id == updated.id } + updated
            count++
        }
        if (count > 0) {
            persistSnapshot(BikeGarageSnapshot(bikes = bikes))
        }
        return count
    }

    override fun resolvePhotoFile(photo: BikePhotoRecord): File? {
        val name = photo.relativeFileName
        if (name.isBlank() || name.contains('/') || name.contains('\\') || name.contains("..")) {
            return null
        }
        val dirCanonical = photosDir.canonicalFile
        val candidate = File(photosDir, name).canonicalFile
        if (candidate.parentFile != dirCanonical) return null
        return candidate.takeIf { it.isFile }
    }

    private fun mergeWheel(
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

    private fun writePhotoFile(
        bikeName: String,
        kind: BikePhotoKind,
        photoBytes: ByteArray,
        parsedRawText: String,
        capturedAtEpochMs: Long,
        caption: String = ""
    ): BikePhotoRecord {
        photosDir.mkdirs()
        val photoId = UUID.randomUUID().toString()
        val safePrefix = GarageNaming.sanitizeFileComponent(bikeName)
        val kindSlug = kind.name.lowercase()
        val fileName = "${safePrefix}_${kindSlug}_${photoId.take(8)}.jpg"
        val file = File(photosDir, fileName)
        file.writeBytes(photoBytes)
        return BikePhotoRecord(
            id = photoId,
            kind = kind,
            relativeFileName = fileName,
            caption = caption,
            capturedAtEpochMs = capturedAtEpochMs,
            parsedRawText = parsedRawText
        )
    }

    private fun loadSnapshot(): BikeGarageSnapshot {
        if (!garageFile.isFile) return BikeGarageSnapshot()
        return runCatching {
            json.decodeFromString(BikeGarageSnapshot.serializer(), garageFile.readText())
        }.getOrElse {
            // Keep the unreadable file so the next save cannot silently destroy the rider's bikes.
            runCatching { garageFile.copyTo(File(rootDir, "garage.json.corrupt"), overwrite = true) }
            BikeGarageSnapshot()
        }
    }

    /** Persists the snapshot; if that fails, the just-written photo is removed so nothing is orphaned. */
    private fun persistOrDiscardPhoto(snapshot: BikeGarageSnapshot, photo: BikePhotoRecord?) {
        try {
            persistSnapshot(snapshot)
        } catch (t: Throwable) {
            photo?.let { File(photosDir, it.relativeFileName).delete() }
            throw t
        }
    }

    private fun persistSnapshot(snapshot: BikeGarageSnapshot) {
        rootDir.mkdirs()
        val tmp = File(rootDir, "garage.json.tmp")
        tmp.writeText(json.encodeToString(BikeGarageSnapshot.serializer(), snapshot))
        try {
            try {
                Files.move(tmp.toPath(), garageFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(tmp.toPath(), garageFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (t: Exception) {
            tmp.delete()
            throw t
        }
    }
}
