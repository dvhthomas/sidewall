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
 * - 1% single forest-emerald brand accent reserved strictly for primary actions,
 *   active selections, and actionable inline links.
 * - Semantic amber (caution) and crimson (error/destructive) appear ONLY when
 *   communicating genuine warnings or errors.
 */
@Immutable
data class SidewallPalette(
    val brand: Color = Color(0xFF146C43),
    val onBrand: Color = Color.White,
    val brandSoft: Color = Color(0xFFE6F4EC),
    val onBrandSoft: Color = Color(0xFF0E452B),
    val canvas: Color = Color(0xFFF7F7F5),
    val card: Color = Color(0xFFFFFFFF),
    val cardSubtle: Color = Color(0xFFEFEFEB),
    val ink: Color = Color(0xFF181A19),
    val inkMuted: Color = Color(0xFF5E6460),
    val border: Color = Color(0xFFC9CEC9),
    val borderSubtle: Color = Color(0xFFE4E6E3),
    val confirmedBg: Color = Color(0xFFE6F4EC),
    val confirmedInk: Color = Color(0xFF146C43),
    val cautionBg: Color = Color(0xFFFEF3DC),
    val cautionInk: Color = Color(0xFF8A5300),
    val error: Color = Color(0xFFB92B27),
    val onError: Color = Color.White,
    val errorBg: Color = Color(0xFFFBEAE9),
    val onErrorBg: Color = Color(0xFF7A1B18),
    // Part badges use uniform calm neutrals; icons + labels distinguish parts.
    // Only INNER TUBE receives the subtle brand tint as the primary buying answer.
    val tireBadgeBg: Color = Color(0xFFEFEFEB),
    val tireBadgeInk: Color = Color(0xFF2B302D),
    val tubeBadgeBg: Color = Color(0xFFE6F4EC),
    val tubeBadgeInk: Color = Color(0xFF146C43),
    val rimBadgeBg: Color = Color(0xFFEFEFEB),
    val rimBadgeInk: Color = Color(0xFF2B302D),
    val frameBadgeBg: Color = Color(0xFFEFEFEB),
    val frameBadgeInk: Color = Color(0xFF2B302D),
    val mediaBackdrop: Color = Color(0xFF141615),
    val valveMetalDark: Color = Color(0xFF262A28),
    val valveMetalLight: Color = Color(0xFF6B726E),
    val valveRim: Color = Color(0xFF9CA39F),
    val valveAccent: Color = Color(0xFF146C43)
) {
    fun toColorScheme(): ColorScheme = lightColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = brandSoft,
        onPrimaryContainer = onBrandSoft,
        secondary = Color(0xFF47524D),
        onSecondary = Color.White,
        secondaryContainer = cardSubtle,
        onSecondaryContainer = ink,
        tertiary = Color(0xFF5C625F),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFEAEAE5),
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
        primary = Color(0xFF6ED6A3),
        onPrimary = Color(0xFF003820),
        primaryContainer = Color(0xFF133827),
        onPrimaryContainer = Color(0xFFA7F0C9),
        secondary = Color(0xFFB5BEB9),
        onSecondary = Color(0xFF1F2522),
        secondaryContainer = Color(0xFF242826),
        onSecondaryContainer = Color(0xFFECEDEC),
        tertiary = Color(0xFFA9B0AC),
        onTertiary = Color(0xFF222724),
        tertiaryContainer = Color(0xFF2A2F2C),
        onTertiaryContainer = Color(0xFFE2E6E3),
        background = Color(0xFF111312),
        onBackground = Color(0xFFECEDEC),
        surface = Color(0xFF1A1D1B),
        onSurface = Color(0xFFECEDEC),
        surfaceVariant = Color(0xFF242826),
        onSurfaceVariant = Color(0xFF9EA5A0),
        outline = Color(0xFF484F4B),
        outlineVariant = Color(0xFF2C312E),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF4A1918),
        onErrorContainer = Color(0xFFFCE8E6)
    )
}

val DefaultSidewallPalette = SidewallPalette()

val DarkSidewallPalette = SidewallPalette(
    brand = Color(0xFF6ED6A3),
    onBrand = Color(0xFF003820),
    brandSoft = Color(0xFF133827),
    onBrandSoft = Color(0xFFA7F0C9),
    canvas = Color(0xFF111312),
    card = Color(0xFF1A1D1B),
    cardSubtle = Color(0xFF242826),
    ink = Color(0xFFECEDEC),
    inkMuted = Color(0xFF9EA5A0),
    border = Color(0xFF484F4B),
    borderSubtle = Color(0xFF2C312E),
    confirmedBg = Color(0xFF133827),
    confirmedInk = Color(0xFF8CE0B8),
    cautionBg = Color(0xFF3B2D12),
    cautionInk = Color(0xFFF5C97B),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorBg = Color(0xFF4A1918),
    onErrorBg = Color(0xFFFCE8E6),
    tireBadgeBg = Color(0xFF242826),
    tireBadgeInk = Color(0xFFD6DBD8),
    tubeBadgeBg = Color(0xFF133827),
    tubeBadgeInk = Color(0xFF8CE0B8),
    rimBadgeBg = Color(0xFF242826),
    rimBadgeInk = Color(0xFFD6DBD8),
    frameBadgeBg = Color(0xFF242826),
    frameBadgeInk = Color(0xFFD6DBD8),
    mediaBackdrop = Color(0xFF0B0D0C),
    valveMetalDark = Color(0xFFD5DCD8),
    valveMetalLight = Color(0xFF9EA5A0),
    valveRim = Color(0xFF6A726D),
    valveAccent = Color(0xFF6ED6A3)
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
