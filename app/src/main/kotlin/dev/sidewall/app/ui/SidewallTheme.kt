package dev.sidewall.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Single source of truth for Sidewall's disciplined color and typography system.
 *
 * Design rule (90 / 9 / 1):
 * - 90% neutral architectural surfaces & charcoal ink (calm, high-legibility).
 * - 9% subtle neutral tints for pills, chips, and secondary containers.
 * - 1% single cobalt-blue brand accent reserved strictly for primary actions,
 *   active selections, and actionable inline links.
 * - Semantic amber (caution) and crimson (error/destructive) appear ONLY when
 *   communicating genuine warnings or errors.
 */
@Immutable
data class SidewallPalette(
    val brand: Color = Color(0xFF1D5FD6),
    val onBrand: Color = Color.White,
    val brandSoft: Color = Color(0xFFE8F0FE),
    val onBrandSoft: Color = Color(0xFF133E8C),
    val canvas: Color = Color(0xFFF7F7F8),
    val card: Color = Color(0xFFFFFFFF),
    val cardSubtle: Color = Color(0xFFEFEFF2),
    val ink: Color = Color(0xFF16181D),
    val inkMuted: Color = Color(0xFF5C626E),
    val border: Color = Color(0xFFC7CBD4),
    val borderSubtle: Color = Color(0xFFE3E6EC),
    val confirmedBg: Color = Color(0xFFE8F0FE),
    val confirmedInk: Color = Color(0xFF1D5FD6),
    val cautionBg: Color = Color(0xFFFEF3DC),
    val cautionInk: Color = Color(0xFF8A5300),
    val error: Color = Color(0xFFB92B27),
    val onError: Color = Color.White,
    val errorBg: Color = Color(0xFFFBEAE9),
    val onErrorBg: Color = Color(0xFF7A1B18),
    // Part badges use uniform calm neutrals; icons + labels distinguish parts.
    // Only INNER TUBE receives the subtle brand tint as the primary buying answer.
    val tireBadgeBg: Color = Color(0xFFEFEFF2),
    val tireBadgeInk: Color = Color(0xFF282C34),
    val tubeBadgeBg: Color = Color(0xFFE8F0FE),
    val tubeBadgeInk: Color = Color(0xFF1D5FD6),
    val rimBadgeBg: Color = Color(0xFFEFEFF2),
    val rimBadgeInk: Color = Color(0xFF282C34),
    val frameBadgeBg: Color = Color(0xFFEFEFF2),
    val frameBadgeInk: Color = Color(0xFF282C34),
    val mediaBackdrop: Color = Color(0xFF13151A),
    val valveMetalDark: Color = Color(0xFF252932),
    val valveMetalLight: Color = Color(0xFF6B7280),
    val valveRim: Color = Color(0xFF9CA3AF),
    val valveAccent: Color = Color(0xFF1D5FD6)
) {
    fun toColorScheme(): ColorScheme = lightColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = brandSoft,
        onPrimaryContainer = onBrandSoft,
        secondary = Color(0xFF474E5B),
        onSecondary = Color.White,
        secondaryContainer = cardSubtle,
        onSecondaryContainer = ink,
        tertiary = Color(0xFF5A616E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE9EBF0),
        onTertiaryContainer = ink,
        background = canvas,
        onBackground = ink,
        surface = card,
        onSurface = ink,
        surfaceVariant = cardSubtle,
        onSurfaceVariant = inkMuted,
        outline = border,
        outlineVariant = borderSubtle,
        error = error,
        onError = onError,
        errorContainer = errorBg,
        onErrorContainer = onErrorBg
    )

    fun toDarkColorScheme(): ColorScheme = darkColorScheme(
        primary = Color(0xFF7AB2FF),
        onPrimary = Color(0xFF0A224D),
        primaryContainer = Color(0xFF162B4D),
        onPrimaryContainer = Color(0xFFC4DCFF),
        secondary = Color(0xFFB3BAC7),
        onSecondary = Color(0xFF1E222A),
        secondaryContainer = Color(0xFF242831),
        onSecondaryContainer = Color(0xFFECEEF2),
        tertiary = Color(0xFFA6AEBC),
        onTertiary = Color(0xFF21252E),
        tertiaryContainer = Color(0xFF2A2F39),
        onTertiaryContainer = Color(0xFFE2E6EE),
        background = Color(0xFF111317),
        onBackground = Color(0xFFECEEF2),
        surface = Color(0xFF1A1D23),
        onSurface = Color(0xFFECEEF2),
        surfaceVariant = Color(0xFF242831),
        onSurfaceVariant = Color(0xFF9EA4B0),
        outline = Color(0xFF484E5A),
        outlineVariant = Color(0xFF2C313B),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF4A1918),
        onErrorContainer = Color(0xFFFCE8E6)
    )
}

