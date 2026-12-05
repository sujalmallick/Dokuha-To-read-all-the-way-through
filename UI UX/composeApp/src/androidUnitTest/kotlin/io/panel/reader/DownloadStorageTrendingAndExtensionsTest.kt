package io.panel.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import core.download.DownloadManager as CoreDownloadManager
import core.download.DownloadStorage
import core.download.DownloadStorageBreakdown
import core.download.MemoryDownloadStorage
import core.download.StorageRefreshScheduler
import core.download.computeStorageInfoFromStats
import core.extensions.ExtensionManager
import core.extensions.isNewerVersion
import core.extensions.js.ExtensionCatalogItem
import core.extensions.js.ExtensionType
import core.source.ComicSource
import core.source.MangasPage
import core.source.NovelContent
import core.source.NovelSource
import core.source.SourceChapter
import core.source.SourceFilter
import core.source.SourceManga
import core.source.SourcePage
import core.source.StorageInfo
import core.storage.DeviceStorageStats
import core.storage.InMemoryKeyValueStorage
import core.storage.StorageProvider
import data.download.CoreBackedDownloadManager
import data.download.DownloadStatus as DataDownloadStatus
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import data.repository.SqlDelightPanelRepository
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class DownloadStorageTrendingAndExtensionsTest {

    private val dbName = "test_backend_23_24_25.db"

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

    @Test
    fun issue25_storageInfoDefaultsAreZero_andStorageProviderDrivesRealStats() = runBlocking {
        val defaults = StorageInfo()
        assertEquals(0f, defaults.totalGb)
        assertEquals(0f, defaults.usedGb)
        assertEquals(0f, defaults.mangaMb)
        assertEquals(0f, defaults.manhwaMb)
        assertEquals(0f, defaults.novelsMb)
        assertEquals(0f, defaults.othersMb)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val storageProvider = StorageProvider(context)
        val coreDownloadManager = CoreDownloadManager(
            downloadStorage = MemoryDownloadStorage(),
            storageProvider = storageProvider
        )
        val backedManager = CoreBackedDownloadManager(
            coreDownloadManager = coreDownloadManager,
            downloadStorage = MemoryDownloadStorage(),
            storageProvider = storageProvider
        )

        withTimeout(3_000) {
            while (backedManager.storageInfo.value.totalGb == 0f) {
                delay(20)
            }
        }
        val stats = backedManager.storageInfo.value
        assertTrue(stats.totalGb > 0f, "Expected real totalGb > 0 from StorageProvider, got ${stats.totalGb}")
        assertTrue(stats.usedGb >= 0f, "Expected non-negative usedGb, got ${stats.usedGb}")
        assertEquals(0f, stats.othersMb, "Expected othersMb == 0f so device-wide storage is not misattributed as downloads")
    }

    @Test
    fun issue25_computeStorageInfoFromStats_preservesNovelsRatioAndZeroOthersMb() {
        val oneGb = 1024L * 1024L * 1024L
        val oneMb = 1024L * 1024L
        val stats = DeviceStorageStats(
            totalBytes = 64L * oneGb,
            freeBytes = 32L * oneGb,
            appDownloadsBytes = 100L * oneMb
        )
        val tracked = listOf(
            false to (75L * oneMb),
            true to (25L * oneMb)
        )
        val info = computeStorageInfoFromStats(stats, MemoryDownloadStorage(), tracked)
        assertEquals(64f, info.totalGb)
        assertEquals(32f, info.usedGb)
        assertEquals(75f, info.mangaMb)
        assertEquals(25f, info.novelsMb)
        assertEquals(0f, info.othersMb)
    }

    @Test
    fun issue24_getTrending_deduplicatesBySourceAndUrl() = runBlocking {
        val db = createDatabase()
        val repo = SqlDelightPanelRepository(database = db)
        try {
            fun makeSource(id: Long, name: String) = object : ComicSource {
                override val id: Long = id
                override val name: String = name
                override val baseUrl: String = "https://$name.example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage = MangasPage(
                    mangas = listOf(SourceManga(url = "/manga/1", title = "Title from $name", sourceId = 0L)),
                    hasNextPage = false
                )
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }

            repo.registerSource(makeSource(2001L, "SourceA"))
            repo.registerSource(makeSource(2002L, "SourceB"))

            val trending = repo.getTrending().first()
            assertEquals(2, trending.size, "Expected both sources' /manga/1 entries to be preserved")
            assertEquals(setOf(2001L, 2002L), trending.map { it.sourceId }.toSet())
        } finally {
            repo.close()
        }
    }

    @Test
    fun issue23_getExtensions_usesSemanticVersionComparison() = runBlocking {
        assertTrue(isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(isNewerVersion("1.10.0", "1.2.0"))
        assertFalse(isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(isNewerVersion("1.0.0", "1.1.0"))

        val db = createDatabase()
        val repo = SqlDelightPanelRepository(database = db)
        val storage = InMemoryKeyValueStorage()
        val extensionManager = ExtensionManager(
            storage = storage,
            panelRepository = repo,
            autoSeedDefaults = false,
            deferInit = false
        )
        val availableFlow = MutableStateFlow(
            listOf(
                ExtensionCatalogItem(
                    id = "test-ext",
                    name = "Test Extension",
                    version = "0.9.0",
                    lang = "en",
                    baseUrl = "https://example.com",
                    type = ExtensionType.COMIC,
                    pkg = "https://example.com/ext.js"
                )
            )
        )
        repo.bindExtensionInfoFlow(
            extensionManager.installedExtensionInfosFlow(availableFlow)
        )

        val bundle = """
            const manifest = {
                id: "test-ext",
                name: "Test Extension",
                version: "1.0.0",
                lang: "en",
                baseUrl: "https://example.com",
                type: "COMIC",
                isNsfw: false
            };
            const extension = {
                async getPopular(page) { return { mangas: [], hasNextPage: false }; }
            };
        """.trimIndent()

        try {
            assertTrue(extensionManager.installExtensionFromBundle(bundle))
            val olderCatalog = repo.getExtensions().first()
            assertEquals(1, olderCatalog.size)
            assertFalse(olderCatalog[0].hasUpdate, "Older catalog version 0.9.0 should not flag update for 1.0.0")

            availableFlow.value = listOf(availableFlow.value.first().copy(version = "1.0.1"))
            val newerCatalog = repo.getExtensions().first()
            assertTrue(newerCatalog[0].hasUpdate, "Newer catalog version 1.0.1 should flag update for 1.0.0")
        } finally {
            repo.close()
        }
    }

    @Test
    fun storageRefresh_survivesProviderException_andRecoversOnSubsequentRefresh() = runBlocking {
        val delegate = MemoryDownloadStorage()
        var shouldThrow = true
        val failingThenRecoveringStorage = object : DownloadStorage by delegate {
            override fun getStorageBreakdown(): DownloadStorageBreakdown {
                if (shouldThrow) throw IllegalStateException("Transient storage scan failure")
                return DownloadStorageBreakdown(
                    totalGb = 64f,
                    usedGb = 32f,
                    mangaMb = 256f
                )
            }
        }
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val coreDm = CoreDownloadManager(downloadStorage = failingThenRecoveringStorage)
            val backedManager = CoreBackedDownloadManager(
                coreDownloadManager = coreDm,
                downloadStorage = failingThenRecoveringStorage,
                scope = scope
            )
            // Wait for initial failing refresh to settle without crashing the scheduler
            delay(100)
            assertEquals(0f, backedManager.storageInfo.value.totalGb, 0.01f)

            shouldThrow = false
            backedManager.refreshStorageInfo()
            val recovered = withTimeout(5_000) {
                backedManager.storageInfo.first { it.totalGb > 0f }
            }
            assertEquals(64f, recovered.totalGb, 0.1f)
            assertEquals(32f, recovered.usedGb, 0.1f)
            assertEquals(256f, recovered.mangaMb, 0.1f)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun storageRefreshScheduler_serializesAndConflatesRapidRefreshes() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val activeCount = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        val executions = AtomicInteger(0)
        val results = MutableStateFlow(StorageInfo())
        try {
            val scheduler = StorageRefreshScheduler(
                scope = scope,
                compute = {
                    val concurrent = activeCount.incrementAndGet()
                    maxConcurrent.updateAndGet { maxOf(it, concurrent) }
                    delay(40)
                    activeCount.decrementAndGet()
                    val count = executions.incrementAndGet()
                    StorageInfo(totalGb = count.toFloat())
                },
                onResult = { results.value = it }
            )
            repeat(20) {
                scheduler.requestRefresh()
            }
            withTimeout(5_000) {
                results.first { it.totalGb >= 1f }
            }
            delay(150)
            assertEquals(1, maxConcurrent.get(), "Refreshes must never execute concurrently")
            assertTrue(executions.get() <= 3, "Rapid bursts should conflate instead of running all 20 scans (ran ${executions.get()})")
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun storageRefresh_skipsDuplicateInitAndQueueProgressScans() = runBlocking {
        val delegate = MemoryDownloadStorage()
        val breakdownCalls = AtomicInteger(0)
        val countingStorage = object : DownloadStorage by delegate {
            override fun getStorageBreakdown(): DownloadStorageBreakdown {
                breakdownCalls.incrementAndGet()
                return delegate.getStorageBreakdown()
            }
        }
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val coreDm = CoreDownloadManager(
                downloadStorage = countingStorage,
                autoRefreshStorage = false
            )
            val backedManager = CoreBackedDownloadManager(
                coreDownloadManager = coreDm,
                downloadStorage = countingStorage,
                scope = scope
            )
            // Wait for initial refresh
            delay(100)
            assertEquals(1, breakdownCalls.get(), "Expected exactly 1 startup scan when autoRefreshStorage=false")

            // Enqueueing a chapter and toggling pause emits queue updates without completing/removing items
            val manga = SourceManga(url = "manga/perf-test", title = "Perf Test")
            val chapter = SourceChapter(url = "manga/perf-test/ch-1", name = "Ch 1")
            coreDm.enqueueDownload(manga, chapter, source = null)
            delay(50)
            coreDm.togglePause(chapter.url)
            coreDm.togglePause(chapter.url)
            delay(100)
            assertEquals(1, breakdownCalls.get(), "Queue progress/pause emissions must not trigger extra storage scans")

            // Deleting a chapter should trigger 1 refresh
            backedManager.deleteDownloadedChapter(manga.url, chapter.url)
            delay(100)
            assertEquals(2, breakdownCalls.get(), "Expected 1 refresh on chapter deletion")
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun coreDownloadManager_storageInfo_reflectsStorageBreakdown() = runBlocking {
        val delegate = MemoryDownloadStorage()
        val storage = object : DownloadStorage by delegate {
            override fun getStorageBreakdown(): DownloadStorageBreakdown {
                return DownloadStorageBreakdown(
                    totalGb = 64f,
                    usedGb = 12.5f,
                    mangaMb = 300f,
                    manhwaMb = 100f,
                    novelsMb = 50f,
                    othersMb = 0f
                )
            }
        }
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val coreDm = CoreDownloadManager(
                downloadStorage = storage,
                coroutineScope = scope,
                autoRefreshStorage = true
            )
            val info = withTimeout(5_000) {
                coreDm.storageInfo.first { it.totalGb > 0f }
            }
            assertEquals(64f, info.totalGb, 0.01f)
            assertEquals(12.5f, info.usedGb, 0.01f)
            assertEquals(300f, info.mangaMb, 0.01f)
            assertEquals(50f, info.novelsMb, 0.01f)
            assertEquals(0f, info.othersMb, 0.01f)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun coreBackedDownloadManager_clearCompleted_preservesTrackedStorageAccounting() = runBlocking {
        val downloadStorage = MemoryDownloadStorage()
        val novelManga = SourceManga(url = "novel/test-1", title = "Test Novel", isNovel = true, sourceId = 4001L)
        val novelChapter = SourceChapter(url = "novel/test-1/ch-1", name = "Chapter 1")
        val contentText = "A".repeat(128 * 1024)
        val expectedBytes = contentText.encodeToByteArray().size.toLong()
        val novelSource = object : NovelSource {
            override val id: Long = 4001L
            override val name: String = "NovelSource"
            override val baseUrl: String = "https://example.com"
            override val lang: String = "en"
            override val isNsfw: Boolean = false
            override suspend fun getPopular(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
            override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = listOf(novelChapter)
            override suspend fun getChapterContent(chapter: SourceChapter): NovelContent =
                NovelContent(chapterUrl = chapter.url, title = chapter.name, htmlBody = "", plainText = contentText)
        }

        val storage = InMemoryKeyValueStorage()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val coreDm = CoreDownloadManager(
                downloadStorage = downloadStorage,
                coroutineScope = scope,
                sourceProvider = { _, _ -> novelSource },
                autoRefreshStorage = false
            )
            val backedManager = CoreBackedDownloadManager(
                coreDownloadManager = coreDm,
                downloadStorage = downloadStorage,
                storageProvider = StorageProvider(ApplicationProvider.getApplicationContext()),
                keyValueStorage = storage,
                scope = scope
            )
            // Download novel so real byte count is tracked
            coreDm.enqueueDownload(novelManga, novelChapter, novelSource)
            withTimeout(5_000) {
                backedManager.completedDownloads.first { it.size == 1 }
            }
            assertEquals(expectedBytes, backedManager.completedDownloads.value.first().totalBytes)

            // Clear completed and re-enqueue already-downloaded chapter: must preserve real bytes (not 24 MiB)
            backedManager.clearCompleted()
            assertEquals(0, backedManager.completedDownloads.value.size)
            val persistedTracked = storage.getString("tracked_chapter_bytes_v1", "")
            assertTrue(persistedTracked.contains(novelChapter.url), "Tracked bytes should persist across clearCompleted()")
            assertTrue(persistedTracked.contains("\"totalBytes\":$expectedBytes"), "Tracked bytes should record real size")

            backedManager.enqueue(novelManga, listOf(novelChapter))
            val alreadyDoneJob = backedManager.completedDownloads.value.first()
            assertEquals(expectedBytes, alreadyDoneJob.totalBytes)
            assertEquals(expectedBytes, alreadyDoneJob.downloadedBytes)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun coreBackedDownloadManager_pauseResumeRetryCancelAndStatus_matchFullJobIds() = runBlocking {
        val downloadStorage = MemoryDownloadStorage()
        val failFirst = AtomicInteger(1)
        val hangGate = CompletableDeferred<Unit>()
        val page0Saved = CompletableDeferred<Unit>()

        val manga = SourceManga(url = "manga/ctrl-1", title = "Ctrl Test", sourceId = 4002L)
        val chErr = SourceChapter(url = "manga/ctrl-1/ch-err", name = "Err Ch")
        val chHang = SourceChapter(url = "manga/ctrl-1/ch-hang", name = "Hang Ch")
        val chNext = SourceChapter(url = "manga/ctrl-1/ch-next", name = "Next Ch")

        val source = object : ComicSource {
            override val id: Long = 4002L
            override val name: String = "CtrlSource"
            override val baseUrl: String = "https://example.com"
            override val lang: String = "en"
            override val isNsfw: Boolean = false
            override suspend fun getPopular(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
            override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = listOf(chErr, chHang, chNext)
            override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> {
                return when (chapter.url) {
                    chErr.url -> {
                        if (failFirst.getAndDecrement() > 0) {
                            throw IllegalStateException("Transient failure")
                        }
                        listOf(SourcePage(index = 0, url = "https://example.com/p0.jpg", imageUrl = "https://example.com/p0.jpg"))
                    }
                    chHang.url -> {
                        // Write page 0 directly to simulate partial download before suspending
                        downloadStorage.savePageImage(chHang.url, 0, byteArrayOf(1, 2, 3))
                        page0Saved.complete(Unit)
                        hangGate.await()
                        listOf(SourcePage(index = 0, url = "https://example.com/p0.jpg", imageUrl = "https://example.com/p0.jpg"))
                    }
                    else -> listOf(SourcePage(index = 0, url = "https://example.com/p0.jpg", imageUrl = "https://example.com/p0.jpg"))
                }
            }
        }

        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val mockHttpClient = HttpClient(
            MockEngine {
                respond(
                    content = byteArrayOf(
                        0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
                        0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
                        0xFF.toByte(), 0xD9.toByte()
                    ),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "image/jpeg")
                )
            }
        )
        try {
            val coreDm = CoreDownloadManager(
                downloadStorage = downloadStorage,
                httpClient = mockHttpClient,
                coroutineScope = scope,
                sourceProvider = { _, _ -> source },
                autoRefreshStorage = false
            )
            val backedManager = CoreBackedDownloadManager(
                coreDownloadManager = coreDm,
                downloadStorage = downloadStorage,
                scope = scope
            )

            // 1. Enqueue error chapter -> wait for ERROR, verify getChapterStatus == ERROR
            coreDm.enqueueDownload(manga, chErr, source)
            val errQueue = withTimeout(5_000) {
                backedManager.queue.first { q -> q.any { it.chapter.url == chErr.url && it.status == DataDownloadStatus.ERROR } }
            }
            val errJobId = errQueue.first { it.chapter.url == chErr.url }.id
            assertEquals(DataDownloadStatus.ERROR, backedManager.getChapterStatus(manga.url, chErr.url))

            // 2. Enqueue hanging chapter and queued next chapter in one batch so order is deterministic
            coreDm.enqueue(manga, listOf(chHang, chNext), source)
            withTimeout(5_000) { page0Saved.await() }

            val activeQueue = withTimeout(5_000) {
                backedManager.queue.first { q -> q.any { it.chapter.url == chHang.url && it.status == DataDownloadStatus.DOWNLOADING } }
            }
            val hangJobId = activeQueue.first { it.chapter.url == chHang.url }.id
            assertEquals(DataDownloadStatus.DOWNLOADING, backedManager.getChapterStatus(manga.url, chHang.url))
            assertEquals(DataDownloadStatus.QUEUED, backedManager.getChapterStatus(manga.url, chNext.url))

            // 3. pauseAll() must pause active/queued without corrupting ERROR job
            backedManager.pauseAll()
            withTimeout(5_000) {
                backedManager.queue.first { q ->
                    q.first { it.id == hangJobId }.status == DataDownloadStatus.PAUSED &&
                        q.first { it.id == errJobId }.status == DataDownloadStatus.ERROR
                }
            }
            assertEquals(DataDownloadStatus.PAUSED, backedManager.getChapterStatus(manga.url, chHang.url))
            assertEquals(DataDownloadStatus.ERROR, backedManager.getChapterStatus(manga.url, chErr.url))

            // 4. resume(hangJobId) and pause(hangJobId) work with full "$mangaUrl::$chapterUrl" ID
            backedManager.resume(hangJobId)
            withTimeout(5_000) {
                backedManager.queue.first { q -> q.first { it.id == hangJobId }.status != DataDownloadStatus.PAUSED }
            }
            backedManager.pause(hangJobId)
            withTimeout(5_000) {
                backedManager.queue.first { q -> q.first { it.id == hangJobId }.status == DataDownloadStatus.PAUSED }
            }

            // 5. cancel(hangJobId) deletes partial files, does NOT promote to completedDownloads, and unblocks chNext
            backedManager.resumeAll()
            backedManager.cancel(hangJobId)
            assertFalse(downloadStorage.isChapterDownloaded(chHang.url))
            assertTrue(backedManager.completedDownloads.value.none { it.chapter.url == chHang.url })
            withTimeout(5_000) {
                backedManager.completedDownloads.first { list -> list.any { it.chapter.url == chNext.url } }
            }
            assertEquals(DataDownloadStatus.COMPLETED, backedManager.getChapterStatus(manga.url, chNext.url))

            // 6. retry(errJobId) retries the ERROR job to completion
            backedManager.retry(errJobId)
            withTimeout(5_000) {
                backedManager.completedDownloads.first { list -> list.any { it.chapter.url == chErr.url } }
            }
            assertEquals(DataDownloadStatus.COMPLETED, backedManager.getChapterStatus(manga.url, chErr.url))
        } finally {
            hangGate.cancel()
            scope.cancel()
        }
    }

    @Test
    fun issue24_getTrending_isolatesFailingSource_andPropagatesCancellation() = runBlocking {
        val db = createDatabase()
        val repo = SqlDelightPanelRepository(database = db)
        try {
            val failingSource = object : ComicSource {
                override val id: Long = 3001L
                override val name: String = "FailingSource"
                override val baseUrl: String = "https://example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage = throw RuntimeException("HTTP 500")
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }
            val healthySource = object : ComicSource {
                override val id: Long = 3002L
                override val name: String = "HealthySource"
                override val baseUrl: String = "https://example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage = MangasPage(
                    mangas = listOf(SourceManga(url = "/manga/healthy", title = "Healthy Title", sourceId = 0L)),
                    hasNextPage = false
                )
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }
            repo.registerSource(failingSource)
            repo.registerSource(healthySource)

            val trending = repo.getTrending().first()
            assertEquals(1, trending.size)
            assertEquals("Healthy Title", trending[0].title)

            // Verify CancellationException is not swallowed into a spurious empty emission
            repo.unregisterSource(3001L)
            repo.unregisterSource(3002L)
            val hangingSource = object : ComicSource {
                override val id: Long = 3003L
                override val name: String = "HangingSource"
                override val baseUrl: String = "https://example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage = suspendCancellableCoroutine { }
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }
            repo.registerSource(hangingSource)

            var emittedCount = 0
            val collectorJob = launch {
                repo.getTrending().collect {
                    emittedCount++
                }
            }
            delay(50)
            collectorJob.cancelAndJoin()
            assertEquals(0, emittedCount, "Cancelling getTrending() must not emit a fallback empty list")
        } finally {
            repo.close()
        }
    }

    @Test
    fun issue24_getTrending_isolatesSingleSourceCancellationException() = runBlocking {
        val db = createDatabase()
        val repo = SqlDelightPanelRepository(database = db)
        try {
            val cancellingSource = object : ComicSource {
                override val id: Long = 3011L
                override val name: String = "CancellingSource"
                override val baseUrl: String = "https://example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage {
                    throw CancellationException("Single source closed")
                }
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }
            val healthySource = object : ComicSource {
                override val id: Long = 3012L
                override val name: String = "HealthySource"
                override val baseUrl: String = "https://example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage = MangasPage(
                    mangas = listOf(SourceManga(url = "/manga/ok", title = "OK Title", sourceId = 0L)),
                    hasNextPage = false
                )
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }
            repo.registerSource(cancellingSource)
            repo.registerSource(healthySource)

            val trending = withTimeout(5_000) {
                repo.getTrending().first()
            }
            assertEquals(1, trending.size)
            assertEquals("OK Title", trending[0].title)
        } finally {
            repo.close()
        }
    }

    @Test
    fun issue24_getTrending_neverFallsBackToLocalLibrary_andReactsToDynamicSources() = runBlocking {
        val db = createDatabase()
        db.mangaQueries.insertOrUpdateManga(
            id = null,
            sourceId = 1L,
            url = "local/library-manga",
            title = "Local Library Manga",
            artist = null,
            author = "Author",
            description = "Desc",
            genres = "Action",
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

        val repo = SqlDelightPanelRepository(database = db)
        try {
            // 1. No dynamic sources -> must emit emptyList(), NOT local library manga
            assertEquals(emptyList(), repo.getTrending().first())

            // 2. Failing dynamic source -> must emit emptyList(), NOT local library manga
            val failingSource = object : ComicSource {
                override val id: Long = 1001L
                override val name: String = "FailingSource"
                override val baseUrl: String = "https://failing.example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage = throw RuntimeException("network error")
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }
            repo.registerSource(failingSource)
            assertEquals(emptyList(), repo.getTrending().first())

            // 3. Reactive update when a working source is registered while collecting
            val emitted = mutableListOf<List<SourceManga>>()
            val collectorJob = launch {
                repo.getTrending().collect { emitted.add(it) }
            }
            delay(50)
            val workingSource = object : ComicSource {
                override val id: Long = 1002L
                override val name: String = "WorkingSource"
                override val baseUrl: String = "https://working.example.com"
                override val lang: String = "en"
                override val isNsfw: Boolean = false
                override suspend fun getPopular(page: Int): MangasPage = MangasPage(
                    mangas = listOf(SourceManga(url = "remote/popular-1", title = "Remote Popular 1", sourceId = 0L)),
                    hasNextPage = false
                )
                override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
                override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
                override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
                override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = emptyList()
                override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
            }
            repo.registerSource(workingSource)
            withTimeout(3_000) {
                while (emitted.lastOrNull()?.isEmpty() != false) {
                    delay(20)
                }
            }
            val latest = emitted.last()
            assertEquals(1, latest.size)
            assertEquals("remote/popular-1", latest[0].url)
            assertEquals(1002L, latest[0].sourceId)
            collectorJob.cancel()
        } finally {
            repo.close()
        }
    }

    @Test
    fun issue23_getExtensions_emitsLiveInstalledExtensionsFromExtensionManager() = runBlocking {
        val db = createDatabase()
        val repo = SqlDelightPanelRepository(database = db)
        val storage = InMemoryKeyValueStorage()
        val extensionManager = ExtensionManager(
            storage = storage,
            panelRepository = repo,
            autoSeedDefaults = false,
            deferInit = false
        )
        repo.bindExtensionInfoFlow(extensionManager.installedExtensionInfos)

        val bundle = """
            const manifest = {
                id: "test-ext",
                name: "Test Extension",
                version: "1.0.0",
                lang: "en",
                baseUrl: "https://example.com",
                type: "COMIC",
                isNsfw: false
            };
            const extension = {
                async getPopular(page) {
                    return { mangas: [], hasNextPage: false };
                }
            };
        """.trimIndent()

        try {
            assertEquals(emptyList(), repo.getExtensions().first())

            assertTrue(extensionManager.installExtensionFromBundle(bundle))

            val installed = repo.getExtensions().first()
            assertEquals(1, installed.size)
            assertEquals("test-ext", installed[0].id)
            assertEquals("Test Extension", installed[0].name)
            assertEquals("1.0.0", installed[0].version)
            assertTrue(installed[0].isInstalled)

            extensionManager.uninstallExtension("test-ext")
            assertEquals(emptyList(), repo.getExtensions().first())
        } finally {
            repo.close()
        }
    }
}
