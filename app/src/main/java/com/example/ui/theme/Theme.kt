package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun MyApplicationTheme(
    themeMode: Int = 0, // 0 = System, 1 = Light, 2 = Dark
    themeColorId: String = "ocean",
    customThemeColor: Int = 0xFF7C3AED.toInt(),
    dynamicColor: Boolean = false, // Bespoke high-contrast brand palette default
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        themeColorId == "custom" -> {
            generateCustomColorScheme(Color(customThemeColor), isDark)
        }
        else -> {
            val preset = PRESET_THEMES.find { it.id == themeColorId } ?: PRESET_THEMES.first()
            if (isDark) preset.darkScheme else preset.lightScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
