package ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeContrastUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun contrastRatio(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        val hi = max(la, lb)
        val lo = min(la, lb)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test
    fun panelTheme_lightAndDark_resolveDistinctTokens() {
        var lightIsDark: Boolean? = null
        var lightBg: Color? = null
        var lightTextOnGlass: Color? = null
        var darkIsDark: Boolean? = null
        var darkBg: Color? = null
        var darkTextOnGlass: Color? = null

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.LIGHT) {
                lightIsDark = LocalGlassTokens.current.isDark
                lightBg = MaterialTheme.colorScheme.background
                lightTextOnGlass = LocalGlassTokens.current.textOnGlass
            }
            PanelTheme(themeMode = ThemeMode.DARK) {
                darkIsDark = LocalGlassTokens.current.isDark
                darkBg = MaterialTheme.colorScheme.background
                darkTextOnGlass = LocalGlassTokens.current.textOnGlass
            }
        }
        composeTestRule.waitForIdle()

        assertFalse(requireNotNull(lightIsDark))
        assertTrue(requireNotNull(darkIsDark))
        val resolvedLightBg = requireNotNull(lightBg)
        val resolvedDarkBg = requireNotNull(darkBg)
        assertTrue(resolvedLightBg.luminance() > 0.8f)
        assertTrue(resolvedDarkBg.luminance() < 0.05f)
        assertTrue(contrastRatio(requireNotNull(lightTextOnGlass), resolvedLightBg) >= 4.5f)
        assertTrue(contrastRatio(requireNotNull(darkTextOnGlass), resolvedDarkBg) >= 4.5f)
    }

    @Test
    fun glassSurface_providesContrastSafeLocalContentColor() {
        var regularLightContent: Color? = null
        var readerLightContent: Color? = null

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.LIGHT) {
                GlassSurface(style = GlassStyle.REGULAR) {
                    regularLightContent = LocalContentColor.current
                }
                GlassSurface(style = GlassStyle.READER_HIGH_CONTRAST) {
                    readerLightContent = LocalContentColor.current
                }
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(LightGlassTokens.textOnGlass, regularLightContent)
        assertEquals(TextOnDarkScrim, readerLightContent)
    }

    @Test
    fun panelAccentColors_maintainReadableOnPrimaryContrast() {
        val ratios = mutableListOf<Float>()
        composeTestRule.setContent {
            PanelAccentColors.forEach { accent ->
                PanelTheme(themeMode = ThemeMode.LIGHT, accentColor = accent) {
                    val scheme = MaterialTheme.colorScheme
                    ratios.add(contrastRatio(scheme.primary, scheme.onPrimary))
                }
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(PanelAccentColors.size, ratios.size)
        ratios.forEach { ratio ->
            assertTrue("Expected onPrimary contrast >= 3.0:1, was $ratio", ratio >= 3.0f)
        }
    }
}
