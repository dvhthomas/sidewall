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
        assertEquals(LiveScanHint.TextSpotted, LiveScanEvaluator.evaluate("HELLO WORLD"))
        assertEquals(
            LiveScanHint.NonSizeBikeText(ScanTarget.TIRE_OR_RIM),
            LiveScanEvaluator.evaluate("CONTINENTAL GRAND PRIX")
        )

        val tireHint = LiveScanEvaluator.evaluate("28-622 700x28C")
        assertTrue(tireHint is LiveScanHint.SizeLocked)
        assertEquals("28-622", tireHint.displayLabel)

        val rimHint = LiveScanEvaluator.evaluate("ETRTO 622x19C")
        assertTrue(rimHint is LiveScanHint.SizeLocked)
        assertEquals("622×19C", rimHint.displayLabel)
    }

    @Test
    fun `detects rim mode false positives and bike non-size text and steady no-size progression`() {
        val tracker = LiveScanTracker()

        // Generic text transitions from TextSpotted to NoSizeInFrame after consecutive frames
        assertEquals(LiveScanHint.TextSpotted, tracker.onFrame("ABCDEF", ScanTarget.RIM_STICKER))
        assertEquals(LiveScanHint.TextSpotted, tracker.onFrame("ABCDEF", ScanTarget.RIM_STICKER))
        assertEquals(LiveScanHint.NoSizeInFrame, tracker.onFrame("ABCDEF", ScanTarget.RIM_STICKER))

        // Bike/rim non-size sticker (e.g. Andra 29 DISC safety sticker) is called out immediately
        assertEquals(
            LiveScanHint.NonSizeBikeText(ScanTarget.RIM_STICKER),
            tracker.onFrame("Andra 29 DISC for safety: www.ryde.nl/instructions", ScanTarget.RIM_STICKER)
        )

        // Tire size in rim mode is flagged as wrong target instead of locking as a rim
        val wrongTarget = tracker.onFrame("50-622 MARATHON ALMOTION", ScanTarget.RIM_STICKER)
        assertTrue(wrongTarget is LiveScanHint.WrongTargetSize)
        assertEquals("50-622", wrongTarget.detectedLabel)
        assertEquals(ScanTarget.RIM_STICKER, wrongTarget.target)

        // Actual rim stamp locks cleanly and resets consecutive non-size counter
        val rimLock = tracker.onFrame("RYDE 29C x 622", ScanTarget.RIM_STICKER)
        assertTrue(rimLock is LiveScanHint.SizeLocked)
        assertEquals("622×29C", rimLock.displayLabel)

        // After a lock, generic text starts fresh at TextSpotted again
        assertEquals(LiveScanHint.TextSpotted, tracker.onFrame("XYZ", ScanTarget.RIM_STICKER))

        // Switching target resets consecutive counter
        assertEquals(LiveScanHint.TextSpotted, tracker.onFrame("XYZ", ScanTarget.TIRE_OR_RIM))
        tracker.reset()
        assertEquals(LiveScanHint.Idle, tracker.onFrame("   ", ScanTarget.TIRE_OR_RIM))
    }

    @Test
    fun `formats live scan pill copy without hold steady and explains rim capture misses`() {
        val allHints = listOf(
            LiveScanHint.TextSpotted,
            LiveScanHint.NoSizeInFrame,
            LiveScanHint.NonSizeBikeText(ScanTarget.RIM_STICKER),
            LiveScanHint.NonSizeBikeText(ScanTarget.TIRE_OR_RIM),
            LiveScanHint.WrongTargetSize("50-622", ScanTarget.RIM_STICKER),
            LiveScanHint.SizeLocked("622×21C", "622x21C")
        )
        for (target in ScanTarget.entries) {
            assertNull(LiveScanHintFormatter.pillText(LiveScanHint.Idle, target))
            for (hint in allHints) {
                val text = assertNotNull(LiveScanHintFormatter.pillText(hint, target))
                assertFalse(text.contains("hold steady", ignoreCase = true))
            }
        }

        assertTrue(
            LiveScanEvaluator.rimCaptureMissMessage("50-622 MARATHON")
                .contains("tire size", ignoreCase = true)
        )
        assertTrue(
            LiveScanEvaluator.rimCaptureMissMessage("Andra 29 DISC www.ryde.nl")
                .contains("no rim size", ignoreCase = true)
        )
        assertTrue(
            LiveScanEvaluator.rimCaptureMissMessage("random text")
                .contains("type it", ignoreCase = true)
        )

        assertTrue(LiveScanHintFormatter.cameraTip(ScanTarget.RIM_STICKER, torchOn = false).contains("rim sticker", ignoreCase = true))
        assertTrue(LiveScanHintFormatter.cameraTip(ScanTarget.RIM_STICKER, torchOn = true).contains("glare", ignoreCase = true))
        assertTrue(LiveScanHintFormatter.cameraTip(ScanTarget.TIRE_OR_RIM, torchOn = false).contains("tire text", ignoreCase = true))
        assertTrue(LiveScanHintFormatter.cameraTip(ScanTarget.TIRE_OR_RIM, torchOn = true).contains("rakes sideways", ignoreCase = true))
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

    @Test
    fun `includes valve diameter scale in VLM prompt and gates framing guidance on VLM capability`() {
        val prompt = ValveClassificationParser.CLASSIFY_VALVE_PROMPT
        assertTrue(prompt.contains("scale", ignoreCase = true))
        assertTrue(prompt.contains("8mm", ignoreCase = true))
        assertTrue(prompt.contains("6mm", ignoreCase = true))

        val vlmGuidance = ValveClassificationParser.valvePhotoGuidance(hasCapableVlm = true)
        assertTrue(vlmGuidance.contains("stem length", ignoreCase = true))
        assertTrue(vlmGuidance.contains("scale", ignoreCase = true))

        val ocrOnlyGuidance = ValveClassificationParser.valvePhotoGuidance(hasCapableVlm = false)
        assertTrue(ocrOnlyGuidance.contains("bike shop", ignoreCase = true))
        assertFalse(ocrOnlyGuidance.contains("estimate", ignoreCase = true))
    }
}
