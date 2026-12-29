package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SizingBasicsGuideTest {

    @Test
    fun `covers tire sizing, tire width, rim bead width, and frame fork clearance`() {
        val ids = SizingBasicsGuide.topics.map { it.id }.toSet()
        assertTrue("tire-sizing-basics" in ids)
        assertTrue("tire-width" in ids)
        assertTrue("rim-bead-width" in ids)
        assertTrue("frame-fork-clearance" in ids)
        assertTrue(SizingBasicsGuide.topics.all { it.summary.isNotBlank() && it.points.isNotEmpty() })
    }

    @Test
    fun `links to Sheldon Brown tire sizing reference article`() {
        val article = SizingBasicsGuide.sourceArticle
        assertTrue(article.url.startsWith("https://www.sheldonbrown.com/tire-sizing"))
        assertTrue(article.author.contains("Sheldon Brown"))
    }

    @Test
    fun `user-facing copy avoids insider jargon like locks in or normally runs`() {
        val allText = buildList {
            SizingBasicsGuide.topics.forEach { t ->
                add(t.title)
                add(t.summary)
                addAll(t.points)
            }
            FieldGuidance.huntTips.forEach {
                add(it.title)
                add(it.detail)
            }
            RimMarkingParser.analyze("ETRTO 622-19").warnings.forEach {
                add(it.title)
                add(it.detail)
            }
            SidewallParser.analyze("29er TR").warnings.forEach {
                add(it.title)
                add(it.detail)
            }
        }.joinToString("\n").lowercase()

        assertFalse(allText.contains("locks in"), "Avoid 'locks in' in rider-facing copy")
        assertFalse(allText.contains("normally runs"), "Avoid 'normally runs' in rider-facing copy")
        assertFalse(allText.contains("running tubeless"), "Avoid 'running tubeless' in rider-facing copy")
        assertFalse(allText.contains("never lies"), "Avoid 'never lies' in rider-facing copy")

        val guideText = SizingBasicsGuide.topics.flatMap { listOf(it.title, it.summary) + it.points }
            .joinToString("\n")
            .lowercase()
        assertFalse(guideText.contains("bead-seat diameter"), "Keep Help guide free of 'bead-seat diameter' jargon")
        assertFalse(guideText.contains("bead hooks"), "Keep Help guide free of 'bead hooks' jargon")
        assertFalse(guideText.contains("calipers"), "Keep Help guide free of 'calipers' jargon")
    }
}
