package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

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

@Composable
fun KadamCloudTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KadamDarkColorScheme,
        typography = Typography,
        content = content
    )
}
