package data.profile

import core.source.SourceManga
import data.mock.HistoryGroup
import data.mock.LibraryMangaStats

private const val MILLIS_PER_DAY = 86_400_000L
private const val SECONDS_THRESHOLD = 10_000_000_000L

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
}
