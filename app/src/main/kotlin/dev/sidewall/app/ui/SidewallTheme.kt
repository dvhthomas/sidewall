package dev.sidewall.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for Sidewall's visual theme.
 *
 * Change colors here once and every screen, badge, status pill, and diagram updates together.
 * The [brand] color is reserved strictly for one primary call-to-action per view.
 */
@Immutable
data class SidewallPalette(
    val brand: Color = Color(0xFF1F6E4A),
    val onBrand: Color = Color.White,
    val brandSoft: Color = Color(0xFFDCEEE5),
    val onBrandSoft: Color = Color(0xFF103B27),
    val canvas: Color = Color(0xFFF7F6F2),
    val card: Color = Color(0xFFFFFFFF),
    val cardSubtle: Color = Color(0xFFEFEDE6),
    val ink: Color = Color(0xFF1C1E21),
    val inkMuted: Color = Color(0xFF5A616A),
    val border: Color = Color(0xFFD6D2C7),
    val borderSubtle: Color = Color(0xFFE6E3DA),
    val confirmedBg: Color = Color(0xFFE4F2EB),
    val confirmedInk: Color = Color(0xFF1E563B),
    val cautionBg: Color = Color(0xFFFDF2E3),
    val cautionInk: Color = Color(0xFF8A4B08),
    val error: Color = Color(0xFFB3261E),
    val onError: Color = Color.White,
    val errorBg: Color = Color(0xFFFCEBE9),
    val onErrorBg: Color = Color(0xFF7D1A15),
    val tireBadgeBg: Color = Color(0xFFE8F1F8),
    val tireBadgeInk: Color = Color(0xFF1D4E6F),
    val tubeBadgeBg: Color = Color(0xFFE6F3EC),
    val tubeBadgeInk: Color = Color(0xFF1E563B),
    val rimBadgeBg: Color = Color(0xFFFDF2E3),
    val rimBadgeInk: Color = Color(0xFF7A4A12),
    val frameBadgeBg: Color = Color(0xFFFDF2E3),
    val frameBadgeInk: Color = Color(0xFF7A4A12),
    val mediaBackdrop: Color = Color(0xFF15181C),
    val valveMetalDark: Color = Color(0xFF2C3440),
    val valveMetalLight: Color = Color(0xFF6B7280),
    val valveRim: Color = Color(0xFF9CA3AF),
    val valveAccent: Color = Color(0xFF2B5B7A)
) {
    fun toColorScheme(): ColorScheme = lightColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = brandSoft,
        onPrimaryContainer = onBrandSoft,
        secondary = Color(0xFF475569),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEBEFF3),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = Color(0xFF8A4B08),
        onTertiary = Color.White,
        tertiaryContainer = cautionBg,
        onTertiaryContainer = Color(0xFF5C3104),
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
}

val DefaultSidewallPalette = SidewallPalette()

val LocalSidewallPalette = staticCompositionLocalOf { DefaultSidewallPalette }

object SidewallTheme {
    val palette: SidewallPalette
        @Composable get() = LocalSidewallPalette.current
}

@Composable
fun SidewallTheme(
    palette: SidewallPalette = DefaultSidewallPalette,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSidewallPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            content = content
        )
    }
}
