package com.bijlialert.bihar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bijlialert.bihar.data.models.ThemeMode

val NavyDark = Color(0xFF0B192C)
val NavySurface = Color(0xFF132641)
val NavyCard = Color(0xFF1A3254)
val BijliGreen = Color(0xFF15803D)
val BijliGreenBright = Color(0xFF22C55E)
val BijliRed = Color(0xFFDC2626)
val BijliRedBright = Color(0xFFEF4444)
val BijliAmber = Color(0xFFD97706)
val BijliGrey = Color(0xFF64748B)
val PureWhite = Color(0xFFFFFFFF)
val SoftBgLight = Color(0xFFF4F7FB)

private val LightColors = lightColorScheme(
    primary = NavyDark,
    onPrimary = PureWhite,
    secondary = BijliGreen,
    onSecondary = PureWhite,
    error = BijliRed,
    onError = PureWhite,
    background = SoftBgLight,
    onBackground = NavyDark,
    surface = PureWhite,
    onSurface = NavyDark,
    surfaceVariant = Color(0xFFE6EEF8),
    onSurfaceVariant = Color(0xFF334155)
)

private val DarkColors = darkColorScheme(
    primary = BijliGreenBright,
    onPrimary = NavyDark,
    secondary = BijliGreenBright,
    onSecondary = NavyDark,
    error = BijliRedBright,
    onError = PureWhite,
    background = NavyDark,
    onBackground = PureWhite,
    surface = NavySurface,
    onSurface = PureWhite,
    surfaceVariant = NavyCard,
    onSurfaceVariant = Color(0xFFCBD5E1)
)

@Composable
fun BijliAlertTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
