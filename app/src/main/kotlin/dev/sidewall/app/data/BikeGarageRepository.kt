package dev.sidewall.app.data

import dev.sidewall.core.BikeGarageSnapshot
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.BikeProfile
import dev.sidewall.core.GarageMoveWheelResult
import dev.sidewall.core.GarageStateEngine
import dev.sidewall.core.ImportedBike
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelSpecRecord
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
    fun updateWheelClearance(
        bikeId: String,
        wheelId: String,
        maxFrameClearanceMm: Int?,
        hasFendersOrRack: Boolean = false
    ): BikeProfile?
    fun deleteBike(bikeId: String): Boolean
    fun renameWheel(bikeId: String, wheelId: String, newLabel: String): BikeProfile?
    fun updateWheelValve(bikeId: String, wheelId: String, valveType: ValveType): BikeProfile?
    fun updateWheelValveAndStem(
        bikeId: String,
        wheelId: String,
        valveType: ValveType,
        rimDepthMm: Int?,
        preferredStemLengthMm: Int?
    ): BikeProfile?
    fun updateWheelTireSize(
        bikeId: String,
        wheelId: String,
        widthMm: Int,
        bsdMm: Int,
        sourceMarking: String
    ): BikeProfile?
    fun updateWheelWidth(bikeId: String, wheelId: String, widthMm: Int): BikeProfile?
    fun updateWheelRim(bikeId: String, wheelId: String, innerRimWidthMm: Int?, rimDepthMm: Int?): BikeProfile?
    fun updateWheelFromRescan(
        bikeId: String,
        targetWheelId: String?,
        updatedWheel: WheelSpecRecord,
        photoId: String? = null,
        updatedRawText: String? = null
    ): BikeProfile?
    fun deleteWheel(bikeId: String, wheelId: String): BikeProfile?
    fun moveWheel(
        sourceBikeId: String,
        wheelId: String,
        targetBikeId: String,
        addAsSeparateSet: Boolean = true,
        movePhotos: Boolean = false
    ): GarageMoveWheelResult?
    fun importBikes(imported: List<ImportedBike>): Int
    fun resolvePhotoFile(photo: BikePhotoRecord): File?
}

/**
 * Local file-backed implementation of [BikeGarageStore].
 *
 * Delegates all domain mutations, wheel merging, and JSON serialization to the KMP
 * [GarageStateEngine] in `:core-tire`, keeping only atomic disk persistence and UUID/clock here.
 */