val DefaultSidewallPalette = SidewallPalette()

val DarkSidewallPalette = SidewallPalette(
    brand = Color(0xFF7AB2FF),
    onBrand = Color(0xFF0A224D),
    brandSoft = Color(0xFF162B4D),
    onBrandSoft = Color(0xFFC4DCFF),
    canvas = Color(0xFF111317),
    card = Color(0xFF1A1D23),
    cardSubtle = Color(0xFF242831),
    ink = Color(0xFFECEEF2),
    inkMuted = Color(0xFF9EA4B0),
    border = Color(0xFF484E5A),
    borderSubtle = Color(0xFF2C313B),
    confirmedBg = Color(0xFF162B4D),
    confirmedInk = Color(0xFF9BC5FF),
    cautionBg = Color(0xFF3B2D12),
    cautionInk = Color(0xFFF5C97B),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorBg = Color(0xFF4A1918),
    onErrorBg = Color(0xFFFCE8E6),
    tireBadgeBg = Color(0xFF242831),
    tireBadgeInk = Color(0xFFD6DAE2),
    tubeBadgeBg = Color(0xFF162B4D),
    tubeBadgeInk = Color(0xFF9BC5FF),
    rimBadgeBg = Color(0xFF242831),
    rimBadgeInk = Color(0xFFD6DAE2),
    frameBadgeBg = Color(0xFF242831),
    frameBadgeInk = Color(0xFFD6DAE2),
    mediaBackdrop = Color(0xFF0B0D10),
    valveMetalDark = Color(0xFFD5DAE2),
    valveMetalLight = Color(0xFF9EA4B0),
    valveRim = Color(0xFF6B7280),
    valveAccent = Color(0xFF7AB2FF)
)

/**
 * Purposeful typographic hierarchy:
 * - Tight, high-clarity display/headlines for tire & inner tube sizes.
 * - Calm, readable body copy with generous line height.
 * - Crisp, slightly tracked eyebrow labels for structural metadata.
 */
val SidewallTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

private fun SidewallPalette.harmonizedWith(scheme: ColorScheme): SidewallPalette = copy(
    brand = scheme.primary,
    onBrand = scheme.onPrimary,
    brandSoft = scheme.primaryContainer,
    onBrandSoft = scheme.onPrimaryContainer,
    canvas = scheme.background,
    card = scheme.surface,
    cardSubtle = scheme.surfaceVariant,
    ink = scheme.onSurface,
    inkMuted = scheme.onSurfaceVariant,
    border = scheme.outline,
    borderSubtle = scheme.outlineVariant,
    error = scheme.error,
    onError = scheme.onError,
    errorBg = scheme.errorContainer,
    onErrorBg = scheme.onErrorContainer
)

val LocalSidewallPalette = staticCompositionLocalOf { DefaultSidewallPalette }

object SidewallTheme {
    val palette: SidewallPalette
        @Composable get() = LocalSidewallPalette.current
}

@Composable
fun SidewallTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    palette: SidewallPalette = DefaultSidewallPalette,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val basePalette = if (darkTheme && palette == DefaultSidewallPalette) DarkSidewallPalette else palette
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> basePalette.toDarkColorScheme()
        else -> basePalette.toColorScheme()
    }
    val effectivePalette = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        basePalette.harmonizedWith(colorScheme)
    } else {
        basePalette
    }

    CompositionLocalProvider(LocalSidewallPalette provides effectivePalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SidewallTypography,
            content = content
        )
    }
}

/**
 * Centers content and caps its reading width on large / unfolded screens (like Pixel Fold)
 * while staying full-width on regular phones and folded cover displays.
 */
@Composable
fun ResponsiveContentBox(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 680.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}
