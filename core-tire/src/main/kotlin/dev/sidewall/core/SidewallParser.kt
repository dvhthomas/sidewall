package dev.sidewall.core

import kotlin.math.roundToInt

/**
 * Pure-Kotlin parser that extracts bicycle tire sizes and pressure ratings from raw
 * OCR or on-device VLM transcripts of tire sidewalls.
 *
 * Design rules:
 * - Never guess from non-size numbers (PSI, BAR, kPa, TPI, mold codes like UB-64-2).
 * - Prefer ISO/ETRTO (WW-BBB) over ambiguous imperial/French labels when both are present.
 * - Surface explicit bike-mechanic warnings on notorious sizing traps (26x1 3/8, 28x1 1/2,
 *   20x1 3/8, 650B vs 650C vs 650A, 27" vs 700C, 16x1 3/8 Brompton).
 */
object SidewallParser {

    private val unicodeFractions = mapOf(
        '⅛' to " 1/8",
        '¼' to " 1/4",
        '⅜' to " 3/8",
        '½' to " 1/2",
        '⅝' to " 5/8",
        '¾' to " 3/4",
        '⅞' to " 7/8"
    )

    // Matches pressure segments so we extract them AND scrub them before size matching
    private val psiRangeRegex = Regex(
        """(?i)(?:(?:min|max|inflate\s+to|rec\.?\s*pressure)\s*[:.]?\s*)?(?<![0-9.])(\d{2,3}(?:\.\d+)?)\s*(?:(?:(?:[-–—/]+|\bto\b)\s*(?:(?:max|min)\s*)?|\s+(?:max|min)\s+)(\d{2,3}(?:\.\d+)?))?\s*p\.?s\.?i\.?"""
    )
    private val barRangeRegex = Regex(
        """(?i)(\d{1,2}(?:[.,]\d{1,2})?)\s*(?:[-–—to/]+\s*(\d{1,2}(?:[.,]\d{1,2})?))?\s*bar\b"""
    )
    private val kpaRegex = Regex(
        """(?i)\d{2,4}\s*(?:[-–—/]\s*\d{2,4})?\s*kpa\b"""
    )
    private val tpiRegex = Regex(
        """(?i)\b\d{2,3}\s*tpi\b"""
    )
    // Mold codes like UB-64-2, K-193, HS 420, C-1446 (avoid eating model words before wheel sizes like "NIC 27.5")
    private val moldCodeRegex = Regex(
        """(?i)\b(?:[a-z]{1,3}-\d{2,4}(?:-\d{1,3})?|hs\s+\d{3})\b"""
    )
    // Tubeless / Tubeless-Ready sidewall markings
    private val tubelessRegex = Regex(
        """(?i)\b(?:tubeless(?:\s+ready|\s+easy)?|tlr|tle|tcs|ust|2bliss|tr)\b"""
    )

    // 1. ISO / ETRTO: e.g. 28-622, 47-559, 40-635, 52 - 559, 100-559
    private val etrtoRegex = Regex(
        """(?<![0-9A-Za-z])(\d{2,3})\s*[-–—/]\s*(\d{3})(?![0-9])"""
    )

    // 2. French: 700x28C, 700 x 35 C, 700x45D, 650x38B, 650x23C, 650A, 650B, 650C, 700x38B, 600x35A, 550x35A, 500x28A
    private val frenchFullRegex = Regex(
        """(?i)(?<![0-9])(700|650|600|550|500|450|400)\s*[x×*]\s*(\d{2,3})\s*([abcd])\b"""
    )
    private val frenchShortRegex = Regex(
        """(?i)(?<![0-9])(700|650|600|550|500)\s*([abcd])\b"""
    )
    // French without letter suffix when clearly 700x28 or 700x38mm
    private val frenchNoLetterRegex = Regex(
        """(?i)(?<![0-9])(700)\s*[x×*]\s*(\d{2})\s*(?:mm)?(?![0-9a-z])"""
    )

    // 3. German/Dutch 3-part fractional: 28 x 1 5/8 x 1 3/8, 28 x 1 5/8 x 1 1/4, 28 x 1 5/8 x 1 1/8, 28 x 1 5/8 x 1 1/2
    private val threePartRegex = Regex(
        """(?i)(?<![0-9])(28|26)\s*["”']?\s*[x×*]\s*1\s+(\d)/(\d)\s*[x×*]\s*1\s+(\d)/(\d)(?![0-9])"""
    )

