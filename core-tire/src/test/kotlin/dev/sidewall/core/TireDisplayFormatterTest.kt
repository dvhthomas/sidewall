package dev.sidewall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TireDisplayFormatterTest {

    @Test
    fun `700x35C tire exposes French, Imperial, and ISO systems and flips hero + subtitle cleanly`() {
        val analysis = SidewallParser.analyze("CONTINENTAL 35-622 700x35C 50-85 PSI")
        val tire = requireNotNull(analysis.primaryTire)

        assertEquals(
            listOf(MeasurementSystem.FRENCH, MeasurementSystem.IMPERIAL, MeasurementSystem.ISO),
            TireDisplayFormatter.availableSystems(tire)
        )

        val french = TireDisplayFormatter.formatTireDisplay(tire, MeasurementSystem.FRENCH, analysis.parsedMarkings)
        assertEquals(MeasurementSystem.FRENCH, french.activeSystem)
        assertEquals("700×35C", french.primaryLabel)
        assertTrue("Expected ISO in subtitle: ${french.secondaryLabel}", french.secondaryLabel.contains("35-622"))
        assertTrue("Expected Imperial in subtitle: ${french.secondaryLabel}", french.secondaryLabel.contains("28 × 1.4\""))
        assertEquals(listOf("35-622", "700×35C"), french.capturedMarkings)

        val imperial = TireDisplayFormatter.formatTireDisplay(tire, MeasurementSystem.IMPERIAL, analysis.parsedMarkings)
        assertEquals(MeasurementSystem.IMPERIAL, imperial.activeSystem)
        assertEquals("28 × 1.4\"", imperial.primaryLabel)
        assertTrue("Expected French in subtitle: ${imperial.secondaryLabel}", imperial.secondaryLabel.contains("700×35C"))
        assertTrue("Expected ISO in subtitle: ${imperial.secondaryLabel}", imperial.secondaryLabel.contains("35-622"))

        val iso = TireDisplayFormatter.formatTireDisplay(tire, MeasurementSystem.ISO, analysis.parsedMarkings)
        assertEquals(MeasurementSystem.ISO, iso.activeSystem)
        assertEquals("35-622", iso.primaryLabel)
        assertTrue("Expected French in subtitle: ${iso.secondaryLabel}", iso.secondaryLabel.contains("700×35C"))
        assertTrue("Expected Imperial in subtitle: ${iso.secondaryLabel}", iso.secondaryLabel.contains("28 × 1.4\""))
    }

    @Test
    fun `26 inch MTB tire omits French and falls back to Imperial when French is preferred`() {
        val analysis = SidewallParser.analyze("50-559 (26x2.00)")
        val tire = requireNotNull(analysis.primaryTire)

        assertEquals(
            listOf(MeasurementSystem.IMPERIAL, MeasurementSystem.ISO),
            TireDisplayFormatter.availableSystems(tire)
        )

        val fromFrenchPref = TireDisplayFormatter.formatTireDisplay(tire, MeasurementSystem.FRENCH, analysis.parsedMarkings)
        assertEquals(MeasurementSystem.IMPERIAL, fromFrenchPref.activeSystem)
        assertEquals("26 × 1.95\"", fromFrenchPref.primaryLabel)
        assertTrue(fromFrenchPref.secondaryLabel.contains("50-559"))

        val iso = TireDisplayFormatter.formatTireDisplay(tire, MeasurementSystem.ISO, analysis.parsedMarkings)
        assertEquals(MeasurementSystem.ISO, iso.activeSystem)
        assertEquals("50-559", iso.primaryLabel)
        assertTrue(iso.secondaryLabel.contains("26 × 1.95\""))
    }

    @Test
    fun `wide 622 tire formats compact Imperial as 29er`() {
        val analysis = SidewallParser.analyze("57-622")
        val tire = requireNotNull(analysis.primaryTire)

        val imperial = TireDisplayFormatter.formatTireDisplay(tire, MeasurementSystem.IMPERIAL)
        assertEquals("29 × 2.25\"", imperial.primaryLabel)
        assertFalse("Hero headline should not contain parenthetical prose", imperial.primaryLabel.contains("("))
    }

    @Test
    fun `tube recommendation flips cleanly across French, Imperial, and ISO`() {
        val analysis = SidewallParser.analyze("35-622 700x35C")
        val tire = requireNotNull(analysis.primaryTire)
        val topTube = analysis.tubeRecommendations.first()

        assertEquals("700 × 28–38c", TireDisplayFormatter.formatTubeLabel(topTube, tire, MeasurementSystem.FRENCH))
        assertEquals("28 × 1.1–1.5\"", TireDisplayFormatter.formatTubeLabel(topTube, tire, MeasurementSystem.IMPERIAL))
        assertEquals("ETRTO 28/38-622", TireDisplayFormatter.formatTubeLabel(topTube, tire, MeasurementSystem.ISO))
    }

    @Test
    fun `pressure converts between PSI and BAR depending on selected system`() {
        val psiOnly = PressureRating(minPsi = 50, maxPsi = 85, minBar = null, maxBar = null, rawText = "50-85 PSI")
        assertEquals("50–85 PSI", TireDisplayFormatter.formatPressure(psiOnly, MeasurementSystem.IMPERIAL))
        assertEquals("50–85 PSI", TireDisplayFormatter.formatPressure(psiOnly, MeasurementSystem.FRENCH))
        assertEquals("3.4–5.9 BAR", TireDisplayFormatter.formatPressure(psiOnly, MeasurementSystem.ISO))

        val barOnly = PressureRating(minPsi = null, maxPsi = null, minBar = 3.5, maxBar = 6.0, rawText = "3.5-6.0 BAR")
        assertEquals("3.5–6.0 BAR", TireDisplayFormatter.formatPressure(barOnly, MeasurementSystem.ISO))
        assertEquals("51–87 PSI", TireDisplayFormatter.formatPressure(barOnly, MeasurementSystem.IMPERIAL))

        assertNull(TireDisplayFormatter.formatPressure(null, MeasurementSystem.ISO))
    }

    @Test
    fun `MechanicCardFormatter respects preferred MeasurementSystem and builds rich share text`() {
        val analysis = SidewallParser.analyze("35-622 700x35C 50-85 PSI")
        val imperialCard = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            bikeName = "Green Townie",
            preferredSystem = MeasurementSystem.IMPERIAL
        )

        assertEquals("28 × 1.4\"", imperialCard.primaryHeadline)
        assertTrue(imperialCard.secondaryLabel.contains("700×35C"))
        assertTrue(imperialCard.secondaryLabel.contains("35-622"))
        assertEquals("50–85 PSI", imperialCard.pressureLabel)

        val shareText = MechanicCardFormatter.buildShareText(
            card = imperialCard,
            shoppingUrl = "https://www.google.com/search?tbm=shop&q=700x28-38c+Presta+valve+bike+inner+tube"
        )
        assertTrue(shareText.contains("Green Townie"))
        assertTrue(shareText.contains("28 × 1.4\""))
        assertTrue(shareText.contains("Presta (SV)"))
        assertTrue(shareText.contains("https://www.google.com/search?tbm=shop"))
        assertNotNull(imperialCard.tubeBoxLabels.firstOrNull())

        // Without URL falls back to shoppingSearchQuery
        val queryOnlyShare = MechanicCardFormatter.buildShareText(imperialCard, shoppingUrl = null)
        assertTrue(queryOnlyShare.contains("Search online: "))
    }

    @Test
    fun `compactImperialLabel handles 650B, Schwinn, EA3, 700D, and fallback BSDs`() {
        val cases = listOf(
            "47-584" to "27.5 × 1.85\"",
            "47-571" to "26 × 1¾\"",
            "23-571" to "26 × 0.9\"",
            "32-597" to "26 × 1¼\"",
            "37-590" to "26 × 1⅜\"",
            "42-587" to "700D (1.65\")",
            "40-635" to "28 × 1½\"",
            "47-406" to "20 × 1.85\""
        )
        for ((input, expected) in cases) {
            val tire = requireNotNull(SidewallParser.analyze(input).primaryTire) { "Failed for $input" }
            assertEquals("Mismatch for $input", expected, TireDisplayFormatter.compactImperialLabel(tire))
        }
    }

    @Test
    fun `formatTubeLabel covers French, Imperial, and ISO branches across rim families`() {
        val mtb29 = requireNotNull(SidewallParser.analyze("54-622").primaryTire)
        val tube29 = InnerTubeMatcher.match(mtb29).first()
        assertEquals("700 × 45–54c", TireDisplayFormatter.formatTubeLabel(tube29, mtb29, MeasurementSystem.FRENCH))
        assertEquals("29 × 1.75–2.125", TireDisplayFormatter.formatTubeLabel(tube29, mtb29, MeasurementSystem.IMPERIAL))
        assertEquals("ETRTO 45/54-622", TireDisplayFormatter.formatTubeLabel(tube29, mtb29, MeasurementSystem.ISO))

        val gravel650b = requireNotNull(SidewallParser.analyze("40-584").primaryTire)
        val tube650b = InnerTubeMatcher.match(gravel650b).first()
        assertEquals("650B × 28–42", TireDisplayFormatter.formatTubeLabel(tube650b, gravel650b, MeasurementSystem.FRENCH))
        assertEquals("27.5 × 1.1–1.65\"", TireDisplayFormatter.formatTubeLabel(tube650b, gravel650b, MeasurementSystem.IMPERIAL))

        val mtb275 = requireNotNull(SidewallParser.analyze("54-584").primaryTire)
        val tube275 = InnerTubeMatcher.match(mtb275).first()
        assertEquals("650B × 42–54", TireDisplayFormatter.formatTubeLabel(tube275, mtb275, MeasurementSystem.FRENCH))

        val road650c = requireNotNull(SidewallParser.analyze("23-571").primaryTire)
        val tube650c = InnerTubeMatcher.match(road650c).first()
        assertEquals("26 × 0.8–1.1\"", TireDisplayFormatter.formatTubeLabel(tube650c, road650c, MeasurementSystem.IMPERIAL))

        val exoticTube = TubeRecommendation("700 × custom", "custom", TubeFitQuality.EXACT, "")
        assertEquals("700 × custom", TireDisplayFormatter.formatTubeLabel(exoticTube, null, MeasurementSystem.IMPERIAL))
    }

    @Test
    fun `formatPressure handles min-only, max-only, and empty pressure ratings`() {
        val maxOnlyPsi = PressureRating(minPsi = null, maxPsi = 65, minBar = null, maxBar = null, rawText = "MAX 65 PSI")
        assertEquals("Max 65 PSI", TireDisplayFormatter.formatPressure(maxOnlyPsi, MeasurementSystem.IMPERIAL))
        assertEquals("Max 4.5 BAR", TireDisplayFormatter.formatPressure(maxOnlyPsi, MeasurementSystem.ISO))

        val minOnlyPsi = PressureRating(minPsi = 40, maxPsi = null, minBar = null, maxBar = null, rawText = "MIN 40 PSI")
        assertEquals("Min 40 PSI", TireDisplayFormatter.formatPressure(minOnlyPsi, MeasurementSystem.FRENCH))
        assertEquals("Min 2.8 BAR", TireDisplayFormatter.formatPressure(minOnlyPsi, MeasurementSystem.ISO))

        val maxOnlyBar = PressureRating(minPsi = null, maxPsi = null, minBar = null, maxBar = 4.0, rawText = "MAX 4.0 BAR")
        assertEquals("Max 58 PSI", TireDisplayFormatter.formatPressure(maxOnlyBar, MeasurementSystem.IMPERIAL))
        assertEquals("Max 4.0 BAR", TireDisplayFormatter.formatPressure(maxOnlyBar, MeasurementSystem.ISO))

        val minOnlyBar = PressureRating(minPsi = null, maxPsi = null, minBar = 2.0, maxBar = null, rawText = "MIN 2.0 BAR")
        assertEquals("Min 29 PSI", TireDisplayFormatter.formatPressure(minOnlyBar, MeasurementSystem.IMPERIAL))
        assertEquals("Min 2.0 BAR", TireDisplayFormatter.formatPressure(minOnlyBar, MeasurementSystem.ISO))

        val empty = PressureRating(null, null, null, null, "")
        assertNull(TireDisplayFormatter.formatPressure(empty, MeasurementSystem.ISO))
        assertNull(TireDisplayFormatter.formatPressure(empty, MeasurementSystem.IMPERIAL))

        assertEquals("2.0", TireDisplayFormatter.formatInchesWidth(2.0))
        assertEquals("1.05", TireDisplayFormatter.formatInchesWidth(1.05))
    }

    @Test
    fun `fromBikeWheel respects MeasurementSystem and buildShareText includes warnings`() {
        val bike = BikeProfile(
            id = "b1",
            name = "English 3-Speed",
            wheels = listOf(
                WheelSpecRecord(
                    id = "w1",
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = 37,
                    bsdMm = 590,
                    sourceMarking = "26 x 1 3/8",
                    valveType = ValveType.SCHRADER
                )
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, bike.wheels.single(), MeasurementSystem.IMPERIAL)
        assertEquals("26 × 1⅜\"", card.primaryHeadline)
        assertFalse(card.isRimOnly)
        val share = MechanicCardFormatter.buildShareText(card)
        assertTrue(share.contains("Watch out:"))

        // Explicit ISO on Shop Card formats tube as ETRTO and converts saved PSI to BAR
        val bikeWithPressure = bike.copy(
            wheels = listOf(bike.wheels.single().copy(pressureSummary = "50–70 PSI"))
        )
        val isoCard = MechanicCardFormatter.fromBikeWheel(bikeWithPressure, bikeWithPressure.wheels.single(), MeasurementSystem.ISO)
        assertEquals("37-590", isoCard.primaryHeadline)
        assertTrue("Expected ETRTO tube label: ${isoCard.tubeBoxLabels}", isoCard.tubeBoxLabels.first().startsWith("ETRTO "))
        assertEquals("3.4–4.8 BAR", isoCard.pressureLabel)

        val isoFromScan = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = SidewallParser.analyze("35-622 700x35C 50-85 PSI"),
            valveType = ValveType.PRESTA,
            preferredSystem = MeasurementSystem.ISO
        )
        assertEquals("35-622", isoFromScan.primaryHeadline)
        assertEquals("ETRTO 28/38-622", isoFromScan.tubeBoxLabels.first())
        assertEquals("3.4–5.9 BAR", isoFromScan.pressureLabel)
    }
}
