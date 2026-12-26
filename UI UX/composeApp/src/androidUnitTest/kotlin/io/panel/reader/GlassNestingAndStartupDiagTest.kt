package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import data.library.DefaultCategoryRepository
import data.mock.FakePanelRepository
import data.settings.FakeSettingsRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ui.glass.PanelGlassState
import ui.glass.glassSource
import ui.glass.glassSurface
import ui.glass.rememberPanelGlassState
import ui.screens.library.LibraryScreenContent
import ui.theme.PanelTheme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class GlassNestingAndStartupDiagTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @OptIn(coil3.annotation.DelicateCoilApi::class)
    @After
    fun tearDown() {
        stopKoin()
        coil3.SingletonImageLoader.reset()
    }

    @Test
    fun libraryScreen_withSharedGlassState_doesNotRegisterDuplicateGlassSource() {
        lateinit var sharedState: PanelGlassState
        val repository = FakePanelRepository()
        val settingsRepository = FakeSettingsRepository()
        val categoryRepository = DefaultCategoryRepository()

        composeTestRule.setContent {
            PanelTheme {
                sharedState = rememberPanelGlassState()
                Box(modifier = Modifier.fillMaxSize().glassSource(sharedState)) {
                    LibraryScreenContent(
                        repository = repository,
                        categoryRepository = categoryRepository,
                        settingsRepository = settingsRepository,
                        showBottomBar = false,
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {},
                        sharedGlassState = sharedState
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(
            "LibraryScreenContent must not add a nested glassSource when sharedGlassState is provided",
            1,
            sharedState.liquidState.liquefiables.size
        )
    }

    @Test
    fun nestedGlassSources_withDescendantGlassSurface_composesWithoutRecursionCrash() {
        lateinit var state: PanelGlassState
        composeTestRule.setContent {
            PanelTheme {
                state = rememberPanelGlassState()
                Box(modifier = Modifier.size(200.dp).glassSource(state)) {
                    Box(modifier = Modifier.size(150.dp).glassSource(state)) {
                        Box(modifier = Modifier.size(80.dp).glassSurface(state))
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(2, state.liquidState.liquefiables.size)
        assertTrue(state.liquidState.liquefiables.none { it.isRecording })
    }

    @Test
    fun libraryScreen_controlsRemainInteractiveAfterLoad() {
        val repository = FakePanelRepository()
        val settingsRepository = FakeSettingsRepository()
        val categoryRepository = DefaultCategoryRepository()

        composeTestRule.setContent {
            PanelTheme {
                val sharedState = rememberPanelGlassState()
                Box(modifier = Modifier.fillMaxSize().glassSource(sharedState)) {
                    LibraryScreenContent(
                        repository = repository,
                        categoryRepository = categoryRepository,
                        settingsRepository = settingsRepository,
                        showBottomBar = false,
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {},
                        sharedGlassState = sharedState
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Search toggle works
        composeTestRule.onNodeWithContentDescription("Search library").performClick()
        composeTestRule.onNodeWithText("Search library by title or author...").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Close search").performClick()

        // Selection mode toggle & exit works
        composeTestRule.onNodeWithContentDescription("Select titles").performClick()
        composeTestRule.onNodeWithContentDescription("Exit selection mode").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Exit selection mode").performClick()
        composeTestRule.onNodeWithContentDescription("Select titles").assertIsDisplayed()
    }

    @Test
    fun prewarmStartupSingletons_isFailureTolerant_whenSingletonsThrowOrAreMissing() {
        val koinApp = org.koin.dsl.koinApplication {
            modules(
                org.koin.dsl.module {
                    single<data.mock.PanelRepository> { error("Simulated DB/repo init failure") }
                }
            )
        }
        try {
            prewarmStartupSingletons(koinApp.koin)
        } finally {
            koinApp.close()
        }
    }

    @Test
    fun updatesScreen_withSharedGlassState_doesNotRegisterDuplicateGlassSource() {
        lateinit var sharedState: PanelGlassState
        composeTestRule.setContent {
            PanelTheme {
                sharedState = rememberPanelGlassState()
                Box(modifier = Modifier.fillMaxSize().glassSource(sharedState)) {
                    ui.screens.updates.UpdatesScreenContent(
                        updateGroups = emptyList(),
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {},
                        showBottomBar = false,
                        sharedGlassState = sharedState
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(
            "UpdatesScreenContent must not add a nested glassSource when sharedGlassState is provided",
            1,
            sharedState.liquidState.liquefiables.size
        )
    }

    @Test
    fun browseScreen_withSharedGlassState_doesNotRegisterDuplicateGlassSource() {
        lateinit var sharedState: PanelGlassState
        val repository = FakePanelRepository()
        composeTestRule.setContent {
            PanelTheme {
                sharedState = rememberPanelGlassState()
                Box(modifier = Modifier.fillMaxSize().glassSource(sharedState)) {
                    ui.screens.browse.BrowseScreenContent(
                        sources = emptyList(),
                        trending = emptyList(),
                        repository = repository,
                        onOpenSource = {},
                        onSeeAllSources = {},
                        onOpenManga = {},
                        onTabSelected = {},
                        showBottomBar = false,
                        sharedGlassState = sharedState
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(
            "BrowseScreenContent must not add a nested glassSource when sharedGlassState is provided",
            1,
            sharedState.liquidState.liquefiables.size
        )
    }

    @Test
    fun moreScreen_withSharedGlassState_doesNotRegisterDuplicateGlassSource() {
        lateinit var sharedState: PanelGlassState
        composeTestRule.setContent {
            PanelTheme {
                sharedState = rememberPanelGlassState()
                Box(modifier = Modifier.fillMaxSize().glassSource(sharedState)) {
                    ui.screens.more.MoreScreenContent(
                        profile = data.profile.UserProfile(name = "Reader"),
                        themeModeName = "System",
                        cacheSize = "0 MB",
                        onOpenProfile = {},
                        onNavigateAppearance = {},
                        onNavigateReader = {},
                        onNavigateLibrary = {},
                        onNavigateDownloads = {},
                        onNavigateSources = {},
                        onNavigateBackup = {},
                        onNavigateStorage = {},
                        onNavigateAbout = {},
                        onTabSelected = {},
                        showBottomBar = false,
                        sharedGlassState = sharedState
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(
            "MoreScreenContent must not add a nested glassSource when sharedGlassState is provided",
            1,
            sharedState.liquidState.liquefiables.size
        )
    }

    @Test
    fun sourceDetailScreen_topBarButtonsRenderWithoutNestedGlassSampling() {
        val repository = FakePanelRepository()
        var backClicked = false
        composeTestRule.setContent {
            PanelTheme {
                ui.screens.browse.SourceDetailScreenContent(
                    sourceInfo = core.source.SourceInfo(
                        id = "1",
                        name = "Test Source",
                        type = "Manga",
                        languages = listOf("EN")
                    ),
                    repository = repository,
                    onBack = { backClicked = true },
                    onOpenManga = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Filter source").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun readerAndNovelSettingsSheetCards_renderWithDefaultNullGlassState() {
        composeTestRule.setContent {
            PanelTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    val settings = FakeSettingsRepository()
                    ui.screens.novelreader.NovelSettingsSheetCard(
                        settingsRepository = settings,
                        readerPrefsRepository = data.settings.FakeReaderPrefsRepository(settings)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Novel Settings").assertIsDisplayed()
    }

    @Test
    fun readerSettingsSheetCard_rendersWithDefaultNullGlassState() {
        composeTestRule.setContent {
            PanelTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    val settings = FakeSettingsRepository()
                    ui.screens.webtoonreader.ReaderSettingsSheetCard(
                        settingsRepository = settings,
                        readerPrefsRepository = data.settings.FakeReaderPrefsRepository(settings)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reading Settings").assertIsDisplayed()
    }
}
