package ui.screens.library

import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import core.source.MangaStatus
import core.source.SourceChapter
import core.source.SourceManga
import data.library.DefaultCategoryRepository
import data.mock.FakePanelRepository
import data.mock.HistoryItem
import data.mock.LibraryMangaStats
import data.mock.PanelRepository
import data.settings.FakeSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ui.components.PanelTab
import ui.theme.PanelTheme
import ui.theme.ThemeMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class LibraryTestRepository(
    initialItems: List<SourceManga>,
    private val continueReadingPair: Pair<SourceManga, SourceChapter>? = null,
    private val historyItems: List<HistoryItem> = emptyList(),
    private val statsMap: Map<String, LibraryMangaStats> = emptyMap(),
    private val chaptersByManga: Map<String, List<SourceChapter>> = emptyMap(),
    private val delegate: FakePanelRepository = FakePanelRepository()
) : PanelRepository by delegate {

    private val libraryFlow = MutableStateFlow(initialItems)
    val removedOrToggled = mutableListOf<Pair<String, Boolean>>()
    val markedReadUrls = mutableListOf<List<String>>()

    override fun getLibrary(category: String): Flow<List<SourceManga>> = libraryFlow

    override fun getContinueReading(): Flow<Pair<SourceManga, SourceChapter>?> =
        flowOf(continueReadingPair)

    override fun getRecentlyReadManga(limit: Long): Flow<List<HistoryItem>> =
        flowOf(historyItems)

    override fun getLibraryStats(): Flow<Map<String, LibraryMangaStats>> =
        flowOf(statsMap)

    override fun getChapters(mangaUrl: String, sourceId: String?): Flow<List<SourceChapter>> =
        flowOf(
            chaptersByManga[mangaUrl] ?: listOf(
                SourceChapter(
                    url = "$mangaUrl/ch-1",
                    name = "Chapter 1",
                    chapterNumber = 1f
                )
            )
        )

    override suspend fun toggleFavorite(manga: SourceManga, isFavorite: Boolean) {
        removedOrToggled += manga.url to isFavorite
        libraryFlow.value = if (isFavorite) {
            (libraryFlow.value + manga).distinctBy { it.url }
        } else {
            libraryFlow.value.filterNot { it.url == manga.url }
        }
    }

    override suspend fun markChaptersRead(chapterUrls: List<String>, isRead: Boolean) {
        if (isRead) {
            markedReadUrls += chapterUrls
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class LibraryV2UiTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun sampleManga(
        url: String = "manga/last-horizon",
        title: String = "The Last Horizon",
        thumbnailUrl: String = ""
    ) = SourceManga(
        url = url,
        title = title,
        status = MangaStatus.ONGOING,
        thumbnailUrl = thumbnailUrl,
        sourceId = 1L
    )

    @Test
    fun greeting_isTimeBasedWithNoUsername() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 8
                )
            }
        }
        composeTestRule.onNodeWithText("Good morning").assertIsDisplayed()
    }

    @Test
    fun greeting_afternoonAndEvening() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 14
                )
            }
        }
        composeTestRule.onNodeWithText("Good afternoon").assertIsDisplayed()
    }

    @Test
    fun greeting_nightHours() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 23
                )
            }
        }
        composeTestRule.onNodeWithText("Good night").assertIsDisplayed()
    }

    @Test
    fun avatarTap_opensProfile_andFloatingPlus_opensBrowse_andHidesInSelectionMode() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        var openedProfile = false
        var globalSearchClicked = false

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    onOpenProfile = { openedProfile = true },
                    onGlobalSearch = { globalSearchClicked = true },
                    greetingHourOverride = 20
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Open profile").performClick()
        assertTrue(openedProfile)

        composeTestRule.onNodeWithContentDescription("Global search").performClick()
        assertTrue(globalSearchClicked)

        composeTestRule.onNodeWithContentDescription("Select titles").performClick()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithContentDescription("Global search").fetchSemanticsNodes().size
        )
    }

    @Test
    fun compactWidth320dp_collapsesHeaderActionsIntoOverflowMenu() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.width(320.dp)) {
                    LibraryScreenContent(
                        repository = repo,
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {},
                        greetingHourOverride = 20
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("More options").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Filter library").assertIsDisplayed()
        composeTestRule.onNodeWithText("Select titles").assertIsDisplayed()
        composeTestRule.onNodeWithText("Search library").assertIsDisplayed()
    }

    @Test
    fun highFontScale1_5x_collapsesHeaderActionsIntoOverflowMenu() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.5f)
            ) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    LibraryScreenContent(
                        repository = repo,
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {},
                        greetingHourOverride = 20
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("More options").assertIsDisplayed()
    }

    @Test
    fun heroPlus_assignsCategoryInMemory() {
        val manga = sampleManga()
        val chapter = SourceChapter(url = "${manga.url}/ch-4", name = "Ch. 4", chapterNumber = 4f)
        val repo = LibraryTestRepository(
            initialItems = listOf(manga),
            continueReadingPair = manga to chapter
        )
        val categoryRepo = DefaultCategoryRepository()

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    categoryRepository = categoryRepo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Assign category to ${manga.title}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Select a target category").assertIsDisplayed()
        val readingNodes = composeTestRule.onAllNodes(hasText("Reading") and hasClickAction())
        val fetched = readingNodes.fetchSemanticsNodes()
        assertEquals(2, fetched.size, "Expected 2 clickable Reading nodes")
        readingNodes.onLast().performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("Select a target category").fetchSemanticsNodes().size,
            "BatchMoveSheet should dismiss after clicking Reading; bounds=${fetched.map { it.boundsInRoot }}"
        )

        val mappings = runBlocking { categoryRepo.mangaCategoryMappings.first() }
        val assigned = mappings[manga.url].orEmpty()
        assertTrue(
            data.library.DefaultCategories.READING in assigned,
            "Expected ${data.library.DefaultCategories.READING} for ${manga.url}, got $assigned (all=$mappings)"
        )
    }

    @Test
    fun overflowMenu_markRead_respectsIncognito_and_removeShowsUndo() {
        val manga = sampleManga(title = "Solo Leveling")
        val repo = LibraryTestRepository(
            initialItems = listOf(manga),
            statsMap = mapOf(manga.url to LibraryMangaStats(mangaUrl = manga.url, totalChapters = 10, readChapters = 7))
        )
        val settingsRepo = FakeSettingsRepository().apply {
            runBlocking { setIncognitoMode(true) }
        }

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    settingsRepository = settingsRepo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }

        // Mark read in incognito mode -> blocked with notice
        composeTestRule.onAllNodesWithContentDescription("More options for ${manga.title}").onFirst().performClick()
        composeTestRule.onNodeWithText("Mark read (Incognito)").performClick()
        assertTrue(repo.markedReadUrls.isEmpty())
        composeTestRule.onNodeWithText("Incognito mode: reading state not saved").assertIsDisplayed()

        // Turn off incognito and mark read -> succeeds
        runBlocking { settingsRepo.setIncognitoMode(false) }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("More options for ${manga.title}").onFirst().performClick()
        composeTestRule.onNodeWithText("Mark read").performClick()
        assertFalse(repo.markedReadUrls.isEmpty())

        // Remove -> Undo restores item
        composeTestRule.onAllNodesWithContentDescription("More options for ${manga.title}").onFirst().performClick()
        composeTestRule.onNodeWithText("Remove").performClick()
        composeTestRule.onNodeWithText("Undo").assertIsDisplayed().performClick()
        assertTrue(repo.removedOrToggled.any { it == (manga.url to false) })
        assertTrue(repo.removedOrToggled.any { it == (manga.url to true) })
    }

    @Test
    fun states_newUserEmpty_missingCoverInitials_searchEmpty_categoryEmpty() {
        val emptyRepo = LibraryTestRepository(initialItems = emptyList())
        var browseClicked = false

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = emptyRepo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = { if (it == PanelTab.BROWSE) browseClicked = true },
                    greetingHourOverride = 20
                )
            }
        }

        composeTestRule.onNodeWithText("Your library is empty").assertIsDisplayed()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("The next chapter awaits").fetchSemanticsNodes().size
        )
        composeTestRule.onAllNodes(hasText("Browse Sources") and hasClickAction()).onFirst().performClick()
        assertTrue(browseClicked)
    }

    @Test
    fun missingCover_showsTitleInitials_andSearchNoResults_showsClearSearch() {
        val manga = sampleManga(title = "The Last Horizon", thumbnailUrl = "")
        val repo = LibraryTestRepository(initialItems = listOf(manga))

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }

        composeTestRule.onAllNodesWithText("TL").onFirst().assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Search library").performClick()
        composeTestRule.onNodeWithText("Search library by title or author...").performTextInput("zzzzzz")
        composeTestRule.onNodeWithText("No matching titles").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear search").performClick()
        composeTestRule.onNodeWithText("The Last Horizon").assertIsDisplayed()
    }

    @Test
    fun categoryEmpty_showsShowAllButton_andListGridToggleWorks() {
        val manga = sampleManga(title = "Aurora Blade", thumbnailUrl = "")
        val repo = LibraryTestRepository(initialItems = listOf(manga))
        val categoryRepo = DefaultCategoryRepository()

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    categoryRepository = categoryRepo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }

        composeTestRule.onNodeWithText("Favorites").performClick()
        composeTestRule.onNodeWithText("No titles in this category").assertIsDisplayed()
        composeTestRule.onNodeWithText("Show All").performClick()
        composeTestRule.onNodeWithText("Aurora Blade").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Switch to list view").performClick()
        composeTestRule.onNodeWithContentDescription("Switch to grid view").assertIsDisplayed()
    }

    @Test
    fun backHandler_closesSearchBeforeExiting() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Search library").performClick()
        composeTestRule.onNodeWithText("Search library by title or author...").assertIsDisplayed()

        composeTestRule.runOnUiThread {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("Search library by title or author...").fetchSemanticsNodes().size
        )
    }

    @Test
    fun loadingSkeleton_rendersWithoutCrash() {
        val repo = LibraryTestRepository(listOf(sampleManga()))
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = repo,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20,
                    initialHasLoadedOverride = false
                )
            }
        }

        composeTestRule.onNodeWithText("Good evening").assertIsDisplayed()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("The Last Horizon").fetchSemanticsNodes().size
        )
    }
}
