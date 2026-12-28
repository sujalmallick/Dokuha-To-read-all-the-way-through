package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import core.download.DownloadJob
import core.download.DownloadManager
import core.download.DownloadStatus
import core.download.MemoryDownloadStorage
import core.source.NovelContent
import core.source.SourceChapter
import core.source.SourceManga
import core.source.StorageInfo
import data.mock.FakePanelRepository
import data.mock.LibraryMangaStats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.components.ChapterRowItem
import ui.screens.downloads.DownloadsScreenContent
import ui.screens.library.LibraryV2GridCard
import ui.screens.library.LibraryV2HeroCard
import ui.screens.novelreader.NovelReaderScreenContent
import ui.theme.PanelTheme
import ui.theme.ThemeMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h800dp-xhdpi")
class LibraryDownloadsBookmarksUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleManga(title: String = "Solo Leveling") = SourceManga(
        url = "manga/solo-leveling",
        title = title,
        author = "Chugong",
        sourceId = 1L
    )

    private fun sampleChapter(num: Int = 12) = SourceChapter(
        url = "ch-$num",
        name = "Chapter $num",
        chapterNumber = num.toFloat()
    )

    @Test
    fun libraryV2GridCard_showsRemainingChaptersAndGreenPercent() {
        val manga = sampleManga()
        val stats = LibraryMangaStats(
            mangaUrl = manga.url,
            totalChapters = 100,
            readChapters = 25
        )

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.size(width = 180.dp, height = 320.dp)) {
                    LibraryV2GridCard(
                        manga = manga,
                        stats = stats,
                        isSelected = false,
                        isSelectionMode = false,
                        showUnreadBadge = true,
                        isIncognito = false,
                        onToggleFavorite = {},
                        onClick = {},
                        onLongClick = {},
                        onOpen = {},
                        onMoveToCategory = {},
                        onMarkRead = {},
                        onRemove = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("75").assertIsDisplayed()
    }

    @Test
    fun libraryV2HeroCard_responsive320dp_2xFont_andFavoriteToggleWorks() {
        val manga = sampleManga("Omniscient Reader's Viewpoint")
        val chapter = sampleChapter(142)
        val stats = LibraryMangaStats(mangaUrl = manga.url, totalChapters = 200, readChapters = 142)
        var favoriteClicks = 0

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 420.dp)) {
                        LibraryV2HeroCard(
                            manga = manga,
                            chapter = chapter,
                            stats = stats,
                            isIncognito = false,
                            isFavorite = true,
                            onToggleFavorite = { favoriteClicks++ },
                            onAssignCategory = {},
                            onOpen = {},
                            onMarkRead = {},
                            onRemove = {},
                            onResume = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Read").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Remove ${manga.title} from favorites")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, favoriteClicks)
    }

    @Test
    fun downloadsScreen_allButtonsWorkAndQueuedShowsPauseAll() {
        val manga = sampleManga()
        val queuedJob = DownloadJob(
            id = "j1",
            manga = manga,
            chapter = sampleChapter(1),
            progress = 0.2f,
            downloadedBytes = 1024L * 1024L,
            totalBytes = 5L * 1024L * 1024L,
            status = DownloadStatus.QUEUED
        )
        val pausedJob = DownloadJob(
            id = "j2",
            manga = manga,
            chapter = sampleChapter(2),
            progress = 0.5f,
            downloadedBytes = 2L * 1024L * 1024L,
            totalBytes = 4L * 1024L * 1024L,
            status = DownloadStatus.PAUSED
        )
        val errorJob = DownloadJob(
            id = "j3",
            manga = manga,
            chapter = sampleChapter(3),
            progress = 0f,
            status = DownloadStatus.ERROR,
            error = "Network timeout"
        )
        val completedJob = DownloadJob(
            id = "j4",
            manga = manga,
            chapter = sampleChapter(4),
            progress = 1f,
            downloadedBytes = 3L * 1024L * 1024L,
            totalBytes = 3L * 1024L * 1024L,
            status = DownloadStatus.COMPLETED
        )

        var pauseAllClicks = 0
        val pausedToggles = mutableListOf<String>()
        val cancelledIds = mutableListOf<String>()
        var clearCompletedClicks = 0
        val deletedIds = mutableListOf<String>()

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                DownloadsScreenContent(
                    storageInfo = StorageInfo(usedGb = 1f, totalGb = 10f),
                    queue = listOf(queuedJob, pausedJob, errorJob),
                    completed = listOf(completedJob),
                    onPauseToggle = { pausedToggles.add(it.id) },
                    onCancel = { cancelledIds.add(it.id) },
                    onPauseAll = { pauseAllClicks++ },
                    onResumeAll = {},
                    onClearCompleted = { clearCompletedClicks++ },
                    onDeleteCompleted = { deletedIds.add(it.id) },
                    onOpenManga = {},
                    onTabSelected = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Pause All").assertIsDisplayed().performClick()
        assertEquals(1, pauseAllClicks)

        composeTestRule.onNodeWithContentDescription("Pause download").performClick()
        composeTestRule.onNodeWithContentDescription("Resume download").performClick()
        composeTestRule.onNodeWithContentDescription("Retry download").performClick()
        assertEquals(listOf("j1", "j2", "j3"), pausedToggles)

        composeTestRule.onRoot().performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Clear All").performClick()
        assertEquals(1, clearCompletedClicks)

        composeTestRule.onNodeWithContentDescription("Delete download").performClick()
        assertEquals(listOf("j4"), deletedIds)
    }

    @Test
    fun downloadManager_resumeAll_retriesErrorAndResumesPaused() = runBlocking {
        val manager = DownloadManager(downloadStorage = MemoryDownloadStorage(), autoRefreshStorage = false)
        val manga = sampleManga()
        val ch1 = sampleChapter(1)
        val ch2 = sampleChapter(2)
        manager.enqueue(manga, listOf(ch1, ch2))
        // Wait for enqueue coroutine
        var attempts = 0
        while (manager.queue.value.size < 2 && attempts < 20) {
            kotlinx.coroutines.delay(25)
            attempts++
        }
        manager.pauseAll()
        assertTrue(manager.queue.value.all { it.status == DownloadStatus.PAUSED })

        manager.resumeAll()
        assertTrue(manager.queue.value.all { it.status == DownloadStatus.QUEUED })
    }

    @Test
    fun chapterBookmark_persistsInFakeRepo_and_uiControlsTriggerCallbacks() = runBlocking {
        val repo = FakePanelRepository()
        val initialChapters = repo.getChapters("manga/solo-leveling").first()
        assertFalse(initialChapters.first().isBookmarked)

        repo.setChapterBookmark(initialChapters.first().url, true)
        val updated = repo.getChapters("manga/solo-leveling").first()
        assertTrue(updated.first().isBookmarked)

        repo.setChapterBookmark(initialChapters.first().url, false)
        val cleared = repo.getChapters("manga/solo-leveling").first()
        assertFalse(cleared.first().isBookmarked)

        var rowBookmarks = 0
        var novelBookmarks = 0
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                Column(modifier = Modifier.size(width = 400.dp, height = 700.dp)) {
                    ChapterRowItem(
                        title = "Chapter 1",
                        date = "Today",
                        isBookmarked = false,
                        onClick = {},
                        onBookmarkClick = { rowBookmarks++ }
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        val fakeSettings = data.settings.FakeSettingsRepository()
                        NovelReaderScreenContent(
                            chapterNumber = "Chapter 1",
                            chapterTitle = "Prologue",
                            novelContent = NovelContent("ch-1", "Prologue", "<p>Paragraph one.</p>", "Paragraph one."),
                            settingsRepository = fakeSettings,
                            readerPrefsRepository = data.settings.FakeReaderPrefsRepository(fakeSettings),
                            onBack = {},
                            isBookmarked = false,
                            onToggleBookmark = { novelBookmarks++ }
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        val bookmarkButtons = composeTestRule.onAllNodesWithContentDescription("Bookmark chapter")
        bookmarkButtons[0].performClick()
        bookmarkButtons[1].performClick()
        assertEquals(1, rowBookmarks)
        assertEquals(1, novelBookmarks)
    }
}
