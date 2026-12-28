package com.example.shopvisittracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ShopBlueScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = BlueContainer,
    onPrimaryContainer = BlueDeep,
    secondary = BlueDeep,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    tertiary = PendingBlue,
    onTertiary = androidx.compose.ui.graphics.Color.White,
    background = BluePale,
    onBackground = Ink,
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = Ink,
    surfaceVariant = BlueContainer,
    onSurfaceVariant = MutedInk,
    outlineVariant = BorderBlue
)

@Composable
fun ShopVisitTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShopBlueScheme,
        typography = Typography,
        content = content
    )
}
