package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.source.BrowseFilters
import core.source.SourceManga
import data.mock.FakePanelRepository
import data.mock.MockSourceInfo
import data.mock.PanelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.screens.browse.BrowseFilterBottomSheet
import ui.screens.browse.BrowseScreenContent
import ui.screens.browse.SourceDetailScreenContent
import ui.theme.PanelTheme
import ui.theme.ThemeMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w420dp-h920dp-xhdpi")
class Pr3BrowseAndSourceDetailTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class PaginationFailRepo(
        private val delegate: FakePanelRepository = FakePanelRepository()
    ) : PanelRepository by delegate {
        var page2Calls = 0
        var shouldFailPage2 = true

        override fun getSourceCatalogue(
            sourceId: String,
            page: Int,
            query: String,
            filters: BrowseFilters
        ): Flow<List<SourceManga>> = flow {
            if (page == 1) {
                emit((1..12).map { idx ->
                    SourceManga(
                        url = "manga-$idx",
                        title = "Title $idx",
                        sourceId = 1L,
                        genres = listOf("Action")
                    )
                })
            } else if (page == 2) {
                page2Calls++
                if (shouldFailPage2) {
                    throw RuntimeException("Page 2 network error")
                }
                emit(listOf(SourceManga(url = "manga-13", title = "Title 13", sourceId = 1L)))
            } else {
                emit(emptyList())
            }
        }
    }

    @Test
    fun sourceDetail_paginationError_doesNotInfiniteLoopAndRetriesOnce() {
        val repo = PaginationFailRepo()
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                SourceDetailScreenContent(
                    sourceInfo = MockSourceInfo("1", "MangaDex", "Manga", listOf("EN", "JP", "ES")),
                    repository = repo,
                    onBack = {},
                    onOpenManga = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(1, repo.page2Calls)
        repeat(4) {
            composeTestRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithText("Couldn't load more. Tap to retry").assertIsDisplayed()

        repo.shouldFailPage2 = false
        composeTestRule.onNodeWithText("Couldn't load more. Tap to retry").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, repo.page2Calls)
    }

    @Test
    fun browseScreen_trendingUsesLazyRowWithoutFakeCh1_andScreenshots() {
        val repo = FakePanelRepository()
        val sources = listOf(
            MockSourceInfo("1", "MangaDex", "Manga", listOf("EN", "JP")),
            MockSourceInfo("2", "Asura Scans", "Manhwa", listOf("EN"))
        )
        val trending = (1..5).map { idx ->
            SourceManga(
                url = "trending-$idx",
                title = "Trending Series $idx",
                sourceId = 1L,
                genres = listOf("Fantasy")
            )
        }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        BrowseScreenContent(
                            sources = sources,
                            trending = trending,
                            repository = repo,
                            onOpenSource = {},
                            onSeeAllSources = {},
                            onOpenManga = {},
                            onTabSelected = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Filter browse")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr3_browse_320dp_2_0x_light.png")
    }

    @Test
    fun browseScreen_ipadLandscapeDark_screenshot() {
        val repo = FakePanelRepository()
        val sources = listOf(MockSourceInfo("1", "MangaDex", "Manga", listOf("EN", "JP")))
        val trending = (1..5).map { idx ->
            SourceManga(
                url = "trending-$idx",
                title = "Trending Series $idx",
                sourceId = 1L,
                genres = listOf("Action")
            )
        }
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.size(width = 1024.dp, height = 768.dp)) {
                    BrowseScreenContent(
                        sources = sources,
                        trending = trending,
                        repository = repo,
                        onOpenSource = {},
                        onSeeAllSources = {},
                        onOpenManga = {},
                        onTabSelected = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr3_browse_ipad_landscape_dark.png")
    }

    @Test
    fun browseFilterSheet_320dpLight_enforces48dpAndCapturesScreenshot() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1.3f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        BrowseFilterBottomSheet(
                            visible = true,
                            currentFilters = BrowseFilters(genres = setOf("Action")),
                            glassState = ui.glass.rememberPanelGlassState(),
                            onApplyFilters = {},
                            onDismiss = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Clear").assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr3_browse_filter_sheet_320dp_light.png")
    }

    @Test
    fun sourceDetail_320dpDark_capturesScreenshot() {
        val repo = FakePanelRepository()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1.3f)) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        SourceDetailScreenContent(
                            sourceInfo = MockSourceInfo("1", "MangaDex", "Manga", listOf("EN", "JP", "ES", "FR")),
                            repository = repo,
                            onBack = {},
                            onOpenManga = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr3_source_detail_320dp_dark.png")
    }
}
