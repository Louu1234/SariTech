package com.saritech.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand palette - pandan green, mangga yellow and gumamela red.
val PandanGreen = Color(0xFF00694B)
val PandanDeep = Color(0xFF00382A)
val PandanBright = Color(0xFF007F5C)
val PandanLight = Color(0xFFB8F0D6)
val MangoYellow = Color(0xFFFFB627)
val MangoYellowLight = Color(0xFFFFE3A8)
val GumamelaRed = Color(0xFFB3261E)
val Terracotta = Color(0xFFB8430F)
val TerracottaDeep = Color(0xFF7F2A06)
val Ink = Color(0xFF17211C)

/** Status colors that must stay readable in both light and dark themes. */
@Immutable
data class StatusColors(
    val ok: Color,
    val okContainer: Color,
    val low: Color,
    val lowContainer: Color,
    val out: Color,
    val outContainer: Color,
)

val LightStatusColors = StatusColors(
    ok = Color(0xFF00694B),
    okContainer = Color(0xFFDDF5E8),
    low = Color(0xFF8A5200),
    lowContainer = Color(0xFFFFEFC9),
    out = Color(0xFFB3261E),
    outContainer = Color(0xFFFDE4E1),
)

val DarkStatusColors = StatusColors(
    ok = Color(0xFF84D8B5),
    okContainer = Color(0xFF0F3B2C),
    low = Color(0xFFF6BE4F),
    lowContainer = Color(0xFF40300A),
    out = Color(0xFFFFB4AB),
    outContainer = Color(0xFF4A1C19),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
val LocalDarkTheme = staticCompositionLocalOf { false }

val StockOk: Color @Composable @ReadOnlyComposable get() = LocalStatusColors.current.ok
val StockOkContainer: Color @Composable @ReadOnlyComposable get() = LocalStatusColors.current.okContainer
val StockLow: Color @Composable @ReadOnlyComposable get() = LocalStatusColors.current.low
val StockLowContainer: Color @Composable @ReadOnlyComposable get() = LocalStatusColors.current.lowContainer
val StockOut: Color @Composable @ReadOnlyComposable get() = LocalStatusColors.current.out
val StockOutContainer: Color @Composable @ReadOnlyComposable get() = LocalStatusColors.current.outContainer
