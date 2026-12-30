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
    val brand: Color = Color(0xFF177A52),
    val onBrand: Color = Color.White,
    val brandSoft: Color = Color(0xFFD6F3E5),
    val onBrandSoft: Color = Color(0xFF0E3D28),
    val canvas: Color = Color(0xFFFAF6EE),
    val card: Color = Color(0xFFFFFFFF),
    val cardSubtle: Color = Color(0xFFF3ECE0),
    val ink: Color = Color(0xFF1C201E),
    val inkMuted: Color = Color(0xFF5A625E),
    val border: Color = Color(0xFFD8CEBC),
    val borderSubtle: Color = Color(0xFFE9E1D2),
    val confirmedBg: Color = Color(0xFFD8F5E6),
    val confirmedInk: Color = Color(0xFF125C3C),
    val cautionBg: Color = Color(0xFFFFF0C9),
    val cautionInk: Color = Color(0xFF8A4B08),
    val error: Color = Color(0xFFC03221),
    val onError: Color = Color.White,
    val errorBg: Color = Color(0xFFFCE9E6),
    val onErrorBg: Color = Color(0xFF7D1A15),
    val tireBadgeBg: Color = Color(0xFFDDF0FF),
    val tireBadgeInk: Color = Color(0xFF145388),
    val tubeBadgeBg: Color = Color(0xFFD8F5E6),
    val tubeBadgeInk: Color = Color(0xFF125C3C),
    val rimBadgeBg: Color = Color(0xFFFFEECD),
    val rimBadgeInk: Color = Color(0xFF8A4B08),
    val frameBadgeBg: Color = Color(0xFFFFE5DB),
    val frameBadgeInk: Color = Color(0xFF9A3213),
    val mediaBackdrop: Color = Color(0xFF151917),
    val valveMetalDark: Color = Color(0xFF2C3440),
    val valveMetalLight: Color = Color(0xFF6B7280),
    val valveRim: Color = Color(0xFF9CA3AF),
    val valveAccent: Color = Color(0xFF2B7AC2)
) {
    fun toColorScheme(): ColorScheme = lightColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = brandSoft,
        onPrimaryContainer = onBrandSoft,
        secondary = Color(0xFF2B7AC2),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDDF0FF),
        onSecondaryContainer = Color(0xFF103E66),
        tertiary = Color(0xFFD95D39),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE5DB),
        onTertiaryContainer = Color(0xFF6B2009),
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
        primary = Color(0xFF7CE0B2),
        onPrimary = Color(0xFF003822),
        primaryContainer = Color(0xFF0E5336),
        onPrimaryContainer = Color(0xFFA6F7CF),
        secondary = Color(0xFF9CD4FF),
        onSecondary = Color(0xFF0E3252),
        secondaryContainer = Color(0xFF173552),
        onSecondaryContainer = Color(0xFFD1ECFF),
        tertiary = Color(0xFFFFB599),
        onTertiary = Color(0xFF4F1A07),
        tertiaryContainer = Color(0xFF4A2518),
        onTertiaryContainer = Color(0xFFFFDBCC),
        background = Color(0xFF111714),
        onBackground = Color(0xFFE6EBE8),
        surface = Color(0xFF1A221E),
        onSurface = Color(0xFFE6EBE8),
        surfaceVariant = Color(0xFF25302A),
        onSurfaceVariant = Color(0xFFBFCBC4),
        outline = Color(0xFF5A6961),
        outlineVariant = Color(0xFF334039),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

val DefaultSidewallPalette = SidewallPalette()

val DarkSidewallPalette = SidewallPalette(
    brand = Color(0xFF7CE0B2),
    onBrand = Color(0xFF003822),
    brandSoft = Color(0xFF0E5336),
    onBrandSoft = Color(0xFFA6F7CF),
    canvas = Color(0xFF111714),
    card = Color(0xFF1A221E),
    cardSubtle = Color(0xFF25302A),
    ink = Color(0xFFE6EBE8),
    inkMuted = Color(0xFFBFCBC4),
    border = Color(0xFF5A6961),
    borderSubtle = Color(0xFF334039),
    confirmedBg = Color(0xFF153D2C),
    confirmedInk = Color(0xFF9CEBC6),
    cautionBg = Color(0xFF453112),
    cautionInk = Color(0xFFFFDC8F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorBg = Color(0xFF541414),
    onErrorBg = Color(0xFFFFDAD6),
    tireBadgeBg = Color(0xFF173552),
    tireBadgeInk = Color(0xFFA8D8FF),
    tubeBadgeBg = Color(0xFF153D2C),
    tubeBadgeInk = Color(0xFF9CEBC6),
    rimBadgeBg = Color(0xFF453112),
    rimBadgeInk = Color(0xFFFFDC8F),
    frameBadgeBg = Color(0xFF4A2518),
    frameBadgeInk = Color(0xFFFFB599),
    mediaBackdrop = Color(0xFF0C100E),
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
