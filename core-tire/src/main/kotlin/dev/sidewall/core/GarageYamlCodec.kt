package dev.sidewall.core

/**
 * Dependency-free, human-readable YAML encoder & decoder for backing up and restoring
 * a rider's entire Sidewall bike garage (bikes, wheelsets, tire sizes, valves, rims,
 * and frame/fork clearance) as tiny plain text.
 */
data class ImportedBike(
    val name: String,
    val notes: String = "",
    val maxFrameClearanceMm: Int? = null,
    val wheels: List<WheelSpecRecord> = emptyList()
)

object GarageYamlCodec {

    const val SCHEMA_VERSION = 1
    const val MAX_IMPORT_CHARS = 512 * 1024

    fun encode(bikes: List<BikeProfile>): String {
        val sb = StringBuilder()
        sb.appendLine("# Sidewall bike garage export (YAML)")
        sb.appendLine("version: $SCHEMA_VERSION")
        if (bikes.isEmpty()) {
            sb.appendLine("bikes: []")
            return sb.toString()
        }
        sb.appendLine("bikes:")
        for (bike in bikes) {
            sb.appendLine("  - name: ${formatScalar(bike.name)}")
            if (bike.notes.isNotBlank()) {
                sb.appendLine("    notes: ${formatScalar(bike.notes)}")
            }
            bike.maxFrameClearanceMm?.let { gap ->
                sb.appendLine("    frame_clearance_mm: $gap")
            }
            if (bike.wheels.isEmpty()) {
                sb.appendLine("    wheelsets: []")
            } else {
                sb.appendLine("    wheelsets:")
                for (w in bike.wheels) {
                    val heading = w.label.trim()
                    if (heading.isNotEmpty()) {
                        sb.appendLine("      - label: ${formatScalar(heading)}")
                        sb.appendLine("        position: ${w.position.name.lowercase()}")
                    } else {
                        sb.appendLine("      - position: ${w.position.name.lowercase()}")
                    }
                    w.etrtoCode?.let { code ->
                        sb.appendLine("        tire: ${formatScalar(code)}")
                    }
                    sb.appendLine("        rim_mm: ${w.bsdMm}")
                    w.innerRimWidthMm?.let { inner ->
                        sb.appendLine("        inner_rim_width_mm: $inner")
                    }
                    if (!w.widthConfirmed && w.etrtoWidthMm != null) {
                        sb.appendLine("        width_confirmed: false")
                    }
                    sb.appendLine("        valve: ${w.valveType.name.lowercase()}")
                    w.pressureSummary?.takeIf { it.isNotBlank() }?.let { p ->
                        sb.appendLine("        pressure: ${formatScalar(p)}")
                    }
                    if (w.sourceMarking.isNotBlank() && w.sourceMarking != w.etrtoCode) {
                        sb.appendLine("        marking: ${formatScalar(w.sourceMarking)}")
                    }
                }
            }
        }
        return sb.toString()
    }

    /**
     * Parses a Sidewall YAML garage export back into [ImportedBike] records.
     * Ignores comments, blank lines, and unknown keys; drops malformed entries safely.
     */
    fun decode(yamlText: String): List<ImportedBike> {
        if (yamlText.length > MAX_IMPORT_CHARS) {
            throw IllegalArgumentException("YAML file is too large to import (max 512 KB).")
        }
        val bikes = mutableListOf<BikeBuilder>()
        var currentBike: BikeBuilder? = null
        var currentWheel: WheelBuilder? = null
        var inWheelsets = false

        fun flushWheel() {
            val wb = currentWheel ?: return
            currentWheel = null
            wb.buildOrNull()?.let { currentBike?.wheels?.add(it) }
        }

        fun flushBike() {
            flushWheel()
            val bb = currentBike ?: return
            currentBike = null
            if (bb.name.isNotBlank()) {
                bikes.add(bb)
            }
        }

        for (rawLine in yamlText.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val indent = rawLine.indexOfFirst { it != ' ' }.let { if (it < 0) 0 else it }

            when {
                indent == 0 -> {
                    if (trimmed.startsWith("bikes:")) {
                        inWheelsets = false
                    }
                }
                indent in 1..4 && trimmed.startsWith("- ") -> {
                    flushBike()
                    inWheelsets = false
                    val bike = BikeBuilder()
                    currentBike = bike
                    parseKeyValue(trimmed.removePrefix("- ").trim())?.let { (k, v) ->
                        applyBikeField(bike, k, v)
                    }
                }
                indent in 3..5 && currentBike != null -> {
                    val bike = currentBike ?: continue
                    val kv = parseKeyValue(trimmed) ?: continue
                    if (kv.first == "wheelsets") {
                        flushWheel()
                        inWheelsets = kv.second != "[]"
                    } else {
                        inWheelsets = false
                        applyBikeField(bike, kv.first, kv.second)
                    }
                }
                indent >= 6 && currentBike != null && inWheelsets && trimmed.startsWith("- ") -> {
                    flushWheel()
                    val wheel = WheelBuilder()
                    currentWheel = wheel
                    parseKeyValue(trimmed.removePrefix("- ").trim())?.let { (k, v) ->
                        applyWheelField(wheel, k, v)
                    }
                }
                indent >= 7 && currentWheel != null && inWheelsets -> {
                    val wheel = currentWheel ?: continue
                    parseKeyValue(trimmed)?.let { (k, v) ->
                        applyWheelField(wheel, k, v)
                    }
                }
            }
        }
        flushBike()
        return bikes.map { it.build() }
    }

