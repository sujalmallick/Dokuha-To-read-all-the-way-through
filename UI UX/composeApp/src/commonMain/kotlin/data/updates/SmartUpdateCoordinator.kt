package data.updates

import core.source.SourceManga

/**
 * Snapshot of a failed library refresh attempt for diagnostics and one-tap retry.
 * Only sanitized, short user-facing reasons are stored (no stack traces, URLs, or headers).
 */
data class UpdateErrorEntry(
    val manga: SourceManga,
    val reason: String,
    val failedAtMs: Long
)

/**
 * Pure helpers for Phase 3.1 smart library updates (source ordering, filtered updates,
 * unread-first batch actions, and safe error formatting).
 */
object SmartUpdateCoordinator {

    private const val MAX_REASON_LENGTH = 120

    /**
     * Filters [mangas] down to [targetMangaUrls] when provided, preserving original order.
     * Returns all [mangas] when [targetMangaUrls] is null.
     */
    fun filterLibraryForUpdate(
        mangas: List<SourceManga>,
        targetMangaUrls: Set<String>?
    ): List<SourceManga> = if (targetMangaUrls == null) {
        mangas
    } else {
        mangas.filter { it.url in targetMangaUrls }
    }

    /**
     * Orders library titles so sources with the most library titles refresh first,
     * minimizing cold source round-trips and delivering updates sooner.
     * Ties are broken deterministically by `sourceId` then lowercase title.
     */
    fun orderLibraryForSmartUpdates(mangas: List<SourceManga>): List<SourceManga> {
        if (mangas.size <= 1) return mangas
        val countsBySource = mangas.groupingBy { it.sourceId }.eachCount()
        return mangas.sortedWith(
            compareByDescending<SourceManga> { countsBySource[it.sourceId] ?: 0 }
                .thenBy { it.sourceId }
                .thenBy { it.title.lowercase() }
        )
    }

    /**
     * Formats an update error into a concise, safe message without leaking stack traces,
     * credentials, query strings, or full URLs.
     */
    fun sanitizeErrorReason(error: Throwable?): String {
        val raw = error?.message?.trim().orEmpty()
        val fallback = error?.let { it::class.simpleName } ?: "Source refresh failed"
        val cleaned = if (raw.isEmpty()) {
            fallback
        } else {
            raw.lineSequence()
                .firstOrNull()
                .orEmpty()
                .replace(Regex("https?://\\S+", RegexOption.IGNORE_CASE), "[url]")
                .trim()
                .ifEmpty { fallback }
        }
        return if (cleaned.length > MAX_REASON_LENGTH) {
            cleaned.take(MAX_REASON_LENGTH - 1) + "…"
        } else {
            cleaned
        }
    }

    /**
     * Merges newly observed [newErrors] with [existingErrors], removing entries for any
     * [succeededUrls] so successful retries automatically clear stale diagnostics.
     */
    fun mergeUpdateErrors(
        existingErrors: List<UpdateErrorEntry>,
        succeededUrls: Set<String>,
        newErrors: List<UpdateErrorEntry>
    ): List<UpdateErrorEntry> {
        val byUrl = LinkedHashMap<String, UpdateErrorEntry>()
        for (entry in existingErrors) {
            if (entry.manga.url !in succeededUrls) {
                byUrl[entry.manga.url] = entry
            }
        }
        for (entry in newErrors) {
            byUrl[entry.manga.url] = entry
        }
        return byUrl.values.toList()
    }
}