    // 4. Euro CX / hybrid notation: 28"x33, 28x33mm, 28" x 32
    private val euroHybridRegex = Regex(
        """(?i)(?<![0-9])(28)\s*["”']?\s*[x×*]\s*(\d{2})\s*(?:mm)?(?![0-9./])"""
    )

    // 5. Imperial fractional: 26 x 1 3/8, 27 x 1 1/4, 28 x 1 1/2, 22 x 1 3/8, 20 x 1 3/8, 17 x 1 1/4, 16 x 1 3/8, 16 x 1 3/4, 24 x 1 3/8, 12 1/2 x 2 1/4
    private val imperialFractionalRegex = Regex(
        """(?i)(?<![0-9])(28|27|26|24|22|20|18|17|16|14|12(?:\s+1/2)?)\s*["”']?\s*[x×*]\s*(\d)\s+(\d)/(\d)(?![0-9])"""
    )
    // Special 27 x 1 (whole integer width on 27" road)
    private val twentySevenOneRegex = Regex(
        """(?i)(?<![0-9])27\s*["”']?\s*[x×*]\s*1(?:\.00?)?(?![0-9./])"""
    )

    // 6. Imperial decimal: 26 x 1.90, 26 x 2.00, 27.5 x 2.25, 29 x 2.2, 28 x 1.75, 22 x 1.75, 20 x 4.0, 26 x 4.8
    private val imperialDecimalRegex = Regex(
        """(?i)(?<![0-9])(29|28|27\.5|26|24|22|20|18|16|14|12(?:\.5)?)\s*["”']?\s*[x×*]\s*(\d\.\d{1,3})(?![0-9])"""
    )

