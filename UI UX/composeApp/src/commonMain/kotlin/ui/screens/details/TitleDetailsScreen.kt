package ui.screens.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import core.platform.hapticLongClickable
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.PanelGlassState
import ui.glass.glassPress
import ui.theme.CapsuleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import core.logging.AppCoroutineExceptionHandler
import core.logging.launchSafe
import kotlinx.coroutines.flow.flowOf
import ui.components.rememberCoverImageRequest
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.source.MangaStatus
import core.source.SourceChapter
import core.source.SourceManga
import core.download.DownloadManager
import core.download.DownloadStatus
import core.platform.PlatformBackHandler
import core.platform.currentTimeMillis
import data.mock.PanelRepository
import data.updates.ReleaseSchedulePredictor
import kotlinx.coroutines.flow.onEach
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.ButtonVariant
import ui.components.ChapterRowItem
import ui.components.PanelCircleIconButton
import ui.components.glass.GlassDialog
import ui.components.glass.GlassSnackbarHost
import ui.theme.LocalGlassTokens
import ui.components.PanelButton
import ui.glass.BindGlassScrollState
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.nonGlassPress
import ui.glass.rememberPanelGlassState
import ui.screens.novelreader.NovelReaderScreen
import ui.screens.webtoonreader.WebtoonReaderScreen
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextPrimary
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import ui.theme.TextSecondary

