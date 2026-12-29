package data.updates

import core.source.MangaStatus
import core.source.SourceManga
import kotlin.math.roundToInt

/**
 * Calculated release cadence and next-chapter estimate derived from chapter upload dates.
 */
data class ReleasePrediction(
    val estimatedReleaseAtMs: Long,
    val medianIntervalDays: Int,
    val sampleCount: Int,
    val lastUploadAtMs: Long
)

/**
 * A followed library title with an estimated upcoming release entry for the Updates -> Upcoming tab.
 */
data class UpcomingRelease(
    val manga: SourceManga,
    val prediction: ReleasePrediction
)

/**
 * Grouped section of upcoming releases displayed in the Upcoming calendar tab.
 */
data class UpcomingReleaseGroup(
    val title: String,
    val items: List<UpcomingRelease>
)

/**
 * Pure, KMP-safe helpers that estimate upcoming chapter release windows from historical
 * `date_upload` timestamps using the outlier-resistant median interval between distinct drops.
 */
object ReleaseSchedulePredictor {

    const val ONE_HOUR_MS = 3_600_000L
    const val ONE_DAY_MS = 24L * ONE_HOUR_MS
    private const val DROP_DEDUP_WINDOW_MS = 6L * ONE_HOUR_MS
    private const val MAX_DROP_SAMPLES = 12
    private const val MIN_DISTINCT_DROPS = 3
    private const val MIN_INTERVAL_DAYS = 1.0
    private const val MAX_INTERVAL_DAYS = 120.0
    private const val MIN_OVERDUE_CUTOFF_DAYS = 14L
    private const val FUTURE_CLOCK_TOLERANCE_MS = ONE_DAY_MS

    /**
     * Returns a [ReleasePrediction] for an ongoing (or unknown-status) title when at least
     * 3 distinct chapter drop timestamps exist with a median interval in `[1, 120]` days.
     */
    fun predictNextRelease(
        uploadTimestampsMs: List<Long>,
        nowMs: Long,
        status: MangaStatus = MangaStatus.ONGOING
    ): ReleasePrediction? {
        val maxValidTimestamp = nowMs + FUTURE_CLOCK_TOLERANCE_MS
        val distinctDrops = if (isPredictableStatus(status)) {
            val sortedDesc = uploadTimestampsMs
                .asSequence()
                .filter { it in 1L..maxValidTimestamp }
                .sortedDescending()
                .toList()
            collapseBatchDrops(sortedDesc).take(MAX_DROP_SAMPLES)
        } else {
            emptyList()
        }

        val intervalsMs = if (distinctDrops.size >= MIN_DISTINCT_DROPS) {
            buildList {
                for (i in 0 until distinctDrops.lastIndex) {
                    val delta = distinctDrops[i] - distinctDrops[i + 1]
                    if (delta > 0L) add(delta)
                }
            }.sorted()
        } else {
            emptyList()
        }

        return intervalsMs.takeIf { it.isNotEmpty() }?.let { sortedIntervals ->
            val medianIntervalMs = computeMedianLong(sortedIntervals)
            val medianIntervalDaysFloat = medianIntervalMs.toDouble() / ONE_DAY_MS.toDouble()
            val isOutOfRange = medianIntervalDaysFloat < MIN_INTERVAL_DAYS || medianIntervalDaysFloat > MAX_INTERVAL_DAYS
            val lastUpload = distinctDrops.first()
            val estimatedAt = lastUpload + medianIntervalMs
            val maxOverdueMs = maxOf(medianIntervalMs, MIN_OVERDUE_CUTOFF_DAYS * ONE_DAY_MS)
            val isStaleHiatus = nowMs - estimatedAt > maxOverdueMs

            if (isOutOfRange || isStaleHiatus) {
                null
            } else {
                ReleasePrediction(
                    estimatedReleaseAtMs = estimatedAt,
                    medianIntervalDays = medianIntervalDaysFloat.roundToInt().coerceAtLeast(1),
                    sampleCount = distinctDrops.size,
                    lastUploadAtMs = lastUpload
                )
            }
        }
    }

    /**
     * Groups upcoming releases into time-horizon buckets ordered by soonest estimated release.
     */
    fun groupUpcomingReleases(
        entries: List<UpcomingRelease>,
        nowMs: Long
    ): List<UpcomingReleaseGroup> {
        if (entries.isEmpty()) return emptyList()
        val sorted = entries.sortedWith(
            compareBy<UpcomingRelease> { it.prediction.estimatedReleaseAtMs }
                .thenBy { it.manga.title.lowercase() }
        )
        val dueSoon = mutableListOf<UpcomingRelease>()
        val thisWeek = mutableListOf<UpcomingRelease>()
        val nextTwoWeeks = mutableListOf<UpcomingRelease>()
        val later = mutableListOf<UpcomingRelease>()

        for (entry in sorted) {
            val deltaDays = (entry.prediction.estimatedReleaseAtMs - nowMs).toDouble() / ONE_DAY_MS.toDouble()
            when {
                deltaDays <= 1.0 -> dueSoon.add(entry)
                deltaDays <= 7.0 -> thisWeek.add(entry)
                deltaDays <= 14.0 -> nextTwoWeeks.add(entry)
                else -> later.add(entry)
            }
        }

        return buildList {
            if (dueSoon.isNotEmpty()) add(UpcomingReleaseGroup("Due soon", dueSoon))
            if (thisWeek.isNotEmpty()) add(UpcomingReleaseGroup("This week", thisWeek))
            if (nextTwoWeeks.isNotEmpty()) add(UpcomingReleaseGroup("Next 2 weeks", nextTwoWeeks))
            if (later.isNotEmpty()) add(UpcomingReleaseGroup("Later", later))
        }
    }

    fun formatEstimatedReleaseLabel(estimatedReleaseAtMs: Long, nowMs: Long): String {
        val diffMs = estimatedReleaseAtMs - nowMs
        val days = (diffMs.toDouble() / ONE_DAY_MS.toDouble()).roundToInt()
        return when {
            days < 0 -> "Overdue ${-days}d"
            days == 0 -> "Due today"
            days == 1 -> "Tomorrow"
            days < 14 -> "In ${days}d"
            else -> "In ${days / 7}w"
        }
    }

    fun formatCadenceLabel(medianIntervalDays: Int): String = when (medianIntervalDays) {
        1 -> "Daily"
        in 6..8 -> "Weekly"
        in 13..15 -> "Biweekly"
        in 27..33 -> "Monthly"
        else -> "Every ${medianIntervalDays}d"
    }

    private fun isPredictableStatus(status: MangaStatus): Boolean =
        status == MangaStatus.ONGOING || status == MangaStatus.UNKNOWN

    /**
     * Collapses multi-chapter drops uploaded within [DROP_DEDUP_WINDOW_MS] into one drop
     * so simultaneous batch uploads don't artificially shrink the predicted interval.
     */
    private fun collapseBatchDrops(sortedDesc: List<Long>): List<Long> {
        val result = mutableListOf<Long>()
        for (ts in sortedDesc) {
            val previous = result.lastOrNull()
            if (previous == null || previous - ts > DROP_DEDUP_WINDOW_MS) {
                result.add(ts)
            }
        }
        return result
    }

    private fun computeMedianLong(sortedAsc: List<Long>): Long {
        val mid = sortedAsc.size / 2
        return if (sortedAsc.size % 2 == 1) {
            sortedAsc[mid]
        } else {
            (sortedAsc[mid - 1] + sortedAsc[mid]) / 2L
        }
    }
}
