package ui.screens.updates

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.CancellationException
import ui.glass.BindGlassScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import core.logging.AppCoroutineExceptionHandler
import core.logging.launchSafe
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import ui.components.rememberCoverImageRequest
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.source.SourceChapter
import core.source.SourceManga
import data.mock.HistoryGroup
import data.mock.MockUpdateGroup
import data.mock.PanelRepository
import data.updates.ReleaseSchedulePredictor
import data.updates.UpcomingRelease
import data.updates.UpdateErrorEntry
import core.platform.currentTimeMillis
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.GlassSegmentedControl
import ui.components.HistoryItemCard
import ui.components.glass.GlassDialog
import ui.components.glass.GlassSnackbarHost
import ui.theme.LocalGlassTokens
import ui.components.PanelBottomNavBar
import ui.components.PanelTab
import ui.components.UpdateItemCard
import ui.components.formatRelativeTime
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.screens.browse.BrowseScreen
import ui.screens.details.TitleDetailsScreen
import ui.screens.library.LibraryScreen
import ui.screens.maintab.MainTabScreen
import ui.screens.more.MoreScreen
import ui.screens.novelreader.NovelReaderScreen
import ui.screens.webtoonreader.WebtoonReaderScreen
import ui.theme.CapsuleShape
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextPrimary
import ui.theme.TextSecondary

class UpdatesScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: PanelRepository = koinInject()
        val downloadManager: core.download.DownloadManager = koinInject()
        val coroutineScope = rememberCoroutineScope { AppCoroutineExceptionHandler }
        val snackbarHostState = remember { SnackbarHostState() }

        val updateGroups by repository.getUpdates().collectAsState(initial = emptyList())
        val historyGroups by repository.getHistory().collectAsState(initial = emptyList())
        val updateErrors by repository.getUpdateErrors().collectAsState(initial = emptyList())
        val upcomingReleases by repository.getUpcomingReleases().collectAsState(initial = emptyList())
        var isRefreshingUpdates by remember { mutableStateOf(false) }

        UpdatesScreenContent(
            updateGroups = updateGroups,
            historyGroups = historyGroups,
            updateErrors = updateErrors,
            upcomingReleases = upcomingReleases,
            isRefreshingUpdates = isRefreshingUpdates,
            onRefreshUpdates = {
                if (!isRefreshingUpdates) {
                    isRefreshingUpdates = true
                    coroutineScope.launch {
                        try {
                            val newChapters = repository.refreshLibraryUpdates()
                            val msg = if (newChapters > 0) {
                                "Found $newChapters new chapter${if (newChapters == 1) "" else "s"}"
                            } else {
                                "All caught up — no new updates"
                            }
                            snackbarHostState.showSnackbar(msg)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            snackbarHostState.showSnackbar("Failed to refresh updates")
                        } finally {
                            isRefreshingUpdates = false
                        }
                    }
                }
            },
            onRetryUpdateError = { manga ->
                coroutineScope.launchSafe(
                    tag = "UpdatesScreen",
                    onError = {
                        coroutineScope.launchSafe("UpdatesScreen", onError = {}) {
                            snackbarHostState.showSnackbar("Retry failed for ${manga.title}")
                        }
                    }
                ) {
                    val found = repository.refreshFilteredLibraryUpdates(setOf(manga.url))
                    val msg = if (found > 0) "Found $found new for ${manga.title}" else "Retried ${manga.title}"
                    snackbarHostState.showSnackbar(msg)
                }
            },
            onClearUpdateErrors = {
                coroutineScope.launchSafe("UpdatesScreen", onError = {}) {
                    repository.clearUpdateErrors()
                }
            },
            onClearUpdates = {
                coroutineScope.launchSafe(
                    tag = "UpdatesScreen",
                    onError = {
                        coroutineScope.launchSafe("UpdatesScreen", onError = {}) {
                            snackbarHostState.showSnackbar("Could not clear updates. Please try again.")
                        }
                    }
                ) {
                    repository.clearLibraryUpdates()
                }
            },
            onDownloadUpdate = { manga, chapter ->
                downloadManager.enqueue(manga, listOf(chapter))
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Queued ${chapter.name}")
                }
            },
            onDownloadChapters = { manga, chapters ->
                downloadManager.enqueue(manga, chapters)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Queued ${chapters.size} chapters")
                }
            },
            onOpenManga = { manga ->
                navigator.push(
                    TitleDetailsScreen(
                        mangaUrl = manga.url,
                        initialTitle = manga.title,
                        initialThumbnailUrl = manga.thumbnailUrl,
                        sourceId = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                    )
                )
            },
            onResumeChapter = { manga, chapter ->
                val sid = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                if (manga.isNovel) {
                    navigator.push(NovelReaderScreen(chapter.url, "Chapter ${chapter.chapterNumber}", chapter.name, manga.url, sid))
                } else {
                    navigator.push(WebtoonReaderScreen(manga.url, chapter.url, chapter.name, sid))
                }
            },
            onDeleteHistoryItem = { historyId ->
                coroutineScope.launchSafe(
                    tag = "UpdatesScreen",
                    onError = {
                        coroutineScope.launchSafe("UpdatesScreen", onError = {}) {
                            snackbarHostState.showSnackbar("Could not delete history entry. Please try again.")
                        }
                    }
                ) {
                    repository.deleteHistoryItem(historyId)
                }
            },
            onClearAllHistory = {
                coroutineScope.launchSafe(
                    tag = "UpdatesScreen",
                    onError = {
                        coroutineScope.launchSafe("UpdatesScreen", onError = {}) {
                            snackbarHostState.showSnackbar("Could not clear reading history. Please try again.")
                        }
                    }
                ) {
                    repository.clearAllHistory()
                }
            },
            snackbarHostState = snackbarHostState,
            onTabSelected = { tab ->
                when (tab) {
                    PanelTab.LIBRARY -> navigator.replaceAll(MainTabScreen(PanelTab.LIBRARY))
                    PanelTab.UPDATES -> {} // Current
                    PanelTab.BROWSE -> navigator.replaceAll(MainTabScreen(PanelTab.BROWSE))
                    PanelTab.MORE -> navigator.replaceAll(MainTabScreen(PanelTab.MORE))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreenContent(
    updateGroups: List<MockUpdateGroup>,
    historyGroups: List<HistoryGroup> = emptyList(),
    updateErrors: List<UpdateErrorEntry> = emptyList(),
    upcomingReleases: List<UpcomingRelease> = emptyList(),
    isRefreshingUpdates: Boolean = false,
    onRefreshUpdates: () -> Unit = {},
    onRetryUpdateError: ((SourceManga) -> Unit)? = null,
    onClearUpdateErrors: (() -> Unit)? = null,
    onClearUpdates: (() -> Unit)? = null,
    onDownloadUpdate: ((SourceManga, SourceChapter) -> Unit)? = null,
    onDownloadChapters: ((SourceManga, List<SourceChapter>) -> Unit)? = null,
    onOpenManga: (SourceManga) -> Unit,
    onResumeChapter: (SourceManga, SourceChapter) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit = {},
    onClearAllHistory: () -> Unit = {},
    onTabSelected: (PanelTab) -> Unit,
    showBottomBar: Boolean = true,
    sharedGlassState: ui.glass.PanelGlassState? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val glassState = sharedGlassState ?: rememberPanelGlassState()
    val bgGlassState = rememberPanelGlassState()
    val listState = rememberLazyListState()
    BindGlassScrollState(glassState, listState)
    BindGlassScrollState(bgGlassState, listState)
    var selectedTab by rememberSaveable { mutableStateOf("Updates") }
    val tabs = listOf("Updates", "Upcoming", "History")
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearUpdatesDialog by remember { mutableStateOf(false) }
    var showUpdateErrorsDialog by remember { mutableStateOf(false) }

    if (showClearUpdatesDialog) {
        GlassDialog(
            title = "Clear Updates?",
            onDismissRequest = { showClearUpdatesDialog = false },
            confirmText = "Clear",
            isDestructive = true,
            onConfirm = {
                showClearUpdatesDialog = false
                onClearUpdates?.invoke()
            }
        ) {
            Text(
                text = "This removes items from the Updates feed without deleting chapters or reading progress.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.subtextOnGlass
            )
        }
    }

    if (showUpdateErrorsDialog) {
        GlassDialog(
            title = "Update Errors (${updateErrors.size})",
            onDismissRequest = { showUpdateErrorsDialog = false },
            confirmText = if (onClearUpdateErrors != null) "Dismiss All" else "Close",
            onConfirm = {
                showUpdateErrorsDialog = false
                onClearUpdateErrors?.invoke()
            }
        ) {
            if (updateErrors.isEmpty()) {
                Text(
                    text = "No update errors.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.subtextOnGlass
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    updateErrors.take(10).forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.clearTint)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = entry.manga.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            if (onRetryUpdateError != null) {
                                TextButton(onClick = { onRetryUpdateError(entry.manga) }) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                    if (updateErrors.size > 10) {
                        Text(
                            text = "And ${updateErrors.size - 10} more failed titles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtextOnGlass
                        )
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        val tokens = LocalGlassTokens.current
        GlassDialog(
            title = "Clear Reading History?",
            onDismissRequest = { showClearHistoryDialog = false },
            confirmText = "Clear All",
            isDestructive = true,
            onConfirm = {
                showClearHistoryDialog = false
                onClearAllHistory()
            }
        ) {
            Text(
                text = "This will remove all reading history entries. This action cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.subtextOnGlass
            )
        }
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
        )

        // LAYER 1: Scrollable Content Layer (marked with glassSource)
        PullToRefreshBox(
            isRefreshing = selectedTab == "Updates" && isRefreshingUpdates,
            onRefresh = {
                if (selectedTab == "Updates") onRefreshUpdates()
            },
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .let { if (sharedGlassState == null) it.glassSource(glassState) else it },
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 110.dp
            )
        ) {
            // Header Bar & Glass Segmented Control
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedTab,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            letterSpacing = (-0.5).sp
                        )

                        if (selectedTab == "Updates") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (updateErrors.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(tokens.radiusSm))
                                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                                            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(tokens.radiusSm))
                                            .clickable(role = Role.Button) { showUpdateErrorsDialog = true }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ErrorOutline,
                                                contentDescription = "Update errors",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "${updateErrors.size}",
                                                color = MaterialTheme.colorScheme.error,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (updateGroups.isNotEmpty() && onClearUpdates != null) {
                                    ui.components.PanelCircleIconButton(
                                        icon = Icons.Default.DeleteOutline,
                                        contentDescription = "Clear updates",
                                        size = 48.dp,
                                        iconSize = 20.dp,
                                        glassState = bgGlassState,
                                        onClick = { showClearUpdatesDialog = true }
                                    )
                                }
                                val infiniteTransition = rememberInfiniteTransition(label = "updates_refresh_spin")
                                val spinAngle by infiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 360f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 850, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                    ),
                                    label = "refresh_rotation"
                                )
                                ui.components.PanelCircleIconButton(
                                    icon = Icons.Default.Refresh,
                                    contentDescription = "Refresh updates",
                                    size = 48.dp,
                                    iconSize = 20.dp,
                                    glassState = bgGlassState,
                                    modifier = Modifier.graphicsLayer {
                                        rotationZ = if (isRefreshingUpdates) spinAngle else 0f
                                    },
                                    onClick = onRefreshUpdates
                                )
                            }
                        } else if (selectedTab == "History" && historyGroups.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(tokens.radiusSm))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(tokens.radiusSm))
                                    .clickable(role = Role.Button) { showClearHistoryDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Clear History",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Clear",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // Unified Glass Segmented Control with sliding glass lens indicator
                    GlassSegmentedControl(
                        items = tabs,
                        selectedIndex = tabs.indexOf(selectedTab),
                        onItemSelected = { selectedTab = tabs[it] },
                        labelProvider = { it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (selectedTab == "Updates") {
                if (updateGroups.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ui.components.glass.GlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                style = ui.components.glass.GlassStyle.CLEAR,
                                glassState = bgGlassState,
                                isHoveredOrFocused = true,
                                forcedQuality = ui.glass.GlassQuality.FULL,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No new updates",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Updates for followed library titles will appear here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Date Grouped Sections ("Today", "Yesterday") with per-comic dropdowns when >1 chapter
                    updateGroups.forEachIndexed { groupIndex, group ->
                        val byComic = group.items.groupBy { it.manga.url }.values.toList()
                        item(key = "updates_header_${group.title}_$groupIndex") {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        itemsIndexed(
                            items = byComic,
                            key = { _, itemsForManga -> "${group.title}_${itemsForManga.first().manga.url}" }
                        ) { itemIndex, itemsForManga ->
                            val gradientIdx = (groupIndex * 3) + itemIndex
                            if (itemsForManga.size == 1) {
                                val single = itemsForManga.first()
                                UpdateItemCard(
                                    title = single.manga.title,
                                    chapter = single.chapter.name,
                                    gradientIndex = gradientIdx,
                                    thumbnailUrl = single.manga.thumbnailUrl,
                                    onResume = { onResumeChapter(single.manga, single.chapter) },
                                    onClick = { onOpenManga(single.manga) },
                                    onDownloadClick = onDownloadUpdate?.let { cb -> { cb(single.manga, single.chapter) } },
                                    modifier = Modifier.widthIn(max = 720.dp)
                                )
                            } else {
                                ExpandableComicUpdatesCard(
                                    manga = itemsForManga.first().manga,
                                    chapters = itemsForManga.map { it.chapter },
                                    gradientIndex = gradientIdx,
                                    onOpenManga = { onOpenManga(itemsForManga.first().manga) },
                                    onResumeChapter = { ch -> onResumeChapter(itemsForManga.first().manga, ch) },
                                    onDownloadChapter = onDownloadUpdate?.let { cb -> { ch -> cb(itemsForManga.first().manga, ch) } },
                                    onDownloadAll = onDownloadChapters?.let { cb -> { chs -> cb(itemsForManga.first().manga, chs) } },
                                    modifier = Modifier.widthIn(max = 720.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        item(key = "updates_spacer_${group.title}_$groupIndex") {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            } else if (selectedTab == "Upcoming") {
                val nowMs = currentTimeMillis()
                val upcomingGroups = ReleaseSchedulePredictor.groupUpcomingReleases(upcomingReleases, nowMs)
                if (upcomingGroups.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ui.components.glass.GlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                style = ui.components.glass.GlassStyle.CLEAR,
                                glassState = bgGlassState,
                                isHoveredOrFocused = true,
                                forcedQuality = ui.glass.GlassQuality.FULL,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No upcoming predictions yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Ongoing library titles with at least 3 dated chapter drops will appear here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    upcomingGroups.forEachIndexed { groupIndex, group ->
                        item(key = "upcoming_header_${group.title}_$groupIndex") {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        itemsIndexed(
                            items = group.items,
                            key = { _, entry -> "upcoming_${group.title}_${entry.manga.url}" }
                        ) { _, entry ->
                            UpcomingReleaseCard(
                                entry = entry,
                                nowMs = nowMs,
                                onClick = { onOpenManga(entry.manga) },
                                modifier = Modifier.widthIn(max = 720.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        item(key = "upcoming_spacer_${group.title}_$groupIndex") {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            } else {
                // History Tab View
                if (historyGroups.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ui.components.glass.GlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                style = ui.components.glass.GlassStyle.CLEAR,
                                glassState = bgGlassState,
                                isHoveredOrFocused = true,
                                forcedQuality = ui.glass.GlassQuality.FULL,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No reading history",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Chapters and novels you read will appear here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    historyGroups.forEachIndexed { groupIndex, group ->
                        item(key = "history_header_${group.title}_$groupIndex") {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        itemsIndexed(group.items, key = { _, item -> "${group.title}_${item.id}" }) { itemIndex, item ->
                            val gradientIdx = (groupIndex * 3) + itemIndex
                            val progressLabel = if (item.lastPageRead > 0) "Page ${item.lastPageRead}" else null
                            val relTime = formatRelativeTime(item.readAt)

                            HistoryItemCard(
                                title = item.manga.title,
                                chapter = item.chapter.name,
                                timeText = relTime,
                                progressText = progressLabel,
                                gradientIndex = gradientIdx,
                                thumbnailUrl = item.manga.thumbnailUrl,
                                onResume = { onResumeChapter(item.manga, item.chapter) },
                                onClick = { onOpenManga(item.manga) },
                                onDelete = { onDeleteHistoryItem(item.id) },
                                modifier = Modifier.widthIn(max = 720.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        item(key = "history_spacer_${group.title}_$groupIndex") {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }
        }
        }

        // LAYER 2: Floating Liquid Glass Bottom Navigation Bar (Sibling Overlay)
        if (showBottomBar) {
            PanelBottomNavBar(
                selectedTab = PanelTab.UPDATES,
                onTabSelected = onTabSelected,
                glassState = glassState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }

        GlassSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = if (showBottomBar) 88.dp else 16.dp)
        )
    }
}

@Composable
private fun ExpandableComicUpdatesCard(
    manga: SourceManga,
    chapters: List<SourceChapter>,
    gradientIndex: Int,
    onOpenManga: () -> Unit,
    onResumeChapter: (SourceChapter) -> Unit,
    onDownloadChapter: ((SourceChapter) -> Unit)?,
    onDownloadAll: ((List<SourceChapter>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var expanded by rememberSaveable(manga.url) { mutableStateOf(false) }
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.regularTint)
            .border(
                width = 0.75.dp,
                color = tokens.borderMid,
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(role = Role.Button) { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 62.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(role = Role.Button, onClick = onOpenManga),
                contentAlignment = Alignment.Center
            ) {
                val thumbUrl = manga.thumbnailUrl?.trim()
                val isRemote = !thumbUrl.isNullOrBlank() &&
                    (thumbUrl.startsWith("http://", ignoreCase = true) ||
                        thumbUrl.startsWith("https://", ignoreCase = true))
                if (isRemote) {
                    coil3.compose.AsyncImage(
                        model = rememberCoverImageRequest(thumbUrl, widthPx = 200, heightPx = 260),
                        contentDescription = manga.title,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = manga.title.take(1),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = manga.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${chapters.size} new chapters · ${chapters.first().name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse chapters" else "Expand chapters",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onDownloadAll != null && chapters.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .clickable(role = Role.Button) { onDownloadAll(chapters) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download all chapters",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Download all (${chapters.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                chapters.forEach { chapter ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.clearTint)
                            .clickable(role = Role.Button) { onResumeChapter(chapter) }
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = chapter.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onDownloadChapter != null) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(role = Role.Button) { onDownloadChapter(chapter) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Download ${chapter.name}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(role = Role.Button) { onResumeChapter(chapter) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Read ${chapter.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingReleaseCard(
    entry: UpcomingRelease,
    nowMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(18.dp)
    val etaLabel = ReleaseSchedulePredictor.formatEstimatedReleaseLabel(
        estimatedReleaseAtMs = entry.prediction.estimatedReleaseAtMs,
        nowMs = nowMs
    )
    val cadenceLabel = ReleaseSchedulePredictor.formatCadenceLabel(entry.prediction.medianIntervalDays)
    val isOverdue = entry.prediction.estimatedReleaseAtMs < nowMs

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clip(shape)
            .background(tokens.regularTint)
            .border(width = 0.75.dp, color = tokens.borderMid, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 58.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            val thumbUrl = entry.manga.thumbnailUrl?.trim()
            val isRemote = !thumbUrl.isNullOrBlank() &&
                (thumbUrl.startsWith("http://", ignoreCase = true) ||
                    thumbUrl.startsWith("https://", ignoreCase = true))
            if (isRemote) {
                coil3.compose.AsyncImage(
                    model = rememberCoverImageRequest(thumbUrl, widthPx = 180, heightPx = 240),
                    contentDescription = entry.manga.title,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = entry.manga.title.take(1),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = entry.manga.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$cadenceLabel · based on ${entry.prediction.sampleCount} drops",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(CapsuleShape)
                .background(
                    if (isOverdue) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    }
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = etaLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isOverdue) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

@Preview
@Composable
fun UpdatesScreenPreview() {
    PanelTheme {
        UpdatesScreenContent(
            updateGroups = emptyList(),
            onOpenManga = {},
            onResumeChapter = { _, _ -> },
            onTabSelected = {}
        )
    }
}
