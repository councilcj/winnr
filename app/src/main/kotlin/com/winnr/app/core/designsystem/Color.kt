package com.winnr.app.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

enum class WinnrPalette(val label: String, val swatch: Color) {
    EMERALD_RESOLVE("Emerald Resolve", Color(0xFF3DDC97)),
    COBALT_FOCUS("Cobalt Focus", Color(0xFF4DA3FF)),
    CRIMSON_GRIT("Crimson Grit", Color(0xFFE8825C)),
    VIOLET_CALM("Violet Calm", Color(0xFFB9A2FF)),
    MONOCHROME_SLATE("Monochrome Slate", Color(0xFFD0D3D8))
}

private class Seed(
    val primary: Color, val primaryContainer: Color,
    val secondary: Color, val secondaryContainer: Color,
    val tertiary: Color, val tertiaryContainer: Color,
)

private fun onColorFor(c: Color): Color = if (c.luminance() > 0.35f) Color(0xFF0A0A0A) else Color.White

private val darkSeeds: Map<WinnrPalette, Seed> = mapOf(
    WinnrPalette.EMERALD_RESOLVE to Seed(
        Color(0xFF5BE3A4), Color(0xFF0A5C3A), Color(0xFFA8D5BD), Color(0xFF2B4A3A), Color(0xFF7FD6E0), Color(0xFF0F4A52)),
    WinnrPalette.COBALT_FOCUS to Seed(
        Color(0xFF6CB6FF), Color(0xFF0B4A8A), Color(0xFF9FC2E8), Color(0xFF2A4560), Color(0xFF5ED8EA), Color(0xFF0A4F5A)),
    WinnrPalette.CRIMSON_GRIT to Seed(
        Color(0xFFFF8A65), Color(0xFF8A2E10), Color(0xFFE8B4A0), Color(0xFF5A3A2E), Color(0xFFFFC857), Color(0xFF6B4A00)),
    WinnrPalette.VIOLET_CALM to Seed(
        Color(0xFFC2A8FF), Color(0xFF4B2C9A), Color(0xFFCBC0E6), Color(0xFF3F3A5C), Color(0xFF8FB4FF), Color(0xFF1E3F7A)),
    WinnrPalette.MONOCHROME_SLATE to Seed(
        Color(0xFFE3E3E3), Color(0xFF3A3A3A), Color(0xFFBDBDBD), Color(0xFF2C2C2C), Color(0xFF9E9E9E), Color(0xFF262626)),
)

private val lightSeeds: Map<WinnrPalette, Seed> = mapOf(
    WinnrPalette.EMERALD_RESOLVE to Seed(
        Color(0xFF00694A), Color(0xFF8AF7C5), Color(0xFF4C6358), Color(0xFFCEE9DA), Color(0xFF2F6573), Color(0xFFB3EBF9)),
    WinnrPalette.COBALT_FOCUS to Seed(
        Color(0xFF0B5FBF), Color(0xFFD3E4FF), Color(0xFF535F70), Color(0xFFD7E3F8), Color(0xFF006875), Color(0xFF9EEFFD)),
    WinnrPalette.CRIMSON_GRIT to Seed(
        Color(0xFFB3391B), Color(0xFFFFDBD1), Color(0xFF77574E), Color(0xFFFFDBD1), Color(0xFF7A5A00), Color(0xFFFFDF9A)),
    WinnrPalette.VIOLET_CALM to Seed(
        Color(0xFF6A47C9), Color(0xFFE9DDFF), Color(0xFF625B71), Color(0xFFE8DEF8), Color(0xFF3F5BA9), Color(0xFFDBE1FF)),
    WinnrPalette.MONOCHROME_SLATE to Seed(
        Color(0xFF2B2B2B), Color(0xFFE0E0E0), Color(0xFF545454), Color(0xFFE6E6E6), Color(0xFF6E6E6E), Color(0xFFD9D9D9)),
)

internal object WinnrColorSchemes {

    fun scheme(palette: WinnrPalette, dark: Boolean): ColorScheme =
        if (dark) dark(darkSeeds.getValue(palette)) else light(lightSeeds.getValue(palette))

