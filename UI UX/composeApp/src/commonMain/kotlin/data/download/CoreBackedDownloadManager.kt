package data.download

import core.download.DownloadManager as CoreDownloadManager
import core.download.DownloadStorage
import core.download.StorageRefreshScheduler
import core.download.computeStorageInfoFromStats
import core.source.SourceChapter
import core.source.SourceManga
import core.source.StorageInfo
import core.storage.KeyValueStorage
import core.storage.StorageProvider
import data.mock.PanelRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class PersistedCompletedDownload(
    val id: String,
    val manga: SourceManga,
    val chapter: SourceChapter,
    val totalBytes: Long = 0L
)

@Serializable
private data class PersistedTrackedChapter(
    val chapterUrl: String,
    val isNovel: Boolean,
    val totalBytes: Long = 0L
)

/**
 * Production DownloadManager implementation backed by [CoreDownloadManager],
 * persistent [DownloadStorage], and platform [StorageProvider].
 * Contains zero simulation loops or hardcoded seed data.
 */
class CoreBackedDownloadManager(
    private val coreDownloadManager: CoreDownloadManager,
    private val downloadStorage: DownloadStorage,
    private val storageProvider: StorageProvider? = null,
    private val panelRepository: PanelRepository? = null,
    private val keyValueStorage: KeyValueStorage? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : DownloadManager {

    private val json = Json { ignoreUnknownKeys = true }

    private val _completedDownloads = MutableStateFlow(loadPersistedCompleted())
    override val completedDownloads: StateFlow<List<DownloadJob>> = _completedDownloads.asStateFlow()

    private val _trackedBytesByChapter = MutableStateFlow<Map<String, Pair<Boolean, Long>>>(loadPersistedTrackedBytes())

    private val _storageInfo = MutableStateFlow(StorageInfo())
    override val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    private val storageRefreshScheduler = StorageRefreshScheduler(
        scope = scope,
        compute = ::computeStorageInfo,
        onResult = { _storageInfo.value = it }
    )

    override val queue: StateFlow<List<DownloadJob>> = coreDownloadManager.queue
        .map { items ->
            items.map { item -> item.toDownloadJob() }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        if (keyValueStorage?.getString(KEY_TRACKED_CHAPTER_BYTES, "").isNullOrBlank() &&
            _trackedBytesByChapter.value.isNotEmpty()
        ) {
            persistTrackedBytes()
        }
        refreshStorageInfo()
        scope.launch {
            var previousItems = emptyMap<String, core.download.DownloadJob>()
            coreDownloadManager.queue.collect { currentItems ->
                val currentById = currentItems.associateBy { it.id }
                var shouldRefreshStorage = false
                previousItems.forEach { (id, prev) ->
                    if (!currentById.containsKey(id)) {
                        shouldRefreshStorage = true
                        if (prev.status != core.download.DownloadStatus.ERROR &&
                            downloadStorage.isChapterDownloaded(prev.chapter.url)
                        ) {
                            val coreCompleted = coreDownloadManager.completedDownloads.value
                                .firstOrNull { it.id == id }
                            val completedJob = (coreCompleted ?: prev).toDownloadJob().copy(
                                progress = 1f,
                                downloadedBytes = (coreCompleted ?: prev).totalBytes,
                                status = DownloadStatus.COMPLETED,
                                etaSeconds = 0
                            )
                            _trackedBytesByChapter.update { current ->
                                current + (completedJob.chapter.url to (completedJob.manga.isNovel to completedJob.totalBytes.coerceAtLeast(0L)))
                            }
                            persistTrackedBytes()
                            val updatedCompleted = _completedDownloads.updateAndGet { list ->
                                if (list.any { it.id == completedJob.id }) list else listOf(completedJob) + list
                            }
                            persistCompleted(updatedCompleted)
                        }
                    }
                }
                previousItems = currentById
                if (shouldRefreshStorage) {
                    refreshStorageInfo()
                }
            }
        }
    }

    override fun enqueue(manga: SourceManga, chapters: List<SourceChapter>) {
        val sources = panelRepository?.getRegisteredSources().orEmpty()
        val matchingSource = sources.firstOrNull { it.id == manga.sourceId }
            ?: sources.firstOrNull { (it is core.source.NovelSource) == manga.isNovel }

        chapters.forEach { chapter ->
            val jobKey = jobId(manga.url, chapter.url)
            if (!downloadStorage.isChapterDownloaded(chapter.url)) {
                coreDownloadManager.enqueueDownload(manga, chapter, matchingSource)
            } else {
                val resolvedBytes = (
                    _trackedBytesByChapter.value[chapter.url]?.second
                        ?: _completedDownloads.value.firstOrNull { it.chapter.url == chapter.url }?.totalBytes
                        ?: coreDownloadManager.completedDownloads.value.firstOrNull { it.chapter.url == chapter.url }?.totalBytes
                        ?: 0L
                    ).coerceAtLeast(0L)
                val alreadyDone = DownloadJob(
                    id = jobKey,
                    manga = manga,
                    chapter = chapter,
                    progress = 1f,
                    downloadedBytes = resolvedBytes,
                    totalBytes = resolvedBytes,
                    status = DownloadStatus.COMPLETED
                )
                val updatedCompleted = _completedDownloads.updateAndGet { list ->
                    if (list.any { it.chapter.url == chapter.url }) list else listOf(alreadyDone) + list
                }
                persistCompleted(updatedCompleted)
                _trackedBytesByChapter.update { current ->
                    current + (chapter.url to (manga.isNovel to resolvedBytes))
                }
                persistTrackedBytes()
            }
        }
        refreshStorageInfo()
    }

    override fun pause(id: String) {
        val item = findCoreQueueItem(id)
        if (item != null && !item.isPaused) {
            coreDownloadManager.pause(item.id)
        }
    }

    override fun resume(id: String) {
        val item = findCoreQueueItem(id)
        if (item != null && item.isPaused) {
            coreDownloadManager.resume(item.id)
        }
    }

    override fun cancel(id: String) {
        val item = findCoreQueueItem(id)
        coreDownloadManager.cancel(item?.id ?: resolveChapterUrl(id))
    }

    override fun pauseAll() {
        coreDownloadManager.pauseAll()
    }

    override fun resumeAll() {
        coreDownloadManager.resumeAll()
    }

    override fun retry(id: String) {
        val item = findCoreQueueItem(id) ?: return
        coreDownloadManager.retry(item.id)
    }

    override fun clearCompleted() {
        _completedDownloads.value = emptyList()
        persistCompleted(emptyList())
        refreshStorageInfo()
    }

    override fun deleteDownloadedChapter(mangaUrl: String, chapterUrl: String) {
        downloadStorage.deleteChapter(chapterUrl)
        var removed = false
        _trackedBytesByChapter.update { current ->
            if (current.containsKey(chapterUrl)) {
                removed = true
                current - chapterUrl
            } else {
                current
            }
        }
        if (removed) {
            persistTrackedBytes()
        }
        val updatedCompleted = _completedDownloads.updateAndGet { list ->
            list.filterNot { it.chapter.url == chapterUrl }
        }
        persistCompleted(updatedCompleted)
        refreshStorageInfo()
    }

    override fun isChapterDownloaded(mangaUrl: String, chapterUrl: String): Boolean {
        return downloadStorage.isChapterDownloaded(chapterUrl)
    }

    override fun getChapterStatus(mangaUrl: String, chapterUrl: String): DownloadStatus? {
        val targetId = jobId(mangaUrl, chapterUrl)
        val active = coreDownloadManager.queue.value.firstOrNull {
            it.id == targetId || it.chapter.url == chapterUrl
        }
        if (active != null) {
            return DownloadStatus.valueOf(active.status.name)
        }
        if (downloadStorage.isChapterDownloaded(chapterUrl)) {
            return DownloadStatus.COMPLETED
        }
        return null
    }

    fun refreshStorageInfo() {
        storageRefreshScheduler.requestRefresh()
    }

    private fun loadPersistedCompleted(): List<DownloadJob> {
        val raw = keyValueStorage?.getString(KEY_COMPLETED_DOWNLOADS, "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        val parsed = runCatching { json.decodeFromString<List<PersistedCompletedDownload>>(raw) }
            .getOrDefault(emptyList())
        return parsed
            .filter { downloadStorage.isChapterDownloaded(it.chapter.url) }
            .map {
                DownloadJob(
                    id = it.id,
                    manga = it.manga,
                    chapter = it.chapter,
                    progress = 1f,
                    downloadedBytes = it.totalBytes,
                    totalBytes = it.totalBytes,
                    status = DownloadStatus.COMPLETED
                )
            }
    }

    private fun persistCompleted(jobs: List<DownloadJob>) {
        val store = keyValueStorage ?: return
        val serialized = jobs.map {
            PersistedCompletedDownload(
                id = it.id,
                manga = it.manga,
                chapter = it.chapter,
                totalBytes = it.totalBytes
            )
        }
        runCatching {
            store.putString(KEY_COMPLETED_DOWNLOADS, json.encodeToString(serialized))
        }
    }

    private fun loadPersistedTrackedBytes(): Map<String, Pair<Boolean, Long>> {
        val map = mutableMapOf<String, Pair<Boolean, Long>>()
        _completedDownloads.value.forEach { job ->
            map[job.chapter.url] = job.manga.isNovel to job.totalBytes.coerceAtLeast(0L)
        }
        val raw = keyValueStorage?.getString(KEY_TRACKED_CHAPTER_BYTES, "") ?: return map
        if (raw.isBlank()) return map
        val parsed = runCatching { json.decodeFromString<List<PersistedTrackedChapter>>(raw) }
            .getOrDefault(emptyList())
        parsed
            .filter { downloadStorage.isChapterDownloaded(it.chapterUrl) }
            .forEach { entry ->
                map[entry.chapterUrl] = entry.isNovel to entry.totalBytes.coerceAtLeast(0L)
            }
        return map
    }

    private fun persistTrackedBytes() {
        val store = keyValueStorage ?: return
        val serialized = _trackedBytesByChapter.value.entries.map { (url, info) ->
            PersistedTrackedChapter(
                chapterUrl = url,
                isNovel = info.first,
                totalBytes = info.second
            )
        }
        runCatching {
            store.putString(KEY_TRACKED_CHAPTER_BYTES, json.encodeToString(serialized))
        }
    }

    private suspend fun computeStorageInfo(): StorageInfo {
        val trackedSnapshot = _trackedBytesByChapter.value.values.toList()
        return withContext(ioDispatcher) {
            computeStorageInfoFromStats(
                stats = storageProvider?.getStorageStats(),
                downloadStorage = downloadStorage,
                trackedChapters = trackedSnapshot
            )
        }
    }

    private fun core.download.DownloadJob.toDownloadJob(): DownloadJob {
        return DownloadJob(
            id = id,
            manga = manga,
            chapter = chapter,
            progress = progress,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            speedBytesPerSec = speedBytesPerSec,
            etaSeconds = etaSeconds,
            status = DownloadStatus.valueOf(status.name),
            error = error
        )
    }

    private fun findCoreQueueItem(id: String): core.download.DownloadJob? {
        val chapterUrl = resolveChapterUrl(id)
        return coreDownloadManager.queue.value.firstOrNull {
            it.id == id || it.chapter.url == chapterUrl
        }
    }

    private fun jobId(mangaUrl: String, chapterUrl: String): String = "$mangaUrl::$chapterUrl"

    private fun resolveChapterUrl(id: String): String {
        val separatorIdx = id.indexOf("::")
        return if (separatorIdx >= 0) id.substring(separatorIdx + 2) else id
    }

    private companion object {
        const val KEY_COMPLETED_DOWNLOADS = "completed_downloads_v1"
        const val KEY_TRACKED_CHAPTER_BYTES = "tracked_chapter_bytes_v1"
    }
}
