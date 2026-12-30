package com.afkari.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val AfkariLightColorScheme = lightColorScheme(
    primary = AfkariColors.SageStart,
    onPrimary = AfkariColors.HighlightLight,
    primaryContainer = AfkariColors.HoneyTop,
    onPrimaryContainer = AfkariColors.HoneyInk,
    secondary = AfkariColors.PeachEnd,
    onSecondary = AfkariColors.InkPrimary,
    background = AfkariColors.CanvasTop,
    onBackground = AfkariColors.InkPrimary,
    surface = AfkariColors.CardTop,
    onSurface = AfkariColors.InkPrimary,
    surfaceVariant = AfkariColors.WellBackground,
    onSurfaceVariant = AfkariColors.InkSecondary,
    error = AfkariColors.DangerInk,
    onError = AfkariColors.HighlightLight,
    outline = AfkariColors.BorderWarm
)

@Composable
fun AfkariTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = AfkariLightColorScheme,
            typography = AfkariTypography,
            content = content
        )
    }
}
