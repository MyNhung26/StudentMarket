package com.example.studentmarket.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val StudentMarketColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = BluePastelBg,
    onPrimaryContainer = BluePrimary,
    secondary = BlueSecondary,
    onSecondary = SurfaceWhite,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = BluePastelBg,
    onSurfaceVariant = TextSecondary,
    outline = BluePastelBorder,
    error = StatusError
)

@Composable
fun StudentMarketTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudentMarketColorScheme,
        typography = Typography,
        content = content
    )
}