package io.panel.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import core.source.StorageInfo
import data.settings.DefaultReadingMode
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ui.components.ActivityBarChart
import ui.components.HistoryItemCard
import ui.components.MangaCoverCard
import ui.components.StorageDonutChart
import ui.components.StorageDonutSweeps
import ui.components.UpdateItemCard
import ui.components.computeStorageDonutSweeps
import ui.components.safeRemoteImageUrl
import ui.screens.downloads.AestheticStorageWidget
import ui.screens.webtoonreader.WebtoonReaderScreenContent
import ui.screens.webtoonreader.computeReaderPageIndex
import ui.theme.PanelTheme
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiEdgeCaseSafetyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @OptIn(coil3.annotation.DelicateCoilApi::class)
    @After
    fun tearDown() {
        coil3.SingletonImageLoader.reset()
    }

    @Test
    fun webtoonReader_emptyDisplayPages_doesNotCrashOnCoerceIn() {
        assertEquals(
            0,
            computeReaderPageIndex(
                readingMode = DefaultReadingMode.WEBTOON,
                firstVisibleItemIndex = 0,
                pagerCurrentPage = 0,
                pageCount = 0
            )
        )

        composeTestRule.setContent {
            PanelTheme {
                val fakeSettings = data.settings.FakeSettingsRepository()
                WebtoonReaderScreenContent(
                    chapterTitle = "Episode 42",
                    pages = emptyList(),
                    settingsRepository = fakeSettings,
                    readerPrefsRepository = data.settings.FakeReaderPrefsRepository(fakeSettings),
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithText("0 / 0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Loading chapter pages...").assertIsDisplayed()
    }

    @Test
    fun aestheticStorageWidget_zeroTotalGb_doesNotCrashWithNaNWeight() {
        composeTestRule.setContent {
            PanelTheme {
                AestheticStorageWidget(
                    storageInfo = StorageInfo(totalGb = 0f, usedGb = 0f)
                )
            }
        }

        composeTestRule.onNodeWithText("Storage").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.0 GB used of 0 GB").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.0 GB Free").assertIsDisplayed()
    }

    @Test
    fun activityBarChart_emptyWeeklyActivity_rendersAndHandlesTapSafely() {
        composeTestRule.setContent {
            PanelTheme {
                ActivityBarChart(
                    weeklyActivity = emptyList(),
                    modifier = Modifier.testTag("activity_chart")
                )
            }
        }

        composeTestRule.onNodeWithText("WEEKLY READING").assertIsDisplayed()
        composeTestRule.onNodeWithTag("activity_chart").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun storageDonutChart_zeroTotalGb_doesNotProduceNaNSweepsOrCrash() {
        assertEquals(
            StorageDonutSweeps(0f, 0f, 0f),
            computeStorageDonutSweeps(
                totalGb = 0f,
                mangaMb = 512f,
                manhwaMb = 256f,
                novelsMb = 128f
            )
        )

        composeTestRule.setContent {
            PanelTheme {
                StorageDonutChart(
                    usedGb = 0f,
                    totalGb = 0f,
                    mangaMb = 0f,
                    manhwaMb = 0f,
                    novelsMb = 0f,
                    othersMb = 0f
                )
            }
        }

        composeTestRule.onNodeWithText("0.0 GB").assertIsDisplayed()
        composeTestRule.onNodeWithText("used").assertIsDisplayed()
    }

    @Test
    fun commonCards_nullBlankAndUnsupportedThumbnailUrls_doNotThrowNpe() {
        assertNull(safeRemoteImageUrl(null))
        assertNull(safeRemoteImageUrl(""))
        assertNull(safeRemoteImageUrl("   "))
        assertNull(safeRemoteImageUrl("ftp://example.com/cover.jpg"))
        assertEquals("https://example.com/cover.jpg", safeRemoteImageUrl("https://example.com/cover.jpg"))

        composeTestRule.setContent {
            PanelTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row {
                        MangaCoverCard(
                            title = "Alpha Manga",
                            subtitle = "Ch. 1",
                            gradientIndex = 0,
                            onClick = {},
                            thumbnailUrl = null,
                            modifier = Modifier.width(100.dp)
                        )
                        MangaCoverCard(
                            title = "Delta Remote",
                            subtitle = "Ch. 4",
                            gradientIndex = 3,
                            onClick = {},
                            thumbnailUrl = "https://example.com/cover.jpg",
                            modifier = Modifier.width(100.dp)
                        )
                    }
                    UpdateItemCard(
                        title = "Beta Manhwa",
                        chapter = "Ch. 2",
                        gradientIndex = 1,
                        onResume = {},
                        onClick = {},
                        thumbnailUrl = "   "
                    )
                    HistoryItemCard(
                        title = "Gamma Novel",
                        chapter = "Ch. 3",
                        timeText = "1h ago",
                        progressText = "Page 1",
                        gradientIndex = 2,
                        onResume = {},
                        onClick = {},
                        onDelete = {},
                        thumbnailUrl = "ftp://example.com/cover.png"
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Alpha Manga").assertIsDisplayed()
        composeTestRule.onNodeWithText("Beta Manhwa").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gamma Novel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delta Remote").assertIsDisplayed()
    }
}
