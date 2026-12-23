package dev.sidewall.core

/**
 * Pure-Kotlin plain-English guide covering bicycle tire sizing basics,
 * tire width, wheel rim inner bead width, and frame/fork clearance.
 */
enum class GuideCategory {
    TIRE,
    INNER_TUBE,
    WHEEL_RIM,
    FRAME_CLEARANCE
}

data class SizingGuideTopic(
    val id: String,
    val category: GuideCategory,
    val title: String,
    val summary: String,
    val points: List<String>
)

data class ReferenceArticle(
    val title: String,
    val author: String,
    val url: String,
    val description: String
)

object SizingBasicsGuide {

    val sourceArticle = ReferenceArticle(
        title = "Tire Sizing Systems",
        author = "Sheldon Brown",
        url = "https://www.sheldonbrown.com/tire-sizing.html",
        description = "The classic, plain-English reference on ISO/ETRTO numbers, traditional wheel sizes, and rim-to-tire width compatibility."
    )

    val topics: List<SizingGuideTopic> = listOf(
        SizingGuideTopic(
            id = "tire-sizing-basics",
            category = GuideCategory.TIRE,
            title = "Tire Sizing Basics",
            summary = "Every modern tire has a two-number code like 37-622 — that dash code is the one number that never lies.",
            points = listOf(
                "First number (37): tire width in millimeters when inflated.",
                "Second number (622): wheel rim diameter in millimeters (the bead-seat diameter). Your replacement tire must match this number exactly.",
                "Old inch and French labels (like 26 × 1 3/8\" vs 26 × 1.5\") can refer to completely different wheel sizes — always double-check the dash code."
            )
        ),
        SizingGuideTopic(
            id = "inner-tube-vs-tire",
            category = GuideCategory.INNER_TUBE,
            title = "Inner Tubes Stretch to Fit a Range",
            summary = "Unlike tires, one inner tube fits several nearby tire widths as long as the wheel diameter and valve match.",
            points = listOf(
                "A tube labeled 700 × 28–38c fits a 32 mm, 35 mm, or 37 mm tire on a 622 mm wheel.",
                "Match the valve stem (skinny Presta vs. thicker car-style Schrader vs. Dunlop) to the hole drilled in your wheel rim."
            )
        ),
        SizingGuideTopic(
            id = "tire-width",
            category = GuideCategory.TIRE,
            title = "Tire Width Explained",
            summary = "Wider tires give a softer ride and more grip; narrower tires are lighter and feel quicker on smooth roads.",
            points = listOf(
                "A wider tire holds more air volume, so you inflate it to a lower PSI for comfort without pinch flats.",
                "The exact same tire measures slightly wider on a wider rim and slightly narrower on a narrow rim."
            )
        ),
        SizingGuideTopic(
            id = "rim-bead-width",
            category = GuideCategory.WHEEL_RIM,
            title = "Wheel Rim & Inner Bead Width",
            summary = "A rim stamp like 622×19 gives two measurements: 622 mm wheel diameter and 19 mm inside width between the bead hooks.",
            points = listOf(
                "Inner bead width is the inside gap where the edges (beads) of the tire sit — not the wider outside edge of the rim.",
                "Sweet spot: a tire width roughly 1.4× to 2.2× the inner rim width usually seats securely and corners predictably (e.g. a 19 mm inner rim fits roughly 28–42 mm tires, and often up to ~50 mm on modern rims).",
                "Too narrow for the rim increases pinch-flat and rim-damage risk; too wide for a narrow rim can feel squirmy in turns."
            )
        ),
        SizingGuideTopic(
            id = "frame-fork-clearance",
            category = GuideCategory.FRAME_CLEARANCE,
            title = "Frame & Fork Clearance",
            summary = "Even if a wider tire fits your rim, it still has to spin freely past your fork, frame, brakes, and fenders.",
            points = listOf(
                "Check the tightest spots around your current tire: the front fork crown, the rear stays near the pedals and seat tube, and any rim-brake calipers or fenders.",
                "Leave at least 4–6 mm of open space on each side so small pebbles, mud, or a slightly wobbly wheel will not rub the frame or fork."
            )
        )
    )
}
