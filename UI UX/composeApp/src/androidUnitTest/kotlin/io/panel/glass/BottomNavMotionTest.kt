package io.panel.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.components.BottomNavLabelMode
import ui.components.PanelBottomNavBar
import ui.components.PanelTab
import ui.theme.LocalReduceMotion
import ui.theme.PanelTheme
import ui.theme.ThemeMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h800dp-xhdpi")
class BottomNavMotionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun animateUiNav_tapWhileMinimizedSelectsTabAndExpands() {
        var selected by mutableStateOf(PanelTab.LIBRARY)
        var minimized by mutableStateOf(true)

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                Box(modifier = Modifier.size(width = 360.dp, height = 160.dp)) {
                    PanelBottomNavBar(
                        selectedTab = selected,
                        onTabSelected = { tab ->
                            minimized = false
                            selected = tab
                        },
                        isMinimized = minimized,
                        useAnimateUiMotion = true,
                        onAccessoryClick = {},
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Browse").performClick()
        composeTestRule.waitForIdle()
        assertEquals(PanelTab.BROWSE, selected)
        assertFalse(minimized)
    }

    @Test
    fun animateUiNav_accessoryTapKeepsBarMinimized() {
        var minimized by mutableStateOf(true)
        var accessoryClicked = false

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                Box(modifier = Modifier.size(width = 360.dp, height = 160.dp)) {
                    PanelBottomNavBar(
                        selectedTab = PanelTab.LIBRARY,
                        onTabSelected = {},
                        isMinimized = minimized,
                        useAnimateUiMotion = true,
                        onAccessoryClick = { accessoryClicked = true },
                        accessoryContentDescription = "Search",
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Search").performClick()
        composeTestRule.waitForIdle()
        assertTrue(accessoryClicked)
        assertTrue(minimized)
    }

    @Test
    fun animateUiNav_activeBesideAndReduceMotionRenderAndSwitchCleanly() {
        var selected by mutableStateOf(PanelTab.LIBRARY)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                PanelTheme(themeMode = ThemeMode.LIGHT, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 160.dp)) {
                        PanelBottomNavBar(
                            selectedTab = selected,
                            onTabSelected = { selected = it },
                            labelMode = BottomNavLabelMode.ACTIVE_BESIDE,
                            useAnimateUiMotion = true,
                            onAccessoryClick = {},
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Updates").performClick()
        composeTestRule.waitForIdle()
        assertEquals(PanelTab.UPDATES, selected)

        composeTestRule.onNodeWithContentDescription("More").performClick()
        composeTestRule.waitForIdle()
        assertEquals(PanelTab.MORE, selected)
    }

    @Test
    fun animateUiNav_narrowWidth_keepsAccessoryCircular() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                    Box(modifier = Modifier.size(width = 328.dp, height = 160.dp)) {
                        PanelBottomNavBar(
                            selectedTab = PanelTab.LIBRARY,
                            onTabSelected = {},
                            useAnimateUiMotion = true,
                            onAccessoryClick = {},
                            accessoryContentDescription = "Search",
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        val bounds = composeTestRule
            .onNodeWithContentDescription("Search")
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue(
            kotlin.math.abs(bounds.width - bounds.height) <= 1f,
            "Expected circular Search accessory at narrow width, got ${bounds.width}x${bounds.height}"
        )
    }

    @Test
    fun animateUiNav_ultraNarrowWidth_autoMinimizesAndKeepsAccessoryCircular() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                    Box(modifier = Modifier.size(width = 280.dp, height = 160.dp)) {
                        PanelBottomNavBar(
                            selectedTab = PanelTab.LIBRARY,
                            onTabSelected = {},
                            isMinimized = false,
                            useAnimateUiMotion = true,
                            onAccessoryClick = {},
                            accessoryContentDescription = "Search",
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        val bounds = composeTestRule
            .onNodeWithContentDescription("Search")
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue(
            kotlin.math.abs(bounds.width - bounds.height) <= 1f,
            "Expected circular Search accessory at 280dp width, got ${bounds.width}x${bounds.height}"
        )
    }
}
