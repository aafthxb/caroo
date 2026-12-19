package com.caroo.vehiclestudio.ui.theme

import androidx.compose.ui.graphics.Color

// Canonical CAROO Studio — Material 3 Expressive Dark palette (caroo_design_system.md)
val Primary = Color(0xFFD4E4F7)
val OnPrimary = Color(0xFF0F1115)
val Secondary = Color(0xFF9AA0A8)
val OnSecondary = Color(0xFF0F1115)
val SecondaryContainer = Color(0xFF2B394A)
val OnSecondaryContainer = Color(0xFFD4E4F7)

val Surface = Color(0xFF0F1115)
val OnSurface = Color(0xFFF1F3F5)
val OnSurfaceVariant = Color(0xFF9AA0A8)

val SurfaceContainerLowest = Color(0xFF0F1115)
val SurfaceContainerLow = Color(0xFF181B21)
val SurfaceContainer = Color(0xFF181B21)
val SurfaceContainerMid = Color(0xFF1C2027)
val SurfaceContainerHigh = Color(0xFF21252D)
val SurfaceContainerHighest = Color(0xFF2B394A)

// Internal list dividers only — zero 1px wireframe card borders
val Outline = Color(0xFF2A2F38)
val OutlineVariant = Color(0xFF21252D)

// Muted error tone only (no neon accents)
val ErrorColor = Color(0xFFE57373)
val OnError = Color(0xFF0F1115)

// Cyclorama stage lighting stops (3D Studio)
val CycloramaLitCenter = Color(0xFF1C2027)
val CycloramaDimCenter = Color(0xFF14171D)

fun parseHexColor(hex: String, fallback: Color = OnSurfaceVariant): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        when (cleaned.length) {
            6 -> Color(("FF$cleaned").toLong(16))
            8 -> Color(cleaned.toLong(16))
            else -> fallback
        }
    } catch (_: IllegalArgumentException) {
        fallback
    }
}
