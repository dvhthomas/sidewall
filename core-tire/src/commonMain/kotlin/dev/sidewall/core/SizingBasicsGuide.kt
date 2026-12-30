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

data class ValveStemLengthTier(
    val rimHeightLabel: String,
    val rimHeightExample: String,
    val recommendedStemMm: String
)

object SizingBasicsGuide {

    const val TOPIC_VALVE_STEM_LENGTH = "valve-stem-length"

    val sourceArticle = ReferenceArticle(
        title = "Tire Sizing Systems",
        author = "Sheldon Brown",
        url = "https://www.sheldonbrown.com/tire-sizing.html",
        description = "The classic, plain-English reference on ISO/ETRTO numbers, traditional wheel sizes, and rim-to-tire width compatibility."
    )

    val officialStandards: List<ReferenceArticle> = listOf(
        ReferenceArticle(
            title = "ISO 5775-1:2023 — Bicycle tyres (Part 1)",
            author = "ISO (International Organization for Standardization)",
            url = "https://www.iso.org/standard/80740.html",
            description = "Official international standard defining bicycle tire size designations (e.g. 37-622) and dimensions."
        ),
        ReferenceArticle(
            title = "ISO 5775-2:2021 — Bicycle rims (Part 2)",
            author = "ISO (International Organization for Standardization)",
            url = "https://www.iso.org/standard/79924.html",
            description = "Official international standard defining bicycle rim dimensions, bead seat diameters, and rim markings (e.g. 622×21C)."
        )
    )

    val valveStemLengthTiers: List<ValveStemLengthTier> = listOf(
        ValveStemLengthTier(
            rimHeightLabel = "Standard rim (under 30 mm / ~1 in)",
            rimHeightExample = "Most commuter, hybrid, mountain & everyday road bikes",
            recommendedStemMm = "40–48 mm"
        ),
        ValveStemLengthTier(
            rimHeightLabel = "Medium-tall rim (35–50 mm / ~1.5–2 in)",
            rimHeightExample = "Mid-height road and gravel wheels",
            recommendedStemMm = "60 mm"
        ),
        ValveStemLengthTier(
            rimHeightLabel = "Very tall rim (55–70 mm / over 2 in)",
            rimHeightExample = "Tall, blade-like racing or time-trial wheels",
            recommendedStemMm = "80 mm"
        )
    )

    val topics: List<SizingGuideTopic> = listOf(
        SizingGuideTopic(
            id = "tire-sizing-basics",
            category = GuideCategory.TIRE,
            title = "The Two Numbers on Your Tire",
            summary = "Look for two numbers with a dash, like 37-622.",
            points = listOf(
                "37 = tire width (mm). 622 = wheel circle (must match exactly).",
                "Inch labels (like 26 × 1 3/8\" vs 26 × 1.5\") can be different wheel sizes—trust the dash code."
            )
        ),
        SizingGuideTopic(
            id = "inner-tube-vs-tire",
            category = GuideCategory.INNER_TUBE,
            title = "Inner Tubes Fit a Range",
            summary = "Tubes stretch, so one tube covers several nearby tire widths.",
            points = listOf(
                "Example: a 700 × 28–38c tube fits 32, 35, and 37 mm tires on a 622 wheel.",
                "Just match the wheel size and valve type (skinny Presta vs. car-style Schrader)."
            )
        ),
        SizingGuideTopic(
            id = TOPIC_VALVE_STEM_LENGTH,
            category = GuideCategory.INNER_TUBE,
            title = "Choosing Valve Stem Length",
            summary = "Your valve stem must pass through the hollow rim and still stick out ~20 mm so your bike pump can clamp on.",
            points = listOf(
                "Most everyday bikes have a standard rim (under 30 mm / ~1 inch tall) and use a 40–48 mm Presta stem.",
                "Taller, racing-style rims need a longer 60 mm or 80 mm stem so the valve isn't buried inside the rim.",
                "To check your wheel, measure the metal or carbon rim band from the tire edge down to where the spokes attach.",
                "Buying online and unsure between two sizes? Pick one size longer (e.g., 48 mm instead of 40 mm)—too short won't reach your pump, while slightly longer still works fine."
            )
        ),
        SizingGuideTopic(
            id = "tire-width",
            category = GuideCategory.TIRE,
            title = "Wider vs. Narrower Tires",
            summary = "Wider tires feel softer and grip better; narrower tires feel lighter and quicker.",
            points = listOf(
                "Wider tires hold more air, so you can pump them a bit softer for comfort."
            )
        ),
        SizingGuideTopic(
            id = "rim-bead-width",
            category = GuideCategory.WHEEL_RIM,
            title = "Tire ETRTO vs. Rim Width & Rim Depth",
            summary = "Your tire's ETRTO (35-622) does not include rim width or rim depth—those come from the wheel rim itself.",
            points = listOf(
                "Tire ETRTO (35-622) = tire width + wheel circle. It tells you which inner tube fits, not how wide or tall your rim is.",
                "Rim ETRTO (622×19C or 622-19, stamped on the metal rim) = wheel circle + inside rim width (19 mm). Inside rim width sets what replacement tire widths fit safely.",
                "Rim depth (height) is never in either ETRTO number—it sets your Presta valve stem length (40–48 mm standard, 60 mm deep, 80 mm very tall).",
                "Always measure the inside gap where the tire sits—not the wider outside edge."
            )
        ),
        SizingGuideTopic(
            id = "frame-fork-clearance",
            category = GuideCategory.FRAME_CLEARANCE,
            title = "Checking Space Around the Tire",
            summary = "Check the two tightest spots where a wider tire can rub: the rear frame near the seat tube and the front fork.",
            points = listOf(
                "Measure straight across the narrowest inside opening where the tire passes—using a millimeter ruler or an inch tape measure (1 in = 25.4 mm).",
                "Leave ~4–6 mm of open space on each side of the tire so the wheel won't rub when flexing or picking up grit.",
                "Save the smaller of your two measurements on your bike in Sidewall (in mm or inches) to cap tire suggestions automatically."
            )
        )
    )

    fun findTopic(id: String): SizingGuideTopic? = topics.firstOrNull { it.id == id }
}
