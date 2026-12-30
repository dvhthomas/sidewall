package dev.sidewall.core

import kotlin.math.roundToInt

/**
 * User-selectable display system for tire sizes, inner tubes, and inflation pressure.
 */
enum class MeasurementSystem(
    val shortLabel: String,
    val displayName: String
) {
    FRENCH("French", "French (700C / 650B)"),
    IMPERIAL("Imperial", "Imperial (inches)"),
    ISO("ISO / mm", "ISO / ETRTO (mm)")
}

/**
 * Presentation model for a tire's primary headline, secondary equivalents, and captured markings
 * under a chosen [MeasurementSystem].
 */
data class TireDisplayModel(
    val activeSystem: MeasurementSystem,
    val availableSystems: List<MeasurementSystem>,
    val primaryLabel: String,
    val secondaryLabel: String,
    val capturedMarkings: List<String>
)

/**
 * Pure-Kotlin formatter that flips tire headlines, tube box labels, and inflation pressure
 * cleanly between French, Imperial (US/inch), and ISO / ETRTO (mm) systems.
 */
object TireDisplayFormatter {

    private const val PSI_PER_BAR = 14.5038
    private val etrtoRangeRegex = Regex("""^(\d{2,3})/(\d{2,3})-(\d{3})$""")

    fun availableSystems(tire: TireSize): List<MeasurementSystem> =
        if (tire.equivalentLabels.french != null) {
            listOf(MeasurementSystem.FRENCH, MeasurementSystem.IMPERIAL, MeasurementSystem.ISO)
        } else {
            listOf(MeasurementSystem.IMPERIAL, MeasurementSystem.ISO)
        }

    fun effectiveSystem(tire: TireSize, preferred: MeasurementSystem): MeasurementSystem =
        if (preferred == MeasurementSystem.FRENCH && tire.equivalentLabels.french == null) {
            MeasurementSystem.IMPERIAL
        } else {
            preferred
        }

    fun compactImperialLabel(tire: TireSize): String {
        val raw = tire.equivalentLabels.imperial
        val widthIn = formatInchesWidth(tire.widthMm / 25.4)
        return when (tire.bsdMm) {
            622 -> if (tire.widthMm >= 48) "29 × $widthIn\"" else "28 × $widthIn\""
            584 -> "27.5 × $widthIn\""
            571 -> if (tire.widthMm >= 40) "26 × 1¾\"" else "26 × $widthIn\""
            597 -> "26 × 1¼\""
            590 -> "26 × 1⅜\""
            587 -> "700D ($widthIn\")"
            else -> raw.replace(Regex("""\s*\([^)]*\)"""), "").trim()
        }
    }

    fun formatTireDisplay(
        tire: TireSize,
        preferred: MeasurementSystem,
        allMarkings: List<String> = emptyList()
    ): TireDisplayModel {
        val available = availableSystems(tire)
        val active = effectiveSystem(tire, preferred)
        val french = tire.equivalentLabels.french
        val imperial = compactImperialLabel(tire)
        val etrto = tire.etrtoCode
        val widthIn = formatInchesWidth(tire.widthMm / 25.4)

        val primary = when (active) {
            MeasurementSystem.FRENCH -> french ?: imperial
            MeasurementSystem.IMPERIAL -> imperial
            MeasurementSystem.ISO -> etrto
        }

        val secondaryParts = when (active) {
            MeasurementSystem.FRENCH -> listOf(etrto, imperial, "${tire.widthMm} mm wide")
            MeasurementSystem.IMPERIAL -> listOfNotNull(french, etrto, "$widthIn\" wide")
            MeasurementSystem.ISO -> listOfNotNull(french, imperial, "${tire.widthMm} mm wide")
        }

        val captured = allMarkings
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .ifEmpty { listOf(tire.sourceMarking) }

        return TireDisplayModel(
            activeSystem = active,
            availableSystems = available,
            primaryLabel = primary,
            secondaryLabel = secondaryParts.joinToString(" · "),
            capturedMarkings = captured
        )
    }

