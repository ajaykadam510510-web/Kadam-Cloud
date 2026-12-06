package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KadamDarkColorScheme = darkColorScheme(
    primary = KadamRed,
    onPrimary = KadamTextPrimary,
    primaryContainer = KadamRedDark,
    onPrimaryContainer = KadamTextPrimary,
    secondary = KadamLinkBlue,
    onSecondary = KadamTextPrimary,
    secondaryContainer = KadamSurfaceElevated,
    onSecondaryContainer = KadamTextPrimary,
    tertiary = KadamStorageGreen,
    onTertiary = KadamTextPrimary,
    background = KadamBackground,
    onBackground = KadamTextPrimary,
    surface = KadamSurface,
    onSurface = KadamTextPrimary,
    surfaceVariant = KadamSurfaceCard,
    onSurfaceVariant = KadamTextSecondary,
    surfaceContainerLow = KadamBottomBarBg,
    surfaceContainer = KadamSurfaceCard,
    surfaceContainerHigh = KadamSurfaceElevated,
    outline = KadamDivider,
    outlineVariant = KadamDivider,
    error = KadamRed,
    onError = KadamTextPrimary
)

private val KadamLightColorScheme = lightColorScheme(
    primary = KadamRed,
    onPrimary = Color.White,
    secondary = KadamLinkBlue,
    onSecondary = Color.White,
    tertiary = KadamStorageGreen,
    onTertiary = Color.White,
    background = Color(0xFFF6F6F8),
    onBackground = Color(0xFF141416),
    surface = Color.White,
    onSurface = Color(0xFF141416),
    surfaceVariant = Color(0xFFECECEF),
    onSurfaceVariant = Color(0xFF5E5E64),
    outline = Color(0xFFE0E0E5),
    error = KadamRed,
    onError = Color.White
)

@Composable
fun KadamCloudTheme(
    themeMode: String = "Dark",
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        "Light" -> false
        "System default" -> isSystemInDarkTheme()
        else -> true
    }
    MaterialTheme(
        colorScheme = if (useDark) KadamDarkColorScheme else KadamLightColorScheme,
        typography = Typography,
        content = content
    )
}
