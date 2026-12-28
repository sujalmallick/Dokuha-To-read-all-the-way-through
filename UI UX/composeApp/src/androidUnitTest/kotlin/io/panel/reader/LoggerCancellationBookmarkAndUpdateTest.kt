package io.panel.reader

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import core.download.DownloadManager as CoreDownloadManager
import core.download.DownloadStatus
import core.download.MemoryDownloadStorage
import core.extensions.js.JsBridge
import core.logging.AppLogger
import core.logging.PlatformLogger
import core.source.ComicSource
import core.source.MangasPage
import core.source.NovelContent
import core.source.SourceChapter
import core.source.SourceFilter
import core.source.SourceManga
import core.source.SourcePage
import data.mock.FakePanelRepository
import data.repository.SqlDelightPanelRepository
import data.settings.UpdateInterval
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ui.screens.novelreader.NovelReaderScreenContent
import ui.theme.PanelTheme
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class LoggerCancellationBookmarkAndUpdateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val dbName = "test_logger_cancel_bookmark.db"

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(dbName)
    }

    private fun createDatabase(): PanelDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, dbName)
        return PanelDatabase(driver)
    }

    private fun testComicSource(
        id: Long,
        chapters: List<SourceChapter>,
        pages: List<SourcePage> = emptyList()
    ): ComicSource = object : ComicSource {
        override val id: Long = id
        override val name: String = "TestSource"
        override val baseUrl: String = "https://example.com"
        override val lang: String = "en"
        override val isNsfw: Boolean = false
        override suspend fun getPopular(page: Int) = MangasPage(emptyList(), false)
        override suspend fun getLatestUpdates(page: Int) = MangasPage(emptyList(), false)
        override suspend fun search(query: String, page: Int, filters: List<SourceFilter>) = MangasPage(emptyList(), false)
        override suspend fun getMangaDetails(manga: SourceManga) = manga
        override suspend fun getChapterList(manga: SourceManga) = chapters
        override suspend fun getPageList(chapter: SourceChapter) = pages
    }

    @Test
    fun platformLoggerFileSystem_writesAndClearsLogFile() = runBlocking {
        AppLogger.clear()
        delay(50)

        AppLogger.i("TestLogger", "Persistent log verification")
        val logPath = AppLogger.getLogFilePath()

        var existsOnDisk = false
        repeat(20) {
            if (PlatformLogger.fileSystem.exists(logPath)) {
                existsOnDisk = true
                return@repeat
            }
            delay(25)
        }
        assertTrue(existsOnDisk, "Expected log file to be written via PlatformLogger.fileSystem")

        AppLogger.clear()
        var deletedFromDisk = false
        repeat(20) {
            if (!PlatformLogger.fileSystem.exists(logPath)) {
                deletedFromDisk = true
                return@repeat
            }
            delay(25)
        }
        assertTrue(deletedFromDisk, "Expected AppLogger.clear() to remove the on-disk log file")
    }

    @Test
    fun jsBridgeFetch_rethrowsCancellationException() = runBlocking {
        val started = CompletableDeferred<Unit>()
        var caughtCancellation = false
        var returnedFallbackResponse = false

        val mockEngine = MockEngine {
            started.complete(Unit)
            suspendCancellableCoroutine { /* suspend until cancelled */ }
        }
        val bridge = JsBridge(
            httpClient = HttpClient(mockEngine)
        )

        val job = launch {
            try {
                bridge.fetch("https://example.com/slow")
                returnedFallbackResponse = true
            } catch (e: CancellationException) {
                caughtCancellation = true
                throw e
            }
        }

        started.await()
        job.cancelAndJoin()

        assertTrue(caughtCancellation, "JsBridge.fetch must rethrow CancellationException")
        assertFalse(returnedFallbackResponse, "JsBridge.fetch must not return JsHttpResponse(status=0) on cancellation")
    }

    @Test
    fun downloadManager_rethrowsCancellationExceptionDuringPageDownload() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val storage = MemoryDownloadStorage()
        val mockEngine = MockEngine {
            started.complete(Unit)
            suspendCancellableCoroutine { /* suspend until cancelled */ }
        }
        val downloadScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val manager = CoreDownloadManager(
            downloadStorage = storage,
            httpClient = HttpClient(mockEngine),
            coroutineScope = downloadScope
        )

        val manga = SourceManga(url = "manga/cancel-test", title = "Cancel Test", isNovel = false, sourceId = 1L)
        val chapter = SourceChapter(url = "manga/cancel-test/ch-1", name = "Chapter 1", chapterNumber = 1f)
        val source = testComicSource(
            id = 1L,
            chapters = listOf(chapter),
            pages = listOf(SourcePage(index = 0, url = "https://example.com/page1.jpg", imageUrl = "https://example.com/page1.jpg"))
        )

        manager.enqueueDownload(manga, chapter, source)
        started.await()
        downloadScope.coroutineContext.job.cancelAndJoin()

        assertFalse(storage.isChapterDownloaded(chapter.url), "Cancelled download must not save placeholder bytes")
        assertTrue(
            manager.queue.value.none { it.status == DownloadStatus.ERROR || it.status == DownloadStatus.COMPLETED },
            "Cancelled download must not transition to ERROR or COMPLETED"
        )
    }

    @Test
    fun sqlDelightPanelRepository_persistsChapterBookmarksAcrossInstancesAndSync() = runBlocking {
        val db = createDatabase()
        val repo1 = SqlDelightPanelRepository(database = db)

        val manga = SourceManga(url = "manga/novel-bm", title = "Bookmark Novel", isNovel = true, sourceId = 10L)
        val ch1 = SourceChapter(url = "manga/novel-bm/ch-1", name = "Chapter 1", chapterNumber = 1f)
        val ch2 = SourceChapter(url = "manga/novel-bm/ch-2", name = "Chapter 2", chapterNumber = 2f)
        val source = testComicSource(id = 10L, chapters = listOf(ch1, ch2))

        repo1.registerSource(source)
        repo1.toggleFavorite(manga, true)
        repo1.getChapters(manga.url, source.id.toString()).first()

        assertFalse(repo1.isChapterBookmarked(ch1.url).first())

        repo1.setChapterBookmark(ch1.url, true)
        assertTrue(repo1.isChapterBookmarked(ch1.url).first())
        assertEquals(setOf(ch1.url), repo1.getBookmarkedChapterUrls(manga.url).first())

        // Verify persistence across a new repository instance and chapter re-sync
        val repo2 = SqlDelightPanelRepository(database = createDatabase())
        repo2.registerSource(source)
        repo2.getChapters(manga.url, source.id.toString()).first()

        assertTrue(repo2.isChapterBookmarked(ch1.url).first())
        assertEquals(setOf(ch1.url), repo2.getBookmarkedChapterUrls(manga.url).first())

        repo2.setChapterBookmark(ch1.url, false)
        assertFalse(repo2.isChapterBookmarked(ch1.url).first())
        assertEquals(emptySet(), repo2.getBookmarkedChapterUrls(manga.url).first())
    }

    @Test
    fun fakePanelRepository_togglesChapterBookmarks() = runBlocking {
        val fakeRepo = FakePanelRepository()
        val url = "manga/fake/ch-1"
        assertFalse(fakeRepo.isChapterBookmarked(url).first())

        fakeRepo.setChapterBookmark(url, true)
        assertTrue(fakeRepo.isChapterBookmarked(url).first())
        assertEquals(setOf(url), fakeRepo.getBookmarkedChapterUrls("manga/fake").first())

        fakeRepo.setChapterBookmark(url, false)
        assertFalse(fakeRepo.isChapterBookmarked(url).first())
    }

    @Test
    fun novelReaderScreenContent_bookmarkButtonTogglesState() {
        var isBookmarked = false
        var toggleCount = 0

        composeRule.setContent {
            PanelTheme {
                val fakeSettings = data.settings.FakeSettingsRepository()
                NovelReaderScreenContent(
                    chapterNumber = "Chapter 1",
                    chapterTitle = "Opening",
                    novelContent = NovelContent(
                        chapterUrl = "novel/1/ch-1",
                        title = "Opening",
                        htmlBody = "<p>Paragraph one.</p><p>Paragraph two.</p>",
                        plainText = "Paragraph one.\n\nParagraph two."
                    ),
                    settingsRepository = fakeSettings,
                    readerPrefsRepository = data.settings.FakeReaderPrefsRepository(fakeSettings),
                    onBack = {},
                    isBookmarked = isBookmarked,
                    onToggleBookmark = {
                        toggleCount++
                        isBookmarked = !isBookmarked
                    }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Bookmark chapter").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Bookmark chapter").performClick()

        assertEquals(1, toggleCount)
        assertTrue(isBookmarked)
    }

    @Test
    fun updateInterval_mapsToExpectedHours() {
        assertNull(UpdateInterval.MANUAL.intervalHoursOrNull())
        assertEquals(12L, UpdateInterval.EVERY_12_HOURS.intervalHoursOrNull())
        assertEquals(24L, UpdateInterval.DAILY.intervalHoursOrNull())
        assertEquals(48L, UpdateInterval.EVERY_2_DAYS.intervalHoursOrNull())
        assertEquals(168L, UpdateInterval.WEEKLY.intervalHoursOrNull())
    }
}
