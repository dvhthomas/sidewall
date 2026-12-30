package dev.sidewall.core

/**
 * Pure-Kotlin builder for external store search links opened in the user's browser.
 *
 * Defaults to a plain, non-tracking search link when no store template is configured.
 * Supports multi-store regional shopping destinations for BOTH inner tubes and replacement tires
 * while keeping the app 100% offline.
 */
data class ShoppingLink(
    val buttonLabel: String,
    val url: String,
    val isAffiliate: Boolean
)

enum class ShopPartType(val displayName: String) {
    INNER_TUBE("Inner Tube"),
    TIRE("Replacement Tire")
}

enum class ShopRegion {
    US,
    EU,
    UK,
    GLOBAL;

    companion object {
        private val EU_COUNTRIES = setOf(
            "DE", "NL", "FR", "IT", "ES", "BE", "AT", "DK", "SE",
            "CH", "PL", "PT", "IE", "NO", "FI", "CZ", "LU", "GR", "HU"
        )

        fun fromCountryCode(countryCode: String?): ShopRegion {
            val code = countryCode?.trim()?.uppercase().orEmpty()
            return when {
                code == "US" || code == "CA" -> US
                code == "GB" -> UK
                code in EU_COUNTRIES -> EU
                else -> GLOBAL
            }
        }
    }
}

data class ShopQueries(
    val tubeQuery: String,
    val euTubeQuery: String,
    val tireQuery: String,
    val euTireQuery: String,
    val specialistTubeQuery: String = tubeQuery,
    val specialistTireQuery: String = tireQuery
) {
    fun primaryQuery(partType: ShopPartType): String = when (partType) {
        ShopPartType.INNER_TUBE -> tubeQuery
        ShopPartType.TIRE -> tireQuery
    }

    fun specialistQuery(partType: ShopPartType): String = when (partType) {
        ShopPartType.INNER_TUBE -> specialistTubeQuery
        ShopPartType.TIRE -> specialistTireQuery
    }
}

data class ShopDestination(
    val id: String,
    val name: String,
    val subtitle: String,
    val url: String,
    val queryUsed: String,
    val isLocalMap: Boolean = false,
    val isAffiliate: Boolean = false
)

object ShoppingLinkBuilder {

    private const val DEFAULT_SEARCH_TEMPLATE = "https://www.google.com/search?tbm=shop&q={query}"
    private const val LOCAL_SHOP_MAPS_URL = "https://www.google.com/maps/search/?api=1&query=bike+shop+near+me"
    private const val QUERY_PLACEHOLDER = "{query}"
    private const val HEX_DIGITS = "0123456789ABCDEF"
    private val etrtoRegex = Regex("""\b(\d{2,3}-\d{3})\b""")
    private val bsdRegex = Regex("""\b(622|630|635|584|571|590|597|559|540|520|507|451|406|349|305|203)\b""")

    fun build(
        query: String,
        storeName: String = "",
        urlTemplate: String = "",
        isAffiliate: Boolean = false
    ): ShoppingLink {
        val cleanQuery = query.trim().ifBlank { "bike inner tube" }
        val encoded = percentEncode(cleanQuery)

        val trimmedTemplate = urlTemplate.trim()
        val validCustomTemplate = trimmedTemplate.startsWith("https://") &&
            trimmedTemplate.contains(QUERY_PLACEHOLDER) &&
            !trimmedTemplate.any { it.isWhitespace() }

        return if (validCustomTemplate) {
            val cleanStore = storeName.trim()
            val label = if (cleanStore.isNotEmpty()) "Search on $cleanStore" else "Search Online"
            ShoppingLink(
                buttonLabel = label,
                url = trimmedTemplate.replace(QUERY_PLACEHOLDER, encoded),
                isAffiliate = isAffiliate
            )
        } else {
            ShoppingLink(
                buttonLabel = "Search Online",
                url = DEFAULT_SEARCH_TEMPLATE.replace(QUERY_PLACEHOLDER, encoded),
                isAffiliate = false
            )
        }
    }

