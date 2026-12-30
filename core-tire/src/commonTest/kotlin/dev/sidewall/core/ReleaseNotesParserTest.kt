package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReleaseNotesParserTest {

    private val sampleChangelog = """
        # Sidewall Release Notes

        Intro paragraph ignored.

        ## v0.9.10 — 2026-12-30
        - **Search across all your data**: Find bikes, `35-622` tires, and guides offline.
        * **Aligned pills**: Tire, Valve, and Rim pills sit on one line.

        ## v0.9.9 - 2026-12-29
        - Frame clearance photos added.

        ## v0.9.8
        - Multiplatform core ready.

        ## Unreleased
    """.trimIndent()

    @Test
    fun `blank markdown returns empty list`() {
        assertTrue(ReleaseNotesParser.parse("   \n  ").isEmpty())
    }

    @Test
    fun `parses versions dates and plain-text bullets`() {
        val entries = ReleaseNotesParser.parse(sampleChangelog)
        assertEquals(3, entries.size)

        assertEquals("v0.9.10", entries[0].version)
        assertEquals("2026-12-30", entries[0].date)
        assertEquals(
            listOf(
                "Search across all your data: Find bikes, 35-622 tires, and guides offline.",
                "Aligned pills: Tire, Valve, and Rim pills sit on one line."
            ),
            entries[0].highlights
        )

        assertEquals("v0.9.9", entries[1].version)
        assertEquals("2026-12-29", entries[1].date)

        assertEquals("v0.9.8", entries[2].version)
        assertNull(entries[2].date)
    }

    @Test
    fun `finds entry by version with or without leading v`() {
        val entries = ReleaseNotesParser.parse(sampleChangelog)
        assertEquals("v0.9.10", ReleaseNotesParser.findForVersion(entries, "0.9.10")?.version)
        assertEquals("v0.9.10", ReleaseNotesParser.findForVersion(entries, "v0.9.10")?.version)
        assertNull(ReleaseNotesParser.findForVersion(entries, "9.9.9"))
        assertNull(ReleaseNotesParser.findForVersion(entries, "   "))
    }
}
