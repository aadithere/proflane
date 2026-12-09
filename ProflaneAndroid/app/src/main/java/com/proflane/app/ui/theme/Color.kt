package com.proflane.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Design tokens lifted from the Proflane design system (light + dark palettes).
 */
object ProflaneColors {
    // Brand / palette
    val Obsidian = Color(0xFF0B0B0C)
    val Titanium = Color(0xFFF5F5F7)
    val Alloy = Color(0xFFE5E5E8)
    val ElectricBlue = Color(0xFF0071FF)
    val PrimaryAction = Color(0xFF0058CA)

    // Status
    val Success = Color(0xFF166534)
    val OnSuccess = Color(0xFFFFFFFF)
    val SuccessContainer = Color(0xFFDCFCE7)
    val OnSuccessContainer = Color(0xFF14532D)
    val Warning = Color(0xFF92400E)
    val WarningContainer = Color(0xFFFEF3C7)
    val Error = Color(0xFFBA1A1A)
    val ErrorContainer = Color(0xFFFFEDEA)
    val OnErrorContainer = Color(0xFF410002)

    // Light surfaces
    val Surface = Color(0xFFFFFFFF)
    val SurfaceDim = Color(0xFFF5F5F7)
    val SurfaceContainer = Color(0xFFF5F5F7)
    val SurfaceContainerHigh = Color(0xFFE5E5E8)
    val OnSurface = Color(0xFF0B0B0C)
    val OnSurfaceVariant = Color(0xFF5F5E5F)
    val Outline = Color(0xFFE5E5E8)
    val OutlineVariant = Color(0xFFC8C6C7)

    // Tinted card fills (surface-container at 50/60/70% over white)
    val CardSubtle = Color(0xFFFAFAFB)
    val Card = Color(0xFFF8F8F9)
    val CardStrong = Color(0xFFF7F7F8)

    // Dark surfaces (scanner)
    val DarkSurface = Color(0xFF0B0B0C)
    val DarkSurfaceDim = Color(0xFF161618)
    val DarkSurfaceContainer = Color(0xFF1C1C1E)
    val DarkSurfaceContainerHigh = Color(0xFF2C2C2E)
    val DarkOnSurface = Color(0xFFF5F5F7)
    val DarkOnSurfaceVariant = Color(0xFFADAAAC)
    val DarkOutline = Color(0xFF2C2C2E)
    val DarkOutlineVariant = Color(0xFF474647)
    val DarkPrimary = Color(0xFFFFFFFF)
    val DarkSecondary = Color(0xFF558DFF)
}
