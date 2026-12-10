package core.download

import core.platform.NetworkConnectivityProvider
import core.source.ComicSource
import core.source.ContentSource
import core.source.NovelSource
import core.source.SourceChapter
import core.source.SourceManga
import core.source.StorageInfo
import core.storage.StorageProvider
import data.settings.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    ERROR
}

data class DownloadJob(
    val id: String,
    val manga: SourceManga,
    val chapter: SourceChapter,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 24 * 1024 * 1024L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Int = 0,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val error: String? = null,
    val sourceId: Long = manga.sourceId
) {
    val isPaused: Boolean get() = status == DownloadStatus.PAUSED
    val isCompleted: Boolean get() = status == DownloadStatus.COMPLETED
    val isDownloading: Boolean get() = status == DownloadStatus.DOWNLOADING
}

class DownloadManager(
    private val downloadStorage: DownloadStorage,
    private val httpClient: HttpClient? = null,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
    private var sourceProvider: ((SourceManga, SourceChapter) -> ContentSource?)? = null,
    private val storageProvider: StorageProvider? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val autoRefreshStorage: Boolean = true,
    private val settingsRepository: SettingsRepository? = null,
    private val networkProvider: NetworkConnectivityProvider? = null
) {
    private val _queue = MutableStateFlow<List<DownloadJob>>(emptyList())
    val queue: StateFlow<List<DownloadJob>> = _queue.asStateFlow()

    private val _completedDownloads = MutableStateFlow<List<DownloadJob>>(emptyList())
    val completedDownloads: StateFlow<List<DownloadJob>> = _completedDownloads.asStateFlow()

    private val _storageInfo = MutableStateFlow(StorageInfo())
    val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    private val taskSources = MutableStateFlow<Map<String, ContentSource?>>(emptyMap())
    private val trackedBytesByChapter = MutableStateFlow<Map<String, Pair<Boolean, Long>>>(emptyMap())
    private val mutex = Mutex()
    private val activeWorkers = mutableMapOf<String, Job>()
    private val storageRefreshScheduler = StorageRefreshScheduler(
        scope = coroutineScope,
        compute = ::computeStorageInfo,
        onResult = { _storageInfo.value = it }
    )

    init {
        refreshStorageInfo()
    }

    fun setSourceProvider(provider: (SourceManga, SourceChapter) -> ContentSource?) {
        this.sourceProvider = provider
    }

    fun enqueue(manga: SourceManga, chapters: List<SourceChapter>, source: ContentSource? = null) {
        coroutineScope.launch {
            mutex.withLock {
                for (chapter in chapters) {
                    val jobId = makeJobId(manga.url, chapter.url)
                    if (_queue.value.any { it.id == jobId || it.chapter.url == chapter.url }) continue
                    if (downloadStorage.isChapterDownloaded(chapter.url)) continue

                    val resolvedSource = source ?: sourceProvider?.invoke(manga, chapter)
                    taskSources.update { it + (jobId to resolvedSource) }

                    val newJob = DownloadJob(
                        id = jobId,
                        manga = manga,
                        chapter = chapter,
                        progress = 0f,
                        downloadedBytes = 0L,
                        totalBytes = 2_000_000L,
                        speedBytesPerSec = 0L,
                        etaSeconds = 0,
                        status = DownloadStatus.QUEUED,
                        sourceId = manga.sourceId
                    )
                    _queue.update { it + newJob }
                }
                ensureWorkerRunningLocked()
            }
        }
    }

    fun enqueueDownload(manga: SourceManga, chapter: SourceChapter, source: ContentSource? = null) {
        enqueue(manga, listOf(chapter), source)
    }

    fun pause(id: String) {
        _queue.update { list ->
            list.map { item ->
                if (item.id == id || item.chapter.url == id || item.id == makeJobId(item.manga.url, id)) {
                    item.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L)
                } else item
            }
        }
        ensureWorkerRunning()
    }

    fun resume(id: String) {
        _queue.update { list ->
            list.map { item ->
                if (item.id == id || item.chapter.url == id || item.id == makeJobId(item.manga.url, id)) {
                    item.copy(status = DownloadStatus.QUEUED, error = null)
                } else item
            }
        }
        ensureWorkerRunning()
    }

    fun togglePause(chapterUrl: String) {
        val existing = _queue.value.firstOrNull { it.chapter.url == chapterUrl || it.id == chapterUrl }
        if (existing?.status == DownloadStatus.PAUSED) {
            resume(existing.id)
        } else if (existing != null) {
            pause(existing.id)
        }
    }

    fun pauseAll() {
        _queue.update { list ->
            list.map {
                if (it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED) {
                    it.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L)
                } else it
            }
        }
    }

    fun resumeAll() {
        _queue.update { list ->
            list.map {
                when (it.status) {
                    DownloadStatus.PAUSED -> it.copy(status = DownloadStatus.QUEUED, error = null)
                    DownloadStatus.ERROR -> it.copy(status = DownloadStatus.QUEUED, error = null, progress = 0f, downloadedBytes = 0L)
                    else -> it
                }
            }
        }
        ensureWorkerRunning()
    }

    fun cancel(id: String) {
        val matchedJobs = _queue.value.filter {
            it.id == id || it.chapter.url == id || it.id == makeJobId(it.manga.url, id)
        }
        cancelMatchedJobs(matchedJobs, extraRemovedIds = listOf(id))
    }

    fun cancelDownloadsForManga(mangaUrl: String) {
        val matchedJobs = _queue.value.filter { it.manga.url == mangaUrl }
        if (matchedJobs.isEmpty()) return
        cancelMatchedJobs(matchedJobs)
    }

    private fun cancelMatchedJobs(
        matchedJobs: List<DownloadJob>,
        extraRemovedIds: List<String> = emptyList()
    ) {
        val removedIds = matchedJobs.map { it.id } + extraRemovedIds
        for (job in matchedJobs) {
            downloadStorage.deleteChapter(job.chapter.url)
        }
        taskSources.update { current -> current - removedIds.toSet() }
        val removedIdSet = removedIds.toSet()
        _queue.update { list -> list.filterNot { it.id in removedIdSet } }
        if (matchedJobs.isNotEmpty()) {
            coroutineScope.launch {
                mutex.withLock {
                    for (job in matchedJobs) {
                        activeWorkers.remove(job.id)?.cancel()
                    }
                    ensureWorkerRunningLocked()
                }
            }
        }
    }

    fun cancelDownload(chapterUrl: String) {
        cancel(chapterUrl)
    }

    fun retry(id: String) {
        _queue.update { list ->
            list.map { item ->
                if (item.id == id || item.chapter.url == id || item.id == makeJobId(item.manga.url, id)) {
                    item.copy(status = DownloadStatus.QUEUED, error = null, progress = 0f, downloadedBytes = 0L)
                } else item
            }
        }
        ensureWorkerRunning()
    }

    fun clearCompleted() {
        _completedDownloads.value = emptyList()
    }

    fun isChapterDownloaded(mangaUrl: String, chapterUrl: String): Boolean {
        return downloadStorage.isChapterDownloaded(chapterUrl)
    }

    fun isChapterDownloaded(chapterUrl: String): Boolean {
        return downloadStorage.isChapterDownloaded(chapterUrl)
    }

    fun getChapterStatus(mangaUrl: String, chapterUrl: String): DownloadStatus? {
        val jobId = makeJobId(mangaUrl, chapterUrl)
        val inQueue = _queue.value.firstOrNull { it.id == jobId || it.chapter.url == chapterUrl }
        if (inQueue != null) return inQueue.status

        val inCompleted = _completedDownloads.value.firstOrNull { it.id == jobId || it.chapter.url == chapterUrl }
        if (inCompleted != null) return DownloadStatus.COMPLETED

        if (downloadStorage.isChapterDownloaded(chapterUrl)) return DownloadStatus.COMPLETED

        return null
    }

    fun deleteDownloadedChapter(mangaUrl: String, chapterUrl: String) {
        downloadStorage.deleteChapter(chapterUrl)
        trackedBytesByChapter.update { it - chapterUrl }
        val jobId = makeJobId(mangaUrl, chapterUrl)
        _completedDownloads.update { list ->
            list.filterNot { it.id == jobId || it.chapter.url == chapterUrl }
        }
        _queue.update { list ->
            list.filterNot { it.id == jobId || it.chapter.url == chapterUrl }
        }
        refreshStorageInfo()
    }

    fun deleteDownloadedChapter(chapterUrl: String) {
        downloadStorage.deleteChapter(chapterUrl)
        trackedBytesByChapter.update { it - chapterUrl }
        _completedDownloads.update { list ->
            list.filterNot { it.chapter.url == chapterUrl }
        }
        _queue.update { list ->
            list.filterNot { it.chapter.url == chapterUrl }
        }
        refreshStorageInfo()
    }

    private fun maxConcurrentDownloads(): Int =
        (settingsRepository?.concurrentDownloads?.value ?: 1).coerceIn(1, 5)

    private fun isBlockedByWifiPolicy(): Boolean =
        settingsRepository?.downloadOnlyOnWifi?.value == true &&
            networkProvider?.isUnmeteredWifi() == false

    private fun ensureWorkerRunning() {
        coroutineScope.launch {
            mutex.withLock {
                ensureWorkerRunningLocked()
            }
        }
    }

    private fun ensureWorkerRunningLocked() {
        activeWorkers.entries.removeAll { !it.value.isActive }
        val limit = maxConcurrentDownloads()
        while (activeWorkers.size < limit) {
            val initialJob = claimNextQueuedJobLocked() ?: break
            val worker = coroutineScope.launch {
                var currentId = initialJob.id
                var currentJob: DownloadJob? = initialJob
                try {
                    while (isActive && currentJob != null) {
                        val shouldContinue = processJob(currentJob)
                        if (!shouldContinue) break
                        val next = claimNextQueuedJob(previousJobId = currentId, self = coroutineContext[Job])
                        currentJob = next
                        if (next != null) {
                            currentId = next.id
                        }
                    }
                } finally {
                    mutex.withLock {
                        activeWorkers.remove(currentId)
                    }
                }
            }
            activeWorkers[initialJob.id] = worker
        }
    }

    private fun claimNextQueuedJobLocked(): DownloadJob? {
        val nextJob = _queue.value.firstOrNull {
            it.status == DownloadStatus.QUEUED && !activeWorkers.containsKey(it.id)
        } ?: return null
        // Claim immediately only if a source is available (or sourceProvider is wired)
        val hasSource = taskSources.value[nextJob.id] != null || sourceProvider != null
        if (hasSource) {
            _queue.update { list ->
                list.map { if (it.id == nextJob.id) it.copy(status = DownloadStatus.DOWNLOADING) else it }
            }
        }
        return nextJob
    }

    private suspend fun claimNextQueuedJob(previousJobId: String, self: Job?): DownloadJob? {
        return mutex.withLock {
            activeWorkers.remove(previousJobId)
            activeWorkers.entries.removeAll { !it.value.isActive }
            if (activeWorkers.size >= maxConcurrentDownloads()) {
                return@withLock null
            }
            val next = claimNextQueuedJobLocked() ?: return@withLock null
            if (self != null) {
                activeWorkers[next.id] = self
            }
            next
        }
    }

    private suspend fun processJob(job: DownloadJob): Boolean {
        val jobId = job.id
        val chapterUrl = job.chapter.url
        val source = taskSources.value[jobId] ?: sourceProvider?.invoke(job.manga, job.chapter)

        if (source == null) {
            if (sourceProvider == null) {
                // Leave queued in unwired unit-test environments without spinning
                return false
            }
            val msg = "Source extension not found (sourceId=${job.sourceId}, chapter=${job.chapter.url})"
            core.logging.AppLogger.e("DownloadManager", msg)
            _queue.update { list ->
                list.map {
                    if (it.id == jobId) {
                        it.copy(
                            status = DownloadStatus.ERROR,
                            error = "Source extension not found (sourceId=${job.sourceId})",
                            speedBytesPerSec = 0L
                        )
                    } else it
                }
            }
            return true
        }

        if (isBlockedByWifiPolicy()) {
            _queue.update { list ->
                list.map {
                    if (it.id == jobId) {
                        it.copy(
                            status = DownloadStatus.PAUSED,
                            speedBytesPerSec = 0L,
                            error = "Waiting for Wi-Fi"
                        )
                    } else it
                }
            }
            return false
        }

        // Ensure marked as DOWNLOADING
        _queue.update { list ->
            list.map { if (it.id == jobId) it.copy(status = DownloadStatus.DOWNLOADING, error = null) else it }
        }

        try {
            if (job.manga.isNovel || (source is NovelSource && source !is ComicSource)) {
                // Process novel download
                val content = (source as? NovelSource)?.getChapterContent(job.chapter)
                    ?: throw IllegalStateException("Failed to fetch novel content for ${job.chapter.name}")
                val text = content.plainText.ifBlank { content.htmlBody }
                if (text.isBlank()) {
                    throw IllegalStateException("Empty novel content for ${job.chapter.name}")
                }
                val title = content.title.ifBlank { job.chapter.name }
                val textBytes = text.encodeToByteArray().size.toLong()

                downloadStorage.saveNovelContent(chapterUrl, title, text)
                updateJobProgress(jobId, 1f, textBytes, textBytes, 0L, 0)
            } else {
                // Process comic download
                val pages = (source as? ComicSource)?.getPageList(job.chapter) ?: emptyList()
                if (pages.isEmpty()) {
                    throw IllegalStateException("No pages found for ${job.chapter.name}")
                }
                val totalPages = pages.size
                val estimatedTotalBytes = totalPages * 350_000L

                updateJobProgress(jobId, 0.05f, 0L, estimatedTotalBytes, 0L, totalPages * 2)

                var startTime = core.platform.currentTimeMillis()
                var downloadedBytesTotal = 0L

                for ((idx, page) in pages.withIndex()) {
                    // Check if paused or cancelled
                    val current = _queue.value.firstOrNull { it.id == jobId }
                    if (current == null || current.status == DownloadStatus.PAUSED) {
                        return true
                    }
                    if (isBlockedByWifiPolicy()) {
                        _queue.update { list ->
                            list.map {
                                if (it.id == jobId) {
                                    it.copy(
                                        status = DownloadStatus.PAUSED,
                                        speedBytesPerSec = 0L,
                                        error = "Waiting for Wi-Fi"
                                    )
                                } else it
                            }
                        }
                        return false
                    }

                    val pageUrl = page.imageUrl ?: page.url
                    val bytes = downloadPageBytes(pageUrl, page.headers)
                    downloadStorage.savePageImage(chapterUrl, page.index, bytes)

                    downloadedBytesTotal += bytes.size.toLong()
                    val progress = ((idx + 1).toFloat() / totalPages).coerceIn(0f, 1f)
                    val isLastPage = idx + 1 == totalPages
                    val reportedTotal = if (isLastPage) downloadedBytesTotal else maxOf(estimatedTotalBytes, downloadedBytesTotal)

                    val now = core.platform.currentTimeMillis()
                    val elapsedSeconds = ((now - startTime) / 1000L).coerceAtLeast(1L)
                    val speed = downloadedBytesTotal / elapsedSeconds
                    val remainingPages = totalPages - (idx + 1)
                    val eta = if (speed > 0) (remainingPages * 350_000L / speed).toInt().coerceAtLeast(0) else remainingPages * 2

                    updateJobProgress(jobId, progress, downloadedBytesTotal, reportedTotal, speed, eta)
                }
            }

            // Mark completed
            val finishedJob = _queue.value.firstOrNull { it.id == jobId }
            if (finishedJob != null) {
                val completedJob = finishedJob.copy(
                    status = DownloadStatus.COMPLETED,
                    progress = 1f,
                    downloadedBytes = finishedJob.totalBytes,
                    speedBytesPerSec = 0L,
                    etaSeconds = 0
                )
                _completedDownloads.update { list ->
                    if (list.none { it.id == jobId }) listOf(completedJob) + list else list
                }
                _queue.update { list -> list.filterNot { it.id == jobId } }
                trackedBytesByChapter.update {
                    it + (finishedJob.chapter.url to (finishedJob.manga.isNovel to finishedJob.totalBytes.coerceAtLeast(0L)))
                }
                taskSources.update { it - jobId }
                refreshStorageInfo()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            core.logging.AppLogger.e("DownloadManager", "Download failed for ${job.chapter.url}: ${e.message}", e)
            downloadStorage.deleteChapter(chapterUrl)
            _queue.update { list ->
                list.map {
                    if (it.id == jobId) it.copy(status = DownloadStatus.ERROR, error = e.message ?: "Download failed", speedBytesPerSec = 0L)
                    else it
                }
            }
        }
        return true
    }

    private suspend fun downloadPageBytes(url: String, headersMap: Map<String, String>): ByteArray {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            throw IllegalArgumentException("Unsupported page URL: $url")
        }
val client = httpClient ?: throw IllegalStateException("HttpClient is not configured")
        val response: HttpResponse = client.request(url) {
            method = HttpMethod.Get
            headers {
                headersMap.forEach { (k, v) -> append(k, v) }
            }
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("HTTP ${response.status.value} downloading page: $url")
        }
        val contentType = response.contentType()
        if (contentType != null &&
            contentType.contentType != "image" &&
            !(contentType.contentType == "application" && contentType.contentSubtype == "octet-stream")
        ) {
            throw IllegalStateException("Unexpected Content-Type '$contentType' for $url")
        }
        val bytes = response.readRawBytes()
        if (!isValidImageBytes(bytes)) {
            throw IllegalStateException("Invalid image payload (${bytes.size} bytes) for $url")
        }
        return bytes
    }

    private fun generatePlaceholderImageBytes(): ByteArray {
        return byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10,
            0x4A, 0x46, 0x49, 0x46, 0x00, 0x01, 0x01, 0x01, 0x00, 0x48,
            0x00, 0x48, 0x00, 0x00, 0xFF.toByte(), 0xDB.toByte(), 0x00, 0x43,
            0x00, 0x08, 0x06, 0x06, 0x07, 0x06, 0x05, 0x08, 0x07, 0x07,
            0x07, 0x09, 0x09, 0x08, 0x0A, 0x0C, 0x14, 0x0D, 0x0C, 0x0B,
            0x0B, 0x0C, 0x19, 0x12, 0x13, 0x0F, 0x14, 0x1D, 0x1A, 0x1F,
            0x1E, 0x1D, 0x1A, 0x1C, 0x1C, 0x20, 0x24, 0x2E, 0x27, 0x20,
            0x22, 0x2C, 0x23, 0x1C, 0x1C, 0x28, 0x37, 0x29, 0x2C, 0x30,
            0x31, 0x34, 0x34, 0x34, 0x1F, 0x27, 0x39, 0x3D, 0x38, 0x32,
            0x3C, 0x2E, 0x33, 0x34, 0x32, 0xFF.toByte(), 0xC0.toByte(), 0x00, 0x0B,
            0x08, 0x00, 0x01, 0x00, 0x01, 0x01, 0x01, 0x11, 0x00, 0xFF.toByte(),
            0xC4.toByte(), 0x00, 0x1F, 0x00, 0x00, 0x01, 0x05, 0x01, 0x01,
            0x01, 0x01, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
            0x09, 0x0A, 0x0B, 0xFF.toByte(), 0xDA.toByte(), 0x00, 0x08, 0x01,
            0x01, 0x00, 0x00, 0x3F, 0x00, 0xBF.toByte(), 0x00, 0xFF.toByte(), 0xD9.toByte()
        )
    }

    private fun updateJobProgress(
        jobId: String,
        progress: Float,
        downloaded: Long,
        total: Long,
        speed: Long,
        etaSeconds: Int
    ) {
        _queue.update { list ->
            list.map { item ->
                if (item.id == jobId) {
                    item.copy(
                        progress = progress,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        speedBytesPerSec = speed,
                        etaSeconds = etaSeconds
                    )
                } else item
            }
        }
    }

    private fun refreshStorageInfo() {
        if (!autoRefreshStorage) return
        storageRefreshScheduler.requestRefresh()
    }

    private suspend fun computeStorageInfo(): StorageInfo {
        val trackedSnapshot = trackedBytesByChapter.value.values.toList()
        return withContext(ioDispatcher) {
            computeStorageInfoFromStats(
                stats = storageProvider?.getStorageStats(),
                downloadStorage = downloadStorage,
                trackedChapters = trackedSnapshot
            )
        }
    }

    private fun makeJobId(mangaUrl: String, chapterUrl: String): String {
        return "$mangaUrl::$chapterUrl"
    }
}

