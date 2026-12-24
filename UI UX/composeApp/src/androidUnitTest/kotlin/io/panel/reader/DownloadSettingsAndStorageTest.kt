package io.panel.reader

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import cafe.adriel.voyager.navigator.Navigator
import core.download.AndroidDownloadStorage
import core.download.DownloadLocationPresets
import core.download.DownloadManager
import core.download.MemoryDownloadStorage
import data.repository.SqlDelightPanelRepository
import data.settings.FakeSettingsRepository
import data.settings.SettingsRepository
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import ui.screens.settings.DownloadsSettingsScreen
import ui.theme.PanelTheme
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class DownloadSettingsAndStorageTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun deleteAfterReading_removesDownloadedChapterWhenMarkedRead() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, null)
        val db = PanelDatabase(driver)
        val storage = MemoryDownloadStorage()
        val settings = FakeSettingsRepository()
        val dm = DownloadManager(downloadStorage = storage, autoRefreshStorage = false)
        val repo = SqlDelightPanelRepository(
            database = db,
            downloadManager = dm,
            downloadStorage = storage,
            settingsRepository = settings
        )

        try {
            val ch1 = "manga/read-del/ch1"
            val ch2 = "manga/read-del/ch2"
            storage.saveNovelContent(ch1, "Ch 1", "Body 1")
            storage.saveNovelContent(ch2, "Ch 2", "Body 2")

            // When deleteAfterReading is false, marking read keeps downloaded chapter
            settings.setDeleteAfterReading(false)
            repo.markChaptersRead(listOf(ch1), isRead = true)
            assertTrue(storage.isChapterDownloaded(ch1))

            // When deleteAfterReading is true, marking read deletes downloaded chapter
            settings.setDeleteAfterReading(true)
            repo.markChaptersRead(listOf(ch2), isRead = true)
            assertFalse(storage.isChapterDownloaded(ch2))
        } finally {
            repo.close()
            driver.close()
        }
    }

    @Test
    fun androidDownloadStorage_downloadLocation_switchesTargetDir_andReadsExistingChapters() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = FakeSettingsRepository()
        val storage = AndroidDownloadStorage(context, settings)

        val chInternal = "manga/loc-test/internal"
        val chCache = "manga/loc-test/cache"

        try {
            settings.setDownloadLocation(DownloadLocationPresets.INTERNAL)
            val internalPath = storage.saveNovelContent(chInternal, "Internal", "Content 1")
            assertTrue(internalPath.contains(context.filesDir.absolutePath))

            settings.setDownloadLocation(DownloadLocationPresets.CACHE)
            val cachePath = storage.saveNovelContent(chCache, "Cache", "Content 2")
            assertTrue(cachePath.contains(context.cacheDir.absolutePath))

            // Both chapters remain readable regardless of active location
            assertNotNull(storage.getDownloadedNovel(chInternal))
            assertNotNull(storage.getDownloadedNovel(chCache))
            assertTrue(storage.isChapterDownloaded(chInternal))
            assertTrue(storage.isChapterDownloaded(chCache))
        } finally {
            storage.deleteChapter(chInternal)
            storage.deleteChapter(chCache)
        }
    }

    @Test
    fun downloadsSettingsScreen_controlsEnabledAndInteractive() {
        val settings = FakeSettingsRepository()
        settings.setDownloadOnlyOnWifi(true)
        settings.setDeleteAfterReading(false)
        settings.setDownloadLocation(DownloadLocationPresets.INTERNAL)

        stopKoin()
        startKoin {
            modules(
                module {
                    single<SettingsRepository> { settings }
                }
            )
        }

        composeTestRule.setContent {
            PanelTheme {
                Navigator(DownloadsSettingsScreen())
            }
        }

        composeTestRule.onNodeWithText("Download only on Wi-Fi").assertIsDisplayed().performClick()
        assertFalse(settings.downloadOnlyOnWifi.value)

        composeTestRule.onNodeWithText("Delete after reading").assertIsDisplayed().performClick()
        assertTrue(settings.deleteAfterReading.value)

        composeTestRule.onNodeWithText("Concurrency Limit").assertIsDisplayed()
        composeTestRule.onNodeWithText("Download location").assertIsDisplayed().performClick()
        assertEquals(DownloadLocationPresets.CACHE, settings.downloadLocation.value)
    }

    @Test
    fun deleteAfterReading_triggersOnUpdateChapterProgressWhenCompletedAndNotInIncognito() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, null)
        val db = PanelDatabase(driver)
        val storage = MemoryDownloadStorage()
        val settings = FakeSettingsRepository()
        val dm = DownloadManager(downloadStorage = storage, autoRefreshStorage = false)
        val repo = SqlDelightPanelRepository(
            database = db,
            downloadManager = dm,
            downloadStorage = storage,
            settingsRepository = settings
        )

        try {
            val ch = "manga/reader-del/ch1"
            storage.savePageImage(ch, 0, byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))

            // Mid-chapter progress does not delete even when deleteAfterReading is true
            settings.setDeleteAfterReading(true)
            repo.updateChapterProgress(ch, page = 5, isRead = false)
            assertTrue(storage.isChapterDownloaded(ch))

            // Completion when deleteAfterReading is false keeps downloaded chapter
            settings.setDeleteAfterReading(false)
            repo.updateChapterProgress(ch, page = 10, isRead = true)
            assertTrue(storage.isChapterDownloaded(ch))

            // Completion in incognito mode does not delete
            settings.setDeleteAfterReading(true)
            settings.setIncognitoMode(true)
            repo.updateChapterProgress(ch, page = 10, isRead = true)
            assertTrue(storage.isChapterDownloaded(ch))

            // Completion with deleteAfterReading = true and incognitoMode = false deletes chapter
            settings.setIncognitoMode(false)
            repo.updateChapterProgress(ch, page = 10, isRead = true)
            assertFalse(storage.isChapterDownloaded(ch))

            // Re-completing an already-read chapter with deleteAfterReading = true also deletes it
            val manga = core.source.SourceManga(url = "manga/reader-del", title = "Reader Del", sourceId = 1L)
            repo.toggleFavorite(manga, isFavorite = true)
            val mangaId = db.mangaQueries.getMangaByUrl(manga.url).executeAsOne().id
            val chAlreadyRead = "manga/reader-del/ch2"
            db.chapterQueries.insertOrUpdateChapter(
                id = null,
                mangaId = mangaId,
                url = chAlreadyRead,
                name = "Ch 2",
                scanlator = null,
                read = 1L,
                bookmark = 0L,
                lastPageRead = 10L,
                chapterNumber = 2.0,
                sourceOrder = 0L,
                dateFetch = 1000L,
                dateUpload = 1000L,
                lastModifiedAt = 1000L,
                isUpdate = 0L
            )
            storage.savePageImage(chAlreadyRead, 0, byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            repo.updateChapterProgress(chAlreadyRead, page = 10, isRead = true)
            assertFalse(storage.isChapterDownloaded(chAlreadyRead))
        } finally {
            repo.close()
            driver.close()
        }
    }

    @Test
    fun androidDownloadStorage_concurrentSavePageImage_preservesAllManifestEntries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = FakeSettingsRepository()
        val storage = AndroidDownloadStorage(context, settings)
        val chapterUrl = "manga/concurrent-manifest-${System.nanoTime()}/ch1"
        val pngStub = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

        try {
            val jobs = (0 until 15).map { idx ->
                async(Dispatchers.IO) {
                    storage.savePageImage(chapterUrl, idx, pngStub)
                }
            }
            jobs.awaitAll()
            storage.markChapterComplete(chapterUrl, 15)

            val pages = storage.getDownloadedPages(chapterUrl)
            assertNotNull(pages)
            assertEquals(15, pages.size)
        } finally {
            storage.deleteChapter(chapterUrl)
        }
    }
}
