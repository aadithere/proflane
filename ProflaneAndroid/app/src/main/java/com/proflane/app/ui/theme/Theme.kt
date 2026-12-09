package com.proflane.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ProflaneColorScheme = lightColorScheme(
    primary = ProflaneColors.Obsidian,
    onPrimary = ProflaneColors.Surface,
    secondary = ProflaneColors.PrimaryAction,
    onSecondary = ProflaneColors.Surface,
    tertiary = ProflaneColors.ElectricBlue,
    background = ProflaneColors.Surface,
    onBackground = ProflaneColors.OnSurface,
    surface = ProflaneColors.Surface,
    onSurface = ProflaneColors.OnSurface,
    surfaceVariant = ProflaneColors.SurfaceContainer,
    onSurfaceVariant = ProflaneColors.OnSurfaceVariant,
    outline = ProflaneColors.Outline,
    outlineVariant = ProflaneColors.OutlineVariant,
    error = ProflaneColors.Error,
    onError = ProflaneColors.Surface,
    errorContainer = ProflaneColors.ErrorContainer,
    onErrorContainer = ProflaneColors.OnErrorContainer,
)

@Composable
fun ProflaneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ProflaneColorScheme,
        typography = ProflaneTypography,
        content = content,
    )
}
