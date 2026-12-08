package data.download

import core.source.SourceChapter
import core.source.SourceManga
import core.source.StorageInfo
import kotlinx.coroutines.flow.StateFlow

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
    val error: String? = null
) {
    val isPaused: Boolean get() = status == DownloadStatus.PAUSED
    val isCompleted: Boolean get() = status == DownloadStatus.COMPLETED
    val isDownloading: Boolean get() = status == DownloadStatus.DOWNLOADING
}

interface DownloadManager {
    val queue: StateFlow<List<DownloadJob>>
    val completedDownloads: StateFlow<List<DownloadJob>>
    val storageInfo: StateFlow<StorageInfo>

    fun enqueue(manga: SourceManga, chapters: List<SourceChapter>)
    fun pause(id: String)
    fun resume(id: String)
    fun cancel(id: String)
    fun pauseAll()
    fun resumeAll()
    fun retry(id: String)
    fun clearCompleted()
    fun deleteDownloadedChapter(mangaUrl: String, chapterUrl: String)
    fun isChapterDownloaded(mangaUrl: String, chapterUrl: String): Boolean
    fun getChapterStatus(mangaUrl: String, chapterUrl: String): DownloadStatus?
}
