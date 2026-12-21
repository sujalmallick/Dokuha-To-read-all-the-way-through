package core.download

import android.content.Context
import core.source.SourcePage
import data.settings.SettingsRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class AndroidDownloadManifest(
    val chapterUrl: String,
    val pageCount: Int,
    val fileNames: List<String>,
    val complete: Boolean = true
)

@Serializable
private data class AndroidNovelSavedData(
    val title: String,
    val content: String
)

class AndroidDownloadStorage(
    private val context: Context,
    private val settingsRepository: SettingsRepository? = null
) : DownloadStorage {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val chapterLocks = ConcurrentHashMap<String, Any>()

    private fun chapterLock(chapterUrl: String): Any =
        chapterLocks.getOrPut(chapterDirName(chapterUrl)) { Any() }

    private fun rootForLocation(location: String?): File = when (location) {
        DownloadLocationPresets.CACHE -> File(context.cacheDir, "downloads")
        DownloadLocationPresets.EXTERNAL -> File(context.getExternalFilesDir(null) ?: context.filesDir, "downloads")
        else -> File(context.filesDir, "downloads")
    }

    private fun activeRoot(): File = rootForLocation(settingsRepository?.downloadLocation?.value)

    private fun allRoots(): List<File> =
        (listOf(activeRoot()) + DownloadLocationPresets.all.map(::rootForLocation))
            .distinctBy { it.absolutePath }

    private fun chapterDirName(chapterUrl: String): String {
        val safeName = chapterUrl.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(50)
        val hash = (chapterUrl.hashCode() and 0x7FFFFFFF).toString(16)
        return "${safeName}_$hash"
    }

    private fun getChapterDir(chapterUrl: String): File {
        val dirName = chapterDirName(chapterUrl)
        return File(activeRoot(), dirName)
    }

    private fun findExistingChapterDir(chapterUrl: String): File? {
        val dirName = chapterDirName(chapterUrl)
        return allRoots().map { File(it, dirName) }.firstOrNull { dir ->
            dir.exists() && (File(dir, "manifest.json").exists() || File(dir, "novel.json").exists())
        }
    }

    override fun savePageImage(chapterUrl: String, pageIndex: Int, data: ByteArray): String {
        require(data.isNotEmpty()) { "Cannot save empty page image for $chapterUrl page $pageIndex" }
        val dir = getChapterDir(chapterUrl).apply { mkdirs() }
        val ext = detectImageExtension(data)
        val fileName = "$pageIndex.$ext"
        val file = File(dir, fileName)
        file.writeBytes(data)

        val manifestFile = File(dir, "manifest.json")
        synchronized(chapterLock(chapterUrl)) {
            val currentManifest = if (manifestFile.exists()) {
                try { json.decodeFromString<AndroidDownloadManifest>(manifestFile.readText()) } catch (_: Exception) { null }
            } else null

            val files = (currentManifest?.fileNames?.toMutableSet() ?: mutableSetOf()).apply { add(fileName) }
            val manifest = AndroidDownloadManifest(
                chapterUrl = chapterUrl,
                pageCount = files.size,
                fileNames = files.sortedBy { it.substringBefore('.').toIntOrNull() ?: 0 },
                complete = currentManifest?.complete ?: false
            )
            writeManifestAtomically(dir, manifestFile, manifest)
        }

        return "file://${file.absolutePath}"
    }

    override fun markChapterComplete(chapterUrl: String, expectedPageCount: Int) {
        val dir = findExistingChapterDir(chapterUrl) ?: getChapterDir(chapterUrl)
        val manifestFile = File(dir, "manifest.json")
        if (!manifestFile.exists()) return
        synchronized(chapterLock(chapterUrl)) {
            val currentManifest = try {
                json.decodeFromString<AndroidDownloadManifest>(manifestFile.readText())
            } catch (_: Exception) {
                return
            }
            val updated = currentManifest.copy(
                pageCount = maxOf(expectedPageCount, currentManifest.fileNames.size),
                complete = true
            )
            writeManifestAtomically(dir, manifestFile, updated)
        }
    }

    private fun writeManifestAtomically(dir: File, manifestFile: File, manifest: AndroidDownloadManifest) {
        val tmpFile = File(dir, "manifest.json.tmp")
        tmpFile.writeText(json.encodeToString(manifest))
        if (!tmpFile.renameTo(manifestFile)) {
            manifestFile.writeText(json.encodeToString(manifest))
            tmpFile.delete()
        }
    }

    override fun saveNovelContent(chapterUrl: String, title: String, content: String): String {
        val dir = getChapterDir(chapterUrl).apply { mkdirs() }
        val file = File(dir, "novel.json")
        val data = AndroidNovelSavedData(title = title, content = content)
        file.writeText(json.encodeToString(data))
        return "file://${file.absolutePath}"
    }

    override fun getDownloadedPages(chapterUrl: String): List<SourcePage>? {
        val dir = findExistingChapterDir(chapterUrl) ?: return null
        val manifestFile = File(dir, "manifest.json")
        if (!manifestFile.exists()) return null
        return try {
            val manifest = json.decodeFromString<AndroidDownloadManifest>(manifestFile.readText())
            if (!manifest.complete) return null
            val validPages = manifest.fileNames.mapNotNull { fileName ->
                val file = File(dir, fileName)
                if (!file.exists() || file.length() <= 0L) return@mapNotNull null
                val fileUri = "file://${file.absolutePath}"
                SourcePage(
                    index = 0,
                    url = fileUri,
                    imageUrl = fileUri
                )
            }.mapIndexed { index, page ->
                page.copy(index = index + 1)
            }
            if (validPages.isEmpty() || validPages.size < manifest.pageCount) null else validPages
        } catch (_: Exception) {
            null
        }
    }

    override fun getDownloadedNovel(chapterUrl: String): Pair<String, String>? {
        val dir = findExistingChapterDir(chapterUrl) ?: return null
        val file = File(dir, "novel.json")
        if (!file.exists()) return null
        return try {
            val data = json.decodeFromString<AndroidNovelSavedData>(file.readText())
            Pair(data.title, data.content)
        } catch (_: Exception) {
            null
        }
    }

    override fun isChapterDownloaded(chapterUrl: String): Boolean {
        val dir = findExistingChapterDir(chapterUrl) ?: return false
        if (File(dir, "novel.json").exists()) return true
        return getDownloadedPages(chapterUrl) != null
    }

    override fun deleteChapter(chapterUrl: String): Boolean {
        val dirName = chapterDirName(chapterUrl)
        return synchronized(chapterLock(chapterUrl)) {
            var deleted = false
            for (r in allRoots()) {
                val dir = File(r, dirName)
                if (dir.exists() && dir.deleteRecursively()) {
                    deleted = true
                }
            }
            deleted
        }
    }

    override fun getStorageBreakdown(): DownloadStorageBreakdown {
        var totalBytes = 0L
        for (r in allRoots()) {
            if (r.exists()) {
                r.walkTopDown().filter { it.isFile }.forEach { totalBytes += it.length() }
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