    fun analyze(rawText: String): SidewallAnalysis {
        val boundedInput = if (rawText.length > 4096) rawText.take(4096) else rawText
        val cleaned = normalizeOcrText(boundedInput)
        val pressure = extractPressure(cleaned)

        // Scrub pressure, TPI, and mold codes before searching for tire sizes so
        // strings like "29 PSI" or "UB-64-2" never leak into size regexes.
        val scrubbed = scrubNonSizeTokens(cleaned)

        val candidates = mutableListOf<TireSize>()
        val rawMarkings = mutableListOf<String>()

        // 1. ISO / ETRTO
        etrtoRegex.findAll(scrubbed).forEach { m ->
            val width = m.groupValues[1].toIntOrNull() ?: return@forEach
            val bsd = m.groupValues[2].toIntOrNull() ?: return@forEach
            if (width in 16..135 && TireStandards.isKnownBicycleBsd(bsd)) {
                val marking = "$width-$bsd"
                rawMarkings += marking
                candidates += buildTireSize(
                    widthMm = width,
                    bsdMm = bsd,
                    sourceMarking = marking,
                    sourceSystem = TireSystem.ISO_ETRTO
                )
            }
        }

        // 2. French full (e.g. 700x28C, 650x38B, 700x38B)
        frenchFullRegex.findAll(scrubbed).forEach { m ->
            val nominal = m.groupValues[1].toInt()
            val width = m.groupValues[2].toIntOrNull() ?: return@forEach
            val letter = m.groupValues[3].uppercase()
            val bsd = frenchToBsd(nominal, letter) ?: return@forEach
            if (width in 18..75) {
                val marking = "${nominal}×${width}$letter"
                rawMarkings += marking
                candidates += buildTireSize(
                    widthMm = width,
                    bsdMm = bsd,
                    sourceMarking = marking,
                    sourceSystem = TireSystem.FRENCH
                )
            }
        }

        // 2b. French without letter (e.g. 700x28, 700x38mm) -> default 700C (622)
        if (candidates.none { it.sourceSystem == TireSystem.FRENCH }) {
            frenchNoLetterRegex.findAll(scrubbed).forEach { m ->
                val nominal = m.groupValues[1].toInt()
                val width = m.groupValues[2].toIntOrNull() ?: return@forEach
                if (nominal == 700 && width in 18..65) {
                    val marking = "700×${width}C"
                    rawMarkings += m.value.trim()
                    candidates += buildTireSize(
                        widthMm = width,
                        bsdMm = 622,
                        sourceMarking = marking,
                        sourceSystem = TireSystem.FRENCH
                    )
                }
            }
        }

        // 2c. French short form without width (e.g. "650B", "700C", "650A")
        if (candidates.none { it.sourceSystem == TireSystem.FRENCH }) {
            frenchShortRegex.findAll(scrubbed).forEach { m ->
                val nominal = m.groupValues[1].toInt()
                val letter = m.groupValues[2].uppercase()
                val bsd = frenchToBsd(nominal, letter) ?: return@forEach
                val defaultWidth = when (bsd) {
                    622 -> 28
                    635 -> 40
                    584 -> 42
                    590 -> 37
                    571 -> 23
                    540 -> 37
                    451 -> 28
                    else -> 35
                }
                val marking = "$nominal$letter"
                rawMarkings += marking
                candidates += buildTireSize(
                    widthMm = defaultWidth,
                    bsdMm = bsd,
                    sourceMarking = marking,
                    sourceSystem = TireSystem.FRENCH,
                    isEstimatedWidth = true,
                    extraWarnings = listOf(
                        TireWarning(
                            title = "Tire width not shown",
                            detail = "Detected rim diameter ($marking = ISO $bsd mm) without tire width. Check the sidewall for a width number (e.g. 38, 42, or 28-$bsd) to narrow down the tube width.",
                            severity = WarningSeverity.INFO
                        )
                    )
                )
            }
        }

        // 3. German / Dutch 3-part fractional (e.g., 28 x 1 5/8 x 1 3/8 -> 37-622)
        threePartRegex.findAll(scrubbed).forEach { m ->
            val wheel = m.groupValues[1].toInt()
            val num2 = m.groupValues[4].toInt()
            val den2 = m.groupValues[5].toInt()
            if (wheel == 28 && den2 > 0) {
                val widthMm = when ("$num2/$den2") {
                    "1/8" -> 28
                    "1/4" -> 32
                    "3/8" -> 37
                    "1/2" -> 40
                    else -> ((1.0 + num2.toDouble() / den2) * 25.4).roundToInt()
                }
                val marking = m.value.trim().replace(Regex("\\s+"), " ")
                rawMarkings += marking
                candidates += buildTireSize(
                    widthMm = widthMm,
                    bsdMm = 622,
                    sourceMarking = marking,
                    sourceSystem = TireSystem.GERMAN_THREE_PART
                )
            }
        }

        // 4. Euro CX hybrid (e.g. 28"x33 -> 33-622)
        euroHybridRegex.findAll(scrubbed).forEach { m ->
            val widthMm = m.groupValues[2].toIntOrNull() ?: return@forEach
            if (widthMm in 18..62) {
                val marking = m.value.trim()
                rawMarkings += marking
                candidates += buildTireSize(
                    widthMm = widthMm,
                    bsdMm = 622,
                    sourceMarking = marking,
                    sourceSystem = TireSystem.EURO_HYBRID
                )
            }
        }

        // 5. Imperial fractional (e.g. 26 x 1 3/8, 28 x 1 1/2, 27 x 1 1/4, 20 x 1 3/8, 16 x 1 3/8)
        // Skip substrings already matched by 3-part fractional
        val scrubbedForTwoPart = threePartRegex.replace(scrubbed, " ")
        imperialFractionalRegex.findAll(scrubbedForTwoPart).forEach { m ->
            val wheelRaw = m.groupValues[1].replace(Regex("\\s+"), " ")
            val whole = m.groupValues[2].toInt()
            val num = m.groupValues[3].toInt()
            val den = m.groupValues[4].toInt()
            if (den == 0) return@forEach
            val fracKey = "$whole $num/$den"
            val resolved = resolveImperialFractional(wheelRaw, fracKey, whole + num.toDouble() / den)
            if (resolved != null) {
                val marking = "$wheelRaw × $fracKey"
                rawMarkings += marking
                candidates += buildTireSize(
                    widthMm = resolved.widthMm,
                    bsdMm = resolved.bsdMm,
                    sourceMarking = marking,
                    sourceSystem = TireSystem.IMPERIAL_FRACTIONAL,
                    extraWarnings = resolved.warnings
                )
            }
        }

        twentySevenOneRegex.findAll(scrubbedForTwoPart).forEach { m ->
            val marking = "27 × 1"
            rawMarkings += marking
            candidates += buildTireSize(
                widthMm = 25,
                bsdMm = 630,
                sourceMarking = marking,
                sourceSystem = TireSystem.IMPERIAL_FRACTIONAL
            )
        }

        // 6. Imperial decimal (e.g. 26 x 1.90, 26 x 2.00, 27.5 x 2.25, 29 x 2.2, 28 x 1.75)
        imperialDecimalRegex.findAll(scrubbedForTwoPart).forEach { m ->
            val wheelStr = m.groupValues[1]
            val widthInches = m.groupValues[2].toDoubleOrNull() ?: return@forEach
            if (widthInches < 0.8 || widthInches > 5.2) return@forEach
            val bsd = when (wheelStr) {
                "29", "28" -> 622
                "27.5" -> 584
                "26" -> 559
                "24" -> 507
                "22" -> 457
                "20" -> 406
                "18" -> 355
                "16" -> 305
                "14" -> 254
                "12", "12.5" -> 203
                else -> null
            } ?: return@forEach

            val widthMm = (widthInches * 25.4).roundToInt()
            val marking = "$wheelStr × ${m.groupValues[2]}"
            rawMarkings += marking
            candidates += buildTireSize(
                widthMm = widthMm,
                bsdMm = bsd,
                sourceMarking = marking,
                sourceSystem = TireSystem.IMPERIAL_DECIMAL
            )
        }

        // 7. Messy real-world text heuristic recovery (when exact parsers found no concrete width)
        if (candidates.none { !it.isEstimatedWidth }) {
            val recovered = SidewallHeuristics.recoverCandidates(scrubbed)
            recovered.forEach { tire ->
                rawMarkings += tire.sourceMarking
                candidates += tire
            }
        }

        // Deduplicate & rank: concrete width first, then exact over heuristic, then ETRTO > French > ...
        val concreteBsds = candidates.filterNot { it.isEstimatedWidth }.map { it.bsdMm }.toSet()
        val prioritized = candidates
            .filter { !it.isEstimatedWidth || it.bsdMm !in concreteBsds }
            .sortedWith(
                compareBy<TireSize>(
                    { if (it.isEstimatedWidth) 1 else 0 },
                    { it.confidence.ordinal },
                    { systemPriority(it.sourceSystem) }
                )
            )
            .distinctBy { "${it.bsdMm}-${it.widthMm}" }

        val primary = prioritized.firstOrNull()
        val alternates = if (prioritized.size > 1) prioritized.drop(1) else emptyList()

        // If ETRTO was explicitly present, suppress "check for ETRTO" ambiguity warnings from companion labels
        val hasExplicitEtrto = candidates.any { it.sourceSystem == TireSystem.ISO_ETRTO }
        val finalPrimary = if (primary != null && hasExplicitEtrto) {
            primary.copy(warnings = primary.warnings.filterNot { it.title.contains("Verify ISO", ignoreCase = true) })
        } else {
            primary
        }

        val tubelessDetected = tubelessRegex.containsMatchIn(cleaned)
        val tubes = finalPrimary?.let { InnerTubeMatcher.match(it) } ?: emptyList()
        val allWarnings = buildList {
            finalPrimary?.let { addAll(it.warnings) }
            // Check for conflicting BSDs if multiple markings disagreed (e.g. noisy OCR)
            val distinctBsds = prioritized.map { it.bsdMm }.distinct()
            if (distinctBsds.size > 1 && !hasExplicitEtrto) {
                add(
                    TireWarning(
                        title = "Multiple wheel sizes detected",
                        detail = "Found markings matching different rim diameters (${distinctBsds.joinToString("mm, ")}mm). Verify the 3-digit ISO number (like 622 or 559) on the sidewall.",
                        severity = WarningSeverity.CAUTION
                    )
                )
            }
            if (tubelessDetected) {
                add(
                    TireWarning(
                        title = "Tubeless-ready marking detected — check if running sealant or a tube",
                        detail = "Many tubeless-ready (TLR/TR/TCS) tires still have an inner tube inside from the factory. Clues you're running tubeless: a Presta valve with a rubber O-ring under the rim nut and wet/milky sealant if you tap the valve tip briefly. Good news: a matching inner tube still works as a spare if you unscrew the tubeless valve.",
                        severity = WarningSeverity.INFO
                    )
                )
            }
        }.distinctBy { it.title }

        return SidewallAnalysis(
            rawInput = rawText,
            primaryTire = finalPrimary,
            alternateTires = alternates,
            pressure = pressure,
            tubeRecommendations = tubes,
            warnings = allWarnings,
            parsedMarkings = rawMarkings.distinct(),
            tubelessMarkingDetected = tubelessDetected
        )
    }