data class TitleDetailsScreen(
    val mangaUrl: String = "manga/the-last-horizon",
    val initialTitle: String = "",
    val initialThumbnailUrl: String? = null,
    val sourceId: String? = null
) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: PanelRepository = koinInject()
        val downloadManager: DownloadManager = koinInject()
        val trackerRepository: data.tracker.TrackerRepository = koinInject()
        val settingsRepository: data.settings.SettingsRepository = koinInject()
        val isIncognito by settingsRepository.incognitoMode.collectAsState()
        val detailFabOnLeft by settingsRepository.detailFabOnLeft.collectAsState()
        val scope = rememberCoroutineScope { AppCoroutineExceptionHandler }
        val snackbarHostState = remember { SnackbarHostState() }
        var lastNavMs by remember { mutableLongStateOf(0L) }
        val runGuardedNav: (() -> Unit) -> Unit = { action ->
            val now = currentTimeMillis()
            if (now - lastNavMs > 500L) {
                lastNavMs = now
                action()
            }
        }
        var refreshTrigger by remember { mutableIntStateOf(0) }
        var isLoadingDetails by remember(mangaUrl, sourceId, refreshTrigger) { mutableStateOf(true) }
        var isLoadingChapters by remember(mangaUrl, sourceId, refreshTrigger) { mutableStateOf(true) }

        val initialSourceId = remember(sourceId, mangaUrl) {
            sourceId?.toLongOrNull()
                ?: repository.resolveSource(sourceId, mangaUrl, null)?.id
                ?: 0L
        }

        val manga by remember(mangaUrl, sourceId, refreshTrigger) {
            repository.getMangaDetails(mangaUrl, sourceId, initialTitle)
                .onEach { isLoadingDetails = false }
        }.collectAsState(
            initial = if (initialTitle.isNotBlank()) {
                SourceManga(
                    url = mangaUrl,
                    title = initialTitle,
                    thumbnailUrl = initialThumbnailUrl,
                    sourceId = initialSourceId
                )
            } else {
                null
            }
        )

        val chapters by remember(mangaUrl, sourceId, refreshTrigger) {
            repository.getChapters(mangaUrl, sourceId)
                .onEach { isLoadingChapters = false }
        }.collectAsState(initial = emptyList())

        val library by remember { repository.getLibrary("All") }.collectAsState(initial = emptyList())
        val isInLibrary = library.any { it.url == mangaUrl }
        val categoryRepository: data.library.CategoryRepository = koinInject()
        val categoryMappings by categoryRepository.mangaCategoryMappings.collectAsState()
        val isFavorite = "cat-favorites" in (categoryMappings[mangaUrl] ?: emptySet())

        val currentManga = manga
        val adaptationManga by remember(currentManga) {
            if (currentManga != null) repository.getAdaptation(currentManga) else flowOf(null)
        }.collectAsState(initial = null)
        val readChapterUrls by remember(mangaUrl) {
            repository.getReadChapterUrls(mangaUrl)
        }.collectAsState(initial = emptySet())

        TitleDetailsScreenContent(
            manga = manga,
            chapters = chapters,
            readChapterUrls = readChapterUrls,
            adaptationManga = adaptationManga,
            isLoadingDetails = isLoadingDetails,
            isLoadingChapters = isLoadingChapters,
            downloadManager = downloadManager,
            isInLibrary = isInLibrary,
            isFavorite = isFavorite,
            isIncognito = isIncognito,
            detailFabOnLeft = detailFabOnLeft,
            trackerRepository = trackerRepository,
            onRefresh = { refreshTrigger++ },
            onMarkChaptersRead = { urls, isRead ->
                if (isIncognito) {
                    scope.launchSafe("TitleDetailsScreen", onError = {}) {
                        snackbarHostState.showSnackbar("Incognito mode active — chapter read status won't be saved.")
                    }
                } else {
                    scope.launchSafe(
                        tag = "TitleDetailsScreen",
                        onError = {
                            scope.launchSafe("TitleDetailsScreen", onError = {}) {
                                snackbarHostState.showSnackbar("Could not update chapter status. Please try again.")
                            }
                        }
                    ) {
                        repository.markChaptersRead(urls, isRead)
                    }
                }
            },
            onBookmarkChapter = { chapterUrl, isBookmarked ->
                scope.launchSafe(
                    tag = "TitleDetailsScreen",
                    onError = {
                        scope.launchSafe("TitleDetailsScreen", onError = {}) {
                            snackbarHostState.showSnackbar("Could not update bookmark. Please try again.")
                        }
                    }
                ) {
                    repository.setChapterBookmark(chapterUrl, isBookmarked)
                }
            },
            onToggleLibrary = {
                val targetManga = manga ?: SourceManga(
                    url = mangaUrl,
                    title = initialTitle.ifBlank { "Unknown" },
                    thumbnailUrl = initialThumbnailUrl,
                    sourceId = initialSourceId
                )
                val removingFromLibrary = isInLibrary
                scope.launchSafe(
                    tag = "TitleDetailsScreen",
                    onError = {
                        scope.launchSafe("TitleDetailsScreen", onError = {}) {
                            snackbarHostState.showSnackbar("Could not update library status. Please try again.")
                        }
                    }
                ) {
                    repository.toggleFavorite(targetManga, !removingFromLibrary)
                    if (removingFromLibrary) {
                        categoryRepository.batchRemoveFromCategory(setOf(mangaUrl), "cat-favorites")
                    }
                }
            },
            onToggleFavorite = {
                val targetManga = manga ?: SourceManga(
                    url = mangaUrl,
                    title = initialTitle.ifBlank { "Unknown" },
                    thumbnailUrl = initialThumbnailUrl,
                    sourceId = initialSourceId
                )
                val nextFav = !isFavorite
                scope.launchSafe(
                    tag = "TitleDetailsScreen",
                    onError = {
                        scope.launchSafe("TitleDetailsScreen", onError = {}) {
                            snackbarHostState.showSnackbar("Could not update favorites. Please try again.")
                        }
                    }
                ) {
                    if (nextFav) {
                        if (!isInLibrary) {
                            repository.toggleFavorite(targetManga, true)
                        }
                        categoryRepository.batchAssignCategory(setOf(mangaUrl), "cat-favorites")
                    } else {
                        categoryRepository.batchRemoveFromCategory(setOf(mangaUrl), "cat-favorites")
                    }
                }
            },
            snackbarHostState = snackbarHostState,
            onBack = { runGuardedNav { navigator.pop() } },
            onReadChapter = { chapter ->
                runGuardedNav {
                    // Record history eagerly on click so Library/Continue Reading updates immediately
                    // even if the user navigates back before the reader finishes loading.
                    scope.launchSafe("TitleDetailsScreen", onError = {}) {
                        repository.recordHistory(chapter.url)
                    }
                    val effectiveSourceId = manga?.sourceId?.takeIf { it != 0L }?.toString()
                        ?: sourceId
                        ?: initialSourceId.takeIf { it != 0L }?.toString()
                    if (manga?.isNovel == true) {
                        navigator.push(NovelReaderScreen(chapter.url, "Chapter ${chapter.chapterNumber}", chapter.name, mangaUrl, effectiveSourceId))
                    } else {
                        navigator.push(WebtoonReaderScreen(mangaUrl, chapter.url, chapter.name, effectiveSourceId))
                    }
                }
            },
            onOpenAdaptation = { target ->
                runGuardedNav {
                    navigator.push(
                        TitleDetailsScreen(
                            mangaUrl = target.url,
                            initialTitle = target.title,
                            initialThumbnailUrl = target.thumbnailUrl,
                            sourceId = if (target.sourceId != 0L) target.sourceId.toString() else null
                        )
                    )
                }
            },
            onSearchTitle = { query ->
                val trimmed = query.trim()
                if (trimmed.isNotEmpty()) {
                    runGuardedNav {
                        navigator.push(ui.screens.browse.BrowseScreen(initialQuery = trimmed))
                    }
                }
            },
            onDownloadChapter = { chapter ->
                val targetManga = manga ?: SourceManga(
                    url = mangaUrl,
                    title = initialTitle.ifBlank { "Unknown" },
                    thumbnailUrl = initialThumbnailUrl,
                    sourceId = initialSourceId
                )
                repository.enqueueDownload(targetManga, chapter)
            },
            onDownloadAll = {
                val targetManga = manga ?: SourceManga(
                    url = mangaUrl,
                    title = initialTitle.ifBlank { "Unknown" },
                    thumbnailUrl = initialThumbnailUrl,
                    sourceId = initialSourceId
                )
                chapters.forEach { ch ->
                    repository.enqueueDownload(targetManga, ch)
                }
            }
        )
    }
}

