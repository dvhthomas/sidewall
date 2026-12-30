package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GarageSearchEngineTest {

    private val commuterBike = BikeProfile(
        id = "bike-commuter",
        name = "Blue Commuter",
        notes = "Daily rain bike with fenders",
        maxFrameClearanceMm = 45,
        wheels = listOf(
            WheelSpecRecord(
                id = "w-conti",
                label = "Continentals",
                position = WheelPosition.BOTH,
                etrtoWidthMm = 35,
                bsdMm = 622,
                innerRimWidthMm = 19,
                sourceMarking = "35-622",
                valveType = ValveType.PRESTA,
                pressureSummary = "65-85 PSI"
            )
        ),
        photos = listOf(
            BikePhotoRecord(
                id = "p-1",
                kind = BikePhotoKind.SIDEWALL,
                relativeFileName = "commuter_sidewall.jpg",
                caption = "Rear sidewall close-up",
                capturedAtEpochMs = 1_000L,
                parsedRawText = "CONTINENTAL CONTACT URBAN 35-622"
            )
        ),
        createdAtEpochMs = 1_000L,
        updatedAtEpochMs = 2_000L
    )

    private val mtbBike = BikeProfile(
        id = "bike-mtb",
        name = "Trail Hardtail",
        notes = "Tubeless ready",
        maxFrameClearanceMm = 62,
        wheels = listOf(
            WheelSpecRecord(
                id = "w-front",
                label = "Maxxis DHF",
                position = WheelPosition.FRONT,
                etrtoWidthMm = 58,
                bsdMm = 584,
                innerRimWidthMm = 30,
                sourceMarking = "27.5x2.30",
                valveType = ValveType.PRESTA,
                pressureSummary = "25-35 PSI"
            ),
            WheelSpecRecord(
                id = "w-rear",
                label = "Schwalbe Nobby",
                position = WheelPosition.REAR,
                etrtoWidthMm = 57,
                bsdMm = 559,
                innerRimWidthMm = null,
                sourceMarking = "26x2.25",
                valveType = ValveType.SCHRADER,
                pressureSummary = null
            )
        ),
        photos = listOf(
            BikePhotoRecord(
                id = "p-2",
                kind = BikePhotoKind.VALVE,
                relativeFileName = "mtb_valve.jpg",
                caption = "Front brass stem",
                capturedAtEpochMs = 1_500L,
                parsedRawText = ""
            )
        ),
        createdAtEpochMs = 1_500L,
        updatedAtEpochMs = 3_000L
    )

    private val allBikes = listOf(commuterBike, mtbBike)

    @Test
    fun `blank query returns empty results`() {
        val result = GarageSearchEngine.search("   ", allBikes)
        assertTrue(result.isEmpty)
        assertEquals(0, result.totalCount)
        assertEquals("", result.query)
    }

    @Test
    fun `searches bikes by name case insensitively`() {
        val result = GarageSearchEngine.search("commuter", allBikes)
        assertEquals(1, result.bikes.size)
        assertEquals("bike-commuter", result.bikes.first().bike.id)
        assertFalse(result.isEmpty)
    }

    @Test
    fun `searches bikes by notes and frame clearance`() {
        val byNotes = GarageSearchEngine.search("fenders", allBikes)
        assertEquals(listOf("bike-commuter"), byNotes.bikes.map { it.bike.id })

        val byClearance = GarageSearchEngine.search("45mm", allBikes)
        assertEquals(listOf("bike-commuter"), byClearance.bikes.map { it.bike.id })
        assertTrue(byClearance.bikes.first().matchReasons.any { it.contains("45") })
    }

    @Test
    fun `searches wheels by ETRTO code and rim stamp and valve and pressure`() {
        val byEtrto = GarageSearchEngine.search("35-622", allBikes)
        assertEquals(listOf("bike-commuter"), byEtrto.bikes.map { it.bike.id })
        assertEquals(listOf("w-conti"), byEtrto.bikes.first().matchedWheels.map { it.id })

        val byRimStamp = GarageSearchEngine.search("622×19", allBikes)
        assertEquals(listOf("bike-commuter"), byRimStamp.bikes.map { it.bike.id })

        val byValve = GarageSearchEngine.search("schrader", allBikes)
        assertEquals(listOf("bike-mtb"), byValve.bikes.map { it.bike.id })
        assertEquals(listOf("w-rear"), byValve.bikes.first().matchedWheels.map { it.id })

        val byPressure = GarageSearchEngine.search("85 psi", allBikes)
        assertEquals(listOf("bike-commuter"), byPressure.bikes.map { it.bike.id })
    }

    @Test
    fun `searches wheels via equivalent standard family like 700C or 650B`() {
        val by700c = GarageSearchEngine.search("700c", allBikes)
        assertEquals(listOf("bike-commuter"), by700c.bikes.map { it.bike.id })
        assertTrue(by700c.standards.any { it.bsdMm == 622 })

        val by650b = GarageSearchEngine.search("650b", allBikes)
        assertEquals(listOf("bike-mtb"), by650b.bikes.map { it.bike.id })
        assertEquals(listOf("w-front"), by650b.bikes.first().matchedWheels.map { it.id })
        assertTrue(by650b.standards.any { it.bsdMm == 584 })
    }

    @Test
    fun `searches saved photos by OCR text caption and kind`() {
        val byOcr = GarageSearchEngine.search("CONTACT URBAN", allBikes)
        assertEquals(listOf("bike-commuter"), byOcr.bikes.map { it.bike.id })
        assertEquals(listOf("p-1"), byOcr.bikes.first().matchedPhotos.map { it.id })

        val byCaption = GarageSearchEngine.search("brass stem", allBikes)
        assertEquals(listOf("bike-mtb"), byCaption.bikes.map { it.bike.id })
        assertEquals(listOf("p-2"), byCaption.bikes.first().matchedPhotos.map { it.id })
    }

    @Test
    fun `multi-token query matches across bike and wheel fields`() {
        val result = GarageSearchEngine.search("commuter presta", allBikes)
        assertEquals(listOf("bike-commuter"), result.bikes.map { it.bike.id })

        val nonMatch = GarageSearchEngine.search("commuter schrader", allBikes)
        assertTrue(nonMatch.bikes.isEmpty())
    }

    @Test
    fun `searches reference wheel standards and sizing guide topics`() {
        val bmx = GarageSearchEngine.search("406", allBikes)
        assertTrue(bmx.bikes.isEmpty())
        assertTrue(bmx.standards.any { it.bsdMm == 406 })

        val guide = GarageSearchEngine.search("dash code", allBikes)
        assertTrue(guide.guideTopics.any { it.id == "tire-sizing-basics" })

        val bikesOnly = GarageSearchEngine.search("406", allBikes, includeReferenceData = false)
        assertTrue(bikesOnly.standards.isEmpty())
        assertTrue(bikesOnly.guideTopics.isEmpty())
    }

    @Test
    fun `ranks exact bike name match ahead of secondary field match`() {
        val secondBike = commuterBike.copy(
            id = "bike-other",
            name = "Gravel Rig",
            notes = "Also used as a commuter sometimes",
            updatedAtEpochMs = 9_999L
        )
        val result = GarageSearchEngine.search("Blue Commuter", listOf(secondBike, commuterBike))
        assertEquals("bike-commuter", result.bikes.first().bike.id)
    }
}