    fun buildQueries(card: MechanicCardModel): ShopQueries {
        val tubeQuery = card.shoppingSearchQuery.trim().ifBlank { "bike inner tube" }
        val etrto = extractEtrtoCode(card)
        val valveShort = MechanicCardFormatter.shortValveSearchTerm(card.valveType)
        val stemToken = if (card.valveType == ValveType.PRESTA) {
            MechanicCardFormatter.explicitPrestaSearchStem(card.rimDepthMm, card.preferredStemLengthMm)
        } else null
        val wheelFamily = extractWheelFamilyToken(card, etrto)

        val specialistTubeQuery = if (wheelFamily != null) {
            buildList {
                add(wheelFamily)
                valveShort?.let { add(it) }
                add("tube")
            }.joinToString(" ")
        } else {
            tubeQuery
        }

        val euTubeQuery = if (etrto != null) {
            buildList {
                add(etrto)
                valveShort?.let { add(it) }
                stemToken?.let { add(it) }
                add("tube")
            }.joinToString(" ")
        } else {
            tubeQuery
        }

        val cleanHeadline = card.primaryHeadline
            .replace('×', 'x')
            .replace("ISO ", "")
            .trim()
        val hasUsableHeadline = cleanHeadline.isNotBlank() &&
            !cleanHeadline.equals("Size not yet read", ignoreCase = true) &&
            !cleanHeadline.equals("Rim marking not read", ignoreCase = true) &&
            !cleanHeadline.endsWith("Rim", ignoreCase = true)
        val tireSizeToken = when {
            hasUsableHeadline -> cleanHeadline
            etrto != null -> etrto
            wheelFamily != null -> wheelFamily
            else -> null
        }
        val tireQuery = listOfNotNull(tireSizeToken, "bike tire").joinToString(" ")

        val specialistTireQuery = if (wheelFamily != null) "$wheelFamily tire" else tireQuery
        val euTireQuery = if (etrto != null) "$etrto tire" else tireQuery

        return ShopQueries(
            tubeQuery = tubeQuery,
            euTubeQuery = euTubeQuery,
            tireQuery = tireQuery,
            euTireQuery = euTireQuery,
            specialistTubeQuery = specialistTubeQuery,
            specialistTireQuery = specialistTireQuery
        )
    }

    fun buildDestinations(
        card: MechanicCardModel,
        partType: ShopPartType,
        countryCode: String? = null,
        customStoreName: String = "",
        customUrlTemplate: String = "",
        customIsAffiliate: Boolean = false
    ): List<ShopDestination> {
        val queries = buildQueries(card)
        val generalQuery = queries.primaryQuery(partType)
        val specialistQuery = queries.specialistQuery(partType)
        val euQuery = when (partType) {
            ShopPartType.INNER_TUBE -> queries.euTubeQuery
            ShopPartType.TIRE -> queries.euTireQuery
        }
        val region = ShopRegion.fromCountryCode(countryCode)
        val encodedGeneral = percentEncode(generalQuery)
        val encodedSpecialist = percentEncode(specialistQuery)
        val encodedEu = percentEncode(euQuery)

        return buildList {
            // Preserve custom configured store template first if valid
            val trimmedTemplate = customUrlTemplate.trim()
            val validCustom = trimmedTemplate.startsWith("https://") &&
                trimmedTemplate.contains(QUERY_PLACEHOLDER) &&
                !trimmedTemplate.any { it.isWhitespace() }
            if (validCustom) {
                val storeLabel = customStoreName.trim().ifBlank { "Featured Store" }
                add(
                    ShopDestination(
                        id = "custom_store",
                        name = storeLabel,
                        subtitle = if (customIsAffiliate) "Partner link" else "Configured store",
                        url = trimmedTemplate.replace(QUERY_PLACEHOLDER, encodedGeneral),
                        queryUsed = generalQuery,
                        isAffiliate = customIsAffiliate
                    )
                )
            }

            add(
                ShopDestination(
                    id = "google_shopping",
                    name = "Google Shopping",
                    subtitle = "Compare prices across stores",
                    url = DEFAULT_SEARCH_TEMPLATE.replace(QUERY_PLACEHOLDER, encodedGeneral),
                    queryUsed = generalQuery
                )
            )

            when (region) {
                ShopRegion.US -> {
                    add(
                        ShopDestination(
                            id = "biketiresdirect",
                            name = "BikeTiresDirect",
                            subtitle = "Huge tire & tube specialist (US)",
                            url = "https://www.biketiresdirect.com/search?kw2=$encodedSpecialist",
                            queryUsed = specialistQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "rei",
                            name = "REI",
                            subtitle = "Shipping or same-day store pickup",
                            url = "https://www.rei.com/search?q=$encodedGeneral",
                            queryUsed = generalQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "jenson_usa",
                            name = "Jenson USA",
                            subtitle = "Wide selection of tubes & tires",
                            url = "https://www.jensonusa.com/search?q=$encodedSpecialist",
                            queryUsed = specialistQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "universal_cycles",
                            name = "Universal Cycles",
                            subtitle = "Hard-to-find sizes & valve adapters",
                            url = "https://www.universalcycles.com/search.php?q=$encodedSpecialist",
                            queryUsed = specialistQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "amazon",
                            name = "Amazon",
                            subtitle = "Fast delivery on common sizes",
                            url = "https://www.amazon.com/s?k=$encodedGeneral",
                            queryUsed = generalQuery
                        )
                    )
                }

                ShopRegion.EU -> {
                    add(
                        ShopDestination(
                            id = "bike24",
                            name = "BIKE24",
                            subtitle = "EU specialist · exact size & code search",
                            url = "https://www.bike24.com/search?searchTerm=$encodedEu",
                            queryUsed = euQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "bike_components",
                            name = "bike-components",
                            subtitle = "Large EU parts & commuter catalog",
                            url = "https://www.bike-components.de/en/s/?keywords=$encodedEu",
                            queryUsed = euQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "amazon",
                            name = "Amazon",
                            subtitle = "Fast delivery on common sizes",
                            url = "https://www.amazon.de/s?k=$encodedEu",
                            queryUsed = euQuery
                        )
                    )
                }

                ShopRegion.UK -> {
                    add(
                        ShopDestination(
                            id = "evans_cycles",
                            name = "Evans Cycles",
                            subtitle = "UK delivery & Click & Collect",
                            url = "https://www.evanscycles.com/searchresults?descriptionfilter=$encodedSpecialist",
                            queryUsed = specialistQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "amazon",
                            name = "Amazon UK",
                            subtitle = "Fast delivery on common sizes",
                            url = "https://www.amazon.co.uk/s?k=$encodedGeneral",
                            queryUsed = generalQuery
                        )
                    )
                }

                ShopRegion.GLOBAL -> {
                    add(
                        ShopDestination(
                            id = "amazon",
                            name = "Amazon",
                            subtitle = "Fast delivery on common sizes",
                            url = "https://www.amazon.com/s?k=$encodedGeneral",
                            queryUsed = generalQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "bike24",
                            name = "BIKE24",
                            subtitle = "International bike parts specialist",
                            url = "https://www.bike24.com/search?searchTerm=$encodedEu",
                            queryUsed = euQuery
                        )
                    )
                    add(
                        ShopDestination(
                            id = "biketiresdirect",
                            name = "BikeTiresDirect",
                            subtitle = "US tire & tube specialist",
                            url = "https://www.biketiresdirect.com/search?kw2=$encodedSpecialist",
                            queryUsed = specialistQuery
                        )
                    )
                }
            }

            add(
                ShopDestination(
                    id = "local_bike_shop",
                    name = "Find a Local Bike Shop",
                    subtitle = "Open Maps & show your shop card in person",
                    url = LOCAL_SHOP_MAPS_URL,
                    queryUsed = generalQuery,
                    isLocalMap = true
                )
            )
        }
    }

