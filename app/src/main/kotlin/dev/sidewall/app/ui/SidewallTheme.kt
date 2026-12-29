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

/**
 * Single source of truth for Sidewall's Material You theme.
 *
 * On Android 12+ (including Pixel phones and Pixel Fold), colors dynamically follow
 * the user's Material You wallpaper theme in both Light and Dark mode. On older Android
 * versions (or when dynamicColor = false), Sidewall falls back to its calm paper-and-forest palette.
 * The primary accent color is reserved strictly for one primary call-to-action per view.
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

    fun toDarkColorScheme(): ColorScheme = darkColorScheme(
        primary = Color(0xFF7FD9AD),
        onPrimary = Color(0xFF003822),
        primaryContainer = Color(0xFF0A5235),
        onPrimaryContainer = Color(0xFF9CF6C8),
        secondary = Color(0xFFB4C8BD),
        onSecondary = Color(0xFF1F352A),
        secondaryContainer = Color(0xFF354B40),
        onSecondaryContainer = Color(0xFFD0E4D9),
        tertiary = Color(0xFFE8C08A),
        onTertiary = Color(0xFF442B05),
        tertiaryContainer = Color(0xFF5E4016),
        onTertiaryContainer = Color(0xFFFFDDAE),
        background = Color(0xFF121413),
        onBackground = Color(0xFFE3E5E2),
        surface = Color(0xFF1A1D1B),
        onSurface = Color(0xFFE3E5E2),
        surfaceVariant = Color(0xFF252A27),
        onSurfaceVariant = Color(0xFFBFC8C2),
        outline = Color(0xFF5B635E),
        outlineVariant = Color(0xFF3A413D),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

val DefaultSidewallPalette = SidewallPalette()

val DarkSidewallPalette = SidewallPalette(
    brand = Color(0xFF7FD9AD),
    onBrand = Color(0xFF003822),
    brandSoft = Color(0xFF0A5235),
    onBrandSoft = Color(0xFF9CF6C8),
    canvas = Color(0xFF121413),
    card = Color(0xFF1A1D1B),
    cardSubtle = Color(0xFF252A27),
    ink = Color(0xFFE3E5E2),
    inkMuted = Color(0xFFBFC8C2),
    border = Color(0xFF5B635E),
    borderSubtle = Color(0xFF3A413D),
    confirmedBg = Color(0xFF173828),
    confirmedInk = Color(0xFF9CE3BE),
    cautionBg = Color(0xFF3B2A12),
    cautionInk = Color(0xFFFFD49B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorBg = Color(0xFF541414),
    onErrorBg = Color(0xFFFFDAD6),
    tireBadgeBg = Color(0xFF183247),
    tireBadgeInk = Color(0xFFA8D4F5),
    tubeBadgeBg = Color(0xFF173828),
    tubeBadgeInk = Color(0xFF9CE3BE),
    rimBadgeBg = Color(0xFF3B2A12),
    rimBadgeInk = Color(0xFFFFD49B),
    frameBadgeBg = Color(0xFF3B2A12),
    frameBadgeInk = Color(0xFFFFD49B),
    mediaBackdrop = Color(0xFF0D0F12),
    valveMetalDark = Color(0xFFD5DCE4),
    valveMetalLight = Color(0xFF9CA3AF),
    valveRim = Color(0xFF6B7280),
    valveAccent = Color(0xFF8CC5EB)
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
    dynamicColor: Boolean = true,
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