    private fun dark(s: Seed) = darkColorScheme(
        primary = s.primary, onPrimary = onColorFor(s.primary),
        primaryContainer = s.primaryContainer, onPrimaryContainer = onColorFor(s.primaryContainer).let { if (it == Color.White) Color(0xFFEFF5F0) else it },
        secondary = s.secondary, onSecondary = onColorFor(s.secondary),
        secondaryContainer = s.secondaryContainer, onSecondaryContainer = Color(0xFFE6EBE7),
        tertiary = s.tertiary, onTertiary = onColorFor(s.tertiary),
        tertiaryContainer = s.tertiaryContainer, onTertiaryContainer = Color(0xFFE6EBE7),
        error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF0E0F0E), onBackground = Color(0xFFE4E6E3),
        surface = Color(0xFF0E0F0E), onSurface = Color(0xFFE4E6E3),
        surfaceVariant = Color(0xFF414741), onSurfaceVariant = Color(0xFFC2C8C1),
        surfaceDim = Color(0xFF0E0F0E), surfaceBright = Color(0xFF353735),
        surfaceContainerLowest = Color(0xFF090A09), surfaceContainerLow = Color(0xFF161816),
        surfaceContainer = Color(0xFF1B1D1B), surfaceContainerHigh = Color(0xFF252725),
        surfaceContainerHighest = Color(0xFF303230),
        outline = Color(0xFF8B918A), outlineVariant = Color(0xFF414741),
        inverseSurface = Color(0xFFE4E6E3), inverseOnSurface = Color(0xFF2F312F), inversePrimary = s.primaryContainer,
        scrim = Color.Black,
    )

    private fun light(s: Seed) = lightColorScheme(
        primary = s.primary, onPrimary = onColorFor(s.primary),
        primaryContainer = s.primaryContainer, onPrimaryContainer = Color(0xFF0A0F0C),
        secondary = s.secondary, onSecondary = onColorFor(s.secondary),
        secondaryContainer = s.secondaryContainer, onSecondaryContainer = Color(0xFF0A0F0C),
        tertiary = s.tertiary, onTertiary = onColorFor(s.tertiary),
        tertiaryContainer = s.tertiaryContainer, onTertiaryContainer = Color(0xFF0A0F0C),
        error = Color(0xFFBA1A1A), onError = Color.White,
        errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
        background = Color(0xFFF8FAF7), onBackground = Color(0xFF191C19),
        surface = Color(0xFFF8FAF7), onSurface = Color(0xFF191C19),
        surfaceVariant = Color(0xFFDDE5DC), onSurfaceVariant = Color(0xFF414941),
        surfaceDim = Color(0xFFD8DBD7), surfaceBright = Color(0xFFF8FAF7),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF2F5F1),
        surfaceContainer = Color(0xFFECEFEB), surfaceContainerHigh = Color(0xFFE6E9E5),
        surfaceContainerHighest = Color(0xFFE1E3E0),
        outline = Color(0xFF717971), outlineVariant = Color(0xFFC1C9C0),
        inverseSurface = Color(0xFF2E312E), inverseOnSurface = Color(0xFFEFF1ED), inversePrimary = s.primaryContainer,
        scrim = Color.Black,
    )
}

/** Pure #000000 AMOLED mapping: background/surface/lowest are true black, elevated tiers are ultra-dark steps. */
fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080808),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF171717),
    surfaceContainerHighest = Color(0xFF1F1F1F),
    surfaceBright = Color(0xFF2A2A2A),
)

/** Semantic colors for heatmaps, shields and relapse markers. */
@Immutable
class StatusColors(
    val clean: Color,
    val shielded: Color,
    val relapse: Color,
    val unlogged: Color,
    val warning: Color,
    val success: Color,
)

internal fun statusColorsFor(scheme: ColorScheme, dark: Boolean) = StatusColors(
    clean = scheme.primary,
    shielded = if (dark) Color(0xFFFFC043) else Color(0xFFB87400),
    relapse = if (dark) Color(0xFFFF7A6B) else Color(0xFFC9372C),
    unlogged = scheme.surfaceContainerHigh,
    warning = if (dark) Color(0xFFFFB74D) else Color(0xFF9A5B00),
    success = if (dark) Color(0xFF66E0A3) else Color(0xFF1B7F54),
)

val LocalStatusColors = staticCompositionLocalOf {
    StatusColors(
        clean = Color(0xFF5BE3A4), shielded = Color(0xFFFFC043), relapse = Color(0xFFFF7A6B),
        unlogged = Color(0xFF171717), warning = Color(0xFFFFB74D), success = Color(0xFF66E0A3),
    )
}

val LocalPureBlack = staticCompositionLocalOf { false }
