package dev.sidewall.core

/**
 * A single bike match returned by [GarageSearchEngine.search], along with the specific
 * wheelsets, photos, and human-readable reasons that matched the query.
 */
data class BikeSearchHit(
    val bike: BikeProfile,
    val matchedWheels: List<WheelSpecRecord>,
    val matchedPhotos: List<BikePhotoRecord>,
    val matchReasons: List<String>,
    val score: Int
)

/**
 * Unified offline search results across saved bikes, wheelsets, saved photos,
 * ISO/ETRTO wheel standards, and sizing guide topics.
 */
data class GarageSearchResults(
    val query: String,
    val bikes: List<BikeSearchHit> = emptyList(),
    val standards: List<BeadSeatStandard> = emptyList(),
    val guideTopics: List<SizingGuideTopic> = emptyList()
) {
    val totalCount: Int
        get() = bikes.size + standards.size + guideTopics.size

    val isEmpty: Boolean
        get() = totalCount == 0
}

/**
 * Pure KMP search engine across all Sidewall data (user garage + built-in reference standards & guides).
 */
object GarageSearchEngine {

    private val whitespaceRegex = Regex("""\s+""")

    fun search(
        query: String,
        bikes: List<BikeProfile>,
        includeReferenceData: Boolean = true
    ): GarageSearchResults {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return GarageSearchResults(query = "")
        }

