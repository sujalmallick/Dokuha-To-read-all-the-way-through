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
import core.download.DownloadJob
import core.download.DownloadStatus
import core.source.SourceChapter
import core.source.SourceManga
import core.source.StorageInfo
import data.mock.HistoryGroup
import data.mock.HistoryItem
import data.mock.MockUpdateGroup
import data.mock.MockUpdateItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.screens.downloads.DownloadsScreenContent
import ui.screens.updates.UpdatesScreenContent
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h800dp-xhdpi")
class Pr6UpdatesAndDownloadsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleManga(id: Int = 1) = SourceManga(
        url = "manga/series-$id",
        title = "Floating Citadel $id",
        thumbnailUrl = null,
        sourceId = 1L
    )

    private fun sampleChapter(num: Int) = SourceChapter(
        url = "ch-$num",
        name = "Chapter $num",
        chapterNumber = num.toFloat()
    )

    @Test
    fun updatesScreen_320dp_2xFont_light_48dpTargets_andScreenshots() {
        val manga1 = sampleManga(1)
        val manga2 = sampleManga(2)
        val groups = listOf(
            MockUpdateGroup(
                title = "Today",
                items = listOf(
                    MockUpdateItem(manga = manga1, chapter = sampleChapter(12)),
                    MockUpdateItem(manga = manga1, chapter = sampleChapter(11)),
                    MockUpdateItem(manga = manga2, chapter = sampleChapter(5))
                )
            )
        )

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        UpdatesScreenContent(
                            updateGroups = groups,
                            onDownloadUpdate = { _, _ -> },
                            onOpenManga = {},
                            onResumeChapter = { _, _ -> },
                            onTabSelected = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Refresh updates")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        // Expand multi-chapter card and verify 48dp action icon targets
        composeTestRule.onNodeWithText("Floating Citadel 1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Download Chapter 12")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Read Chapter 12")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr6_updates_320dp_2_0x_light.png")
    }

    @Test
    fun updatesScreen_history_320dp_2xFont_light_screenshots() {
        val manga1 = sampleManga(1)
        val historyGroups = listOf(
            HistoryGroup(
                title = "Today",
                items = listOf(
                    HistoryItem(
                        id = 10L,
                        manga = manga1,
                        chapter = sampleChapter(12),
                        readAt = 1700000000000L,
                        lastPageRead = 8
                    )
                )
            )
        )

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        UpdatesScreenContent(
                            updateGroups = emptyList(),
                            historyGroups = historyGroups,
                            onOpenManga = {},
                            onResumeChapter = { _, _ -> },
                            onTabSelected = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("History").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear").assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr6_history_320dp_2_0x_light.png")
    }

    @Test
    fun downloadsScreen_errorRetry_backButton_48dp_andLightScreenshots() {
        val manga = sampleManga(1)
        val errorJob = DownloadJob(
            id = "err-1",
            manga = manga,
            chapter = sampleChapter(14),
            progress = 0.35f,
            downloadedBytes = 8 * 1024 * 1024L,
            totalBytes = 24 * 1024 * 1024L,
            status = DownloadStatus.ERROR,
            error = "Timeout"
        )
        val completedJob = DownloadJob(
            id = "done-1",
            manga = manga,
            chapter = sampleChapter(13),
            progress = 1f,
            downloadedBytes = 24 * 1024 * 1024L,
            totalBytes = 24 * 1024 * 1024L,
            status = DownloadStatus.COMPLETED
        )
        var retriedId: String? = null
        var backClicks = 0

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    DownloadsScreenContent(
                        storageInfo = StorageInfo(
                            totalGb = 64f,
                            usedGb = 12.5f,
                            mangaMb = 2048f,
                            manhwaMb = 512f,
                            novelsMb = 128f,
                            othersMb = 64f
                        ),
                        queue = listOf(errorJob),
                        completed = listOf(completedJob),
                        onPauseToggle = { retriedId = it.id },
                        onBack = { backClicks++ },
                        onOpenManga = {},
                        onTabSelected = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, backClicks)

        composeTestRule.onNodeWithContentDescription("Retry download")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("err-1", retriedId)

        composeTestRule.onNodeWithContentDescription("Cancel download")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Delete download")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr6_downloads_320dp_light.png")
    }

    @Test
    @Config(qualifiers = "w840dp-h700dp-xhdpi")
    fun downloadsScreen_ipadDark_screenshots() {
        val manga = sampleManga(2)
        val activeJob = DownloadJob(
            id = "dl-1",
            manga = manga,
            chapter = sampleChapter(7),
            progress = 0.6f,
            downloadedBytes = 14 * 1024 * 1024L,
            totalBytes = 24 * 1024 * 1024L,
            speedBytesPerSec = 2 * 1024 * 1024L,
            etaSeconds = 5,
            status = DownloadStatus.DOWNLOADING
        )
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                DownloadsScreenContent(
                    storageInfo = StorageInfo(
                        totalGb = 64f,
                        usedGb = 12.5f,
                        mangaMb = 2048f,
                        manhwaMb = 512f,
                        novelsMb = 128f,
                        othersMb = 64f
                    ),
                    queue = listOf(activeJob),
                    completed = emptyList(),
                    onOpenManga = {},
                    onTabSelected = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Downloads").assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr6_downloads_ipad_dark.png")
    }
}
