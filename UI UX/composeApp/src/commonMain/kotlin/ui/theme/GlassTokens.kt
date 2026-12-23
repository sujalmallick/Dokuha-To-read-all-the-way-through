package ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for all glass design system tokens (Dark, OLED, Light).
 */
@Immutable
data class GlassTokens(
    val isDark: Boolean,
    // Blur radii (used only in FULL tier)
    val regularBlur: Dp = 12.dp,
    val clearBlur: Dp = 6.dp,
    val sheetBlur: Dp = 20.dp,
    // Surface tints
    val regularTint: Color,
    val clearTint: Color,
    val sheetTint: Color,
    val reducedTint: Color,
    val readerOverlayTint: Color,
    // Borders & inner highlights
    val borderWidth: Dp = 1.dp,
    val innerGlowWidth: Dp = 0.5.dp,
    val borderHighlightTopLeft: Color,
    val borderMid: Color,
    val borderBottomRight: Color,
    val innerGlowColor: Color,
    val sheenTopColor: Color,
    val sheenMidColor: Color,
    // Elevations
    val chipElevation: Dp = 2.dp,
    val cardElevation: Dp = 6.dp,
    val barElevation: Dp = 10.dp,
    val sheetElevation: Dp = 14.dp,
    // Corner radii (CapsuleShape is reserved exclusively for the floating bottom dock)
    val radiusXs: Dp = 8.dp,
    val radiusSm: Dp = 12.dp,
    val radiusMd: Dp = 16.dp,
    val radiusLg: Dp = 24.dp,
    // Interaction states
    val floatingPressScale: Float = 1.03f,
    val buttonPressScale: Float = 0.97f,
    val disabledAlpha: Float = 0.45f,
    val hoverBorderAlphaBoost: Float = 0.20f,
    // Contrast-safe text & adaptive scrims
    val adaptiveBrightArtScrim: Color,
    val textOnGlass: Color,
    val subtextOnGlass: Color,
    val destructiveTint: Color = Color(0x2EEF4444),
    val destructiveBorder: Color = Color(0x66EF4444),
    val destructiveContent: Color = Color(0xFFFCA5A5)
) {
    val shapeXs: RoundedCornerShape get() = RoundedCornerShape(radiusXs)
    val shapeSm: RoundedCornerShape get() = RoundedCornerShape(radiusSm)
    val shapeMd: RoundedCornerShape get() = RoundedCornerShape(radiusMd)
    val shapeLg: RoundedCornerShape get() = RoundedCornerShape(radiusLg)
}

val DarkGlassTokens = GlassTokens(
    isDark = true,
    regularTint = Color(0x16FFFFFF),      // ~9% clean translucent glass tint (matches Library chips)
    clearTint = Color(0x0DFFFFFF),        // ~5% clear optical lens
    sheetTint = Color(0xE016161A),        // ~88% neutral dark sheet glass
    reducedTint = Color(0xEB16161A),      // ~92% opaque neutral dark surface (REDUCED tier)
    readerOverlayTint = Color(0xD6101014),// ~84% high-contrast neutral dark glass for reader overlays
    borderHighlightTopLeft = Color(0x38FFFFFF), // uniform subtle specular rim (no harsh top-white band)
    borderMid = Color(0x24FFFFFF),
    borderBottomRight = Color(0x28FFFFFF),
    innerGlowColor = Color(0x0AFFFFFF),
    sheenTopColor = Color(0x06FFFFFF),          // minimal top sheen to avoid bright-rim / dark-middle gradient
    sheenMidColor = Color.Transparent,
    adaptiveBrightArtScrim = Color(0x94000000),
    textOnGlass = Color(0xFFF8FAFC),
    subtextOnGlass = Color(0xFFCBD5E1)
)

val LightGlassTokens = GlassTokens(
    isDark = false,
    regularTint = Color(0xD9F8FAFC),      // ~85% frosted light glass
    clearTint = Color(0xB8F8FAFC),        // ~72% clear light lens
    sheetTint = Color(0xEDF8FAFC),        // ~93% light sheet
    reducedTint = Color(0xF2FFFFFF),      // ~95% opaque white surface
    readerOverlayTint = Color(0xD6101014),// Reader overlays stay high-contrast dark over artwork
    borderHighlightTopLeft = Color(0x260F172A),
    borderMid = Color(0x1F0F172A),
    borderBottomRight = Color(0x260F172A),
    innerGlowColor = Color(0x1AFFFFFF),
    sheenTopColor = Color(0x10FFFFFF),
    sheenMidColor = Color.Transparent,
    adaptiveBrightArtScrim = Color(0x52000000),
    textOnGlass = Color(0xFF0F172A),
    subtextOnGlass = Color(0xFF334155),
    destructiveTint = Color(0x1FEF4444),
    destructiveBorder = Color(0x66DC2626),
    destructiveContent = Color(0xFFB91C1C)
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }
