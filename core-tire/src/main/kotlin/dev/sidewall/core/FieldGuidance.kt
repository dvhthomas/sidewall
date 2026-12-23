package dev.sidewall.core

/**
 * Pure-Kotlin beginner-friendly field guidance explaining how to locate and reveal
 * bicycle tire or wheel rim markings.
 */
data class GuidanceTip(
    val title: String,
    val detail: String
)

data class SidewallVisualExample(
    val title: String,
    val subtitle: String,
    val sampleAssetFile: String,
    val sampleMarking: String
)

object FieldGuidance {

    val visualExamples: List<SidewallVisualExample> = listOf(
        SidewallVisualExample(
            title = "Printed Ink Text (Easiest)",
            subtitle = "White, silver, or yellow lettering printed around the side of the tire—often includes a 2-digit + 3-digit code like 28-622 or 700×28C.",
            sampleAssetFile = "easy_gp4season_700x28c.jpg",
            sampleMarking = "28-622 (700×28C)"
        ),
        SidewallVisualExample(
            title = "Raised Black-on-Black Rubber (Most Common)",
            subtitle = "Faint molded letters in the same black rubber as the tire. They look invisible straight-on until light hits them sideways.",
            sampleAssetFile = "hard_embossed_black_52_559.jpg",
            sampleMarking = "52-559 (26×2.00)"
        )
    )

    val huntTips: List<GuidanceTip> = listOf(
        GuidanceTip(
            title = "Spin the wheel slowly & check both sides",
            detail = "Size text usually sits on just one small arc of the sidewall—often near the valve stem or opposite the brand logo. Check both left and right sides."
        ),
        GuidanceTip(
            title = "Wipe dusty text with a wet finger",
            detail = "Road dust hides faint black-on-black lettering. A quick swipe with a wet finger (or a dab of water) darkens the background and makes raised letters pop."
        ),
        GuidanceTip(
            title = "Angle the flashlight sideways",
            detail = "Turn on the flash and tilt your phone slightly so light rakes across the raised rubber to cast tiny shadows."
        ),
        GuidanceTip(
            title = "Check the other tire (front or rear)",
            detail = "If your flat tire is scuffed, weathered, or unreadable, look at the other tire on the bike — most bikes use the same wheel diameter front and rear."
        ),
        GuidanceTip(
            title = "Also snap a quick photo of your valve stem",
            detail = "The right tube size won't fit if the valve doesn't match your rim hole (skinny Presta vs. thicker car-style Schrader vs. Dunlop). A valve photo lets you or a mechanic confirm type and stem length in one glance."
        ),
        GuidanceTip(
            title = "Still missing? Read the wheel rim",
            detail = "Look for a small sticker or stamp on the metal rim itself (like 622×19C or 559-21). That gives your exact wheel size so you can buy the right inner tube."
        )
    )
}
