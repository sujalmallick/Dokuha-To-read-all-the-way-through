package io.panel.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import core.source.SourceManga
import data.repository.SqlDelightPanelRepository
import data.settings.FakeSettingsRepository
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class ReadingProgressAndResumeSqlDelightTest {

    private fun insertChapter(
        db: PanelDatabase,
        mangaId: Long,
        url: String,
        name: String,
        chapterNumber: Double,
        sourceOrder: Long,
        read: Long = 0L,
        lastPageRead: Long = 0L
    ) {
        db.chapterQueries.insertOrUpdateChapter(
            id = null,
            mangaId = mangaId,
            url = url,
            name = name,
            scanlator = null,
            read = read,
            bookmark = 0L,
            lastPageRead = lastPageRead,
            chapterNumber = chapterNumber,
            sourceOrder = sourceOrder,
            dateFetch = 1000L,
            dateUpload = 1000L,
            lastModifiedAt = 1000L,
            isUpdate = 0L
        )
    }

    @Test
    fun progressAndResume_advancesToNextUnreadDecimalChapter_andDeduplicatesHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "progress_resume_${System.nanoTime()}.db")
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)

        try {
            val db = PanelDatabase(driver)
            val settings = FakeSettingsRepository()
            val repo = SqlDelightPanelRepository(db, settingsRepository = settings)

            val mangaA = SourceManga(url = "manga/a", title = "Series A", sourceId = 1L)
            val mangaB = SourceManga(url = "manga/b", title = "Series B", sourceId = 1L)
            repo.toggleFavorite(mangaA, isFavorite = true)
            repo.toggleFavorite(mangaB, isFavorite = true)

            val idA = db.mangaQueries.getMangaByUrl(mangaA.url).executeAsOne().id
            val idB = db.mangaQueries.getMangaByUrl(mangaB.url).executeAsOne().id

            insertChapter(db, idA, "manga/a/ch-1", "Ch 1", 1.0, 2L)
            insertChapter(db, idA, "manga/a/ch-1.5", "Ch 1.5", 1.5, 1L)
            insertChapter(db, idA, "manga/a/ch-2", "Ch 2", 2.0, 0L)
            insertChapter(db, idB, "manga/b/ch-1", "B Ch 1", 1.0, 0L)

            // Read B first, then A partially on page 7 -> A appears first with page 7
            repo.updateChapterProgress("manga/b/ch-1", page = 3, isRead = false)
            Thread.sleep(5)
            repo.updateChapterProgress("manga/a/ch-1", page = 7, isRead = false)

            assertEquals(7, repo.getSavedChapterPage("manga/a/ch-1"))
            val recent1 = repo.getRecentlyReadManga(limit = 10L).first()
            assertEquals(listOf("manga/a", "manga/b"), recent1.map { it.manga.url })
            assertEquals("manga/a/ch-1", recent1.first().chapter.url)
            assertEquals(7, recent1.first().lastPageRead)

            val continue1 = repo.getContinueReading().first()
            assertNotNull(continue1)
            assertEquals("manga/a", continue1.first.url)
            assertEquals("manga/a/ch-1", continue1.second.url)

            // Finish A ch-1 -> ch-1.5 (next unread decimal chapter) surfaces automatically
            repo.updateChapterProgress("manga/a/ch-1", page = 20, isRead = true)
            assertEquals(1L, db.chapterQueries.getChapterByUrl("manga/a/ch-1").executeAsOne().read)

            val continue2 = repo.getContinueReading().first()
            assertNotNull(continue2)
            assertEquals("manga/a/ch-1.5", continue2.second.url)

            // Reopening/scrolling back on already-read ch-1 must NOT flip read back to 0 or steal recency from B
            Thread.sleep(5)
            repo.updateChapterProgress("manga/b/ch-1", page = 4, isRead = false)
            Thread.sleep(5)
            repo.updateChapterProgress("manga/a/ch-1", page = 2, isRead = false)
            assertEquals(1L, db.chapterQueries.getChapterByUrl("manga/a/ch-1").executeAsOne().read)
            val recentAfterDedupe = repo.getRecentlyReadManga(limit = 10L).first()
            assertEquals("manga/b", recentAfterDedupe.first().manga.url)

            // Finish all remaining chapters of B -> B is excluded from Continue Reading Hero (getContinueReading)
            repo.updateChapterProgress("manga/b/ch-1", page = 12, isRead = true)
            val continueAfterFinishB = repo.getContinueReading().first()
            assertNotNull(continueAfterFinishB)
            assertEquals("manga/a", continueAfterFinishB.first.url)

            // Remove A from library -> excluded immediately from both Continue Reading and Recently Read
            repo.toggleFavorite(mangaA, isFavorite = false)
            assertNull(repo.getContinueReading().first())
            val recentWithoutA = repo.getRecentlyReadManga(limit = 10L).first()
            assertEquals(listOf("manga/b"), recentWithoutA.map { it.manga.url })

            // Finish A's remaining chapters and remove B too -> both empty
            repo.toggleFavorite(mangaB, isFavorite = false)
            assertTrue(repo.getRecentlyReadManga(limit = 10L).first().isEmpty())
            assertNull(repo.getContinueReading().first())
        } finally {
            driver.close()
            dbFile.delete()
        }
    }

    @Test
    fun incognitoMode_blocksImplicitProgressAndHistory_butAllowsExplicitMarkRead() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "incognito_progress_${System.nanoTime()}.db")
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)

        try {
            val db = PanelDatabase(driver)
            val settings = FakeSettingsRepository().apply { setIncognitoMode(true) }
            val repo = SqlDelightPanelRepository(db, settingsRepository = settings)

            val manga = SourceManga(url = "manga/incognito", title = "Incognito Series", sourceId = 1L)
            repo.toggleFavorite(manga, isFavorite = true)
            val mangaId = db.mangaQueries.getMangaByUrl(manga.url).executeAsOne().id
            insertChapter(db, mangaId, "manga/incognito/ch-1", "Ch 1", 1.0, 0L)

            // Implicit progress & history leave zero trace
            repo.recordHistory("manga/incognito/ch-1")
            repo.updateChapterProgress("manga/incognito/ch-1", page = 10, isRead = true)

            val afterImplicit = db.chapterQueries.getChapterByUrl("manga/incognito/ch-1").executeAsOne()
            assertEquals(0L, afterImplicit.read)
            assertEquals(0L, afterImplicit.last_page_read)
            assertTrue(repo.getRecentlyReadManga(10L).first().isEmpty())
            assertNull(repo.getContinueReading().first())

            // Explicit markChaptersRead still works in incognito
            repo.markChaptersRead(listOf("manga/incognito/ch-1"), isRead = true)
            val afterExplicit = db.chapterQueries.getChapterByUrl("manga/incognito/ch-1").executeAsOne()
            assertEquals(1L, afterExplicit.read)
        } finally {
            driver.close()
            dbFile.delete()
        }
    }

    @Test
    fun refreshingMangaAndChapters_doesNotCascadeDeleteHistoryOrContinueReading() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "cascade_guard_${System.nanoTime()}.db")
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)

        try {
            val db = PanelDatabase(driver)
            val repo = SqlDelightPanelRepository(db, settingsRepository = FakeSettingsRepository())
            val manga = SourceManga(url = "manga/cascade", title = "Cascade Guard", sourceId = 1L)
            repo.toggleFavorite(manga, isFavorite = true)

            val mangaId = db.mangaQueries.getMangaByUrl(manga.url).executeAsOne().id
            insertChapter(db, mangaId, "manga/cascade/ch-1", "Ch 1", 1.0, 1L)
            repo.updateChapterProgress("manga/cascade/ch-1", page = 6, isRead = false)

            assertNotNull(repo.getContinueReading().first())
            assertEquals(1, repo.getRecentlyReadManga(10L).first().size)

            // Simulate TitleDetails / Library refresh updating manga & chapter rows
            repo.toggleFavorite(manga.copy(title = "Cascade Guard Updated"), isFavorite = true)
            insertChapter(db, mangaId, "manga/cascade/ch-1", "Ch 1", 1.0, 1L, read = 0L, lastPageRead = 6L)

            val continueAfterRefresh = repo.getContinueReading().first()
            assertNotNull(continueAfterRefresh, "Refreshing manga/chapter must not cascade-delete history")
            assertEquals("manga/cascade/ch-1", continueAfterRefresh.second.url)
            assertEquals(1, repo.getRecentlyReadManga(10L).first().size)
        } finally {
            driver.close()
            dbFile.delete()
        }
    }
}
