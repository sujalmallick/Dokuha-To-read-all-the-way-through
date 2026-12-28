package core.reader

/**
 * Result of evaluating whether background prefetching should run for a chapter or page window.
 */
enum class PrefetchDecision {
    ALLOW,
    SKIP_DISABLED,
    SKIP_METERED_NETWORK,
    SKIP_ALREADY_DOWNLOADED
}

/**
 * Pure policy helpers for background chapter/page prefetching across manga, webtoon, and novel readers.
 */
object PrefetchPolicy {

    /**
     * Evaluates whether background prefetching is permitted right now.
     *
     * @param enabled True when prefetching is enabled (e.g. `readerPreloadPages > 0` for image readers).
     * @param preloadOnlyOnWifi User preference restricting background prefetching to unmetered Wi-Fi.
     * @param isUnmeteredWifi Current network state from `NetworkConnectivityProvider`.
     * @param isChapterDownloaded True if the target chapter is already available offline on disk.
     */
    fun evaluate(
        enabled: Boolean,
        preloadOnlyOnWifi: Boolean,
        isUnmeteredWifi: Boolean,
        isChapterDownloaded: Boolean
    ): PrefetchDecision = when {
        !enabled -> PrefetchDecision.SKIP_DISABLED
        isChapterDownloaded -> PrefetchDecision.SKIP_ALREADY_DOWNLOADED
        preloadOnlyOnWifi && !isUnmeteredWifi -> PrefetchDecision.SKIP_METERED_NETWORK
        else -> PrefetchDecision.ALLOW
    }

    /**
     * Convenience wrapper for manga/webtoon page prefetching gated by [preloadPages].
     */
    fun evaluateImagePrefetch(
        preloadPages: Int,
        preloadOnlyOnWifi: Boolean,
        isUnmeteredWifi: Boolean,
        isChapterDownloaded: Boolean
    ): PrefetchDecision = evaluate(
        enabled = preloadPages > 0,
        preloadOnlyOnWifi = preloadOnlyOnWifi,
        isUnmeteredWifi = isUnmeteredWifi,
        isChapterDownloaded = isChapterDownloaded
    )

    /**
     * Rejects empty, non-HTTP(S), or control-character-bearing URLs so background prefetching
     * never triggers local file, content, javascript, or header-injection requests.
     */
    fun isSafeHttpUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        val hasHttpScheme = trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        // Reject embedded whitespace or ASCII control characters (including CR/LF)
        return hasHttpScheme && trimmed.none { ch -> ch <= ' ' || ch == '\u007F' }
    }
}
