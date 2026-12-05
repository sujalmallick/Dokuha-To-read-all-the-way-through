package io.panel.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import core.source.SourceChapter
import core.source.SourceManga
import data.backup.BackupEngine
import data.repository.SqlDelightPanelRepository
import data.settings.FakeSettingsRepository
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class BackupRestoreSqlDelightTest {

    @Test
    fun backupRoundTrip_preservesReadBookmarksHistory_onFreshInstallAndIncognito() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val srcDbFile = File(context.cacheDir, "backup_src_${System.nanoTime()}.db")
        val dstDbFile = File(context.cacheDir, "backup_dst_${System.nanoTime()}.db")
        val srcDriver = AndroidSqliteDriver(PanelDatabase.Schema, context, srcDbFile.name)
        val dstDriver = AndroidSqliteDriver(PanelDatabase.Schema, context, dstDbFile.name)

        try {
            val srcDb = PanelDatabase(srcDriver)
            val srcRepo = SqlDelightPanelRepository(srcDb)
            val manga = SourceManga(url = "manga/dokuha-1", title = "Dokuha Test", sourceId = 1L)
            srcRepo.toggleFavorite(manga, isFavorite = true)

            val mangaId = srcDb.mangaQueries.getMangaByUrl(manga.url).executeAsOne().id
            srcDb.chapterQueries.insertOrUpdateChapter(
                id = null,
                mangaId = mangaId,
                url = "manga/dokuha-1/ch-1",
                name = "Chapter 1",
                scanlator = null,
                read = 1L,
                bookmark = 1L,
                lastPageRead = 14L,
                chapterNumber = 1.0,
                sourceOrder = 0L,
                dateFetch = 1000L,
                dateUpload = 1000L,
                lastModifiedAt = 1000L,
                isUpdate = 0L
            )
            srcRepo.recordHistory("manga/dokuha-1/ch-1")

            val exportedJson = BackupEngine.exportJson(srcRepo, nowMs = 2000L)
            assertTrue(exportedJson.contains("\"schema_version\":4"))

            // Restore into a brand-new empty DB while incognitoMode is ON
            val dstDb = PanelDatabase(dstDriver)
            val incognitoSettings = FakeSettingsRepository().apply { setIncognitoMode(true) }
            val dstRepo = SqlDelightPanelRepository(dstDb, settingsRepository = incognitoSettings)

            val restoredCount = BackupEngine.importJson(exportedJson, dstRepo)
            assertEquals(1, restoredCount)

            val restoredChapter = dstDb.chapterQueries.getChapterByUrl("manga/dokuha-1/ch-1").executeAsOneOrNull()
            assertTrue(restoredChapter != null)
            assertEquals(1L, restoredChapter.read)
            assertEquals(1L, restoredChapter.bookmark)
            assertEquals(14L, restoredChapter.last_page_read)

            val restoredHistory = dstRepo.getRecentlyReadManga(10L).first()
            assertEquals(1, restoredHistory.size)
            assertEquals("manga/dokuha-1/ch-1", restoredHistory.first().chapter.url)
        } finally {
            srcDriver.close()
            dstDriver.close()
            srcDbFile.delete()
            dstDbFile.delete()
        }
    }

    @Test
    fun v3BackupImport_doesNotOverwriteExistingReadFlag_andCreatesHistoryOnFreshDb() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "backup_v3_${System.nanoTime()}.db")
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)

        try {
            val db = PanelDatabase(driver)
            val repo = SqlDelightPanelRepository(db)
            val manga = SourceManga(url = "manga/v3-test", title = "V3 Manga", sourceId = 1L)
            repo.toggleFavorite(manga, isFavorite = true)
            val mangaId = db.mangaQueries.getMangaByUrl(manga.url).executeAsOne().id
            db.chapterQueries.insertOrUpdateChapter(
                id = null,
                mangaId = mangaId,
                url = "manga/v3-test/ch-5",
                name = "Chapter 5",
                scanlator = null,
                read = 1L,
                bookmark = 0L,
                lastPageRead = 5L,
                chapterNumber = 5.0,
                sourceOrder = 0L,
                dateFetch = 1000L,
                dateUpload = 1000L,
                lastModifiedAt = 1000L,
                isUpdate = 0L
            )

            val v3Json = """
                {
                  "schema_version": 3,
                  "created_at": 1700000000,
                  "library": [
                    {"url": "manga/v3-test", "title": "V3 Manga", "source_id": 1}
                  ],
                  "history": [
                    {"mangaUrl": "manga/v3-test", "chapterUrl": "manga/v3-test/ch-5", "chapterName": "Chapter 5", "readAt": 5000, "lastPageRead": 9},
                    {"mangaUrl": "manga/v3-test", "chapterUrl": "manga/v3-test/ch-6", "chapterName": "Chapter 6", "readAt": 6000, "lastPageRead": 3}
                  ]
                }
            """.trimIndent()

            val count = BackupEngine.importJson(v3Json, repo)
            assertEquals(1, count)

            val ch5 = db.chapterQueries.getChapterByUrl("manga/v3-test/ch-5").executeAsOne()
            assertEquals(1L, ch5.read, "Existing read=1 must not be overwritten to 0 by v3 history restore")
            assertEquals(9L, ch5.last_page_read)

            val ch6 = db.chapterQueries.getChapterByUrl("manga/v3-test/ch-6").executeAsOneOrNull()
            assertTrue(ch6 != null, "Fresh chapter stub should be created from v3 history")
            assertEquals(3L, ch6.last_page_read)
        } finally {
            driver.close()
            dbFile.delete()
        }
    }
}