    internal fun normalizeOcrText(raw: String): String {
        var s = raw
        // Expand Unicode fractions like 1⅝ -> 1 5/8
        for ((ch, replacement) in unicodeFractions) {
            s = s.replace(ch.toString(), replacement)
        }
        // Normalize common punctuation variants
        s = s.replace('×', 'x')
            .replace('–', '-')
            .replace('—', '-')
            .replace('[', ' ')
            .replace(']', ' ')
            .replace('(', ' ')
            .replace(')', ' ')
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace('\t', ' ')

        // Fix common OCR digit confusions ONLY inside numeric-looking tokens like 7OOx28C, 7OOc, 26xl.75, 26 x l-3/8, 26 x 2.OO
        s = s.replace(Regex("""(?i)\b7[o0]{2}\s*([abcdx])"""), "700$1")
        s = s.replace(Regex("""(?i)\b65[o0]\s*([abcdx])"""), "650$1")
        s = s.replace(Regex("""(\d)[oO](\d)"""), "$10$2")
        s = s.replace(Regex("""(\d)[oO]\b"""), "$10")
        s = s.replace(Regex("""(\d\.)([0-9oO]{1,2})\b""")) { m ->
            m.groupValues[1] + m.groupValues[2].replace('o', '0').replace('O', '0')
        }
        s = s.replace(Regex("""(?:\b|(?<=[x×*]))[lI](\.\d{1,2})\b"""), "1$1")
        s = s.replace(Regex("""(?i)(?<=[x×*]\s?)[lI]([\s-]+)(\d/\d)"""), "1$1$2")
        s = s.replace(Regex("""\b[lI](\d\.\d{1,2})\b"""), "1$1")
        s = SidewallHeuristics.normalizeNonStandardPunctuation(s)
        return s.replace(Regex("\\s+"), " ").trim()
    }

