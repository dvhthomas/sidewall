package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SidewallScanWorkflowTest {

    @Test
    fun `sanitizes VLM sentinel output and merges non-blank transcripts`() {
        assertTrue(SidewallPrompts.promptText().contains("ETRTO"))
        assertEquals("", SidewallPrompts.sanitizeModelOutput("NO_SIZE_VISIBLE"))
        assertEquals("45-70 PSI", SidewallPrompts.sanitizeModelOutput("no_size_visible\n45-70 PSI"))
        assertEquals("28-622", SidewallPrompts.sanitizeModelOutput("  28-622  "))
        assertEquals("28-622\n700x28C", SidewallPrompts.mergeTranscripts("28-622", "   ", "700x28C"))
    }

    @Test
    fun `validates local model import guardrails`() {
        val oneGb = 1L shl 30
        assertNull(ModelImportRules.rejectionReason(oneGb, 3 * oneGb))
        assertNull(ModelImportRules.rejectionReason(null, 3 * oneGb))
        assertNotNull(ModelImportRules.rejectionReason(1024, 3 * oneGb))
        assertNotNull(ModelImportRules.rejectionReason(5 * oneGb, 50 * oneGb))
        assertNotNull(ModelImportRules.rejectionReason(oneGb, oneGb))
    }

    @Test
    fun `evaluates live viewfinder hints for idle text-only tire lock and rim lock`() {
        assertEquals(LiveScanHint.Idle, LiveScanEvaluator.evaluate("   "))
        assertEquals(LiveScanHint.TextSpotted, LiveScanEvaluator.evaluate("CONTINENTAL GRAND PRIX"))

        val tireHint = LiveScanEvaluator.evaluate("28-622 700x28C")
        assertTrue(tireHint is LiveScanHint.SizeLocked)
        assertEquals("28-622", tireHint.displayLabel)

        val rimHint = LiveScanEvaluator.evaluate("ETRTO 622x19C")
        assertTrue(rimHint is LiveScanHint.SizeLocked)
        assertEquals("622×19C", rimHint.displayLabel)
    }

    @Test
    fun `scores canonical benchmark fixtures with width tolerance and negative cases`() {
        val positive = CanonicalFixture(
            id = "pos",
            file = "a.jpg",
            difficulty = "easy",
            style = "printed",
            visibleText = "28-622",
            expectedIsoWidthMm = 28,
            expectedIsoBsdMm = 622,
            expectedPressurePsiMax = null,
            notes = ""
        )
        assertTrue(FixtureBenchmarkEvaluator.matches(positive, SidewallParser.analyze("28-622")))
        assertTrue(FixtureBenchmarkEvaluator.matches(positive, SidewallParser.analyze("30-622")))
        assertFalse(FixtureBenchmarkEvaluator.matches(positive, SidewallParser.analyze("35-622")))
        assertFalse(FixtureBenchmarkEvaluator.matches(positive, SidewallParser.analyze("28-584")))

        val negative = positive.copy(id = "neg", expectedIsoWidthMm = null, expectedIsoBsdMm = null)
        assertTrue(FixtureBenchmarkEvaluator.matches(negative, SidewallParser.analyze("29 PSI")))
        assertFalse(FixtureBenchmarkEvaluator.matches(negative, SidewallParser.analyze("28-622")))
    }

    @Test
    fun `maps tire and rim scan results to WheelSpecRecord and MechanicCardModel`() {
        val tireAnalysis = SidewallParser.analyze("37-622 50-85 PSI")
        val tireWheel = assertNotNull(
            ScanResultMapper.toWheelSpec(
                analysis = tireAnalysis,
                rimAnalysis = null,
                position = WheelPosition.FRONT,
                valveType = ValveType.PRESTA,
                wheelLabel = "  Commuter  "
            )
        )
        assertEquals("Commuter", tireWheel.label)
        assertEquals("37-622", tireWheel.etrtoCode)
        assertEquals(ValveType.PRESTA, tireWheel.valveType)
        assertTrue(tireWheel.widthConfirmed)

        val rimOnly = RimMarkingParser.analyze("622x19C")
        val rimWheel = assertNotNull(
            ScanResultMapper.toWheelSpec(
                analysis = null,
                rimAnalysis = rimOnly,
                position = WheelPosition.REAR,
                valveType = ValveType.SCHRADER
            )
        )
        assertNull(rimWheel.etrtoWidthMm)
        assertEquals(622, rimWheel.bsdMm)
        assertEquals(19, rimWheel.innerRimWidthMm)
        assertFalse(rimWheel.widthConfirmed)

        assertNull(ScanResultMapper.toWheelSpec(null, null, WheelPosition.BOTH, ValveType.UNKNOWN))

        assertNotNull(ScanResultMapper.toMechanicCard(tireAnalysis, null, ValveType.PRESTA))
        assertNotNull(ScanResultMapper.toMechanicCard(null, rimOnly, ValveType.SCHRADER))
        assertNotNull(ScanResultMapper.toMechanicCard(SidewallParser.analyze("no size"), null, ValveType.UNKNOWN))
        assertNull(ScanResultMapper.toMechanicCard(null, null, ValveType.UNKNOWN))
    }
}
