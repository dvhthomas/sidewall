package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShoppingLinkBuilderTest {

    @Test
    fun `defaults to plain non-affiliate search when template is unset`() {
        val link = ShoppingLinkBuilder.build("700x28-38c Presta valve bike inner tube")
        assertEquals("Search Online", link.buttonLabel)
        assertEquals(
            "https://www.google.com/search?tbm=shop&q=700x28-38c+Presta+valve+bike+inner+tube",
            link.url
        )
        assertFalse(link.isAffiliate)
    }

    @Test
    fun `uses configured HTTPS affiliate template and store name`() {
        val link = ShoppingLinkBuilder.build(
            query = "26x1.75-2.125 Schrader valve bike inner tube",
            storeName = "Jenson USA",
            urlTemplate = "https://www.jensonusa.com/search?q={query}&ref=sidewall",
            isAffiliate = true
        )
        assertEquals("Search on Jenson USA", link.buttonLabel)
        assertEquals(
            "https://www.jensonusa.com/search?q=26x1.75-2.125+Schrader+valve+bike+inner+tube&ref=sidewall",
            link.url
        )
        assertTrue(link.isAffiliate)
    }

    @Test
    fun `rejects non-HTTPS or malformed templates and falls back safely`() {
        val httpLink = ShoppingLinkBuilder.build(
            query = "700x28-38c bike inner tube",
            storeName = "Bad",
            urlTemplate = "http://example.com/search?q={query}",
            isAffiliate = true
        )
        assertFalse(httpLink.isAffiliate)
        assertTrue(httpLink.url.startsWith("https://www.google.com/search?tbm=shop&q="))

        val missingPlaceholder = ShoppingLinkBuilder.build(
            query = "700x28-38c bike inner tube",
            storeName = "Bad",
            urlTemplate = "https://example.com/search",
            isAffiliate = true
        )
        assertFalse(missingPlaceholder.isAffiliate)
        assertEquals("Search Online", missingPlaceholder.buttonLabel)
    }

    @Test
    fun `percent-encodes special characters and falls back on blank query`() {
        val encoded = ShoppingLinkBuilder.percentEncode("24x1 1/8\" & Presta")
        assertEquals("24x1+1%2F8%22+%26+Presta", encoded)

        val blank = ShoppingLinkBuilder.build("   ")
        assertTrue(blank.url.endsWith("q=bike+inner+tube"))
    }

    @Test
    fun `maps country codes to US UK EU and GLOBAL regions`() {
        assertEquals(ShopRegion.US, ShopRegion.fromCountryCode("US"))
        assertEquals(ShopRegion.US, ShopRegion.fromCountryCode("ca"))
        assertEquals(ShopRegion.UK, ShopRegion.fromCountryCode("GB"))
        assertEquals(ShopRegion.EU, ShopRegion.fromCountryCode("NL"))
        assertEquals(ShopRegion.EU, ShopRegion.fromCountryCode("DE"))
        assertEquals(ShopRegion.GLOBAL, ShopRegion.fromCountryCode("JP"))
        assertEquals(ShopRegion.GLOBAL, ShopRegion.fromCountryCode(null))
    }

    @Test
    fun `builds distinct inner tube and replacement tire queries with brand-agnostic EU ETRTO`() {
        val analysis = SidewallParser.analyze("37-622 700x35C")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            preferredSystem = MeasurementSystem.FRENCH,
            rimDepthMm = 40,
            preferredStemLengthMm = 60
        )
        val queries = ShoppingLinkBuilder.buildQueries(card)
        assertTrue(queries.tubeQuery.contains("Presta", ignoreCase = true))
        assertTrue(queries.tubeQuery.contains("60mm"))
        assertFalse(queries.tubeQuery.contains("valve", ignoreCase = true))
        assertEquals("700 Presta tube", queries.specialistTubeQuery)
        assertEquals("37-622 Presta 60mm tube", queries.euTubeQuery)
        assertFalse(queries.euTubeQuery.contains("Schwalbe", ignoreCase = true))
        assertEquals("700x37C bike tire", queries.tireQuery)
        assertEquals("700 tire", queries.specialistTireQuery)
        assertEquals("37-622 tire", queries.euTireQuery)
    }

    @Test
    fun `builds US specialist destinations with working kw2 parameter and concise specialist queries`() {
        val analysis = SidewallParser.analyze("55-622 700x55C")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            preferredSystem = MeasurementSystem.FRENCH
        )
        val queries = ShoppingLinkBuilder.buildQueries(card)
        assertEquals("29x2.1-2.4 Presta bike inner tube", queries.tubeQuery)
        assertEquals("29 Presta tube", queries.specialistTubeQuery)
        assertEquals("55-622 Presta tube", queries.euTubeQuery)
        assertEquals("700x55C bike tire", queries.tireQuery)
        assertEquals("29 tire", queries.specialistTireQuery)
        assertEquals("55-622 tire", queries.euTireQuery)

        val destinations = ShoppingLinkBuilder.buildDestinations(
            card = card,
            partType = ShopPartType.INNER_TUBE,
            countryCode = "US"
        )
        val byId = destinations.associateBy { it.id }
        assertTrue("google_shopping" in byId)
        assertTrue("biketiresdirect" in byId)
        assertTrue("rei" in byId)
        assertTrue("jenson_usa" in byId)
        assertTrue("universal_cycles" in byId)
        assertTrue("amazon" in byId)
        assertTrue("local_bike_shop" in byId)
        assertTrue(destinations.all { it.url.startsWith("https://") })

        assertEquals(
            "https://www.biketiresdirect.com/search?kw2=29+Presta+tube",
            byId.getValue("biketiresdirect").url
        )
        assertEquals(
            "https://www.jensonusa.com/search?q=29+Presta+tube",
            byId.getValue("jenson_usa").url
        )
        assertEquals(
            "https://www.universalcycles.com/search.php?q=29+Presta+tube",
            byId.getValue("universal_cycles").url
        )
        assertEquals(
            "https://www.rei.com/search?q=29x2.1-2.4+Presta+bike+inner+tube",
            byId.getValue("rei").url
        )
        assertEquals(
            "https://www.amazon.com/s?k=29x2.1-2.4+Presta+bike+inner+tube",
            byId.getValue("amazon").url
        )
    }

    @Test
    fun `builds EU destinations with BIKE24 and bike-components and UK with Evans Cycles`() {
        val analysis = SidewallParser.analyze("47-622")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.DUNLOP,
            preferredSystem = MeasurementSystem.FRENCH
        )
        val eu = ShoppingLinkBuilder.buildDestinations(card, ShopPartType.TIRE, countryCode = "NL")
        assertTrue(eu.any { it.id == "bike24" && it.url.contains("47-622") })
        assertTrue(eu.any { it.id == "bike_components" })

        val uk = ShoppingLinkBuilder.buildDestinations(card, ShopPartType.INNER_TUBE, countryCode = "GB")
        assertTrue(uk.any { it.id == "evans_cycles" && it.url.contains("700+Dunlop+tube") })
        assertTrue(uk.any { it.id == "amazon" && it.url.contains("amazon.co.uk") })
    }

    @Test
    fun `maps wheel BSD families cleanly for specialist tube and tire queries`() {
        val cases = listOf(
            "32-630" to "27",
            "40-635" to "28",
            "38-584" to "650b",
            "54-584" to "27.5",
            "25-571" to "650c",
            "47-571" to "26",
            "50-559" to "26",
            "47-507" to "24",
            "47-406" to "20",
            "35-349" to "16",
            "47-203" to "12"
        )
        cases.forEach { (etrto, expectedFamily) ->
            val card = MechanicCardFormatter.fromSidewallAnalysis(
                analysis = SidewallParser.analyze(etrto),
                valveType = ValveType.SCHRADER
            )
            val queries = ShoppingLinkBuilder.buildQueries(card)
            assertEquals("$expectedFamily Schrader tube", queries.specialistTubeQuery, "Failed for $etrto")
            assertEquals("$expectedFamily tire", queries.specialistTireQuery, "Failed for $etrto")
        }

        // Rim-only fallback card extracts BSD from headline/secondary without duplicating "Rim" in tire query
        val rimCard = MechanicCardFormatter.fromRimAnalysis(
            rimAnalysis = RimMarkingParser.analyze("ETRTO 622x19C"),
            valveType = ValveType.SCHRADER
        )
        val rimQueries = ShoppingLinkBuilder.buildQueries(rimCard)
        assertEquals("700 Schrader tube", rimQueries.specialistTubeQuery)
        assertEquals("700 tire", rimQueries.specialistTireQuery)
        assertEquals("700 bike tire", rimQueries.tireQuery)
    }

    @Test
    fun `builds GLOBAL destinations and honors custom store templates`() {
        val analysis = SidewallParser.analyze("50-559 26x1.95")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.SCHRADER,
            preferredSystem = MeasurementSystem.IMPERIAL
        )
        val global = ShoppingLinkBuilder.buildDestinations(
            card = card,
            partType = ShopPartType.TIRE,
            countryCode = "JP",
            customStoreName = "Partner Bike Co",
            customUrlTemplate = "https://partner.example/search?q={query}",
            customIsAffiliate = true
        )
        assertEquals("custom_store", global.first().id)
        assertEquals("Partner Bike Co", global.first().name)
        assertTrue(global.first().isAffiliate)
        assertTrue(global.any { it.id == "bike24" })
        assertTrue(global.any { it.id == "biketiresdirect" && it.url == "https://www.biketiresdirect.com/search?kw2=26+tire" })
        assertTrue(global.any { it.id == "amazon" })
        assertTrue(global.last().isLocalMap)

        val unnamedCustom = ShoppingLinkBuilder.buildDestinations(
            card = card,
            partType = ShopPartType.INNER_TUBE,
            countryCode = "AU",
            customStoreName = "",
            customUrlTemplate = "https://partner.example/search?q={query}",
            customIsAffiliate = false
        )
        assertEquals("Featured Store", unnamedCustom.first().name)
        assertFalse(unnamedCustom.first().isAffiliate)

        val rejectedCustom = ShoppingLinkBuilder.buildDestinations(
            card = card,
            partType = ShopPartType.INNER_TUBE,
            countryCode = "AU",
            customStoreName = "Bad",
            customUrlTemplate = "https://partner.example/search with space?q={query}",
            customIsAffiliate = true
        )
        assertFalse(rejectedCustom.any { it.id == "custom_store" })
    }

    @Test
    fun `handles fallback queries when size is absent`() {
        val emptyCard = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = SidewallParser.analyze(""),
            valveType = ValveType.UNKNOWN
        ).copy(
            primaryHeadline = "Size not yet read",
            secondaryLabel = "No ETRTO",
            shoppingSearchQuery = "   ",
            tubeBuyingGuide = null
        )
        val emptyQueries = ShoppingLinkBuilder.buildQueries(emptyCard)
        assertEquals("bike inner tube", emptyQueries.tubeQuery)
        assertEquals("bike inner tube", emptyQueries.specialistTubeQuery)
        assertEquals("bike inner tube", emptyQueries.euTubeQuery)
        assertEquals("bike tire", emptyQueries.tireQuery)
        assertEquals("bike tire", emptyQueries.specialistTireQuery)
        assertEquals("bike tire", emptyQueries.euTireQuery)

        val etrtoOnlyCard = emptyCard.copy(
            primaryHeadline = "ISO 55-584",
            secondaryLabel = "55-584",
            valveType = ValveType.PRESTA,
            preferredStemLengthMm = 48,
            shoppingSearchQuery = "55-584 Presta 48mm inner tube"
        )
        val etrtoQueries = ShoppingLinkBuilder.buildQueries(etrtoOnlyCard)
        assertEquals("55-584 Presta 48mm tube", etrtoQueries.euTubeQuery)
        assertEquals("27.5 Presta tube", etrtoQueries.specialistTubeQuery)
        assertEquals("55-584 bike tire", etrtoQueries.tireQuery)
        assertEquals("27.5 tire", etrtoQueries.specialistTireQuery)
        assertEquals("55-584 tire", etrtoQueries.euTireQuery)
    }

    @Test
    fun `never emits brand-locked or overly specific queries across common sizes and regions`() {
        val sampleSizes = listOf("25-622", "37-622", "55-622", "54-584", "50-559", "32-630", "47-406")
        val countries = listOf("US", "DE", "GB", "JP")
        val forbiddenBrands = listOf("schwalbe", "continental")

        for (size in sampleSizes) {
            val card = MechanicCardFormatter.fromSidewallAnalysis(
                analysis = SidewallParser.analyze(size),
                valveType = ValveType.PRESTA,
                preferredSystem = MeasurementSystem.FRENCH
            )
            val queries = ShoppingLinkBuilder.buildQueries(card)
            val allQueries = listOf(
                queries.tubeQuery,
                queries.specialistTubeQuery,
                queries.euTubeQuery,
                queries.tireQuery,
                queries.specialistTireQuery,
                queries.euTireQuery
            )
            for (q in allQueries) {
                val lower = q.lowercase()
                for (brand in forbiddenBrands) {
                    assertFalse(lower.contains(brand), "Query '$q' for $size must not lock to brand $brand")
                }
                assertFalse(lower.contains("valve"), "Query '$q' for $size must not include redundant 'valve'")
                assertFalse(lower.contains("48mm"), "Query '$q' for $size must not force 48mm on standard rim")
                assertFalse(q.contains(".10") || q.contains(".40"), "Query '$q' for $size must not have trailing zeros")
            }
            assertTrue(queries.specialistTubeQuery.split(" ").size <= 3, "Specialist tube query too verbose: ${queries.specialistTubeQuery}")
            assertTrue(queries.specialistTireQuery.split(" ").size <= 2, "Specialist tire query too verbose: ${queries.specialistTireQuery}")

            for (country in countries) {
                for (part in ShopPartType.entries) {
                    val dests = ShoppingLinkBuilder.buildDestinations(card, part, countryCode = country)
                    for (dest in dests) {
                        assertFalse(
                            dest.url.contains("biketiresdirect.com/search?kw="),
                            "BikeTiresDirect must use ?kw2=, got ${dest.url}"
                        )
                    }
                }
            }
        }
    }
}
