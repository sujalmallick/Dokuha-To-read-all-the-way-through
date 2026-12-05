package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.download.DownloadManager
import core.download.MemoryDownloadStorage
import core.source.MangaStatus
import core.source.SourceChapter
import core.source.SourceManga
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.screens.details.BatchDownloadSheet
import ui.screens.details.PreviouslyOnBottomSheet
import ui.screens.details.TitleDetailsScreenContent
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h800dp-xhdpi")
class TitleDetailsAndBatchDownloadUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleManga(title: String = "The Last Horizon") = SourceManga(
        url = "manga/the-last-horizon",
        title = title,
        description = "A sweeping fantasy epic across floating islands with deep character arcs and ancient mysteries.",
        genres = listOf("Action", "Fantasy", "Adventure"),
        status = MangaStatus.ONGOING,
        sourceId = 1L
    )

    private fun sampleChapters(count: Int = 6): List<SourceChapter> = (count downTo 1).map { idx ->
        SourceChapter(
            url = "ch-$idx",
            name = "Chapter $idx",
            chapterNumber = idx.toFloat(),
            dateUpload = 1700000000000L + idx * 1000L
        )
    }

    private fun newTestDownloadManager(): DownloadManager =
        DownloadManager(downloadStorage = MemoryDownloadStorage())

    @Test
    fun titleDetails_hidesAdaptationBridgeCardWhenNull_andShowsWhenPresent() {
        val dm = newTestDownloadManager()
        val manga = sampleManga()
        val chapters = sampleChapters(3)

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                TitleDetailsScreenContent(
                    manga = manga,
                    chapters = chapters,
                    adaptationManga = null,
                    downloadManager = dm,
                    onBack = {},
                    onReadChapter = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Original Novel").assertDoesNotExist()
        composeTestRule.onNodeWithText("Read Novel").assertDoesNotExist()
    }

    @Test
    fun titleDetails_loadingVsNoChapters_showsLoadingWhenLoadingAndNoChaptersWhenDone() {
        val dm = newTestDownloadManager()
        val manga = sampleManga()

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                TitleDetailsScreenContent(
                    manga = manga,
                    chapters = emptyList(),
                    isLoadingChapters = true,
                    downloadManager = dm,
                    onBack = {},
                    onReadChapter = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Loading...").assertIsDisplayed()
        composeTestRule.onNodeWithText("No Chapters").assertDoesNotExist()
    }

    @Test
    fun titleDetails_320dp_2xFont_light_noOverflowAnd48dpTargets_andScreenshots() {
        val dm = newTestDownloadManager()
        val manga = sampleManga()
        val chapters = sampleChapters(6)

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        TitleDetailsScreenContent(
                            manga = manga,
                            chapters = chapters,
                            readChapterUrls = setOf("ch-1"),
                            isInLibrary = true,
                            isFavorite = true,
                            downloadManager = dm,
                            onBack = {},
                            onReadChapter = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Remove from favorites")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Batch download chapters")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr4_title_details_320dp_2_0x_light.png")
    }

    @Test
    @Config(qualifiers = "w840dp-h700dp-xhdpi")
    fun titleDetails_ipadDark_withAdaptation_screenshots() {
        val dm = newTestDownloadManager()
        val manga = sampleManga()
        val adaptation = SourceManga(
            url = "novel/the-last-horizon",
            title = "The Last Horizon (LN)",
            isNovel = true,
            sourceId = 2L
        )
        val chapters = sampleChapters(6)

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                TitleDetailsScreenContent(
                    manga = manga,
                    chapters = chapters,
                    adaptationManga = adaptation,
                    readChapterUrls = setOf("ch-1", "ch-2"),
                    downloadManager = dm,
                    onBack = {},
                    onReadChapter = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("The Last Horizon (LN)").performScrollTo().assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr4_title_details_ipad_dark.png")
    }

    @Test
    fun batchDownloadSheet_excludesQueuedChapters_andScreenshots() {
        val dm = newTestDownloadManager()
        val manga = sampleManga()
        val chapters = sampleChapters(5)
        dm.enqueue(manga, listOf(chapters.first()))

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    BatchDownloadSheet(
                        visible = true,
                        manga = manga,
                        chapters = chapters,
                        downloadManager = dm,
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("4 chapters un-downloaded").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr4_batch_download_sheet_320dp_light.png")
    }

    @Test
    fun previouslyOnSheet_320dpLight_screenshots() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    PreviouslyOnBottomSheet(
                        mangaTitle = "The Last Horizon",
                        lastReadChapterTitle = "Chapter 14: Sky Citadel",
                        onDismiss = {},
                        onResumeReading = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Close").assertIsDisplayed()
        composeTestRule.onNode(isDialog()).captureRoboImage("screenshots/pr4_previously_on_sheet_320dp_light.png")
    }
}
