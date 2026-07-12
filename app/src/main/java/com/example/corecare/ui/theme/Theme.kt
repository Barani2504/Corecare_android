package com.example.corecare.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = CoreBlue,
    onPrimary = Color.White,
    primaryContainer = CoreBlueDark,
    onPrimaryContainer = Color.White,
    secondary = GreenAI,
    onSecondary = Color.White,
    tertiary = PurpleBP,
    error = ErrorRed,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = DividerDark
)

private val LightColorScheme = lightColorScheme(
    primary = CoreBlue,
    onPrimary = Color.White,
    primaryContainer = CoreBlueLight,
    onPrimaryContainer = TextPrimary,
    secondary = GreenAI,
    onSecondary = Color.White,
    tertiary = PurpleBP,
    error = ErrorRed,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceLight,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = TextSecondary,
    outline = DividerLight
)

/**
 * Extended color scheme for app-specific colors beyond Material3
 */
data class CoreCareColors(
    val cardBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val shimmer: Color,
    val isDark: Boolean
)

val LocalCoreCareColors = compositionLocalOf {
    CoreCareColors(
        cardBackground = CardLight,
        textPrimary = TextPrimary,
        textSecondary = TextSecondary,
        shimmer = Color(0xFFF0F0F0),
        isDark = false
    )
}

@Composable
fun CoreCareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val coreCareColors = if (darkTheme) {
        CoreCareColors(
            cardBackground = CardDark,
            textPrimary = TextPrimaryDark,
            textSecondary = TextSecondaryDark,
            shimmer = Color(0xFF2C2F36),
            isDark = true
        )
    } else {
        CoreCareColors(
            cardBackground = CardLight,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            shimmer = Color(0xFFF0F0F0),
            isDark = false
        )
    }

    // Set status bar color
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalCoreCareColors provides coreCareColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}