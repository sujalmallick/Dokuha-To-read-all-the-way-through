package io.panel.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import core.source.SourceManga
import data.repository.SqlDelightPanelRepository
import data.repository.escapeSqlLikeQuery
import data.settings.FakeSettingsRepository
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class Batch2ReliabilityAndSqlTest {

    private fun createInMemoryDb(): Pair<AndroidSqliteDriver, PanelDatabase> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, null)
        return driver to PanelDatabase(driver)
    }

    @Test
    fun searchMangaByTitle_escapesSqlLikeWildcards() = runBlocking {
        val (driver, db) = createInMemoryDb()
        try {
            val repo = SqlDelightPanelRepository(db, settingsRepository = FakeSettingsRepository())
            repo.toggleFavorite(SourceManga(url = "https://example.com/100-percent", title = "100% Hero", sourceId = 1L), isFavorite = true)
            repo.toggleFavorite(SourceManga(url = "https://example.com/1000", title = "1000 Hero", sourceId = 1L), isFavorite = true)
            repo.toggleFavorite(SourceManga(url = "https://example.com/re-zero", title = "Re_Zero", sourceId = 1L), isFavorite = true)
            repo.toggleFavorite(SourceManga(url = "https://example.com/rexzero", title = "ReXZero", sourceId = 1L), isFavorite = true)

            val percentMatches = db.mangaQueries
                .searchMangaByTitle(escapeSqlLikeQuery("100%"))
                .executeAsList()
            assertEquals(listOf("100% Hero"), percentMatches.map { it.title })

            val underscoreMatches = db.mangaQueries
                .searchMangaByTitle(escapeSqlLikeQuery("Re_Zero"))
                .executeAsList()
            assertEquals(listOf("Re_Zero"), underscoreMatches.map { it.title })
        } finally {
            driver.close()
        }
    }

    @Test
    fun upsertHistory_accumulatesReadingDuration() = runBlocking {
        val (driver, db) = createInMemoryDb()
        try {
            val repo = SqlDelightPanelRepository(db, settingsRepository = FakeSettingsRepository())
            repo.toggleFavorite(SourceManga(url = "https://example.com/manga", title = "Test Manga", sourceId = 1L), isFavorite = true)
            val mangaId = db.mangaQueries.getMangaByUrl("https://example.com/manga").executeAsOne().id
            db.chapterQueries.insertOrUpdateChapter(
                id = null,
                mangaId = mangaId,
                url = "https://example.com/ch1",
                name = "Chapter 1",
                scanlator = null,
                read = 0L,
                bookmark = 0L,
                lastPageRead = 0L,
                chapterNumber = 1.0,
                sourceOrder = 0L,
                dateFetch = 1000L,
                dateUpload = 1000L,
                lastModifiedAt = 1000L,
                isUpdate = 0L
            )

            repo.recordHistory("https://example.com/ch1")
            repo.recordHistory("https://example.com/ch1")

            val timeRead = db.historyQueries.getRecentHistory(limit = 10L).executeAsOne().time_read
            assertEquals(60L, timeRead)
        } finally {
            driver.close()
        }
    }
}
