package dev.sidewall.core

/**
 * Dependency-free, bulletproof, human-readable YAML encoder & decoder for backing up and restoring
 * a rider's entire Sidewall bike garage (bikes, wheelsets, tire sizes, valves, rims,
 * and frame/fork clearance) as tiny plain text.
 */
data class ImportedBike(
    val name: String,
    val notes: String = "",
    val maxFrameClearanceMm: Int? = null,
    val wheels: List<WheelSpecRecord> = emptyList()
)

data class YamlImportResult(
    val bikes: List<ImportedBike>,
    val warnings: List<String> = emptyList(),
    val schemaVersion: Int? = null
)

data class BackupBikePreview(
    val bike: ImportedBike,
    val wheelCount: Int,
    val sizeSummary: String,
    val alreadyInGarage: Boolean
)

data class GarageBackupPreview(
    val items: List<BackupBikePreview>,
    val warnings: List<String> = emptyList(),
    val sourceLabel: String? = null
) {
    val totalBikes: Int get() = items.size
    val totalWheels: Int get() = items.sumOf { it.wheelCount }
    val existingMatchesCount: Int get() = items.count { it.alreadyInGarage }

    fun summaryHeadline(): String {
        val bikeWord = if (totalBikes == 1) "1 bike" else "$totalBikes bikes"
        val wheelWord = if (totalWheels == 1) "1 wheelset" else "$totalWheels wheelsets"
        return "$bikeWord · $wheelWord"
    }

    fun selectedBikes(selectedIndices: Set<Int>): List<ImportedBike> =
        items.mapIndexedNotNull { index, item ->
            if (index in selectedIndices) item.bike else null
        }
}

object GarageYamlCodec {

    const val SCHEMA_VERSION = 1
    const val MAX_IMPORT_CHARS = 512 * 1024