    private fun applyBikeField(bike: BikeBuilder, key: String, rawValue: String) {
        val value = unquote(rawValue)
        when (key) {
            "name" -> bike.name = value.trim()
            "notes" -> bike.notes = value.trim()
            "frame_clearance_mm" -> {
                bike.maxFrameClearanceMm = TireClearanceCalculator.evaluate(value.toIntOrNull())?.measuredGapMm
            }
        }
    }

    private fun applyWheelField(wheel: WheelBuilder, key: String, rawValue: String) {
        val value = unquote(rawValue)
        when (key) {
            "label" -> wheel.label = value.trim()
            "position" -> {
                wheel.position = WheelPosition.entries.firstOrNull {
                    it.name.equals(value.trim(), ignoreCase = true)
                } ?: WheelPosition.BOTH
            }
            "tire" -> {
                val parts = value.split('-', '–')
                if (parts.size == 2) {
                    val w = parts[0].trim().toIntOrNull()
                    val bsd = parts[1].trim().toIntOrNull()
                    if (w != null && w in 15..150) wheel.etrtoWidthMm = w
                    if (bsd != null && bsd in 100..900) wheel.bsdMm = bsd
                }
            }
            "rim_mm" -> value.toIntOrNull()?.takeIf { it in 100..900 }?.let { wheel.bsdMm = it }
            "inner_rim_width_mm" -> value.toIntOrNull()?.takeIf { it in 8..100 }?.let { wheel.innerRimWidthMm = it }
            "width_confirmed" -> wheel.widthConfirmed = !value.equals("false", ignoreCase = true)
            "valve" -> {
                wheel.valveType = ValveType.entries.firstOrNull {
                    it.name.equals(value.trim(), ignoreCase = true)
                } ?: ValveType.UNKNOWN
            }
            "pressure" -> wheel.pressureSummary = value.trim().takeIf { it.isNotEmpty() }
            "marking" -> wheel.sourceMarking = value.trim()
        }
    }

    private fun parseKeyValue(line: String): Pair<String, String>? {
        val idx = line.indexOf(':')
        if (idx <= 0) return null
        val key = line.substring(0, idx).trim()
        val value = line.substring(idx + 1).trim()
        return key to value
    }

    internal fun formatScalar(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace('\n', ' ').trim()
        val needsQuotes = clean.isEmpty() ||
            clean.any { it in ":{}[]#&*!|>'\"%@`" } ||
            clean.startsWith("-") ||
            clean.startsWith("?") ||
            clean.equals("true", ignoreCase = true) ||
            clean.equals("false", ignoreCase = true) ||
            clean.equals("null", ignoreCase = true)
        if (!needsQuotes) return clean
        val escaped = clean.replace("\\", "\\\\").replace("\"", "\\\"")
        return "\"$escaped\""
    }

    internal fun unquote(raw: String): String {
        val t = raw.trim()
        if (t.length >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            val inner = t.substring(1, t.length - 1)
            val sb = StringBuilder(inner.length)
            var i = 0
            while (i < inner.length) {
                if (inner[i] == '\\' && i + 1 < inner.length) {
                    sb.append(inner[i + 1])
                    i += 2
                } else {
                    sb.append(inner[i])
                    i++
                }
            }
            return sb.toString()
        }
        if (t.length >= 2 && t.startsWith("'") && t.endsWith("'")) {
            return t.substring(1, t.length - 1).replace("''", "'")
        }
        return t
    }

    private class BikeBuilder {
        var name: String = ""
        var notes: String = ""
        var maxFrameClearanceMm: Int? = null
        val wheels: MutableList<WheelSpecRecord> = mutableListOf()

        fun build(): ImportedBike = ImportedBike(
            name = name,
            notes = notes,
            maxFrameClearanceMm = maxFrameClearanceMm,
            wheels = wheels.toList()
        )
    }

    private class WheelBuilder {
        var label: String = ""
        var position: WheelPosition = WheelPosition.BOTH
        var etrtoWidthMm: Int? = null
        var bsdMm: Int? = null
        var innerRimWidthMm: Int? = null
        var widthConfirmed: Boolean = true
        var valveType: ValveType = ValveType.UNKNOWN
        var pressureSummary: String? = null
        var sourceMarking: String = ""

        fun buildOrNull(): WheelSpecRecord? {
            val bsd = bsdMm ?: return null
            val defaultMarking = etrtoWidthMm?.let { "$it-$bsd" }
                ?: innerRimWidthMm?.let { "${bsd}x$it" }
                ?: "$bsd"
            return WheelSpecRecord(
                label = label,
                position = position,
                etrtoWidthMm = etrtoWidthMm,
                bsdMm = bsd,
                innerRimWidthMm = innerRimWidthMm,
                widthConfirmed = widthConfirmed,
                sourceMarking = sourceMarking.ifBlank { defaultMarking },
                valveType = valveType,
                pressureSummary = pressureSummary
            )
        }
    }
}
