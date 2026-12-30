package ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import ui.components.rememberCoverImageRequest
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import core.source.SourceChapter
import core.source.SourceManga
import data.library.CategoryRepository
import data.library.DefaultCategories
import data.library.DefaultCategoryRepository
import data.mock.FakePanelRepository
import data.mock.PanelRepository
import data.settings.SettingsRepository
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import panelreader.composeapp.generated.resources.Res
import panelreader.composeapp.generated.resources.library_browse_a11y
import panelreader.composeapp.generated.resources.library_browse_button
import panelreader.composeapp.generated.resources.library_category_empty_subtitle
import panelreader.composeapp.generated.resources.library_category_empty_title
import panelreader.composeapp.generated.resources.library_clear_search
import panelreader.composeapp.generated.resources.library_empty_subtitle
import panelreader.composeapp.generated.resources.library_empty_title
import panelreader.composeapp.generated.resources.library_greeting_afternoon
import panelreader.composeapp.generated.resources.library_greeting_evening
import panelreader.composeapp.generated.resources.library_greeting_morning
import panelreader.composeapp.generated.resources.library_greeting_night
import panelreader.composeapp.generated.resources.library_empty_greeting_subtitle
import panelreader.composeapp.generated.resources.library_greeting_subtitle
import panelreader.composeapp.generated.resources.library_incognito_mark_read_notice
import panelreader.composeapp.generated.resources.library_next_chapter_section
import panelreader.composeapp.generated.resources.library_removed_snackbar
import panelreader.composeapp.generated.resources.library_reset_filters
import panelreader.composeapp.generated.resources.library_search_empty_subtitle
import panelreader.composeapp.generated.resources.library_search_empty_title
import panelreader.composeapp.generated.resources.library_show_all_categories
import panelreader.composeapp.generated.resources.library_toggle_view_grid_a11y
import panelreader.composeapp.generated.resources.library_toggle_view_list_a11y
import panelreader.composeapp.generated.resources.library_undo
import panelreader.composeapp.generated.resources.library_your_library_eyebrow
import panelreader.composeapp.generated.resources.library_your_library_title
import ui.components.CategoryPillRow
import ui.components.ContinueReadingCompactCard
import ui.components.MangaCoverCard
import ui.components.PanelBottomNavBar
import ui.components.PanelCircleIconButton
import ui.components.PanelProgressBar
import ui.components.PanelTab
import ui.glass.GlassQuality
import ui.screens.profile.ProfileScreen
import ui.components.glass.GlassButton
import ui.components.glass.GlassButtonVariant
import ui.components.glass.GlassChip
import ui.components.glass.GlassDialog
import ui.components.glass.GlassSnackbarHost
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.BindGlassScrollState
import ui.glass.GlassSurfaceContext
import ui.glass.PanelGlassState
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.theme.LocalGlassTokens
import ui.screens.browse.BrowseScreen
import ui.screens.details.TitleDetailsScreen
import ui.screens.maintab.MainTabScreen
import ui.screens.more.MoreScreen
import ui.screens.updates.UpdatesScreen
import ui.screens.novelreader.NovelReaderScreen
import ui.screens.webtoonreader.WebtoonReaderScreen
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.TextTertiary

class LibraryScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: PanelRepository = koinInject()
        val categoryRepo: CategoryRepository = koinInject()

        LibraryScreenContent(
            repository = repository,
            categoryRepository = categoryRepo,
            settingsRepository = koinInject(),
            downloadManager = koinInject(),
            profileRepository = koinInject(),
            onOpenManga = { manga ->
                if (navigator.lastItem is LibraryScreen) {
                    navigator.push(
                        TitleDetailsScreen(
                            mangaUrl = manga.url,
                            initialTitle = manga.title,
                            initialThumbnailUrl = manga.thumbnailUrl,
                            sourceId = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                        )
                    )
                }
            },
            onResumeChapter = { manga, chapter ->
                if (navigator.lastItem is LibraryScreen) {
                    val sid = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                    if (manga.isNovel) {
                        navigator.push(NovelReaderScreen(chapter.url, "Chapter ${chapter.chapterNumber}", chapter.name, manga.url, sid))
                    } else {
                        navigator.push(WebtoonReaderScreen(manga.url, chapter.url, chapter.name, sid))
                    }
                }
            },
            onTabSelected = { tab ->
                when (tab) {
                    PanelTab.LIBRARY -> {} // Current
                    PanelTab.UPDATES -> navigator.replaceAll(MainTabScreen(PanelTab.UPDATES))
                    PanelTab.BROWSE -> navigator.replaceAll(MainTabScreen(PanelTab.BROWSE))
                    PanelTab.MORE -> navigator.replaceAll(MainTabScreen(PanelTab.MORE))
                }
            },
            onOpenProfile = {
                if (navigator.lastItem is LibraryScreen) {
                    navigator.push(ProfileScreen())
                }
            }
        )
    }
}

