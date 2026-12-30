package dev.sidewall.core

import kotlin.math.abs

/**
 * Shared on-device VLM prompt and transcript post-processing used by Android (Gemini Nano,
 * LiteRT-LM, ML Kit OCR) and iOS (Apple Vision / CoreML / LiteRT-LM).
 */
object SidewallPrompts {

    const val NO_SIZE_SENTINEL: String = "NO_SIZE_VISIBLE"

    const val TRANSCRIBE_SIDEWALL: String = """
You are reading a close-up photo of a bicycle tire sidewall or wheel rim.
You are given the original photo and a contrast-enhanced version to help read faint raised black-on-black molded rubber lettering.

Task: Transcribe ONLY the exact size markings, rim stamps, and tire pressure markings literally visible in the photo.
Look specifically for:
- ETRTO / ISO tire numbers like "28-622", "47-559", "52-559", "40-635", "37-590"
- French sizes like "700x28C", "700x35C", "650x38B", "650B", "700x38B", or non-standard forms like "700c 28mm", "650B 47"
- Imperial or slang sizes like "26 x 1.90", "26 x 2.00", "26 x 1 3/8", "27 x 1 1/4", "28 x 1 1/2", "29er 2.25", "27.5 x 2.25", "28\"x33"
- Wheel rim stamps if tire text is absent: e.g. "622x19C", "ETRTO 559-21", "584x25"
- Pressure like "45-70 PSI", "3.0-5.0 BAR", "29 PSI"

Rules:
1. Output ONLY the literal markings you actually see (even if partially worn or non-standard), separated by newlines.
2. Do NOT guess, convert, explain, or invent a size if no tire or rim size is visible.
3. If no tire or rim size marking is visible in the photo, output: NO_SIZE_VISIBLE (plus any pressure marking if visible).
"""

    fun promptText(): String = TRANSCRIBE_SIDEWALL.trimIndent()

    fun sanitizeModelOutput(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.contains(NO_SIZE_SENTINEL, ignoreCase = true)) {
            trimmed.replace(NO_SIZE_SENTINEL, "", ignoreCase = true).trim()
        } else {
            trimmed
        }
    }

    fun mergeTranscripts(vararg transcripts: String): String =
        transcripts.filter { it.isNotBlank() }.joinToString("\n")
}

/**
 * Pure-Kotlin size and free-space guardrails for importing a local on-device vision model
 * (e.g. `.litertlm` / CoreML bundle) on Android or iPhone.
 */
object ModelImportRules {
    const val MIN_BYTES: Long = 1L shl 20
    const val MAX_BYTES: Long = 4L shl 30
    const val FREE_SPACE_HEADROOM_BYTES: Long = 256L shl 20

    /** Plain-English reason to refuse the import, or null if it looks fine. [sizeBytes] null = unknown. */
    fun rejectionReason(sizeBytes: Long?, freeBytes: Long): String? {
        if (sizeBytes != null) {
            if (sizeBytes < MIN_BYTES) return "That file is too small to be a model."
            if (sizeBytes > MAX_BYTES) return "That file is larger than 4 GB, which is too big for this phone."
            if (freeBytes < sizeBytes + FREE_SPACE_HEADROOM_BYTES) return "Not enough free space on this phone for that model."
        }
        return null
    }
}

sealed interface LiveScanHint {
    data object Idle : LiveScanHint
    data object TextSpotted : LiveScanHint
    data class SizeLocked(val displayLabel: String, val rawText: String) : LiveScanHint
}

/**
 * Evaluates a quick OCR transcript from a live camera viewfinder strip to produce a
 * platform-agnostic viewfinder lock hint.
 */
object LiveScanEvaluator {
    fun evaluate(
        rawText: String,
        interpreter: TireTextInterpreter = HeuristicTireTextInterpreter()
    ): LiveScanHint {
        if (rawText.isBlank()) return LiveScanHint.Idle
        val resolved = RimMarkingParser.resolveTireOrRim(interpreter.interpret(rawText), rawText)
        val tire = resolved.analysis.primaryTire
        val rim = resolved.rim?.rimSpec
        return when {
            tire != null -> LiveScanHint.SizeLocked(tire.etrtoCode, rawText)
            rim != null -> LiveScanHint.SizeLocked(rim.etrtoRimCode, rawText)
            else -> LiveScanHint.TextSpotted
        }
    }
}

/**
 * Shared pass/fail evaluator for the 14 canonical tire sidewall benchmark fixtures.
 */
object FixtureBenchmarkEvaluator {
    const val WIDTH_TOLERANCE_MM: Int = 3

    fun matches(fixture: CanonicalFixture, analysis: SidewallAnalysis): Boolean {
        val tire = analysis.primaryTire
        return if (fixture.expectedIsoBsdMm == null) {
            tire == null
        } else {
            tire != null &&
                tire.bsdMm == fixture.expectedIsoBsdMm &&
                (fixture.expectedIsoWidthMm == null ||
                    abs(tire.widthMm - fixture.expectedIsoWidthMm) <= WIDTH_TOLERANCE_MM)
        }
    }
}

/**
 * Builds a [WheelSpecRecord] or [MechanicCardModel] from the active scan result so Android and
 * iPhone save and display identical wheel specs.
 */
object ScanResultMapper {

    fun toWheelSpec(
        analysis: SidewallAnalysis?,
        rimAnalysis: RimAnalysis?,
        position: WheelPosition,
        valveType: ValveType,
        wheelLabel: String = ""
    ): WheelSpecRecord? {
        val tire = analysis?.primaryTire
        val rim = rimAnalysis?.rimSpec
        return when {
            tire != null -> WheelSpecRecord(
                label = wheelLabel.trim(),
                position = position,
                etrtoWidthMm = tire.widthMm,
                bsdMm = tire.bsdMm,
                widthConfirmed = !tire.isEstimatedWidth,
                sourceMarking = tire.sourceMarking,
                valveType = valveType,
                pressureSummary = MechanicCardFormatter.formatPressure(analysis.pressure)
            )
            rim != null -> WheelSpecRecord(
                label = wheelLabel.trim(),
                position = position,
                etrtoWidthMm = null,
                bsdMm = rim.beadSeatDiameterMm,
                innerRimWidthMm = rim.innerRimWidthMm,
                widthConfirmed = false,
                sourceMarking = rim.sourceMarking,
                valveType = valveType
            )
            else -> null
        }
    }

    fun toMechanicCard(
        analysis: SidewallAnalysis?,
        rimAnalysis: RimAnalysis?,
        valveType: ValveType,
        preferredSystem: MeasurementSystem? = null
    ): MechanicCardModel? = when {
        analysis?.hasTireSize == true ->
            MechanicCardFormatter.fromSidewallAnalysis(analysis, valveType = valveType, preferredSystem = preferredSystem)
        rimAnalysis?.hasRimSize == true ->
            MechanicCardFormatter.fromRimAnalysis(rimAnalysis, valveType = valveType)
        analysis != null ->
            MechanicCardFormatter.fromSidewallAnalysis(analysis, valveType = valveType, preferredSystem = preferredSystem)
        else -> null
    }
}
