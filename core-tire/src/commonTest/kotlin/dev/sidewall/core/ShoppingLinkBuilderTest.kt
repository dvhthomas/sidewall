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
    fun `builds distinct inner tube and replacement tire queries with EU ETRTO and Schwalbe codes`() {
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
        assertTrue(queries.euTubeQuery.contains("SV17") || queries.euTubeQuery.contains("37-622"))
        assertTrue(queries.tireQuery.contains("bike tire", ignoreCase = true))
        assertTrue(queries.tireQuery.contains("37-622"))
        assertTrue(queries.euTireQuery.contains("37-622"))
    }

    @Test
    fun `builds US specialist destinations plus Google Shopping Amazon and Local Bike Shop`() {
        val analysis = SidewallParser.analyze("55-622 700x55C")
        val card = MechanicCardFormatter.fromSidewallAnalysis(
            analysis = analysis,
            valveType = ValveType.PRESTA,
            preferredSystem = MeasurementSystem.FRENCH
        )
        val destinations = ShoppingLinkBuilder.buildDestinations(
            card = card,
            partType = ShopPartType.INNER_TUBE,
            countryCode = "US"
        )
        val ids = destinations.map { it.id }
        assertTrue("google_shopping" in ids)
        assertTrue("biketiresdirect" in ids)
        assertTrue("rei" in ids)
        assertTrue("jenson_usa" in ids)
        assertTrue("amazon" in ids)
        assertTrue("local_bike_shop" in ids)
        assertTrue(destinations.all { it.url.startsWith("https://") })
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
        assertTrue(uk.any { it.id == "evans_cycles" })
        assertTrue(uk.any { it.id == "amazon" && it.url.contains("amazon.co.uk") })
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
        assertTrue(global.any { it.id == "biketiresdirect" })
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
    fun `handles fallback queries when size or Schwalbe code is absent`() {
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
        assertEquals("bike inner tube", emptyQueries.euTubeQuery)
        assertEquals("bike tire", emptyQueries.tireQuery)
        assertEquals("bike tire", emptyQueries.euTireQuery)

        val etrtoOnlyCard = emptyCard.copy(
            primaryHeadline = "ISO 55-584",
            secondaryLabel = "55-584",
            valveType = ValveType.PRESTA,
            preferredStemLengthMm = 48,
            shoppingSearchQuery = "55-584 Presta 48mm inner tube"
        )
        val etrtoQueries = ShoppingLinkBuilder.buildQueries(etrtoOnlyCard)
        assertTrue(etrtoQueries.euTubeQuery.contains("55-584"))
        assertTrue(etrtoQueries.euTubeQuery.contains("Presta"))
        assertTrue(etrtoQueries.euTubeQuery.contains("48mm"))
        assertEquals("55-584 bike tire", etrtoQueries.tireQuery)
        assertEquals("55-584 bike tire", etrtoQueries.euTireQuery)
    }
}
