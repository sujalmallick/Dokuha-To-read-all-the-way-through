package io.panel.reader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import cafe.adriel.voyager.navigator.Navigator
import core.source.SourceInfo
import core.source.StorageInfo
import data.download.DownloadJob
import data.download.DownloadManager
import data.download.DownloadStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import data.mock.FakePanelRepository
import data.mock.PanelRepository
import data.settings.FakeSettingsRepository
import data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ui.components.StorageDonutChart
import ui.screens.browse.BrowseScreenContent
import ui.screens.downloads.AestheticStorageWidget
import ui.screens.settings.StorageSettingsScreen
import ui.theme.PanelTheme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorageWidgetsAndBrowseUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @OptIn(coil3.annotation.DelicateCoilApi::class)
    @After
    fun tearDown() {
        stopKoin()
        coil3.SingletonImageLoader.reset()
    }

    @Test
    fun aestheticStorageWidget_withZeroCapacityDefault_rendersWithoutCrash() {
        composeTestRule.setContent {
            PanelTheme {
                AestheticStorageWidget(storageInfo = StorageInfo())
            }
        }

        composeTestRule.onNodeWithText("Storage").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.0 GB used of 0 GB").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.0 GB Free").assertIsDisplayed()
    }

    @Test
    fun storageDonutChart_withZeroCapacityDefault_rendersWithoutCrash() {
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
    fun storageSettingsScreen_formatsAppOnlyDownloadsAndFreeSpace() {
        stopKoin()
        startKoin {
            modules(
                module {
                    single<SettingsRepository> { FakeSettingsRepository() }
                    single<PanelRepository> { FakePanelRepository() }
                    single<DownloadManager> {
                        val storage = StorageInfo(
                            totalGb = 128f,
                            usedGb = 50f,
                            mangaMb = 512f,
                            manhwaMb = 0f,
                            novelsMb = 256f,
                            othersMb = 0f
                        )
                        object : DownloadManager {
                            override val queue: StateFlow<List<DownloadJob>> = MutableStateFlow(emptyList<DownloadJob>()).asStateFlow()
                            override val completedDownloads: StateFlow<List<DownloadJob>> = MutableStateFlow(emptyList<DownloadJob>()).asStateFlow()
                            override val storageInfo: StateFlow<StorageInfo> = MutableStateFlow(storage).asStateFlow()
                            override fun enqueue(manga: core.source.SourceManga, chapters: List<core.source.SourceChapter>) = Unit
                            override fun pause(id: String) = Unit
                            override fun resume(id: String) = Unit
                            override fun cancel(id: String) = Unit
                            override fun pauseAll() = Unit
                            override fun resumeAll() = Unit
                            override fun retry(id: String) = Unit
                            override fun clearCompleted() = Unit
                            override fun deleteDownloadedChapter(mangaUrl: String, chapterUrl: String) = Unit
                            override fun isChapterDownloaded(mangaUrl: String, chapterUrl: String): Boolean = false
                            override fun getChapterStatus(mangaUrl: String, chapterUrl: String): DownloadStatus? = null
                        }
                    }
                }
            )
        }

        composeTestRule.setContent {
            PanelTheme {
                Navigator(StorageSettingsScreen())
            }
        }

        composeTestRule.onAllNodesWithText("768 MB").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("downloaded · 78 GB free of 128 GB").assertIsDisplayed()
    }

    @Test
    fun browseScreenContent_withSourcesAndEmptyTrending_showsEmptyTrendingMessage() {
        val sources = listOf(
            SourceInfo(
                id = "test-source",
                name = "Test Source",
                type = "Manga",
                languages = listOf("EN")
            )
        )

        composeTestRule.setContent {
            PanelTheme {
                BrowseScreenContent(
                    sources = sources,
                    trending = emptyList(),
                    repository = FakePanelRepository(),
                    onOpenSource = {},
                    onSeeAllSources = {},
                    onOpenManga = {},
                    onTabSelected = {}
                )
            }
        }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("No trending titles available from installed sources right now."))
        composeTestRule.onNodeWithText("Trending Now").assertIsDisplayed()
        composeTestRule.onNodeWithText("No trending titles yet").assertIsDisplayed()
        composeTestRule.onNodeWithText("No trending titles available from installed sources right now.").assertIsDisplayed()
    }
}
