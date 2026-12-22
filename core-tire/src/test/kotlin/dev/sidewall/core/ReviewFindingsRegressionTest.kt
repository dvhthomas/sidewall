package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReviewFindingsRegressionTest {

    @Test
    fun `wheel rim stamps without C suffix are not hijacked as tires by SidewallParser`() {
        val rimInputs = listOf("584×25", "ETRTO 584x25", "622x23", "559-25", "559x45")
        for (raw in rimInputs) {
            assertNull(
                SidewallParser.analyze(raw).primaryTire,
                "SidewallParser must not hijack rim marking '$raw' as a tire"
            )
            assertNotNull(
                RimMarkingParser.analyze(raw).rimSpec,
                "RimMarkingParser should decode '$raw'"
            )
        }
    }

    @Test
    fun `modern ISO 5775 rim suffixes TC, TSS, and mm parse cleanly`() {
        assertEquals(21, RimMarkingParser.analyze("622x21TC").rimSpec?.innerRimWidthMm)
        assertEquals(25, RimMarkingParser.analyze("622x25TSS").rimSpec?.innerRimWidthMm)
        assertEquals(19, RimMarkingParser.analyze("622x19mm").rimSpec?.innerRimWidthMm)
    }

    @Test
    fun `decimal PSI and measurement units never hallucinate 27_5 tire`() {
        val traps = listOf("MAX 27.5 PSI", "27.5 PSI", "MIN 27.5 - MAX 45 PSI", "27.5 mm")
        for (raw in traps) {
            assertNull(SidewallParser.analyze(raw).primaryTire, "False positive on '$raw'")
        }
    }

    @Test
    fun `RimMarkingParser rejects pressure ranges and mold codes`() {
        val traps = listOf(
            "MAX 584/85 PSI",
            "590-85 PSI",
            "451-65 PSI",
            "355-50 PSI",
            "UB-622-19",
            "K-559-21"
        )
        for (raw in traps) {
            assertNull(RimMarkingParser.analyze(raw).rimSpec, "Rim false positive on '$raw'")
        }
    }

    @Test
    fun `fromBikeWheel preserves sizing trap warnings on saved fractional tires`() {
        val bike = BikeProfile(
            id = "b-trap",
            name = "Vintage Bike",
            wheels = listOf(
                WheelSpecRecord(
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = 28,
                    bsdMm = 520,
                    widthConfirmed = true,
                    sourceMarking = "24 × 1 1/8",
                    valveType = ValveType.PRESTA
                )
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, bike.wheels.first())
        assertTrue(
            card.warnings.any { it.detail.contains("520") && it.detail.contains("540") },
            "Expected saved 24 x 1 1/8 trap warning to be preserved, got: ${card.warnings}"
        )
    }

    @Test
    fun `fromBikeWheel does not fabricate 19mm rim for diameter-only saved tire and preserves pressure`() {
        val bike = BikeProfile(
            id = "b-29er",
            name = "Trail Bike",
            wheels = listOf(
                WheelSpecRecord(
                    position = WheelPosition.BOTH,
                    etrtoWidthMm = 54,
                    bsdMm = 622,
                    innerRimWidthMm = null,
                    widthConfirmed = false,
                    sourceMarking = "29er",
                    valveType = ValveType.PRESTA,
                    pressureSummary = "35–50 PSI"
                )
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val card = MechanicCardFormatter.fromBikeWheel(bike, bike.wheels.first())
        assertFalse(card.widthConfirmed)
        assertFalse(card.secondaryLabel.contains("19C"), "Must not invent 19mm rim: ${card.secondaryLabel}")
        assertEquals("35–50 PSI", card.pressureLabel)
    }

    @Test
    fun `recovers lowercase b, uppercase Q, and l or I OCR confusions in decimal and fractional sizes`() {
        assertEquals(Pair(47, 559), SidewallParser.analyze("47-55Q").primaryTire?.let { it.widthMm to it.bsdMm })
        assertEquals(Pair(82, 559), SidewallParser.analyze("b2-559").primaryTire?.let { it.widthMm to it.bsdMm })
        assertEquals(559, SidewallParser.analyze("26 x l.75").primaryTire?.bsdMm)
        assertEquals(559, SidewallParser.analyze("26 x I.90").primaryTire?.bsdMm)
        assertEquals(590, SidewallParser.analyze("26 x l 3/8").primaryTire?.bsdMm)
        assertEquals(559, SidewallParser.analyze("26 x 2.OO").primaryTire?.bsdMm)
    }

    @Test
    fun `parses imperial forms of additional Sheldon Brown standards`() {
        assertEquals(317, SidewallParser.analyze("16 x 1 3/4").primaryTire?.bsdMm)
        assertEquals(490, SidewallParser.analyze("22 x 1 3/8").primaryTire?.bsdMm)
        assertEquals(457, SidewallParser.analyze("22 x 1.75").primaryTire?.bsdMm)
        assertEquals(369, SidewallParser.analyze("17 x 1 1/4").primaryTire?.bsdMm)
    }
}
