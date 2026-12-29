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
            title = "The Two Numbers on Your Tire",
            summary = "Look for two numbers separated by a dash, like 37-622. That's the easiest size to match.",
            points = listOf(
                "First number (37): how wide the tire is in millimeters.",
                "Second number (622): how big the wheel circle is. Any new tire must match this exact number.",
                "Old inch labels (like 26 × 1 3/8\" vs 26 × 1.5\") can actually be different wheel sizes — always trust the dash number."
            )
        ),
        SizingGuideTopic(
            id = "inner-tube-vs-tire",
            category = GuideCategory.INNER_TUBE,
            title = "One Inner Tube Fits Several Widths",
            summary = "Inner tubes stretch, so one tube covers a small range of tire widths.",
            points = listOf(
                "A tube labeled 700 × 28–38c fits a 32 mm, 35 mm, or 37 mm tire on a 622 mm wheel.",
                "Match the valve stem (skinny Presta or thicker car-style Schrader) to the hole in your rim."
            )
        ),
        SizingGuideTopic(
            id = "tire-width",
            category = GuideCategory.TIRE,
            title = "Wider vs. Narrower Tires",
            summary = "Wider tires feel softer and grip better. Narrower tires feel lighter and faster on smooth roads.",
            points = listOf(
                "Wider tires hold more air, so you can pump them a little softer for a smoother ride.",
                "A tire looks a touch wider on a wide rim and slightly narrower on a narrow rim."
            )
        ),
        SizingGuideTopic(
            id = "rim-bead-width",
            category = GuideCategory.WHEEL_RIM,
            title = "Inside Width of Your Metal Rim",
            summary = "A rim stamp like 622×19 means a 622 wheel with a 19 mm inside gap between the metal walls.",
            points = listOf(
                "Always measure the inside gap where the tire sits — not the wider outside edge of the rim.",
                "Wider inside rims hold wider tires comfortably; narrow rims work best with narrower tires.",
                "Scan or type your rim stamp in Sidewall and we'll calculate the safe tire widths automatically."
            )
        ),
        SizingGuideTopic(
            id = "frame-fork-clearance",
            category = GuideCategory.FRAME_CLEARANCE,
            title = "Checking Space Around the Tire",
            summary = "A wider tire still needs enough open space to spin without rubbing your fork or frame.",
            points = listOf(
                "Use a ruler to measure the tightest gap between your front fork or rear frame tubes.",
                "Leave a small finger-tip gap (about 4–6 mm) on each side so dirt or a slight wobble won't rub.",
                "Save that gap on your bike in Sidewall and we'll cap tire suggestions to what actually fits."
            )
        )
    )
}
