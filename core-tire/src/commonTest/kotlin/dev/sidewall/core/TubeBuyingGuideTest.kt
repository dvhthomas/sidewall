package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TubeBuyingGuideTest {

    @Test
    fun `700x35C in Imperial mode keeps real 700c shelf labels and ranks sweet spot first`() {
        val analysis = SidewallParser.analyze("CONTINENTAL 35-622 700x35C")
        val tire = requireNotNull(analysis.primaryTire)

        val guide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = ValveType.PRESTA,
            preferredSystem = MeasurementSystem.IMPERIAL
        )

        assertTrue(guide.askForLine.contains("700 × 28–38c"), "Expected best-fit box range 700 × 28–38c in askForLine: ${guide.askForLine}")
        assertTrue(guide.askForLine.contains("Presta"), "Expected Presta in askForLine: ${guide.askForLine}")
        assertTrue(guide.askForLine.contains("40–48 mm"), "Expected stem length in askForLine: ${guide.askForLine}")

        assertTrue(guide.anyBoxRule.contains("35-622"), "Expected ETRTO check in anyBoxRule: ${guide.anyBoxRule}")
        assertTrue(guide.anyBoxRule.contains("700c"), "Expected 700c in anyBoxRule: ${guide.anyBoxRule}")

        assertTrue(guide.options.size >= 2, "Expected at least 2 options: ${guide.options}")
        val first = guide.options[0]
        val second = guide.options[1]

        // Real shelf label — never fake "28 × 1.1–1.5\""
        assertEquals("700 × 28–38c", first.primaryBoxLabel)
        assertEquals("28/38-622", first.etrtoRange)
        assertTrue(first.isBestFit, "35 mm sits in middle of 28-38c so it should be Best fit")
        assertEquals("Best fit", first.fitBadge)

        assertEquals("700 × 35–45c", second.primaryBoxLabel)
        assertEquals("35/45-622", second.etrtoRange)
        assertFalse(second.isBestFit, "35 mm is right on bottom edge of 35-45c so it should be Also fits")
        assertEquals("Also fits", second.fitBadge)

        // Brand codes adapt to Presta (SV17)
        assertTrue(guide.commonCodes.any { it.contains("SV17") }, "Expected Schwalbe SV17: ${guide.commonCodes}")
        assertTrue(guide.commonCodes.any { it.contains("Tour 28 All") }, "Expected Continental Tour 28 All: ${guide.commonCodes}")

        // Imperial 700c gets the 28x1 1/2 (635mm) buying caution
        val caution = requireNotNull(guide.buyingCaution)
        assertTrue(caution.contains("635"), "Expected 635 mm caution: $caution")
    }

    @Test
    fun `700x37C with Schrader valve asks for best-fit tube box range rather than single tire width`() {
        val analysis = SidewallParser.analyze("37-622 700x37C")
        val tire = requireNotNull(analysis.primaryTire)

        val guide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = ValveType.SCHRADER,
            preferredSystem = MeasurementSystem.FRENCH
        )

        assertEquals("700 × 35–45c", guide.options.first().primaryBoxLabel)
        assertTrue(guide.options.first().isBestFit)
        assertEquals("700 × 35–45c Schrader tube", guide.askForLine)
    }

    @Test
    fun `700x35C with Schrader valve switches Schwalbe code to AV17 and gives Schrader stem guidance`() {
        val analysis = SidewallParser.analyze("35-622")
        val tire = requireNotNull(analysis.primaryTire)

        val guide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = ValveType.SCHRADER,
            preferredSystem = MeasurementSystem.FRENCH
        )

        assertTrue(guide.askForLine.contains("700 × 28–38c"), "Expected best-fit box range in askForLine: ${guide.askForLine}")
        assertTrue(guide.askForLine.contains("Schrader"), "Expected Schrader in askForLine: ${guide.askForLine}")
        assertTrue(guide.valveStemGuidance.contains("Schrader", ignoreCase = true))
        assertTrue(guide.commonCodes.any { it.contains("AV17") }, "Expected Schwalbe AV17: ${guide.commonCodes}")
        assertNull(guide.buyingCaution, "French mode should not show Imperial 28-inch caution")
    }

    @Test
    fun `700x35C with UNKNOWN valve prompts to check valve and shows both SV and AV codes`() {
        val analysis = SidewallParser.analyze("35-622")
        val tire = requireNotNull(analysis.primaryTire)

        val guide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = ValveType.UNKNOWN,
            preferredSystem = MeasurementSystem.FRENCH
        )

        assertTrue(guide.askForLine.contains("check valve", ignoreCase = true))
        assertTrue(guide.valveStemGuidance.contains("Presta or Schrader", ignoreCase = true))
        assertTrue(guide.commonCodes.any { it.contains("SV17") && it.contains("AV17") }, "Expected SV17/AV17: ${guide.commonCodes}")
    }

    @Test
    fun `29er MTB tire uses 29 inch shelf labels and SV19 code`() {
        val analysis = SidewallParser.analyze("57-622 29x2.25")
        val tire = requireNotNull(analysis.primaryTire)

        val guide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = ValveType.PRESTA,
            preferredSystem = MeasurementSystem.IMPERIAL
        )

        assertTrue(guide.askForLine.contains("29 ×"), "Expected 29 in askForLine: ${guide.askForLine}")
        assertEquals("29 × 2.10–2.40", guide.options.first().primaryBoxLabel)
        assertTrue(guide.options.first().isBestFit)
        assertTrue(guide.commonCodes.any { it.contains("SV19") }, "Expected Schwalbe SV19: ${guide.commonCodes}")
    }

    @Test
    fun `26 inch decimal MTB tire warns against fractional 590mm tubes and includes AV13`() {
        val analysis = SidewallParser.analyze("50-559 26x1.95")
        val tire = requireNotNull(analysis.primaryTire)

        val guide = TubeBuyingGuideBuilder.forTire(
            tire = tire,
            recommendations = analysis.tubeRecommendations,
            valveType = ValveType.SCHRADER,
            preferredSystem = MeasurementSystem.IMPERIAL
        )

        assertEquals("26 × 1.75–2.125", guide.options.first().primaryBoxLabel)
        assertTrue(guide.commonCodes.any { it.contains("AV13") }, "Expected Schwalbe AV13: ${guide.commonCodes}")
        val caution = requireNotNull(guide.buyingCaution)
        assertTrue(caution.contains("590"))
    }

    @Test
    fun `rim-only buying guide marks options as possible fits and asks to confirm tire width`() {
        val rimAnalysis = RimMarkingParser.analyze("622x19C")
        val rim = requireNotNull(rimAnalysis.rimSpec)

        val guide = TubeBuyingGuideBuilder.forRim(
            rim = rim,
            recommendations = rimAnalysis.tubeRecommendations,
            valveType = ValveType.PRESTA
        )

        assertTrue(guide.askForLine.contains("confirm tire width", ignoreCase = true))
        assertTrue(guide.anyBoxRule.contains("622"))
        assertTrue(guide.options.isNotEmpty())
        assertTrue(guide.options.all { !it.isBestFit && it.fitBadge == "Possible fit" })
    }

    @Test
    fun `MechanicCardFormatter attaches tubeBuyingGuide and keeps real shelf labels in Imperial`() {
        val analysis = SidewallParser.analyze("35-622 700x35C")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            bikeName = "Green public townie",
            preferredSystem = MeasurementSystem.IMPERIAL
        )

        val guide = requireNotNull(card.tubeBuyingGuide)
        assertEquals("700 × 28–38c", card.tubeBoxLabels.first())
        assertEquals("700 × 28–38c", guide.options.first().primaryBoxLabel)
        assertTrue(card.shopChecklistLines.any { it.contains("Ask for:") })
    }

    @Test
    fun `valve stem guidance uses plain English without aero jargon and exposes 3 rim depth tiers`() {
        val prestaGuidance = TubeBuyingGuideBuilder.valveStemGuidance(ValveType.PRESTA)
        assertFalse(prestaGuidance.contains("aero", ignoreCase = true), "Avoid aero jargon: $prestaGuidance")
        assertTrue(prestaGuidance.contains("tall", ignoreCase = true) || prestaGuidance.contains("deep", ignoreCase = true))

        assertTrue(TireStandards.valveGuide.none { it.tip.contains("aero", ignoreCase = true) })

        val tiers = TubeBuyingGuideBuilder.rimDepthGuide
        assertEquals(3, tiers.size)
        assertEquals("40–48 mm stem", tiers[0].recommendedStem)
        assertEquals("60 mm stem", tiers[1].recommendedStem)
        assertEquals("80 mm stem", tiers[2].recommendedStem)
    }

    @Test
    fun `Presta valve stem guidance uses plain language instead of deep aero jargon`() {
        val guidance = TubeBuyingGuideBuilder.valveStemGuidance(ValveType.PRESTA)
        assertFalse(guidance.contains("deep aero", ignoreCase = true), "Avoid 'deep aero' jargon: $guidance")
        assertTrue(guidance.contains("40–48 mm"), "Expected standard stem range: $guidance")
        assertTrue(guidance.contains("60–80 mm"), "Expected taller rim stem range: $guidance")
    }
}
