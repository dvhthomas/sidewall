package dev.sidewall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RescanComparisonTest {

    private fun sampleBike(wheels: List<WheelSpecRecord>): BikeProfile = BikeProfile(
        id = "bike-1",
        name = "Green Townie",
        wheels = wheels,
        photos = listOf(
            BikePhotoRecord(
                id = "photo-1",
                kind = BikePhotoKind.SIDEWALL,
                relativeFileName = "green_townie_sidewall.jpg",
                capturedAtEpochMs = 1_000L,
                parsedRawText = "700x35C"
            )
        ),
        createdAtEpochMs = 1_000L,
        updatedAtEpochMs = 1_000L
    )

    @Test
    fun `detects improvement when new model finds confirmed width and pressure`() {
        val existingWheel = WheelSpecRecord(
            id = "w-1",
            label = "Commuter tires",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 38,
            bsdMm = 622,
            widthConfirmed = false,
            sourceMarking = "700C",
            valveType = ValveType.PRESTA,
            pressureSummary = null
        )
        val bike = sampleBike(listOf(existingWheel))
        val newAnalysis = SidewallParser.analyze("CONTINENTAL 35-622 700x35C 50-85 PSI")

        val comparison = RescanComparisonBuilder.build(
            bike = bike,
            photo = bike.photos.first(),
            engineLabel = "Gemini Nano",
            newAnalysis = newAnalysis,
            newRimAnalysis = null
        )

        assertTrue(comparison.hasNewMatch)
        assertTrue(comparison.hasChanges)
        assertFalse(comparison.isLikelyDowngrade)
        assertEquals("w-1", comparison.targetWheelId)

        val proposed = requireNotNull(comparison.proposedWheel)
        assertEquals("w-1", proposed.id)
        assertEquals("Commuter tires", proposed.label)
        assertEquals(WheelPosition.BOTH, proposed.position)
        assertEquals(ValveType.PRESTA, proposed.valveType)
        assertEquals(35, proposed.etrtoWidthMm)
        assertEquals(622, proposed.bsdMm)
        assertTrue(proposed.widthConfirmed)
        assertNotNull(proposed.pressureSummary)
    }

    @Test
    fun `flags no match cleanly when new model cannot read sidewall`() {
        val existingWheel = WheelSpecRecord(
            id = "w-1",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 35,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "35-622",
            valveType = ValveType.PRESTA
        )
        val bike = sampleBike(listOf(existingWheel))
        val emptyAnalysis = SidewallParser.analyze("CONTINENTAL CONTACT")

        val comparison = RescanComparisonBuilder.build(
            bike = bike,
            photo = bike.photos.first(),
            engineLabel = "ML Kit OCR",
            newAnalysis = emptyAnalysis,
            newRimAnalysis = null
        )

        assertFalse(comparison.hasNewMatch)
        assertNull(comparison.proposedWheel)
        assertTrue(comparison.isLikelyDowngrade)
    }

    @Test
    fun `marks identical rescan as no changes`() {
        val existingWheel = WheelSpecRecord(
            id = "w-1",
            position = WheelPosition.BOTH,
            etrtoWidthMm = 35,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "35-622",
            valveType = ValveType.PRESTA,
            pressureSummary = "50–85 PSI (3.4–5.9 BAR)"
        )
        val bike = sampleBike(listOf(existingWheel))
        val sameAnalysis = SidewallParser.analyze("35-622 50-85 PSI")

        val comparison = RescanComparisonBuilder.build(
            bike = bike,
            photo = bike.photos.first(),
            engineLabel = "Gemini Nano",
            newAnalysis = sameAnalysis,
            newRimAnalysis = null
        )

        assertTrue(comparison.hasNewMatch)
        assertFalse(comparison.hasChanges)
        assertFalse(comparison.isLikelyDowngrade)
    }

    @Test
    fun `supports rim fallback rescan when tire markings are absent`() {
        val bike = sampleBike(emptyList())
        val emptySidewall = SidewallParser.analyze("ETRTO 622x19C")
        val rimAnalysis = RimMarkingParser.analyze("ETRTO 622x19C")

        val comparison = RescanComparisonBuilder.build(
            bike = bike,
            photo = bike.photos.first(),
            engineLabel = "LiteRT-LM",
            newAnalysis = emptySidewall,
            newRimAnalysis = rimAnalysis
        )

        assertTrue(comparison.hasNewMatch)
        assertTrue(comparison.hasChanges)
        val proposed = requireNotNull(comparison.proposedWheel)
        assertEquals(622, proposed.bsdMm)
        assertEquals(19, proposed.innerRimWidthMm)
        assertFalse(proposed.widthConfirmed)
    }

    @Test
    fun `supports targetWheelIdOverride on multi-wheel bike and flags confirmed-to-estimated downgrade`() {
        val front = WheelSpecRecord(
            id = "w-front",
            position = WheelPosition.FRONT,
            etrtoWidthMm = 35,
            bsdMm = 622,
            widthConfirmed = true,
            sourceMarking = "35-622",
            valveType = ValveType.PRESTA
        )
        val rear = WheelSpecRecord(
            id = "",
            position = WheelPosition.REAR,
            etrtoWidthMm = null,
            bsdMm = 622,
            innerRimWidthMm = 19,
            widthConfirmed = false,
            sourceMarking = "622x19C",
            valveType = ValveType.SCHRADER
        )
        val bike = sampleBike(listOf(front, rear))

        // Targeting front wheel with estimated-only scan should flag likely downgrade
        val estimatedOnly = SidewallParser.analyze("700C")
        val downgradeComp = RescanComparisonBuilder.build(
            bike = bike,
            photo = bike.photos.first(),
            engineLabel = "ML Kit OCR",
            newAnalysis = estimatedOnly,
            newRimAnalysis = null,
            targetWheelIdOverride = "w-front"
        )
        assertTrue(downgradeComp.hasNewMatch)
        assertTrue(downgradeComp.isLikelyDowngrade)
        assertTrue(downgradeComp.newDetails.contains("Estimated width"))

        // Targeting rear rim-only wheel (blank id uses fallback wheelKey)
        val rearKey = RescanComparisonBuilder.wheelKey(rear)
        val rearComp = RescanComparisonBuilder.build(
            bike = bike,
            photo = bike.photos.first(),
            engineLabel = "Gemini Nano",
            newAnalysis = SidewallParser.analyze("38-622"),
            newRimAnalysis = null,
            targetWheelIdOverride = rearKey
        )
        assertEquals("622×19 Rim", rearComp.currentHeadline)
        assertTrue(rearComp.hasChanges)
        assertFalse(rearComp.isLikelyDowngrade)

        // Diameter-only existing wheel (no etrtoWidthMm, no innerRimWidthMm) + unmatched override
        val bareWheel = WheelSpecRecord(
            id = "w-bare",
            position = WheelPosition.BOTH,
            etrtoWidthMm = null,
            bsdMm = 559,
            innerRimWidthMm = null,
            widthConfirmed = false,
            sourceMarking = "26\"",
            valveType = ValveType.UNKNOWN
        )
        val bareBike = sampleBike(listOf(bareWheel))
        val bareComp = RescanComparisonBuilder.build(
            bike = bareBike,
            photo = bareBike.photos.first(),
            engineLabel = "Gemini Nano",
            newAnalysis = SidewallParser.analyze("50-559"),
            newRimAnalysis = null
        )
        assertEquals("ISO 559 mm", bareComp.currentHeadline)
        assertTrue(bareComp.hasChanges)

        val unmatched = RescanComparisonBuilder.build(
            bike = bareBike,
            photo = bareBike.photos.first(),
            engineLabel = "Gemini Nano",
            newAnalysis = SidewallParser.analyze("50-559"),
            newRimAnalysis = null,
            targetWheelIdOverride = "nonexistent-id"
        )
        assertNull(unmatched.targetWheelId)
        assertEquals("No wheel saved yet", unmatched.currentHeadline)
    }
}
