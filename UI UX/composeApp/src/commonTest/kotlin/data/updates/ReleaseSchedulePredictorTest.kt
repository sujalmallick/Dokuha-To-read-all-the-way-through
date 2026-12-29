package data.updates

import core.source.MangaStatus
import core.source.SourceManga
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReleaseSchedulePredictorTest {

    private val day = ReleaseSchedulePredictor.ONE_DAY_MS
    private val hour = ReleaseSchedulePredictor.ONE_HOUR_MS
    private val now = 1_767_000_000_000L

    private fun manga(url: String, title: String) = SourceManga(
        url = url,
        title = title,
        status = MangaStatus.ONGOING
    )

    @Test
    fun predictsWeeklyCadenceAndIgnoresBatchUploads() {
        // 4 weekly drops where drop 1 contains two chapters uploaded 2 hours apart
        val timestamps = listOf(
            now - 3 * day,
            now - 3 * day - 2 * hour,
            now - 10 * day,
            now - 17 * day,
            now - 24 * day
        )

        val prediction = ReleaseSchedulePredictor.predictNextRelease(timestamps, now, MangaStatus.ONGOING)
        assertNotNull(prediction)
        assertEquals(7, prediction.medianIntervalDays)
        assertEquals(4, prediction.sampleCount)
        assertEquals(now + 4 * day, prediction.estimatedReleaseAtMs)
        assertEquals("Weekly", ReleaseSchedulePredictor.formatCadenceLabel(prediction.medianIntervalDays))
        assertEquals("In 4d", ReleaseSchedulePredictor.formatEstimatedReleaseLabel(prediction.estimatedReleaseAtMs, now))
    }

    @Test
    fun medianResistsHiatusOutlier() {
        // Weekly series with one 45-day break should still predict weekly
        val timestamps = listOf(
            now - 2 * day,
            now - 9 * day,
            now - 16 * day,
            now - 61 * day,
            now - 68 * day
        )

        val prediction = ReleaseSchedulePredictor.predictNextRelease(timestamps, now, MangaStatus.ONGOING)
        assertNotNull(prediction)
        assertEquals(7, prediction.medianIntervalDays)
        assertEquals(now + 5 * day, prediction.estimatedReleaseAtMs)
    }

    @Test
    fun rejectsNonOngoingInsufficientGarbageAndStaleTitles() {
        val weekly = listOf(now - 2 * day, now - 9 * day, now - 16 * day)

        assertNull(ReleaseSchedulePredictor.predictNextRelease(weekly, now, MangaStatus.COMPLETED))
        assertNull(ReleaseSchedulePredictor.predictNextRelease(weekly, now, MangaStatus.ON_HIATUS))
        assertNull(ReleaseSchedulePredictor.predictNextRelease(weekly, now, MangaStatus.CANCELLED))

        // Fewer than 3 distinct drops
        assertNull(ReleaseSchedulePredictor.predictNextRelease(emptyList(), now))
        assertNull(ReleaseSchedulePredictor.predictNextRelease(listOf(now - day, now - 8 * day), now))

        // Zero and far-future timestamps filtered out
        assertNull(ReleaseSchedulePredictor.predictNextRelease(listOf(0L, now + 10 * day, now - day), now))

        // Stale overdue hiatus (> max(interval, 14 days) overdue)
        val staleWeekly = listOf(now - 30 * day, now - 37 * day, now - 44 * day)
        assertNull(ReleaseSchedulePredictor.predictNextRelease(staleWeekly, now, MangaStatus.ONGOING))
    }

    @Test
    fun groupsUpcomingReleasesIntoExpectedBuckets() {
        val entries = listOf(
            UpcomingRelease(manga("a", "Later Title"), ReleasePrediction(now + 20 * day, 30, 4, now - 10 * day)),
            UpcomingRelease(manga("b", "Tomorrow Title"), ReleasePrediction(now + day, 7, 5, now - 6 * day)),
            UpcomingRelease(manga("c", "Next Week Title"), ReleasePrediction(now + 10 * day, 14, 4, now - 4 * day)),
            UpcomingRelease(manga("d", "This Week Title"), ReleasePrediction(now + 4 * day, 7, 6, now - 3 * day))
        )

        val groups = ReleaseSchedulePredictor.groupUpcomingReleases(entries, now)
        assertEquals(listOf("Due soon", "This week", "Next 2 weeks", "Later"), groups.map { it.title })
        assertEquals(listOf("b"), groups[0].items.map { it.manga.url })
        assertEquals(listOf("d"), groups[1].items.map { it.manga.url })
        assertEquals(listOf("c"), groups[2].items.map { it.manga.url })
        assertEquals(listOf("a"), groups[3].items.map { it.manga.url })
        assertTrue(ReleaseSchedulePredictor.groupUpcomingReleases(emptyList(), now).isEmpty())
    }

    @Test
    fun formatsCadenceAndEtaLabels() {
        assertEquals("Daily", ReleaseSchedulePredictor.formatCadenceLabel(1))
        assertEquals("Every 4d", ReleaseSchedulePredictor.formatCadenceLabel(4))
        assertEquals("Weekly", ReleaseSchedulePredictor.formatCadenceLabel(7))
        assertEquals("Biweekly", ReleaseSchedulePredictor.formatCadenceLabel(14))
        assertEquals("Monthly", ReleaseSchedulePredictor.formatCadenceLabel(30))

        assertEquals("Overdue 2d", ReleaseSchedulePredictor.formatEstimatedReleaseLabel(now - 2 * day, now))
        assertEquals("Due today", ReleaseSchedulePredictor.formatEstimatedReleaseLabel(now, now))
        assertEquals("Tomorrow", ReleaseSchedulePredictor.formatEstimatedReleaseLabel(now + day, now))
        assertEquals("In 5d", ReleaseSchedulePredictor.formatEstimatedReleaseLabel(now + 5 * day, now))
        assertEquals("In 3w", ReleaseSchedulePredictor.formatEstimatedReleaseLabel(now + 21 * day, now))
    }
}
