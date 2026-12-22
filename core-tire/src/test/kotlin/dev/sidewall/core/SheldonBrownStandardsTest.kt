package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SheldonBrownStandardsTest {

    @Test
    fun `supports additional Sheldon Brown BSD standards via ETRTO and French codes`() {
        val cases = listOf(
            "28-520" to Pair(28, 520),
            "37-490" to Pair(37, 490),
            "550x35A" to Pair(35, 490),
            "45-587" to Pair(45, 587),
            "700x45D" to Pair(45, 587),
            "47-457" to Pair(47, 457),
            "32-369" to Pair(32, 369),
            "47-317" to Pair(47, 317)
        )
        for ((input, expected) in cases) {
            val analysis = SidewallParser.analyze(input)
            val tire = assertNotNull(analysis.primaryTire, "Expected $input to parse")
            assertEquals(expected.first, tire.widthMm, "Width mismatch for $input")
            assertEquals(expected.second, tire.bsdMm, "BSD mismatch for $input")
            assertTrue(analysis.tubeRecommendations.isNotEmpty(), "Expected tubes for $input")
        }
    }

    @Test
    fun `flags 24 x 1 1_8 trap between 520 mm and 540 mm`() {
        val analysis = SidewallParser.analyze("24 x 1 1/8")
        val tire = assertNotNull(analysis.primaryTire)
        assertEquals(520, tire.bsdMm)
        assertEquals(28, tire.widthMm)
        assertTrue(
            analysis.warnings.any { w ->
                w.severity == WarningSeverity.CAUTION &&
                    w.detail.contains("520") &&
                    w.detail.contains("540")
            },
            "Expected CAUTION warning contrasting 520 mm vs 540 mm, got: ${analysis.warnings}"
        )
    }

    @Test
    fun `parses unicode 24 x 1 1_8 fraction identically`() {
        val analysis = SidewallParser.analyze("24×1⅛")
        val tire = assertNotNull(analysis.primaryTire)
        assertEquals(520, tire.bsdMm)
        assertTrue(analysis.warnings.any { it.detail.contains("540") })
    }
}
