package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.source.NovelContent
import core.source.SourcePage
import data.settings.FakeSettingsRepository
import data.settings.NovelReaderTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.glass.rememberPanelGlassState
import ui.screens.novelreader.NovelReaderScreenContent
import ui.screens.webtoonreader.ReaderSettingsScreenContent
import ui.screens.webtoonreader.WebtoonEndOfChapterCard
import ui.screens.webtoonreader.WebtoonReaderScreenContent
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h800dp-xhdpi")
class ReadersAndReaderSettingsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun webtoonReader_autoscrollToggle_isReachableAnd48dp() {
        val pages = (0..9).map { SourcePage(index = it, url = "p$it", imageUrl = "") }
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                val fakeSettings = FakeSettingsRepository()
                WebtoonReaderScreenContent(
                    chapterUrl = "ch-1",
                    chapterTitle = "Chapter 1",
                    pages = pages,
                    settingsRepository = fakeSettings,
                    readerPrefsRepository = data.settings.FakeReaderPrefsRepository(fakeSettings),
                    hasNextChapter = false,
                    onBack = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithContentDescription("Start Autoscroll")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithContentDescription("Stop Autoscroll").assertIsDisplayed()
    }

    @Test
    fun webtoonEndOfChapterCard_lightMode_rendersAndTriggersNext_andScreenshots() {
        var nextClicks = 0
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 420.dp)) {
                    WebtoonEndOfChapterCard(
                        chapterTitle = "Chapter 42",
                        nextChapterTitle = "Chapter 43: Eclipse",
                        hasNextChapter = true,
                        onNextChapter = { nextClicks++ },
                        glassState = rememberPanelGlassState()
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Read Next Chapter").performClick()
        assertEquals(1, nextClicks)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr5_webtoon_end_card_320dp_light.png")
    }

    @Test
    fun novelReader_lightTheme_320dp_2xFont_48dpTargets_andScreenshots() {
        val repo = FakeSettingsRepository().apply {
            setNovelTheme(NovelReaderTheme.LIGHT)
        }
        val content = NovelContent(
            chapterUrl = "novel/ch-12",
            title = "The Wind Rises",
            htmlBody = "<p>The airship glided above the sunlit clouds as the crew checked the brass compass.</p><p>Far below, the valley rivers shimmered like silver threads across the emerald plains.</p>",
            plainText = "The airship glided above the sunlit clouds as the crew checked the brass compass.\n\nFar below, the valley rivers shimmered like silver threads across the emerald plains."
        )
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        NovelReaderScreenContent(
                            chapterUrl = "novel/ch-12",
                            chapterNumber = "Chapter 12",
                            chapterTitle = "The Wind Rises",
                            novelContent = content,
                            settingsRepository = repo,
                            readerPrefsRepository = data.settings.FakeReaderPrefsRepository(repo),
                            onBack = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Previous chapter")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Next chapter")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Novel settings")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr5_novel_reader_320dp_2_0x_light.png")
    }

    @Test
    fun novelReader_emptyRetry_lightTheme_48dp_andScreenshots() {
        val repo = FakeSettingsRepository().apply {
            setNovelTheme(NovelReaderTheme.LIGHT)
        }
        var retries = 0
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    NovelReaderScreenContent(
                        chapterUrl = "novel/ch-13",
                        chapterNumber = "Chapter 13",
                        chapterTitle = "Empty Chapter",
                        novelContent = null,
                        settingsRepository = repo,
                        readerPrefsRepository = data.settings.FakeReaderPrefsRepository(repo),
                        onBack = {},
                        onRetry = { retries++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Retry")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, retries)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr5_novel_retry_light.png")
    }

    @Test
    fun readerSettingsScreen_has48dpBackButton_andScreenshots() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                val fakeSettings = FakeSettingsRepository()
                ReaderSettingsScreenContent(
                    settingsRepository = fakeSettings,
                    readerPrefsRepository = data.settings.FakeReaderPrefsRepository(fakeSettings),
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr5_reader_settings_screen_dark.png")
    }
}
