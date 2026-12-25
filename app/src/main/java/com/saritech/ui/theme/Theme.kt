package com.saritech.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity

private val LightColors = lightColorScheme(
    primary = SariGreen,
    onPrimary = Color.White,
    primaryContainer = SariGreenLight,
    onPrimaryContainer = SariGreenDark,
    secondary = MangoYellow,
    onSecondary = Ink,
    secondaryContainer = MangoYellowLight,
    onSecondaryContainer = Ink,
    tertiary = ClayRed,
    onTertiary = Color.White,
    background = WarmCream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = WarmSand,
    onSurfaceVariant = InkSoft,
    error = ClayRed,
    onError = Color.White,
    outline = Color(0xFFB8A98F),
)

private val DarkColors = darkColorScheme(
    primary = SariGreenLight,
    onPrimary = SariGreenDark,
    primaryContainer = SariGreenDark,
    onPrimaryContainer = SariGreenLight,
    secondary = MangoYellow,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF5C4300),
    onSecondaryContainer = MangoYellowLight,
    tertiary = Color(0xFFFFB4A3),
    onTertiary = Color(0xFF5C1900),
    background = DarkBg,
    onBackground = Color(0xFFF2E8DA),
    surface = DarkSurface,
    onSurface = Color(0xFFF2E8DA),
    surfaceVariant = Color(0xFF3A332C),
    onSurfaceVariant = Color(0xFFCDBFB0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    outline = Color(0xFF8D8071),
)

/**
 * SariTech theme. Brand colors are always used (no dynamic color) so the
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

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = scaledTypography(if (largeText) 1.15f else 1f),
        content = content,
    )
}