        val normalizedQuery = normalize(trimmed)
        val tokens = normalizedQuery.split(whitespaceRegex).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return GarageSearchResults(query = "")
        }

        val bikeHits = bikes
            .mapNotNull { bike -> matchBike(bike, normalizedQuery, tokens) }
            .sortedWith(
                compareByDescending<BikeSearchHit> { it.score }
                    .thenByDescending { it.bike.updatedAtEpochMs }
                    .thenBy { it.bike.name.lowercase() }
            )

        val standardHits = if (includeReferenceData) {
            TireStandards.byBsdMm.values
                .filter { standard -> matchesAllTokens(standardSearchText(standard), tokens) }
                .sortedWith(
                    compareByDescending<BeadSeatStandard> {
                        if (it.bsdMm.toString() == normalizedQuery) 2
                        else if (normalize(it.commonName).contains(normalizedQuery)) 1
                        else 0
                    }.thenByDescending { it.bsdMm }
                )
        } else {
            emptyList()
        }

        val guideHits = if (includeReferenceData) {
            SizingBasicsGuide.topics.filter { topic ->
                matchesAllTokens(guideTopicSearchText(topic), tokens)
            }
        } else {
            emptyList()
        }

        return GarageSearchResults(
            query = trimmed,
            bikes = bikeHits,
            standards = standardHits,
            guideTopics = guideHits
        )
    }

    internal fun normalize(raw: String): String =
        raw.lowercase()
            .replace('×', 'x')
            .replace('–', '-')
            .replace('—', '-')
            .replace('“', '"')
            .replace('”', '"')
            .replace('″', '"')
            .replace('’', '\'')
            .trim()

    private fun matchesAllTokens(haystack: String, tokens: List<String>): Boolean =
        tokens.all { token -> haystack.contains(token) }

    private fun matchesAnyToken(haystack: String, tokens: List<String>): Boolean =
        tokens.any { token -> haystack.contains(token) }

    private fun matchBike(
        bike: BikeProfile,
        normalizedQuery: String,
        tokens: List<String>
    ): BikeSearchHit? {
        val nameNorm = normalize(bike.name)
        val notesNorm = normalize(bike.notes)
        val clearanceNorm = bike.maxFrameClearanceMm?.let { "$it ${it}mm $it mm frame fork clearance" }.orEmpty()

        val wheelTexts = bike.wheels.map { wheel -> wheel to wheelSearchText(wheel) }
        val photoTexts = bike.photos.map { photo -> photo to photoSearchText(photo) }

        val combinedHaystack = buildString {
            append(nameNorm).append(' ')
            append(notesNorm).append(' ')
            append(clearanceNorm).append(' ')
            for ((_, text) in wheelTexts) append(text).append(' ')
            for ((_, text) in photoTexts) append(text).append(' ')
        }

        if (!matchesAllTokens(combinedHaystack, tokens)) {
            return null
        }

        val matchedWheels = wheelTexts
            .filter { (_, text) -> matchesAnyToken(text, tokens) }
            .map { (wheel, _) -> wheel }

        val matchedPhotos = photoTexts
            .filter { (_, text) -> matchesAnyToken(text, tokens) }
            .map { (photo, _) -> photo }

        val reasons = buildList {
            if (matchesAnyToken(nameNorm, tokens)) {
                add("Bike name")
            }
            if (notesNorm.isNotEmpty() && matchesAnyToken(notesNorm, tokens)) {
                add("Notes")
            }
            if (bike.maxFrameClearanceMm != null && matchesAnyToken(clearanceNorm, tokens)) {
                add("Clearance ${bike.maxFrameClearanceMm} mm")
            }
            for (wheel in matchedWheels) {
                val sizeLabel = wheel.etrtoCode ?: "${wheel.bsdMm} mm"
                add("Wheel: ${wheel.displayHeading} ($sizeLabel)")
            }
            for (photo in matchedPhotos) {
                add("Photo: ${photo.kind.displayName}")
            }
        }.distinct()

        var score = 0
        when {
            nameNorm == normalizedQuery -> score += 100
            nameNorm.startsWith(normalizedQuery) -> score += 70
            nameNorm.contains(normalizedQuery) -> score += 50
            matchesAnyToken(nameNorm, tokens) -> score += 30
        }
        for (wheel in matchedWheels) {
            val etrto = wheel.etrtoCode?.let(::normalize)
            if (etrto == normalizedQuery || wheel.bsdMm.toString() == normalizedQuery) {
                score += 40
            } else {
                score += 20
            }
        }
        score += matchedPhotos.size * 10
        if (notesNorm.isNotEmpty() && matchesAnyToken(notesNorm, tokens)) score += 10
        if (bike.maxFrameClearanceMm != null && matchesAnyToken(clearanceNorm, tokens)) score += 10

        return BikeSearchHit(
            bike = bike,
            matchedWheels = matchedWheels,
            matchedPhotos = matchedPhotos,
            matchReasons = reasons,
            score = score
        )
    }

    private fun wheelSearchText(wheel: WheelSpecRecord): String {
        val standard = TireStandards.byBsdMm[wheel.bsdMm]
        return buildString {
            append(normalize(wheel.label)).append(' ')
            append(normalize(wheel.displayHeading)).append(' ')
            append(normalize(wheel.position.displayName)).append(' ')
            wheel.etrtoCode?.let { append(normalize(it)).append(' ') }
            wheel.etrtoWidthMm?.let { append("$it ${it}mm $it mm ") }
            append("${wheel.bsdMm} ${wheel.bsdMm}mm ${wheel.bsdMm} mm ")
            wheel.innerRimWidthMm?.let { rim ->
                append("$rim ${rim}mm ${wheel.bsdMm}x$rim ${wheel.bsdMm}-$rim rim ")
            }
            wheel.maxFrameClearanceMm?.let { gap ->
                append("$gap ${gap}mm $gap mm frame fork clearance ")
            }
            if (wheel.hasFendersOrRack) {
                append("fenders mudguards rack ")
            }
            append(normalize(wheel.sourceMarking)).append(' ')
            append(normalize(wheel.valveType.displayName)).append(' ')
            append(normalize(wheel.valveType.searchTerm)).append(' ')
            wheel.pressureSummary?.let { append(normalize(it)).append(' ') }
            standard?.let { append(standardSizeFamiliesText(it)) }
        }
    }

    private fun standardSizeFamiliesText(standard: BeadSeatStandard): String = buildString {
        append(normalize(standard.commonName)).append(' ')
        standard.frenchFamily?.let { append(normalize(it)).append(' ') }
        append(normalize(standard.imperialFamily))
    }

    private fun photoSearchText(photo: BikePhotoRecord): String = buildString {
        append(normalize(photo.kind.displayName)).append(' ')
        append(normalize(photo.caption)).append(' ')
        append(normalize(photo.parsedRawText)).append(' ')
        append(normalize(photo.relativeFileName))
    }

    private fun standardSearchText(standard: BeadSeatStandard): String = buildString {
        append("${standard.bsdMm} ${standard.bsdMm}mm ${standard.bsdMm} mm ")
        append(normalize(standard.commonName)).append(' ')
        standard.frenchFamily?.let { append(normalize(it)).append(' ') }
        append(normalize(standard.imperialFamily)).append(' ')
        append(normalize(standard.typicalBikes))
    }

    private fun guideTopicSearchText(topic: SizingGuideTopic): String = buildString {
        append(normalize(topic.title)).append(' ')
        append(normalize(topic.summary)).append(' ')
        append(normalize(topic.category.name.replace('_', ' '))).append(' ')
        for (point in topic.points) {
            append(normalize(point)).append(' ')
        }
    }
}