    fun previewImport(
        yamlText: String,
        existingBikes: List<BikeProfile>,
        sourceLabel: String? = null
    ): GarageBackupPreview {
        val decoded = decodeDetailed(yamlText)
        val items = decoded.bikes.mapNotNull { bike ->
            val cleanName = bike.name.trim()
            if (cleanName.isEmpty()) return@mapNotNull null
            val sizes = bike.wheels.map { w ->
                w.etrtoCode ?: "${w.bsdMm} mm rim"
            }.distinct()
            BackupBikePreview(
                bike = bike,
                wheelCount = bike.wheels.size,
                sizeSummary = if (sizes.isEmpty()) "No wheels saved" else sizes.joinToString(", "),
                alreadyInGarage = GarageNaming.findBikeByName(existingBikes, cleanName) != null
            )
        }
        return GarageBackupPreview(
            items = items,
            warnings = decoded.warnings,
            sourceLabel = sourceLabel
        )
    }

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
                    w.rimDepthMm?.let { depth ->
                        sb.appendLine("        rim_depth_mm: $depth")
                    }
                    w.preferredStemLengthMm?.let { stem ->
                        sb.appendLine("        stem_length_mm: $stem")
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
                    if (w.tires.size > 1) {
                        sb.appendLine("        tires:")
                        for (t in w.tires) {
                            val code = t.etrtoCode ?: t.sourceMarking.ifBlank { "${t.bsdMm}" }
                            sb.appendLine("          - tire: ${formatScalar(code)}")
                            if (t.label.isNotBlank()) {
                                sb.appendLine("            label: ${formatScalar(t.label)}")
                            }
                            if (!t.isMounted) {
                                sb.appendLine("            mounted: false")
                            }
                            if (t.position != w.position) {
                                sb.appendLine("            position: ${t.position.name.lowercase()}")
                            }
                            t.pressureSummary?.takeIf { it.isNotBlank() }?.let { p ->
                                sb.appendLine("            pressure: ${formatScalar(p)}")
                            }
                        }
                    }
                }
            }
        }
        return sb.toString()
    }

    /** Convenience wrapper returning only the decoded bikes. */
    fun decode(yamlText: String): List<ImportedBike> = decodeDetailed(yamlText).bikes

    /**
     * Parses a Sidewall YAML garage export with full tolerance for real-world formatting:
     * UTF-8 BOM, CRLF, leading tabs, inline `#` comments, 0-/2-/4-space indentation,
     * unknown future keys, and quoted special characters.
     */
    fun decodeDetailed(yamlText: String): YamlImportResult {
        if (yamlText.length > MAX_IMPORT_CHARS) {
            throw IllegalArgumentException("YAML file is too large to import (max 512 KB).")
        }
        if (yamlText.indexOf('\u0000') >= 0) {
            throw IllegalArgumentException("Selected file looks like binary data, not YAML text.")
        }

        val normalized = yamlText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')

        val bikes = mutableListOf<BikeBuilder>()
        val warnings = mutableListOf<String>()
        var schemaVersion: Int? = null
        var inBikesSection = false
        var inWheelsets = false
        var inTires = false
        var bikeItemIndent: Int? = null
        var wheelItemIndent: Int? = null
        var tireItemIndent: Int? = null
        var currentBike: BikeBuilder? = null
        var currentWheel: WheelBuilder? = null
        var currentTire: TireBuilder? = null

        fun flushTire() {
            val tb = currentTire ?: return
            currentTire = null
            val fallbackBsd = currentWheel?.bsdMm
            val fallbackPos = currentWheel?.position ?: WheelPosition.BOTH
            tb.buildOrNull(fallbackBsd, fallbackPos)?.let { currentWheel?.tires?.add(it) }
        }

        fun flushWheel() {
            flushTire()
            inTires = false
            tireItemIndent = null
            val wb = currentWheel ?: return
            currentWheel = null
            val built = wb.buildOrNull()
            if (built != null) {
                currentBike?.wheels?.add(built)
            } else {
                val bikeName = currentBike?.name?.ifBlank { "unnamed bike" } ?: "bike"
                warnings.add("Skipped a wheelset on '$bikeName' with no valid wheel size (rim_mm or tire).")
            }
        }

        fun flushBike() {
            flushWheel()
            val bb = currentBike ?: return
            currentBike = null
            if (bb.name.isNotBlank()) {
                bikes.add(bb)
            } else {
                warnings.add("Skipped a bike entry with no name.")
            }
        }

        for (rawLine in normalized.lineSequence()) {
            val expanded = expandLeadingTabs(rawLine)
            val content = stripInlineComment(expanded).trim()
            if (content.isEmpty()) continue
            val indent = expanded.indexOfFirst { it != ' ' }.let { if (it < 0) 0 else it }

            // Top-level keys (version:, bikes:, etc.)
            if (indent == 0 && !content.startsWith("- ")) {
                val kv = parseKeyValue(content)
                if (kv != null) {
                    when (kv.first) {
                        "version" -> {
                            val parsedVer = unquote(kv.second).toIntOrNull()
                            schemaVersion = parsedVer
                            if (parsedVer != null && parsedVer > SCHEMA_VERSION) {
                                throw IllegalArgumentException(
                                    "This backup uses newer Sidewall YAML version $parsedVer. Update Sidewall to import it."
                                )
                            }
                        }
                        "bikes" -> {
                            flushBike()
                            inBikesSection = kv.second != "[]"
                            inWheelsets = false
                            inTires = false
                            bikeItemIndent = null
                            wheelItemIndent = null
                            tireItemIndent = null
                        }
                        else -> {
                            // Top-level unknown section closes bikes section
                            flushBike()
                            inBikesSection = false
                            inWheelsets = false
                            inTires = false
                        }
                    }
                }
                continue
            }

            if (!inBikesSection) continue

            // List item (`- ...`) inside `bikes:`, `wheelsets:`, or `tires:`
            if (content.startsWith("- ")) {
                val itemBody = content.removePrefix("- ").trim()
                val curWheelIndent = wheelItemIndent
                val curTireIndent = tireItemIndent
                val isTireItem = inTires &&
                    currentWheel != null &&
                    curWheelIndent != null &&
                    indent > curWheelIndent &&
                    (curTireIndent == null || indent >= curTireIndent)
                val isWheelItem = !isTireItem &&
                    inWheelsets &&
                    currentBike != null &&
                    (bikeItemIndent == null || indent > bikeItemIndent) &&
                    (curWheelIndent == null || indent >= curWheelIndent)

                when {
                    isTireItem -> {
                        if (tireItemIndent == null) tireItemIndent = indent
                        flushTire()
                        val tire = TireBuilder()
                        currentTire = tire
                        parseKeyValue(itemBody)?.let { (k, v) -> applyTireField(tire, k, v) }
                    }
                    isWheelItem -> {
                        if (wheelItemIndent == null) wheelItemIndent = indent
                        flushWheel()
                        val wheel = WheelBuilder()
                        currentWheel = wheel
                        parseKeyValue(itemBody)?.let { (k, v) -> applyWheelField(wheel, k, v, warnings) }
                    }
                    else -> {
                        if (bikeItemIndent == null) bikeItemIndent = indent
                        flushBike()
                        inWheelsets = false
                        wheelItemIndent = null
                        val bike = BikeBuilder()
                        currentBike = bike
                        parseKeyValue(itemBody)?.let { (k, v) -> applyBikeField(bike, k, v, warnings) }
                    }
                }
                continue
            }

            // Key-value property under current tire, current wheelset, or current bike
            val kv = parseKeyValue(content) ?: continue
            val activeTire = currentTire
            val activeWheel = currentWheel
            val activeBike = currentBike
            val tIndent = tireItemIndent
            val wIndent = wheelItemIndent
            if (inTires && activeTire != null && tIndent != null && indent > tIndent) {
                applyTireField(activeTire, kv.first, kv.second)
            } else if (inWheelsets && activeWheel != null && wIndent != null && indent > wIndent) {
                if (kv.first == "tires") {
                    flushTire()
                    inTires = kv.second != "[]"
                    tireItemIndent = null
                } else {
                    flushTire()
                    inTires = false
                    tireItemIndent = null
                    applyWheelField(activeWheel, kv.first, kv.second, warnings)
                }
            } else if (activeBike != null) {
                if (kv.first == "wheelsets") {
                    flushWheel()
                    inWheelsets = kv.second != "[]"
                    wheelItemIndent = null
                } else {
                    inWheelsets = false
                    wheelItemIndent = null
                    applyBikeField(activeBike, kv.first, kv.second, warnings)
                }
            }
        }
        flushBike()

        return YamlImportResult(
            bikes = bikes.map { it.build() },
            warnings = warnings.toList(),
            schemaVersion = schemaVersion
        )
    }

    private fun expandLeadingTabs(line: String): String {
        var i = 0
        while (i < line.length && (line[i] == ' ' || line[i] == '\t')) i++
        if (i == 0 || !line.substring(0, i).contains('\t')) return line
        val prefix = line.substring(0, i).replace("\t", "  ")
        return prefix + line.substring(i)
    }

    internal fun stripInlineComment(line: String): String {
        var inSingle = false
        var inDouble = false
        var escaped = false
        for (i in line.indices) {
            val c = line[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (inDouble && c == '\\') {
                escaped = true
                continue
            }
            if (c == '"' && !inSingle) {
                inDouble = !inDouble
            } else if (c == '\'' && !inDouble) {
                inSingle = !inSingle
            } else if (c == '#' && !inSingle && !inDouble) {
                if (i == 0 || line[i - 1].isWhitespace()) {
                    return line.substring(0, i)
                }
            }
        }
        return line
    }

    private fun applyBikeField(
        bike: BikeBuilder,
        key: String,
        rawValue: String,
        warnings: MutableList<String>
    ) {
        val value = unquote(rawValue)
        when (key) {
            "name" -> bike.name = value.trim()
            "notes" -> bike.notes = value.trim()
            "frame_clearance_mm" -> {
                val parsed = value.toIntOrNull()
                val valid = TireClearanceCalculator.evaluate(parsed)?.measuredGapMm
                if (valid != null) {
                    bike.maxFrameClearanceMm = valid
                } else if (value.isNotBlank()) {
                    warnings.add("Ignored out-of-range frame_clearance_mm '$value' on '${bike.name}'.")
                }
            }
        }
    }

    private fun applyWheelField(
        wheel: WheelBuilder,
        key: String,
        rawValue: String,
        warnings: MutableList<String>
    ) {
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
                } else if (value.isNotBlank()) {
                    warnings.add("Ignored unrecognized tire value '$value'.")
                }
            }
            "rim_mm" -> {
                val bsd = value.toIntOrNull()
                if (bsd != null && bsd in 100..900) {
                    wheel.bsdMm = bsd
                } else if (value.isNotBlank()) {
                    warnings.add("Ignored invalid rim_mm '$value'.")
                }
            }
            "inner_rim_width_mm" -> value.toIntOrNull()?.takeIf { it in 8..100 }?.let { wheel.innerRimWidthMm = it }
            "rim_depth_mm" -> value.toIntOrNull()?.takeIf { it in 10..120 }?.let { wheel.rimDepthMm = it }
            "stem_length_mm" -> value.toIntOrNull()?.takeIf { it in 25..120 }?.let { wheel.preferredStemLengthMm = it }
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

    private fun applyTireField(tire: TireBuilder, key: String, rawValue: String) {
        val value = unquote(rawValue)
        when (key) {
            "label" -> tire.label = value.trim()
            "position" -> {
                tire.position = WheelPosition.entries.firstOrNull {
                    it.name.equals(value.trim(), ignoreCase = true)
                }
            }
            "tire" -> {
                val parts = value.split('-', '–')
                if (parts.size == 2) {
                    val w = parts[0].trim().toIntOrNull()
                    val bsd = parts[1].trim().toIntOrNull()
                    if (w != null && w in 15..150) tire.widthMm = w
                    if (bsd != null && bsd in 100..900) tire.bsdMm = bsd
                }
                if (tire.sourceMarking.isBlank()) tire.sourceMarking = value.trim()
            }
            "mounted" -> tire.isMounted = !value.equals("false", ignoreCase = true)
            "pressure" -> tire.pressureSummary = value.trim().takeIf { it.isNotEmpty() }
            "marking" -> tire.sourceMarking = value.trim()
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

    private class TireBuilder {
        var label: String = ""
        var position: WheelPosition? = null
        var widthMm: Int? = null
        var bsdMm: Int? = null
        var isMounted: Boolean = true
        var pressureSummary: String? = null
        var sourceMarking: String = ""

        fun buildOrNull(fallbackBsd: Int?, fallbackPosition: WheelPosition): TireMountRecord? {
            val bsd = bsdMm ?: fallbackBsd ?: return null
            val defaultMarking = widthMm?.let { "$it-$bsd" } ?: "$bsd"
            return TireMountRecord(
                label = label,
                position = position ?: fallbackPosition,
                widthMm = widthMm,
                bsdMm = bsd,
                widthConfirmed = widthMm != null,
                sourceMarking = sourceMarking.ifBlank { defaultMarking },
                pressureSummary = pressureSummary,
                isMounted = isMounted
            )
        }
    }

    private class WheelBuilder {
        var label: String = ""
        var position: WheelPosition = WheelPosition.BOTH
        var etrtoWidthMm: Int? = null
        var bsdMm: Int? = null
        var innerRimWidthMm: Int? = null
        var rimDepthMm: Int? = null
        var preferredStemLengthMm: Int? = null
        var widthConfirmed: Boolean = true
        var valveType: ValveType = ValveType.UNKNOWN
        var pressureSummary: String? = null
        var sourceMarking: String = ""
        val tires: MutableList<TireMountRecord> = mutableListOf()

        fun buildOrNull(): WheelSpecRecord? {
            val bsd = bsdMm ?: tires.firstOrNull()?.bsdMm ?: return null
            val defaultMarking = etrtoWidthMm?.let { "$it-$bsd" }
                ?: innerRimWidthMm?.let { "${bsd}x$it" }
                ?: "$bsd"
            return WheelSpecRecord(
                label = label,
                position = position,
                etrtoWidthMm = etrtoWidthMm,
                bsdMm = bsd,
                innerRimWidthMm = innerRimWidthMm,
                rimDepthMm = rimDepthMm,
                preferredStemLengthMm = preferredStemLengthMm,
                widthConfirmed = widthConfirmed,
                sourceMarking = sourceMarking.ifBlank { defaultMarking },
                valveType = valveType,
                pressureSummary = pressureSummary,
                tires = tires.toList()
            )
        }
    }
}
