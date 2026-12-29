package data.profile

import core.source.SourceChapter
import core.source.SourceManga
import data.mock.HistoryGroup
import data.mock.HistoryItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReadingInsightsCalculatorTest {

    private val day = 86_400_000L
    private val now = 20_000L * day + 3_600_000L
    private val ch = SourceChapter(url = "ch/1", name = "Ch 1", chapterNumber = 1f)

    private fun manga(url: String, title: String, sourceId: Long = 1L, isNovel: Boolean = false) =
        SourceManga(url = url, title = title, sourceId = sourceId, isNovel = isNovel)

    @Test
    fun computesCurrentAndLongestStreaksWithYesterdayGrace() {
        val m = manga("m/1", "Berserk")
        val items = listOf(
            // Current streak of 3 days ending yesterday (grace rule)
            HistoryItem(1L, m, ch, readAt = now - 1 * day, lastPageRead = 20),
            HistoryItem(2L, m, ch, readAt = now - 2 * day, lastPageRead = 20),
            HistoryItem(3L, m, ch, readAt = now - 3 * day, lastPageRead = 20),
            // Gap on day 4, older streak of 5 days (days 5..9)
            HistoryItem(4L, m, ch, readAt = now - 5 * day, lastPageRead = 10),
            HistoryItem(5L, m, ch, readAt = now - 6 * day, lastPageRead = 10),
            HistoryItem(6L, m, ch, readAt = now - 7 * day, lastPageRead = 10),
            HistoryItem(7L, m, ch, readAt = now - 8 * day, lastPageRead = 10),
            HistoryItem(8L, m, ch, readAt = now - 9 * day, lastPageRead = 10)
        )

        val insights = ProfileStatsCalculator.computeReadingInsights(
            historyGroups = listOf(HistoryGroup("History", items)),
            nowMillis = now
        )

        assertEquals(3, insights.currentStreakDays)
        assertEquals(5, insights.longestStreakDays)
        assertEquals(8, insights.activeDaysCount)
        assertEquals(35, insights.heatmap.size)
        assertEquals(34, insights.heatmap.first().daysAgo)
        assertEquals(0, insights.heatmap.last().daysAgo)
    }

    @Test
    fun brokenStreakReturnsZeroCurrentWhileKeepingLongest() {
        val m = manga("m/1", "Vagabond")
        val items = listOf(
            HistoryItem(1L, m, ch, readAt = now - 3 * day, lastPageRead = 15),
            HistoryItem(2L, m, ch, readAt = now - 4 * day, lastPageRead = 15)
        )

        val insights = ProfileStatsCalculator.computeReadingInsights(
            historyGroups = listOf(HistoryGroup("History", items)),
            nowMillis = now
        )

        assertEquals(0, insights.currentStreakDays)
        assertEquals(2, insights.longestStreakDays)
    }

    @Test
    fun mergesCrossSourceTitlesAndKeepsNovelSeparate() {
        val mSrc1 = manga("s1/solo", "Solo Leveling", sourceId = 1L, isNovel = false)
        val mSrc2 = manga("s2/solo", "solo-leveling!", sourceId = 2L, isNovel = false)
        val novel = manga("s3/solo-ln", "Solo Leveling", sourceId = 3L, isNovel = true)

        val items = listOf(
            HistoryItem(1L, mSrc1, ch, readAt = now, lastPageRead = 20),
            HistoryItem(2L, mSrc2, ch, readAt = now - day, lastPageRead = 15),
            HistoryItem(3L, novel, ch, readAt = now, lastPageRead = 10)
        )

        val insights = ProfileStatsCalculator.computeReadingInsights(
            historyGroups = listOf(HistoryGroup("History", items)),
            nowMillis = now
        )

        assertEquals(2, insights.topTitles.size)
        assertEquals(35, insights.topTitles[0].minutes)
        assertEquals(2, insights.topTitles[0].sourceCount)
        assertEquals(10, insights.topTitles[1].minutes)
        assertEquals(1, insights.topTitles[1].sourceCount)
    }

    @Test
    fun heatmapIntensityBucketsAndEmptyFutureInputHandling() {
        val m = manga("m/1", "One Piece")
        val items = listOf(
            HistoryItem(1L, m, ch, readAt = now, lastPageRead = 100), // peak -> level 4
            HistoryItem(2L, m, ch, readAt = now - day, lastPageRead = 20), // 20/100 -> level 1
            HistoryItem(3L, m, ch, readAt = 0L, lastPageRead = 50), // ignored
            HistoryItem(4L, m, ch, readAt = now + 5 * day, lastPageRead = 50) // future ignored
        )

        val insights = ProfileStatsCalculator.computeReadingInsights(
            historyGroups = listOf(HistoryGroup("History", items)),
            nowMillis = now
        )

        assertEquals(2, insights.activeDaysCount)
        assertEquals(4, insights.heatmap.last().level)
        assertEquals(1, insights.heatmap[insights.heatmap.lastIndex - 1].level)
        assertEquals(0, insights.heatmap.first().level)

        val empty = ProfileStatsCalculator.computeReadingInsights(emptyList(), now)
        assertEquals(0, empty.currentStreakDays)
        assertEquals(0, empty.longestStreakDays)
        assertEquals(0, empty.activeDaysCount)
        assertTrue(empty.topTitles.isEmpty())
    }
}
