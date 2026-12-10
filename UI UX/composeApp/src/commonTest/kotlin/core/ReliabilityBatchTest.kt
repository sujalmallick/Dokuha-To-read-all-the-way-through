package core

import core.download.DownloadManager
import core.download.MemoryDownloadStorage
import core.extensions.ExtensionManager
import core.extensions.Sha256
import core.extensions.js.ExtensionCatalogItem
import core.extensions.js.ExtensionType
import core.source.SourceChapter
import core.source.SourceManga
import core.storage.InMemoryKeyValueStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReliabilityBatchTest {

    @Test
    fun installExtension_whenUninstalledMidFlight_doesNotResurrectExtension() = runBlocking {
        val script = "var manifest = { id: 'race-ext', name: 'Race', version: '1.0.0', lang: 'en', baseUrl: 'https://example.com' };"
        val requestStarted = CompletableDeferred<Unit>()
        val allowResponse = CompletableDeferred<Unit>()

        val client = HttpClient(MockEngine {
            requestStarted.complete(Unit)
            allowResponse.await()
            respond(script, HttpStatusCode.OK)
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val manager = ExtensionManager(
                storage = InMemoryKeyValueStorage(),
                httpClient = client,
                coroutineScope = scope,
                autoSeedDefaults = false
            )
            val item = ExtensionCatalogItem(
                id = "race-ext",
                name = "Race",
                version = "1.0.0",
                lang = "en",
                baseUrl = "https://example.com",
                type = ExtensionType.COMIC,
                pkg = "https://example.com/race.js",
                sha256 = Sha256.hashHex(script)
            )

            val installJob = async { manager.installExtension(item, "https://example.com") }
            requestStarted.await()
            manager.uninstallExtension("race-ext")
            allowResponse.complete(Unit)

            assertFalse(installJob.await())
            assertTrue(manager.installedExtensions.value.none { it.id == "race-ext" })
        } finally {
            client.close()
            scope.cancel()
        }
    }

    @Test
    fun cancelDownloadsForManga_cancelsOnlyTargetMangaJobs() = runBlocking {
        val storage = MemoryDownloadStorage()
        val manager = DownloadManager(downloadStorage = storage, autoRefreshStorage = false)
        val mangaA = SourceManga(url = "manga/a", title = "Manga A")
        val mangaB = SourceManga(url = "manga/b", title = "Manga B")
        val chA1 = SourceChapter(url = "manga/a/ch-1", name = "Ch 1", chapterNumber = 1f)
        val chB1 = SourceChapter(url = "manga/b/ch-1", name = "Ch 1", chapterNumber = 1f)

        manager.pauseAll()
        manager.enqueueDownload(mangaA, chA1, source = null)
        manager.enqueueDownload(mangaB, chB1, source = null)
        withTimeout(5_000) {
            manager.queue.first { it.size == 2 }
        }

        manager.cancelDownloadsForManga("manga/a")

        val remaining = manager.queue.value
        assertEquals(1, remaining.size)
        assertEquals("manga/b", remaining.first().manga.url)
    }
}
