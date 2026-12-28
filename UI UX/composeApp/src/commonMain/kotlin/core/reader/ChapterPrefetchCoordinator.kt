package core.reader

import core.logging.AppLogger
import core.source.NovelContent
import core.util.runSuspendCatching
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

/**
 * Coordinates background image and novel-chapter prefetching across readers:
 * - Filters out unsafe (non-HTTP/HTTPS or control-char) URLs
 * - Deduplicates concurrent in-flight requests per URL
 * - Bounds concurrency with a [Semaphore] so prefetches do not starve visible loads
 * - Respects [PrefetchPolicy] (Wi-Fi-only gate and offline download skip)
 * - Keeps a bounded KMP-safe LRU cache for prefetched novel chapter text (default: 3 = current ± 1)
 *
 * Cancellation safety: callers run prefetch calls inside their chapter-keyed coroutine scope
 * (e.g. `LaunchedEffect`), so switching chapters immediately cancels pending work and clears
 * in-flight entries in `finally`.
 */
class ChapterPrefetchCoordinator(
    maxConcurrency: Int = DEFAULT_MAX_CONCURRENCY,
    private val maxNovelCacheEntries: Int = DEFAULT_MAX_NOVEL_CACHE_ENTRIES
) {
    private val permitLimit = maxConcurrency.coerceAtLeast(1)
    private val semaphore = Semaphore(permitLimit)

    private val urlMutex = Mutex()
    private val inFlightImageUrls = mutableSetOf<String>()
    private val inFlightNovelUrls = mutableSetOf<String>()

    private val novelCacheMutex = Mutex()
    private val novelCache = mutableMapOf<String, NovelContent>()
    private val novelAccessOrder = ArrayDeque<String>()

    /**
     * Prefetches [urls] concurrently (up to [maxConcurrency]) inside the caller's coroutine scope.
     * Skips unsafe URLs and URLs already in flight. Returns the count of URLs that were dispatched.
     */
    suspend fun prefetchImages(
        urls: List<String>,
        loader: suspend (String) -> Unit
    ): Int {
        val candidates = urls
            .asSequence()
            .map { it.trim() }
            .filter { PrefetchPolicy.isSafeHttpUrl(it) }
            .distinct()
            .toList()
        if (candidates.isEmpty()) return 0

        var dispatched = 0
        val countMutex = Mutex()
        coroutineScope {
            candidates.map { url ->
                launch {
                    val ran = runDedupedImagePrefetch(url) { loader(url) }
                    if (ran) {
                        countMutex.withLock { dispatched++ }
                    }
                }
            }.joinAll()
        }
        return dispatched
    }

    /**
     * Runs [block] for a single image [url] if it is safe and not already in flight.
     * Rethrows [kotlinx.coroutines.CancellationException]; logs only exception class names on failure.
     */
    suspend fun runDedupedImagePrefetch(
        url: String,
        block: suspend () -> Unit
    ): Boolean {
        val normalized = url.trim()
        val acquired = PrefetchPolicy.isSafeHttpUrl(normalized) && urlMutex.withLock {
            inFlightImageUrls.add(normalized)
        }
        if (!acquired) return false

        try {
            semaphore.withPermit {
                runSuspendCatching { block() }.onFailure { error ->
                    // Log only the error type name to avoid leaking signed URLs or headers.
                    AppLogger.d(TAG, "Image prefetch skipped (${error::class.simpleName ?: "Error"})")
                }
            }
        } finally {
            urlMutex.withLock {
                inFlightImageUrls.remove(normalized)
            }
        }
        return true
    }

    /**
     * Returns cached novel chapter content if previously prefetched, refreshing LRU recency.
     */
    suspend fun getCachedNovelContent(chapterUrl: String): NovelContent? {
        if (chapterUrl.isBlank()) return null
        return novelCacheMutex.withLock {
            val content = novelCache[chapterUrl] ?: return@withLock null
            touchNovelKeyLocked(chapterUrl)
            content
        }
    }

    /**
     * Stores [content] in the bounded LRU cache (`current ± 1` by default).
     */
    suspend fun cacheNovelContent(chapterUrl: String, content: NovelContent) {
        if (chapterUrl.isBlank() || maxNovelCacheEntries <= 0) return
        novelCacheMutex.withLock {
            novelCache[chapterUrl] = content
            touchNovelKeyLocked(chapterUrl)
            while (novelCache.size > maxNovelCacheEntries && novelAccessOrder.isNotEmpty()) {
                val oldest = novelAccessOrder.removeFirst()
                novelCache.remove(oldest)
            }
        }
    }

    /**
     * Prefetches a single novel chapter if allowed by [PrefetchPolicy], not already cached,
     * and not already in flight. Returns `true` when [loader] was invoked.
     */
    suspend fun prefetchNovelChapter(
        chapterUrl: String,
        preloadOnlyOnWifi: Boolean,
        isUnmeteredWifi: Boolean,
        isChapterDownloaded: Boolean,
        loader: suspend () -> NovelContent?
    ): Boolean {
        val normalized = chapterUrl.trim()
        val decision = PrefetchPolicy.evaluate(
            enabled = normalized.isNotEmpty(),
            preloadOnlyOnWifi = preloadOnlyOnWifi,
            isUnmeteredWifi = isUnmeteredWifi,
            isChapterDownloaded = isChapterDownloaded
        )
        val canStart = decision == PrefetchDecision.ALLOW &&
            getCachedNovelContent(normalized) == null &&
            urlMutex.withLock { inFlightNovelUrls.add(normalized) }
        if (!canStart) return false

        try {
            semaphore.withPermit {
                val result = runSuspendCatching { loader() }.onFailure { error ->
                    AppLogger.d(TAG, "Novel prefetch skipped (${error::class.simpleName ?: "Error"})")
                }.getOrNull()
                if (result != null) {
                    cacheNovelContent(normalized, result)
                }
            }
        } finally {
            urlMutex.withLock {
                inFlightNovelUrls.remove(normalized)
            }
        }
        return true
    }

    /**
     * Clears cached novel chapter content (e.g. on memory pressure or cache clear).
     */
    suspend fun clearNovelCache() {
        novelCacheMutex.withLock {
            novelCache.clear()
            novelAccessOrder.clear()
        }
    }

    /**
     * Current number of cached novel chapters (useful for diagnostics and tests).
     */
    suspend fun cachedNovelCount(): Int = novelCacheMutex.withLock { novelCache.size }

    private fun touchNovelKeyLocked(key: String) {
        novelAccessOrder.remove(key)
        novelAccessOrder.addLast(key)
    }

    companion object {
        private const val TAG = "ChapterPrefetch"
        const val DEFAULT_MAX_CONCURRENCY = 2
        const val DEFAULT_MAX_NOVEL_CACHE_ENTRIES = 3
    }
}
