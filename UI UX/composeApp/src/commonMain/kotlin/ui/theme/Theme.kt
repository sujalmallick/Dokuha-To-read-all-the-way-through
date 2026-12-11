package ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import core.platform.BuildEnvironment
import ui.debug.DebugUiTunerState
import ui.debug.DebugUiTuning
import ui.debug.LocalDebugUiTuning
import ui.glass.GlassQualitySetting
import ui.glass.LocalGlassQualitySetting
import ui.glass.LocalPlatformGlassEnvironment
import ui.glass.LocalReduceGlass
import ui.glass.PlatformGlassEnvironment
import ui.glass.rememberPlatformGlassEnvironment

enum class ThemeMode(val displayLabel: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("White")
}

val PanelAccentColors = listOf(
    ElectricBlue,          // #007AFF
    Color(0xFFA855F7),     // Amethyst Purple
    Color(0xFFEF4444),     // Ruby Crimson
    Color(0xFF10B981),     // Emerald Green
    Color(0xFFF59E0B)      // Amber Gold
)

val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

private val DarkPanelBackground = Color(0xFF0D0D0F)
private val DarkPanelSurface = Color(0xFF16161A)
private val DarkPanelSurfaceSubtle = Color(0xFF1E1E24)
private val DarkTextPrimary = Color(0xFFFFFFFF)
private val DarkTextSecondary = Color(0xFF94A3B8)
private val DarkGlassBorder = Color(0x1FFFFFFF)
private val DarkGlassBorderStrong = Color(0x33FFFFFF)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = DarkTextPrimary,
    primaryContainer = ElectricBlueDark,
    onPrimaryContainer = DarkTextPrimary,
    secondary = ElectricBlueLight,
    onSecondary = DarkTextPrimary,
    background = DarkPanelBackground,
    onBackground = DarkTextPrimary,
    surface = DarkPanelSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkPanelSurfaceSubtle,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkGlassBorder,
    outlineVariant = DarkGlassBorderStrong
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = ElectricBlueLight,
    onSecondary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0x1F000000),
    outlineVariant = Color(0x33000000)
)

@Composable
fun PanelTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: Color = ElectricBlue,
    reduceGlass: Boolean = false,
    glassQualitySetting: GlassQualitySetting = GlassQualitySetting.AUTO,
    platformGlassEnvironment: PlatformGlassEnvironment = rememberPlatformGlassEnvironment(),
    reduceMotion: Boolean = false,
    hapticsEnabled: Boolean = true,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val effectiveMode = if (darkTheme != null) {
        if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT
    } else {
        themeMode
    }

    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (effectiveMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val baseScheme = if (isDark) DarkColorScheme else LightColorScheme

    val onAccent = if (accentColor.luminance() > 0.30f) Color(0xFF0F172A) else Color.White
    val finalScheme = baseScheme.copy(
        primary = accentColor,
        onPrimary = onAccent,
        secondary = accentColor,
        onSecondary = onAccent
    )
    val baseGlassTokens = if (isDark) DarkGlassTokens else LightGlassTokens

    val debugTuning by DebugUiTunerState.tuning.collectAsState()
    val effectiveTuning = if (BuildEnvironment.isDebug) debugTuning else DebugUiTuning()
    val glassTokens = if (BuildEnvironment.isDebug) {
        val rScale = effectiveTuning.cornerRadiusScale
        val tScale = effectiveTuning.glassTintScale
        val bScale = effectiveTuning.glassBorderScale
        baseGlassTokens.copy(
            radiusXs = baseGlassTokens.radiusXs * rScale,
            radiusSm = baseGlassTokens.radiusSm * rScale,
            radiusMd = baseGlassTokens.radiusMd * rScale,
            radiusLg = baseGlassTokens.radiusLg * rScale,
            regularTint = baseGlassTokens.regularTint.copy(
                alpha = (baseGlassTokens.regularTint.alpha * tScale).coerceIn(0f, 1f)
            ),
            clearTint = baseGlassTokens.clearTint.copy(
                alpha = (baseGlassTokens.clearTint.alpha * tScale).coerceIn(0f, 1f)
            ),
            borderHighlightTopLeft = baseGlassTokens.borderHighlightTopLeft.copy(
                alpha = (baseGlassTokens.borderHighlightTopLeft.alpha * bScale).coerceIn(0f, 1f)
            ),
            borderMid = baseGlassTokens.borderMid.copy(
                alpha = (baseGlassTokens.borderMid.alpha * bScale).coerceIn(0f, 1f)
            ),
            borderBottomRight = baseGlassTokens.borderBottomRight.copy(
                alpha = (baseGlassTokens.borderBottomRight.alpha * bScale).coerceIn(0f, 1f)
            )
        )
    } else {
        baseGlassTokens
    }

    val s = effectiveTuning.spacingScale
    val panelSpacing = if (BuildEnvironment.isDebug && s != 1.0f) {
        PanelSpacing(
            extraSmall = PanelSpacing().extraSmall * s,
            small = PanelSpacing().small * s,
            medium = PanelSpacing().medium * s,
            default = PanelSpacing().default * s,
            large = PanelSpacing().large * s,
            extraLarge = PanelSpacing().extraLarge * s,
            huge = PanelSpacing().huge * s,
            extraHuge = PanelSpacing().extraHuge * s
        )
    } else {
        PanelSpacing()
    }

    CompositionLocalProvider(
        LocalPanelSpacing provides panelSpacing,
        LocalGlassTokens provides glassTokens,
        LocalDebugUiTuning provides effectiveTuning,
        LocalReduceGlass provides reduceGlass,
        LocalGlassQualitySetting provides glassQualitySetting,
        LocalPlatformGlassEnvironment provides platformGlassEnvironment,
        LocalReduceMotion provides reduceMotion,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalIndication provides ripple(color = finalScheme.primary.copy(alpha = 0.16f))
    ) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = PanelTypography,
            shapes = PanelShapes,
            content = content
        )
    }
}
