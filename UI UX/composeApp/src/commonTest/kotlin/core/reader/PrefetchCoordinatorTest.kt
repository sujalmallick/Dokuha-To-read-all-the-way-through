package core.reader

import core.source.NovelContent
import core.storage.InMemoryKeyValueStorage
import data.settings.PersistentSettingsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PrefetchCoordinatorTest {

    @Test
    fun policyEvaluateMatrixCoversWifiOfflineAndDisabled() {
        assertEquals(
            PrefetchDecision.SKIP_DISABLED,
            PrefetchPolicy.evaluateImagePrefetch(
                preloadPages = 0,
                preloadOnlyOnWifi = false,
                isUnmeteredWifi = true,
                isChapterDownloaded = false
            )
        )
        assertEquals(
            PrefetchDecision.SKIP_ALREADY_DOWNLOADED,
            PrefetchPolicy.evaluateImagePrefetch(
                preloadPages = 6,
                preloadOnlyOnWifi = true,
                isUnmeteredWifi = false,
                isChapterDownloaded = true
            )
        )
        assertEquals(
            PrefetchDecision.SKIP_METERED_NETWORK,
            PrefetchPolicy.evaluateImagePrefetch(
                preloadPages = 6,
                preloadOnlyOnWifi = true,
                isUnmeteredWifi = false,
                isChapterDownloaded = false
            )
        )
        assertEquals(
            PrefetchDecision.ALLOW,
            PrefetchPolicy.evaluateImagePrefetch(
                preloadPages = 6,
                preloadOnlyOnWifi = true,
                isUnmeteredWifi = true,
                isChapterDownloaded = false
            )
        )
        assertEquals(
            PrefetchDecision.ALLOW,
            PrefetchPolicy.evaluateImagePrefetch(
                preloadPages = 6,
                preloadOnlyOnWifi = false,
                isUnmeteredWifi = false,
                isChapterDownloaded = false
            )
        )
    }

    @Test
    fun isSafeHttpUrlAcceptsValidHttpAndRejectsUnsafeSchemesOrControlChars() {
        assertTrue(PrefetchPolicy.isSafeHttpUrl("https://cdn.example.com/page1.webp"))
        assertTrue(PrefetchPolicy.isSafeHttpUrl("http://cdn.example.com/page1.jpg"))
        assertTrue(PrefetchPolicy.isSafeHttpUrl("  HTTPS://cdn.example.com/page1.png  "))

        assertFalse(PrefetchPolicy.isSafeHttpUrl(null))
        assertFalse(PrefetchPolicy.isSafeHttpUrl(""))
        assertFalse(PrefetchPolicy.isSafeHttpUrl("   "))
        assertFalse(PrefetchPolicy.isSafeHttpUrl("file:///etc/passwd"))
        assertFalse(PrefetchPolicy.isSafeHttpUrl("content://media/external/images/1"))
        assertFalse(PrefetchPolicy.isSafeHttpUrl("javascript:alert(1)"))
        assertFalse(PrefetchPolicy.isSafeHttpUrl("data:image/png;base64,AAAA"))
        assertFalse(PrefetchPolicy.isSafeHttpUrl("https://cdn.example.com/a\r\nInjected: 1"))
        assertFalse(PrefetchPolicy.isSafeHttpUrl("https://cdn.example.com/has space.jpg"))
    }

    @Test
    fun prefetchImagesDeduplicatesUrlsAndSkipsUnsafe() = runTest {
        val coordinator = ChapterPrefetchCoordinator(maxConcurrency = 2)
        val mutex = Mutex()
        val fetched = mutableListOf<String>()

        val dispatched = coordinator.prefetchImages(
            urls = listOf(
                "https://example.com/1.jpg",
                "https://example.com/1.jpg",
                "file:///local/secret.jpg",
                "javascript:void(0)",
                "https://example.com/2.jpg",
                "  https://example.com/2.jpg  "
            )
        ) { url ->
            mutex.withLock { fetched.add(url) }
        }

        assertEquals(2, dispatched)
        assertEquals(
            setOf("https://example.com/1.jpg", "https://example.com/2.jpg"),
            fetched.toSet()
        )
    }

    @Test
    fun runDedupedImagePrefetchSkipsConcurrentDuplicateAndAllowsRetryAfterFinish() = runTest {
        val coordinator = ChapterPrefetchCoordinator(maxConcurrency = 2)
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val url = "https://example.com/shared.webp"

        val first = async {
            coordinator.runDedupedImagePrefetch(url) {
                started.complete(Unit)
                release.await()
            }
        }
        started.await()

        val duplicateRan = coordinator.runDedupedImagePrefetch(url) { }
        assertFalse(duplicateRan)

        release.complete(Unit)
        assertTrue(first.await())

        val rerunAfterDone = coordinator.runDedupedImagePrefetch(url) { }
        assertTrue(rerunAfterDone)
    }

    @Test
    fun prefetchImagesBoundsConcurrency() = runTest {
        val coordinator = ChapterPrefetchCoordinator(maxConcurrency = 2)
        val mutex = Mutex()
        var active = 0
        var maxActive = 0

        val urls = (1..6).map { "https://example.com/p$it.jpg" }
        val dispatched = coordinator.prefetchImages(urls) {
            mutex.withLock {
                active++
                if (active > maxActive) maxActive = active
            }
            delay(20)
            mutex.withLock {
                active--
            }
        }

        assertEquals(6, dispatched)
        assertTrue(maxActive <= 2, "Expected max concurrency <= 2, got $maxActive")
    }

    @Test
    fun prefetchImagesCleansUpInFlightAfterCancellationAndFailure() = runTest {
        val coordinator = ChapterPrefetchCoordinator(maxConcurrency = 2)
        val url = "https://example.com/cancel.jpg"
        val started = CompletableDeferred<Unit>()
        val neverCompletes = CompletableDeferred<Unit>()

        val job = launch {
            coordinator.runDedupedImagePrefetch(url) {
                started.complete(Unit)
                neverCompletes.await()
            }
        }
        started.await()
        job.cancel()
        job.join()

        // Failure should be swallowed safely and also release the in-flight slot
        val ranAfterCancel = coordinator.runDedupedImagePrefetch(url) {
            throw IllegalStateException("simulated network failure")
        }
        assertTrue(ranAfterCancel)

        val ranAfterFailure = coordinator.runDedupedImagePrefetch(url) { }
        assertTrue(ranAfterFailure)
    }

    @Test
    fun novelCacheIsBoundedLruAndRefreshesRecencyOnRead() = runTest {
        val coordinator = ChapterPrefetchCoordinator(maxNovelCacheEntries = 3)
        fun sample(url: String) = NovelContent(
            chapterUrl = url,
            title = url,
            htmlBody = "<p>$url</p>",
            plainText = url
        )

        coordinator.cacheNovelContent("ch-1", sample("ch-1"))
        coordinator.cacheNovelContent("ch-2", sample("ch-2"))
        coordinator.cacheNovelContent("ch-3", sample("ch-3"))

        // Touch ch-1 so ch-2 becomes least recently used
        assertNotNull(coordinator.getCachedNovelContent("ch-1"))

        coordinator.cacheNovelContent("ch-4", sample("ch-4"))

        assertEquals(3, coordinator.cachedNovelCount())
        assertNotNull(coordinator.getCachedNovelContent("ch-1"))
        assertNull(coordinator.getCachedNovelContent("ch-2"))
        assertNotNull(coordinator.getCachedNovelContent("ch-3"))
        assertNotNull(coordinator.getCachedNovelContent("ch-4"))
    }

    @Test
    fun prefetchNovelChapterRespectsWifiOfflineAndCacheHits() = runTest {
        val coordinator = ChapterPrefetchCoordinator(maxNovelCacheEntries = 3)
        var loaderCalls = 0
        val sample = NovelContent(
            chapterUrl = "novel/ch-2",
            title = "Chapter 2",
            htmlBody = "<p>Hello</p>",
            plainText = "Hello"
        )

        val blockedMetered = coordinator.prefetchNovelChapter(
            chapterUrl = "novel/ch-2",
            preloadOnlyOnWifi = true,
            isUnmeteredWifi = false,
            isChapterDownloaded = false
        ) {
            loaderCalls++
            sample
        }
        assertFalse(blockedMetered)
        assertEquals(0, loaderCalls)

        val blockedDownloaded = coordinator.prefetchNovelChapter(
            chapterUrl = "novel/ch-2",
            preloadOnlyOnWifi = false,
            isUnmeteredWifi = true,
            isChapterDownloaded = true
        ) {
            loaderCalls++
            sample
        }
        assertFalse(blockedDownloaded)
        assertEquals(0, loaderCalls)

        val fetched = coordinator.prefetchNovelChapter(
            chapterUrl = "novel/ch-2",
            preloadOnlyOnWifi = true,
            isUnmeteredWifi = true,
            isChapterDownloaded = false
        ) {
            loaderCalls++
            sample
        }
        assertTrue(fetched)
        assertEquals(1, loaderCalls)
        assertEquals(sample, coordinator.getCachedNovelContent("novel/ch-2"))

        val cacheHit = coordinator.prefetchNovelChapter(
            chapterUrl = "novel/ch-2",
            preloadOnlyOnWifi = true,
            isUnmeteredWifi = true,
            isChapterDownloaded = false
        ) {
            loaderCalls++
            sample
        }
        assertFalse(cacheHit)
        assertEquals(1, loaderCalls)
    }

    @Test
    fun preloadOnlyOnWifiDefaultsTrueAndPersistsAcrossInstances() {
        val storage = InMemoryKeyValueStorage()
        val firstRepo = PersistentSettingsRepository(storage)
        assertTrue(firstRepo.preloadOnlyOnWifi.value)

        firstRepo.setPreloadOnlyOnWifi(false)
        assertFalse(firstRepo.preloadOnlyOnWifi.value)

        val secondRepo = PersistentSettingsRepository(storage)
        assertFalse(secondRepo.preloadOnlyOnWifi.value)
    }
}
