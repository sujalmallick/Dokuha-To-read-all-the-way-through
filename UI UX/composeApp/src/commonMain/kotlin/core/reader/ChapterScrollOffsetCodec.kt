package core.reader

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal const val MAX_SAVED_SCROLL_OFFSETS = 100
internal const val MAX_SAVED_SCROLL_OFFSET_PX = 20_000
internal const val MAX_SCROLL_OFFSET_KEY_LENGTH = 512

@Serializable
internal data class SavedChapterOffsetEntry(
    val chapterUrl: String,
    val pageIndex: Int,
    val offsetPx: Int
)

/**
 * Bounded LRU codec for persisting intra-page webtoon scroll offsets across chapter reopen.
 * Encoded as a JSON array ordered from oldest to most recently updated so LRU ordering
 * stays deterministic across JVM and Kotlin/Native.
 */
internal object ChapterScrollOffsetCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    fun decode(raw: String): List<SavedChapterOffsetEntry> {
        if (raw.isBlank()) return emptyList()
        val parsed = runCatching {
            json.decodeFromString<List<SavedChapterOffsetEntry>>(raw)
        }.getOrNull().orEmpty()
        return parsed
            .filter { isValidKey(it.chapterUrl) }
            .map { entry ->
                entry.copy(
                    chapterUrl = entry.chapterUrl.trim(),
                    pageIndex = entry.pageIndex.coerceAtLeast(0),
                    offsetPx = entry.offsetPx.coerceIn(0, MAX_SAVED_SCROLL_OFFSET_PX)
                )
            }
            .takeLast(MAX_SAVED_SCROLL_OFFSETS)
    }

    fun encode(entries: List<SavedChapterOffsetEntry>): String =
        json.encodeToString(entries.takeLast(MAX_SAVED_SCROLL_OFFSETS))

    fun put(
        entries: List<SavedChapterOffsetEntry>,
        chapterUrl: String,
        pageIndex: Int,
        offsetPx: Int,
        maxEntries: Int = MAX_SAVED_SCROLL_OFFSETS
    ): List<SavedChapterOffsetEntry> {
        val key = chapterUrl.trim()
        val safeMax = maxEntries.coerceAtLeast(1)
        val filtered = entries.filterNot { it.chapterUrl == key }
        val safeOffset = offsetPx.coerceIn(0, MAX_SAVED_SCROLL_OFFSET_PX)
        val updated = if (!isValidKey(key)) {
            entries
        } else if (safeOffset == 0 && pageIndex <= 0) {
            filtered
        } else {
            filtered + SavedChapterOffsetEntry(
                chapterUrl = key,
                pageIndex = pageIndex.coerceAtLeast(0),
                offsetPx = safeOffset
            )
        }
        return updated.takeLast(safeMax)
    }

    fun getOffsetPx(
        entries: List<SavedChapterOffsetEntry>,
        chapterUrl: String,
        expectedPageIndex: Int
    ): Int {
        val key = chapterUrl.trim()
        if (!isValidKey(key) || expectedPageIndex < 0) return 0
        val entry = entries.lastOrNull { it.chapterUrl == key }
        return if (entry != null && entry.pageIndex == expectedPageIndex) {
            entry.offsetPx.coerceIn(0, MAX_SAVED_SCROLL_OFFSET_PX)
        } else {
            0
        }
    }

    private fun isValidKey(rawKey: String): Boolean {
        val trimmed = rawKey.trim()
        return trimmed.isNotEmpty() && trimmed.length <= MAX_SCROLL_OFFSET_KEY_LENGTH
    }
}
