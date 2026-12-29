package ui.screens.browse

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import core.platform.PlatformBackHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.source.BrowseFilters
import core.source.BrowseSortOrder
import core.source.MangaStatus
import core.source.SourceInfo
import core.source.SourceManga
import data.mock.FakePanelRepository
import data.mock.MockSourceInfo
import data.mock.PanelRepository
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.MangaCoverCard
import ui.components.PanelBottomNavBar
import ui.components.PanelCircleIconButton
import ui.components.PanelSearchBar
import ui.components.PanelTab
import ui.components.SourceCard
import ui.components.glass.GlassButton
import ui.components.glass.GlassButtonVariant
import ui.glass.BindGlassScrollState
import ui.glass.PanelGlassState
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.theme.LocalGlassTokens
import ui.screens.details.TitleDetailsScreen
import ui.screens.extensions.ExtensionsScreen
import ui.screens.library.LibraryScreen
import ui.screens.maintab.MainTabScreen
import ui.screens.more.MoreScreen
import ui.screens.updates.UpdatesScreen
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextPrimary
import ui.theme.TextSecondary

class BrowseScreen(
    val initialQuery: String = ""
) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: PanelRepository = koinInject()
        val settingsRepository: data.settings.SettingsRepository = koinInject()

        val rawSources by repository.getSources().collectAsState(initial = emptyList())
        val languageFilters by settingsRepository.languageFilters.collectAsState()
        val showNsfw by settingsRepository.showNsfw.collectAsState()
        val sources = remember(rawSources, languageFilters, showNsfw) {
            rawSources.filter {
                core.source.matchesSourceContentFilters(it.languages, it.isNsfw, languageFilters, showNsfw)
            }
        }
        val trending by repository.getTrending().collectAsState(initial = emptyList())

        BrowseScreenContent(
            sources = sources,
            trending = trending,
            repository = repository,
            initialQuery = initialQuery,
            onOpenSource = { source ->
                if (navigator.lastItem is BrowseScreen) {
                    navigator.push(SourceDetailScreen(source.id, source.name))
                }
            },
            onSeeAllSources = {
                if (navigator.lastItem is BrowseScreen) {
                    navigator.push(ExtensionsScreen())
                }
            },
            onOpenManga = { manga ->
                if (navigator.lastItem is BrowseScreen) {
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
            onTabSelected = { tab ->
                when (tab) {
                    PanelTab.LIBRARY -> navigator.replaceAll(MainTabScreen(PanelTab.LIBRARY))
                    PanelTab.UPDATES -> navigator.replaceAll(MainTabScreen(PanelTab.UPDATES))
                    PanelTab.BROWSE -> {}
                    PanelTab.MORE -> navigator.replaceAll(MainTabScreen(PanelTab.MORE))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseScreenContent(
    sources: List<MockSourceInfo>,
    trending: List<SourceManga>,
    repository: PanelRepository,
    onOpenSource: (MockSourceInfo) -> Unit,
    onSeeAllSources: () -> Unit,
    onOpenManga: (SourceManga) -> Unit,
    onTabSelected: (PanelTab) -> Unit,
    showBottomBar: Boolean = true,
    modifier: Modifier = Modifier,
    onModalSheetVisibilityChanged: (Boolean) -> Unit = {},
    sharedGlassState: PanelGlassState? = null,
    focusSearchTrigger: Int = 0,
    initialQuery: String = ""
) {
    val tokens = LocalGlassTokens.current
    val glassState = sharedGlassState ?: rememberPanelGlassState()
    val bgGlassState = rememberPanelGlassState()
    val listState = rememberLazyListState()
    BindGlassScrollState(glassState, listState)
    BindGlassScrollState(bgGlassState, listState)
    val repo = repository
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(focusSearchTrigger) {
        if (focusSearchTrigger > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val browseFiltersSaver = remember {
        Saver<BrowseFilters, List<Any?>>(
            save = { listOf(it.genres.toList(), it.status?.name, it.isNovel, it.sortBy.name) },
            restore = { saved ->
                BrowseFilters(
                    genres = (saved.getOrNull(0) as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet(),
                    status = (saved.getOrNull(1) as? String)?.let { name -> MangaStatus.entries.firstOrNull { it.name == name } },
                    isNovel = saved.getOrNull(2) as? Boolean,
                    sortBy = (saved.getOrNull(3) as? String)?.let { name -> BrowseSortOrder.entries.firstOrNull { it.name == name } }
                        ?: BrowseSortOrder.POPULARITY
                )
            }
        )
    }

    var searchQuery by rememberSaveable { mutableStateOf(initialQuery) }
    var filters by rememberSaveable(stateSaver = browseFiltersSaver) { mutableStateOf(BrowseFilters()) }
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }

    PlatformBackHandler(enabled = isFilterSheetOpen) {
        isFilterSheetOpen = false
    }

    LaunchedEffect(isFilterSheetOpen) {
        onModalSheetVisibilityChanged(isFilterSheetOpen)
    }

    val hasActiveFilters = filters.genres.isNotEmpty() ||
        filters.status != null ||
        filters.isNovel != null ||
        filters.sortBy != BrowseSortOrder.POPULARITY

    val isSearching = searchQuery.isNotBlank() || hasActiveFilters

    var debouncedQuery by rememberSaveable { mutableStateOf("") }
    var searchRetryTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            kotlinx.coroutines.delay(350L)
            debouncedQuery = searchQuery
        }
    }

    var selectedSourceFilter by rememberSaveable(debouncedQuery) { mutableStateOf<Long?>(null) }
    var searchResults by remember { mutableStateOf<List<SourceManga>>(emptyList()) }
    var isSearchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(debouncedQuery, filters, searchRetryTrigger) {
        if (debouncedQuery.isBlank() && !hasActiveFilters) {
            isSearchLoading = false
            searchError = null
            searchResults = emptyList()
        } else {
            isSearchLoading = true
            searchError = null
            try {
                searchResults = repo.searchManga(
                    query = debouncedQuery,
                    filters = filters
                ).first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                searchError = e.message ?: "Search failed"
                searchResults = emptyList()
            } finally {
                isSearchLoading = false
            }
        }
    }

    val sourceNameById = remember(sources) {
        sources.mapNotNull { src -> src.id.toLongOrNull()?.let { it to src.name } }.toMap()
    }

    val resultsBySource = remember(searchResults) {
        searchResults.groupBy { it.sourceId }
    }

    val displayedSearchResults = remember(searchResults, selectedSourceFilter) {
        if (selectedSourceFilter == null) searchResults
        else searchResults.filter { it.sourceId == selectedSourceFilter }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PanelBackground)
    ) {
        // Sibling background layer as glass source (never an ancestor of glassSurface)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PanelBackground)
                .glassSource(bgGlassState)
        )

        // LAYER 1: Scrollable Content Layer (marked with glassSource)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .navigationBarsPadding()
                .let { if (sharedGlassState == null) it.glassSource(glassState) else it },
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 110.dp
            )
        ) {
            // Header Bar & Search Controls
            item {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Text(
                        text = "Browse",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Discover manga, manhwa & novels",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Global Search Bar with Filter Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PanelSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            glassState = bgGlassState,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                        )

                        Box {
                            PanelCircleIconButton(
                                icon = Icons.Default.Tune,
                                contentDescription = "Filter browse",
                                size = 48.dp,
                                iconSize = 22.dp,
                                glassState = if (hasActiveFilters) null else bgGlassState,
                                backgroundColor = if (hasActiveFilters) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else tokens.regularTint,
                                borderColor = if (hasActiveFilters) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else GlassBorder,
                                onClick = { isFilterSheetOpen = true }
                            )
                            if (hasActiveFilters) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }

                    // Active Filter Tags Row
                    if (hasActiveFilters) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (filters.status != null) {
                                FilterTagChip(
                                    label = when (filters.status) {
                                        MangaStatus.ONGOING -> "Ongoing"
                                        MangaStatus.COMPLETED -> "Completed"
                                        else -> filters.status.toString()
                                    },
                                    onRemove = { filters = filters.copy(status = null) }
                                )
                            }

                            if (filters.isNovel != null) {
                                FilterTagChip(
                                    label = if (filters.isNovel == true) "Novels" else "Manga",
                                    onRemove = { filters = filters.copy(isNovel = null) }
                                )
                            }

                            if (filters.sortBy != BrowseSortOrder.POPULARITY) {
                                FilterTagChip(
                                    label = filters.sortBy.displayName,
                                    onRemove = { filters = filters.copy(sortBy = BrowseSortOrder.POPULARITY) }
                                )
                            }

                            filters.genres.forEach { genre ->
                                FilterTagChip(
                                    label = genre,
                                    onRemove = { filters = filters.copy(genres = filters.genres - genre) }
                                )
                            }

                            // Clear all action
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(tokens.shapeSm)
                                    .background(tokens.destructiveTint)
                                    .border(1.dp, tokens.destructiveBorder, tokens.shapeSm)
                                    .clickable(role = Role.Button) { filters = BrowseFilters() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Clear All",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.destructiveContent
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // DYNAMIC SECTION: Search Results or Default Catalog
            if (isSearching) {
                // Search Results Header & Source Filter Tabs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Search Results",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Text(
                            text = when {
                                isSearchLoading -> "Searching..."
                                searchError != null -> "Error"
                                else -> "${displayedSearchResults.size} titles"
                            },
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }

                    if (isSearchLoading && displayedSearchResults.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Searching sources...",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    } else if (searchError != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(tokens.shapeSm)
                                .background(tokens.destructiveTint)
                                .border(1.dp, tokens.destructiveBorder, tokens.shapeSm)
                                .clickable(role = Role.Button) { searchRetryTrigger++ }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = searchError ?: "Search failed",
                                color = tokens.destructiveContent,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Retry",
                                color = tokens.textOnGlass,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (resultsBySource.size > 1) {
                        val nonZeroSourceIds = remember(resultsBySource) {
                            resultsBySource.keys.filter { it != 0L }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item(key = "source_filter_all") {
                                val isSelected = selectedSourceFilter == null
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(tokens.shapeSm)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .border(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else GlassBorder, tokens.shapeSm)
                                        .clickable(role = Role.Tab) { selectedSourceFilter = null }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "All (${searchResults.size})",
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else tokens.textOnGlass,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }

                            items(nonZeroSourceIds, key = { it }) { sourceId ->
                                val count = resultsBySource[sourceId]?.size ?: 0
                                val srcName = sourceNameById[sourceId] ?: "Source $sourceId"
                                val isSelected = selectedSourceFilter == sourceId
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(tokens.shapeSm)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .border(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else GlassBorder, tokens.shapeSm)
                                        .clickable(role = Role.Tab) { selectedSourceFilter = sourceId }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$srcName ($count)",
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else tokens.textOnGlass,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (displayedSearchResults.isEmpty() && !isSearchLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No matching stories",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Check spelling or reset filters to see all titles",
                                    fontSize = 13.sp,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassButton(
                                    text = if (hasActiveFilters) "Reset Filters" else "Retry Search",
                                    variant = GlassButtonVariant.GLASS,
                                    onClick = {
                                        if (hasActiveFilters) {
                                            filters = BrowseFilters()
                                        } else {
                                            searchRetryTrigger++
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else if (displayedSearchResults.isNotEmpty()) {
                    // 3 in a row grid for search results
                    items(
                        items = displayedSearchResults.chunked(3),
                        key = { row -> row.joinToString("|") { "${it.sourceId}:${it.url}" } }
                    ) { rowMangas ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowMangas.forEachIndexed { index, manga ->
                                val srcName = sourceNameById[manga.sourceId]
                                val subtitle = srcName ?: (manga.genres.firstOrNull() ?: if (manga.isNovel) "Novel" else "Manga")
                                MangaCoverCard(
                                    title = manga.title,
                                    subtitle = subtitle,
                                    gradientIndex = index + 1,
                                    thumbnailUrl = manga.thumbnailUrl,
                                    onClick = { onOpenManga(manga) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // Fill empty slots in row
                            repeat(3 - rowMangas.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            } else {
                // DEFAULT VIEW: Sources Section Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sources",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(tokens.shapeSm)
                                .clickable(role = Role.Button, onClick = onSeeAllSources)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "See All",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Source Cards List (Liquid Glass Source Cards)
                if (sources.isEmpty()) {
                    item {
                        ui.components.glass.GlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            style = ui.components.glass.GlassStyle.CLEAR,
                            glassState = bgGlassState,
                            isHoveredOrFocused = true,
                            forcedQuality = ui.glass.GlassQuality.FULL,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(role = Role.Button, onClick = onSeeAllSources)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No Sources Installed",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Tap to browse and install extensions",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                } else {
                    items(sources, key = { it.id }) { source ->
                        val avatarColor = when (source.name) {
                            "MangaDex" -> Color(0xFFFF6740)
                            "Comick" -> Color(0xFF60A5FA)
                            "Asura Scans" -> Color(0xFFA855F7)
                            else -> Color(0xFF38BDF8)
                        }

                        SourceCard(
                            name = source.name,
                            type = source.type,
                            languages = source.languages,
                            avatarColor = avatarColor,
                            iconUrl = source.iconUrl,
                            glassState = bgGlassState,
                            onClick = { onOpenSource(source) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Trending Section
                if (trending.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Trending",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Trending Cards (horizontally scrollable so >3 items never squish)
                    item {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(trending, key = { it.url }) { manga ->
                                val subtitle = manga.genres.firstOrNull()
                                    ?: if (manga.isNovel) "Novel" else "Manga"
                                val idx = trending.indexOf(manga).coerceAtLeast(0)

                                MangaCoverCard(
                                    title = manga.title,
                                    subtitle = subtitle,
                                    gradientIndex = idx + 3,
                                    thumbnailUrl = manga.thumbnailUrl,
                                    onClick = { onOpenManga(manga) },
                                    modifier = Modifier.width(122.dp)
                                )
                            }
                        }
                    }
                } else if (sources.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Trending Now",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.regularTint)
                                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No trending titles available from installed sources",
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // LAYER 2: Floating Liquid Glass Bottom Navigation Dock
        if (showBottomBar) {
            PanelBottomNavBar(
                selectedTab = PanelTab.BROWSE,
                onTabSelected = onTabSelected,
                glassState = glassState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }

        // Sibling Overlay: Filter Bottom Sheet
        BrowseFilterBottomSheet(
            visible = isFilterSheetOpen,
            currentFilters = filters,
            glassState = glassState,
            onApplyFilters = { filters = it },
            onDismiss = { isFilterSheetOpen = false }
        )
    }
}

@Composable
fun FilterTagChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(tokens.shapeSm)
            .glassPress(interactionSource)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .border(1.dp, GlassBorder, tokens.shapeSm)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onRemove
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textOnGlass
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $label filter",
                tint = tokens.subtextOnGlass,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Preview
@Composable
fun BrowseScreenPreview() {
    PanelTheme {
        BrowseScreenContent(
            sources = emptyList(),
            trending = emptyList(),
            repository = FakePanelRepository(),
            onOpenSource = {},
            onSeeAllSources = {},
            onOpenManga = {},
            onTabSelected = {}
        )
    }
}