    internal fun extractPressure(text: String): PressureRating? {
        var minPsi: Int? = null
        var maxPsi: Int? = null
        var minBar: Double? = null
        var maxBar: Double? = null
        val matchedParts = mutableListOf<String>()

        psiRangeRegex.find(text)?.let { m ->
            val a = m.groupValues[1].toDoubleOrNull()?.roundToInt()
            val b = m.groupValues[2].toDoubleOrNull()?.roundToInt()
            if (a != null && a in 10..200) {
                if (b != null && b in 10..200) {
                    minPsi = minOf(a, b)
                    maxPsi = maxOf(a, b)
                } else {
                    maxPsi = a
                }
                matchedParts += m.value.trim()
            }
        }

        barRangeRegex.find(text)?.let { m ->
            val a = m.groupValues[1].replace(',', '.').toDoubleOrNull()
            val b = m.groupValues[2].replace(',', '.').toDoubleOrNull()
            if (a != null && a in 0.5..14.0) {
                if (b != null && b in 0.5..14.0) {
                    minBar = minOf(a, b)
                    maxBar = maxOf(a, b)
                } else {
                    maxBar = a
                }
                matchedParts += m.value.trim()
            }
        }

        if (minPsi == null && maxPsi == null && minBar == null && maxBar == null) return null

        // Derive missing unit via 1 bar = 14.5038 psi
        if (maxPsi == null && maxBar != null) maxPsi = (maxBar * 14.5038).roundToInt()
        if (minPsi == null && minBar != null) minPsi = (minBar * 14.5038).roundToInt()
        if (maxBar == null && maxPsi != null) maxBar = ((maxPsi / 14.5038) * 10).roundToInt() / 10.0
        if (minBar == null && minPsi != null) minBar = ((minPsi / 14.5038) * 10).roundToInt() / 10.0

        return PressureRating(
            minPsi = minPsi,
            maxPsi = maxPsi,
            minBar = minBar,
            maxBar = maxBar,
            rawText = matchedParts.joinToString(" / ")
        )
    }

    internal fun scrubNonSizeTokens(text: String): String {
        var s = text
        s = psiRangeRegex.replace(s, " ")
        s = barRangeRegex.replace(s, " ")
        s = kpaRegex.replace(s, " ")
        s = tpiRegex.replace(s, " ")
        s = moldCodeRegex.replace(s, " ")
        return s.replace(Regex("\\s+"), " ").trim()
    }

    private fun frenchToBsd(nominal: Int, letter: String): Int? = TireStandards.frenchToBsd(nominal, letter)

