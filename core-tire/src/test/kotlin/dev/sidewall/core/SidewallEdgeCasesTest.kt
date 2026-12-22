package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Adversarial & exhaustive branch tests covering rare bike standards, OCR noise,
 * pressure unit conversions, conflicting markings, and tube fallback ranges.
 */
class SidewallEdgeCasesTest {

    @Test
    fun `parses French no-letter and shorthand sizes across all rim families`() {
        val noLetter = SidewallParser.analyze("700x38mm")
        assertEquals(38, noLetter.primaryTire?.widthMm)
        assertEquals(622, noLetter.primaryTire?.bsdMm)
        assertTrue(noLetter.hasTireSize)

        val cases = listOf(
            "700C" to (28 to 622),
            "700B" to (40 to 635),
            "650A" to (37 to 590),
            "650C" to (23 to 571),
            "600A" to (37 to 540),
            "500A" to (28 to 451)
        )
        for ((input, expected) in cases) {
            val res = SidewallParser.analyze(input)
            val tire = assertNotNull(res.primaryTire, "Expected match for $input")
            assertEquals(expected.first, tire.widthMm, "Width mismatch for $input")
            assertEquals(expected.second, tire.bsdMm, "BSD mismatch for $input")
            assertTrue(tire.isEstimatedWidth, "Expected estimated width for $input")
        }
    }

    @Test
    fun `parses all European 3-part fractional variants`() {
        val cases = listOf(
            "28 x 1 5/8 x 1 1/8" to 28,
            "28 x 1 5/8 x 1 1/4" to 32,
            "28 x 1 5/8 x 1 3/8" to 37,
            "28 x 1 5/8 x 1 1/2" to 40,
            "28 x 1 5/8 x 1 3/4" to 44
        )
        for ((input, expectedWidth) in cases) {
            val res = SidewallParser.analyze(input)
            assertEquals(622, res.primaryTire?.bsdMm, "BSD for $input")
            assertEquals(expectedWidth, res.primaryTire?.widthMm, "Width for $input")
        }
    }

    @Test
    fun `parses rare imperial fractional sizes and flags traps`() {
        val cases = listOf(
            "28 x 1 1/4" to (32 to 622),
            "28 x 1 3/8" to (37 to 622),
            "28 x 1 5/8" to (42 to 622),
            "28 x 1 3/4" to (47 to 622),
            "27 x 1" to (25 to 630),
            "27 x 1 1/8" to (28 to 630),
            "27 x 1 3/8" to (35 to 630),
            "27 x 1 1/2" to (38 to 630),
            "26 x 1 1/4" to (32 to 597),
            "26 x 1 1/2" to (40 to 584),
            "24 x 1 3/8" to (37 to 540),
            "24 x 1 1/4" to (32 to 547),
            "20 x 1 1/8" to (28 to 451),
            "20 x 1 1/4" to (32 to 451),
            "12 1/2 x 2 1/4" to (57 to 203)
        )
        for ((input, expected) in cases) {
            val res = SidewallParser.analyze(input)
            val tire = assertNotNull(res.primaryTire, "Expected match for $input")
            assertEquals(expected.first, tire.widthMm, "Width for $input")
            assertEquals(expected.second, tire.bsdMm, "BSD for $input")
            assertTrue(res.tubeRecommendations.isNotEmpty(), "Expected tubes for $input")
        }
    }

    @Test
    fun `parses all decimal wheel diameters from 12_5 to 29`() {
        val cases = listOf(
            "27.5 x 2.25" to (57 to 584),
            "24 x 1.95" to (50 to 507),
            "18 x 1.75" to (44 to 355),
            "14 x 1.75" to (44 to 254),
            "12.5 x 2.25" to (57 to 203),
            "28 x 1.50" to (38 to 622)
        )
        for ((input, expected) in cases) {
            val res = SidewallParser.analyze(input)
            val tire = assertNotNull(res.primaryTire, "Expected match for $input")
            assertEquals(expected.first, tire.widthMm, "Width for $input")
            assertEquals(expected.second, tire.bsdMm, "BSD for $input")
        }
    }

