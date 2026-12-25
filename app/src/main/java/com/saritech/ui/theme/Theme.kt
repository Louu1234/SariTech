package com.saritech.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = PandanGreen,
    onPrimary = Color.White,
    primaryContainer = PandanLight,
    onPrimaryContainer = PandanDeep,
    inversePrimary = Color(0xFF84D8B5),
    secondary = Color(0xFF835500),
    onSecondary = Color.White,
    secondaryContainer = MangoYellowLight,
    onSecondaryContainer = Color(0xFF3A2600),
    tertiary = Terracotta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCD),
    onTertiaryContainer = Color(0xFF5C1D02),
    background = Color(0xFFEFF4F0),
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE6EDE8),
    onSurfaceVariant = Color(0xFF4E5D55),
    surfaceTint = PandanGreen,
    inverseSurface = Color(0xFF2B352F),
    inverseOnSurface = Color(0xFFEDF2EE),
    error = GumamelaRed,
    onError = Color.White,
    errorContainer = Color(0xFFFDE4E1),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF76867D),
    outlineVariant = Color(0xFFD3DDD6),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFD8DED9),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBF9),
    surfaceContainer = Color(0xFFF9FBF9),
    surfaceContainerHigh = Color(0xFFF2F6F3),
    surfaceContainerHighest = Color(0xFFE6EDE8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF84D8B5),
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF00513B),
    onPrimaryContainer = PandanLight,
    inversePrimary = PandanGreen,
    secondary = Color(0xFFF6BE4F),
    onSecondary = Color(0xFF412D00),
    secondaryContainer = Color(0xFF5C4200),
    onSecondaryContainer = MangoYellowLight,
    tertiary = Color(0xFFFFB598),
    onTertiary = Color(0xFF5C1D02),
    tertiaryContainer = Color(0xFF6B2A0C),
    onTertiaryContainer = Color(0xFFFFDBCD),
    background = Color(0xFF0E1512),
    onBackground = Color(0xFFE0E7E1),
    surface = Color(0xFF18211C),
    onSurface = Color(0xFFE0E7E1),
    surfaceVariant = Color(0xFF29342E),
    onSurfaceVariant = Color(0xFFBAC8BF),
    surfaceTint = Color(0xFF84D8B5),
    inverseSurface = Color(0xFFE0E7E1),
    inverseOnSurface = Color(0xFF2B352F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF4A1C19),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF84948A),
    outlineVariant = Color(0xFF3B4740),
    surfaceBright = Color(0xFF34403A),
    surfaceDim = Color(0xFF0E1512),
    surfaceContainerLowest = Color(0xFF0A100D),
    surfaceContainerLow = Color(0xFF141C18),
    surfaceContainer = Color(0xFF19221D),
    surfaceContainerHigh = Color(0xFF232D27),
    surfaceContainerHighest = Color(0xFF2E3832),
)

/**
 * App theme. Brand colors are always used (no dynamic color) so the
 * tindahan identity stays consistent on every device.
 */
@Composable
fun SariTechTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    largeText: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Keep status/navigation bar icons readable even when the user forces a
    // theme that differs from the system setting.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalStatusColors provides if (darkTheme) DarkStatusColors else LightStatusColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = scaledTypography(if (largeText) 1.15f else 1f),
            content = content,
        )
    }
}
