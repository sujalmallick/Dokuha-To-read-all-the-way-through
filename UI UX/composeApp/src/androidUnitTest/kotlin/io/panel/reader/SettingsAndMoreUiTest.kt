package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.logging.LogEntry
import core.logging.LogLevel
import data.profile.UserProfile
import data.settings.DefaultReadingMode
import data.settings.NovelFont
import data.settings.NovelReaderTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.screens.more.MoreScreenContent
import ui.screens.settings.AppearanceSettingsScreenContent
import ui.screens.settings.GlobalReaderSettingsScreenContent
import ui.screens.settings.LogViewerScreenContent
import ui.screens.settings.SettingsScreenContent
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SettingsAndMoreUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun moreScreen_320dp_2xFont_light_debugGateAndScreenshots() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        MoreScreenContent(
                            profile = UserProfile(),
                            themeModeName = "System",
                            cacheSize = "128 MB",
                            isIncognito = false,
                            showGlassLab = false,
                            onOpenProfile = {},
                            onNavigateAppearance = {},
                            onNavigateReader = {},
                            onNavigateLibrary = {},
                            onNavigateDownloads = {},
                            onNavigateSources = {},
                            onNavigateBackup = {},
                            onNavigateStorage = {},
                            onNavigateAbout = {},
                            onTabSelected = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("More").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Liquid Glass Lab").assertDoesNotExist()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr8_more_320dp_2_0x_light.png")
    }

    @Test
    @Config(qualifiers = "w840dp-h700dp-xhdpi")
    fun settingsScreen_ipadDark_screenshots() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                SettingsScreenContent(
                    themeModeName = "Dark",
                    readingModeName = "Webtoon",
                    cacheSize = "324 MB",
                    onBack = {},
                    onNavigateAppearance = {},
                    onNavigateReader = {},
                    onNavigateLibrary = {},
                    onNavigateDownloads = {},
                    onNavigateSources = {},
                    onNavigateBackup = {},
                    onNavigateStorage = {},
                    onNavigateAbout = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr8_settings_ipad_dark.png")
    }

    @Test
    fun appearanceSettings_320dpLight_48dpAccentTargets_andScreenshots() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    AppearanceSettingsScreenContent(
                        themeMode = ThemeMode.SYSTEM,
                        accentIndex = 0,
                        reduceGlass = false,
                        reduceMotion = false,
                        onBack = {},
                        onSelectThemeMode = {},
                        onSelectAccentIndex = {},
                        onToggleReduceGlass = {},
                        onToggleReduceMotion = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Accent color 1")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr8_appearance_320dp_light.png")
    }

    @Test
    fun globalReaderSettings_320dpLight_48dpThemeTargets_roundedLineHeight_andScreenshots() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    GlobalReaderSettingsScreenContent(
                        defaultReadingMode = DefaultReadingMode.WEBTOON,
                        sidePadding = 0.05f,
                        brightness = 0.8f,
                        cropBorders = false,
                        keepScreenOn = true,
                        novelFont = NovelFont.entries.first(),
                        novelFontSize = 18f,
                        novelLineHeight = 1.499999f,
                        novelTheme = NovelReaderTheme.LIGHT,
                        onBack = {},
                        onSelectReadingMode = {},
                        onChangeSidePadding = {},
                        onChangeBrightness = {},
                        onToggleCropBorders = {},
                        onToggleKeepScreenOn = {},
                        onSelectNovelTheme = {},
                        onChangeNovelFontSize = {},
                        onChangeNovelLineHeight = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("LIGHT theme")
            .performScrollTo()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("1.5x")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr8_reader_settings_320dp_light.png")
    }

    @Test
    fun logViewerScreen_emptyExportDisabled_andDuplicateKeysLight320dp() {
        val duplicateLogs = listOf(
            LogEntry(timestamp = 1700000000000L, level = LogLevel.INFO, tag = "Sync", message = "Heartbeat"),
            LogEntry(timestamp = 1700000000000L, level = LogLevel.INFO, tag = "Sync", message = "Heartbeat"),
            LogEntry(timestamp = 1700000000005L, level = LogLevel.ERROR, tag = "Network", message = "Timeout")
        )
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    LogViewerScreenContent(
                        logs = duplicateLogs,
                        onBack = {},
                        onShareLogs = {},
                        onClearLogs = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Export Logs")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr8_log_viewer_320dp_light.png")
    }

    @Test
    fun logViewerScreen_emptyLogs_exportButtonDisabled() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                LogViewerScreenContent(
                    logs = emptyList(),
                    onBack = {},
                    onShareLogs = {},
                    onClearLogs = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Export Logs").assertIsNotEnabled()
    }
}
