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
import data.download.DefaultDownloadManager
import data.download.DownloadManager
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
        val dmScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        stopKoin()
        startKoin {
            modules(
                module {
                    single<SettingsRepository> { FakeSettingsRepository() }
                    single<PanelRepository> { FakePanelRepository() }
                    single<DownloadManager> {
                        DefaultDownloadManager(
                            scope = dmScope,
                            autoStartSimulation = false,
                            initialQueue = emptyList(),
                            initialCompleted = emptyList(),
                            initialStorage = StorageInfo(
                                totalGb = 128f,
                                usedGb = 50f,
                                mangaMb = 512f,
                                manhwaMb = 0f,
                                novelsMb = 256f,
                                othersMb = 0f
                            )
                        )
                    }
                }
            )
        }

        try {
            composeTestRule.setContent {
                PanelTheme {
                    Navigator(StorageSettingsScreen())
                }
            }

            composeTestRule.onAllNodesWithText("768 MB").onFirst().assertIsDisplayed()
            composeTestRule.onNodeWithText("downloaded · 78 GB free of 128 GB").assertIsDisplayed()
        } finally {
            dmScope.cancel()
        }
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
            .performScrollToNode(hasText("No trending titles available from installed sources"))
        composeTestRule.onNodeWithText("Trending Now").assertIsDisplayed()
        composeTestRule.onNodeWithText("No trending titles available from installed sources").assertIsDisplayed()
    }
}
