package dev.sidewall.core

import kotlin.math.roundToInt

/**
 * Pluggable text-to-size interpreter boundary.
 *
 * Today's default implementation ([HeuristicTireTextInterpreter]) combines ISO/ETRTO/French/Imperial
 * parsing with fuzzy OCR-repair and bike-slang heuristics. A future fine-tuned small local model
 * or structured VLM head can implement this exact interface without touching UI or tube matching.
 */
interface TireTextInterpreter {
    fun interpret(rawText: String): SidewallAnalysis
}

class HeuristicTireTextInterpreter : TireTextInterpreter {
    override fun interpret(rawText: String): SidewallAnalysis = SidewallParser.analyze(rawText)
}

/**
 * Heuristic recovery layer for messy, weathered, or OCR-garbled real-world sidewall text
 * that does not match clean canonical standards.
 */
internal object SidewallHeuristics {

    // Shared noise filters so alloy grades, ERD spoke lengths, and spoke counts never match as sizes
    internal val alloyNoiseRegex = Regex("""(?i)\b(?:alloy\s*)?(?:6061(?:-t\d)?|7005|6066|6069)\b""")
    internal val erdNoiseRegex = Regex("""(?i)\berd\s*[:=]?\s*\d{3}(?:\.\d+)?\b""")
    internal val spokeCountRegex = Regex("""(?i)\b\d{2}\s*[hH]\b""")

    // Hyphenated or dotted fractions like "26x1-3/8" -> "26x1 3/8", "12-1/2 x 2-1/4" -> "12 1/2 x 2 1/4"
    private val hyphenFractionRegex = Regex("""(?i)(?<![0-9.])(\d{1,2})\s*[-.]\s*(\d)/(\d)(?![0-9])""")

    // French letter before width: "700c 28mm", "700C x 38", "650B x 47", "650b 42mm" (reject "32H" spoke counts)
    private val frenchLetterFirstRegex = Regex(
        """(?i)(?<![0-9])(700|650|600|550|500)\s*([abcd])\s*(?:[x×*/\s]+)\s*(\d{2,3})\s*(?:mm)?(?![0-9A-Za-z])"""
    )

    // Bike slang & missing-x decimal widths: "29er 2.25", "29er x 2.4", "27.5er 2.35", "26\" 1.95"
    private val slangDecimalRegex = Regex(
        """(?i)(?<![0-9])(29|27\.5|26|24|20)(?:\s*er|["”'])?\s*(?:[x×*]\s*|\s+)(\d\.\d{1,2})(?![0-9])"""
    )

    // OCR-garbled ETRTO candidates require an explicit delimiter so "MODEL 25 S07" never false-positives
    private val fuzzyDelimitedEtrtoRegex = Regex(
        """(?<![0-9A-Za-z])([0-9OoIlSsZzBbGg]{2,3})\s*[-–—/:._~]\s*([0-9OoIlSsZzBbGgQq]{3})(?![0-9A-Za-z])"""
    )
    // Pure-digit space-separated ETRTO like "47 559"
    private val spaceSeparatedEtrtoRegex = Regex(
        """(?<![0-9A-Za-z])(\d{2,3})\s+(\d{3})(?![0-9A-Za-z])"""
    )

    // Diameter-only slang clues when width is completely missing/rubbed off (never match measurement units or prefixes)
    private val diameter29erRegex = Regex("""(?i)\b29\s*er\b""")
    private val diameter275Regex = Regex(
        """(?i)(?<![0-9.])27\.5(?:er|["”'])?(?!\s*(?:psi|bar|kpa|mm|cm|g|kg|tpi|lbs?|oz)\b)(?!\s*%)(?![0-9.])"""
    )
    private val nonTire275Prefixes = setOf("min", "max", "pressure", "inflate", "grade", "incline", "slope", "weight", "load")

    /**
     * Pre-normalizes common non-standard punctuation (like `26x1-3/8`) before exact parsing.
     */
    fun normalizeNonStandardPunctuation(text: String): String {
        return hyphenFractionRegex.replace(text) { m ->
            "${m.groupValues[1]} ${m.groupValues[2]}/${m.groupValues[3]}"
        }
    }