    @Test
    fun `derives missing pressure units in both directions and rejects nonsense pressures`() {
        val psiOnly = SidewallParser.analyze("28-622 65-95 PSI")
        assertEquals(65, psiOnly.pressure?.minPsi)
        assertEquals(95, psiOnly.pressure?.maxPsi)
        assertNotNull(psiOnly.pressure?.minBar)
        assertNotNull(psiOnly.pressure.maxBar)

        val barOnly = SidewallParser.analyze("37-622 3.5-5.5 BAR")
        assertEquals(3.5, barOnly.pressure?.minBar)
        assertEquals(5.5, barOnly.pressure?.maxBar)
        assertEquals(51, barOnly.pressure?.minPsi)
        assertEquals(80, barOnly.pressure?.maxPsi)

        val singleBar = SidewallParser.analyze("47-559 MAX 4,5 BAR")
        assertNull(singleBar.pressure?.minBar)
        assertEquals(4.5, singleBar.pressure?.maxBar)
        assertEquals(65, singleBar.pressure?.maxPsi)

        val outOfRange = SidewallParser.analyze("5 PSI 99 BAR")
        assertNull(outOfRange.pressure)
        assertFalse(outOfRange.hasTireSize)
    }

    @Test
    fun `flags conflicting wheel diameters when noisy OCR outputs two different BSDs`() {
        val noisy = SidewallParser.analyze("700x28C 26 x 2.00")
        assertTrue(noisy.warnings.any { it.title.contains("Multiple wheel sizes", ignoreCase = true) })
        assertTrue(noisy.alternateTires.isNotEmpty())
    }

    @Test
    fun `rejects out-of-range widths and unknown BSDs cleanly`() {
        assertNull(SidewallParser.analyze("10-622").primaryTire)
        assertNull(SidewallParser.analyze("28-999").primaryTire)
        assertNull(SidewallParser.analyze("26 x 0.25").primaryTire)
        assertNull(SidewallParser.analyze("26 x 9.50").primaryTire)
        assertNull(SidewallParser.analyze("28\"x99").primaryTire)
        assertNull(SidewallParser.analyze("700x99C").primaryTire)
        assertNull(SidewallParser.analyze("26 x 1 5/8").primaryTire)
        assertNull(SidewallParser.analyze("18 x 1 3/8").primaryTire)
    }

    @Test
    fun `covers inner tube stretch-fit and synthesized fallback paths`() {
        // 559mm with 78mm sits 3mm above 26x2.40-2.80 (62-75mm) -> EMERGENCY_STRETCH
        val stretchTire = TireSize(
            widthMm = 78,
            bsdMm = 559,
            sourceMarking = "78-559",
            sourceSystem = TireSystem.ISO_ETRTO,
            equivalentLabels = TireStandards.buildEquivalentLabels(78, 559)
        )
        val stretchTubes = InnerTubeMatcher.match(stretchTire)
        assertTrue(stretchTubes.any { it.fitQuality == TubeFitQuality.EMERGENCY_STRETCH })

        // Exotic 135mm wide 622mm tire -> synthesized fallback guidance
        val exoticTire = TireSize(
            widthMm = 135,
            bsdMm = 622,
            sourceMarking = "135-622",
            sourceSystem = TireSystem.ISO_ETRTO,
            equivalentLabels = TireStandards.buildEquivalentLabels(135, 622)
        )
        val fallbackTubes = InnerTubeMatcher.match(exoticTire)
        assertEquals(1, fallbackTubes.size)
        assertTrue(fallbackTubes.first().boxLabel.contains("622mm"))

        // Unknown BSD equivalent label fallback
        val unknownEq = TireStandards.buildEquivalentLabels(35, 999)
        assertTrue(unknownEq.wheelClass.contains("999"))
        assertTrue(unknownEq.imperial.contains("999"))
    }
}
