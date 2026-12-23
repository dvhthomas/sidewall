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

    // --- Round 2 Clean-Room Tester & Security Regressions ---

    @Test
    fun `rim stickers with spoke counts never hijack as confirmed tire width`() {
        val mavic = SidewallParser.analyze("MAVIC 700C 32H 622x19C")
        assertTrue(
            mavic.primaryTire == null || mavic.primaryTire!!.isEstimatedWidth,
            "32H spoke count must not become a confirmed 32mm tire: ${mavic.primaryTire}"
        )
        val mavicRim = RimMarkingParser.analyze("MAVIC 700C 32H 622x19C")
        assertEquals(622, mavicRim.rimSpec?.beadSeatDiameterMm)
        assertEquals(19, mavicRim.rimSpec?.innerRimWidthMm)
        assertTrue(RimMarkingParser.shouldPreferRimOverTire(mavic, mavicRim))

        val wtb = SidewallParser.analyze("WTB 650B 28H 584x25C")
        assertTrue(
            wtb.primaryTire == null || wtb.primaryTire!!.isEstimatedWidth,
            "28H spoke count must not become a confirmed 28mm tire: ${wtb.primaryTire}"
        )
        val wtbRim = RimMarkingParser.analyze("WTB 650B 28H 584x25C")
        assertEquals(584, wtbRim.rimSpec?.beadSeatDiameterMm)
        assertEquals(25, wtbRim.rimSpec?.innerRimWidthMm)
        assertTrue(RimMarkingParser.shouldPreferRimOverTire(wtb, wtbRim))
    }

    @Test
    fun `explicit rim stamps take precedence over diameter-only or estimated-width tire clues`() {
        val rimWithClass = listOf(
            "700C ETRTO 622x19C ALLOY 6061" to (622 to 19),
            "DT SWISS 29er 622x25C" to (622 to 25),
            "WTB 27.5 584x25C TCS" to (584 to 25)
        )
        for ((raw, expected) in rimWithClass) {
            val tire = SidewallParser.analyze(raw)
            val rim = RimMarkingParser.analyze(raw)
            assertEquals(expected.first, rim.rimSpec?.beadSeatDiameterMm, "Rim BSD failed for '$raw'")
            assertEquals(expected.second, rim.rimSpec?.innerRimWidthMm, "Rim width failed for '$raw'")
            assertTrue(
                RimMarkingParser.shouldPreferRimOverTire(tire, rim),
                "Explicit rim stamp '$raw' should take precedence over ${tire.primaryTire}"
            )
        }

        // Concrete tire width alongside recommended rim note MUST keep the tire
        val tirePlusRimNote = "37-622 FIT ON 622x19C RIM"
        assertFalse(
            RimMarkingParser.shouldPreferRimOverTire(
                SidewallParser.analyze(tirePlusRimNote),
                RimMarkingParser.analyze(tirePlusRimNote)
            )
        )
    }

    @Test
    fun `space-separated PSI ranges and non-metric units never hallucinate 27_5 tire`() {
        val traps = listOf(
            "MIN 27.5 MAX 45 PSI",
            "27.5 MAX 50 PSI",
            "MAX 27.5 LBS",
            "GRADE 27.5%",
            "27.5 OZ"
        )
        for (raw in traps) {
            assertNull(SidewallParser.analyze(raw).primaryTire, "False positive 27.5 tire on '$raw'")
        }
        val psiParsed = SidewallParser.analyze("MIN 27.5 MAX 45 PSI").pressure
        assertEquals(28, psiParsed?.minPsi)
        assertEquals(45, psiParsed?.maxPsi)
    }

    @Test
    fun `remaining OCR noise patterns recover cleanly`() {
        assertEquals(Pair(28, 622), SidewallParser.analyze("7OOc 28mm").primaryTire?.let { it.widthMm to it.bsdMm })
        assertEquals(622, SidewallParser.analyze("7OOC").primaryTire?.bsdMm)
        assertEquals(559, SidewallParser.analyze("26xl.75").primaryTire?.bsdMm)
        assertEquals(590, SidewallParser.analyze("26 x l-3/8").primaryTire?.bsdMm)
        assertEquals(203, SidewallParser.analyze("12-1/2 x 2-1/4").primaryTire?.bsdMm)
    }

    @Test
    fun `space-separated alphanumeric model codes do not false-positive as fuzzy ETRTO`() {
        assertNull(SidewallParser.analyze("MODEL 25 S07").primaryTire)
        assertNull(SidewallParser.analyze("SERIES 28 G22").primaryTire)
        // Explicit delimiter OCR repair and pure-digit space-separated ETRTO still work
        assertEquals(Pair(52, 559), SidewallParser.analyze("52-SS9").primaryTire?.let { it.widthMm to it.bsdMm })
        assertEquals(Pair(47, 559), SidewallParser.analyze("47 559").primaryTire?.let { it.widthMm to it.bsdMm })
    }

    @Test
    fun `concrete width drops estimated default-width duplicate for the same BSD`() {
        val a700 = SidewallParser.analyze("700c 38")
        assertEquals("38-622", a700.primaryTire?.etrtoCode)
        assertTrue(a700.alternateTires.none { it.isEstimatedWidth && it.bsdMm == 622 })

        val a650 = SidewallParser.analyze("650B 47")
        assertEquals("47-584", a650.primaryTire?.etrtoCode)
        assertTrue(a650.alternateTires.none { it.isEstimatedWidth && it.bsdMm == 584 })
    }

    @Test
    fun `RimSpec preserves hookless TSS and TC rim profile suffixes instead of forcing C`() {
        assertEquals("622×25TSS", RimMarkingParser.analyze("622x25TSS").rimSpec?.etrtoRimCode)
        assertEquals("622×21TC", RimMarkingParser.analyze("622x21TC").rimSpec?.etrtoRimCode)
        assertEquals("622×19C", RimMarkingParser.analyze("622x19C").rimSpec?.etrtoRimCode)
        assertEquals("559×21", RimMarkingParser.analyze("559-21").rimSpec?.etrtoRimCode)
    }

    @Test
    fun `covers WheelSpecRecord etrtoCode and MechanicCardFormatter edge branches`() {
        val withWidth = WheelSpecRecord(
            position = WheelPosition.FRONT,
            etrtoWidthMm = 37,
            bsdMm = 622,
            sourceMarking = "37-622",
            valveType = ValveType.PRESTA,
            pressureSummary = "50–70 PSI"
        )
        assertEquals("37-622", withWidth.etrtoCode)
        val withoutWidth = WheelSpecRecord(
            position = WheelPosition.REAR,
            etrtoWidthMm = null,
            bsdMm = 622,
            innerRimWidthMm = 25,
            widthConfirmed = false,
            sourceMarking = "622x25TSS",
            valveType = ValveType.SCHRADER
        )
        assertNull(withoutWidth.etrtoCode)

        val bike = BikeProfile(
            id = "b-edge",
            name = "Gravel Bike",
            wheels = listOf(withWidth, withoutWidth),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )
        val frontCard = MechanicCardFormatter.fromBikeWheel(bike, withWidth)
        assertEquals("Gravel Bike — Front Wheel", frontCard.title)
        assertTrue(frontCard.shopChecklistLines.any { it.contains("50–70 PSI") })

        val rearCard = MechanicCardFormatter.fromBikeWheel(bike, withoutWidth)
        assertEquals("Gravel Bike — Rear Wheel", rearCard.title)
        assertTrue(rearCard.secondaryLabel.contains("622×25TSS"))

        // Empty analysis / empty rim / single-bound pressure formatting branches
        val emptyTireCard = MechanicCardFormatter.fromSidewallAnalysis(SidewallParser.analyze("NO SIZE"), ValveType.PRESTA, "")
        assertEquals("Tire & Tube Card", emptyTireCard.title)
        assertFalse(emptyTireCard.widthConfirmed)

        val emptyRimCard = MechanicCardFormatter.fromRimAnalysis(RimMarkingParser.analyze("NO RIM"), ValveType.UNKNOWN, "   ")
        assertEquals("Wheel Rim Card", emptyRimCard.title)
        assertFalse(emptyRimCard.widthConfirmed)

        assertNull(MechanicCardFormatter.formatPressure(null))
        assertEquals(
            "Max 65 PSI (4.5 BAR)",
            MechanicCardFormatter.formatPressure(PressureRating(null, 65, null, 4.5, "65 PSI"))
        )
        assertEquals(
            "Max 40 PSI (2.8 BAR)",
            MechanicCardFormatter.formatPressure(PressureRating(40, null, 2.8, null, "40 PSI"))
        )
        assertNull(MechanicCardFormatter.formatPressure(PressureRating(null, null, null, null, "")))

        // Heuristic slang decimal branches (24", 20") + OCR repair letters (O, I, G, q)
        assertEquals(507, SidewallParser.analyze("24\" 1.95").primaryTire?.bsdMm)
        assertEquals(406, SidewallParser.analyze("20\" 2.10").primaryTire?.bsdMm)
        assertEquals(Pair(28, 622), SidewallParser.analyze("28-G22").primaryTire?.let { it.widthMm to it.bsdMm })
        assertEquals(Pair(50, 559), SidewallParser.analyze("5O-55q").primaryTire?.let { it.widthMm to it.bsdMm })
    }

    @Test
    fun `resolveTireOrRim drops a diameter-only tire guess when a rim stamp is present`() {
        val text = "MAVIC 700C 32H 622x19C"
        val reading = RimMarkingParser.resolveTireOrRim(SidewallParser.analyze(text), text)
        assertNull(reading.analysis.primaryTire)
        assertEquals(622, reading.rim?.rimSpec?.beadSeatDiameterMm)
    }

    @Test
    fun `resolveTireOrRim keeps a real tire size and reports no rim`() {
        val text = "Vittoria Corsa 700x23C 23-622"
        val reading = RimMarkingParser.resolveTireOrRim(SidewallParser.analyze(text), text)
        assertEquals(622, reading.analysis.primaryTire?.bsdMm)
        assertNull(reading.rim)
    }

    @Test
    fun `mold codes shaped like sizes are not rim stamps`() {
        assertEquals(false, RimMarkingParser.analyze("UB-622-19").hasRimSize)
    }

    @Test
    fun `rim stamp without a letter suffix is read`() {
        assertEquals(622, RimMarkingParser.analyze("ETRTO 622-19").rimSpec?.beadSeatDiameterMm)
    }
}
