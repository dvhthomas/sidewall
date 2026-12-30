package dev.sidewall.core

import kotlinx.serialization.Serializable

@Serializable
enum class ValveType(val displayName: String, val searchTerm: String) {
    PRESTA("Presta (SV)", "Presta valve"),
    SCHRADER("Schrader (AV)", "Schrader valve"),
    UNKNOWN("Check valve on rim", "check valve")
}

@Serializable
enum class WheelPosition(val displayName: String) {
    BOTH("Both Wheels"),
    FRONT("Front Wheel"),
    REAR("Rear Wheel")
}

@Serializable
enum class BikePhotoKind(val displayName: String) {
    SIDEWALL("Tire Sidewall"),
    VALVE("Valve Stem"),
    RIM("Wheel Rim"),
    TUBE_BOX("Old Tube Box")
}

@Serializable
data class BikePhotoRecord(
    val id: String,
    val kind: BikePhotoKind,
    val relativeFileName: String,
    val caption: String = "",
    val capturedAtEpochMs: Long,
    val parsedRawText: String = ""
)

/**
 * A single tire mounted on (or kept for) a wheelset.
 * Most riders have 1 tire per wheelset; power users can track seasonal or front/rear tires on the same rim.
 */
@Serializable
data class TireMountRecord(
    val id: String = "",
    val label: String = "",
    val position: WheelPosition = WheelPosition.BOTH,
    val widthMm: Int? = null,
    val bsdMm: Int,
    val widthConfirmed: Boolean = true,
    val sourceMarking: String,
    val pressureSummary: String? = null,
    val isMounted: Boolean = true
) {
    val etrtoCode: String?
        get() = widthMm?.let { "$it-$bsdMm" }
}

/**
 * Wheelset (rim + mounted/spare tires) belonging to a bike.
 *
 * Rim measurements ([innerRimWidthMm], [rimDepthMm]) stay null until the rider actually scans or enters them.
 * [tires] holds the wheelset's tire list; for legacy single-tire records where [tires] is empty,
 * [effectiveTires] and [activeTire] synthesize the single tire cleanly without breaking persisted JSON.
 */
@Serializable
data class WheelSpecRecord(
    val id: String = "",
    val label: String = "",
    val position: WheelPosition = WheelPosition.BOTH,
    val etrtoWidthMm: Int? = null,
    val bsdMm: Int,
    val innerRimWidthMm: Int? = null,
    val rimDepthMm: Int? = null,
    val widthConfirmed: Boolean = true,
    val sourceMarking: String,
    val valveType: ValveType = ValveType.UNKNOWN,
    val pressureSummary: String? = null,
    val tires: List<TireMountRecord> = emptyList()
) {
    val etrtoCode: String?
        get() = etrtoWidthMm?.let { "$it-$bsdMm" }

    val displayHeading: String
        get() = if (label.isNotBlank()) "${label.trim()} · ${position.displayName}" else position.displayName

    val hasRimDetails: Boolean
        get() = innerRimWidthMm != null || rimDepthMm != null

    val effectiveTires: List<TireMountRecord>
        get() = if (tires.isNotEmpty()) {
            tires
        } else if (etrtoWidthMm != null || sourceMarking.isNotBlank()) {
            listOf(
                TireMountRecord(
                    id = id.ifBlank { "tire_${position.name.lowercase()}" },
                    position = position,
                    widthMm = etrtoWidthMm,
                    bsdMm = bsdMm,
                    widthConfirmed = widthConfirmed,
                    sourceMarking = sourceMarking,
                    pressureSummary = pressureSummary,
                    isMounted = true
                )
            )
        } else {
            emptyList()
        }

    val activeTire: TireMountRecord?
        get() = effectiveTires.firstOrNull { it.isMounted } ?: effectiveTires.firstOrNull()
}

/**
 * Sync-ready local bike profile. Uses stable UUIDs and epoch timestamps so a future
 * optional cloud-backup milestone can sync records without schema breakage.
 */
@Serializable
data class BikeProfile(
    val id: String,
    val name: String,
    val notes: String = "",
    val maxFrameClearanceMm: Int? = null,
    val wheels: List<WheelSpecRecord> = emptyList(),
    val photos: List<BikePhotoRecord> = emptyList(),
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class BikeGarageSnapshot(
    val schemaVersion: Int = 1,
    val bikes: List<BikeProfile> = emptyList()
)

/**
 * Privacy-safe JSON sidecar written alongside an EXIF-stripped exported photo sample.
 * `bikeLabel` defaults to null so personal/family names are never exported unless opted in.
 */
@Serializable
data class TrainingSampleSidecar(
    val schemaVersion: Int = 1,
    val photoKind: BikePhotoKind,
    val etrtoCode: String?,
    val bsdMm: Int?,
    val widthConfirmed: Boolean,
    val rawText: String,
    val valveType: ValveType,
    val exportedAtEpochMs: Long,
    val bikeLabel: String? = null
)

object GarageNaming {
    private val disallowedChars = Regex("""[^a-z0-9]+""")

    /**
     * Converts any user-supplied bike name or identifier into a safe, path-traversal-proof
     * filename component containing only lowercase ASCII alphanumerics and underscores.
     */
    fun sanitizeFileComponent(raw: String, fallback: String = "bike"): String {
        val normalized = raw
            .lowercase()
            .replace("'", "")
            .replace("\"", "")
            .let { disallowedChars.replace(it, "_") }
            .trim('_')
            .take(40)
        return normalized.ifEmpty { fallback }
    }

    /** The saved bike a typed name would merge into (case- and edge-space-insensitive), if any. */
    fun findBikeByName(bikes: List<BikeProfile>, typedName: String): BikeProfile? {
        val wanted = typedName.trim()
        if (wanted.isEmpty()) return null
        return bikes.firstOrNull { it.name.trim().equals(wanted, ignoreCase = true) }
    }
}
