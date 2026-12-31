package com.afkari.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.afkari.app.data.prefs.ThemeMode

private fun lightScheme(p: AfkariPalette) = lightColorScheme(
    primary = p.sageStart,
    onPrimary = Color.White,
    primaryContainer = p.honeyTop,
    onPrimaryContainer = p.honeyInk,
    secondary = p.peachEnd,
    onSecondary = p.inkPrimary,
    background = p.canvasTop,
    onBackground = p.inkPrimary,
    surface = p.cardTop,
    onSurface = p.inkPrimary,
    surfaceVariant = p.wellMid,
    onSurfaceVariant = p.inkSecondary,
    error = p.dangerInk,
    onError = Color.White,
    outline = p.borderWarm
)

private fun darkScheme(p: AfkariPalette) = darkColorScheme(
    primary = p.sageStart,
    onPrimary = Color.White,
    primaryContainer = p.honeyTop,
    onPrimaryContainer = p.honeyInk,
    secondary = p.peachEnd,
    onSecondary = Color.White,
    background = p.canvasTop,
    onBackground = p.inkPrimary,
    surface = p.cardTop,
    onSurface = p.inkPrimary,
    surfaceVariant = p.wellMid,
    onSurfaceVariant = p.inkSecondary,
    error = p.dangerInk,
    onError = Color.White,
    outline = p.borderWarm
)

@Composable
fun AfkariTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val palette = if (useDark) DarkAfkariPalette else LightAfkariPalette
    AfkariColors.activePalette = palette
    SideEffect {
        AfkariColors.activePalette = palette
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (useDark) darkScheme(palette) else lightScheme(palette),
            typography = buildAfkariTypography(palette),
            content = content
        )
    }
}
