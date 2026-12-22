package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InnerTubeMatcherTest {

    @Test
    fun `matches 29er MTB tire to 29-inch tubes sharing 622mm BSD`() {
        val analysis = SidewallParser.analyze("29 x 2.25")
        val tire = analysis.primaryTire!!
        assertEquals(622, tire.bsdMm)
        assertTrue(analysis.tubeRecommendations.any { it.boxLabel.contains("29 × 2.10–2.40") })
    }

    @Test
    fun `matches 26 inch fat bike tire to fat tube`() {
        val analysis = SidewallParser.analyze("100-559 26 x 4.0")
        val tire = analysis.primaryTire!!
        assertEquals(100, tire.widthMm)
        assertEquals(559, tire.bsdMm)
        assertTrue(analysis.tubeRecommendations.any { it.boxLabel.contains("Fat") })
    }

    @Test
    fun `matches 20 inch cargo fat e-bike tire to 406 fat tube`() {
        val analysis = SidewallParser.analyze("20 x 3.0")
        val tire = analysis.primaryTire!!
        assertEquals(406, tire.bsdMm)
        assertTrue(analysis.tubeRecommendations.any { it.boxLabel.contains("20 × 3.00–4.00") })
    }

    @Test
    fun `matches 650A French notation to 590mm tube`() {
        val analysis = SidewallParser.analyze("650x35A")
        val tire = analysis.primaryTire!!
        assertEquals(590, tire.bsdMm)
        assertTrue(analysis.tubeRecommendations.any { it.boxLabel.contains("37-590") })
    }

    @Test
    fun `matches 650B shorthand without width and warns user to check width`() {
        val analysis = SidewallParser.analyze("WTB BYWAY 650B")
        val tire = analysis.primaryTire!!
        assertEquals(584, tire.bsdMm)
        assertTrue(tire.isEstimatedWidth)
        assertTrue(analysis.warnings.any { it.title.contains("width not shown", ignoreCase = true) })
    }

    @Test
    fun `valve guide includes Presta, Schrader, and Dunlop`() {
        val names = TireStandards.valveGuide.map { it.name }
        assertTrue(names.any { it.contains("Presta") })
        assertTrue(names.any { it.contains("Schrader") })
        assertTrue(names.any { it.contains("Dunlop") })
    }
}
