package ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextPrimaryStatic,
    primaryContainer = ElectricBlueDark,
    onPrimaryContainer = TextPrimaryStatic,
    secondary = ElectricBlueLight,
    onSecondary = TextPrimaryStatic,
    background = PanelBackgroundStatic,
    onBackground = TextPrimaryStatic,
    surface = PanelSurfaceStatic,
    onSurface = TextPrimaryStatic,
    surfaceVariant = PanelSurfaceSubtleStatic,
    onSurfaceVariant = TextSecondaryStatic,
    outline = GlassBorderStatic,
    outlineVariant = GlassBorderStrongStatic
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

    val finalScheme = baseScheme.copy(
        primary = accentColor,
        secondary = accentColor
    )
    val glassTokens = if (isDark) DarkGlassTokens else LightGlassTokens

    CompositionLocalProvider(
        LocalPanelSpacing provides PanelSpacing(),
        LocalGlassTokens provides glassTokens,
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
