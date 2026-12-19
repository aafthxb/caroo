package com.caroo.vehiclestudio.ui.theme

import androidx.compose.ui.graphics.Color

// Canonical Caroo — Architectural Automotive Dark palette (caroo_design_system.md)
val Surface = Color(0xFF07080A)
val SurfaceContainerLow = Color(0xFF0B0D11)
val SurfaceContainer = Color(0xFF0F1115)
val SurfaceContainerHigh = Color(0xFF171A20)
val OnSurface = Color(0xFFF8FAFC)
val OnSurfaceVariant = Color(0xFF919093)
val OnSurfaceMuted = Color(0xFF77777A)
val Primary = Color(0xFFF8FAFC)
val OnPrimary = Color(0xFF07080A)
val Secondary = Color(0xFF171A20)
val OnSecondary = Color(0xFFF8FAFC)
val Outline = Color(0xFF2D3133)
val OutlineVariant = Color(0xFF1F2229)
val ErrorColor = Color(0xFFFF5449)
val OnError = Color(0xFF07080A)

// Legacy aliases — mirrored 1:1 with web/src/app/globals.css
val CanvasBg = Surface
val SurfaceCard = SurfaceContainer
val SurfaceElevated = SurfaceContainerHigh
val SurfaceGlass = Color(0xEB0F1115)
val SurfaceGlassFallback = Color(0xF50F1115)
val BorderSubtle = OutlineVariant
val BorderStrong = Outline
val SpecularTop = Color(0x0FFFFFFF)

// Primary CTA: stark white with obsidian text (strictly monochrome)
val AccentPrimary = Primary
val OnAccent = OnPrimary

// Semantic dots only
val StatusReady = Color(0xFF10B981)
val StatusWarn = Color(0xFFF59E0B)
val StatusError = ErrorColor
val AccentTrack = StatusError

val TextPrimary = OnSurface
val TextSecondary = OnSurfaceVariant
val TextTelemetry = OnSurfaceMuted
val TextMuted = OnSurfaceVariant

fun parseHexColor(hex: String, fallback: Color = TextSecondary): Color {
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