    fun formatTubeLabel(
        tube: TubeRecommendation,
        tire: TireSize?,
        preferred: MeasurementSystem
    ): String {
        val active = if (tire != null) effectiveSystem(tire, preferred) else preferred
        val cleanBox = tube.boxLabel.replace(Regex("""\s*\([^)]*\)"""), "").trim()

        return when (active) {
            MeasurementSystem.ISO -> "ETRTO ${tube.etrtoRange}"
            MeasurementSystem.FRENCH -> {
                if (cleanBox.startsWith("700") || cleanBox.startsWith("650")) {
                    cleanBox
                } else {
                    val match = etrtoRangeRegex.matchEntire(tube.etrtoRange)
                    val bsd = match?.groupValues?.get(3)?.toIntOrNull()
                    val lo = match?.groupValues?.get(1)?.toIntOrNull()
                    val hi = match?.groupValues?.get(2)?.toIntOrNull()
                    when (bsd) {
                        622 -> if (lo != null && hi != null) "700 × $lo–${hi}c" else cleanBox
                        584 -> if (lo != null && hi != null) "650B × $lo–$hi" else cleanBox
                        else -> cleanBox
                    }
                }
            }
            MeasurementSystem.IMPERIAL -> {
                // If the box label is already imperial (e.g. 29 × ..., 27.5 × ..., 26 × ..., 20 × ..., 16 × ...), keep it!
                if (!cleanBox.startsWith("700") && !cleanBox.startsWith("650") && !cleanBox.startsWith("ISO ")) {
                    cleanBox
                } else {
                    val match = etrtoRangeRegex.matchEntire(tube.etrtoRange)
                    if (match != null) {
                        val lo = match.groupValues[1].toInt()
                        val hi = match.groupValues[2].toInt()
                        val bsd = match.groupValues[3].toInt()
                        val loIn = formatInchesWidth(lo / 25.4)
                        val hiIn = formatInchesWidth(hi / 25.4)
                        val wheelIn = when (bsd) {
                            622 -> if (hi >= 48) "29" else "28"
                            584 -> "27.5"
                            571 -> "26"
                            635 -> "28"
                            else -> null
                        }
                        if (wheelIn != null) "$wheelIn × $loIn–$hiIn\"" else cleanBox
                    } else {
                        cleanBox
                    }
                }
            }
        }
    }

    fun formatPressure(pressure: PressureRating?, system: MeasurementSystem): String? {
        if (pressure == null) return null
        return when (system) {
            MeasurementSystem.ISO -> {
                val minBar = pressure.minBar ?: pressure.minPsi?.let { psiToBar(it) }
                val maxBar = pressure.maxBar ?: pressure.maxPsi?.let { psiToBar(it) }
                when {
                    minBar != null && maxBar != null -> "${formatBar(minBar)}–${formatBar(maxBar)} BAR"
                    maxBar != null -> "Max ${formatBar(maxBar)} BAR"
                    minBar != null -> "Min ${formatBar(minBar)} BAR"
                    else -> null
                }
            }
            MeasurementSystem.IMPERIAL, MeasurementSystem.FRENCH -> {
                val minPsi = pressure.minPsi ?: pressure.minBar?.let { barToPsi(it) }
                val maxPsi = pressure.maxPsi ?: pressure.maxBar?.let { barToPsi(it) }
                when {
                    minPsi != null && maxPsi != null -> "$minPsi–$maxPsi PSI"
                    maxPsi != null -> "Max $maxPsi PSI"
                    minPsi != null -> "Min $minPsi PSI"
                    else -> null
                }
            }
        }
    }

    private fun psiToBar(psi: Int): Double = ((psi / PSI_PER_BAR) * 10.0).roundToInt() / 10.0

    private fun barToPsi(bar: Double): Int = (bar * PSI_PER_BAR).roundToInt()

    private fun formatBar(bar: Double): String {
        val tenths = (bar * 10.0).roundToInt()
        val whole = tenths / 10
        val frac = tenths % 10
        return "$whole.$frac"
    }

    internal fun formatInchesWidth(inches: Double): String {
        val hundredths = ((inches * 20.0).roundToInt()) * 5
        val whole = hundredths / 100
        val frac = hundredths % 100
        return when {
            frac == 0 -> "$whole.0"
            frac % 10 == 0 -> "$whole.${frac / 10}"
            frac < 10 -> "$whole.0$frac"
            else -> "$whole.$frac"
        }
    }
}
