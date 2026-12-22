package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MessySidewallHeuristicsTest {

    @Test
    fun `recovers OCR-garbled ETRTO digits and non-standard separators`() {
        val cases = listOf(
            "MAXXIS 52-SS9 NYLON" to Pair(52, 559),
            "37-62Z MARATHON" to Pair(37, 622),
            "47 559 SCHWALBE" to Pair(47, 559),
            "40.622 GRAVEL" to Pair(40, 622),
            "28:622 ROAD" to Pair(28, 622),
            "37_622 TOURING" to Pair(37, 622)
        )
        for ((raw, expected) in cases) {
            val res = SidewallParser.analyze(raw)
            val tire = assertNotNull(res.primaryTire, "Expected heuristic recovery for: $raw")
            assertEquals(expected.first, tire.widthMm, "Width mismatch for: $raw")
            assertEquals(expected.second, tire.bsdMm, "BSD mismatch for: $raw")
            assertEquals(MatchConfidence.HEURISTIC, tire.confidence, "Expected HEURISTIC confidence for: $raw")
            assertTrue(res.tubeRecommendations.isNotEmpty())
        }
    }

    @Test
    fun `parses messy bike-slang, hyphenated fractions, and missing-x formats`() {
        val cases = listOf(
            "700c 28mm" to Pair(28, 622),
            "700C x 38" to Pair(38, 622),
            "650B x 47" to Pair(47, 584),
            "650b 42mm" to Pair(42, 584),
            "29er 2.25" to Pair(57, 622),
            "29er x 2.4" to Pair(61, 622),
            "27.5er 2.35" to Pair(60, 584),
            "26\" 1.95" to Pair(50, 559),
            "26x1-3/8" to Pair(37, 590),
            "28 x 1-1/2" to Pair(40, 635),
            "27x1-1/4" to Pair(32, 630)
        )
        for ((raw, expected) in cases) {
            val res = SidewallParser.analyze(raw)
            val tire = assertNotNull(res.primaryTire, "Expected messy-format match for: $raw")
            assertEquals(expected.first, tire.widthMm, "Width mismatch for: $raw")
            assertEquals(expected.second, tire.bsdMm, "BSD mismatch for: $raw")
            assertTrue(res.tubeRecommendations.isNotEmpty())
        }
    }

    @Test
    fun `infers diameter-only fallback when only wheel class slang is visible`() {
        val r29 = SidewallParser.analyze("MAXXIS MINION DHF 29er EXO TR")
        val tire29 = assertNotNull(r29.primaryTire)
        assertEquals(622, tire29.bsdMm)
        assertTrue(tire29.isEstimatedWidth)
        assertEquals(MatchConfidence.DIAMETER_ONLY, tire29.confidence)
        assertTrue(r29.tubelessMarkingDetected)
        assertTrue(r29.warnings.any { it.title.contains("Tubeless", ignoreCase = true) })
        assertTrue(r29.warnings.any { it.title.contains("width", ignoreCase = true) })

        val r275 = SidewallParser.analyze("SCHWALBE NOBBY NIC 27.5 TUBELESS")
        val tire275 = assertNotNull(r275.primaryTire)
        assertEquals(584, tire275.bsdMm)
        assertEquals(MatchConfidence.DIAMETER_ONLY, tire275.confidence)
        assertTrue(r275.tubelessMarkingDetected)
    }

    @Test
    fun `does not flag tubeless on standard clincher tires`() {
        val standard = SidewallParser.analyze("37-622 700x35C MARATHON")
        assertEquals(false, standard.tubelessMarkingDetected)
    }

    @Test
    fun `never hallucinates from pressure or model numbers during heuristic recovery`() {
        assertNull(SidewallParser.analyze("MAX 29 PSI 2.0 BAR TUBELESS").primaryTire)
        assertNull(SidewallParser.analyze("CONTINENTAL GRAND PRIX 5000 BLACKCHILI").primaryTire)
        assertNull(SidewallParser.analyze("UB-64-2 ROTATION -> NYLON 60 TPI").primaryTire)
        assertNull(SidewallParser.analyze("ALLOY 6061-T6 7005 ERD 599").primaryTire)
    }

    @Test
    fun `pluggable TireTextInterpreter defaults to heuristic SidewallParser`() {
        val interpreter: TireTextInterpreter = HeuristicTireTextInterpreter()
        val res = interpreter.interpret("29er 2.25 MAX 50 PSI")
        assertEquals(622, res.primaryTire?.bsdMm)
        assertEquals(57, res.primaryTire?.widthMm)
    }
}
