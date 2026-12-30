package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GarageStateEngineTest {

    private var nextId = 1
    private fun genId(): String = "id-${nextId++}"

    @Test
    fun `saves merges front_rear and separate wheelsets renames updates valve_width_clearance and deletes`() {
        var snap = BikeGarageSnapshot()
        val front = WheelSpecRecord(position = WheelPosition.FRONT, etrtoWidthMm = 54, bsdMm = 622, sourceMarking = "54-622")
        val r1 = GarageStateEngine.saveBikeWheel(snap, null, "  Gravel Bike ", front, nowEpochMs = 1000L, idGenerator = ::genId)
        snap = r1.snapshot
        assertEquals("Gravel Bike", r1.bike.name)
        assertEquals(1, r1.bike.wheels.size)

        val rear = WheelSpecRecord(position = WheelPosition.REAR, etrtoWidthMm = 50, bsdMm = 622, sourceMarking = "50-622")
        val r2 = GarageStateEngine.saveBikeWheel(snap, r1.bike.id, "Gravel Bike", rear, nowEpochMs = 2000L, idGenerator = ::genId)
        snap = r2.snapshot
        assertEquals(2, r2.bike.wheels.size)

        // Separate wheelset preserves existing wheels
        val winter = WheelSpecRecord(label = "Winter", position = WheelPosition.BOTH, etrtoWidthMm = 45, bsdMm = 622, sourceMarking = "45-622")
        val r3 = GarageStateEngine.saveBikeWheel(snap, r1.bike.id, "Gravel Bike", winter, addAsSeparateSet = true, nowEpochMs = 3000L, idGenerator = ::genId)
        snap = r3.snapshot
        assertEquals(3, r3.bike.wheels.size)

        // Valve, width, rename, clearance updates
        val targetWheelId = r3.bike.wheels.first().id
        val withValve = assertNotNull(
            GarageStateEngine.updateWheelValve(snap, r1.bike.id, targetWheelId, ValveType.PRESTA, 4000L, ::genId)
        )
        snap = withValve.snapshot
        assertEquals(ValveType.PRESTA, GarageStateEngine.findWheel(withValve.bike, targetWheelId)?.valveType)

        assertNull(GarageStateEngine.updateWheelWidth(snap, r1.bike.id, targetWheelId, 10, 4500L, ::genId))
        val withWidth = assertNotNull(
            GarageStateEngine.updateWheelWidth(snap, r1.bike.id, targetWheelId, 52, 5000L, ::genId)
        )
        snap = withWidth.snapshot
        assertEquals(52, GarageStateEngine.findWheel(withWidth.bike, targetWheelId)?.etrtoWidthMm)
        assertTrue(GarageStateEngine.findWheel(withWidth.bike, targetWheelId)?.widthConfirmed == true)

        val renamedWheel = assertNotNull(
            GarageStateEngine.renameWheel(snap, r1.bike.id, targetWheelId, "Summer", 6000L, ::genId)
        )
        snap = renamedWheel.snapshot
        assertEquals("Summer", GarageStateEngine.findWheel(renamedWheel.bike, targetWheelId)?.label)

        val renamedBike = assertNotNull(GarageStateEngine.renameBike(snap, r1.bike.id, "My Gravel", 7000L))
        snap = renamedBike.snapshot
        assertEquals("My Gravel", renamedBike.bike.name)
        assertNull(GarageStateEngine.renameBike(snap, r1.bike.id, "   ", 7100L))

        val cleared = assertNotNull(GarageStateEngine.updateFrameClearance(snap, r1.bike.id, 55, 8000L))
        snap = cleared.snapshot
        assertEquals(55, cleared.bike.maxFrameClearanceMm)

        val photo = BikePhotoRecord(id = "p1", kind = BikePhotoKind.VALVE, relativeFileName = "my_gravel_valve_p1.jpg", capturedAtEpochMs = 8500L)
        val withPhoto = assertNotNull(GarageStateEngine.attachPhoto(snap, r1.bike.id, photo, 8500L))
        snap = withPhoto.snapshot
        assertEquals(1, withPhoto.bike.photos.size)

        // JSON snapshot round-trip + sorted listing
        val encoded = GarageStateEngine.encodeSnapshot(snap)
        val decoded = GarageStateEngine.decodeSnapshot(encoded)
        assertEquals(1, GarageStateEngine.listBikesSorted(decoded).size)

        // Delete wheel & delete bike
        val afterDelWheel = assertNotNull(GarageStateEngine.deleteWheel(snap, r1.bike.id, targetWheelId, 9000L))
        snap = afterDelWheel.snapshot
        assertEquals(2, afterDelWheel.bike.wheels.size)

        val deleted = assertNotNull(GarageStateEngine.deleteBike(snap, r1.bike.id))
        assertTrue(deleted.snapshot.bikes.isEmpty())
    }

    @Test
    fun `imports bikes idempotently and enforces safe photo filenames`() {
        val imported = listOf(
            ImportedBike(
                name = "Commuter",
                wheels = listOf(WheelSpecRecord(position = WheelPosition.BOTH, etrtoWidthMm = 37, bsdMm = 622, sourceMarking = "37-622"))
            ),
            ImportedBike(name = "   ", wheels = emptyList())
        )
        val res = GarageStateEngine.importBikes(BikeGarageSnapshot(), imported, nowEpochMs = 1000L, idGenerator = ::genId)
        assertEquals(1, res.importedCount)
        assertEquals("Commuter", res.snapshot.bikes.single().name)

        assertTrue(GarageStateEngine.isSafeRelativePhotoFileName("commuter_sidewall_12345678.jpg"))
        assertFalse(GarageStateEngine.isSafeRelativePhotoFileName("../secret.jpg"))
        assertFalse(GarageStateEngine.isSafeRelativePhotoFileName("a/b.jpg"))
        assertFalse(GarageStateEngine.isSafeRelativePhotoFileName(""))
        assertEquals(
            "peters_bike_valve_12345678.jpg",
            GarageStateEngine.buildPhotoFileName("Peter's Bike", BikePhotoKind.VALVE, "12345678-aaaa")
        )
    }

    @Test
    fun `updates matching wheel and photo raw text from rescan`() {
        val photo = BikePhotoRecord(id = "ph1", kind = BikePhotoKind.SIDEWALL, relativeFileName = "bike_sidewall_ph1.jpg", capturedAtEpochMs = 1000L, parsedRawText = "old")
        val r1 = GarageStateEngine.saveBikeWheel(
            BikeGarageSnapshot(),
            null,
            "Roadie",
            WheelSpecRecord(position = WheelPosition.BOTH, etrtoWidthMm = 25, bsdMm = 622, sourceMarking = "25-622"),
            savedPhoto = photo,
            nowEpochMs = 1000L,
            idGenerator = ::genId
        )
        val wheelId = r1.bike.wheels.single().id
        val rescanned = assertNotNull(
            GarageStateEngine.updateWheelFromRescan(
                snapshot = r1.snapshot,
                bikeId = r1.bike.id,
                targetWheelId = wheelId,
                updatedWheel = WheelSpecRecord(position = WheelPosition.BOTH, etrtoWidthMm = 28, bsdMm = 622, sourceMarking = "28-622"),
                photoId = "ph1",
                updatedRawText = "28-622 700x28C",
                nowEpochMs = 2000L,
                idGenerator = ::genId
            )
        )
        assertEquals(1, rescanned.bike.wheels.size)
        assertEquals(wheelId, rescanned.bike.wheels.single().id)
        assertEquals("28-622", rescanned.bike.wheels.single().etrtoCode)
        assertEquals("28-622 700x28C", rescanned.bike.photos.single().parsedRawText)
    }

    @Test
    fun `moves wheelset to another existing bike preserving destination wheelsets and optionally moving photos`() {
        val photo = BikePhotoRecord(
            id = "ph-townie",
            kind = BikePhotoKind.SIDEWALL,
            relativeFileName = "green_public_townie_sidewall_ph.jpg",
            capturedAtEpochMs = 1000L,
            parsedRawText = "35-622"
        )
        var snap = BikeGarageSnapshot()
        val rSource = GarageStateEngine.saveBikeWheel(
            snap,
            null,
            "Green public townie",
            WheelSpecRecord(position = WheelPosition.BOTH, etrtoWidthMm = 35, bsdMm = 622, sourceMarking = "35-622", valveType = ValveType.PRESTA),
            savedPhoto = photo,
            nowEpochMs = 1000L,
            idGenerator = ::genId
        )
        snap = rSource.snapshot

        val rTarget = GarageStateEngine.saveBikeWheel(
            snap,
            null,
            "Orange townie",
            WheelSpecRecord(position = WheelPosition.BOTH, etrtoWidthMm = 37, bsdMm = 622, sourceMarking = "37-622", valveType = ValveType.SCHRADER),
            nowEpochMs = 2000L,
            idGenerator = ::genId
        )
        snap = rTarget.snapshot

        val movedWheelId = rSource.bike.wheels.single().id

        // Invalid moves return null
        assertNull(GarageStateEngine.moveWheel(snap, rSource.bike.id, movedWheelId, rSource.bike.id, nowEpochMs = 2500L, idGenerator = ::genId))
        assertNull(GarageStateEngine.moveWheel(snap, "missing", movedWheelId, rTarget.bike.id, nowEpochMs = 2500L, idGenerator = ::genId))
        assertNull(GarageStateEngine.moveWheel(snap, rSource.bike.id, movedWheelId, "missing", nowEpochMs = 2500L, idGenerator = ::genId))
        assertNull(GarageStateEngine.moveWheel(snap, rSource.bike.id, "missing-wheel", rTarget.bike.id, nowEpochMs = 2500L, idGenerator = ::genId))

        // Move wheel + photos to Orange townie, keeping Orange townie's existing wheelset
        val moved = assertNotNull(
            GarageStateEngine.moveWheel(
                snapshot = snap,
                sourceBikeId = rSource.bike.id,
                wheelId = movedWheelId,
                targetBikeId = rTarget.bike.id,
                addAsSeparateSet = true,
                movePhotos = true,
                nowEpochMs = 3000L,
                idGenerator = ::genId
            )
        )
        assertTrue(moved.sourceBike.wheels.isEmpty())
        assertTrue(moved.sourceBike.photos.isEmpty())
        assertEquals(3000L, moved.sourceBike.updatedAtEpochMs)

        assertEquals(2, moved.targetBike.wheels.size)
        assertEquals(listOf("37-622", "35-622"), moved.targetBike.wheels.map { it.etrtoCode })
        assertEquals(1, moved.targetBike.photos.size)
        assertEquals("ph-townie", moved.targetBike.photos.single().id)
        assertEquals(3000L, moved.targetBike.updatedAtEpochMs)
        assertEquals("35-622", moved.movedWheel.etrtoCode)
        assertEquals(ValveType.PRESTA, moved.movedWheel.valveType)
    }

    @Test
    fun `moves wheel without moving photos when movePhotos is false and avoids id collisions`() {
        val sharedId = "dup-wheel-id"
        val photo = BikePhotoRecord(
            id = "ph-keep",
            kind = BikePhotoKind.SIDEWALL,
            relativeFileName = "source_sidewall_ph.jpg",
            capturedAtEpochMs = 1000L
        )
        val sourceBike = BikeProfile(
            id = "b-source",
            name = "Commuter",
            wheels = listOf(
                WheelSpecRecord(id = sharedId, position = WheelPosition.FRONT, etrtoWidthMm = 32, bsdMm = 622, sourceMarking = "32-622"),
                WheelSpecRecord(id = "w-rear", position = WheelPosition.REAR, etrtoWidthMm = 32, bsdMm = 622, sourceMarking = "32-622")
            ),
            photos = listOf(photo),
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L
        )
        val targetBike = BikeProfile(
            id = "b-target",
            name = "Gravel",
            wheels = listOf(
                WheelSpecRecord(id = sharedId, position = WheelPosition.BOTH, etrtoWidthMm = 40, bsdMm = 622, sourceMarking = "40-622")
            ),
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L
        )
        val snap = BikeGarageSnapshot(bikes = listOf(sourceBike, targetBike))

        val moved = assertNotNull(
            GarageStateEngine.moveWheel(
                snapshot = snap,
                sourceBikeId = "b-source",
                wheelId = sharedId,
                targetBikeId = "b-target",
                addAsSeparateSet = true,
                movePhotos = false,
                nowEpochMs = 5000L,
                idGenerator = ::genId
            )
        )
        assertEquals(1, moved.sourceBike.wheels.size)
        assertEquals("w-rear", moved.sourceBike.wheels.single().id)
        assertEquals(1, moved.sourceBike.photos.size)
        assertTrue(moved.targetBike.photos.isEmpty())
        assertEquals(2, moved.targetBike.wheels.size)
        assertEquals(2, moved.targetBike.wheels.map { it.id }.toSet().size)
        assertTrue(moved.movedWheel.id != sharedId)
    }
}
