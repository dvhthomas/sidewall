package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RimMarkingParserTest {

    @Test
    fun `parses ETRTO 622x19C alongside aluminum alloy grade without confusion`() {
        val result = RimMarkingParser.analyze("ETRTO 622x19C ALLOY 6061-T6")
        val rim = assertNotNull(result.rimSpec)
        assertEquals(622, rim.beadSeatDiameterMm)
        assertEquals(19, rim.innerRimWidthMm)
        assertFalse(rim.widthConfirmed)
        assertEquals(28..62, rim.recommendedTireWidthRangeMm)
        assertTrue(result.tubeRecommendations.isNotEmpty())
        assertTrue(result.warnings.any { it.title.contains("width", ignoreCase = true) })
    }

    @Test
    fun `parses hyphenated rim stamp 559-21 and multiplication sign 584x25C`() {
        val r559 = RimMarkingParser.analyze("ALEXRIMS 559-21 DOUBLE WALL")
        val rim559 = assertNotNull(r559.rimSpec)
        assertEquals(559, rim559.beadSeatDiameterMm)
        assertEquals(21, rim559.innerRimWidthMm)
        assertEquals(35..64, rim559.recommendedTireWidthRangeMm)

        val r584 = RimMarkingParser.analyze("WTB i25 584×25C TCS")
        val rim584 = assertNotNull(r584.rimSpec)
        assertEquals(584, rim584.beadSeatDiameterMm)
        assertEquals(25, rim584.innerRimWidthMm)
        assertEquals(42..72, rim584.recommendedTireWidthRangeMm)
    }

    @Test
    fun `ignores ERD spoke-length numbers and alloy grades like 6061 and 7005`() {
        val onlyNoise = RimMarkingParser.analyze("ALLOY 6061-T6 7005 ERD 599 32H")
        assertNull(onlyNoise.rimSpec)
        assertTrue(onlyNoise.tubeRecommendations.isEmpty())

        val erdPlusReal = RimMarkingParser.analyze("ERD 599 ETRTO 622x17C 6061")
        val rim = assertNotNull(erdPlusReal.rimSpec)
        assertEquals(622, rim.beadSeatDiameterMm)
        assertEquals(17, rim.innerRimWidthMm)
        assertEquals(25..50, rim.recommendedTireWidthRangeMm)
    }

    @Test
    fun `parses small wheel rim 406x19 and narrow road rim 622x15C`() {
        val r406 = RimMarkingParser.analyze("ETRTO 406x19")
        val rim406 = assertNotNull(r406.rimSpec)
        assertEquals(406, rim406.beadSeatDiameterMm)
        assertEquals(19, rim406.innerRimWidthMm)

        val r15 = RimMarkingParser.analyze("MAVIC OPEN PRO 622x15c")
        val rim15 = assertNotNull(r15.rimSpec)
        assertEquals(622, rim15.beadSeatDiameterMm)
        assertEquals(15, rim15.innerRimWidthMm)
        assertEquals(23..32, rim15.recommendedTireWidthRangeMm)
    }

    @Test
    fun `rejects out-of-range inner widths and unknown bead diameters`() {
        assertNull(RimMarkingParser.analyze("999x19C").rimSpec)
        assertNull(RimMarkingParser.analyze("622x5C").rimSpec)
        assertNull(RimMarkingParser.analyze("622x95").rimSpec)
        assertNull(RimMarkingParser.analyze("MAX 65 PSI").rimSpec)
    }

    @Test
    fun `maps narrow gravel plus and fat internal rim widths to ETRTO tire ranges`() {
        assertEquals(18..25, RimMarkingParser.analyze("622x13C").rimSpec?.recommendedTireWidthRangeMm)
        assertEquals(38..66, RimMarkingParser.analyze("622x23C").rimSpec?.recommendedTireWidthRangeMm)
        assertEquals(52..80, RimMarkingParser.analyze("584x30C").rimSpec?.recommendedTireWidthRangeMm)
        assertEquals(62..120, RimMarkingParser.analyze("559x45").rimSpec?.recommendedTireWidthRangeMm)

        // Rare rim width where catalog has no overlapping width triggers synthesized fallback
        val rareRim = RimMarkingParser.analyze("520x45")
        assertNotNull(rareRim.rimSpec)
        assertTrue(rareRim.tubeRecommendations.isNotEmpty())
        assertTrue(rareRim.hasRimSize)
    }

    @Test
    fun `parses width-first rim stamps like Ryde 29C x 622 without matching tire ETRTO`() {
        val ryde = RimMarkingParser.analyze("RYDE\n29C x 622")
        val rydeRim = assertNotNull(ryde.rimSpec)
        assertEquals(622, rydeRim.beadSeatDiameterMm)
        assertEquals(29, rydeRim.innerRimWidthMm)
        assertEquals("C", rydeRim.rimProfileSuffix)
        assertEquals("622×29C", rydeRim.etrtoRimCode)

        val tcRim = assertNotNull(RimMarkingParser.analyze("21TC × 584").rimSpec)
        assertEquals(584, tcRim.beadSeatDiameterMm)
        assertEquals(21, tcRim.innerRimWidthMm)
        assertEquals("TC", tcRim.rimProfileSuffix)

        // Tire ETRTO (no C/TC/TSS profile suffix, hyphenated) must never match as a rim
        assertNull(RimMarkingParser.analyze("29-622").rimSpec)
        assertNull(RimMarkingParser.analyze("50-622 SCHWALBE MARATHON").rimSpec)
    }
}

