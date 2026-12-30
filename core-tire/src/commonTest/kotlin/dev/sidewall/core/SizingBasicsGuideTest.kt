package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SizingBasicsGuideTest {

    @Test
    fun `covers tire sizing tire width rim bead width valve stem length and frame fork clearance`() {
        val ids = SizingBasicsGuide.topics.map { it.id }.toSet()
        assertTrue("tire-sizing-basics" in ids)
        assertTrue("tire-width" in ids)
        assertTrue("rim-bead-width" in ids)
        assertTrue("frame-fork-clearance" in ids)
        assertTrue(SizingBasicsGuide.TOPIC_VALVE_STEM_LENGTH in ids)
        assertTrue(SizingBasicsGuide.topics.all { it.summary.isNotBlank() && it.points.isNotEmpty() })
    }

    @Test
    fun `findTopic resolves known topic ids and returns null for unknown ids`() {
        val topic = SizingBasicsGuide.findTopic(SizingBasicsGuide.TOPIC_VALVE_STEM_LENGTH)
        assertTrue(topic != null && topic.category == GuideCategory.INNER_TUBE)
        assertTrue(SizingBasicsGuide.findTopic("does-not-exist") == null)
    }

    @Test
    fun `valve stem length tiers cover standard 40-48mm medium 60mm and tall 80mm rims`() {
        val tiers = SizingBasicsGuide.valveStemLengthTiers
        assertTrue(tiers.size == 3)
        assertTrue(tiers.any { it.recommendedStemMm.contains("40–48") })
        assertTrue(tiers.any { it.recommendedStemMm.contains("60") })
        assertTrue(tiers.any { it.recommendedStemMm.contains("80") })
        assertTrue(tiers.all { it.rimHeightLabel.isNotBlank() && it.rimHeightExample.isNotBlank() })
    }

    @Test
    fun `links to Sheldon Brown tire sizing reference article and official ISO 5775 standards`() {
        val article = SizingBasicsGuide.sourceArticle
        assertTrue(article.url.startsWith("https://www.sheldonbrown.com/tire-sizing"))
        assertTrue(article.author.contains("Sheldon Brown"))

        val standards = SizingBasicsGuide.officialStandards
        assertTrue(standards.size == 2)
        assertTrue(standards.any { it.title.contains("ISO 5775-1") && it.url == "https://www.iso.org/standard/80740.html" })
        assertTrue(standards.any { it.title.contains("ISO 5775-2") && it.url == "https://www.iso.org/standard/79924.html" })
        assertTrue(standards.all { it.author.contains("ISO") && it.description.isNotBlank() })
    }

    @Test
    fun `user-facing copy avoids insider jargon like locks in normally runs or deep aero`() {
        val allText = buildList {
            SizingBasicsGuide.topics.forEach { t ->
                add(t.title)
                add(t.summary)
                addAll(t.points)
            }
            SizingBasicsGuide.valveStemLengthTiers.forEach { tier ->
                add(tier.rimHeightLabel)
                add(tier.rimHeightExample)
                add(tier.recommendedStemMm)
            }
            FieldGuidance.huntTips.forEach {
                add(it.title)
                add(it.detail)
            }
            TireStandards.valveGuide.forEach {
                add(it.howToSpot)
                add(it.tip)
            }
            ValveType.entries.forEach {
                add(TubeBuyingGuideBuilder.valveStemGuidance(it))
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
        assertFalse(allText.contains("deep aero"), "Avoid unexplained 'deep aero' jargon in rider-facing copy")

        val guideText = SizingBasicsGuide.topics.flatMap { listOf(it.title, it.summary) + it.points }
            .joinToString("\n")
            .lowercase()
        assertFalse(guideText.contains("bead-seat diameter"), "Keep Help guide free of 'bead-seat diameter' jargon")
        assertFalse(guideText.contains("bead hooks"), "Keep Help guide free of 'bead hooks' jargon")
        assertFalse(guideText.contains("calipers"), "Keep Help guide free of 'calipers' jargon")
    }
}
