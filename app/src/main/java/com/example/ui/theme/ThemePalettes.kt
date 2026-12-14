package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

data class PresetThemeColor(
    val id: String,
    val name: String,
    val description: String,
    val swatch: Color,
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme
)

fun blendColors(c1: Color, c2: Color, ratio: Float): Color {
    val clamped = ratio.coerceIn(0f, 1f)
    val inv = 1f - clamped
    val r = (c1.red * inv + c2.red * clamped).coerceIn(0f, 1f)
    val g = (c1.green * inv + c2.green * clamped).coerceIn(0f, 1f)
    val b = (c1.blue * inv + c2.blue * clamped).coerceIn(0f, 1f)
    return Color(r, g, b, 1f)
}

fun colorLuminance(color: Color): Float {
    return 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
}

/**
 * Normalizes a theme accent color to a consistent target brightness while preserving its exact
 * RGB hue ratios so light-mode backgrounds, containers, and borders receive clean, unmistakable
 * hue tinting without darkening the light surfaces.
 */
internal fun normalizeHueTint(color: Color, targetMaxChannel: Float = 0.86f): Color {
    val maxCh = maxOf(color.red, color.green, color.blue)
    if (maxCh < 0.01f) {
        val mid = (targetMaxChannel * 0.65f).coerceIn(0f, 1f)
        return Color(mid, mid, mid, 1f)
    }
    val scale = targetMaxChannel / maxCh
    return Color(
        red = (color.red * scale).coerceIn(0f, 1f),
        green = (color.green * scale).coerceIn(0f, 1f),
        blue = (color.blue * scale).coerceIn(0f, 1f),
        alpha = 1f
    )
}

private fun highContrastLightScheme(
    primary: Color,
    onPrimary: Color = Color.White,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color = Color.White,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color = AmberTertiaryLight,
    onTertiary: Color = AmberOnTertiaryLight,
    tertiaryContainer: Color = AmberTertiaryContainerLight,
    onTertiaryContainer: Color = AmberOnTertiaryContainerLight,
    accentTint: Color = primary
): ColorScheme {
    val lightTint = normalizeHueTint(accentTint, targetMaxChannel = 0.86f)
    val surface = blendColors(AchromaticLowestLight, lightTint, 0.025f)
    val surfaceBright = blendColors(AchromaticLowestLight, lightTint, 0.012f)
    val lowest = AchromaticLowestLight
    val low = blendColors(AchromaticLowLight, lightTint, 0.055f)
    val background = blendColors(AchromaticBackgroundLight, lightTint, 0.095f)
    val container = blendColors(AchromaticContainerLight, lightTint, 0.09f)
    val high = blendColors(AchromaticHighLight, lightTint, 0.135f)
    val highest = blendColors(AchromaticHighestLight, lightTint, 0.16f)
    val onSurface = blendColors(AchromaticOnSurfaceLight, primary, 0.15f)
    val onSurfaceVariant = blendColors(AchromaticOnSurfaceVariantLight, primary, 0.24f)
    val outline = blendColors(AchromaticOutlineLight, primary, 0.26f)
    val outlineVariant = blendColors(AchromaticOutlineVariantLight, lightTint, 0.20f)
    val inverseSurface = blendColors(Color(0xFF222222), primary, 0.18f)
    val inverseOnSurface = blendColors(Color(0xFFF5F5F5), lightTint, 0.08f)
    val inversePrimary = blendColors(lightTint, Color.White, 0.35f)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = high,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = Color.Black,
        surfaceBright = surfaceBright,
        surfaceDim = highest,
        surfaceContainer = container,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest,
        surfaceContainerLow = low,
        surfaceContainerLowest = lowest
    )
}

private fun highContrastDarkScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color = AmberTertiaryDark,
    onTertiary: Color = AmberOnTertiaryDark,
    tertiaryContainer: Color = AmberTertiaryContainerDark,
    onTertiaryContainer: Color = AmberOnTertiaryContainerDark,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onSurface: Color = Color(0xFFEEF4FA),
    onSurfaceVariant: Color = Color(0xFFC6D3E1),
    outline: Color = Color(0xFF8E9FB2),
    outlineVariant: Color
): ColorScheme {
    val lowest = blendColors(background, Color.Black, 0.35f)
    val low = blendColors(background, surface, 0.55f)
    val container = blendColors(surface, surfaceVariant, 0.42f)
    val high = surfaceVariant
    val highest = blendColors(surfaceVariant, Color.White, 0.08f)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = primaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = onSurface,
        inverseOnSurface = surface,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = Color.Black,
        surfaceBright = highest,
        surfaceDim = lowest,
        surfaceContainer = container,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest,
        surfaceContainerLow = low,
        surfaceContainerLowest = lowest
    )
}

