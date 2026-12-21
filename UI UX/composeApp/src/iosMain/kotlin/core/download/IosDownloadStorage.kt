package core.download

import core.source.SourcePage
import data.settings.SettingsRepository
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLock
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

@Serializable
private data class IosDownloadManifest(
    val chapterUrl: String,
    val pageCount: Int,
    val fileNames: List<String>,
    val complete: Boolean = true
)

@Serializable
private data class IosNovelSavedData(
    val title: String,
    val content: String
)

/**
 * Persistent iOS DownloadStorage backed by Okio FileSystem.SYSTEM inside the app's
 * NSDocumentDirectory/downloads directory.
 */
@OptIn(ExperimentalForeignApi::class)
class IosDownloadStorage(
    private val settingsRepository: SettingsRepository? = null
) : DownloadStorage {
    private val fileSystem = FileSystem.SYSTEM
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val locksGuard = NSLock()
    private val chapterLocks = mutableMapOf<String, NSLock>()

    private fun chapterLock(chapterUrl: String): NSLock {
        val key = chapterDirName(chapterUrl)
        locksGuard.lock()
        return try {
            chapterLocks.getOrPut(key) { NSLock() }
        } finally {
            locksGuard.unlock()
        }
    }

    private fun rootForLocation(location: String?): Path {
        val dirType = if (location == DownloadLocationPresets.CACHE) NSCachesDirectory else NSDocumentDirectory
        val url = NSFileManager.defaultManager.URLsForDirectory(
            dirType,
            NSUserDomainMask
        ).firstOrNull() as? NSURL
        val basePath = url?.path ?: "/tmp"
        val downloadsPath = "$basePath/downloads".toPath()
        fileSystem.createDirectories(downloadsPath)
        return downloadsPath
    }

    private fun activeRoot(): Path = rootForLocation(settingsRepository?.downloadLocation?.value)

    private fun allRoots(): List<Path> =
        (listOf(activeRoot()) + listOf(
            DownloadLocationPresets.INTERNAL,
            DownloadLocationPresets.CACHE
        ).map(::rootForLocation))
            .distinctBy { it.toString() }

    private fun chapterDirName(chapterUrl: String): String {
        val safeName = chapterUrl.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(50)
        val hash = (chapterUrl.hashCode() and 0x7FFFFFFF).toString(16)
        return "${safeName}_$hash"
    }

    private fun getChapterDir(chapterUrl: String): Path {
        return activeRoot() / chapterDirName(chapterUrl)
    }

    private fun findExistingChapterDir(chapterUrl: String): Path? {
        val dirName = chapterDirName(chapterUrl)
        return allRoots().map { it / dirName }.firstOrNull { dir ->
            fileSystem.exists(dir / "manifest.json") || fileSystem.exists(dir / "novel.json")
        }
    }

    override fun savePageImage(chapterUrl: String, pageIndex: Int, data: ByteArray): String {
        require(data.isNotEmpty()) { "Cannot save empty page image for $chapterUrl page $pageIndex" }
        val dir = getChapterDir(chapterUrl)
        fileSystem.createDirectories(dir)
        val ext = detectImageExtension(data)
        val fileName = "$pageIndex.$ext"
        val filePath = dir / fileName
        fileSystem.write(filePath) {
            write(data)
        }

        val manifestPath = dir / "manifest.json"
        val lock = chapterLock(chapterUrl)
        lock.lock()
        try {
            val currentManifest = if (fileSystem.exists(manifestPath)) {
                runCatching {
                    val raw = fileSystem.read(manifestPath) { readUtf8() }
                    json.decodeFromString<IosDownloadManifest>(raw)
                }.getOrNull()
            } else null

            val files = (currentManifest?.fileNames?.toMutableSet() ?: mutableSetOf()).apply { add(fileName) }
            val manifest = IosDownloadManifest(
                chapterUrl = chapterUrl,
                pageCount = files.size,
                fileNames = files.sortedBy { it.substringBefore('.').toIntOrNull() ?: 0 },
                complete = currentManifest?.complete ?: false
            )
            val tmpPath = dir / "manifest.json.tmp"
            fileSystem.write(tmpPath) {
                writeUtf8(json.encodeToString(manifest))
            }
            fileSystem.atomicMove(tmpPath, manifestPath)
        } finally {
            lock.unlock()
        }

        return "file://$filePath"
    }

    override fun markChapterComplete(chapterUrl: String, expectedPageCount: Int) {
        val dir = findExistingChapterDir(chapterUrl) ?: getChapterDir(chapterUrl)
        val manifestPath = dir / "manifest.json"
        if (!fileSystem.exists(manifestPath)) return
        val lock = chapterLock(chapterUrl)
        lock.lock()
        try {
            val currentManifest = runCatching {
                val raw = fileSystem.read(manifestPath) { readUtf8() }
                json.decodeFromString<IosDownloadManifest>(raw)
            }.getOrNull() ?: return
            val updated = currentManifest.copy(
                pageCount = maxOf(expectedPageCount, currentManifest.fileNames.size),
                complete = true
            )
            val tmpPath = dir / "manifest.json.tmp"
            fileSystem.write(tmpPath) {
                writeUtf8(json.encodeToString(updated))
            }
            fileSystem.atomicMove(tmpPath, manifestPath)
        } finally {
            lock.unlock()
        }
    }

    override fun saveNovelContent(chapterUrl: String, title: String, content: String): String {
        val dir = getChapterDir(chapterUrl)
        fileSystem.createDirectories(dir)
        val novelPath = dir / "novel.json"
        val data = IosNovelSavedData(title = title, content = content)
        fileSystem.write(novelPath) {
            writeUtf8(json.encodeToString(data))
        }
        return "file://$novelPath"
    }

    override fun getDownloadedPages(chapterUrl: String): List<SourcePage>? {
        val dir = findExistingChapterDir(chapterUrl) ?: return null
        val manifestPath = dir / "manifest.json"
        if (!fileSystem.exists(manifestPath)) return null
        return runCatching {
            val raw = fileSystem.read(manifestPath) { readUtf8() }
            val manifest = json.decodeFromString<IosDownloadManifest>(raw)
            if (!manifest.complete) return null
            val validPages = manifest.fileNames.mapNotNull { fileName ->
                val filePath = dir / fileName
                val size = fileSystem.metadataOrNull(filePath)?.size ?: 0L
                if (!fileSystem.exists(filePath) || size <= 0L) return@mapNotNull null
                val uri = "file://$filePath"
                SourcePage(
                    index = 0,
                    url = uri,
                    imageUrl = uri
                )
            }.mapIndexed { index, page ->
                page.copy(index = index + 1)
            }
            if (validPages.isEmpty() || validPages.size < manifest.pageCount) null else validPages
        }.getOrNull()
    }

    override fun getDownloadedNovel(chapterUrl: String): Pair<String, String>? {
        val dir = findExistingChapterDir(chapterUrl) ?: return null
        val novelPath = dir / "novel.json"
        if (!fileSystem.exists(novelPath)) return null
        return runCatching {
            val raw = fileSystem.read(novelPath) { readUtf8() }
            val data = json.decodeFromString<IosNovelSavedData>(raw)
            Pair(data.title, data.content)
        }.getOrNull()
    }

    override fun isChapterDownloaded(chapterUrl: String): Boolean {
        val dir = findExistingChapterDir(chapterUrl) ?: return false
        if (fileSystem.exists(dir / "novel.json")) return true
        return getDownloadedPages(chapterUrl) != null
    }

    override fun deleteChapter(chapterUrl: String): Boolean {
        val dirName = chapterDirName(chapterUrl)
        val lock = chapterLock(chapterUrl)
        lock.lock()
        return try {
            var deleted = false
            for (r in allRoots()) {
                val dir = r / dirName
                if (fileSystem.exists(dir)) {
                    fileSystem.deleteRecursively(dir)
                    deleted = true
                }
            }
            deleted
        } finally {
            lock.unlock()
        }
    }

    override fun getStorageBreakdown(): DownloadStorageBreakdown {
        var totalBytes = 0L
        for (r in allRoots()) {
            if (fileSystem.exists(r)) {
                runCatching {
                    fileSystem.listRecursively(r).forEach { path ->
                        val meta = fileSystem.metadataOrNull(path)
                        if (meta?.isRegularFile == true) {
                            totalBytes += meta.size ?: 0L
                        }
                    }
                }
            }
        }
        val usedMb = totalBytes / (1024f * 1024f)
        val usedGb = totalBytes / (1024f * 1024f * 1024f)
        return DownloadStorageBreakdown(
            totalGb = 64f,
            usedGb = usedGb,
            mangaMb = usedMb * 0.8f,
            manhwaMb = 0f,
            novelsMb = usedMb * 0.2f,
            othersMb = 0f
        )
    }
}
