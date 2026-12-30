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
}
