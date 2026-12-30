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
}