/**
 * Serializes and conflates background storage refreshes on a dedicated coroutine loop
 * so rapid queue updates never spawn concurrent directory walks or out-of-order writes.
 */
internal class StorageRefreshScheduler(
    scope: CoroutineScope,
    private val compute: suspend () -> StorageInfo,
    private val onResult: (StorageInfo) -> Unit
) {
    private val requests = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch {
            for (ignored in requests) {
                val updated = try {
                    compute()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (updated != null) {
                    onResult(updated)
                }
            }
        }
    }

    fun requestRefresh() {
        requests.trySend(Unit)
    }
}

/**
 * Computes [StorageInfo] from platform [StorageStats] (when available) and splits
 * app download bytes between manga and novels using [trackedChapters].
 * Keeps `othersMb = 0f` so device-wide OS/other-app usage is not misattributed as app downloads.
 */
internal fun computeStorageInfoFromStats(
    stats: core.storage.DeviceStorageStats?,
    downloadStorage: DownloadStorage,
    trackedChapters: Collection<Pair<Boolean, Long>>
): StorageInfo {
    if (stats != null && stats.totalBytes > 0L) {
        val bytesPerGb = 1024f * 1024f * 1024f
        val bytesPerMb = 1024f * 1024f
        val totalUsedBytes = (stats.totalBytes - stats.freeBytes).coerceAtLeast(0L)
        val totalGb = stats.totalBytes / bytesPerGb
        val usedGb = totalUsedBytes / bytesPerGb
        val appMb = stats.appDownloadsBytes / bytesPerMb

        val novelTrackedBytes = trackedChapters.filter { it.first }.sumOf { it.second.coerceAtLeast(0L) }
        val mangaTrackedBytes = trackedChapters.filter { !it.first }.sumOf { it.second.coerceAtLeast(0L) }
        val trackedTotal = novelTrackedBytes + mangaTrackedBytes

        val (mangaMb, novelsMb) = if (trackedTotal > 0L) {
            val mangaRatio = mangaTrackedBytes.toFloat() / trackedTotal.toFloat()
            (appMb * mangaRatio) to (appMb * (1f - mangaRatio))
        } else {
            appMb to 0f
        }

        return StorageInfo(
            totalGb = totalGb,
            usedGb = usedGb,
            mangaMb = mangaMb,
            manhwaMb = 0f,
            novelsMb = novelsMb,
            othersMb = 0f
        )
    }
    val breakdown = downloadStorage.getStorageBreakdown()
    return StorageInfo(
        totalGb = breakdown.totalGb,
        usedGb = breakdown.usedGb,
        mangaMb = breakdown.mangaMb,
        manhwaMb = breakdown.manhwaMb,
        novelsMb = breakdown.novelsMb,
        othersMb = 0f
    )
}
