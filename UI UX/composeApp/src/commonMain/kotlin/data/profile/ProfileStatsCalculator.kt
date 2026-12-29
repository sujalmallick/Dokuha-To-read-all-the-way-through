package data.profile

import core.source.SourceManga
import data.mock.HistoryGroup
import data.mock.LibraryMangaStats
import data.settings.canonicalTitleKey

private const val MILLIS_PER_DAY = 86_400_000L
private const val SECONDS_THRESHOLD = 10_000_000_000L
private const val DEFAULT_HEATMAP_DAYS = 35
private const val MAX_TOP_TITLES = 3

data class HeatmapDay(
    val daysAgo: Int,
    val minutes: Int,
    val level: Int
)

data class MergedTitleTime(
    val canonicalKey: String,
    val displayTitle: String,
    val minutes: Int,
    val sourceCount: Int
)

data class ReadingInsights(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val activeDaysCount: Int = 0,
    val heatmap: List<HeatmapDay> = emptyList(),
    val topTitles: List<MergedTitleTime> = emptyList()
)

internal object ProfileStatsCalculator {

    fun computeReadingStats(
        libraryItems: List<SourceManga>,
        statsMap: Map<String, LibraryMangaStats>
    ): ReadingStats {
        val chaptersRead = statsMap.values.sumOf { it.readChapters }
        val hoursRead = (chaptersRead * 5f) / 60f
        return ReadingStats(
            chaptersRead = chaptersRead,
            titlesCount = libraryItems.size,
            hoursRead = hoursRead
        )
    }

    fun computeLibrarySummary(
        libraryItems: List<SourceManga>,
        statsMap: Map<String, LibraryMangaStats>
    ): LibrarySummary {
        var reading = 0
        var completed = 0
        var planToRead = 0
        libraryItems.forEach { manga ->
            val st = statsMap[manga.url]
            when {
                st == null || st.isUnread -> planToRead++
                st.isCompletedReading -> completed++
                else -> reading++
            }
        }
        return LibrarySummary(
            readingCount = reading,
            completedCount = completed,
            planToReadCount = planToRead
        )
    }

    fun computeWeeklyActivity(
        historyGroups: List<HistoryGroup>,
        nowMillis: Long
    ): List<DayReadingActivity> {
        val labels = listOf("6d", "5d", "4d", "3d", "2d", "Yest", "Today")
        val buckets = IntArray(7)
        val todayDay = nowMillis / MILLIS_PER_DAY

        historyGroups.asSequence()
            .flatMap { it.items.asSequence() }
            .forEach { item ->
                val raw = item.readAt
                if (raw <= 0L) return@forEach
                val readMillis = if (raw < SECONDS_THRESHOLD) raw * 1000L else raw
                val readDay = readMillis / MILLIS_PER_DAY
                val daysAgo = (todayDay - readDay).toInt()
                if (daysAgo in 0..6) {
                    val bucketIndex = 6 - daysAgo
                    val estimatedMinutes = maxOf(item.lastPageRead, 5)
                    buckets[bucketIndex] += estimatedMinutes
                }
            }

        return labels.mapIndexed { idx, label ->
            DayReadingActivity(dayLabel = label, minutes = buckets[idx])
        }
    }

    /**
     * Computes daily heatmap buckets (oldest -> today), current & longest streaks,
     * and reading time merged across alternate sources using [canonicalTitleKey].
     */
    fun computeReadingInsights(
        historyGroups: List<HistoryGroup>,
        nowMillis: Long,
        heatmapDays: Int = DEFAULT_HEATMAP_DAYS
    ): ReadingInsights {
        val windowDays = heatmapDays.coerceAtLeast(1)
        val todayDay = nowMillis / MILLIS_PER_DAY
        val minutesByDay = mutableMapOf<Long, Int>()
        val titleMinutes = mutableMapOf<String, Int>()
        val titleDisplay = mutableMapOf<String, String>()
        val titleSources = mutableMapOf<String, MutableSet<Long>>()

        historyGroups.asSequence()
            .flatMap { it.items.asSequence() }
            .mapNotNull { item ->
                val readDay = normalizeReadDay(item.readAt, todayDay)
                readDay?.let { it to item }
            }
            .forEach { (readDay, item) ->
                val estimatedMinutes = maxOf(item.lastPageRead, 5)
                minutesByDay[readDay] = (minutesByDay[readDay] ?: 0) + estimatedMinutes

                val key = canonicalTitleKey(item.manga.title, item.manga.isNovel)
                titleMinutes[key] = (titleMinutes[key] ?: 0) + estimatedMinutes
                titleDisplay.getOrPut(key) { item.manga.title }
                titleSources.getOrPut(key) { mutableSetOf() }.add(item.manga.sourceId)
            }

        val currentStreak = computeCurrentStreak(minutesByDay.keys, todayDay)
        val longestStreak = computeLongestStreak(minutesByDay.keys)
        val heatmapValues = ((windowDays - 1) downTo 0).map { daysAgo ->
            daysAgo to (minutesByDay[todayDay - daysAgo] ?: 0)
        }
        val peakMinutes = heatmapValues.maxOfOrNull { it.second } ?: 0
        val heatmap = heatmapValues.map { (daysAgo, minutes) ->
            HeatmapDay(
                daysAgo = daysAgo,
                minutes = minutes,
                level = computeIntensityLevel(minutes, peakMinutes)
            )
        }
        val topTitles = titleMinutes.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { titleDisplay[it.key].orEmpty().lowercase() }
            )
            .take(MAX_TOP_TITLES)
            .map { (key, mins) ->
                MergedTitleTime(
                    canonicalKey = key,
                    displayTitle = titleDisplay[key].orEmpty(),
                    minutes = mins,
                    sourceCount = titleSources[key]?.size ?: 1
                )
            }

        return ReadingInsights(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            activeDaysCount = minutesByDay.size,
            heatmap = heatmap,
            topTitles = topTitles
        )
    }

    private fun normalizeReadDay(raw: Long, todayDay: Long): Long? {
        if (raw <= 0L) return null
        val readMillis = if (raw < SECONDS_THRESHOLD) raw * 1000L else raw
        val readDay = readMillis / MILLIS_PER_DAY
        return readDay.takeIf { it <= todayDay }
    }

    private fun computeCurrentStreak(activeDays: Set<Long>, todayDay: Long): Int {
        val anchorDay = when {
            todayDay in activeDays -> todayDay
            (todayDay - 1L) in activeDays -> todayDay - 1L
            else -> return 0
        }
        var streak = 0
        var cursor = anchorDay
        while (cursor in activeDays) {
            streak++
            cursor--
        }
        return streak
    }

    private fun computeLongestStreak(activeDays: Set<Long>): Int {
        if (activeDays.isEmpty()) return 0
        val sorted = activeDays.sorted()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1L) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    private fun computeIntensityLevel(minutes: Int, peakMinutes: Int): Int = when {
        minutes <= 0 || peakMinutes <= 0 -> 0
        minutes * 4 <= peakMinutes -> 1
        minutes * 2 <= peakMinutes -> 2
        minutes * 4 <= peakMinutes * 3 -> 3
        else -> 4
    }
}