class LocalBikeGarageRepository(
    private val rootDir: File,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : BikeGarageStore {

    private val garageFile: File get() = File(rootDir, "garage.json")
    private val photosDir: File get() = File(rootDir, "photos")
    private val idGen: () -> String = { UUID.randomUUID().toString() }

    @Synchronized
    override fun listBikes(): List<BikeProfile> = GarageStateEngine.listBikesSorted(loadSnapshot())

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
        val savedPhoto = if (photoBytes != null && photoBytes.isNotEmpty()) {
            writePhotoFile(trimmedName, photoKind, photoBytes, parsedRawText, now)
        } else {
            null
        }
        val result = GarageStateEngine.saveBikeWheel(
            snapshot = snapshot,
            bikeId = bikeId,
            bikeName = trimmedName,
            wheel = wheel,
            savedPhoto = savedPhoto,
            notes = notes,
            addAsSeparateSet = addAsSeparateSet,
            nowEpochMs = now,
            idGenerator = idGen
        )
        persistOrDiscardPhoto(result.snapshot, savedPhoto)
        return result.bike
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
        val result = GarageStateEngine.attachPhoto(snapshot, bikeId, photo, now) ?: return null
        persistOrDiscardPhoto(result.snapshot, photo)
        return result.bike
    }

    @Synchronized
    override fun renameBike(bikeId: String, newName: String): BikeProfile? {
        val result = GarageStateEngine.renameBike(loadSnapshot(), bikeId, newName, clock()) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateFrameClearance(bikeId: String, maxFrameClearanceMm: Int?): BikeProfile? {
        val result = GarageStateEngine.updateFrameClearance(loadSnapshot(), bikeId, maxFrameClearanceMm, clock()) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateWheelClearance(
        bikeId: String,
        wheelId: String,
        maxFrameClearanceMm: Int?,
        hasFendersOrRack: Boolean
    ): BikeProfile? {
        val result = GarageStateEngine.updateWheelClearance(
            snapshot = loadSnapshot(),
            bikeId = bikeId,
            wheelId = wheelId,
            maxFrameClearanceMm = maxFrameClearanceMm,
            hasFendersOrRack = hasFendersOrRack,
            nowEpochMs = clock(),
            idGenerator = { UUID.randomUUID().toString() }
        ) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun deleteBike(bikeId: String): Boolean {
        val result = GarageStateEngine.deleteBike(loadSnapshot(), bikeId) ?: return false
        val photoFiles = result.deletedBike.photos.mapNotNull { resolvePhotoFile(it) }
        // Persist first: a crash mid-delete must never leave garage.json pointing at missing photos.
        persistSnapshot(result.snapshot)
        photoFiles.forEach { it.delete() }
        return true
    }

    @Synchronized
    override fun renameWheel(bikeId: String, wheelId: String, newLabel: String): BikeProfile? {
        val result = GarageStateEngine.renameWheel(loadSnapshot(), bikeId, wheelId, newLabel, clock(), idGen) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateWheelValve(bikeId: String, wheelId: String, valveType: ValveType): BikeProfile? {
        val result = GarageStateEngine.updateWheelValve(loadSnapshot(), bikeId, wheelId, valveType, clock(), idGen) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateWheelValveAndStem(
        bikeId: String,
        wheelId: String,
        valveType: ValveType,
        rimDepthMm: Int?,
        preferredStemLengthMm: Int?
    ): BikeProfile? {
        val result = GarageStateEngine.updateWheelValveAndStem(
            snapshot = loadSnapshot(),
            bikeId = bikeId,
            wheelId = wheelId,
            valveType = valveType,
            rimDepthMm = rimDepthMm,
            preferredStemLengthMm = preferredStemLengthMm,
            nowEpochMs = clock(),
            idGenerator = idGen
        ) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateWheelTireSize(
        bikeId: String,
        wheelId: String,
        widthMm: Int,
        bsdMm: Int,
        sourceMarking: String
    ): BikeProfile? {
        val result = GarageStateEngine.updateWheelTireSize(
            snapshot = loadSnapshot(),
            bikeId = bikeId,
            wheelId = wheelId,
            widthMm = widthMm,
            bsdMm = bsdMm,
            sourceMarking = sourceMarking,
            nowEpochMs = clock(),
            idGenerator = idGen
        ) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateWheelWidth(bikeId: String, wheelId: String, widthMm: Int): BikeProfile? {
        val result = GarageStateEngine.updateWheelWidth(loadSnapshot(), bikeId, wheelId, widthMm, clock(), idGen) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateWheelRim(
        bikeId: String,
        wheelId: String,
        innerRimWidthMm: Int?,
        rimDepthMm: Int?
    ): BikeProfile? {
        val result = GarageStateEngine.updateWheelRim(
            snapshot = loadSnapshot(),
            bikeId = bikeId,
            wheelId = wheelId,
            innerRimWidthMm = innerRimWidthMm,
            rimDepthMm = rimDepthMm,
            nowEpochMs = clock(),
            idGenerator = idGen
        ) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun updateWheelFromRescan(
        bikeId: String,
        targetWheelId: String?,
        updatedWheel: WheelSpecRecord,
        photoId: String?,
        updatedRawText: String?
    ): BikeProfile? {
        val result = GarageStateEngine.updateWheelFromRescan(
            snapshot = loadSnapshot(),
            bikeId = bikeId,
            targetWheelId = targetWheelId,
            updatedWheel = updatedWheel,
            photoId = photoId,
            updatedRawText = updatedRawText,
            nowEpochMs = clock(),
            idGenerator = idGen
        ) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun deleteWheel(bikeId: String, wheelId: String): BikeProfile? {
        val result = GarageStateEngine.deleteWheel(loadSnapshot(), bikeId, wheelId, clock()) ?: return null
        persistSnapshot(result.snapshot)
        return result.bike
    }

    @Synchronized
    override fun moveWheel(
        sourceBikeId: String,
        wheelId: String,
        targetBikeId: String,
        addAsSeparateSet: Boolean,
        movePhotos: Boolean
    ): GarageMoveWheelResult? {
        val result = GarageStateEngine.moveWheel(
            snapshot = loadSnapshot(),
            sourceBikeId = sourceBikeId,
            wheelId = wheelId,
            targetBikeId = targetBikeId,
            addAsSeparateSet = addAsSeparateSet,
            movePhotos = movePhotos,
            nowEpochMs = clock(),
            idGenerator = idGen
        ) ?: return null
        persistSnapshot(result.snapshot)
        return result
    }

    @Synchronized
    override fun importBikes(imported: List<ImportedBike>): Int {
        val result = GarageStateEngine.importBikes(loadSnapshot(), imported, clock(), idGen)
        if (result.importedCount > 0) {
            persistSnapshot(result.snapshot)
        }
        return result.importedCount
    }

    override fun resolvePhotoFile(photo: BikePhotoRecord): File? {
        val name = photo.relativeFileName
        if (!GarageStateEngine.isSafeRelativePhotoFileName(name)) {
            return null
        }
        val dirCanonical = photosDir.canonicalFile
        val candidate = File(photosDir, name).canonicalFile
        if (candidate.parentFile != dirCanonical) return null
        return candidate.takeIf { it.isFile }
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
        val photoId = idGen()
        val fileName = GarageStateEngine.buildPhotoFileName(bikeName, kind, photoId)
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
            GarageStateEngine.decodeSnapshot(garageFile.readText())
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
        tmp.writeText(GarageStateEngine.encodeSnapshot(snapshot))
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
