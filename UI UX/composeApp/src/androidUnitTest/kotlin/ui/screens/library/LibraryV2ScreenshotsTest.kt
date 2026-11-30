package ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import core.source.MangaStatus
import core.source.SourceChapter
import core.source.SourceManga
import data.library.DefaultCategoryRepository
import data.mock.FakePanelRepository
import data.mock.HistoryItem
import data.mock.LibraryMangaStats
import data.mock.PanelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.components.glass.GlassSurface
import ui.glass.GlassQuality
import ui.theme.PanelTheme
import ui.theme.ThemeMode

private class ScreenshotLibraryRepository(
    private val items: List<SourceManga>,
    private val continueReading: Pair<SourceManga, SourceChapter>? = null,
    private val history: List<HistoryItem> = emptyList(),
    private val stats: Map<String, LibraryMangaStats> = emptyMap(),
    private val delegate: FakePanelRepository = FakePanelRepository()
) : PanelRepository by delegate {
    override fun getLibrary(category: String): Flow<List<SourceManga>> = flowOf(items)
    override fun getContinueReading(): Flow<Pair<SourceManga, SourceChapter>?> = flowOf(continueReading)
    override fun getRecentlyReadManga(limit: Long): Flow<List<HistoryItem>> = flowOf(history)
    override fun getLibraryStats(): Flow<Map<String, LibraryMangaStats>> = flowOf(stats)
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class LibraryV2ScreenshotsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val baseRepo = FakePanelRepository()
    private val defaultRepo: PanelRepository = object : PanelRepository by baseRepo {
        override fun getRecentlyReadManga(limit: Long): Flow<List<HistoryItem>> =
            baseRepo.getHistory().map { groups ->
                groups.flatMap { it.items }.take(limit.toInt())
            }
    }
    private val defaultCategories = DefaultCategoryRepository()

    @Test
    fun capture_library_v2_default_dark() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = defaultRepo,
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_default_dark.png")
    }

    @Test
    fun capture_library_v2_default_light() {
        composeTestRule.setContent {
            PanelTheme(darkTheme = false) {
                LibraryScreenContent(
                    repository = defaultRepo,
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 9
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_default_light.png")
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun capture_library_v2_320dp_dark() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = defaultRepo,
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_320dp_dark.png")
    }

    @Test
    fun capture_library_v2_font_1_3x_dark() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.3f)
            ) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    LibraryScreenContent(
                        repository = defaultRepo,
                        categoryRepository = defaultCategories,
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {},
                        greetingHourOverride = 14
                    )
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_font_1_3x_dark.png")
    }

    @Test
    fun capture_library_v2_font_2_0x_dark() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    LibraryScreenContent(
                        repository = defaultRepo,
                        categoryRepository = defaultCategories,
                        onOpenManga = {},
                        onResumeChapter = { _, _ -> },
                        onTabSelected = {},
                        greetingHourOverride = 20
                    )
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_font_2_0x_dark.png")
    }

    @Test
    @Config(qualifiers = "w1024dp-h1366dp-xhdpi")
    fun capture_library_v2_ipad_dark() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = defaultRepo,
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_ipad_dark.png")
    }

    @Test
    @Config(qualifiers = "w840dp-h412dp-xhdpi")
    fun capture_library_v2_landscape_dark() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = defaultRepo,
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_landscape_dark.png")
    }

    private fun edgeCaseRepository(): ScreenshotLibraryRepository {
        val longTitle = SourceManga(
            url = "manga/extremely-long",
            title = "That Time I Got Reincarnated as a Librarian in an Endless Labyrinth of Forgotten Stories",
            author = "K. Takahashi",
            status = MangaStatus.ONGOING,
            thumbnailUrl = "",
            sourceId = 1L
        )
        val cjkTitle = SourceManga(
            url = "manga/cjk-shingeki",
            title = "進撃の巨人・終末のワルキューレ",
            author = "諫山創",
            status = MangaStatus.COMPLETED,
            thumbnailUrl = "",
            sourceId = 2L
        )
        val koreanTitle = SourceManga(
            url = "manga/kr-solo",
            title = "나 혼자만 레벨업 외전",
            author = "추공",
            status = MangaStatus.ONGOING,
            thumbnailUrl = "",
            sourceId = 3L
        )
        val chapter = SourceChapter(
            url = "${longTitle.url}/ch-142",
            name = "Chapter 142: The Glass Archive",
            chapterNumber = 142f
        )
        val items = listOf(longTitle, cjkTitle, koreanTitle)
        return ScreenshotLibraryRepository(
            items = items,
            continueReading = longTitle to chapter,
            history = items.mapIndexed { index, m ->
                HistoryItem(
                    id = index.toLong(),
                    manga = m,
                    chapter = chapter,
                    readAt = 1700000000L - index * 1000L
                )
            },
            stats = mapOf(
                longTitle.url to LibraryMangaStats(mangaUrl = longTitle.url, totalChapters = 154, readChapters = 142),
                cjkTitle.url to LibraryMangaStats(mangaUrl = cjkTitle.url, totalChapters = 40, readChapters = 36),
                koreanTitle.url to LibraryMangaStats(mangaUrl = koreanTitle.url, totalChapters = 21, readChapters = 20)
            )
        )
    }

    @Test
    fun capture_library_v2_long_cjk_nocover_dark() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = edgeCaseRepository(),
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_long_cjk_nocover_dark.png")
    }

    @Test
    fun capture_library_v2_long_cjk_nocover_light() {
        composeTestRule.setContent {
            PanelTheme(darkTheme = false) {
                LibraryScreenContent(
                    repository = edgeCaseRepository(),
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 10
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_long_cjk_nocover_light.png")
    }

    @Test
    fun capture_library_v2_empty_new_user_dark() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = ScreenshotLibraryRepository(items = emptyList()),
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_empty_new_user_dark.png")
    }

    @Test
    fun capture_library_v2_single_item_dark() {
        val single = SourceManga(
            url = "manga/single-title",
            title = "Dusk Runner",
            status = MangaStatus.ONGOING,
            thumbnailUrl = "horizon_cover",
            sourceId = 1L
        )
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                LibraryScreenContent(
                    repository = ScreenshotLibraryRepository(items = listOf(single)),
                    categoryRepository = defaultCategories,
                    onOpenManga = {},
                    onResumeChapter = { _, _ -> },
                    onTabSelected = {},
                    greetingHourOverride = 20
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_single_item_dark.png")
    }

    @Test
    fun capture_library_v2_glass_contrast_over_bright_and_dark_covers() {
        val heroManga = SourceManga(
            url = "manga/contrast-check",
            title = "Radiant White & Obsidian Night",
            status = MangaStatus.ONGOING,
            thumbnailUrl = "",
            sourceId = 1L
        )
        val heroChapter = SourceChapter(
            url = "${heroManga.url}/ch-19",
            name = "Chapter 19",
            chapterNumber = 19f
        )
        val heroStats = LibraryMangaStats(mangaUrl = heroManga.url, totalChapters = 24, readChapters = 19)
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Glass over pure white & pure black",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(20.dp))
                            .padding(8.dp)
                    ) {
                        LibraryV2HeroCard(
                            manga = heroManga,
                            chapter = heroChapter,
                            stats = heroStats,
                            isIncognito = false,
                            onAssignCategory = {},
                            onOpen = {},
                            onMarkRead = {},
                            onRemove = {},
                            onResume = {}
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black, RoundedCornerShape(20.dp))
                            .padding(8.dp)
                    ) {
                        LibraryV2HeroCard(
                            manga = heroManga,
                            chapter = heroChapter,
                            stats = heroStats,
                            isIncognito = false,
                            onAssignCategory = {},
                            onOpen = {},
                            onMarkRead = {},
                            onRemove = {},
                            onResume = {}
                        )
                    }
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        forcedQuality = GlassQuality.BALANCED,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "BALANCED GlassSurface Contrast Check",
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage("screenshots/library_v2_glass_contrast.png")
    }
}
