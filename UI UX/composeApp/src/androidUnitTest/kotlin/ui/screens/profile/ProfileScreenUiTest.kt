package ui.screens.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.source.MangaStatus
import core.source.SourceChapter
import core.source.SourceManga
import data.mock.HistoryGroup
import data.mock.HistoryItem
import data.mock.LibraryMangaStats
import data.profile.DayReadingActivity
import data.profile.LibrarySummary
import data.profile.ProfileStatsCalculator
import data.profile.ReadingStats
import data.profile.TrackerAccount
import data.profile.TrackerService
import data.profile.UserProfile
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.theme.PanelTheme
import ui.theme.ThemeMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class ProfileScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleWeekly() = listOf(
        DayReadingActivity("6d", 15),
        DayReadingActivity("5d", 30),
        DayReadingActivity("4d", 0),
        DayReadingActivity("3d", 45),
        DayReadingActivity("2d", 20),
        DayReadingActivity("Yest", 60),
        DayReadingActivity("Today", 25)
    )

    private fun sampleTrackers() = listOf(
        TrackerAccount(TrackerService.ANILIST, isConnected = true, username = "reader_al"),
        TrackerAccount(TrackerService.MY_ANIME_LIST, isConnected = false),
        TrackerAccount(TrackerService.KITSU, isConnected = false)
    )

    @Test
    fun calculator_computesRealStatsAndWeeklyBuckets() {
        val nowMillis = 10_000L * 86_400_000L + 3_600_000L
        val m1 = SourceManga(url = "m/1", title = "One", status = MangaStatus.ONGOING)
        val m2 = SourceManga(url = "m/2", title = "Two", status = MangaStatus.COMPLETED)
        val m3 = SourceManga(url = "m/3", title = "Three", status = MangaStatus.ONGOING)
        val statsMap = mapOf(
            "m/1" to LibraryMangaStats(mangaUrl = "m/1", totalChapters = 20, readChapters = 10),
            "m/2" to LibraryMangaStats(mangaUrl = "m/2", totalChapters = 12, readChapters = 12)
        )
        val stats = ProfileStatsCalculator.computeReadingStats(listOf(m1, m2, m3), statsMap)
        assertEquals(22, stats.chaptersRead)
        assertEquals(3, stats.titlesCount)

        val summary = ProfileStatsCalculator.computeLibrarySummary(listOf(m1, m2, m3), statsMap)
        assertEquals(1, summary.readingCount)
        assertEquals(1, summary.completedCount)
        assertEquals(1, summary.planToReadCount)

        val ch = SourceChapter(url = "c/1", name = "Ch 1", chapterNumber = 1f)
        val groups = listOf(
            HistoryGroup(
                title = "Recent",
                items = listOf(
                    HistoryItem(1L, m1, ch, readAt = nowMillis - 10_000L, lastPageRead = 18),
                    HistoryItem(2L, m2, ch, readAt = nowMillis - 2L * 86_400_000L, lastPageRead = 2),
                    HistoryItem(3L, m3, ch, readAt = nowMillis - 10L * 86_400_000L, lastPageRead = 30)
                )
            )
        )
        val weekly = ProfileStatsCalculator.computeWeeklyActivity(groups, nowMillis)
        assertEquals(7, weekly.size)
        assertEquals(18, weekly[6].minutes) // Today
        assertEquals(5, weekly[4].minutes)  // 2d ago (min 5m)
        assertEquals(23, weekly.sumOf { it.minutes }) // 10d ago excluded
    }

    @Test
    fun profileScreen_rendersStatsWeeklyChartLibraryOverviewAndTrackers() {
        var toggled: TrackerService? = null
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                ProfileScreenContent(
                    profile = UserProfile(),
                    stats = ReadingStats(chaptersRead = 42, titlesCount = 6, hoursRead = 3.5f),
                    weeklyActivity = sampleWeekly(),
                    trackers = sampleTrackers(),
                    librarySummary = LibrarySummary(readingCount = 3, completedCount = 2, planToReadCount = 1),
                    onBack = {},
                    onUpdateProfile = { _, _ -> },
                    onToggleTracker = { toggled = it }
                )
            }
        }

        composeTestRule.onNodeWithText("42").assertIsDisplayed()
        composeTestRule.onNodeWithText("WEEKLY READING").assertIsDisplayed()
        composeTestRule.onNodeWithText("25m · 195m/wk").assertIsDisplayed()
        composeTestRule.onNodeWithText("Library Overview").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Trackers").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Connected as reader_al").performScrollTo().assertIsDisplayed()

        composeTestRule.onAllNodesWithText("Connect").onFirst().performScrollTo().performClick()
        assertEquals(TrackerService.MY_ANIME_LIST, toggled)
    }

    @Test
    fun capture_profile_v2_dark_light_320dp_and_2xFont() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                ProfileScreenContent(
                    profile = UserProfile(),
                    stats = ReadingStats(chaptersRead = 42, titlesCount = 6, hoursRead = 3.5f),
                    weeklyActivity = sampleWeekly(),
                    trackers = sampleTrackers(),
                    librarySummary = LibrarySummary(readingCount = 3, completedCount = 2, planToReadCount = 1),
                    onBack = {},
                    onUpdateProfile = { _, _ -> },
                    onToggleTracker = {}
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/profile_v2_dark.png")
    }

    @Test
    fun capture_profile_v2_320dp_2x_light() {
        composeTestRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale = 2.0f)) {
                PanelTheme(darkTheme = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        ProfileScreenContent(
                            profile = UserProfile(),
                            stats = ReadingStats(chaptersRead = 42, titlesCount = 6, hoursRead = 3.5f),
                            weeklyActivity = sampleWeekly(),
                            trackers = sampleTrackers(),
                            librarySummary = LibrarySummary(readingCount = 3, completedCount = 2, planToReadCount = 1),
                            onBack = {},
                            onUpdateProfile = { _, _ -> },
                            onToggleTracker = {}
                        )
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/profile_v2_320dp_2x_light.png")
    }
}
