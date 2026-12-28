package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.download.DownloadManager
import core.download.MemoryDownloadStorage
import core.extensions.ExtensionManager
import core.source.MangaStatus
import core.source.NovelContent
import core.source.SourceChapter
import core.source.SourceManga
import core.storage.InMemoryKeyValueStorage
import data.mock.FakePanelRepository
import data.mock.MockSourceInfo
import data.mock.PanelRepository
import data.profile.LibrarySummary
import data.profile.ReadingStats
import data.profile.UserProfile
import data.settings.FakeSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import ui.screens.browse.SourceDetailScreenContent
import ui.screens.details.TitleDetailsScreenContent
import ui.screens.novelreader.NovelReaderScreenContent
import ui.screens.profile.ProfileScreenContent
import ui.screens.settings.SettingsScreenContent
import ui.theme.PanelTheme
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class ReaderTtsProfileAndSourceControlsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        runCatching { stopKoin() }
    }

    @After
    fun tearDown() {
        runCatching { stopKoin() }
    }

    @Test
    fun bug07_bug08_novelTtsPauseKeepsBarAndResumeWorksAndProgressFires() {
        var progressCalls = 0
        val novel = NovelContent(
            chapterUrl = "ch/1",
            title = "Chapter 1",
            htmlBody = "<p>First paragraph of the novel.</p><p>Second paragraph of the novel.</p><p>Third paragraph.</p>",
            plainText = "First paragraph of the novel.\n\nSecond paragraph of the novel.\n\nThird paragraph."
        )

        composeTestRule.setContent {
            PanelTheme {
                val fakeSettings = FakeSettingsRepository()
                NovelReaderScreenContent(
                    chapterNumber = "Chapter 1",
                    chapterTitle = "Awakening",
                    novelContent = novel,
                    settingsRepository = fakeSettings,
                    readerPrefsRepository = data.settings.FakeReaderPrefsRepository(fakeSettings),
                    onBack = {},
                    onProgressChange = { _, _ -> progressCalls++ }
                )
            }
        }

        // Progress callback fires on load
        composeTestRule.waitUntil(timeoutMillis = 3_000) { progressCalls > 0 }
        assertTrue(progressCalls > 0)

        // Start TTS -> bar opens with Pause button
        composeTestRule.onNodeWithText("Listen").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("AUDIO READER").assertExists()

        // Pause keeps player bar visible and flips to Resume
        composeTestRule.onNodeWithContentDescription("Pause").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithContentDescription("Resume").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("AUDIO READER").assertExists()

        // Resume flips back to Pause
        composeTestRule.onNodeWithContentDescription("Resume").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun bug07_novelAudioBar320dpScaledFontScreenshot() {
        val novel = NovelContent(
            chapterUrl = "ch/1",
            title = "Chapter 1",
            htmlBody = "<p>First paragraph.</p><p>Second paragraph.</p>",
            plainText = "First paragraph.\n\nSecond paragraph."
        )
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1.3f)) {
                PanelTheme {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        val fakeSettings = FakeSettingsRepository()
                        NovelReaderScreenContent(
                            chapterNumber = "Chapter 1",
                            chapterTitle = "Awakening",
                            novelContent = novel,
                            settingsRepository = fakeSettings,
                            readerPrefsRepository = data.settings.FakeReaderPrefsRepository(fakeSettings),
                            onBack = {}
                        )
                    }
                }
            }
        }
        composeTestRule.onNodeWithText("Listen").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/checkpoint_b_novel_tts_320dp_1_3x.png")
    }

    @Test
    fun bug10_sourceDetailInitialErrorShowsRetryAndReloads() {
        var shouldFail = true
        var attempts = 0
        val delegate = FakePanelRepository()
        val failingRepo = object : PanelRepository by delegate {
            override fun getSourceCatalogue(
                sourceId: String,
                page: Int,
                query: String,
                filters: data.mock.BrowseFilters
            ): Flow<List<SourceManga>> = flow {
                attempts++
                if (shouldFail) {
                    throw RuntimeException("Offline")
                }
                emit(emptyList())
            }
        }
        val source = MockSourceInfo(id = "src1", name = "Test Source", type = "Manga", languages = listOf("EN"))

        composeTestRule.setContent {
            PanelTheme {
                SourceDetailScreenContent(
                    sourceInfo = source,
                    repository = failingRepo,
                    onBack = {},
                    onOpenManga = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Failed to load titles").assertExists()

        val attemptsBeforeRetry = attempts
        shouldFail = false
        composeTestRule.onNodeWithText("Retry").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) { attempts > attemptsBeforeRetry }
        assertTrue(attempts > attemptsBeforeRetry)
    }

    @Test
    fun bug09_extensionManagerRemoveRepositoryRemovesPersistedUrl() {
        val storage = InMemoryKeyValueStorage()
        val manager = ExtensionManager(
            storage = storage,
            panelRepository = FakePanelRepository(),
            autoSeedDefaults = false,
            deferInit = true
        )
        val url = "https://example.com/repo/index.min.json"
        val normalized = manager.addRepository(url).normalizedUrl!!
        assertTrue(normalized in manager.repoUrls.value)

        val removed = manager.removeRepository(url)
        assertTrue(removed)
        assertFalse(normalized in manager.repoUrls.value)
    }

    @Test
    fun noFakeControls_settingsSearchFiltersAndProfileHidesFakeSections() {
        composeTestRule.setContent {
            PanelTheme {
                SettingsScreenContent(
                    themeModeName = "Dark",
                    readingModeName = "Webtoon",
                    cacheSize = "12 MB",
                    onBack = {},
                    onNavigateAppearance = {},
                    onNavigateReader = {},
                    onNavigateLibrary = {},
                    onNavigateDownloads = {},
                    onNavigateSources = {},
                    onNavigateBackup = {},
                    onNavigateStorage = {},
                    onNavigateAbout = {}
                )
            }
        }

        composeTestRule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("Backup")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Backup & Restore").assertExists()
        composeTestRule.onAllNodesWithText("Appearance").assertCountEquals(0)
    }

    @Test
    fun noFakeControls_profileHidesFakeStatsAndTrackersAt320dp2xFont() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        ProfileScreenContent(
                            profile = UserProfile(name = "Reader"),
                            stats = ReadingStats(),
                            weeklyActivity = emptyList(),
                            trackers = emptyList(),
                            librarySummary = LibrarySummary(),
                            onBack = {},
                            onUpdateProfile = { _, _ -> },
                            onToggleTracker = {}
                        )
                    }
                }
            }
        }
        composeTestRule.onAllNodesWithText("Library Overview").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Trackers").assertCountEquals(0)
        composeTestRule.onRoot().captureRoboImage("screenshots/checkpoint_b_profile_320dp_2_0x.png")
    }

    @Test
    fun titleDetails_tappingDownloadedTickAndBulkChipDeletesDownloadedChapters() {
        val storage = MemoryDownloadStorage().apply {
            savePageImage("ch/1", 0, byteArrayOf(1))
            savePageImage("ch/2", 0, byteArrayOf(2))
        }
        val dm = DownloadManager(storage)
        val manga = SourceManga(
            url = "manga/test",
            title = "Test Title",
            status = MangaStatus.ONGOING
        )
        val chapters = listOf(
            SourceChapter(url = "ch/1", name = "Chapter 1", chapterNumber = 1f),
            SourceChapter(url = "ch/2", name = "Chapter 2", chapterNumber = 2f)
        )

        composeTestRule.setContent {
            PanelTheme {
                Box(modifier = Modifier.size(width = 411.dp, height = 900.dp)) {
                    TitleDetailsScreenContent(
                        manga = manga,
                        chapters = chapters,
                        onBack = {},
                        onReadChapter = {},
                        downloadManager = dm
                    )
                }
            }
        }

        // Scroll down to chapter list & quick chips, then tap the first downloaded tick
        composeTestRule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Chapter 1"))
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Delete downloaded chapter")[0].performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Delete downloaded chapter?").assertExists()
        composeTestRule.onNodeWithText("Delete").performClick()
        composeTestRule.waitForIdle()

        assertEquals(false, dm.isChapterDownloaded(manga.url, "ch/1"))
        assertEquals(true, dm.isChapterDownloaded(manga.url, "ch/2"))

        // Remaining downloaded chapter can be deleted via long-press menu on the Chapters download button
        composeTestRule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Chapters (2)"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Batch download chapters").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Delete (1)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Delete all downloaded chapters?").assertExists()
        composeTestRule.onNodeWithText("Delete").performClick()
        composeTestRule.waitForIdle()

        assertEquals(false, dm.isChapterDownloaded(manga.url, "ch/2"))
    }
}
