package dev.freenavi.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object FreeNaviColors {
    val BlackBg = Color(0xFF000000)
    val CardSurface = Color(0xFF16171A)
    val ElevatedSurface = Color(0xFF23252A)
    val PillBorder = Color(0xFF2C2E35)
    val AccentBlue = Color(0xFF2F80ED)
    val AccentPurple = Color(0xFF6366F1)
    val AccentPink = Color(0xFFEC4899)
    val AccentGreen = Color(0xFF22C55E)
    val AccentCyan = Color(0xFF06B6D4)
    val AccentAmber = Color(0xFFF59E0B)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val Divider = Color(0xFF24262B)
}

private val FreeNaviDarkScheme = darkColorScheme(
    primary = FreeNaviColors.AccentBlue,
    onPrimary = Color.White,
    secondary = FreeNaviColors.AccentCyan,
    onSecondary = Color.White,
    background = FreeNaviColors.BlackBg,
    onBackground = FreeNaviColors.TextPrimary,
    surface = FreeNaviColors.CardSurface,
    onSurface = FreeNaviColors.TextPrimary,
    surfaceVariant = FreeNaviColors.ElevatedSurface,
    onSurfaceVariant = FreeNaviColors.TextSecondary,
    error = Color(0xFFEF4444),
)

@Composable
fun FreeNaviTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FreeNaviDarkScheme,
        content = content,
    )
}