fun generateCustomColorScheme(customColor: Color, isDark: Boolean): ColorScheme {
    val luminance = colorLuminance(customColor)
    val normalizedTint = normalizeHueTint(customColor, targetMaxChannel = 0.86f)

    return if (isDark) {
        val darkPrimary = blendColors(normalizedTint, Color.White, 0.32f)
        val onPrimary = blendColors(customColor, Color.Black, 0.78f)
        val darkContainer = blendColors(Color(0xFF1C1C1C), normalizedTint, 0.34f)
        val onContainer = blendColors(Color(0xFFF5F5F5), normalizedTint, 0.20f)
        val secondary = blendColors(Color(0xFFD0D0D0), normalizedTint, 0.28f)
        val onSecondary = blendColors(Color(0xFF181818), normalizedTint, 0.16f)
        val secondaryContainer = blendColors(Color(0xFF282828), normalizedTint, 0.24f)
        val onSecondaryContainer = blendColors(Color(0xFFF2F2F2), normalizedTint, 0.16f)
        val bg = blendColors(AchromaticBackgroundDark, normalizedTint, 0.055f)
        val surf = blendColors(AchromaticSurfaceDark, normalizedTint, 0.09f)
        val surfVar = blendColors(AchromaticSurfaceVariantDark, normalizedTint, 0.145f)
        val outVar = blendColors(AchromaticOutlineVariantDark, normalizedTint, 0.18f)
        val onSurf = blendColors(AchromaticOnSurfaceDark, normalizedTint, 0.07f)
        val onSurfVar = blendColors(AchromaticOnSurfaceVariantDark, normalizedTint, 0.12f)
        val out = blendColors(AchromaticOutlineDark, normalizedTint, 0.14f)

        highContrastDarkScheme(
            primary = darkPrimary,
            onPrimary = onPrimary,
            primaryContainer = darkContainer,
            onPrimaryContainer = onContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            background = bg,
            surface = surf,
            surfaceVariant = surfVar,
            onSurface = onSurf,
            onSurfaceVariant = onSurfVar,
            outline = out,
            outlineVariant = outVar
        )
    } else {
        val effectivePrimary = if (luminance > 0.52f) {
            blendColors(customColor, Color.Black, 0.35f)
        } else {
            customColor
        }
        val lightContainer = blendColors(Color.White, normalizedTint, 0.24f)
        val onContainer = blendColors(effectivePrimary, Color.Black, 0.58f)
        val secondary = blendColors(Color(0xFF4A4A4A), effectivePrimary, 0.45f)
        val secondaryContainer = blendColors(Color(0xFFE6E6E6), normalizedTint, 0.24f)
        val onSecondaryContainer = blendColors(Color(0xFF1A1A1A), effectivePrimary, 0.35f)

        highContrastLightScheme(
            primary = effectivePrimary,
            onPrimary = Color.White,
            primaryContainer = lightContainer,
            onPrimaryContainer = onContainer,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            accentTint = normalizedTint
        )
    }
}