enum class ChapterFilterMode(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    DOWNLOADED("Downloaded")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitleDetailsScreenContent(
    manga: SourceManga?,
    chapters: List<SourceChapter>,
    readChapterUrls: Set<String> = emptySet(),
    adaptationManga: SourceManga? = null,
    isLoadingDetails: Boolean = false,
    isLoadingChapters: Boolean = false,
    isInLibrary: Boolean = false,
    isFavorite: Boolean = false,
    isIncognito: Boolean = false,
    detailFabOnLeft: Boolean = false,
    onRefresh: () -> Unit = {},
    onMarkChaptersRead: (List<String>, Boolean) -> Unit = { _, _ -> },
    onBookmarkChapter: (String, Boolean) -> Unit = { _, _ -> },
    onToggleLibrary: () -> Unit = {},
    onToggleFavorite: () -> Unit = onToggleLibrary,
    onBack: () -> Unit,
    onReadChapter: (SourceChapter) -> Unit,
    onOpenAdaptation: (SourceManga) -> Unit = {},
    onSearchTitle: (String) -> Unit = {},
    onDownloadChapter: (SourceChapter) -> Unit = {},
    onDownloadAll: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier,
    downloadManager: DownloadManager = koinInject(),
    trackerRepository: data.tracker.TrackerRepository? = null
) {
    val tokens = LocalGlassTokens.current
    val glassState = rememberPanelGlassState()
    val bgGlassState = rememberPanelGlassState()
    val lazyListState = rememberLazyListState()
    BindGlassScrollState(glassState, lazyListState)
    BindGlassScrollState(bgGlassState, lazyListState)

    var isDescriptionExpanded by rememberSaveable { mutableStateOf(false) }
    var showBatchDownloadSheet by rememberSaveable { mutableStateOf(false) }
    var showCatchUpSheet by rememberSaveable { mutableStateOf(false) }
    var showTrackSheet by rememberSaveable { mutableStateOf(false) }
    var showPanoramaCover by rememberSaveable { mutableStateOf(false) }
    var chapterToDeleteDownload by remember { mutableStateOf<SourceChapter?>(null) }
    var showDeleteAllDownloadsDialog by remember { mutableStateOf(false) }
    var downloadMutationTick by remember { mutableIntStateOf(0) }
    var chapterFilterName by rememberSaveable { mutableStateOf(ChapterFilterMode.ALL.name) }
    val chapterFilter = ChapterFilterMode.entries.firstOrNull { it.name == chapterFilterName } ?: ChapterFilterMode.ALL
    var sortAscending by rememberSaveable { mutableStateOf(false) }

    val hasAnyModalOpen = showBatchDownloadSheet ||
        showCatchUpSheet ||
        showTrackSheet ||
        showPanoramaCover ||
        chapterToDeleteDownload != null ||
        showDeleteAllDownloadsDialog
    PlatformBackHandler(enabled = hasAnyModalOpen) {
        when {
            showPanoramaCover -> showPanoramaCover = false
            chapterToDeleteDownload != null -> chapterToDeleteDownload = null
            showDeleteAllDownloadsDialog -> showDeleteAllDownloadsDialog = false
            showTrackSheet -> showTrackSheet = false
            showCatchUpSheet -> showCatchUpSheet = false
            showBatchDownloadSheet -> showBatchDownloadSheet = false
        }
    }

    val downloadQueue by downloadManager.queue.collectAsState()
    val completedDownloads by downloadManager.completedDownloads.collectAsState()

    val displayManga = manga ?: SourceManga(
        url = "",
        title = if (isLoadingDetails) "Loading..." else "Title Details",
        description = "",
        genres = emptyList(),
        status = MangaStatus.UNKNOWN
    )

    val chronologicalChapters = remember(chapters) { chapters.asReversed() }
    val lastReadChronoIndex = remember(chronologicalChapters, readChapterUrls) {
        chronologicalChapters.indexOfLast { it.url in readChapterUrls }
    }
    val ctaTargetChapter = remember(chronologicalChapters, lastReadChronoIndex) {
        if (chronologicalChapters.isEmpty()) null
        else if (lastReadChronoIndex >= 0) {
            chronologicalChapters.getOrNull(lastReadChronoIndex + 1)
                ?: chronologicalChapters[lastReadChronoIndex]
        } else {
            chronologicalChapters.first()
        }
    }

    val displayedChapters = remember(chapters, chapterFilter, sortAscending, readChapterUrls, completedDownloads) {
        val filtered = when (chapterFilter) {
            ChapterFilterMode.ALL -> chapters
            ChapterFilterMode.UNREAD -> chapters.filter { it.url !in readChapterUrls }
            ChapterFilterMode.DOWNLOADED -> chapters.filter {
                downloadManager.isChapterDownloaded(displayManga.url, it.url)
            }
        }
        if (sortAscending) filtered.reversed() else filtered
    }

    val backgroundColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // Sibling background layer as glass source (never an ancestor of glassSurface)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .glassSource(bgGlassState)
        )

        // LAYER 1: Scrolling Content Layer (Glass Sampling Source)
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .glassSource(glassState),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            // Hero Image Header with Backdrop Gradient
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clickable(
                            enabled = !displayManga.thumbnailUrl.isNullOrBlank(),
                            role = Role.Button,
                            onClickLabel = "Expand cover artwork"
                        ) { showPanoramaCover = true }
                ) {
                    TitleHeroArtwork(
                        thumbnailUrl = displayManga.thumbnailUrl,
                        title = displayManga.title,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Vertical bottom gradient overlay into theme background
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.4f to Color.Transparent,
                                    0.75f to backgroundColor.copy(alpha = 0.8f),
                                    1.0f to backgroundColor
                                )
                            )
                    )
                }
            }

            // Main Details Block
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    // Title (tap to search alternate sources globally)
                    Text(
                        text = displayManga.title,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Search title across sources"
                            ) { onSearchTitle(displayManga.title) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Secondary text: Status (without fake hardcoded rating)
                    val statusText = when (displayManga.status) {
                        MangaStatus.ONGOING -> "Ongoing"
                        MangaStatus.COMPLETED -> "Completed"
                        MangaStatus.LICENSED -> "Licensed"
                        MangaStatus.PUBLISHING_FINISHED -> "Finished"
                        MangaStatus.CANCELLED -> "Cancelled"
                        MangaStatus.ON_HIATUS -> "On Hiatus"
                        MangaStatus.UNKNOWN -> "Unknown Status"
                    }
                    val releasePrediction = remember(chapters, displayManga.status) {
                        ReleaseSchedulePredictor.predictNextRelease(
                            uploadTimestampsMs = chapters.map { it.dateUpload },
                            nowMs = currentTimeMillis(),
                            status = displayManga.status
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (releasePrediction != null) {
                            val etaLabel = ReleaseSchedulePredictor.formatEstimatedReleaseLabel(
                                estimatedReleaseAtMs = releasePrediction.estimatedReleaseAtMs,
                                nowMs = currentTimeMillis()
                            )
                            val cadenceLabel = ReleaseSchedulePredictor.formatCadenceLabel(
                                releasePrediction.medianIntervalDays
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CapsuleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "$cadenceLabel · $etaLabel",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Secondary text replacing genre chips
                    Text(
                        text = displayManga.genres.joinToString(" · "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Primary CTA Row: "Start Reading" / "Continue Reading Ch. X" & "Recap"
                    val ctaLabel = when {
                        ctaTargetChapter == null -> if (isLoadingChapters) "Loading..." else "No Chapters"
                        lastReadChronoIndex >= 0 -> {
                            val chLabel = if (ctaTargetChapter.chapterNumber > 0f) {
                                "Ch. ${ctaTargetChapter.chapterNumber.toString().removeSuffix(".0")}"
                            } else {
                                ctaTargetChapter.name
                            }
                            "Continue $chLabel"
                        }
                        else -> "Start Reading"
                    }

                    val ctaButton: @Composable (Modifier) -> Unit = { btnModifier ->
                        PanelButton(
                            text = ctaLabel,
                            icon = Icons.Default.PlayArrow,
                            variant = if (ctaTargetChapter != null) ButtonVariant.PRIMARY else ButtonVariant.OUTLINE,
                            onClick = {
                                if (ctaTargetChapter != null) {
                                    onReadChapter(ctaTargetChapter)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = btnModifier.heightIn(min = 50.dp)
                        )
                    }
                    val recapButton: @Composable (Modifier) -> Unit = { btnModifier ->
                        Box(
                            modifier = btnModifier
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.clearTint)
                                .border(1.dp, tokens.borderMid, RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) { showCatchUpSheet = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoStories,
                                    contentDescription = "Catch up",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Recap",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackCtaRow = maxWidth < 340.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
                        if (stackCtaRow) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ctaButton(Modifier.fillMaxWidth())
                                recapButton(Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ctaButton(Modifier.weight(1f))
                                recapButton(Modifier)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Row (Add to Library, Download, Track)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionGlassButton(
                            icon = if (isInLibrary) Icons.Default.Check else Icons.Default.Add,
                            text = if (isInLibrary) "In Library" else "Add to Library",
                            onClick = onToggleLibrary,
                            glassState = bgGlassState,
                            modifier = Modifier.weight(1f)
                        )
                        ActionGlassButton(
                            icon = Icons.Default.FileDownload,
                            text = "Download",
                            onClick = { showBatchDownloadSheet = true },
                            glassState = bgGlassState,
                            modifier = Modifier.weight(1f)
                        )
                        ActionGlassButton(
                            icon = Icons.Default.Bookmarks,
                            text = "Track",
                            onClick = { showTrackSheet = true },
                            glassState = bgGlassState,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (chapters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val firstChapter = chapters.lastOrNull() ?: chapters.first()
                        val latestChapter = chapters.first()
                        val primaryColor = MaterialTheme.colorScheme.primary
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                style = GlassStyle.REGULAR,
                                glassState = bgGlassState,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Button) { onReadChapter(firstChapter) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .background(primaryColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "First Chapter",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            GlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                style = GlassStyle.REGULAR,
                                glassState = bgGlassState,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Button) { onReadChapter(latestChapter) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .background(primaryColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Last Chapter",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (adaptationManga != null) {
                        Spacer(modifier = Modifier.height(16.dp))

                        // Feature 4: Comic ↔ Novel Adaptation Bridge Card
                        AdaptationBridgeCard(
                            currentManga = displayManga,
                            adaptationManga = adaptationManga,
                            onOpenAdaptation = onOpenAdaptation,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // About Section
                    Text(
                        text = "About",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val description = displayManga.description?.takeIf { it.isNotBlank() }
                        ?: if (isLoadingDetails) "Loading synopsis..." else ""
                    if (description.isNotEmpty()) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (description.length > 80) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(role = Role.Button) { isDescriptionExpanded = !isDescriptionExpanded }
                                    .padding(horizontal = 4.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = if (isDescriptionExpanded) "Show Less" else "More",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Chapters Section Header
                    val undownloaded = remember(chapters, downloadQueue, completedDownloads, downloadMutationTick) {
                        chapters.filter { ch ->
                            val isDownloaded = downloadManager.isChapterDownloaded(displayManga.url, ch.url)
                            val status = downloadManager.getChapterStatus(displayManga.url, ch.url)
                            !isDownloaded && status == null
                        }
                    }
                    val downloadedChapters = remember(chapters, completedDownloads, downloadMutationTick) {
                        chapters.filter { ch ->
                            downloadManager.isChapterDownloaded(displayManga.url, ch.url)
                        }
                    }
                    var showChapterDownloadMenu by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isLoadingChapters && chapters.isEmpty()) "Chapters" else "Chapters (${chapters.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .hapticLongClickable(
                                        role = Role.Button,
                                        onClickLabel = "Batch download chapters",
                                        onLongClickLabel = "Quick download options",
                                        onClick = { showBatchDownloadSheet = true },
                                        onLongClick = {
                                            if (undownloaded.isNotEmpty() || downloadedChapters.isNotEmpty()) {
                                                showChapterDownloadMenu = true
                                            }
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassSurface(
                                    shape = CircleShape,
                                    style = GlassStyle.REGULAR,
                                    glassState = bgGlassState,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = "Batch download chapters",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            androidx.compose.material3.DropdownMenu(
                                expanded = showChapterDownloadMenu,
                                onDismissRequest = { showChapterDownloadMenu = false }
                            ) {
                                if (undownloaded.isNotEmpty()) {
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("+5 Next") },
                                        onClick = {
                                            showChapterDownloadMenu = false
                                            downloadManager.enqueue(displayManga, undownloaded.take(5))
                                        }
                                    )
                                    if (undownloaded.size > 5) {
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text("+10 Next") },
                                            onClick = {
                                                showChapterDownloadMenu = false
                                                downloadManager.enqueue(displayManga, undownloaded.take(10))
                                            }
                                        )
                                    }
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text("All Unread (${undownloaded.size})") },
                                        onClick = {
                                            showChapterDownloadMenu = false
                                            downloadManager.enqueue(displayManga, undownloaded)
                                        }
                                    )
                                }
                                if (downloadedChapters.isNotEmpty()) {
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Delete (${downloadedChapters.size})",
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showChapterDownloadMenu = false
                                            showDeleteAllDownloadsDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Chapter Filter & Sort Bar
            if (chapters.isNotEmpty()) {
                item {
                    FlowRow(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChapterFilterMode.entries.forEach { mode ->
                            val selected = chapterFilter == mode
                            val primaryColor = MaterialTheme.colorScheme.primary
                            GlassSurface(
                                shape = CapsuleShape,
                                style = GlassStyle.REGULAR,
                                glassState = bgGlassState,
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .clickable(role = Role.Tab) { chapterFilterName = mode.name }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (selected) primaryColor.copy(alpha = 0.22f)
                                            else Color.Transparent
                                        )
                                        .then(
                                            if (selected) Modifier.border(1.dp, primaryColor, CapsuleShape)
                                            else Modifier
                                        )
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (selected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        GlassSurface(
                            shape = CapsuleShape,
                            style = GlassStyle.REGULAR,
                            glassState = bgGlassState,
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clickable(role = Role.Button) { sortAscending = !sortAscending }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (sortAscending) "Oldest" else "Newest",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            if (isLoadingChapters && chapters.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Loading chapters...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (chapters.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val retryInteraction = remember { MutableInteractionSource() }
                        ui.components.glass.GlassSurface(
                            shape = tokens.shapeSm,
                            style = ui.components.glass.GlassStyle.CLEAR,
                            context = ui.glass.GlassSurfaceContext.STANDARD,
                            glassState = bgGlassState,
                            isHoveredOrFocused = true,
                            forcedQuality = ui.glass.GlassQuality.FULL,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .glassPress(retryInteraction)
                                .clickable(
                                    interactionSource = retryInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onRefresh
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "No chapters found. Tap to reload",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Chapter List Items (Quiet translucent fill, non-glass content layer)
            items(displayedChapters, key = { it.url }) { chapter ->
                val dateStr = if (chapter.dateUpload > 0L) "Uploaded" else "Recently"
                val isRead = chapter.url in readChapterUrls
                var showChapterMenu by remember(chapter.url) { mutableStateOf(false) }

                val isDownloaded = remember(chapter.url, completedDownloads, downloadMutationTick) {
                    downloadManager.isChapterDownloaded(displayManga.url, chapter.url)
                }
                val chapterStatus = remember(chapter.url, downloadQueue, completedDownloads, downloadMutationTick) {
                    downloadManager.getChapterStatus(displayManga.url, chapter.url)
                }
                val chapterProgress = remember(chapter.url, downloadQueue) {
                    downloadQueue.firstOrNull { it.chapter.url == chapter.url }?.progress
                }
                var localBookmarkOverride by remember(chapter.url, chapter.isBookmarked) {
                    mutableStateOf(chapter.isBookmarked)
                }

                Box(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    ChapterRowItem(
                        title = chapter.name,
                        date = dateStr,
                        isRead = isRead,
                        isBookmarked = localBookmarkOverride,
                        isDownloaded = isDownloaded,
                        downloadStatus = chapterStatus,
                        downloadProgress = chapterProgress,
                        onClick = { onReadChapter(chapter) },
                        onBookmarkClick = {
                            val next = !localBookmarkOverride
                            localBookmarkOverride = next
                            onBookmarkChapter(chapter.url, next)
                        },
                        onDownloadClick = {
                            if (isDownloaded) {
                                chapterToDeleteDownload = chapter
                            } else if (chapterStatus == null) {
                                downloadManager.enqueue(displayManga, listOf(chapter))
                            } else if (chapterStatus == DownloadStatus.DOWNLOADING || chapterStatus == DownloadStatus.QUEUED) {
                                downloadManager.pause("${displayManga.url}::${chapter.url}")
                            } else if (chapterStatus == DownloadStatus.PAUSED) {
                                downloadManager.resume("${displayManga.url}::${chapter.url}")
                            } else if (chapterStatus == DownloadStatus.ERROR) {
                                downloadManager.retry("${displayManga.url}::${chapter.url}")
                            }
                        },
                        onOptionsClick = { showChapterMenu = true }
                    )

                    androidx.compose.material3.DropdownMenu(
                        expanded = showChapterMenu,
                        onDismissRequest = { showChapterMenu = false }
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (localBookmarkOverride) "Remove bookmark" else "Bookmark chapter") },
                            onClick = {
                                showChapterMenu = false
                                val next = !localBookmarkOverride
                                localBookmarkOverride = next
                                onBookmarkChapter(chapter.url, next)
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(if (isRead) "Mark as unread" else "Mark as read") },
                            onClick = {
                                showChapterMenu = false
                                onMarkChaptersRead(listOf(chapter.url), !isRead)
                            }
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("Mark previous as read") },
                            onClick = {
                                showChapterMenu = false
                                val idxInDesc = chapters.indexOfFirst { it.url == chapter.url }
                                if (idxInDesc >= 0) {
                                    val previousUrls = chapters.drop(idxInDesc).map { it.url }
                                    onMarkChaptersRead(previousUrls, true)
                                }
                            }
                        )
                        if (isDownloaded) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Delete download", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showChapterMenu = false
                                    chapterToDeleteDownload = chapter
                                }
                            )
                        }
                    }
                }
            }
        }

        // LAYER 2: Top status-bar scrim + Floating Top Navigation Bar (Back & Bookmark Overlays)
        // Prevents scrolled content from colliding with status bar time/battery
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(backgroundColor.copy(alpha = 0.92f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelCircleIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                size = 48.dp,
                iconSize = 20.dp,
                tint = Color.White,
                glassState = glassState,
                hasDimming = true,
                onClick = onBack
            )
            PanelCircleIconButton(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                size = 48.dp,
                iconSize = 20.dp,
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.White,
                glassState = glassState,
                hasDimming = true,
                onClick = onToggleFavorite
            )
        }

        // LAYER 3: Batch Download Bottom Sheet
        BatchDownloadSheet(
            visible = showBatchDownloadSheet,
            manga = displayManga,
            chapters = chapters,
            downloadManager = downloadManager,
            onDismiss = { showBatchDownloadSheet = false }
        )

        // LAYER 4: "Previously On..." Smart Catch-up Modal Sheet
        if (showCatchUpSheet) {
            val lastReadTitle = if (lastReadChronoIndex >= 0) {
                chronologicalChapters[lastReadChronoIndex].name
            } else {
                chronologicalChapters.firstOrNull()?.name ?: "Chapter 1"
            }
            PreviouslyOnBottomSheet(
                mangaTitle = displayManga.title,
                lastReadChapterTitle = lastReadTitle,
                onDismiss = { showCatchUpSheet = false },
                onResumeReading = {
                    ctaTargetChapter?.let(onReadChapter)
                }
            )
        }

        if (showTrackSheet && trackerRepository != null) {
            TrackModalSheet(
                manga = displayManga,
                latestReadChapterNumber = chapters
                    .filter { it.url in readChapterUrls }
                    .maxOfOrNull { it.chapterNumber.toInt().coerceAtLeast(0) } ?: 0,
                isIncognito = isIncognito,
                trackerRepository = trackerRepository,
                onDismiss = { showTrackSheet = false }
            )
        }

        chapterToDeleteDownload?.let { targetChapter ->
            val tokens = LocalGlassTokens.current
            GlassDialog(
                title = "Delete downloaded chapter?",
                onDismissRequest = { chapterToDeleteDownload = null },
                confirmText = "Delete",
                isDestructive = true,
                onConfirm = {
                    downloadManager.deleteDownloadedChapter(displayManga.url, targetChapter.url)
                    downloadMutationTick++
                    chapterToDeleteDownload = null
                }
            ) {
                Text(
                    text = "Remove \"${targetChapter.name}\" from offline storage?",
                    color = tokens.subtextOnGlass
                )
            }
        }

        if (showDeleteAllDownloadsDialog) {
            val downloaded = chapters.filter { downloadManager.isChapterDownloaded(displayManga.url, it.url) }
            val tokens = LocalGlassTokens.current
            GlassDialog(
                title = "Delete all downloaded chapters?",
                onDismissRequest = { showDeleteAllDownloadsDialog = false },
                confirmText = "Delete",
                isDestructive = true,
                onConfirm = {
                    downloaded.forEach { ch ->
                        downloadManager.deleteDownloadedChapter(displayManga.url, ch.url)
                    }
                    downloadMutationTick++
                    showDeleteAllDownloadsDialog = false
                }
            ) {
                Text(
                    text = "Remove ${downloaded.size} downloaded chapter${if (downloaded.size == 1) "" else "s"} for \"${displayManga.title}\" from offline storage?",
                    color = tokens.subtextOnGlass
                )
            }
        }

        // Dockable Floating Read / Resume FAB when scrolled past the header (Komikku style)
        val showFloatingCta by remember(lazyListState) {
            derivedStateOf {
                lazyListState.firstVisibleItemIndex > 1 ||
                    (lazyListState.firstVisibleItemIndex == 1 && lazyListState.firstVisibleItemScrollOffset > 180)
            }
        }
        val floatingCtaLabel = when {
            ctaTargetChapter == null -> ""
            lastReadChronoIndex >= 0 -> {
                val chLabel = if (ctaTargetChapter.chapterNumber > 0f) {
                    "Ch. ${ctaTargetChapter.chapterNumber.toString().removeSuffix(".0")}"
                } else {
                    "Resume"
                }
                "Resume $chLabel"
            }
            else -> "Start Reading"
        }
        AnimatedVisibility(
            visible = showFloatingCta && ctaTargetChapter != null && !hasAnyModalOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(resolveDetailFabAlignment(detailFabOnLeft))
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            PanelButton(
                text = floatingCtaLabel,
                icon = Icons.Default.PlayArrow,
                variant = ButtonVariant.PRIMARY,
                onClick = { ctaTargetChapter?.let(onReadChapter) },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }

        // Expandable Full-Screen Panorama Cover Viewer with swipe-to-dismiss (Aidoku / Komikku style)
        val panoramaCoverUrl = displayManga.thumbnailUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (showPanoramaCover && panoramaCoverUrl != null) {
            PanoramaCoverOverlay(
                imageUrl = panoramaCoverUrl,
                title = displayManga.title,
                onDismiss = { showPanoramaCover = false }
            )
        }

        GlassSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (showFloatingCta && ctaTargetChapter != null) 80.dp else 16.dp,
                    top = 16.dp
                )
        )
    }
}

internal const val PANORAMA_DISMISS_THRESHOLD_PX = 180f

internal fun shouldDismissPanoramaCover(dragOffsetY: Float): Boolean =
    abs(dragOffsetY) >= PANORAMA_DISMISS_THRESHOLD_PX

internal fun resolveDetailFabAlignment(dockOnLeft: Boolean): Alignment =
    if (dockOnLeft) Alignment.BottomStart else Alignment.BottomEnd

@Composable
private fun PanoramaCoverOverlay(
    imageUrl: String,
    title: String,
    onDismiss: () -> Unit
) {
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val backdropAlpha = (0.94f - (abs(dragOffsetY) / 900f)).coerceIn(0.35f, 0.94f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = backdropAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (shouldDismissPanoramaCover(dragOffsetY)) {
                            onDismiss()
                        } else {
                            dragOffsetY = 0f
                        }
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetY += dragAmount
                    }
                )
            }
    ) {
        AsyncImage(
            model = rememberCoverImageRequest(imageUrl, widthPx = 1080, heightPx = 1620),
            contentDescription = title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 72.dp)
                .offset { IntOffset(0, dragOffsetY.roundToInt()) }
        )
        PanelCircleIconButton(
            icon = Icons.Default.Close,
            contentDescription = "Close cover view",
            size = 48.dp,
            iconSize = 22.dp,
            tint = Color.White,
            glassState = null,
            backgroundColor = Color.Black.copy(alpha = 0.5f),
            borderColor = Color.White.copy(alpha = 0.25f),
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        )
    }
}

/**
 * Adaptation Bridge Card: Connects Manga/Manhwa and Light Novels seamlessly.
 */
@Composable
fun AdaptationBridgeCard(
    currentManga: SourceManga,
    adaptationManga: SourceManga?,
    onOpenAdaptation: (SourceManga) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val cardShape = RoundedCornerShape(14.dp)
    val buttonInteraction = remember { MutableInteractionSource() }

    val isNovel = currentManga.isNovel
    val targetType = if (isNovel) "Illustrated Comic" else "Original Novel"
    val subtitle = if (isNovel) "Comic adaptation" else "Original light novel"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(cardShape)
            .background(tokens.clearTint)
            .border(1.dp, tokens.borderMid, cardShape)
            .clickable(
                enabled = adaptationManga != null,
                interactionSource = buttonInteraction,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (adaptationManga != null) {
                        onOpenAdaptation(adaptationManga)
                    }
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isNovel) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.AutoStories,
                    contentDescription = "Adaptation",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = adaptationManga?.title ?: targetType,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isNovel) "Read Comic" else "Read Novel",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (adaptationManga != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (adaptationManga != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * "Previously On..." Smart Catch-up Modal Sheet.
 * Provides a zero-spoiler synopsis of events up to the last read chapter.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviouslyOnBottomSheet(
    mangaTitle: String,
    lastReadChapterTitle: String,
    onDismiss: () -> Unit,
    onResumeReading: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.sheetTint,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(tokens.borderMid)
                    .align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECAP",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.4.sp
                )

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Previously on $mangaTitle",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 28.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Left off at $lastReadChapterTitle",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(tokens.borderMid)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Pick up right where you paused in $lastReadChapterTitle. Your reading progress and chapter position are synced so you can jump back into the story immediately.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                lineHeight = 23.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            PanelButton(
                text = "Continue Reading",
                icon = Icons.Default.PlayArrow,
                onClick = {
                    onDismiss()
                    onResumeReading()
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Action button in details header (Add to Library, Download, Track).
 * Content layer: quiet translucent fill with hairline stroke.
 */
@Composable
fun ActionGlassButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)

    GlassSurface(
        shape = shape,
        style = GlassStyle.REGULAR,
        glassState = glassState,
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .glassPress(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean neutral dark glass hero artwork cover placeholder with title initial or icon.
 */
@Composable
fun TitleHeroArtwork(
    thumbnailUrl: String? = null,
    title: String? = null,
    modifier: Modifier = Modifier
) {
    val cleanUrl = thumbnailUrl?.trim()
    val isRemote = !cleanUrl.isNullOrBlank() &&
        (cleanUrl.startsWith("http://", ignoreCase = true) || cleanUrl.startsWith("https://", ignoreCase = true))

    if (isRemote) {
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier) {
            val isWide = maxWidth > 540.dp
            if (isWide) {
                // On tablets/iPads, render a dimmed atmospheric fill behind a crisp centered cover
                AsyncImage(
                    model = rememberCoverImageRequest(cleanUrl, widthPx = 480, heightPx = 720),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xB3070A10))
                )
                AsyncImage(
                    model = rememberCoverImageRequest(cleanUrl, widthPx = 720, heightPx = 1080),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxHeight()
                        .padding(top = 48.dp, bottom = 20.dp)
                )
            } else {
                AsyncImage(
                    model = rememberCoverImageRequest(cleanUrl, widthPx = 720, heightPx = 1080),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF141926),
                            Color(0xFF0C101A),
                            Color(0xFF070A10)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val initial = title?.trim()?.firstOrNull()?.uppercase()
            if (initial != null) {
                Text(
                    text = initial,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.2f)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Book,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(64.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackModalSheet(
    manga: SourceManga,
    latestReadChapterNumber: Int,
    isIncognito: Boolean = false,
    trackerRepository: data.tracker.TrackerRepository,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope { AppCoroutineExceptionHandler }
    val trackers by trackerRepository.trackers.collectAsState()
    var selectedService by rememberSaveable { mutableStateOf(data.profile.TrackerService.ANILIST) }
    val activeAccount = trackers.firstOrNull { it.service == selectedService }
    var tokenInput by remember { mutableStateOf("") }
    var searchQuery by rememberSaveable(manga.title) { mutableStateOf(manga.title) }
    var searchResults by remember { mutableStateOf<List<data.tracker.TrackSearchResult>>(emptyList()) }
    var currentBinding by remember(manga.url, selectedService) {
        mutableStateOf(trackerRepository.getBinding(manga.url, selectedService))
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetTint,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Track Progress",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (isIncognito) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Incognito mode is active — tracker changes and sync are paused.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    data.profile.TrackerService.ANILIST to "AniList",
                    data.profile.TrackerService.MY_ANIME_LIST to "MyAnimeList"
                ).forEach { (service, label) ->
                    val isSelected = selectedService == service
                    val primary = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(tokens.shapeSm)
                            .background(if (isSelected) primary.copy(alpha = 0.2f) else tokens.clearTint)
                            .border(1.dp, if (isSelected) primary else tokens.borderMid, tokens.shapeSm)
                            .clickable(role = Role.Tab) { selectedService = service; statusMessage = null }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (activeAccount?.isConnected != true) {
                Text(
                    text = "Paste your ${if (selectedService == data.profile.TrackerService.ANILIST) "AniList" else "MyAnimeList"} OAuth access token to sync:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    placeholder = { Text("Access token", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PanelButton(
                    text = if (isBusy) "Connecting..." else "Connect",
                    variant = if (isIncognito) ButtonVariant.OUTLINE else ButtonVariant.PRIMARY,
                    onClick = {
                        if (isIncognito) {
                            statusMessage = "Paused while Incognito mode is active."
                        } else if (!isBusy) {
                            isBusy = true
                            scope.launchSafe(
                                tag = "TrackModalSheet",
                                onError = { err ->
                                    isBusy = false
                                    statusMessage = err.message ?: "Connection failed"
                                }
                            ) {
                                try {
                                    val res = trackerRepository.connectWithToken(selectedService, tokenInput)
                                    statusMessage = res.fold(
                                        onSuccess = { "Connected as ${it.username ?: "User"}" },
                                        onFailure = { it.message ?: "Connection failed" }
                                    )
                                } finally {
                                    isBusy = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Connected as ${activeAccount.username ?: "User"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                val binding = currentBinding
                if (binding == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        PanelButton(
                            text = if (isBusy) "..." else "Search",
                            onClick = {
                                if (!isBusy) {
                                    isBusy = true
                                    scope.launchSafe(
                                        tag = "TrackModalSheet",
                                        onError = { err ->
                                            isBusy = false
                                            statusMessage = err.message ?: "Search failed"
                                        }
                                    ) {
                                        try {
                                            val res = trackerRepository.searchMedia(selectedService, searchQuery)
                                            res.onSuccess { searchResults = it }
                                                .onFailure { statusMessage = it.message }
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            }
                        )
                    }

                    searchResults.take(4).forEach { result ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.clearTint)
                                .border(1.dp, tokens.borderMid, RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    if (isIncognito) {
                                        statusMessage = "Paused while Incognito mode is active."
                                        return@clickable
                                    }
                                    val newBinding = data.tracker.TrackBinding(
                                        mangaUrl = manga.url,
                                        service = selectedService,
                                        remoteId = result.remoteId,
                                        remoteTitle = result.title,
                                        lastChapterRead = latestReadChapterNumber,
                                        totalChapters = result.totalChapters
                                    )
                                    trackerRepository.saveBinding(newBinding)
                                    currentBinding = newBinding
                                    searchResults = emptyList()
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.title,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bind",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                        text = binding.remoteTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chapters: ${binding.lastChapterRead}${binding.totalChapters?.let { " / $it" } ?: ""}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        PanelButton(
                            text = "Use Read ($latestReadChapterNumber)",
                            variant = ButtonVariant.OUTLINE,
                            onClick = {
                                currentBinding = binding.copy(lastChapterRead = latestReadChapterNumber)
                            }
                        )
                    }
                    PanelButton(
                        text = if (isBusy) "Syncing..." else "Sync Progress",
                        variant = if (isIncognito) ButtonVariant.OUTLINE else ButtonVariant.PRIMARY,
                        onClick = {
                            if (isIncognito) {
                                statusMessage = "Paused while Incognito mode is active."
                            } else if (!isBusy) {
                                isBusy = true
                                scope.launchSafe(
                                    tag = "TrackModalSheet",
                                    onError = { err ->
                                        isBusy = false
                                        statusMessage = err.message ?: "Sync failed"
                                    }
                                ) {
                                    try {
                                        val res = trackerRepository.syncProgress(binding)
                                        statusMessage = res.fold(
                                            onSuccess = {
                                                currentBinding = it
                                                "Synced chapter ${it.lastChapterRead}"
                                            },
                                            onFailure = { it.message ?: "Sync failed" }
                                        )
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Preview
@Composable
fun TitleDetailsScreenPreview() {
    PanelTheme {
        TitleDetailsScreenContent(
            manga = null,
            chapters = emptyList(),
            onBack = {},
            onReadChapter = {}
        )
    }
}
