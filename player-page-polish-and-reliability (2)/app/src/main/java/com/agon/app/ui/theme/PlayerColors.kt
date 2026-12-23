package com.agon.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Colours for the Player page's chrome. They sit on top of the artwork-derived gradient, so they
 * are intentionally independent of the Material scheme.
 */
@Immutable
internal data class PlayerUiColors(
    val primary: Color,
    val secondary: Color,
    val inactive: Color,
    val container: Color,
    val containerStrong: Color,
    val border: Color,
    val borderStrong: Color,
    val scrim: Color,
    val sheet: Color,
    val sheetContent: Color,
    val sheetMuted: Color,
    val sheetAccent: Color,
    val liked: Color,
)

internal fun playerUiColors(highContrast: Boolean): PlayerUiColors = if (highContrast) {
    PlayerUiColors(
        primary = Color.White,
        secondary = Color.White.copy(alpha = 0.96f),
        inactive = Color.White.copy(alpha = 0.88f),
        container = Color.Black.copy(alpha = 0.58f),
        containerStrong = Color.White.copy(alpha = 0.30f),
        border = Color.White.copy(alpha = 0.62f),
        borderStrong = Color.White.copy(alpha = 0.92f),
        scrim = Color.Black.copy(alpha = 0.72f),
        sheet = Color(0xFF07060A),
        sheetContent = Color.White,
        sheetMuted = Color.White.copy(alpha = 0.92f),
        sheetAccent = Color(0xFFFFA8B6),
        liked = Color(0xFFFF9DB4),
    )
} else {
    PlayerUiColors(
        primary = Color.White,
        secondary = Color.White.copy(alpha = 0.84f),
        inactive = Color.White.copy(alpha = 0.64f),
        container = Color.White.copy(alpha = 0.11f),
        containerStrong = Color.White.copy(alpha = 0.20f),
        border = Color.White.copy(alpha = 0.16f),
        borderStrong = Color.White.copy(alpha = 0.34f),
        scrim = Color.Black.copy(alpha = 0.50f),
        sheet = Color(0xFF15131C),
        sheetContent = Color(0xFFF6F3FA),
        sheetMuted = Color(0xFFB9B2C9),
        sheetAccent = Color(0xFFFF8FA2),
        liked = LikedColor,
    )
}