val PRESET_THEMES = listOf(
    // 1. Ocean Blue (Default)
    PresetThemeColor(
        id = "ocean",
        name = "Ocean Blue",
        description = "Classic & reliable (Default)",
        swatch = Color(0xFF005A8D),
        lightScheme = highContrastLightScheme(
            primary = Color(0xFF005A8D),
            primaryContainer = Color(0xFFC7E2FF),
            onPrimaryContainer = Color(0xFF001C30),
            secondary = Color(0xFF3E5368),
            secondaryContainer = Color(0xFFD0E2F5),
            onSecondaryContainer = Color(0xFF0B1D2C)
        ),
        darkScheme = highContrastDarkScheme(
            primary = Color(0xFF8CC8FF),
            onPrimary = Color(0xFF003252),
            primaryContainer = Color(0xFF004B77),
            onPrimaryContainer = Color(0xFFD4E8FF),
            secondary = Color(0xFFB8CCE0),
            onSecondary = Color(0xFF213242),
            secondaryContainer = Color(0xFF35485A),
            onSecondaryContainer = Color(0xFFD7E7F8),
            background = Color(0xFF090D12),
            surface = Color(0xFF161E29),
            surfaceVariant = Color(0xFF253244),
            onSurface = Color(0xFFEEF4FA),
            onSurfaceVariant = Color(0xFFC6D3E1),
            outline = Color(0xFF8E9FB2),
            outlineVariant = Color(0xFF3B4D63)
        )
    ),

    // 2. Emerald Mint
    PresetThemeColor(
        id = "emerald",
        name = "Emerald Mint",
        description = "Fresh & financial",
        swatch = Color(0xFF006345),
        lightScheme = highContrastLightScheme(
            primary = EmeraldPrimaryLight,
            onPrimary = EmeraldOnPrimaryLight,
            primaryContainer = EmeraldPrimaryContainerLight,
            onPrimaryContainer = EmeraldOnPrimaryContainerLight,
            secondary = EmeraldSecondaryLight,
            onSecondary = EmeraldOnSecondaryLight,
            secondaryContainer = EmeraldSecondaryContainerLight,
            onSecondaryContainer = EmeraldOnSecondaryContainerLight
        ),
        darkScheme = highContrastDarkScheme(
            primary = EmeraldPrimaryDark,
            onPrimary = EmeraldOnPrimaryDark,
            primaryContainer = EmeraldPrimaryContainerDark,
            onPrimaryContainer = EmeraldOnPrimaryContainerDark,
            secondary = EmeraldSecondaryDark,
            onSecondary = EmeraldOnSecondaryDark,
            secondaryContainer = EmeraldSecondaryContainerDark,
            onSecondaryContainer = EmeraldOnSecondaryContainerDark,
            background = BackgroundDark,
            surface = SurfaceDark,
            surfaceVariant = SurfaceVariantDark,
            onSurface = OnSurfaceDark,
            onSurfaceVariant = OnSurfaceVariantDark,
            outline = OutlineDark,
            outlineVariant = OutlineVariantDark
        )
    ),

    // 3. Royal Violet
    PresetThemeColor(
        id = "violet",
        name = "Royal Violet",
        description = "Modern & elegant",
        swatch = Color(0xFF5B4397),
        lightScheme = highContrastLightScheme(
            primary = Color(0xFF5B4397),
            primaryContainer = Color(0xFFE4D6FF),
            onPrimaryContainer = Color(0xFF1E0055),
            secondary = Color(0xFF57506A),
            secondaryContainer = Color(0xFFE1D8F5),
            onSecondaryContainer = Color(0xFF191428)
        ),
        darkScheme = highContrastDarkScheme(
            primary = Color(0xFFD2BFFF),
            onPrimary = Color(0xFF361D70),
            primaryContainer = Color(0xFF4F378B),
            onPrimaryContainer = Color(0xFFECDDFF),
            secondary = Color(0xFFCEC3E2),
            onSecondary = Color(0xFF332D43),
            secondaryContainer = Color(0xFF4A435C),
            onSecondaryContainer = Color(0xFFEAE0FA),
            background = Color(0xFF0B0910),
            surface = Color(0xFF1A1624),
            surfaceVariant = Color(0xFF2B253A),
            onSurface = Color(0xFFF2EFF7),
            onSurfaceVariant = Color(0xFFD0C8DC),
            outline = Color(0xFF9B93A8),
            outlineVariant = Color(0xFF443B58)
        )
    ),

    // 4. Crimson Ruby
    PresetThemeColor(
        id = "ruby",
        name = "Crimson Ruby",
        description = "Luxe & vibrant",
        swatch = Color(0xFFA61E4D),
        lightScheme = highContrastLightScheme(
            primary = Color(0xFFA61E4D),
            primaryContainer = Color(0xFFFFD1DF),
            onPrimaryContainer = Color(0xFF3B0015),
            secondary = Color(0xFF6E4D57),
            secondaryContainer = Color(0xFFF9D5DF),
            onSecondaryContainer = Color(0xFF281219)
        ),
        darkScheme = highContrastDarkScheme(
            primary = Color(0xFFFFB2C8),
            onPrimary = Color(0xFF64002B),
            primaryContainer = Color(0xFF8E0B3F),
            onPrimaryContainer = Color(0xFFFFD9E3),
            secondary = Color(0xFFE8BEC9),
            onSecondary = Color(0xFF442830),
            secondaryContainer = Color(0xFF5D3E47),
            onSecondaryContainer = Color(0xFFFFDAE3),
            background = Color(0xFF10090B),
            surface = Color(0xFF211519),
            surfaceVariant = Color(0xFF352329),
            onSurface = Color(0xFFF6EEF0),
            onSurfaceVariant = Color(0xFFDCC8CE),
            outline = Color(0xFFA69097),
            outlineVariant = Color(0xFF523841)
        )
    ),

    // 5. Sunset Amber
    PresetThemeColor(
        id = "amber",
        name = "Sunset Amber",
        description = "Warm & gold",
        swatch = Color(0xFF7D4900),
        lightScheme = highContrastLightScheme(
            primary = Color(0xFF7D4900),
            primaryContainer = Color(0xFFFFD8B5),
            onPrimaryContainer = Color(0xFF291500),
            secondary = Color(0xFF69523B),
            secondaryContainer = Color(0xFFF8D8B8),
            onSecondaryContainer = Color(0xFF251504),
            tertiary = Color(0xFF006345),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFB8F3D8),
            onTertiaryContainer = Color(0xFF002114)
        ),
        darkScheme = highContrastDarkScheme(
            primary = Color(0xFFFFB96E),
            onPrimary = Color(0xFF482700),
            primaryContainer = Color(0xFF6A3C00),
            onPrimaryContainer = Color(0xFFFFDDBA),
            secondary = Color(0xFFE3C2A3),
            onSecondary = Color(0xFF412D17),
            secondaryContainer = Color(0xFF5A432B),
            onSecondaryContainer = Color(0xFFFFDFC1),
            tertiary = Color(0xFF5EE6B5),
            onTertiary = Color(0xFF003825),
            tertiaryContainer = Color(0xFF00543B),
            onTertiaryContainer = Color(0xFFC4F9E0),
            background = Color(0xFF100B06),
            surface = Color(0xFF211911),
            surfaceVariant = Color(0xFF35291D),
            onSurface = Color(0xFFF6EFE9),
            onSurfaceVariant = Color(0xFFDCCCBF),
            outline = Color(0xFFA69688),
            outlineVariant = Color(0xFF524030)
        )
    ),

    // 6. Nordic Teal
    PresetThemeColor(
        id = "teal",
        name = "Nordic Teal",
        description = "Balanced & arctic",
        swatch = Color(0xFF006060),
        lightScheme = highContrastLightScheme(
            primary = Color(0xFF006060),
            primaryContainer = Color(0xFFB5ECEB),
            onPrimaryContainer = Color(0xFF001F1F),
            secondary = Color(0xFF3F5B5B),
            secondaryContainer = Color(0xFFC8E5E4),
            onSecondaryContainer = Color(0xFF041E1E)
        ),
        darkScheme = highContrastDarkScheme(
            primary = Color(0xFF7ADAD9),
            onPrimary = Color(0xFF003737),
            primaryContainer = Color(0xFF005151),
            onPrimaryContainer = Color(0xFFBAF3F2),
            secondary = Color(0xFFB4D0D0),
            onSecondary = Color(0xFF1D3535),
            secondaryContainer = Color(0xFF344D4D),
            onSecondaryContainer = Color(0xFFD0ECEB),
            background = Color(0xFF070D0E),
            surface = Color(0xFF131F20),
            surfaceVariant = Color(0xFF213435),
            onSurface = Color(0xFFEDF4F4),
            onSurfaceVariant = Color(0xFFC5D3D3),
            outline = Color(0xFF8E9E9E),
            outlineVariant = Color(0xFF385052)
        )
    ),

    // 7. Slate Charcoal
    PresetThemeColor(
        id = "charcoal",
        name = "Slate Charcoal",
        description = "Minimalist & sleek",
        swatch = Color(0xFF374151),
        lightScheme = highContrastLightScheme(
            primary = Color(0xFF374151),
            primaryContainer = Color(0xFFD6DBE1),
            onPrimaryContainer = Color(0xFF11161D),
            secondary = Color(0xFF4B5563),
            secondaryContainer = Color(0xFFE2E6EB),
            onSecondaryContainer = Color(0xFF161C24),
            accentTint = Color(0xFF6E7681)
        ),
        darkScheme = highContrastDarkScheme(
            primary = Color(0xFFC8D0DA),
            onPrimary = Color(0xFF181D24),
            primaryContainer = Color(0xFF39414C),
            onPrimaryContainer = Color(0xFFEAEFF5),
            secondary = Color(0xFFC2C8D0),
            onSecondary = Color(0xFF23282F),
            secondaryContainer = Color(0xFF3B414A),
            onSecondaryContainer = Color(0xFFE6EBF0),
            background = Color(0xFF0A0C0E),
            surface = Color(0xFF171A1F),
            surfaceVariant = Color(0xFF272C33),
            onSurface = Color(0xFFF3F4F6),
            onSurfaceVariant = Color(0xFFCACED4),
            outline = Color(0xFF9399A1),
            outlineVariant = Color(0xFF414852)
        )
    )
)