@Suppress("ThrowsCount")
@Composable
fun LibraryScreenContent(
    repository: PanelRepository,
    categoryRepository: CategoryRepository? = null,
    settingsRepository: SettingsRepository? = null,
    downloadManager: core.download.DownloadManager? = null,
    profileRepository: data.profile.ProfileRepository? = null,
    showBottomBar: Boolean = true,
    onOpenManga: (SourceManga) -> Unit,
    onResumeChapter: (SourceManga, SourceChapter) -> Unit,
    onTabSelected: (PanelTab) -> Unit,
    onOpenProfile: () -> Unit = {},
    onGlobalSearch: () -> Unit = { onTabSelected(PanelTab.BROWSE) },
    modifier: Modifier = Modifier,
    initialSelectionMode: Boolean = false,
    initialSelectedUrls: Set<String> = emptySet(),
    onModalSheetVisibilityChanged: (Boolean) -> Unit = {},
    sharedGlassState: PanelGlassState? = null,
    greetingHourOverride: Int? = null,
    initialIsListView: Boolean = false,
    initialHasLoadedOverride: Boolean? = null
) {
    val tokens = LocalGlassTokens.current
    val showUnreadCount = settingsRepository?.showUnreadCount?.collectAsState()?.value ?: true
    val userProfile by (profileRepository?.profile?.collectAsState()
        ?: remember { mutableStateOf<data.profile.UserProfile?>(null) })
    val catRepo = remember(categoryRepository) {
        categoryRepository ?: DefaultCategoryRepository()
    }

    val glassState = sharedGlassState ?: rememberPanelGlassState()
    val bgGlassState = rememberPanelGlassState()
    val gridState = rememberLazyGridState()
    BindGlassScrollState(glassState, gridState)
    BindGlassScrollState(bgGlassState, gridState)

    val categories by catRepo.categories.collectAsState()
    val selectedCategory by catRepo.selectedCategory.collectAsState()
    val mappings by catRepo.mangaCategoryMappings.collectAsState()

    val currentCategory = categories.find { it.id == selectedCategory }
    val categoryName = currentCategory?.name ?: "All"

    var hasLoadedLibrary by remember { mutableStateOf(false) }
    val libraryFlow = remember(repository) {
        repository.getLibrary("All").onEach { hasLoadedLibrary = true }
    }
    val allLibraryItems by libraryFlow.collectAsState(initial = emptyList())
    val libraryStats by repository.getLibraryStats().collectAsState(initial = emptyMap())
    val continueReadingPair by repository.getContinueReading().collectAsState(initial = null)
    val recentlyReadItems by repository.getRecentlyReadManga(limit = 10L).collectAsState(initial = emptyList())

    // 1. Filter library items according to active category (supports explicit mappings + smart status fallback)
    val categoryFilteredItems = remember(allLibraryItems, selectedCategory, mappings, libraryStats) {
        if (selectedCategory == DefaultCategories.ALL) {
            allLibraryItems
        } else {
            allLibraryItems.filter { manga ->
                val assigned = mappings[manga.url]
                    ?: mappings[manga.title.lowercase().replace(" ", "-")]
                    ?: emptySet()
                if (selectedCategory in assigned) {
                    true
                } else if (assigned.isNotEmpty()) {
                    false
                } else {
                    val stats = libraryStats[manga.url]
                    when (selectedCategory) {
                        DefaultCategories.READING -> stats != null && stats.readChapters > 0 && stats.readChapters < stats.totalChapters
                        DefaultCategories.PLAN_TO_READ -> stats == null || stats.readChapters == 0
                        DefaultCategories.COMPLETED -> stats != null && stats.totalChapters > 0 && stats.readChapters >= stats.totalChapters
                        DefaultCategories.ON_HOLD -> manga.status == core.source.MangaStatus.ON_HIATUS
                        else -> false
                    }
                }
            }
        }
    }

    // Filter & Sorting State
    val libraryFilterSaver = remember {
        Saver<LibraryFilter, List<Any>>(
            save = {
                listOf(
                    it.status.name,
                    it.contentType.name,
                    it.readStatus.name,
                    it.downloadedOnly,
                    it.sortBy.name,
                    it.sortAscending,
                    it.bookmarkedOnly
                )
            },
            restore = { saved ->
                LibraryFilter(
                    status = MangaStatusFilter.entries.firstOrNull { e -> e.name == saved.getOrNull(0) } ?: MangaStatusFilter.ALL,
                    contentType = ContentTypeFilter.entries.firstOrNull { e -> e.name == saved.getOrNull(1) } ?: ContentTypeFilter.ALL,
                    readStatus = ReadStatusFilter.entries.firstOrNull { e -> e.name == saved.getOrNull(2) } ?: ReadStatusFilter.ALL,
                    downloadedOnly = (saved.getOrNull(3) as? Boolean) ?: false,
                    sortBy = LibrarySort.entries.firstOrNull { e -> e.name == saved.getOrNull(4) } ?: LibrarySort.TITLE,
                    sortAscending = (saved.getOrNull(5) as? Boolean) ?: true,
                    bookmarkedOnly = (saved.getOrNull(6) as? Boolean) ?: false
                )
            }
        )
    }
    var libraryFilter by rememberSaveable(stateSaver = libraryFilterSaver) { mutableStateOf(LibraryFilter()) }
    var isFilterSheetVisible by rememberSaveable { mutableStateOf(false) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val completedDownloads by (
        downloadManager?.completedDownloads
            ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList()) }
    ).collectAsState()
    val downloadedMangaUrls = remember(completedDownloads) {
        completedDownloads.map { it.manga.url }.toSet()
    }

    // 2. Filter and sort by active LibraryFilter (Status, Format, Progress, Downloaded, Sort) + searchQuery
    val filteredLibraryItems = remember(categoryFilteredItems, libraryFilter, libraryStats, searchQuery, downloadedMangaUrls) {
        val base = filterAndSortLibrary(
            items = categoryFilteredItems,
            filter = libraryFilter,
            stats = libraryStats,
            isDownloaded = { manga -> manga.url in downloadedMangaUrls }
        )
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            base
        } else {
            base.filter { manga ->
                manga.title.contains(q, ignoreCase = true) ||
                    (manga.author?.contains(q, ignoreCase = true) == true) ||
                    manga.genres.any { it.contains(q, ignoreCase = true) }
            }
        }
    }

    // Batch Selection Mode State
    val selectedUrlsSaver = remember {
        listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    }
    var isSelectionMode by rememberSaveable { mutableStateOf(initialSelectionMode) }
    var selectedMangaUrls by rememberSaveable(stateSaver = selectedUrlsSaver) { mutableStateOf(initialSelectedUrls) }

    // Modal Sheets & Dialogs State
    var isCategoryEditSheetVisible by rememberSaveable { mutableStateOf(false) }
    var isBatchMoveSheetVisible by rememberSaveable { mutableStateOf(false) }
    var showRemoveConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var isListView by rememberSaveable { mutableStateOf(initialIsListView) }
    var singleMoveTargetUrls by rememberSaveable(stateSaver = selectedUrlsSaver) { mutableStateOf(emptySet()) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isIncognito = settingsRepository?.incognitoMode?.collectAsState()?.value ?: false
    val effectiveHasLoaded = initialHasLoadedOverride ?: hasLoadedLibrary

    val currentHour = remember(greetingHourOverride) {
        greetingHourOverride ?: core.platform.currentHourOfDay()
    }
    val greetingText = when (currentHour) {
        in 5..11 -> stringResource(Res.string.library_greeting_morning)
        in 12..16 -> stringResource(Res.string.library_greeting_afternoon)
        in 17..20 -> stringResource(Res.string.library_greeting_evening)
        else -> stringResource(Res.string.library_greeting_night)
    }
    val incognitoMarkReadMsg = stringResource(Res.string.library_incognito_mark_read_notice)
    val undoLabel = stringResource(Res.string.library_undo)

    val markSingleMangaRead: (SourceManga) -> Unit = { manga ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            if (settingsRepository?.incognitoMode?.value == true) {
                snackbarHostState.showSnackbar(incognitoMarkReadMsg)
                return@launch
            }
            try {
                val sid = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                val chapters = repository.getChapters(manga.url, sid).first()
                if (chapters.isNotEmpty()) {
                    repository.markChaptersRead(chapters.map { it.url }, isRead = true)
                }
                snackbarHostState.showSnackbar("Marked \"${manga.title}\" as read")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                snackbarHostState.showSnackbar("Failed to mark \"${manga.title}\" as read")
            }
        }
    }

    val toggleFavoriteCategory: (SourceManga) -> Unit = { manga ->
        val isFav = "cat-favorites" in catRepo.mangaCategoryMappings.value[manga.url].orEmpty()
        if (isFav) {
            catRepo.batchRemoveFromCategory(setOf(manga.url), "cat-favorites")
        } else {
            catRepo.batchAssignCategory(setOf(manga.url), "cat-favorites")
        }
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = if (isFav) "Removed \"${manga.title}\" from Favorites" else "Added \"${manga.title}\" to Favorites",
                duration = SnackbarDuration.Short
            )
        }
    }

    val removeSingleMangaWithUndo: (SourceManga) -> Unit = { manga ->
        val previousCats = catRepo.mangaCategoryMappings.value[manga.url].orEmpty()
        coroutineScope.launch {
            try {
                snackbarHostState.currentSnackbarData?.dismiss()
                repository.toggleFavorite(manga, false)
                val result = snackbarHostState.showSnackbar(
                    message = "Removed \"${manga.title}\"",
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    repository.toggleFavorite(manga, true)
                    if (previousCats.isNotEmpty()) {
                        catRepo.setMangaCategories(manga.url, previousCats)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                snackbarHostState.showSnackbar("Failed to remove \"${manga.title}\"")
            }
        }
    }

    core.platform.PlatformBackHandler(
        enabled = showRemoveConfirmDialog ||
            isBatchMoveSheetVisible ||
            singleMoveTargetUrls.isNotEmpty() ||
            isCategoryEditSheetVisible ||
            isFilterSheetVisible ||
            isSelectionMode ||
            isSearchActive
    ) {
        when {
            showRemoveConfirmDialog -> showRemoveConfirmDialog = false
            isBatchMoveSheetVisible -> isBatchMoveSheetVisible = false
            singleMoveTargetUrls.isNotEmpty() -> singleMoveTargetUrls = emptySet()
            isCategoryEditSheetVisible -> isCategoryEditSheetVisible = false
            isFilterSheetVisible -> isFilterSheetVisible = false
            isSelectionMode -> {
                isSelectionMode = false
                selectedMangaUrls = emptySet()
            }
            isSearchActive -> {
                isSearchActive = false
                searchQuery = ""
            }
        }
    }

    val isAnyModalSheetOpen = isFilterSheetVisible ||
        isCategoryEditSheetVisible ||
        isBatchMoveSheetVisible ||
        singleMoveTargetUrls.isNotEmpty()
    LaunchedEffect(isAnyModalSheetOpen, isSelectionMode) {
        onModalSheetVisibilityChanged(isAnyModalSheetOpen || isSelectionMode)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sibling background layer as glass source (never an ancestor of glassSurface)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .glassSource(bgGlassState)
        ) {
            // Subtle top ambient gradient using theme accent tokens (zero hardcoded hex)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Main scrollable content (glass sampling source only when standalone, not nested under MainTabScreen's glassSource)
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 132.dp),
            modifier = Modifier
                .fillMaxSize()
                .let { if (sharedGlassState == null) it.glassSource(glassState) else it },
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 152.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Bar
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    if (isSelectionMode) {
                        // BATCH SELECTION MODE HEADER
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PanelCircleIconButton(
                                    icon = Icons.Default.Close,
                                    contentDescription = "Exit selection mode",
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                    glassState = null,
                                    onClick = {
                                        isSelectionMode = false
                                        selectedMangaUrls = emptySet()
                                    }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${selectedMangaUrls.size} Selected",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Select All / Deselect All
                            val allSelected = filteredLibraryItems.isNotEmpty() &&
                                    selectedMangaUrls.size == filteredLibraryItems.size
                            GlassChip(
                                label = if (allSelected) "Deselect All" else "Select All",
                                selected = allSelected,
                                onClick = {
                                    selectedMangaUrls = if (allSelected) {
                                        emptySet()
                                    } else {
                                        filteredLibraryItems.map { it.url }.toSet()
                                    }
                                }
                            )
                        }
                    } else {
                        // V2 TOP ROW: Avatar (opens Profile) + Scrolling Category Chips (NO filter/select/search here)
                        LibraryV2HeaderRow(
                            categories = categories.sortedBy { it.order }.map { it.name },
                            selectedCategory = categoryName,
                            onOpenProfile = onOpenProfile,
                            userProfile = userProfile,
                            glassState = bgGlassState,
                            onCategorySelected = { name ->
                                val found = categories.find { it.name == name }
                                if (found != null) {
                                    catRepo.selectCategory(found.id)
                                }
                            },
                            onEditCategoriesClick = {
                                isCategoryEditSheetVisible = true
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // V2 GREETING LINE: Time-based greeting + Filter/Select/Search (collapses at <=360dp or >=1.5x fontScale)
                        val isLibraryEmpty = effectiveHasLoaded && allLibraryItems.isEmpty() && recentlyReadItems.isEmpty()
                        LibraryV2GreetingRow(
                            greetingText = greetingText,
                            subtitleText = stringResource(
                                if (isLibraryEmpty) Res.string.library_empty_greeting_subtitle
                                else Res.string.library_greeting_subtitle
                            ),
                            hasActiveFilter = libraryFilter.isActive,
                            isSearchActive = isSearchActive,
                            glassState = bgGlassState,
                            onOpenFilter = { isFilterSheetVisible = true },
                            onEnterSelection = { isSelectionMode = true },
                            onToggleSearch = {
                                if (isSearchActive) {
                                    isSearchActive = false
                                    searchQuery = ""
                                } else {
                                    isSearchActive = true
                                }
                            },
                            onUpdateFiltered = if (filteredLibraryItems.isNotEmpty()) {
                                {
                                    val targets = filteredLibraryItems.map { it.url }.toSet()
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("Updating ${targets.size} title${if (targets.size == 1) "" else "s"}…")
                                        try {
                                            val newChapters = repository.refreshFilteredLibraryUpdates(targets)
                                            val msg = if (newChapters > 0) {
                                                "Found $newChapters new chapter${if (newChapters == 1) "" else "s"}"
                                            } else {
                                                "Filtered titles are up to date"
                                            }
                                            snackbarHostState.showSnackbar(msg)
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (_: Throwable) {
                                            snackbarHostState.showSnackbar("Failed to update filtered titles")
                                        }
                                    }
                                }
                            } else null
                        )

                        AnimatedVisibility(visible = isSearchActive) {
                            androidx.compose.material3.OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "Search library by title or author...",
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        androidx.compose.material3.IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear search",
                                                tint = TextSecondary
                                            )
                                        }
                                    }
                                } else null,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            )
                        }

                        // Active Filter Chips Strip
                        if (libraryFilter.isActive) {
                            Spacer(modifier = Modifier.height(10.dp))
                            ActiveFilterPillRow(
                                filter = libraryFilter,
                                onUpdateFilter = { libraryFilter = it },
                                onResetAll = { libraryFilter = LibraryFilter() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // V2 CAROUSEL & HERO CARD (hidden in selection mode, loading state, or new-user empty state)
            val isNewUserEmpty = effectiveHasLoaded && allLibraryItems.isEmpty() && recentlyReadItems.isEmpty()
            val showDiscoverySections = !isSelectionMode && effectiveHasLoaded && !isNewUserEmpty

            if (showDiscoverySections && recentlyReadItems.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 2.dp)
                    ) {
                        items(recentlyReadItems, key = { it.manga.url }) { recentItem ->
                            val stats = libraryStats[recentItem.manga.url]
                            val unread = if (stats != null) (stats.totalChapters - stats.readChapters).coerceAtLeast(0) else null
                            LibraryV2CarouselCard(
                                manga = recentItem.manga,
                                chapter = recentItem.chapter,
                                unreadCount = unread,
                                showUnreadBadge = showUnreadCount,
                                onResume = { onResumeChapter(recentItem.manga, recentItem.chapter) },
                                onOpen = { onOpenManga(recentItem.manga) }
                            )
                        }
                    }
                }
            }

            if (showDiscoverySections) {
                val heroPair = continueReadingPair ?: recentlyReadItems.firstOrNull()?.let { it.manga to it.chapter }
                if (heroPair != null) {
                    val (heroManga, heroChapter) = heroPair
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                text = stringResource(Res.string.library_next_chapter_section),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val isHeroFav = "cat-favorites" in (mappings[heroManga.url] ?: emptySet())
                            LibraryV2HeroCard(
                                manga = heroManga,
                                chapter = heroChapter,
                                stats = libraryStats[heroManga.url],
                                isIncognito = isIncognito,
                                isFavorite = isHeroFav,
                                glassState = bgGlassState,
                                onToggleFavorite = { toggleFavoriteCategory(heroManga) },
                                onAssignCategory = { singleMoveTargetUrls = setOf(heroManga.url) },
                                onOpen = { onOpenManga(heroManga) },
                                onMarkRead = { markSingleMangaRead(heroManga) },
                                onRemove = { removeSingleMangaWithUndo(heroManga) },
                                onResume = { onResumeChapter(heroManga, heroChapter) }
                            )
                        }
                    }
                }
            }

            // "Your Library" Section Header + List/Grid Toggle
            if (!isNewUserEmpty || !effectiveHasLoaded) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stringResource(Res.string.library_your_library_eyebrow),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(Res.string.library_your_library_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LibraryRoundedIconButton(
                            icon = if (isListView) Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = if (isListView) {
                                stringResource(Res.string.library_toggle_view_grid_a11y)
                            } else {
                                stringResource(Res.string.library_toggle_view_list_a11y)
                            },
                            onClick = { isListView = !isListView }
                        )
                    }
                }
            }

            // Loading Skeleton / Empty States
            if (!effectiveHasLoaded) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LibraryV2SkeletonCard()
                }
            } else if (filteredLibraryItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val hasQuery = searchQuery.isNotBlank()
                    GlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        style = GlassStyle.CLEAR,
                        context = GlassSurfaceContext.STANDARD,
                        glassState = bgGlassState,
                        isHoveredOrFocused = true,
                        forcedQuality = GlassQuality.FULL,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (isNewUserEmpty) 32.dp else 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = when {
                                    libraryFilter.isActive || hasQuery -> stringResource(Res.string.library_search_empty_title)
                                    selectedCategory != DefaultCategories.ALL -> stringResource(Res.string.library_category_empty_title)
                                    else -> stringResource(Res.string.library_empty_title)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    libraryFilter.isActive || hasQuery -> stringResource(Res.string.library_search_empty_subtitle)
                                    selectedCategory != DefaultCategories.ALL -> stringResource(Res.string.library_category_empty_subtitle, categoryName)
                                    else -> stringResource(Res.string.library_empty_subtitle)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            when {
                                hasQuery && !libraryFilter.isActive -> {
                                    GlassButton(
                                        text = stringResource(Res.string.library_clear_search),
                                        variant = GlassButtonVariant.GLASS,
                                        onClick = { searchQuery = "" }
                                    )
                                }
                                libraryFilter.isActive || hasQuery -> {
                                    GlassButton(
                                        text = stringResource(Res.string.library_reset_filters),
                                        variant = GlassButtonVariant.GLASS,
                                        onClick = {
                                            libraryFilter = LibraryFilter()
                                            searchQuery = ""
                                        }
                                    )
                                }
                                selectedCategory != DefaultCategories.ALL -> {
                                    GlassButton(
                                        text = stringResource(Res.string.library_show_all_categories),
                                        variant = GlassButtonVariant.GLASS,
                                        onClick = { catRepo.selectCategory(DefaultCategories.ALL) }
                                    )
                                }
                                else -> {
                                    GlassButton(
                                        text = stringResource(Res.string.library_browse_button),
                                        variant = GlassButtonVariant.PRIMARY,
                                        onClick = { onTabSelected(PanelTab.BROWSE) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isListView) {
                // Grouped BALANCED Glass List View (V2 default)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        style = GlassStyle.REGULAR,
                        context = GlassSurfaceContext.STANDARD,
                        forcedQuality = GlassQuality.BALANCED,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredLibraryItems.forEachIndexed { idx, manga ->
                                val isSelected = manga.url in selectedMangaUrls
                                LibraryV2ListRow(
                                    manga = manga,
                                    stats = libraryStats[manga.url],
                                    isSelected = isSelected,
                                    isSelectionMode = isSelectionMode,
                                    showUnreadBadge = showUnreadCount,
                                    isIncognito = isIncognito,
                                    onClick = {
                                        if (isSelectionMode) {
                                            selectedMangaUrls = if (isSelected) {
                                                selectedMangaUrls - manga.url
                                            } else {
                                                selectedMangaUrls + manga.url
                                            }
                                        } else {
                                            onOpenManga(manga)
                                        }
                                    },
                                    onLongClick = {
                                        if (!isSelectionMode) {
                                            isSelectionMode = true
                                            selectedMangaUrls = setOf(manga.url)
                                        } else {
                                            selectedMangaUrls = if (isSelected) {
                                                selectedMangaUrls - manga.url
                                            } else {
                                                selectedMangaUrls + manga.url
                                            }
                                        }
                                    },
                                    onOpen = { onOpenManga(manga) },
                                    onMoveToCategory = { singleMoveTargetUrls = setOf(manga.url) },
                                    onMarkRead = { markSingleMangaRead(manga) },
                                    onRemove = { removeSingleMangaWithUndo(manga) }
                                )
                                if (idx < filteredLibraryItems.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        thickness = 0.5.dp
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Side-by-side Large Cover Grid View (V2 default)
                itemsIndexed(filteredLibraryItems, key = { _, manga -> manga.url }) { _, manga ->
                    val isSelected = manga.url in selectedMangaUrls
                    val isMangaFav = "cat-favorites" in (mappings[manga.url] ?: emptySet())
                    LibraryV2GridCard(
                        manga = manga,
                        stats = libraryStats[manga.url],
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        showUnreadBadge = showUnreadCount,
                        isIncognito = isIncognito,
                        isFavorite = isMangaFav,
                        onToggleFavorite = { toggleFavoriteCategory(manga) },
                        onClick = {
                            if (isSelectionMode) {
                                selectedMangaUrls = if (isSelected) {
                                    selectedMangaUrls - manga.url
                                } else {
                                    selectedMangaUrls + manga.url
                                }
                            } else {
                                onOpenManga(manga)
                            }
                        },
                        onLongClick = {
                            if (!isSelectionMode) {
                                isSelectionMode = true
                                selectedMangaUrls = setOf(manga.url)
                            } else {
                                selectedMangaUrls = if (isSelected) {
                                    selectedMangaUrls - manga.url
                                } else {
                                    selectedMangaUrls + manga.url
                                }
                            }
                        },
                        onOpen = { onOpenManga(manga) },
                        onMoveToCategory = { singleMoveTargetUrls = setOf(manga.url) },
                        onMarkRead = { markSingleMangaRead(manga) },
                        onRemove = { removeSingleMangaWithUndo(manga) }
                    )
                }
            }
        }

        // Status bar scrim so scrolled cards and chips never collide raw with clock/battery
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.90f))
        )

        // LAYER 2: Floating Bottom Bars
        if (isSelectionMode) {
            // FLOATING LIQUID GLASS BATCH ACTION BAR
            BatchActionBar(
                selectedCount = selectedMangaUrls.size,
                onMove = { isBatchMoveSheetVisible = true },
                onMarkRead = {
                    val targetUrls = selectedMangaUrls
                    val selectedMangas = allLibraryItems.filter { it.url in targetUrls }
                    selectedMangaUrls = emptySet()
                    isSelectionMode = false
                    coroutineScope.launch {
                        if (settingsRepository?.incognitoMode?.value == true) {
                            snackbarHostState.showSnackbar("Incognito mode: reading state not saved")
                            return@launch
                        }
                        try {
                            selectedMangas.forEach { manga ->
                                val sid = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                                val chapters = repository.getChapters(manga.url, sid).first()
                                if (chapters.isNotEmpty()) {
                                    repository.markChaptersRead(chapters.map { it.url }, isRead = true)
                                }
                            }
                            snackbarHostState.showSnackbar(
                                "Marked ${selectedMangas.size} title${if (selectedMangas.size == 1) "" else "s"} as read"
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            snackbarHostState.showSnackbar("Failed to mark selected titles as read")
                        }
                    }
                },
                onDownload = {
                    val targetUrls = selectedMangaUrls
                    val selectedMangas = allLibraryItems.filter { it.url in targetUrls }
                    selectedMangaUrls = emptySet()
                    isSelectionMode = false
                    val dm = downloadManager
                    if (dm == null) {
                        coroutineScope.launch { snackbarHostState.showSnackbar("Download manager unavailable") }
                        return@BatchActionBar
                    }
                    coroutineScope.launch {
                        try {
                            var enqueuedTitles = 0
                            selectedMangas.forEach { manga ->
                                val sid = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                                val chapters = repository.getChapters(manga.url, sid).first()
                                if (chapters.isNotEmpty()) {
                                    dm.enqueue(manga, chapters)
                                    enqueuedTitles++
                                }
                            }
                            snackbarHostState.showSnackbar(
                                if (enqueuedTitles > 0) {
                                    "Queued downloads for $enqueuedTitles title${if (enqueuedTitles == 1) "" else "s"}"
                                } else {
                                    "No chapters found to download"
                                }
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            snackbarHostState.showSnackbar("Failed to queue downloads")
                        }
                    }
                },
                onRemove = {
                    if (selectedMangaUrls.isNotEmpty()) {
                        showRemoveConfirmDialog = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            )
        } else if (showBottomBar) {
            // Solid-bottom fade scrim so content behind the navbar never blurs or glows through the dock
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.28f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                            0.45f to MaterialTheme.colorScheme.background,
                            1.0f to MaterialTheme.colorScheme.background
                        )
                    )
            )
            // STANDARD NAVIGATION DOCK (hides in selection mode)
            PanelBottomNavBar(
                selectedTab = PanelTab.LIBRARY,
                onTabSelected = onTabSelected,
                glassState = bgGlassState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .fillMaxWidth()
            )
        }

        // LAYER 3: Category Edit Sheet Modal
        CategoryEditSheet(
            categories = categories,
            isVisible = isCategoryEditSheetVisible,
            onDismiss = { isCategoryEditSheetVisible = false },
            onAddCategory = { newName ->
                catRepo.addCategory(newName)
            },
            onAddCategoryResult = { newName ->
                catRepo.addCategory(newName)
            },
            onDeleteCategory = { catId ->
                catRepo.deleteCategory(catId)
            },
            onMoveCategory = { fromIdx, toIdx ->
                val sorted = categories.sortedBy { it.order }.toMutableList()
                if (fromIdx in sorted.indices && toIdx in sorted.indices) {
                    val item = sorted.removeAt(fromIdx)
                    sorted.add(toIdx, item)
                    catRepo.reorderCategories(sorted.map { it.id })
                }
            }
        )

        // LAYER 4: Batch / Single-Title Move Sheet Modal
        val activeMoveUrls = if (singleMoveTargetUrls.isNotEmpty()) singleMoveTargetUrls else selectedMangaUrls
        BatchMoveSheet(
            categories = categories.filter { it.id != DefaultCategories.ALL },
            selectedCount = activeMoveUrls.size,
            isVisible = isBatchMoveSheetVisible || singleMoveTargetUrls.isNotEmpty(),
            onDismiss = {
                isBatchMoveSheetVisible = false
                singleMoveTargetUrls = emptySet()
            },
            onSelectCategory = { targetCategory ->
                catRepo.batchAssignCategory(activeMoveUrls, targetCategory.id)
                isBatchMoveSheetVisible = false
                singleMoveTargetUrls = emptySet()
                isSelectionMode = false
                selectedMangaUrls = emptySet()
            }
        )

        // LAYER 5: Library Filter & Sort Sheet Modal
        LibraryFilterSheet(
            filter = libraryFilter,
            isVisible = isFilterSheetVisible,
            onDismiss = { isFilterSheetVisible = false },
            onApply = { libraryFilter = it }
        )

        if (showRemoveConfirmDialog) {
            val count = selectedMangaUrls.size
            val tokens = LocalGlassTokens.current
            GlassDialog(
                title = "Remove from library?",
                onDismissRequest = { showRemoveConfirmDialog = false },
                confirmText = "Remove",
                isDestructive = true,
                onConfirm = {
                    val targetUrls = selectedMangaUrls
                    val selectedMangas = allLibraryItems.filter { it.url in targetUrls }
                    showRemoveConfirmDialog = false
                    selectedMangaUrls = emptySet()
                    isSelectionMode = false
                    coroutineScope.launch {
                        try {
                            selectedMangas.forEach { manga ->
                                repository.toggleFavorite(manga, false)
                            }
                            snackbarHostState.showSnackbar(
                                "Removed ${selectedMangas.size} title${if (selectedMangas.size == 1) "" else "s"} from library"
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            snackbarHostState.showSnackbar("Failed to remove selected titles")
                        }
                    }
                }
            ) {
                Text(
                    text = "Remove $count selected title${if (count == 1) "" else "s"} from your library?",
                    color = tokens.subtextOnGlass
                )
            }
        }

        GlassSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 88.dp)
        )
    }
}

@Composable
private fun BatchActionBar(
    selectedCount: Int,
    onMove: () -> Unit,
    onMarkRead: () -> Unit,
    onDownload: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSelection = selectedCount > 0
    val tokens = LocalGlassTokens.current

    GlassSurface(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth(),
        shape = tokens.shapeMd,
        style = GlassStyle.SHEET,
        context = GlassSurfaceContext.STANDARD
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BatchActionButton(
                icon = Icons.AutoMirrored.Filled.DriveFileMove,
                label = "Move",
                enabled = hasSelection,
                onClick = onMove,
                modifier = Modifier.weight(1f)
            )
            BatchActionButton(
                icon = Icons.Default.DoneAll,
                label = "Mark Read",
                enabled = hasSelection,
                onClick = onMarkRead,
                modifier = Modifier.weight(1f)
            )
            BatchActionButton(
                icon = Icons.Default.Download,
                label = "Download",
                enabled = hasSelection,
                onClick = onDownload,
                modifier = Modifier.weight(1f)
            )
            BatchActionButton(
                icon = Icons.Default.Delete,
                label = "Remove",
                enabled = hasSelection,
                contentColor = tokens.destructiveContent,
                onClick = onRemove,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BatchActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    contentColor: Color = LocalGlassTokens.current.textOnGlass,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val interaction = remember { MutableInteractionSource() }
    val color = if (enabled) contentColor else tokens.subtextOnGlass.copy(alpha = tokens.disabledAlpha)

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(tokens.shapeSm)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ContinueReadingCard(
    manga: SourceManga,
    chapter: SourceChapter,
    progress: Float,
    progressText: String,
    onResume: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.regularTint)
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail with cover artwork or fallback
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(70.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            if (tokens.isDark) {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surface
                                )
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        )
                    )
                    .border(1.dp, GlassBorderStrong, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                val imageUrl = manga.thumbnailUrl
                if (!imageUrl.isNullOrBlank() && (imageUrl.startsWith("http://", ignoreCase = true) || imageUrl.startsWith("https://", ignoreCase = true))) {
                    AsyncImage(
                        model = rememberCoverImageRequest(imageUrl, widthPx = 220, heightPx = 280),
                        contentDescription = manga.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = manga.title.take(1),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Title, Chapter, Progress Bar
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = manga.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = chapter.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PanelProgressBar(
                        progress = progress,
                        modifier = Modifier.weight(1f),
                        height = 4.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Resume Button
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(tokens.shapeSm)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)),
                        role = Role.Button,
                        onClick = onResume
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Resume",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Preview
@Composable
fun LibraryScreenPreview() {
    PanelTheme {
        LibraryScreenContent(
            repository = FakePanelRepository(),
            onOpenManga = {},
            onResumeChapter = { _, _ -> },
            onTabSelected = {}
        )
    }
}
