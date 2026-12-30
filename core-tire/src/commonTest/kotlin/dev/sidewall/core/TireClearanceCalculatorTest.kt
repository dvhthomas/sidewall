package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TireClearanceCalculatorTest {

    @Test
    fun `calculates dry and mud max tire widths leaving 4mm and 6mm per side`() {
        val result = assertNotNull(TireClearanceCalculator.evaluate(46))
        assertEquals(46, result.measuredGapMm)
        assertEquals(38, result.maxDryTireWidthMm)
        assertEquals(34, result.maxMudTireWidthMm)
    }

    @Test
    fun `rejects null or out-of-range measurements`() {
        assertNull(TireClearanceCalculator.evaluate(null))
        assertNull(TireClearanceCalculator.evaluate(10))
        assertNull(TireClearanceCalculator.evaluate(250))
    }

    @Test
    fun `caps rim recommended tire width range by measured frame gap`() {
        val capped = TireClearanceCalculator.effectiveWidthRange(28..62, measuredGapMm = 46)
        assertEquals(28..38, capped)
    }

    @Test
    fun `leaves rim range unchanged when frame clearance is generous or unset`() {
        assertEquals(28..45, TireClearanceCalculator.effectiveWidthRange(28..45, measuredGapMm = null))
        assertEquals(28..45, TireClearanceCalculator.effectiveWidthRange(28..45, measuredGapMm = 70))
    }

    @Test
    fun `returns null when frame gap is narrower than rim minimum tire width`() {
        assertNull(TireClearanceCalculator.effectiveWidthRange(40..65, measuredGapMm = 42))
    }

    @Test
    fun `parses millimeter gap input within valid range`() {
        assertEquals(46, TireClearanceCalculator.parseGapToMm("46", ClearanceUnit.MM))
        assertEquals(47, TireClearanceCalculator.parseGapToMm(" 46.6 ", ClearanceUnit.MM))
        assertNull(TireClearanceCalculator.parseGapToMm("10", ClearanceUnit.MM))
        assertNull(TireClearanceCalculator.parseGapToMm("200", ClearanceUnit.MM))
        assertNull(TireClearanceCalculator.parseGapToMm("", ClearanceUnit.MM))
        assertNull(TireClearanceCalculator.parseGapToMm("abc", ClearanceUnit.MM))
    }

    @Test
    fun `converts decimal and fractional inch measurements to millimeters`() {
        assertEquals(44, TireClearanceCalculator.parseGapToMm("1.75", ClearanceUnit.INCHES))
        assertEquals(51, TireClearanceCalculator.parseGapToMm("2", ClearanceUnit.INCHES))
        assertEquals(44, TireClearanceCalculator.parseGapToMm("1 3/4", ClearanceUnit.INCHES))
        assertEquals(44, TireClearanceCalculator.parseGapToMm("1-3/4\"", ClearanceUnit.INCHES))
        assertEquals(54, TireClearanceCalculator.parseGapToMm("2 1/8", ClearanceUnit.INCHES))
        assertEquals(22, TireClearanceCalculator.parseGapToMm("7/8", ClearanceUnit.INCHES))
        assertNull(TireClearanceCalculator.parseGapToMm("0.5", ClearanceUnit.INCHES))
        assertNull(TireClearanceCalculator.parseGapToMm("1 3/0", ClearanceUnit.INCHES))
        assertNull(TireClearanceCalculator.parseGapToMm("7", ClearanceUnit.INCHES))
        assertNull(TireClearanceCalculator.parseGapToMm("-2", ClearanceUnit.INCHES))
    }
}