    private fun extractEtrtoCode(card: MechanicCardModel): String? {
        etrtoRegex.find(card.secondaryLabel)?.groupValues?.get(1)?.let { return it }
        etrtoRegex.find(card.primaryHeadline)?.groupValues?.get(1)?.let { return it }
        card.shopChecklistLines.forEach { line ->
            etrtoRegex.find(line)?.groupValues?.get(1)?.let { return it }
        }
        return null
    }

    private fun extractWheelFamilyToken(card: MechanicCardModel, etrto: String?): String? {
        if (etrto != null) {
            val parts = etrto.split('-')
            val width = parts.getOrNull(0)?.toIntOrNull()
            val bsd = parts.getOrNull(1)?.toIntOrNull()
            if (bsd != null) {
                return wheelFamilyForBsd(bsd, width)
            }
        }
        val bsdFromCard = bsdRegex.find(card.secondaryLabel)?.groupValues?.get(1)?.toIntOrNull()
            ?: bsdRegex.find(card.primaryHeadline)?.groupValues?.get(1)?.toIntOrNull()
        if (bsdFromCard != null) {
            return wheelFamilyForBsd(bsdFromCard, widthMm = null)
        }
        return null
    }

    private fun wheelFamilyForBsd(bsdMm: Int, widthMm: Int?): String = when (bsdMm) {
        622 -> if (widthMm != null && widthMm >= 48) "29" else "700"
        630 -> "27"
        635 -> "28"
        584 -> if (widthMm != null && widthMm < 44) "650b" else "27.5"
        571 -> if (widthMm != null && widthMm >= 40) "26" else "650c"
        590, 597, 559 -> "26"
        540, 520, 507 -> "24"
        451, 406 -> "20"
        349, 305 -> "16"
        203 -> "12"
        else -> "$bsdMm"
    }

    internal fun percentEncode(input: String): String {
        val bytes = input.encodeToByteArray()
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val code = b.toInt() and 0xFF
            when {
                code in 'a'.code..'z'.code ||
                    code in 'A'.code..'Z'.code ||
                    code in '0'.code..'9'.code ||
                    code == '-'.code || code == '_'.code || code == '.'.code || code == '~'.code -> {
                    sb.append(code.toChar())
                }
                code == ' '.code -> sb.append('+')
                else -> {
                    sb.append('%')
                    sb.append(HEX_DIGITS[(code shr 4) and 0x0F])
                    sb.append(HEX_DIGITS[code and 0x0F])
                }
            }
        }
        return sb.toString()
    }
}