    /**
     * Runs only when strict canonical parsers found no concrete tire width, returning ranked
     * heuristic candidates tagged with [MatchConfidence.HEURISTIC] or [MatchConfidence.DIAMETER_ONLY].
     */
    fun recoverCandidates(scrubbedText: String): List<TireSize> {
        val cleaned = scrubbedText
            .let { alloyNoiseRegex.replace(it, " ") }
            .let { erdNoiseRegex.replace(it, " ") }
            .let { spokeCountRegex.replace(it, " ") }
            .replace(Regex("\\s+"), " ")
            .trim()

        val found = mutableListOf<TireSize>()

        // 1. French letter-first ("700c 28mm", "650B x 47")
        frenchLetterFirstRegex.findAll(cleaned).forEach { m ->
            val nominal = m.groupValues[1].toIntOrNull() ?: return@forEach
            val letter = m.groupValues[2].uppercase()
            val width = m.groupValues[3].toIntOrNull() ?: return@forEach
            val bsd = TireStandards.frenchToBsd(nominal, letter) ?: return@forEach
            if (width in 18..75) {
                found += buildHeuristicTire(
                    widthMm = width,
                    bsdMm = bsd,
                    sourceMarking = m.value.trim(),
                    sourceSystem = TireSystem.FRENCH,
                    confidence = MatchConfidence.HEURISTIC
                )
            }
        }

        // 2. Bike slang / missing-x imperial decimal ("29er 2.25", "27.5er 2.35", "26\" 1.95")
        slangDecimalRegex.findAll(cleaned).forEach { m ->
            val wheel = m.groupValues[1]
            val inches = m.groupValues[2].toDoubleOrNull() ?: return@forEach
            if (inches < 0.8 || inches > 5.2) return@forEach
            val bsd = when (wheel) {
                "29" -> 622
                "27.5" -> 584
                "26" -> 559
                "24" -> 507
                "20" -> 406
                else -> null
            } ?: return@forEach
            val widthMm = (inches * 25.4).roundToInt()
            found += buildHeuristicTire(
                widthMm = widthMm,
                bsdMm = bsd,
                sourceMarking = m.value.trim(),
                sourceSystem = TireSystem.IMPERIAL_DECIMAL,
                confidence = MatchConfidence.HEURISTIC
            )
        }

        // 3a. Delimited OCR-garbled ETRTO ("52-SS9", "37-62Z", "40.622", "47-55Q")
        fuzzyDelimitedEtrtoRegex.findAll(cleaned).forEach { m ->
            val wRaw = m.groupValues[1]
            val bRaw = m.groupValues[2]
            if (!wRaw.any { it.isDigit() } || !bRaw.any { it.isDigit() }) return@forEach
            val w = repairOcrDigits(wRaw).toIntOrNull() ?: return@forEach
            val bsd = repairOcrDigits(bRaw).toIntOrNull() ?: return@forEach
            if (w in 18..135 && TireStandards.isKnownBicycleBsd(bsd)) {
                found += buildHeuristicTire(
                    widthMm = w,
                    bsdMm = bsd,
                    sourceMarking = m.value.trim(),
                    sourceSystem = TireSystem.ISO_ETRTO,
                    confidence = MatchConfidence.HEURISTIC
                )
            }
        }

        // 3b. Pure-digit space-separated ETRTO ("47 559")
        spaceSeparatedEtrtoRegex.findAll(cleaned).forEach { m ->
            val w = m.groupValues[1].toIntOrNull() ?: return@forEach
            val bsd = m.groupValues[2].toIntOrNull() ?: return@forEach
            if (w in 18..135 && TireStandards.isKnownBicycleBsd(bsd)) {
                found += buildHeuristicTire(
                    widthMm = w,
                    bsdMm = bsd,
                    sourceMarking = m.value.trim(),
                    sourceSystem = TireSystem.ISO_ETRTO,
                    confidence = MatchConfidence.HEURISTIC
                )
            }
        }

        if (found.isNotEmpty()) {
            return found.distinctBy { "${it.bsdMm}-${it.widthMm}" }
        }

        // 4. Diameter-only clues when tire width is rubbed off ("29er", "27.5")
        if (diameter29erRegex.containsMatchIn(cleaned)) {
            found += buildHeuristicTire(
                widthMm = 54,
                bsdMm = 622,
                sourceMarking = "29er",
                sourceSystem = TireSystem.IMPERIAL_DECIMAL,
                confidence = MatchConfidence.DIAMETER_ONLY,
                isEstimatedWidth = true
            )
        } else {
            val match275 = diameter275Regex.findAll(cleaned)
                .firstOrNull { !hasNonTire275Prefix(cleaned, it.range.first) }
            if (match275 != null) {
                found += buildHeuristicTire(
                    widthMm = 54,
                    bsdMm = 584,
                    sourceMarking = "27.5",
                    sourceSystem = TireSystem.IMPERIAL_DECIMAL,
                    confidence = MatchConfidence.DIAMETER_ONLY,
                    isEstimatedWidth = true
                )
            }
        }

        return found
    }

    private fun hasNonTire275Prefix(text: String, matchStart: Int): Boolean {
        val prefix = text.substring(0, matchStart).trimEnd(' ', ':', '.', '-', '/')
        val lastWord = prefix.substringAfterLast(' ').lowercase()
        return lastWord in nonTire275Prefixes
    }

    private fun repairOcrDigits(token: String): String = buildString(token.length) {
        for (ch in token) {
            append(
                when (ch) {
                    'O', 'o' -> '0'
                    'I', 'l' -> '1'
                    'Z', 'z' -> '2'
                    'S', 's' -> '5'
                    'G' -> '6'
                    'B', 'b' -> '8'
                    'g', 'q', 'Q' -> '9'
                    else -> ch
                }
            )
        }
    }

    private fun buildHeuristicTire(
        widthMm: Int,
        bsdMm: Int,
        sourceMarking: String,
        sourceSystem: TireSystem,
        confidence: MatchConfidence,
        isEstimatedWidth: Boolean = false
    ): TireSize {
        val warning = if (confidence == MatchConfidence.DIAMETER_ONLY) {
            TireWarning(
                title = "Wheel diameter spotted — tire width unsure",
                detail = "We spotted \"$sourceMarking\" (ISO $bsdMm mm), which narrows down your wheel diameter, but couldn't read the width. Show your photo to a bike shop mechanic or check the sidewall before buying.",
                severity = WarningSeverity.CAUTION
            )
        } else {
            TireWarning(
                title = "Best guess from hard-to-read text",
                detail = "We aren't 100% sure, but \"$sourceMarking\" looks like $widthMm-$bsdMm. Show your photo to the bike shop mechanic or double-check the sidewall before buying.",
                severity = WarningSeverity.INFO
            )
        }

        return TireSize(
            widthMm = widthMm,
            bsdMm = bsdMm,
            sourceMarking = sourceMarking,
            sourceSystem = sourceSystem,
            isEstimatedWidth = isEstimatedWidth,
            confidence = confidence,
            equivalentLabels = TireStandards.buildEquivalentLabels(widthMm, bsdMm),
            warnings = listOf(warning)
        )
    }
}