    private data class FractionalResolution(
        val widthMm: Int,
        val bsdMm: Int,
        val warnings: List<TireWarning> = emptyList()
    )

    private fun resolveImperialFractional(
        wheel: String,
        fracKey: String,
        widthInches: Double
    ): FractionalResolution? {
        val approxMm = (widthInches * 25.4).roundToInt()
        return when (wheel) {
            "28" -> when (fracKey) {
                "1 1/2" -> FractionalResolution(
                    widthMm = 40,
                    bsdMm = 635,
                    warnings = listOf(
                        TireWarning(
                            title = "28 × 1½ is ISO 635 (700B), NOT 700C!",
                            detail = "Roadster 28 × 1½\" tires have a 635 mm bead seat diameter — 13 mm larger than modern 700C / 28\" decimal tires (622 mm). Tires do not interchange, though wide 700C tubes can stretch in a pinch.",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                "1 5/8", "1 3/8", "1 1/4", "1 3/4" -> FractionalResolution(
                    widthMm = when (fracKey) {
                        "1 1/4" -> 32
                        "1 3/8" -> 37
                        "1 5/8" -> 42
                        else -> 47
                    },
                    bsdMm = 622
                )
                else -> null
            }
            "27" -> when (fracKey) {
                "1 1/8" -> FractionalResolution(28, 630)
                "1 1/4" -> FractionalResolution(32, 630)
                "1 3/8" -> FractionalResolution(35, 630)
                else -> FractionalResolution(approxMm, 630)
            }
            "26" -> when (fracKey) {
                "1 3/8" -> FractionalResolution(
                    widthMm = 37,
                    bsdMm = 590,
                    warnings = listOf(
                        TireWarning(
                            title = "Verify ISO 590 vs. Vintage Schwinn 597",
                            detail = "Fractional 26 × 1⅜\" is NOT the same as decimal 26 × 1.375\" (559 mm)! Most 26 × 1⅜\" bikes use ISO 590 (EA3 / 650A), while vintage Schwinn S-6 rims use ISO 597. Good news: a 26 × 1⅜\" (590) tube fits both.",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                "1 1/4" -> FractionalResolution(
                    widthMm = 32,
                    bsdMm = 597,
                    warnings = listOf(
                        TireWarning(
                            title = "Rare ISO 597 rim (British Club / Schwinn S-6)",
                            detail = "26 × 1¼\" uses a 597 mm rim — larger than standard 26\" MTB (559 mm) and slightly larger than 26 × 1⅜\" (590 mm).",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                "1 1/2" -> FractionalResolution(
                    widthMm = 40,
                    bsdMm = 584,
                    warnings = listOf(
                        TireWarning(
                            title = "26 × 1½ is 650B / 27.5\" (ISO 584)",
                            detail = "This fractional size shares the exact same 584 mm rim as modern 650B and 27.5\" wheels — NOT standard 26\" (559 mm).",
                            severity = WarningSeverity.INFO
                        )
                    )
                )
                "1 3/4" -> FractionalResolution(
                    widthMm = 47,
                    bsdMm = 571,
                    warnings = listOf(
                        TireWarning(
                            title = "Fractional 26 × 1¾ is Schwinn S-7 (ISO 571)!",
                            detail = "Fractional 26 × 1¾\" (571 mm) does NOT match decimal 26 × 1.75\" (559 mm). Check for 47-571 vs. 47-559 on the sidewall.",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                else -> null
            }
            "24" -> when (fracKey) {
                "1 1/8" -> FractionalResolution(
                    widthMm = 28,
                    bsdMm = 520,
                    warnings = listOf(
                        TireWarning(
                            title = "Verify ISO 520 mm vs. 540 mm on 24 × 1⅛\"",
                            detail = "24 × 1⅛\" exists in TWO incompatible bead-seat diameters: 520 mm (junior road / racing) and 540 mm (wheelchairs / Terry / vintage juvenile). Check the 3-digit ISO code (28-520 vs. 28-540) on the tire or rim!",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                "1 3/8" -> FractionalResolution(
                    widthMm = 37,
                    bsdMm = 540,
                    warnings = listOf(
                        TireWarning(
                            title = "24 × 1⅜ is ISO 540 (not 24\" MTB 507)",
                            detail = "Common on wheelchairs and vintage juvenile bikes (540 mm BSD). Older Schwinn S-5 uses 547 mm.",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                "1 1/4" -> FractionalResolution(32, 547)
                else -> null
            }
            "22" -> when (fracKey) {
                "1 3/8" -> FractionalResolution(37, 490)
                else -> null
            }
            "20" -> when (fracKey) {
                "1 1/8", "1 1/4", "1 3/8" -> FractionalResolution(
                    widthMm = when (fracKey) {
                        "1 1/8" -> 28
                        "1 1/4" -> 32
                        else -> 37
                    },
                    bsdMm = 451,
                    warnings = listOf(
                        TireWarning(
                            title = "20 × 1⅜ is ISO 451 — NOT standard 20\" BMX (406)!",
                            detail = "Fractional 20\" (451 mm, used on BMX race, recumbents & minivelos) is 45 mm larger than decimal 20\" (406 mm).",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                else -> null
            }
            "17" -> when (fracKey) {
                "1 1/4" -> FractionalResolution(32, 369)
                else -> null
            }
            "16" -> when (fracKey) {
                "1 3/8" -> FractionalResolution(
                    widthMm = 35,
                    bsdMm = 349,
                    warnings = listOf(
                        TireWarning(
                            title = "16 × 1⅜ is Brompton ISO 349 — NOT kids 16\" (305)!",
                            detail = "Fractional 16 × 1⅜\" (349 mm) is larger than standard decimal 16 × 1.75\" kids tires (305 mm).",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                "1 3/4" -> FractionalResolution(
                    widthMm = 47,
                    bsdMm = 317,
                    warnings = listOf(
                        TireWarning(
                            title = "16 × 1¾ is vintage Schwinn S-7 (ISO 317)",
                            detail = "Fractional 16 × 1¾\" (317 mm) is larger than standard decimal 16 × 1.75\" kids tires (305 mm).",
                            severity = WarningSeverity.CAUTION
                        )
                    )
                )
                else -> null
            }
            "12 1/2", "12" -> FractionalResolution(
                widthMm = approxMm.coerceIn(44, 62),
                bsdMm = 203
            )
            else -> null
        }
    }

    private fun buildTireSize(
        widthMm: Int,
        bsdMm: Int,
        sourceMarking: String,
        sourceSystem: TireSystem,
        isEstimatedWidth: Boolean = false,
        extraWarnings: List<TireWarning> = emptyList()
    ): TireSize {
        val warnings = mutableListOf<TireWarning>()
        warnings += extraWarnings

        // Helpful cross-standard notes for common confusion points
        when (bsdMm) {
            630 -> warnings += TireWarning(
                title = "27\" (630 mm) is larger than 700C (622 mm)",
                detail = "27\" tires will NOT stay seated on 700C rims (and vice versa). However, 700C inner tubes of matching width work great inside 27\" tires.",
                severity = WarningSeverity.INFO
            )
            584 -> if (sourceSystem == TireSystem.FRENCH || sourceSystem == TireSystem.IMPERIAL_DECIMAL) {
                warnings += TireWarning(
                    title = "650B and 27.5\" are the exact same rim size",
                    detail = "Both use ISO 584 mm — you can buy either 650B or 27.5\" tubes as long as the width range covers ${widthMm} mm.",
                    severity = WarningSeverity.INFO
                )
            }
            571 -> if (widthMm <= 30) {
                warnings += TireWarning(
                    title = "650C (571 mm) ≠ 650B (584 mm) ≠ 700C (622 mm)",
                    detail = "650C is a smaller road/triathlon wheel size (571 mm). Make sure the tube box specifically says 650C (not 650B or 700C).",
                    severity = WarningSeverity.CAUTION
                )
            }
        }

        return TireSize(
            widthMm = widthMm,
            bsdMm = bsdMm,
            sourceMarking = sourceMarking,
            sourceSystem = sourceSystem,
            isEstimatedWidth = isEstimatedWidth,
            equivalentLabels = TireStandards.buildEquivalentLabels(widthMm, bsdMm),
            warnings = warnings.distinctBy { it.title }
        )
    }

    private fun systemPriority(system: TireSystem): Int = when (system) {
        TireSystem.ISO_ETRTO -> 0
        TireSystem.FRENCH -> 1
        TireSystem.GERMAN_THREE_PART -> 2
        TireSystem.EURO_HYBRID -> 3
        TireSystem.IMPERIAL_FRACTIONAL -> 4
        TireSystem.IMPERIAL_DECIMAL -> 5
    }
}
