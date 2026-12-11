package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.source.MangaStatus
import core.source.SourceChapter
import core.source.SourceManga
import data.library.DefaultCategories
import data.library.DefaultCategoryRepository
import data.library.LibraryCategory
import data.mock.FakePanelRepository
import data.mock.PanelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.components.PanelTab
import ui.screens.library.BatchMoveSheet
import ui.screens.library.CategoryEditSheet
import ui.screens.library.LibraryFilter
import ui.screens.library.LibraryFilterSheet
import ui.screens.library.LibraryScreenContent
import ui.theme.PanelTheme
import ui.theme.ThemeMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w420dp-h920dp-xhdpi")
class LibraryAndCategorySheetsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class EmptyLibraryRepo(
        private val delegate: FakePanelRepository = FakePanelRepository()
    ) : PanelRepository by delegate {
        private val emptyFlow = MutableStateFlow<List<SourceManga>>(emptyList())
        override fun getLibrary(category: String): Flow<List<SourceManga>> = emptyFlow
    }

    @Test
    fun emptyLibrary_showsBrowseSourcesCtaAndNavigatesToBrowse() {
        var selectedTab: PanelTab? = null
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = EmptyLibraryRepo(),
                    categoryRepository = DefaultCategoryRepository(),
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = { selectedTab = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Your library is empty").assertIsDisplayed()
        composeTestRule.onNodeWithText("Browse Sources").performClick()
        assertEquals(PanelTab.BROWSE, selectedTab)
    }

    @Test
    fun emptyCategory_showsCategoryNameNotRawId() {
        val catRepo = DefaultCategoryRepository().apply {
            selectCategory(DefaultCategories.READING)
        }
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = EmptyLibraryRepo(),
                    categoryRepository = catRepo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Add titles to \"Reading\" to see them here.").assertIsDisplayed()
    }

    @Test
    fun categoryEditSheet_surfacesResultFailureAndEnforces48dpTargets() {
        val categories = listOf(
            LibraryCategory(id = DefaultCategories.ALL, name = "All", order = 0, isDefault = true),
            LibraryCategory(id = "cat-custom", name = "Favorites", order = 1, isDefault = false)
        )
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 411.dp, height = 820.dp)) {
                    CategoryEditSheet(
                        categories = categories,
                        isVisible = true,
                        onDismiss = {},
                        onAddCategory = {},
                        onAddCategoryResult = { Result.failure<Unit>(IllegalArgumentException("Category already exists")) },
                        onDeleteCategory = {},
                        onMoveCategory = { _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Favorites")
        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Category already exists").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Delete Favorites")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Done").assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr2_category_edit_sheet_light.png")
    }

    @Test
    fun batchMoveSheet_emptyCategories_rendersEmptyState() {
        composeTestRule.setContent {
            PanelTheme {
                BatchMoveSheet(
                    categories = emptyList(),
                    selectedCount = 2,
                    isVisible = true,
                    onDismiss = {},
                    onSelectCategory = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No categories available yet.").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun libraryFilterSheet_lightMode_capturesScreenshotAndEnforcesTargets() {
        var applied: LibraryFilter? = null
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 411.dp, height = 820.dp)) {
                    LibraryFilterSheet(
                        filter = LibraryFilter(downloadedOnly = true),
                        isVisible = true,
                        onDismiss = {},
                        onApply = { applied = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Ongoing").assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr2_library_filter_sheet_light.png")
        composeTestRule.onNodeWithText("Apply Filters (1)").performClick()
        assertTrue(applied?.downloadedOnly == true)
    }

    @Test
    fun libraryScreen_320dp2xLight_selectionDark_andIpadLandscape() {
        val repo = FakePanelRepository()
        val catRepo = DefaultCategoryRepository()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        LibraryScreenContent(
                            repository = repo,
                            categoryRepository = catRepo,
                            onOpenManga = {},
                            onResumeChapter = { _, _ -> },
                            onTabSelected = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr2_library_320dp_2_0x_light.png")
    }

    @Test
    fun libraryScreen_selection320dpDark_andIpadLandscape() {
        val repo = FakePanelRepository()
        val catRepo = DefaultCategoryRepository()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1.3f)) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        LibraryScreenContent(
                            repository = repo,
                            categoryRepository = catRepo,
                            initialSelectionMode = true,
                            initialSelectedUrls = setOf("solo-leveling"),
                            onOpenManga = {},
                            onResumeChapter = { _, _ -> },
                            onTabSelected = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr2_library_selection_dark_320dp.png")
    }

    @Test
    fun libraryScreen_ipadLandscapeDark() {
        val repo = FakePanelRepository()
        val catRepo = DefaultCategoryRepository()
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.size(width = 1024.dp, height = 768.dp)) {
                    LibraryScreenContent(
                        repository = repo,
                        categoryRepository = catRepo,
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr2_library_ipad_landscape_dark.png")
    }
}
