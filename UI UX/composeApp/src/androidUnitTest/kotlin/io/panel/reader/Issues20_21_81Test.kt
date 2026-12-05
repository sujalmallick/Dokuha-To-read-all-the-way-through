package io.panel.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import core.extensions.ExtensionManager
import core.source.ComicSource
import core.source.MangasPage
import core.source.SourceChapter
import core.source.SourceFilter
import core.source.SourceManga
import core.source.SourcePage
import core.storage.InMemoryKeyValueStorage
import data.extension.DefaultExtensionRepository
import data.extension.ExtensionItem
import data.extension.ExtensionStatus
import data.library.DefaultCategories
import data.library.SqlDelightCategoryRepository
import data.repository.SqlDelightPanelRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class Issues20_21_81Test {

    @Test
    fun sqlDelightCategoryRepository_crudPersistsAcrossReinstantiation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "test_categories_${System.nanoTime()}.db")
        try {
            val driver1 = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)
            val db1 = PanelDatabase(driver1)
            val repo1 = SqlDelightCategoryRepository(db1)

            // Zero hardcoded manga slugs
            assertTrue(repo1.mangaCategoryMappings.value.isEmpty())

            val added = repo1.addCategory("Action").getOrThrow()
            val added2 = repo1.addCategory("Sci-Fi").getOrThrow()
            repo1.renameCategory(added.id, "Action & Adventure").getOrThrow()
            repo1.reorderCategories(listOf(DefaultCategories.ALL, added2.id, added.id))
            driver1.close()

            // Re-open DB and verify persistence
            val driver2 = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)
            val db2 = PanelDatabase(driver2)
            val repo2 = SqlDelightCategoryRepository(db2)

            val names = repo2.categories.value.map { it.name }
            assertTrue(names.contains("Action & Adventure"))
            assertTrue(names.contains("Sci-Fi"))
            val idxSciFi = repo2.categories.value.indexOfFirst { it.id == added2.id }
            val idxAction = repo2.categories.value.indexOfFirst { it.id == added.id }
            assertTrue(idxSciFi in 0 until idxAction, "Reordered category order should persist")

            repo2.selectCategory(added.id)
            repo2.deleteCategory(added.id).getOrThrow()
            assertEquals(DefaultCategories.ALL, repo2.selectedCategory.value)
            assertTrue(repo2.categories.value.none { it.id == added.id })
            driver2.close()
        } finally {
            dbFile.delete()
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }

    @Test
    fun sqlDelightCategoryRepository_mangaMappingsPersistAndCascadeOnDelete() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "test_cat_map_${System.nanoTime()}.db")
        try {
            val driver1 = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)
            val db1 = PanelDatabase(driver1)
            db1.mangaQueries.insertOrUpdateManga(
                id = null,
                sourceId = 1L,
                url = "manga/m1",
                title = "M1",
                artist = null,
                author = null,
                description = null,
                genres = null,
                status = "ONGOING",
                thumbnailUrl = null,
                favorite = 1L,
                lastUpdate = 0L,
                nextUpdate = 0L,
                initialized = 1L,
                viewerFlags = 0L,
                chapterFlags = 0L,
                coverLastModified = 0L,
                dateAdded = 0L,
                isNovel = 0L
            )

            val repo1 = SqlDelightCategoryRepository(db1)
            val custom = repo1.addCategory("Must Read").getOrThrow()
            repo1.setMangaCategories("manga/m1", setOf(DefaultCategories.READING, custom.id))
            assertTrue(repo1.mangaCategoryMappings.value["manga/m1"]?.contains(custom.id) == true)
            driver1.close()

            val driver2 = AndroidSqliteDriver(PanelDatabase.Schema, context, dbFile.name)
            val db2 = PanelDatabase(driver2)
            val repo2 = SqlDelightCategoryRepository(db2)
            val mapped = repo2.mangaCategoryMappings.value["manga/m1"].orEmpty()
            assertTrue(DefaultCategories.READING in mapped)
            assertTrue(custom.id in mapped)

            repo2.deleteCategory(custom.id).getOrThrow()
            assertTrue(custom.id !in repo2.mangaCategoryMappings.value["manga/m1"].orEmpty())

            repo2.batchAssignCategory(setOf("manga/m1"), DefaultCategories.COMPLETED)
            assertTrue(DefaultCategories.COMPLETED in repo2.mangaCategoryMappings.value["manga/m1"].orEmpty())

            repo2.batchRemoveFromCategory(setOf("manga/m1"), DefaultCategories.COMPLETED)
            assertTrue(DefaultCategories.COMPLETED !in repo2.mangaCategoryMappings.value["manga/m1"].orEmpty())
            driver2.close()
        } finally {
            dbFile.delete()
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }

    @Test
    fun sqlDelightCategoryRepository_rejectsInvalidOperations() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, null)
        try {
            val repo = SqlDelightCategoryRepository(PanelDatabase(driver))
            assertTrue(repo.addCategory("   ").isFailure)
            assertTrue(repo.addCategory("reading").isFailure)
            assertTrue(repo.renameCategory(DefaultCategories.ALL, "Everything").isFailure)
            assertTrue(repo.deleteCategory(DefaultCategories.ALL).isFailure)
        } finally {
            driver.close()
        }
    }

    @Test
    fun refreshLibraryUpdates_initialBacklogDoesNotFlood_andSubsequentUpdatesListAllBatchChapters() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, null)
        val db = PanelDatabase(driver)
        val repo = SqlDelightPanelRepository(database = db)

        var chapters = (1..10).map { i ->
            SourceChapter(url = "manga/upd/ch-$i", name = "Chapter $i", chapterNumber = i.toFloat(), dateUpload = 1000L * i)
        }
        val source = object : ComicSource {
            override val id: Long = 6001L
            override val name: String = "UpdateSource"
            override val baseUrl: String = "https://example.com"
            override val lang: String = "en"
            override val isNsfw: Boolean = false
            override suspend fun getPopular(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
            override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = chapters
            override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
        }

        try {
            val manga = SourceManga(url = "manga/upd", title = "Upd Manga", sourceId = 6001L)
            repo.toggleFavorite(manga, isFavorite = true)
            repo.registerSource(source)

            // 1. Initial sync of 10 backlog chapters must NOT flood Updates tab
            val initialAdded = repo.refreshLibraryUpdates()
            assertEquals(10, initialAdded)
            assertTrue(repo.getUpdates().first().isEmpty(), "Initial backlog fetch must not flood Updates")

            // 2. Subsequent update fetches 3 new chapters: all 3 should appear in Updates
            chapters = (1..13).map { i ->
                SourceChapter(url = "manga/upd/ch-$i", name = "Chapter $i", chapterNumber = i.toFloat(), dateUpload = 1000L * i)
            }
            val newAdded = repo.refreshLibraryUpdates()
            assertEquals(3, newAdded)

            val groups = repo.getUpdates().first { it.isNotEmpty() }
            val allUpdateUrls = groups.flatMap { g -> g.items.map { it.chapter.url } }
            assertEquals(3, allUpdateUrls.size, "Expected all 3 newly fetched chapters in Updates")
            assertTrue(allUpdateUrls.containsAll(listOf("manga/upd/ch-11", "manga/upd/ch-12", "manga/upd/ch-13")))
        } finally {
            repo.close()
            driver.close()
        }
    }

    @Test
    fun defaultExtensionRepository_installAndUpdate_delegateToExtensionManagerWithoutDelays(): Unit = runBlocking {
        val script = """
            const manifest = {
                id: "ext-real-1",
                name: "Real Ext",
                version: "1.0.0",
                baseUrl: "https://example.com",
                lang: "en"
            };
            module.exports = {};
        """.trimIndent()
        val catalogJson = """
            [
              {
                "id": "ext-real-1",
                "name": "Real Ext",
                "site": "https://example.com",
                "lang": "en",
                "version": "1.0.0",
                "url": "https://example.com/ext.js",
                "sha256": "${core.extensions.Sha256.hashHex(script)}"
              }
            ]
        """.trimIndent()

        var failScript = false
        val client = HttpClient(MockEngine { req ->
            val path = req.url.encodedPath
            when {
                path.endsWith("plugins.min.json") ->
                    respond(catalogJson, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                path.endsWith(".json") ->
                    respond("[]", HttpStatusCode.NotFound)
                failScript ->
                    respond("Error", HttpStatusCode.InternalServerError)
                else ->
                    respond(script, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/javascript"))
            }
        })

        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val manager = ExtensionManager(
                storage = InMemoryKeyValueStorage(),
                httpClient = client,
                coroutineScope = scope,
                autoSeedDefaults = false
            )
            manager.addRepository("https://example.com")
            manager.refreshCatalog()
            withTimeout(5_000) {
                manager.availableExtensions.first { it.any { item -> item.id == "ext-real-1" } }
            }

            val repo = DefaultExtensionRepository(httpClient = client, extensionManager = manager, scope = scope)
            // Seed an item matching catalog ID into repo's sideloaded/list state
            repo.sideloadExtension(script).getOrThrow()
            // Uninstall first to test installExtension delegation
            repo.uninstallExtension("ext-real-1")
            assertEquals(ExtensionStatus.AVAILABLE, repo.extensions.value.first { it.id == "ext-real-1" }.status)

            // Failure path reverts to AVAILABLE
            failScript = true
            repo.installExtension("ext-real-1")
            withTimeout(5_000) {
                repo.extensions.first { list -> list.first { it.id == "ext-real-1" }.status == ExtensionStatus.AVAILABLE }
            }

            // Success path installs via ExtensionManager
            failScript = false
            repo.installExtension("ext-real-1")
            withTimeout(5_000) {
                repo.extensions.first { list -> list.first { it.id == "ext-real-1" }.status == ExtensionStatus.INSTALLED }
            }
        } finally {
            client.close()
            scope.cancel()
        }
    }
}
