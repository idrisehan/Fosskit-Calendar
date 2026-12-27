package com.fosskit.calendar.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeMode(val label: String) {
    OLED("Pure Black (OLED)"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AppAccent(val label: String, val color: Color) {
    MONOCHROME("Monochrome", Color(0xFFFFFFFF)),
    OCEAN_BLUE("Ocean Blue", Color(0xFF3B82F6)),
    EMERALD("Emerald", Color(0xFF10B981)),
    VIOLET("Violet", Color(0xFF8B5CF6)),
    AMBER("Amber", Color(0xFFF59E0B)),
    CRIMSON("Crimson", Color(0xFFEF4444))
}

@Composable
fun FosskitCalendarTheme(
    themeMode: AppThemeMode = AppThemeMode.OLED,
    accent: AppAccent = AppAccent.MONOCHROME,
    content: @Composable () -> Unit
) {
    val isLight = themeMode == AppThemeMode.LIGHT

    // In Light mode, Monochrome accent becomes pure black for readability
    val primaryColor = if (isLight && accent == AppAccent.MONOCHROME) {
        Color(0xFF111111)
    } else {
        accent.color
    }

    val onPrimaryColor = if (accent == AppAccent.MONOCHROME) {
        if (isLight) Color(0xFFFFFFFF) else Color(0xFF000000)
    } else {
        Color(0xFFFFFFFF)
    }

    val colorScheme = when (themeMode) {
        AppThemeMode.OLED -> darkColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryColor.copy(alpha = 0.18f),
            onPrimaryContainer = primaryColor,
            secondary = primaryColor,
            onSecondary = onPrimaryColor,
            secondaryContainer = Color(0xFF1A1A1A),
            onSecondaryContainer = Color(0xFFFFFFFF),
            background = Color(0xFF000000),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF000000),
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF121212),
            onSurfaceVariant = Color(0xFFA3A3A3),
            outline = Color(0xFF262626),
            outlineVariant = Color(0xFF1A1A1A)
        )

        AppThemeMode.DARK -> darkColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryColor.copy(alpha = 0.18f),
            onPrimaryContainer = primaryColor,
            secondary = primaryColor,
            onSecondary = onPrimaryColor,
            secondaryContainer = Color(0xFF2C2C2C),
            onSecondaryContainer = Color(0xFFFFFFFF),
            background = Color(0xFF1E1E1E),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF1E1E1E),
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF2A2A2A),
            onSurfaceVariant = Color(0xFFB0B0B0),
            outline = Color(0xFF3A3A3A),
            outlineVariant = Color(0xFF2C2C2C)
        )

        AppThemeMode.LIGHT -> lightColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryColor.copy(alpha = 0.14f),
            onPrimaryContainer = primaryColor,
            secondary = primaryColor,
            onSecondary = onPrimaryColor,
            secondaryContainer = Color(0xFFEAEAEA),
            onSecondaryContainer = Color(0xFF111111),
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF111111),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF111111),
            surfaceVariant = Color(0xFFF3F3F3),
            onSurfaceVariant = Color(0xFF555555),
            outline = Color(0xFFD4D4D4),
            outlineVariant = Color(0xFFE5E5E5)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLight
            controller.isAppearanceLightNavigationBars = isLight
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}