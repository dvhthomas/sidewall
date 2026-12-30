package dev.sidewall.app.data

import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.GarageNaming
import dev.sidewall.core.BikePhotoRecord
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelPosition
import dev.sidewall.core.WheelSpecRecord
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BikeGarageRepositoryTest {

    private lateinit var tempDir: File
    private var nowMs = 1_700_000_000_000L

    @BeforeTest
    fun setUp() {
        tempDir = Files.createTempDirectory("sidewall-garage-test").toFile()
    }

    @AfterTest
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun `saves named bikes with front_rear wheels and photos and persists UUIDs across reload`() {
        val repo1 = LocalBikeGarageRepository(tempDir) { nowMs }
        val saved = repo1.saveBikeWheel(
            bikeId = null,
            bikeName = "Peter's bike",
            wheel = WheelSpecRecord(
                position = WheelPosition.BOTH,
                etrtoWidthMm = 37,
                bsdMm = 622,
                sourceMarking = "37-622",
                valveType = ValveType.PRESTA
            ),
            photoBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
            photoKind = BikePhotoKind.SIDEWALL,
            parsedRawText = "37-622 700x35C"
        )

        nowMs += 5_000L
        val withTubePhoto = repo1.attachPhoto(
            bikeId = saved.id,
            kind = BikePhotoKind.TUBE_BOX,
            photoBytes = byteArrayOf(1, 2, 3, 4),
            caption = "Spare tube box",
            parsedRawText = "700x35-43c"
        )
        assertNotNull(withTubePhoto)
        assertEquals(2, withTubePhoto.photos.size)
        assertEquals(saved.id, withTubePhoto.id)
        assertEquals(saved.createdAtEpochMs, withTubePhoto.createdAtEpochMs)
        assertTrue(withTubePhoto.updatedAtEpochMs > saved.updatedAtEpochMs)

        // Fresh repository instance simulates app restart
        val repo2 = LocalBikeGarageRepository(tempDir) { nowMs }
        val loaded = assertNotNull(repo2.getBike(saved.id))
        assertEquals("Peter's bike", loaded.name)
        assertEquals(1, loaded.wheels.size)
        assertEquals(2, loaded.photos.size)
        assertNotNull(repo2.resolvePhotoFile(loaded.photos.first()))
    }

    @Test
    fun `supports separate front and rear wheels, rename, and clean delete of photos`() {
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        val bike = repo.saveBikeWheel(
            bikeId = null,
            bikeName = "My green bike",
            wheel = WheelSpecRecord(
                position = WheelPosition.FRONT,
                etrtoWidthMm = 54,
                bsdMm = 622,
                sourceMarking = "54-622",
                valveType = ValveType.PRESTA
            ),
            photoBytes = byteArrayOf(9, 8, 7),
            photoKind = BikePhotoKind.SIDEWALL
        )
        nowMs += 1_000L
        val updated = repo.saveBikeWheel(
            bikeId = bike.id,
            bikeName = "My green bike",
            wheel = WheelSpecRecord(
                position = WheelPosition.REAR,
                etrtoWidthMm = 50,
                bsdMm = 622,
                sourceMarking = "50-622",
                valveType = ValveType.PRESTA
            )
        )
        assertEquals(2, updated.wheels.size)

        val renamed = assertNotNull(repo.renameBike(bike.id, "Green Gravel Bike"))
        assertEquals("Green Gravel Bike", renamed.name)

        val photoFile = assertNotNull(repo.resolvePhotoFile(renamed.photos.first()))
        assertTrue(photoFile.isFile)
        assertTrue(repo.deleteBike(bike.id))
        assertFalse(photoFile.exists())
        assertNull(repo.getBike(bike.id))
    }

    @Test
    fun `recovers cleanly from corrupt garage json and blocks path traversal on photo lookup`() {
        File(tempDir, "garage.json").writeText("{corrupt json!!!")
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        assertTrue(repo.listBikes().isEmpty())

        val evilPhoto = BikePhotoRecord(
            id = "evil",
            kind = BikePhotoKind.SIDEWALL,
            relativeFileName = "../garage.json",
            capturedAtEpochMs = nowMs
        )
        assertNull(repo.resolvePhotoFile(evilPhoto))
    }

    @Test
    fun `survives photo file deleted externally from disk gracefully`() {
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        val saved = repo.saveBikeWheel(
            bikeId = null,
            bikeName = "Commuter",
            wheel = WheelSpecRecord(
                position = WheelPosition.BOTH,
                etrtoWidthMm = 37,
                bsdMm = 622,
                sourceMarking = "37-622",
                valveType = ValveType.PRESTA
            ),
            photoBytes = byteArrayOf(1, 2, 3, 4),
            photoKind = BikePhotoKind.SIDEWALL
        )
        val photoFile = assertNotNull(repo.resolvePhotoFile(saved.photos.first()))
        assertTrue(photoFile.delete())

        // Resolving missing file returns null; listing, loading, and deleting still succeed cleanly
        assertNull(repo.resolvePhotoFile(saved.photos.first()))
        assertEquals(1, repo.listBikes().size)
        assertNotNull(repo.getBike(saved.id))
        assertTrue(repo.deleteBike(saved.id))
    }

    @Test
    fun `keeps a copy of a corrupt garage file instead of silently overwriting it`() {
        File(tempDir, "garage.json").writeText("{corrupt json!!!")
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        assertTrue(repo.listBikes().isEmpty())
        val backup = File(tempDir, "garage.json.corrupt")
        assertTrue(backup.isFile)
        assertEquals("{corrupt json!!!", backup.readText())
    }

    private fun wheel() = WheelSpecRecord(
        position = WheelPosition.BOTH,
        etrtoWidthMm = 37,
        bsdMm = 622,
        sourceMarking = "37-622",
        valveType = ValveType.PRESTA
    )

    @Test
    fun `a failed save leaves no orphan photo file behind`() {
        // garage.json is a non-empty directory, so persisting the snapshot must fail.
        File(tempDir, "garage.json").mkdirs()
        File(tempDir, "garage.json/blocker").writeText("x")
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        runCatching {
            repo.saveBikeWheel(null, "Failing bike", wheel(), byteArrayOf(1, 2, 3), BikePhotoKind.SIDEWALL, "37-622", "")
        }.also { assertTrue(it.isFailure) }
        assertTrue(File(tempDir, "photos").listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `saving under an existing name adds to that bike instead of creating a duplicate`() {
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        val first = repo.saveBikeWheel(null, "Mom's bike", wheel(), null, BikePhotoKind.SIDEWALL, "", "")
        val second = repo.saveBikeWheel(null, "  mom's BIKE ", wheel().copy(position = WheelPosition.FRONT), null, BikePhotoKind.SIDEWALL, "", "")
        assertEquals(first.id, second.id)
        assertEquals(1, repo.listBikes().size)
    }

    @Test
    fun `findBikeByName matches ignoring case and spaces so the UI can warn before merging`() {
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        val saved = repo.saveBikeWheel(null, "Mom's bike", wheel(), null, BikePhotoKind.SIDEWALL, "", "")
        assertEquals(saved.id, GarageNaming.findBikeByName(repo.listBikes(), " mom's BIKE")?.id)
        assertNull(GarageNaming.findBikeByName(repo.listBikes(), "Dad's bike"))
    }

    @Test
    fun `supports multiple labeled wheelsets or tire sets on one bike with rename and delete`() {
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        val bike = repo.saveBikeWheel(
            bikeId = null,
            bikeName = "Gravel Bike",
            wheel = wheel().copy(label = "Road wheelset", etrtoWidthMm = 32, bsdMm = 622, sourceMarking = "32-622")
        )
        val withSecondSet = repo.saveBikeWheel(
            bikeId = bike.id,
            bikeName = bike.name,
            wheel = wheel().copy(label = "Gravel wheelset", etrtoWidthMm = 47, bsdMm = 584, sourceMarking = "47-584")
        )
        assertEquals(2, withSecondSet.wheels.size)
        assertEquals("Road wheelset · Both Wheels", withSecondSet.wheels[0].displayHeading)
        assertEquals("Gravel wheelset · Both Wheels", withSecondSet.wheels[1].displayHeading)

        // Adding an unlabeled separate set preserves existing wheelsets
        val withThirdSet = repo.saveBikeWheel(
            bikeId = bike.id,
            bikeName = bike.name,
            wheel = wheel().copy(label = "", etrtoWidthMm = 38, bsdMm = 622, sourceMarking = "38-622"),
            addAsSeparateSet = true
        )
        assertEquals(3, withThirdSet.wheels.size)

        // Rename one wheelset label
        val targetWheelId = withThirdSet.wheels.last().id
        val renamed = assertNotNull(repo.renameWheel(bike.id, targetWheelId, "Winter studded"))
        assertEquals("Winter studded", renamed.wheels.first { it.id == targetWheelId }.label)

        // Delete one wheelset without removing the bike or other sets
        val afterDelete = assertNotNull(repo.deleteWheel(bike.id, targetWheelId))
        assertEquals(2, afterDelete.wheels.size)
        assertEquals(1, repo.listBikes().size)
    }

    @Test
    fun `preserves original photo bytes unmodified on local disk for mechanic inspection`() {
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        val originalBytes = ByteArray(8192) { i -> ((i * 31) and 0xFF).toByte() }
        val saved = repo.saveBikeWheel(
            bikeId = null,
            bikeName = "Touring Bike",
            wheel = wheel(),
            photoBytes = originalBytes,
            photoKind = BikePhotoKind.SIDEWALL
        )
        val storedFile = assertNotNull(repo.resolvePhotoFile(saved.photos.single()))
        assertTrue(storedFile.readBytes().contentEquals(originalBytes))
    }

    @Test
    fun `persists optional frame clearance, preserves it across wheel saves, and allows clearing`() {
        val repo1 = LocalBikeGarageRepository(tempDir) { nowMs }
        val bike = repo1.saveBikeWheel(
            bikeId = null,
            bikeName = "Gravel Bike",
            wheel = wheel()
        )
        assertNull(bike.maxFrameClearanceMm)

        nowMs += 1_000L
        val measured = assertNotNull(repo1.updateFrameClearance(bike.id, 52))
        assertEquals(52, measured.maxFrameClearanceMm)

        // Saving another wheelset must not wipe the recorded frame clearance
        nowMs += 1_000L
        val withSecondWheel = repo1.saveBikeWheel(
            bikeId = bike.id,
            bikeName = bike.name,
            wheel = wheel().copy(label = "Road set", etrtoWidthMm = 32, sourceMarking = "32-622")
        )
        assertEquals(52, withSecondWheel.maxFrameClearanceMm)

        // Reload from disk
        val repo2 = LocalBikeGarageRepository(tempDir) { nowMs }
        assertEquals(52, repo2.getBike(bike.id)?.maxFrameClearanceMm)

        // Out-of-range or null clears the measurement
        nowMs += 1_000L
        val cleared = assertNotNull(repo2.updateFrameClearance(bike.id, null))
        assertNull(cleared.maxFrameClearanceMm)
        assertNull(LocalBikeGarageRepository(tempDir) { nowMs }.getBike(bike.id)?.maxFrameClearanceMm)
    }

    @Test
    fun `imports bikes from YAML export into a fresh garage and preserves existing photos on merge`() {
        val repo1 = LocalBikeGarageRepository(tempDir) { nowMs }
        val saved = repo1.saveBikeWheel(
            bikeId = null,
            bikeName = "Peter's bike",
            wheel = wheel().copy(label = "Road wheelset", innerRimWidthMm = 19),
            photoBytes = byteArrayOf(1, 2, 3, 4),
            photoKind = BikePhotoKind.SIDEWALL
        )
        repo1.updateFrameClearance(saved.id, 48)
        val yaml = dev.sidewall.core.GarageYamlCodec.encode(repo1.listBikes())

        // Import into a brand-new garage directory (simulating a new phone)
        val otherDir = Files.createTempDirectory("sidewall-import-test").toFile()
        try {
            val repo2 = LocalBikeGarageRepository(otherDir) { nowMs }
            val importedCount = repo2.importBikes(dev.sidewall.core.GarageYamlCodec.decode(yaml))
            assertEquals(1, importedCount)
            val restored = repo2.listBikes().single()
            assertEquals("Peter's bike", restored.name)
            assertEquals(48, restored.maxFrameClearanceMm)
            assertEquals(19, restored.wheels.single().innerRimWidthMm)
        } finally {
            otherDir.deleteRecursively()
        }

        // Re-importing into repo1 merges by name without deleting existing local photos
        assertEquals(1, repo1.importBikes(dev.sidewall.core.GarageYamlCodec.decode(yaml)))
        assertEquals(1, repo1.listBikes().single().photos.size)
    }

    @Test
    fun `updates wheel valve type and confirmed tire width after saving and persists across reload`() {
        val repo1 = LocalBikeGarageRepository(tempDir) { nowMs }
        val saved = repo1.saveBikeWheel(
            bikeId = null,
            bikeName = "Orange townie",
            wheel = WheelSpecRecord(
                position = WheelPosition.BOTH,
                etrtoWidthMm = null,
                bsdMm = 622,
                innerRimWidthMm = 19,
                widthConfirmed = false,
                sourceMarking = "622x19C",
                valveType = ValveType.UNKNOWN
            )
        )
        val wheelId = saved.wheels.single().id
        assertEquals(ValveType.UNKNOWN, saved.wheels.single().valveType)

        nowMs += 2_000L
        val withValve = assertNotNull(repo1.updateWheelValve(saved.id, wheelId, ValveType.PRESTA))
        assertEquals(ValveType.PRESTA, withValve.wheels.single().valveType)
        assertTrue(withValve.updatedAtEpochMs > saved.updatedAtEpochMs)

        nowMs += 2_000L
        val withWidth = assertNotNull(repo1.updateWheelWidth(saved.id, wheelId, 37))
        assertEquals(37, withWidth.wheels.single().etrtoWidthMm)
        assertTrue(withWidth.wheels.single().widthConfirmed)

        // Invalid widths are rejected cleanly
        assertNull(repo1.updateWheelWidth(saved.id, wheelId, 5))
        assertNull(repo1.updateWheelWidth(saved.id, wheelId, 250))
        assertNull(repo1.updateWheelValve("missing-bike", wheelId, ValveType.SCHRADER))
        assertNull(repo1.updateWheelValve(saved.id, "missing-wheel", ValveType.SCHRADER))

        // Reload from disk to verify persistence
        val reloaded = assertNotNull(LocalBikeGarageRepository(tempDir) { nowMs }.getBike(saved.id))
        assertEquals(ValveType.PRESTA, reloaded.wheels.single().valveType)
        assertEquals(37, reloaded.wheels.single().etrtoWidthMm)
        assertTrue(reloaded.wheels.single().widthConfirmed)
    }

    @Test
    fun `updateWheelFromRescan updates target wheel in place without duplicating saved photos`() {
        val repo = LocalBikeGarageRepository(tempDir) { nowMs }
        val saved = repo.saveBikeWheel(
            bikeId = null,
            bikeName = "Green Townie",
            wheel = WheelSpecRecord(
                label = "Commuter set",
                position = WheelPosition.BOTH,
                etrtoWidthMm = 38,
                bsdMm = 622,
                widthConfirmed = false,
                sourceMarking = "700C",
                valveType = ValveType.PRESTA
            ),
            photoBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
            photoKind = BikePhotoKind.SIDEWALL,
            parsedRawText = "700C"
        )
        val originalWheel = saved.wheels.single()
        val originalPhoto = saved.photos.single()

        nowMs += 2_000L
        val updated = assertNotNull(
            repo.updateWheelFromRescan(
                bikeId = saved.id,
                targetWheelId = originalWheel.id,
                updatedWheel = originalWheel.copy(
                    etrtoWidthMm = 35,
                    widthConfirmed = true,
                    sourceMarking = "35-622",
                    pressureSummary = "50–85 PSI"
                ),
                photoId = originalPhoto.id,
                updatedRawText = "35-622 700x35C 50-85 PSI"
            )
        )

        assertEquals(1, updated.wheels.size)
        assertEquals(1, updated.photos.size)
        assertEquals(originalWheel.id, updated.wheels.single().id)
        assertEquals("Commuter set", updated.wheels.single().label)
        assertEquals(ValveType.PRESTA, updated.wheels.single().valveType)
        assertEquals(35, updated.wheels.single().etrtoWidthMm)
        assertTrue(updated.wheels.single().widthConfirmed)
        assertEquals("50–85 PSI", updated.wheels.single().pressureSummary)
        assertEquals("35-622 700x35C 50-85 PSI", updated.photos.single().parsedRawText)
    }

    @Test
    fun `moveWheel persists across reload and deleting source bike preserves moved photo file`() {
        val repo1 = LocalBikeGarageRepository(tempDir) { nowMs }
        val photoBytes = byteArrayOf(10, 20, 30, 40, 50)
        val source = repo1.saveBikeWheel(
            bikeId = null,
            bikeName = "Green public townie",
            wheel = wheel().copy(etrtoWidthMm = 35, bsdMm = 622, sourceMarking = "35-622"),
            photoBytes = photoBytes,
            photoKind = BikePhotoKind.SIDEWALL
        )
        nowMs += 1_000L
        val target = repo1.saveBikeWheel(
            bikeId = null,
            bikeName = "Orange townie",
            wheel = wheel().copy(etrtoWidthMm = 37, bsdMm = 622, sourceMarking = "37-622")
        )

        nowMs += 1_000L
        val moved = assertNotNull(
            repo1.moveWheel(
                sourceBikeId = source.id,
                wheelId = source.wheels.single().id,
                targetBikeId = target.id,
                movePhotos = true
            )
        )
        assertTrue(moved.sourceBike.wheels.isEmpty())
        assertTrue(moved.sourceBike.photos.isEmpty())
        assertEquals(2, moved.targetBike.wheels.size)
        assertEquals(1, moved.targetBike.photos.size)

        // Delete the now-empty source bike; the moved photo must remain intact on target bike
        assertTrue(repo1.deleteBike(source.id))

        val repo2 = LocalBikeGarageRepository(tempDir) { nowMs }
        val reloadedTarget = assertNotNull(repo2.getBike(target.id))
        assertEquals(2, reloadedTarget.wheels.size)
        assertEquals(1, reloadedTarget.photos.size)
        val resolvedPhoto = assertNotNull(repo2.resolvePhotoFile(reloadedTarget.photos.single()))
        assertTrue(resolvedPhoto.readBytes().contentEquals(photoBytes))
    }
}
