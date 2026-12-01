package core.download

import core.platform.NetworkConnectivityProvider
import core.source.ComicSource
import core.source.MangasPage
import core.source.SourceChapter
import core.source.SourceFilter
import core.source.SourceManga
import core.source.SourcePage
import data.settings.FakeSettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DownloadHardeningTest {

    private val validPngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    private val validJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10)

    private fun comicSource(id: Long = 5001L, pagesFor: suspend (SourceChapter) -> List<SourcePage>): ComicSource =
        object : ComicSource {
            override val id: Long = id
            override val name: String = "TestComic"
            override val baseUrl: String = "https://example.com"
            override val lang: String = "en"
            override val isNsfw: Boolean = false
            override suspend fun getPopular(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
            override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
            override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = pagesFor(chapter)
        }

    @Test
    fun isValidImageBytes_acceptsValidMagicBytesAndRejectsInvalid() {
        assertTrue(isValidImageBytes(validJpegBytes))
        assertTrue(isValidImageBytes(validPngBytes))
        assertTrue(isValidImageBytes(byteArrayOf(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)))
        assertTrue(isValidImageBytes("RIFF1234WEBP".encodeToByteArray()))

        assertFalse(isValidImageBytes(byteArrayOf()))
        assertFalse(isValidImageBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte())))
        assertFalse(isValidImageBytes("<html>403 Forbidden</html>".encodeToByteArray()))
        assertFalse(isValidImageBytes("{\"error\":\"rate limited\"}".encodeToByteArray()))
    }

    @Test
    fun httpErrorStatus_marksDownloadError_andDoesNotWritePlaceholder() = runBlocking {
        val storage = MemoryDownloadStorage()
        val client = HttpClient(MockEngine {
            respond(
                content = "Forbidden".encodeToByteArray(),
                status = HttpStatusCode.Forbidden,
                headers = headersOf(HttpHeaders.ContentType, "text/html")
            )
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val dm = DownloadManager(downloadStorage = storage, httpClient = client, coroutineScope = scope, autoRefreshStorage = false)
            val manga = SourceManga(url = "m/1", title = "M1", sourceId = 5001L)
            val ch = SourceChapter(url = "m/1/c1", name = "Ch 1")
            val source = comicSource { listOf(SourcePage(0, "https://example.com/p0.jpg", "https://example.com/p0.jpg")) }

            dm.enqueue(manga, listOf(ch), source)
            val q = withTimeout(5_000) {
                dm.queue.first { list -> list.any { it.chapter.url == ch.url && it.status == DownloadStatus.ERROR } }
            }
            assertEquals(DownloadStatus.ERROR, q.first().status)
            assertFalse(storage.isChapterDownloaded(ch.url))
            assertNull(storage.getDownloadedPages(ch.url))
        } finally {
            client.close()
            scope.cancel()
        }
    }

    @Test
    fun nonImageContentType_marksDownloadError() = runBlocking {
        val storage = MemoryDownloadStorage()
        val client = HttpClient(MockEngine {
            respond(
                content = "<html>Cloudflare</html>".encodeToByteArray(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "text/html")
            )
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val dm = DownloadManager(downloadStorage = storage, httpClient = client, coroutineScope = scope, autoRefreshStorage = false)
            val manga = SourceManga(url = "m/2", title = "M2", sourceId = 5001L)
            val ch = SourceChapter(url = "m/2/c1", name = "Ch 1")
            val source = comicSource { listOf(SourcePage(0, "https://example.com/p0.jpg", "https://example.com/p0.jpg")) }

            dm.enqueue(manga, listOf(ch), source)
            val q = withTimeout(5_000) {
                dm.queue.first { list -> list.any { it.chapter.url == ch.url && it.status == DownloadStatus.ERROR } }
            }
            assertEquals(DownloadStatus.ERROR, q.first().status)
            assertFalse(storage.isChapterDownloaded(ch.url))
        } finally {
            client.close()
            scope.cancel()
        }
    }

    @Test
    fun validImageBytes_completesDownload() = runBlocking {
        val storage = MemoryDownloadStorage()
        val client = HttpClient(MockEngine {
            respond(
                content = validPngBytes,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "image/png")
            )
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val dm = DownloadManager(downloadStorage = storage, httpClient = client, coroutineScope = scope, autoRefreshStorage = false)
            val manga = SourceManga(url = "m/3", title = "M3", sourceId = 5001L)
            val ch = SourceChapter(url = "m/3/c1", name = "Ch 1")
            val source = comicSource { listOf(SourcePage(0, "https://example.com/p0.png", "https://example.com/p0.png")) }

            dm.enqueue(manga, listOf(ch), source)
            withTimeout(5_000) {
                dm.completedDownloads.first { list -> list.any { it.chapter.url == ch.url } }
            }
            assertTrue(storage.isChapterDownloaded(ch.url))
        } finally {
            client.close()
            scope.cancel()
        }
    }

    @Test
    fun midChapterPageFailure_deletesPartialPagesAndManifest() = runBlocking {
        val storage = MemoryDownloadStorage()
        val client = HttpClient(MockEngine { req ->
            if (req.url.encodedPath.endsWith("p0.jpg")) {
                respond(validJpegBytes, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "image/jpeg"))
            } else {
                respond("Server Error".encodeToByteArray(), HttpStatusCode.InternalServerError)
            }
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val dm = DownloadManager(downloadStorage = storage, httpClient = client, coroutineScope = scope, autoRefreshStorage = false)
            val manga = SourceManga(url = "m/4", title = "M4", sourceId = 5001L)
            val ch = SourceChapter(url = "m/4/c1", name = "Ch 1")
            val source = comicSource {
                listOf(
                    SourcePage(0, "https://example.com/p0.jpg", "https://example.com/p0.jpg"),
                    SourcePage(1, "https://example.com/p1.jpg", "https://example.com/p1.jpg")
                )
            }

            dm.enqueue(manga, listOf(ch), source)
            withTimeout(5_000) {
                dm.queue.first { list -> list.any { it.chapter.url == ch.url && it.status == DownloadStatus.ERROR } }
            }
            assertFalse(storage.isChapterDownloaded(ch.url))
            assertNull(storage.getDownloadedPages(ch.url))
        } finally {
            client.close()
            scope.cancel()
        }
    }

    @Test
    fun networkException_marksDownloadError() = runBlocking {
        val storage = MemoryDownloadStorage()
        val client = HttpClient(MockEngine {
            throw IllegalStateException("Connection timed out")
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val dm = DownloadManager(downloadStorage = storage, httpClient = client, coroutineScope = scope, autoRefreshStorage = false)
            val manga = SourceManga(url = "m/5", title = "M5", sourceId = 5001L)
            val ch = SourceChapter(url = "m/5/c1", name = "Ch 1")
            val source = comicSource { listOf(SourcePage(0, "https://example.com/p0.jpg", "https://example.com/p0.jpg")) }

            dm.enqueue(manga, listOf(ch), source)
            withTimeout(5_000) {
                dm.queue.first { list -> list.any { it.chapter.url == ch.url && it.status == DownloadStatus.ERROR } }
            }
            assertFalse(storage.isChapterDownloaded(ch.url))
        } finally {
            client.close()
            scope.cancel()
        }
    }

    @Test
    fun wifiOnlyEnabled_onMeteredNetwork_pausesAndResumesWhenAllowed() = runBlocking {
        val storage = MemoryDownloadStorage()
        val settings = FakeSettingsRepository()
        settings.setDownloadOnlyOnWifi(true)
        var onWifi = false
        val networkProvider = NetworkConnectivityProvider { onWifi }
        val client = HttpClient(MockEngine {
            respond(
                content = validJpegBytes,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "image/jpeg")
            )
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val dm = DownloadManager(
                downloadStorage = storage,
                httpClient = client,
                coroutineScope = scope,
                autoRefreshStorage = false,
                settingsRepository = settings,
                networkProvider = networkProvider
            )
            val manga = SourceManga(url = "m/wifi", title = "Wifi", sourceId = 5001L)
            val ch = SourceChapter(url = "m/wifi/c1", name = "Ch 1")
            val source = comicSource { listOf(SourcePage(0, "https://example.com/p0.jpg", "https://example.com/p0.jpg")) }

            dm.enqueue(manga, listOf(ch), source)
            val paused = withTimeout(5_000) {
                dm.queue.first { list -> list.any { it.chapter.url == ch.url && it.status == DownloadStatus.PAUSED } }
            }
            assertEquals("Waiting for Wi-Fi", paused.first().error)
            assertFalse(storage.isChapterDownloaded(ch.url))

            onWifi = true
            dm.resumeAll()
            withTimeout(5_000) {
                dm.completedDownloads.first { list -> list.any { it.chapter.url == ch.url } }
            }
            assertTrue(storage.isChapterDownloaded(ch.url))
        } finally {
            client.close()
            scope.cancel()
        }
    }

    @Test
    fun concurrencyLimit_enforcesMaxParallelJobs() = runBlocking {
        val storage = MemoryDownloadStorage()
        val settings = FakeSettingsRepository()
        settings.setDownloadOnlyOnWifi(false)
        settings.setConcurrentDownloads(2)

        val countMutex = Mutex()
        var activeCount = 0
        var maxObserved = 0
        val twoActiveReached = CompletableDeferred<Unit>()
        val releaseGate = CompletableDeferred<Unit>()

        val source = comicSource { ch ->
            countMutex.withLock {
                activeCount++
                if (activeCount > maxObserved) maxObserved = activeCount
                if (activeCount >= 2) {
                    twoActiveReached.complete(Unit)
                }
            }
            releaseGate.await()
            countMutex.withLock {
                activeCount--
            }
            listOf(SourcePage(0, "https://example.com/${ch.url}.jpg", "https://example.com/${ch.url}.jpg"))
        }

        val client = HttpClient(MockEngine {
            respond(
                content = validJpegBytes,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "image/jpeg")
            )
        })
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val dm = DownloadManager(
                downloadStorage = storage,
                httpClient = client,
                coroutineScope = scope,
                autoRefreshStorage = false,
                settingsRepository = settings
            )
            val manga = SourceManga(url = "m/conc", title = "Conc", sourceId = 5001L)
            val chapters = (1..4).map { SourceChapter(url = "m/conc/c$it", name = "Ch $it") }

            dm.enqueue(manga, chapters, source)
            withTimeout(5_000) { twoActiveReached.await() }
            val midObserved = countMutex.withLock { maxObserved }
            assertEquals(2, midObserved, "Expected max 2 concurrent downloads")

            releaseGate.complete(Unit)
            withTimeout(5_000) {
                dm.completedDownloads.first { it.size == 4 }
            }
            val finalObserved = countMutex.withLock { maxObserved }
            assertEquals(2, finalObserved, "Concurrency must never exceed limit of 2")
        } finally {
            releaseGate.cancel()
            client.close()
            scope.cancel()
        }
    }
}
