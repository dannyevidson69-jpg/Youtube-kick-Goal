package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val GoalDarkColorScheme = darkColorScheme(
    primary = GoalEmeraldPrimary,
    onPrimary = GoalObsidian,
    primaryContainer = GoalCardElevated,
    onPrimaryContainer = GoalEmeraldPrimary,
    secondary = GoalCyanAccent,
    onSecondary = GoalObsidian,
    secondaryContainer = GoalCardSurface,
    onSecondaryContainer = GoalCyanAccent,
    tertiary = GoalGoldAccent,
    onTertiary = GoalObsidian,
    background = GoalObsidian,
    onBackground = TextPrimary,
    surface = GoalDarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = GoalCardSurface,
    onSurfaceVariant = TextSecondary,
    outline = GoalBorder,
    error = GoalCoralRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // GOAL is primarily styled as a high-contrast dark video app
    content: @Composable () -> Unit
) {
    val colorScheme = GoalDarkColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = GoalObsidian.toArgb()
                window.navigationBarColor = GoalObsidian.toArgb()
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = false
                insetsController.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
