package ui.screens.webtoonreader

import core.util.runSuspendCatching
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import core.extensions.js.CloudflareChallengeHeuristics
import core.logging.AppCoroutineExceptionHandler
import core.logging.AppLogger
import core.logging.launchSafe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.isActive
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import panelreader.composeapp.generated.resources.Res
import panelreader.composeapp.generated.resources.reader_next_chapter
import panelreader.composeapp.generated.resources.reader_previous_chapter
import kotlin.math.roundToInt
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.source.SourcePage
import core.source.SourceManga
import ui.volume.LocalVolumeKeyState
import core.download.DownloadManager
import core.platform.NetworkConnectivityProvider
import core.reader.ChapterPrefetchCoordinator
import core.reader.PrefetchDecision
import core.reader.PrefetchPolicy
import data.mock.PanelRepository
import data.reader.DualPageEngine
import data.reader.DualPageSpread
import data.reader.ReaderColorFilters
import data.settings.DefaultReadingMode
import data.settings.FakeReaderPrefsRepository
import data.settings.FakeSettingsRepository
import data.settings.ReaderColorFilter
import data.settings.ReaderPrefsRepository
import data.settings.SettingsRepository
import data.settings.canonicalTitleKey
import data.settings.observeResolvedMangaSettings
import data.settings.resolveReaderSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.PanelCircleIconButton
import ui.components.PanelSlider
import ui.components.glass.GlassSlider
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassSurfaceContext
import ui.glass.GlassVariant
import ui.glass.PanelGlassState
import ui.glass.glassDimming
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.glassSurface
import ui.glass.rememberPanelGlassState
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.LocalGlassTokens
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary

private val webtoonPersistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + AppCoroutineExceptionHandler)

data class WebtoonReaderScreen(
    val mangaUrl: String = "manga/the-last-horizon",
    val chapterUrl: String = "ch-210",
    val chapterTitle: String = "Episode 42",
    val sourceId: String? = null
) : Screen {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: PanelRepository = koinInject()
        val settingsRepository: SettingsRepository = koinInject()
        val keepScreenOn by settingsRepository.keepScreenOn.collectAsState()
        core.platform.KeepScreenOnEffect(keepScreenOn)
        val readerPrefsRepository: ReaderPrefsRepository = koinInject()
        val downloadManager: DownloadManager = koinInject()
        val networkProvider: NetworkConnectivityProvider = koinInject()
        val prefetchCoordinator: ChapterPrefetchCoordinator = koinInject()
        val volumeKeyState = ui.volume.LocalVolumeKeyState.current

        androidx.compose.runtime.DisposableEffect(volumeKeyState) {
            volumeKeyState.isReaderActive.value = true
            onDispose { volumeKeyState.isReaderActive.value = false }
        }

        var currentChapterUrl by rememberSaveable(chapterUrl) { mutableStateOf(chapterUrl) }
        var currentChapterTitle by rememberSaveable(chapterTitle) { mutableStateOf(chapterTitle) }
        var startAtEndOnLoad by rememberSaveable(chapterUrl) { mutableStateOf(false) }
        var pagesRefreshTrigger by remember { mutableIntStateOf(0) }

        val mangaDetails by remember(mangaUrl, sourceId) {
            repository.getMangaDetails(mangaUrl, sourceId)
        }.collectAsState(initial = null)
        val chapters by remember(mangaUrl, sourceId) {
            repository.getChapters(mangaUrl, sourceId)
        }.collectAsState(initial = emptyList())
        val pages by remember(currentChapterUrl, sourceId, pagesRefreshTrigger) {
            repository.getPages(currentChapterUrl, sourceId)
        }.collectAsState(initial = emptyList())
        val isDownloaded = remember(currentChapterUrl) {
            downloadManager.isChapterDownloaded(mangaUrl, currentChapterUrl)
        }

        val currentChapterIndex = chapters.indexOfFirst { it.url == currentChapterUrl || it.name == currentChapterTitle }
        val hasPrevious = if (chapters.isNotEmpty() && currentChapterIndex >= 0) {
            currentChapterIndex < chapters.lastIndex
        } else false
        val hasNext = if (chapters.isNotEmpty() && currentChapterIndex >= 0) {
            currentChapterIndex > 0
        } else false

        val previousTitle = if (chapters.isNotEmpty() && currentChapterIndex in 0 until chapters.lastIndex) {
            chapters[currentChapterIndex + 1].name
        } else ""
        val nextTitle = if (chapters.isNotEmpty() && currentChapterIndex > 0) {
            chapters[currentChapterIndex - 1].name
        } else ""

        // Seamlessly preload next & previous chapter pages with Wi-Fi gate, offline skip, dedup & cancellation
        val preloadContext = coil3.compose.LocalPlatformContext.current
        val preloadUa = remember { CloudflareChallengeHeuristics.defaultReaderUserAgent() }
        val preloadPagesSetting by settingsRepository.readerPreloadPages.collectAsState()
        val preloadOnlyOnWifi by settingsRepository.preloadOnlyOnWifi.collectAsState()
        val nextChapterUrl = if (chapters.isNotEmpty() && currentChapterIndex > 0) {
            chapters[currentChapterIndex - 1].url
        } else null
        val prevChapterUrl = if (chapters.isNotEmpty() && currentChapterIndex in 0 until chapters.lastIndex) {
            chapters[currentChapterIndex + 1].url
        } else null
        LaunchedEffect(currentChapterUrl, nextChapterUrl, prevChapterUrl, preloadPagesSetting, preloadOnlyOnWifi) {
            if (preloadPagesSetting <= 0 || (nextChapterUrl == null && prevChapterUrl == null)) return@LaunchedEffect
            val imageLoader = coil3.SingletonImageLoader.get(preloadContext)
            val isUnmetered = networkProvider.isUnmeteredWifi()
            val targets = listOfNotNull(
                nextChapterUrl?.let { it to false },
                prevChapterUrl?.let { it to true }
            )
            for ((targetUrl, takeFromEnd) in targets) {
                val decision = PrefetchPolicy.evaluateImagePrefetch(
                    preloadPages = preloadPagesSetting,
                    preloadOnlyOnWifi = preloadOnlyOnWifi,
                    isUnmeteredWifi = isUnmetered,
                    isChapterDownloaded = downloadManager.isChapterDownloaded(mangaUrl, targetUrl)
                )
                if (decision == PrefetchDecision.ALLOW) {
                    val targetPages = runSuspendCatching {
                        repository.getPages(targetUrl, sourceId).firstOrNull()
                    }.getOrNull().orEmpty()
                    val slice = if (takeFromEnd) targetPages.takeLast(3) else targetPages.take(3)
                    val pagesByUrl = slice.mapNotNull { page ->
                        val url = (page.imageUrl ?: page.url)?.trim()
                        if (PrefetchPolicy.isSafeHttpUrl(url) && url != null) url to page else null
                    }.toMap()
                    if (pagesByUrl.isNotEmpty()) {
                        prefetchCoordinator.prefetchImages(pagesByUrl.keys.toList()) { url ->
                            val page = pagesByUrl[url]
                            imageLoader.execute(
                                buildReaderImageRequest(
                                    context = preloadContext,
                                    imageUrl = url,
                                    headers = page?.headers,
                                    defaultUserAgent = preloadUa,
                                    memoryCachePolicy = coil3.request.CachePolicy.DISABLED
                                )
                            )
                        }
                    }
                }
            }
        }

        val coroutineScope = rememberCoroutineScope { AppCoroutineExceptionHandler }
        val snackbarHostState = remember { SnackbarHostState() }

        var savedPageForChapter by remember(currentChapterUrl) { mutableIntStateOf(0) }
        var savedPageLoaded by remember(currentChapterUrl) { mutableStateOf(false) }

        val currentChapter = chapters.getOrNull(currentChapterIndex)
        LaunchedEffect(currentChapterUrl) {
            savedPageForChapter = repository.getSavedChapterPage(currentChapterUrl)
            savedPageLoaded = true
        }

        LaunchedEffect(currentChapterUrl, currentChapter?.url) {
            try {
                repository.recordHistory(currentChapterUrl)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                AppLogger.e("WebtoonReaderScreen", "recordHistory failed (${t::class.simpleName ?: "Error"})")
                snackbarHostState.showSnackbar("Could not record reading history.")
            }
        }

        var isSettingsOpen by rememberSaveable { mutableStateOf(false) }
        val resolvedTitleKey = remember(mangaDetails?.title, mangaUrl) {
            canonicalTitleKey(mangaDetails?.title ?: mangaUrl, isNovel = false)
        }
        var isCurrentBookmarked by remember(currentChapterUrl, currentChapter?.isBookmarked) {
            mutableStateOf(currentChapter?.isBookmarked == true)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            WebtoonReaderScreenContent(
                chapterUrl = currentChapterUrl,
                chapterTitle = currentChapterTitle,
                pages = pages,
                onBack = { navigator.pop() },
                settingsRepository = settingsRepository,
                titleKey = resolvedTitleKey,
                readerPrefsRepository = readerPrefsRepository,
                onOpenSettings = { isSettingsOpen = true },
                isSettingsOpen = isSettingsOpen,
                isBookmarked = isCurrentBookmarked,
                onToggleBookmark = {
                    val next = !isCurrentBookmarked
                    isCurrentBookmarked = next
                    coroutineScope.launchSafe(
                        tag = "WebtoonReaderScreen",
                        onError = {
                            isCurrentBookmarked = !next
                            coroutineScope.launchSafe("WebtoonReaderScreen", onError = {}) {
                                snackbarHostState.showSnackbar("Could not update chapter bookmark.")
                            }
                        }
                    ) {
                        repository.setChapterBookmark(currentChapterUrl, next)
                    }
                },
                onRetryPages = { pagesRefreshTrigger++ },
                isOfflineCached = isDownloaded,
                networkProvider = networkProvider,
                prefetchCoordinator = prefetchCoordinator,
                onProgressChange = { page, isCompleted ->
                    val targetChapterUrl = currentChapterUrl
                    val pagesSnapshot = pages
                    val chaptersSnapshot = chapters
                    val chapterIdxSnapshot = currentChapterIndex
                    webtoonPersistenceScope.launch {
                        try {
                            withContext(NonCancellable) {
                                repository.updateChapterProgress(targetChapterUrl, page, isCompleted)
                            }
                        } catch (t: Throwable) {
                            AppLogger.e("WebtoonReaderScreen", "updateChapterProgress failed (${t::class.simpleName ?: "Error"})")
                            coroutineScope.launchSafe("WebtoonReaderScreen", onError = {}) {
                                snackbarHostState.showSnackbar("Could not save reading progress.")
                            }
                        }

                        if (settingsRepository.autoDownloadNextChapter.value) {
                            val totalPages = pagesSnapshot.size.coerceAtLeast(1)
                            val progressFraction = page.toFloat() / totalPages
                            if (progressFraction >= 0.8f || isCompleted) {
                                if (chaptersSnapshot.isNotEmpty() && chapterIdxSnapshot > 0) {
                                    val nextChapter = chaptersSnapshot[chapterIdxSnapshot - 1]
                                    val isNextDownloaded = downloadManager.isChapterDownloaded(mangaUrl, nextChapter.url)
                                    val nextStatus = downloadManager.getChapterStatus(mangaUrl, nextChapter.url)
                                    if (!isNextDownloaded && nextStatus == null) {
                                        val resolvedSid = sourceId?.toLongOrNull()
                                            ?: mangaDetails?.sourceId?.takeIf { it != 0L }
                                            ?: repository.resolveSource(sourceId, mangaUrl, nextChapter.url)?.id
                                            ?: 0L
                                        val baseManga = mangaDetails ?: SourceManga(
                                            url = mangaUrl,
                                            title = currentChapterTitle
                                        )
                                        val targetManga = baseManga.copy(sourceId = resolvedSid)
                                        downloadManager.enqueue(targetManga, listOf(nextChapter))
                                    }
                                }
                            }
                        }
                    }
                },
                onPreviousChapter = {
                    if (chapters.isNotEmpty() && currentChapterIndex in 0 until chapters.lastIndex) {
                        val prevChapter = chapters[currentChapterIndex + 1]
                        startAtEndOnLoad = true
                        currentChapterUrl = prevChapter.url
                        currentChapterTitle = prevChapter.name
                    }
                },
                onNextChapter = {
                    if (chapters.isNotEmpty() && currentChapterIndex > 0) {
                        val finishingUrl = currentChapterUrl
                        val finishingPage = pages.size.coerceAtLeast(1)
                        val markFinished = settingsRepository.autoMarkReadOnFinish.value
                        webtoonPersistenceScope.launch {
                            withContext(NonCancellable) {
                                repository.updateChapterProgress(finishingUrl, finishingPage, markFinished)
                            }
                        }
                        val nextChapter = chapters[currentChapterIndex - 1]
                        startAtEndOnLoad = false
                        currentChapterUrl = nextChapter.url
                        currentChapterTitle = nextChapter.name
                    }
                },
                startAtEndOnLoad = startAtEndOnLoad,
                initialPage = savedPageForChapter,
                initialPageReady = savedPageLoaded,
                hasPreviousChapter = hasPrevious,
                hasNextChapter = hasNext,
                previousChapterTitle = previousTitle,
                nextChapterTitle = nextTitle
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            )
        }

        if (isSettingsOpen) {
            ReaderSettingsBottomSheet(
                onDismiss = { isSettingsOpen = false },
                settingsRepository = settingsRepository,
                titleKey = resolvedTitleKey,
                readerPrefsRepository = readerPrefsRepository
            )
        }
    }
}

@Composable
fun WebtoonReaderScreenContent(
    chapterUrl: String = "",
    chapterTitle: String,
    pages: List<SourcePage>,
    onBack: () -> Unit,
    settingsRepository: SettingsRepository,
    titleKey: String? = null,
    readerPrefsRepository: ReaderPrefsRepository,
    onOpenSettings: () -> Unit = {},
    isSettingsOpen: Boolean = false,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    onRetryPages: () -> Unit = {},
    isOfflineCached: Boolean = false,
    onProgressChange: (page: Int, isCompleted: Boolean) -> Unit = { _, _ -> },
    onPreviousChapter: () -> Unit = {},
    onNextChapter: () -> Unit = {},
    hasPreviousChapter: Boolean = true,
    hasNextChapter: Boolean = true,
    previousChapterTitle: String = "",
    nextChapterTitle: String = "",
    startAtEndOnLoad: Boolean = false,
    initialPage: Int = 0,
    initialPageReady: Boolean = true,
    networkProvider: NetworkConnectivityProvider? = null,
    prefetchCoordinator: ChapterPrefetchCoordinator? = null,
    modifier: Modifier = Modifier
) {
    val glassState = rememberPanelGlassState()
    val listState = rememberLazyListState()
    ui.glass.BindGlassScrollState(glassState, listState)
    val coroutineScope = rememberCoroutineScope()

    val repo = settingsRepository
    val prefsRepo = readerPrefsRepository
    val resolvedSettings by remember(titleKey, repo, prefsRepo) {
        val overrideFlow = if (titleKey != null) prefsRepo.observePrefs(titleKey) else flowOf(null)
        observeResolvedMangaSettings(titleKey ?: "", repo, overrideFlow)
    }.collectAsState(initial = resolveReaderSettings(titleKey ?: "", repo, null))

    val readingMode = resolvedSettings.readingMode
    val sidePadding = resolvedSettings.sidePadding
    val brightness = resolvedSettings.brightness
    val cropBorders by repo.cropBorders.collectAsState()
    val splitDoubleSpread = resolvedSettings.splitDoubleSpread
    val dualPageOffset = resolvedSettings.dualPageOffset
    val volumeKeyNavEnabled = resolvedSettings.volumeKeyNavigation
    val readerColorFilter = resolvedSettings.colorFilter
    val autoMarkReadOnFinish by repo.autoMarkReadOnFinish.collectAsState()
    val readerPreloadPages = resolvedSettings.readerPreloadPages
    val preloadOnlyOnWifi = resolvedSettings.preloadOnlyOnWifi
    val tapZonesEnabled by repo.readerTapZonesEnabled.collectAsState()
    val cutoutPadding by repo.readerCutoutPadding.collectAsState()

    // Chapter transition lock prevents double-firing or mid-load jumps (auto-resets if chapterUrl doesn't change)
    var isChapterTransitioning by remember(chapterUrl) { mutableStateOf(false) }
    LaunchedEffect(isChapterTransitioning) {
        if (isChapterTransitioning) {
            kotlinx.coroutines.delay(500L)
            isChapterTransitioning = false
        }
    }
    val safePreviousChapter: () -> Unit = remember(chapterUrl, onPreviousChapter) {
        {
            if (!isChapterTransitioning) {
                isChapterTransitioning = true
                onPreviousChapter()
            }
        }
    }
    val safeNextChapter: () -> Unit = remember(chapterUrl, onNextChapter) {
        {
            if (!isChapterTransitioning) {
                isChapterTransitioning = true
                onNextChapter()
            }
        }
    }

    var areControlsVisible by remember { mutableStateOf(true) }
    var isDraggingScrollbar by remember { mutableStateOf(false) }
    var controlsInteractionTick by remember { mutableIntStateOf(0) }

    var isAutoscrollActive by remember { mutableStateOf(false) }
    var autoscrollSpeed by remember { mutableFloatStateOf(1f) }
    var isAutoscrollPausedByTouch by remember { mutableStateOf(false) }

    // Auto-hide reader controls after brief inactivity when not interacting with sheets/scrollbar/autoscroll
    LaunchedEffect(
        areControlsVisible,
        isSettingsOpen,
        isDraggingScrollbar,
        isAutoscrollActive,
        controlsInteractionTick
    ) {
        if (
            shouldAutoHideReaderControls(
                areControlsVisible = areControlsVisible,
                isSettingsOpen = isSettingsOpen,
                isDraggingScrollbar = isDraggingScrollbar,
                isAutoscrollActive = isAutoscrollActive
            )
        ) {
            kotlinx.coroutines.delay(READER_CONTROLS_AUTO_HIDE_MS)
            areControlsVisible = false
        }
    }

    // Clean up autoscroll when leaving screen or changing chapter
    DisposableEffect(chapterUrl) {
        onDispose {
            isAutoscrollActive = false
        }
    }

    // Touch-to-pause: If user drags or flings, pause autoscroll
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && isAutoscrollActive && !isAutoscrollPausedByTouch) {
            isAutoscrollPausedByTouch = true
        }
    }

    // Autoscroll continuous frame pump
    LaunchedEffect(isAutoscrollActive, isAutoscrollPausedByTouch, autoscrollSpeed, hasNextChapter, isChapterTransitioning) {
        if (!isAutoscrollActive || isAutoscrollPausedByTouch) return@LaunchedEffect
        val baseSpeedPx = 36f * autoscrollSpeed
        var lastTime = 0L
        while (isActive && isAutoscrollActive && !isAutoscrollPausedByTouch) {
            withFrameNanos { now ->
                if (lastTime > 0L) {
                    val dt = (now - lastTime) / 1_000_000_000f
                    val delta = baseSpeedPx * dt
                    if (listState.canScrollForward) {
                        listState.dispatchRawDelta(delta)
                    } else if (hasNextChapter && !isChapterTransitioning) {
                        isAutoscrollActive = false
                        safeNextChapter()
                    } else {
                        isAutoscrollActive = false
                    }
                }
                lastTime = now
            }
        }
    }

    val displayPages = pages

    val isRtl = readingMode == DefaultReadingMode.RIGHT_TO_LEFT

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PanelBackground)
    ) {
        val isLandscapeOrTablet = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 480.dp)
        val isDualSpreadActive = isLandscapeOrTablet && splitDoubleSpread && (readingMode == DefaultReadingMode.RIGHT_TO_LEFT || readingMode == DefaultReadingMode.LEFT_TO_RIGHT)

        val spreads = remember(displayPages.size, readingMode, dualPageOffset) {
            DualPageEngine.calculateSpreads(
                pageCount = displayPages.size,
                isRtl = readingMode == DefaultReadingMode.RIGHT_TO_LEFT,
                offsetCover = dualPageOffset
            )
        }

        val totalContentCount = if (isDualSpreadActive) spreads.size + 1 else displayPages.size + 1
        val pagerState = rememberPagerState(pageCount = { totalContentCount })
        var isPageZoomed by remember(chapterUrl, pagerState.currentPage) { mutableStateOf(false) }

        // Persist and restore scroll/pager position across process death; only reset to 0 when chapter changes
        var previousChapterUrl by rememberSaveable { mutableStateOf(chapterUrl) }
        var savedPageIndex by rememberSaveable(chapterUrl) { mutableIntStateOf(0) }
        var savedScrollOffset by rememberSaveable(chapterUrl) { mutableIntStateOf(0) }
        var hasRestoredSavedPosition by remember(chapterUrl) { mutableStateOf(false) }

        LaunchedEffect(chapterUrl, displayPages.size, initialPageReady, initialPage) {
            if (!initialPageReady || displayPages.isEmpty()) return@LaunchedEffect
            val resumedIndex = if (initialPage > 0) (initialPage - 1).coerceIn(0, displayPages.lastIndex) else 0
            if (shouldResetReaderScroll(previousChapterUrl, chapterUrl)) {
                previousChapterUrl = chapterUrl
                val targetIdx = if (startAtEndOnLoad) displayPages.lastIndex else resumedIndex
                savedPageIndex = targetIdx
                savedScrollOffset = 0
                hasRestoredSavedPosition = true
                // Index 0 in WEBTOON LazyColumn is WebtoonPreviousChapterHeader; pages start at 1.
                listState.scrollToItem(targetIdx + 1)
                pagerState.scrollToPage(
                    if (isDualSpreadActive && startAtEndOnLoad) (spreads.size - 1).coerceAtLeast(0) else targetIdx
                )
            } else if (!hasRestoredSavedPosition) {
                val targetIndex = maxOf(savedPageIndex, resumedIndex).coerceIn(0, displayPages.lastIndex)
                if (targetIndex > 0 || savedScrollOffset > 0) {
                    listState.scrollToItem(targetIndex + 1, savedScrollOffset.coerceAtLeast(0))
                    pagerState.scrollToPage(targetIndex)
                } else {
                    listState.scrollToItem(1)
                }
                hasRestoredSavedPosition = true
            }
        }

        LaunchedEffect(
            hasRestoredSavedPosition,
            displayPages.size,
            readingMode,
            listState.firstVisibleItemIndex,
            listState.firstVisibleItemScrollOffset,
            pagerState.currentPage
        ) {
            if (hasRestoredSavedPosition && displayPages.isNotEmpty()) {
                if (readingMode == DefaultReadingMode.WEBTOON) {
                    savedPageIndex = (listState.firstVisibleItemIndex - 1).coerceIn(0, displayPages.lastIndex)
                    savedScrollOffset = listState.firstVisibleItemScrollOffset.coerceAtLeast(0)
                } else {
                    savedPageIndex = pagerState.currentPage.coerceIn(0, displayPages.lastIndex)
                    savedScrollOffset = 0
                }
            }
        }

        // Guard so downward/upward over-scroll at chapter edges requires deliberate user pull & only triggers once
        var hasTriggeredAutoNext by remember(chapterUrl) { mutableStateOf(false) }
        var hasTriggeredAutoPrev by remember(chapterUrl) { mutableStateOf(false) }
        var hasUserScrolledInChapter by remember(chapterUrl) { mutableStateOf(false) }
        var pullDownOverscrollPx by remember(chapterUrl) { mutableFloatStateOf(0f) }
        var pullUpOverscrollPx by remember(chapterUrl) { mutableFloatStateOf(0f) }

        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress) {
                hasUserScrolledInChapter = true
            }
        }

        val isWebtoonAtBottomEdge = readingMode == DefaultReadingMode.WEBTOON &&
            hasRestoredSavedPosition &&
            hasUserScrolledInChapter &&
            !listState.canScrollForward
        val canTriggerAutoNext = hasNextChapter &&
            !hasTriggeredAutoNext &&
            !isChapterTransitioning &&
            displayPages.isNotEmpty()

        LaunchedEffect(
            readingMode,
            chapterUrl,
            hasNextChapter,
            hasTriggeredAutoNext,
            isChapterTransitioning,
            hasRestoredSavedPosition,
            displayPages.size,
            listState.canScrollForward,
            hasUserScrolledInChapter
        ) {
            if (isWebtoonAtBottomEdge && canTriggerAutoNext) {
                kotlinx.coroutines.delay(220L)
                if (!hasTriggeredAutoNext && !isChapterTransitioning && !listState.canScrollForward) {
                    hasTriggeredAutoNext = true
                    pullDownOverscrollPx = 0f
                    safeNextChapter()
                }
            }
        }

        val autoNextNestedScroll = remember(chapterUrl, hasNextChapter, hasPreviousChapter, displayPages.size) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput) {
                        return Offset.Zero
                    }
                    hasUserScrolledInChapter = true
                    // Check edge overscroll in onPreScroll so platform bouncy overscroll (iOS) does not consume it first.
                    val isPullingTop = !listState.canScrollBackward && available.y > 0f
                    val canTriggerPrev = hasPreviousChapter && !hasTriggeredAutoPrev && !isChapterTransitioning
                    if (isPullingTop && canTriggerPrev && displayPages.isNotEmpty()) {
                        pullUpOverscrollPx += available.y
                        if (shouldAutoReturnOnTopScroll(
                                hasPreviousChapter = hasPreviousChapter,
                                alreadyTriggered = hasTriggeredAutoPrev || isChapterTransitioning,
                                canScrollBackward = listState.canScrollBackward,
                                upwardScrollDeltaY = pullUpOverscrollPx,
                                isEmptyPages = displayPages.isEmpty()
                            )
                        ) {
                            hasTriggeredAutoPrev = true
                            pullUpOverscrollPx = 0f
                            safePreviousChapter()
                        }
                    } else if (listState.canScrollBackward || available.y < 0f) {
                        pullUpOverscrollPx = 0f
                    }

                    val isPullingBottom = !listState.canScrollForward && available.y < 0f
                    val canTriggerNext = hasNextChapter && !hasTriggeredAutoNext && !isChapterTransitioning
                    if (isPullingBottom && canTriggerNext && displayPages.isNotEmpty()) {
                        pullDownOverscrollPx += available.y
                        if (shouldAutoAdvanceOnBottomScroll(
                                hasNextChapter = hasNextChapter,
                                alreadyTriggered = hasTriggeredAutoNext || isChapterTransitioning,
                                canScrollForward = listState.canScrollForward,
                                downwardScrollDeltaY = pullDownOverscrollPx,
                                isEmptyPages = displayPages.isEmpty()
                            )
                        ) {
                            hasTriggeredAutoNext = true
                            pullDownOverscrollPx = 0f
                            safeNextChapter()
                        }
                    } else if (listState.canScrollForward || available.y > 0f) {
                        pullDownOverscrollPx = 0f
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    pullDownOverscrollPx = 0f
                    pullUpOverscrollPx = 0f
                    return Velocity.Zero
                }
            }
        }

        // Derive scroll progression percentage 0f..1f
        val currentProgress by remember(readingMode, displayPages.size, isDualSpreadActive, spreads.size) {
            derivedStateOf {
                if (readingMode == DefaultReadingMode.WEBTOON) {
                    val total = displayPages.size
                    if (total <= 1) 0f
                    else {
                        val index = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0).toFloat()
                        val offset = listState.firstVisibleItemScrollOffset.toFloat() / 1000f
                        ((index + offset) / total.toFloat()).coerceIn(0f, 1f)
                    }
                } else if (isDualSpreadActive) {
                    val total = spreads.size
                    if (total <= 1) 0f
                    else (pagerState.currentPage.toFloat() / (total - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                } else {
                    val total = displayPages.size
                    if (total <= 1) 0f
                    else {
                        (pagerState.currentPage.toFloat() / (total - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    }
                }
            }
        }

        // Current page counter for indicator pill
        val currentPageIndex by remember(readingMode, displayPages.size) {
            derivedStateOf {
                computeReaderPageIndex(
                    readingMode = readingMode,
                    firstVisibleItemIndex = listState.firstVisibleItemIndex,
                    pagerCurrentPage = pagerState.currentPage,
                    pageCount = displayPages.size
                )
            }
        }

        val currentDisplayPageLabel by remember(isDualSpreadActive, pagerState.currentPage, spreads, displayPages.size, currentPageIndex) {
            derivedStateOf {
                if (isDualSpreadActive && pagerState.currentPage < spreads.size) {
                    DualPageEngine.getSpreadPageRangeLabel(spreads[pagerState.currentPage], displayPages.size)
                } else {
                    "$currentPageIndex / ${displayPages.size}"
                }
            }
        }

        val isAtEndOfChapter by remember(readingMode, displayPages.size, isDualSpreadActive, spreads.size) {
            derivedStateOf {
                isReaderChapterFinished(
                    readingMode = readingMode,
                    pageCount = displayPages.size,
                    firstVisibleItemIndex = listState.firstVisibleItemIndex,
                    lastVisibleItemIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0,
                    canScrollForward = listState.canScrollForward,
                    pagerCurrentPage = pagerState.currentPage,
                    isDualSpreadActive = isDualSpreadActive,
                    spreadCount = spreads.size
                )
            }
        }

        var latestKnownPage by remember(chapterUrl) { mutableIntStateOf(0) }
        var latestKnownFinished by remember(chapterUrl) { mutableStateOf(false) }

        LaunchedEffect(hasRestoredSavedPosition, displayPages.size, currentPageIndex, isAtEndOfChapter, autoMarkReadOnFinish) {
            if (!hasRestoredSavedPosition || displayPages.isEmpty()) return@LaunchedEffect
            val finishedNow = autoMarkReadOnFinish && isAtEndOfChapter
            latestKnownPage = currentPageIndex
            latestKnownFinished = latestKnownFinished || finishedNow
            if (!finishedNow) {
                kotlinx.coroutines.delay(400L)
            }
            onProgressChange(currentPageIndex, finishedNow)
        }

        DisposableEffect(chapterUrl) {
            onDispose {
                if (hasRestoredSavedPosition && displayPages.isNotEmpty() && latestKnownPage > 0) {
                    onProgressChange(latestKnownPage, autoMarkReadOnFinish && latestKnownFinished)
                }
            }
        }

        // Smart Background Preloader: Proactively buffers ahead next pages with Wi-Fi gate, offline skip & dedup
        val platformContext = LocalPlatformContext.current
        val defaultReaderUa = remember { CloudflareChallengeHeuristics.defaultReaderUserAgent() }
        val cropVerticalBorders = readingMode != DefaultReadingMode.WEBTOON
        val effectivePrefetchCoordinator = prefetchCoordinator ?: remember { ChapterPrefetchCoordinator() }
        var lastPreloadedEnd by remember(displayPages, readerPreloadPages, cropBorders, cropVerticalBorders) { mutableIntStateOf(0) }
        LaunchedEffect(
            currentPageIndex,
            displayPages,
            readerPreloadPages,
            preloadOnlyOnWifi,
            isOfflineCached,
            defaultReaderUa,
            cropBorders,
            cropVerticalBorders
        ) {
            if (displayPages.isEmpty()) return@LaunchedEffect
            val decision = PrefetchPolicy.evaluateImagePrefetch(
                preloadPages = readerPreloadPages,
                preloadOnlyOnWifi = preloadOnlyOnWifi,
                isUnmeteredWifi = networkProvider?.isUnmeteredWifi() ?: true,
                isChapterDownloaded = isOfflineCached
            )
            if (decision != PrefetchDecision.ALLOW) return@LaunchedEffect
            val imageLoader = coil3.SingletonImageLoader.get(platformContext)
            val window = computePreloadIndices(
                currentPageIndex = currentPageIndex,
                preloadCount = readerPreloadPages,
                totalPages = displayPages.size,
                alreadyPreloadedEnd = lastPreloadedEnd
            )
            if (window.isEmpty()) return@LaunchedEffect
            val pagesByUrl = window.mapNotNull { i ->
                val page = displayPages[i]
                val url = (page.imageUrl ?: page.url)?.trim()
                if (PrefetchPolicy.isSafeHttpUrl(url) && url != null) url to page else null
            }.toMap()
            lastPreloadedEnd = window.last + 1
            if (pagesByUrl.isNotEmpty()) {
                effectivePrefetchCoordinator.prefetchImages(pagesByUrl.keys.toList()) { url ->
                    val page = pagesByUrl[url]
                    val request = buildReaderImageRequest(
                        context = platformContext,
                        imageUrl = url,
                        headers = page?.headers,
                        defaultUserAgent = defaultReaderUa,
                        cropBorders = cropBorders,
                        cropVerticalBorders = cropVerticalBorders
                    )
                    imageLoader.execute(request)
                }
            }
        }

        val horizontalPadding = maxWidth * sidePadding.coerceIn(0f, 0.4f)

        val handlePrevious: () -> Unit = {
            coroutineScope.launch {
                if (readingMode == DefaultReadingMode.WEBTOON) {
                    val target = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                    listState.animateScrollToItem(target)
                } else {
                    val prevPage = (pagerState.currentPage - 1).coerceAtLeast(0)
                    pagerState.animateScrollToPage(prevPage)
                }
            }
        }

        val handleNext: () -> Unit = {
            coroutineScope.launch {
                if (readingMode == DefaultReadingMode.WEBTOON) {
                    val target = (listState.firstVisibleItemIndex + 1).coerceAtMost(displayPages.size)
                    listState.animateScrollToItem(target)
                } else {
                    val maxLimit = if (isDualSpreadActive) spreads.size else displayPages.size
                    val nextPage = (pagerState.currentPage + 1).coerceAtMost(maxLimit)
                    pagerState.animateScrollToPage(nextPage)
                }
            }
        }

        val handleToggleControls: () -> Unit = {
            if (isAutoscrollActive) {
                isAutoscrollPausedByTouch = !isAutoscrollPausedByTouch
            } else {
                areControlsVisible = !areControlsVisible
            }
        }

        // Sync active page position when switching readingMode or dual-page mode mid-chapter
        var lastKnownMode by remember { mutableStateOf(readingMode) }
        var lastKnownDual by remember { mutableStateOf(isDualSpreadActive) }
        LaunchedEffect(readingMode, isDualSpreadActive, displayPages.size) {
            if (displayPages.isNotEmpty() && (lastKnownMode != readingMode || lastKnownDual != isDualSpreadActive)) {
                val targetPage = savedPageIndex.coerceIn(0, displayPages.lastIndex)
                if (readingMode == DefaultReadingMode.WEBTOON) {
                    listState.scrollToItem(targetPage + 1)
                } else if (isDualSpreadActive) {
                    val spreadIdx = DualPageEngine.findSpreadIndexForPage(spreads, targetPage)
                    pagerState.scrollToPage(spreadIdx)
                } else {
                    pagerState.scrollToPage(targetPage)
                }
                lastKnownMode = readingMode
                lastKnownDual = isDualSpreadActive
            }
        }

        // Volume key navigation across ALL reading modes (respects RTL/LTR and dual-page)
        val volumeKeyState = LocalVolumeKeyState.current
        val volumeUpCount = volumeKeyState.upPresses.value
        val volumeDownCount = volumeKeyState.downPresses.value
        var lastHandledVolumeUp by remember { mutableIntStateOf(volumeUpCount) }
        var lastHandledVolumeDown by remember { mutableIntStateOf(volumeDownCount) }
        LaunchedEffect(volumeUpCount, volumeKeyNavEnabled) {
            if (volumeUpCount > lastHandledVolumeUp) {
                lastHandledVolumeUp = volumeUpCount
                if (volumeKeyNavEnabled) {
                    handlePrevious()
                }
            }
        }
        LaunchedEffect(volumeDownCount, volumeKeyNavEnabled) {
            if (volumeDownCount > lastHandledVolumeDown) {
                lastHandledVolumeDown = volumeDownCount
                if (volumeKeyNavEnabled) {
                    handleNext()
                }
            }
        }

        // LAYER 1: Artwork Reading Viewport (Multi-Mode Engine with Side Padding & optional Cutout Guard)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (cutoutPadding) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
                .padding(horizontal = horizontalPadding)
                .glassSource(glassState)
        ) {
            if (displayPages.isEmpty()) {
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                val isExternal = chapterUrl.startsWith("http://", ignoreCase = true) || chapterUrl.startsWith("https://", ignoreCase = true)
                var retryAttempt by remember(chapterUrl) { mutableIntStateOf(0) }
                var loadingTimedOut by remember(chapterUrl, retryAttempt) { mutableStateOf(false) }

                LaunchedEffect(chapterUrl, retryAttempt, displayPages.isEmpty()) {
                    if (!isExternal && displayPages.isEmpty()) {
                        kotlinx.coroutines.delay(10_000L)
                        if (displayPages.isEmpty()) {
                            loadingTimedOut = true
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isExternal) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "Official External Chapter",
                                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "This chapter is officially hosted externally.\nTap below to open and read on the official site.",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            ui.components.PanelButton(
                                text = "Open in Browser",
                                icon = Icons.Default.PlayArrow,
                                onClick = { uriHandler.openUri(chapterUrl) }
                            )
                        }
                    } else if (loadingTimedOut) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "Unable to load chapter pages",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "The source returned no pages or timed out. Check your connection or try another mirror.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ui.components.PanelButton(
                                    text = "Go Back",
                                    variant = ui.components.ButtonVariant.OUTLINE,
                                    onClick = onBack
                                )
                                ui.components.PanelButton(
                                    text = "Retry",
                                    onClick = {
                                        loadingTimedOut = false
                                        retryAttempt++
                                        onRetryPages()
                                    }
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Loading chapter pages...",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                when (readingMode) {
                DefaultReadingMode.WEBTOON -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(autoNextNestedScroll)
                                .readerTapHandler(
                                    isRtl = false,
                                    tapZonesEnabled = false,
                                    onPrevious = handleToggleControls,
                                    onToggleControls = handleToggleControls,
                                    onNext = handleToggleControls
                                )
                        ) {
                            item(key = "prev_chapter_header_${chapterTitle}") {
                                WebtoonPreviousChapterHeader(
                                    currentChapterTitle = chapterTitle,
                                    previousChapterTitle = previousChapterTitle,
                                    hasPreviousChapter = hasPreviousChapter,
                                    onPreviousChapter = safePreviousChapter
                                )
                            }
                            itemsIndexed(
                                items = displayPages,
                                key = { index, page -> "${index}_${page.url}" }
                            ) { index, page ->
                                val imageUrl = page.imageUrl ?: page.url
                                val hasValidImage = !imageUrl.isBlank() && (
                                    imageUrl.startsWith("http://", ignoreCase = true) ||
                                    imageUrl.startsWith("https://", ignoreCase = true) ||
                                    imageUrl.startsWith("file:", ignoreCase = true) ||
                                    imageUrl.startsWith("/")
                                )
                                WebtoonPanelSlice(
                                    sliceIndex = index,
                                    totalSlices = displayPages.size,
                                    cropBorders = cropBorders,
                                    cropVerticalBorders = false,
                                    page = page,
                                    colorFilter = readerColorFilter,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (hasValidImage) Modifier.wrapContentHeight()
                                            else Modifier.height(if (cropBorders) 540.dp else 520.dp)
                                        )
                                )
                            }
                            if (hasNextChapter) {
                                item(key = "seamless_gap_${chapterTitle}") {
                                    WebtoonChapterTransitionGap(
                                        currentChapterTitle = chapterTitle,
                                        nextChapterTitle = nextChapterTitle,
                                        onContinueToNextChapter = onNextChapter,
                                        glassState = glassState
                                    )
                                }
                            } else {
                                item(key = "end_of_series_${chapterTitle}") {
                                    WebtoonEndOfSeriesCard(
                                        chapterTitle = chapterTitle,
                                        onBack = onBack,
                                        glassState = glassState
                                    )
                                }
                            }
                        }

                        WebtoonVerticalScrollbar(
                            listState = listState,
                            isControlsVisible = areControlsVisible,
                            onDraggingChanged = { dragging ->
                                isDraggingScrollbar = dragging
                                if (dragging) controlsInteractionTick++
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(
                                    end = 4.dp,
                                    top = if (areControlsVisible) 88.dp else 12.dp,
                                    bottom = if (areControlsVisible) 88.dp else 12.dp
                                )
                        )
                    }
                }
                DefaultReadingMode.RIGHT_TO_LEFT -> {
                    HorizontalPager(
                        state = pagerState,
                        reverseLayout = true,
                        userScrollEnabled = !isPageZoomed,
                        modifier = Modifier
                            .fillMaxSize()
                            .readerTapHandler(
                                isRtl = true,
                                tapZonesEnabled = tapZonesEnabled,
                                onPrevious = handlePrevious,
                                onToggleControls = handleToggleControls,
                                onNext = handleNext
                            )
                    ) { pageIndex ->
                        if (isDualSpreadActive) {
                            if (pageIndex < spreads.size) {
                                DualPageSpreadCanvas(
                                    spread = spreads[pageIndex],
                                    totalPages = displayPages.size,
                                    chapterTitle = chapterTitle,
                                    isRtl = true,
                                    cropBorders = cropBorders,
                                    colorFilter = readerColorFilter,
                                    pages = displayPages,
                                    onZoomStateChanged = { isPageZoomed = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                WebtoonEndOfChapterCard(
                                    chapterTitle = chapterTitle,
                                    nextChapterTitle = nextChapterTitle,
                                    hasNextChapter = hasNextChapter,
                                    onNextChapter = safeNextChapter,
                                    glassState = glassState,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            if (pageIndex < displayPages.size) {
                                MangaPageCanvas(
                                    pageIndex = pageIndex,
                                    totalPages = displayPages.size,
                                    chapterTitle = chapterTitle,
                                    isRtl = true,
                                    cropBorders = cropBorders,
                                    page = displayPages.getOrNull(pageIndex),
                                    colorFilter = readerColorFilter,
                                    onZoomStateChanged = { isPageZoomed = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                WebtoonEndOfChapterCard(
                                    chapterTitle = chapterTitle,
                                    nextChapterTitle = nextChapterTitle,
                                    hasNextChapter = hasNextChapter,
                                    onNextChapter = safeNextChapter,
                                    glassState = glassState,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
                DefaultReadingMode.LEFT_TO_RIGHT -> {
                    HorizontalPager(
                        state = pagerState,
                        reverseLayout = false,
                        userScrollEnabled = !isPageZoomed,
                        modifier = Modifier
                            .fillMaxSize()
                            .readerTapHandler(
                                isRtl = false,
                                tapZonesEnabled = tapZonesEnabled,
                                onPrevious = handlePrevious,
                                onToggleControls = handleToggleControls,
                                onNext = handleNext
                            )
                    ) { pageIndex ->
                        if (isDualSpreadActive) {
                            if (pageIndex < spreads.size) {
                                DualPageSpreadCanvas(
                                    spread = spreads[pageIndex],
                                    totalPages = displayPages.size,
                                    chapterTitle = chapterTitle,
                                    isRtl = false,
                                    cropBorders = cropBorders,
                                    colorFilter = readerColorFilter,
                                    pages = displayPages,
                                    onZoomStateChanged = { isPageZoomed = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                WebtoonEndOfChapterCard(
                                    chapterTitle = chapterTitle,
                                    nextChapterTitle = nextChapterTitle,
                                    hasNextChapter = hasNextChapter,
                                    onNextChapter = safeNextChapter,
                                    glassState = glassState,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            if (pageIndex < displayPages.size) {
                                MangaPageCanvas(
                                    pageIndex = pageIndex,
                                    totalPages = displayPages.size,
                                    chapterTitle = chapterTitle,
                                    isRtl = false,
                                    cropBorders = cropBorders,
                                    page = displayPages.getOrNull(pageIndex),
                                    colorFilter = readerColorFilter,
                                    onZoomStateChanged = { isPageZoomed = it },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                WebtoonEndOfChapterCard(
                                    chapterTitle = chapterTitle,
                                    nextChapterTitle = nextChapterTitle,
                                    hasNextChapter = hasNextChapter,
                                    onNextChapter = safeNextChapter,
                                    glassState = glassState,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
                DefaultReadingMode.VERTICAL -> {
                    VerticalPager(
                        state = pagerState,
                        userScrollEnabled = !isPageZoomed,
                        modifier = Modifier
                            .fillMaxSize()
                            .readerTapHandler(
                                isRtl = false,
                                tapZonesEnabled = tapZonesEnabled,
                                onPrevious = handlePrevious,
                                onToggleControls = handleToggleControls,
                                onNext = handleNext
                            )
                    ) { pageIndex ->
                        if (pageIndex < displayPages.size) {
                            WebtoonPanelSlice(
                                sliceIndex = pageIndex,
                                totalSlices = displayPages.size,
                                cropBorders = cropBorders,
                                page = displayPages.getOrNull(pageIndex),
                                colorFilter = readerColorFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            WebtoonEndOfChapterCard(
                                chapterTitle = chapterTitle,
                                nextChapterTitle = nextChapterTitle,
                                hasNextChapter = hasNextChapter,
                                onNextChapter = safeNextChapter,
                                glassState = glassState,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
            }
        }

        // LAYER 1.5: In-App Brightness Dimmer Scrim Overlay (10%..100% -> 0.0..0.9 alpha black)
        val dimmerAlpha = (1f - brightness).coerceIn(0f, 0.9f)
        if (dimmerAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimmerAlpha))
            )
        }

        // LAYER 2: Minimal Floating Pill Reader Top Bar (Aidoku iOS 26 style)
        AnimatedVisibility(
            visible = areControlsVisible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val barContent = Color(0xFFF8FAFC)
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassSurface(
                    shape = CircleShape,
                    style = GlassStyle.READER_HIGH_CONTRAST,
                    context = GlassSurfaceContext.READER_OVERLAY
                ) {
                    PanelCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        size = 48.dp,
                        iconSize = 22.dp,
                        tint = barContent,
                        glassState = null,
                        backgroundColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        modifier = Modifier.requiredSize(48.dp),
                        onClick = onBack
                    )
                }

                Text(
                    text = chapterTitle,
                    color = barContent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall.copy(
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.Black.copy(alpha = 0.72f),
                            offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                            blurRadius = 6f
                        )
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )

                GlassSurface(
                    shape = CapsuleShape,
                    style = GlassStyle.READER_HIGH_CONTRAST,
                    context = GlassSurfaceContext.READER_OVERLAY
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        if (readingMode == DefaultReadingMode.WEBTOON) {
                            PanelCircleIconButton(
                                icon = if (isAutoscrollActive && !isAutoscrollPausedByTouch) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isAutoscrollActive) "Stop Autoscroll" else "Start Autoscroll",
                                size = 48.dp,
                                iconSize = 20.dp,
                                tint = if (isAutoscrollActive) MaterialTheme.colorScheme.primary else barContent,
                                glassState = null,
                                backgroundColor = Color.Transparent,
                                borderColor = Color.Transparent,
                                modifier = Modifier.requiredSize(48.dp),
                                onClick = {
                                    controlsInteractionTick++
                                    isAutoscrollActive = !isAutoscrollActive
                                    isAutoscrollPausedByTouch = false
                                }
                            )
                        }

                        if (onToggleBookmark != null) {
                            PanelCircleIconButton(
                                icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark chapter",
                                size = 48.dp,
                                iconSize = 19.dp,
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else barContent,
                                glassState = null,
                                backgroundColor = Color.Transparent,
                                borderColor = Color.Transparent,
                                modifier = Modifier.requiredSize(48.dp),
                                onClick = {
                                    controlsInteractionTick++
                                    onToggleBookmark()
                                }
                            )
                        }

                        PanelCircleIconButton(
                            icon = Icons.Default.Tune,
                            contentDescription = "Reader Settings",
                            size = 48.dp,
                            iconSize = 20.dp,
                            tint = barContent,
                            glassState = null,
                            backgroundColor = Color.Transparent,
                            borderColor = Color.Transparent,
                            modifier = Modifier.requiredSize(48.dp),
                            onClick = onOpenSettings
                        )
                    }
                }
            }
        }

        // LAYER 3: Minimal Slim Glass Bottom Bar (Safe-area aware, RTL-aware)
        AnimatedVisibility(
            visible = areControlsVisible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            val tokens = LocalGlassTokens.current
            val barContent = Color(0xFFF8FAFC)
            val navConfig = resolveReaderBottomNav(
                isRtl = isRtl,
                hasPreviousChapter = hasPreviousChapter,
                hasNextChapter = hasNextChapter
            )
            val sliderValue = mapReaderSliderFraction(currentProgress, isRtl = isRtl)

            GlassSurface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = tokens.shapeMd,
                style = GlassStyle.READER_HIGH_CONTRAST,
                context = GlassSurfaceContext.READER_OVERLAY
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PanelCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.NavigateBefore,
                        contentDescription = if (navConfig.leftIsNext) {
                            stringResource(Res.string.reader_next_chapter)
                        } else {
                            stringResource(Res.string.reader_previous_chapter)
                        },
                        size = 48.dp,
                        iconSize = 22.dp,
                        glassState = null,
                        backgroundColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        tint = if (navConfig.leftEnabled) barContent else barContent.copy(alpha = 0.28f),
                        modifier = Modifier.requiredSize(48.dp),
                        onClick = {
                            controlsInteractionTick++
                            if (navConfig.leftEnabled) {
                                if (navConfig.leftIsNext) safeNextChapter() else safePreviousChapter()
                            }
                        }
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        if (readingMode != DefaultReadingMode.WEBTOON) {
                            GlassSlider(
                                value = sliderValue,
                                onValueChange = { rawFraction ->
                                    controlsInteractionTick++
                                    val logicalFraction = mapReaderSliderFraction(rawFraction, isRtl = isRtl)
                                    coroutineScope.launch {
                                        val maxIdx = if (isDualSpreadActive) (spreads.size - 1).coerceAtLeast(0) else (displayPages.size - 1).coerceAtLeast(0)
                                        pagerState.scrollToPage((logicalFraction * maxIdx).toInt().coerceIn(0, maxIdx))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text(
                            text = currentDisplayPageLabel,
                            color = ui.theme.SubtextOnDarkScrim,
                            style = if (readingMode == DefaultReadingMode.WEBTOON) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }

                    PanelCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = if (navConfig.rightIsNext) {
                            stringResource(Res.string.reader_next_chapter)
                        } else {
                            stringResource(Res.string.reader_previous_chapter)
                        },
                        size = 48.dp,
                        iconSize = 22.dp,
                        glassState = null,
                        backgroundColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        tint = if (navConfig.rightEnabled) barContent else barContent.copy(alpha = 0.28f),
                        modifier = Modifier.requiredSize(48.dp),
                        onClick = {
                            controlsInteractionTick++
                            if (navConfig.rightEnabled) {
                                if (navConfig.rightIsNext) safeNextChapter() else safePreviousChapter()
                            }
                        }
                    )
                }
            }
        }

        // LAYER 4: Floating Autoscroll Pill (accessible even when reader controls are hidden for immersive reading)
        AnimatedVisibility(
            visible = isAutoscrollActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = if (areControlsVisible) 130.dp else 24.dp)
        ) {
            WebtoonAutoscrollPill(
                isPlaying = isAutoscrollActive,
                isPausedByTouch = isAutoscrollPausedByTouch,
                speed = autoscrollSpeed,
                onTogglePlay = {
                    if (isAutoscrollPausedByTouch) {
                        isAutoscrollPausedByTouch = false
                    } else {
                        isAutoscrollPausedByTouch = true
                    }
                },
                onCycleSpeed = {
                    autoscrollSpeed = when {
                        autoscrollSpeed <= 1.2f -> 2f
                        autoscrollSpeed <= 2.2f -> 3f
                        else -> 1f
                    }
                },
                onClose = {
                    isAutoscrollActive = false
                    isAutoscrollPausedByTouch = false
                }
            )
        }
    }
}

/**
 * In-Reader Mode Switcher segmented control allowing users to switch reading modes instantly.
 */
@Composable
private fun ReaderModeSwitcher(
    currentMode: DefaultReadingMode,
    onSelectMode: (DefaultReadingMode) -> Unit,
    glassState: PanelGlassState,
    modifier: Modifier = Modifier,
    isDualSpread: Boolean = false
) {
    val modes = listOf(
        Triple(DefaultReadingMode.RIGHT_TO_LEFT, if (isDualSpread) "RTL (2P)" else "RTL", "Japanese Right-to-Left"),
        Triple(DefaultReadingMode.LEFT_TO_RIGHT, if (isDualSpread) "LTR (2P)" else "LTR", "Western Left-to-Right"),
        Triple(DefaultReadingMode.WEBTOON, "Webtoon", "Continuous vertical scroll")
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xE60F1219))
            .border(0.75.dp, GlassBorderStrong, RoundedCornerShape(12.dp))
            .padding(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            modes.forEach { (mode, label, _) ->
                val isSelected = currentMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else Color.Transparent)
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

/**
 * Inline header above page 1 in continuous webtoon reading showing the current chapter
 * and previous chapter (with tap-to-return when a previous chapter exists).
 */
@Composable
fun WebtoonPreviousChapterHeader(
    currentChapterTitle: String,
    previousChapterTitle: String,
    hasPreviousChapter: Boolean,
    onPreviousChapter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (hasPreviousChapter) Modifier.clickable(onClick = onPreviousChapter) else Modifier)
            .statusBarsPadding()
            .padding(vertical = 20.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Current: $currentChapterTitle",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (hasPreviousChapter) {
                val prevLabel = previousChapterTitle.ifBlank { "Previous chapter" }
                "Previous: $prevLabel · Pull or tap to go back"
            } else {
                "First chapter"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
    }
}

/**
 * Inline seamless chapter transition gap for continuous webtoon vertical reading.
 * Provides a clean visual boundary showing the next chapter title and number with tap/scroll continuation.
 */
@Composable
fun WebtoonChapterTransitionGap(
    currentChapterTitle: String,
    nextChapterTitle: String,
    onContinueToNextChapter: () -> Unit,
    glassState: PanelGlassState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onContinueToNextChapter() }
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$currentChapterTitle finished",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Loading next: $nextChapterTitle",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * Minimal end-of-series footer presented when all chapters have been read.
 */
@Composable
fun WebtoonEndOfSeriesCard(
    chapterTitle: String,
    onBack: () -> Unit,
    glassState: PanelGlassState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$chapterTitle finished",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "All available chapters read",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Back to series",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

/**
 * Floating glass autoscroll controller pill with Play/Pause, speed stepper, and close button.
 */
@Composable
fun WebtoonAutoscrollPill(
    isPlaying: Boolean,
    isPausedByTouch: Boolean,
    speed: Float,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playInteraction = remember { MutableInteractionSource() }
    val speedInteraction = remember { MutableInteractionSource() }
    val closeInteraction = remember { MutableInteractionSource() }

    val speedLabel = when {
        speed <= 1.2f -> "1x"
        speed <= 2.2f -> "2x"
        else -> "3x"
    }

    val primaryAccent = MaterialTheme.colorScheme.primary
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = modifier,
        shape = tokens.shapeSm,
        style = GlassStyle.READER_HIGH_CONTRAST,
        context = GlassSurfaceContext.READER_OVERLAY
    ) {
        Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Play/Pause icon button (48dp touch target, 32dp visual circle)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = onTogglePlay
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying && !isPausedByTouch) primaryAccent else Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying && !isPausedByTouch) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying && !isPausedByTouch) "Pause Autoscroll" else "Start Autoscroll",
                        tint = if (isPlaying && !isPausedByTouch) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Speed selector badge
            Box(
                modifier = Modifier
                    .clip(CapsuleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.5.dp, GlassBorder, CapsuleShape)
                    .clickable(
                        interactionSource = speedInteraction,
                        indication = null,
                        onClick = onCycleSpeed
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = speedLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isPlaying && !isPausedByTouch) primaryAccent else Color.White
                )
            }

            // Status hint if paused by touch
            if (isPausedByTouch) {
                Text(
                    text = "Paused",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFFBBF24),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Close button (48dp touch target, 28dp visual circle)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(
                        interactionSource = closeInteraction,
                        indication = null,
                        onClick = onClose
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Exit Autoscroll",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        }
    }
}

/**
 * End-of-Chapter transition glass card presented after the last page of a chapter.
 */
@Composable
fun WebtoonEndOfChapterCard(
    chapterTitle: String,
    nextChapterTitle: String,
    hasNextChapter: Boolean,
    onNextChapter: () -> Unit,
    glassState: PanelGlassState,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val buttonInteraction = remember { MutableInteractionSource() }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        shape = tokens.shapeLg,
        style = GlassStyle.READER_HIGH_CONTRAST,
        context = GlassSurfaceContext.READER_OVERLAY
    ) {
        Box(
            modifier = Modifier.padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
        val primaryAccent = MaterialTheme.colorScheme.primary
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$chapterTitle Finished",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            val nextLabel = if (nextChapterTitle.isNotBlank()) "Up Next: $nextChapterTitle" else "Up Next: Next Chapter"
            Text(
                text = if (hasNextChapter) nextLabel else "You have caught up to the latest chapter",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))

            if (hasNextChapter) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .glassPress(buttonInteraction)
                        .background(primaryAccent)
                        .clickable(
                            interactionSource = buttonInteraction,
                            indication = null,
                            onClick = onNextChapter
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Read Next Chapter",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * Procedural stylized manhwa webtoon panel slice depicting a scenic vertical scene
 * with cherry blossom petals, dusk gradients, and torii/shrine silhouettes matching option 2.png.
 */
@Composable
fun WebtoonPanelSlice(
    sliceIndex: Int,
    totalSlices: Int,
    cropBorders: Boolean = false,
    cropVerticalBorders: Boolean = true,
    page: SourcePage? = null,
    colorFilter: ReaderColorFilter = ReaderColorFilter.DEFAULT,
    modifier: Modifier = Modifier
) {
    val imageUrl = page?.imageUrl ?: page?.url
    val hasValidImage = !imageUrl.isNullOrBlank() && (
        imageUrl.startsWith("http://", ignoreCase = true) ||
        imageUrl.startsWith("https://", ignoreCase = true) ||
        imageUrl.startsWith("file:", ignoreCase = true) ||
        imageUrl.startsWith("/")
    )

    val appliedFilter = remember(colorFilter) { ReaderColorFilters.toColorFilter(colorFilter) }

    if (hasValidImage) {
        val platformContext = LocalPlatformContext.current
        val defaultUa = remember { CloudflareChallengeHeuristics.defaultReaderUserAgent() }
        var retryKey by remember(imageUrl) { mutableIntStateOf(0) }
        var loadError by remember(retryKey, imageUrl, cropBorders) { mutableStateOf<String?>(null) }

        if (loadError != null) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                MangaPageErrorCard(
                    pageNumber = sliceIndex + 1,
                    errorMessage = loadError,
                    onRetry = {
                        loadError = null
                        retryKey++
                    }
                )
            }
        } else {
            var isImageLoaded by remember(imageUrl, retryKey) { mutableStateOf(false) }
            val imageRequest = remember(imageUrl, page?.headers, retryKey, defaultUa, cropBorders, cropVerticalBorders) {
                buildReaderImageRequest(
                    context = platformContext,
                    imageUrl = imageUrl,
                    headers = page?.headers,
                    defaultUserAgent = defaultUa,
                    cropBorders = cropBorders,
                    cropVerticalBorders = cropVerticalBorders
                )
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = "Slice ${sliceIndex + 1}",
                contentScale = ContentScale.FillWidth,
                colorFilter = appliedFilter,
                modifier = modifier
                    .fillMaxWidth()
                    .then(if (!isImageLoaded) Modifier.heightIn(min = 460.dp) else Modifier),
                onState = { state ->
                    when (state) {
                        is coil3.compose.AsyncImagePainter.State.Error -> {
                            isImageLoaded = false
                            loadError = formatImageLoadError(imageUrl, state.result.throwable.message)
                        }
                        is coil3.compose.AsyncImagePainter.State.Success -> {
                            isImageLoaded = true
                            loadError = null
                        }
                        else -> {}
                    }
                }
            )
        }
    } else {
        Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // Coordinated color palette across vertical slices to ensure seamless stitching
        val (topColor, bottomColor) = when (sliceIndex % 4) {
            0 -> Color(0xFF1E152D) to Color(0xFF351A3B) // Purple dusk
            1 -> Color(0xFF351A3B) to Color(0xFF5A2548) // Blossom magenta
            2 -> Color(0xFF5A2548) to Color(0xFF28183B) // Deep rose to navy
            else -> Color(0xFF28183B) to Color(0xFF1E152D) // Navy return
        }

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, bottomColor),
                startY = 0f,
                endY = height
            )
        )

        // Torii Gate / Architectural Silhouette in slice 0 and 1
        if (sliceIndex % 4 == 0 || sliceIndex % 4 == 1) {
            val gateColor = Color(0xFF0F0915).copy(alpha = 0.85f)
            val leftPillarInset = if (cropBorders) 0.08f else 0.12f
            val rightPillarInset = if (cropBorders) 0.86f else 0.82f
            // Left pillar
            drawRect(
                color = gateColor,
                topLeft = Offset(width * leftPillarInset, 0f),
                size = androidx.compose.ui.geometry.Size(width * 0.06f, height)
            )
            // Right pillar
            drawRect(
                color = gateColor,
                topLeft = Offset(width * rightPillarInset, 0f),
                size = androidx.compose.ui.geometry.Size(width * 0.06f, height)
            )
            // Top beam
            if (sliceIndex % 4 == 0) {
                drawRect(
                    color = gateColor,
                    topLeft = Offset(width * 0.04f, height * 0.22f),
                    size = androidx.compose.ui.geometry.Size(width * 0.92f, 24f)
                )
            }
        }

        // Falling Cherry Blossom Sakura Petals
        val petalOffsets = listOf(
            Offset(width * 0.24f, height * 0.15f) to 14f,
            Offset(width * 0.78f, height * 0.28f) to 18f,
            Offset(width * 0.45f, height * 0.42f) to 12f,
            Offset(width * 0.18f, height * 0.65f) to 16f,
            Offset(width * 0.88f, height * 0.72f) to 20f,
            Offset(width * 0.58f, height * 0.85f) to 13f,
            Offset(width * 0.32f, height * 0.92f) to 15f
        )

        for ((offset, radius) in petalOffsets) {
            val petalColor = Color(0xFFF472B6).copy(alpha = 0.55f)
            drawCircle(
                color = petalColor,
                radius = radius,
                center = offset
            )
        }

        // Hero character silhouette in slice 1 & 2
        if (sliceIndex % 4 == 1) {
            val charCenter = Offset(width * 0.5f, height * 0.75f)
            // Head
            drawCircle(
                color = Color(0xFF0A0712),
                radius = 36f,
                center = Offset(charCenter.x, charCenter.y - 45f)
            )
            // Hair flow
            val hairPath = Path().apply {
                moveTo(charCenter.x - 36f, charCenter.y - 65f)
                lineTo(charCenter.x + 36f, charCenter.y - 65f)
                lineTo(charCenter.x + 52f, charCenter.y + 40f)
                lineTo(charCenter.x - 20f, charCenter.y + 20f)
                close()
            }
            drawPath(hairPath, Color(0xFF08060E))
        }

        // Page watermark indicator
        drawCircle(
            color = Color.Black.copy(alpha = 0.3f),
            radius = 16f,
            center = Offset(width - 32f, height - 32f)
        )
    }
}
}

internal fun computeReaderPageIndex(
    readingMode: DefaultReadingMode,
    firstVisibleItemIndex: Int,
    pagerCurrentPage: Int,
    pageCount: Int
): Int {
    if (pageCount <= 0) return 0
    return if (readingMode == DefaultReadingMode.WEBTOON) {
        firstVisibleItemIndex.coerceIn(1, pageCount)
    } else {
        (pagerCurrentPage + 1).coerceIn(1, pageCount)
    }
}

internal fun isReaderChapterFinished(
    readingMode: DefaultReadingMode,
    pageCount: Int,
    firstVisibleItemIndex: Int,
    lastVisibleItemIndex: Int,
    canScrollForward: Boolean,
    pagerCurrentPage: Int,
    isDualSpreadActive: Boolean,
    spreadCount: Int
): Boolean {
    if (pageCount <= 0) return false
    return if (readingMode == DefaultReadingMode.WEBTOON) {
        firstVisibleItemIndex > pageCount ||
            (!canScrollForward && lastVisibleItemIndex >= pageCount)
    } else if (isDualSpreadActive) {
        spreadCount > 0 && pagerCurrentPage >= spreadCount - 1
    } else {
        pagerCurrentPage >= pageCount - 1
    }
}

internal fun shouldResetReaderScroll(
    previousChapterUrl: String,
    currentChapterUrl: String
): Boolean = previousChapterUrl != currentChapterUrl

internal data class ReaderBottomNavConfig(
    val leftIsNext: Boolean,
    val leftEnabled: Boolean,
    val rightIsNext: Boolean,
    val rightEnabled: Boolean
)

internal fun resolveReaderBottomNav(
    isRtl: Boolean,
    hasPreviousChapter: Boolean,
    hasNextChapter: Boolean
): ReaderBottomNavConfig = if (isRtl) {
    ReaderBottomNavConfig(
        leftIsNext = true,
        leftEnabled = hasNextChapter,
        rightIsNext = false,
        rightEnabled = hasPreviousChapter
    )
} else {
    ReaderBottomNavConfig(
        leftIsNext = false,
        leftEnabled = hasPreviousChapter,
        rightIsNext = true,
        rightEnabled = hasNextChapter
    )
}

internal fun mapReaderSliderFraction(fraction: Float, isRtl: Boolean): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    return if (isRtl) 1f - clamped else clamped
}

internal fun shouldAutoAdvanceOnBottomScroll(
    hasNextChapter: Boolean,
    alreadyTriggered: Boolean,
    canScrollForward: Boolean,
    downwardScrollDeltaY: Float,
    isEmptyPages: Boolean
): Boolean {
    return hasNextChapter &&
        !alreadyTriggered &&
        !isEmptyPages &&
        !canScrollForward &&
        downwardScrollDeltaY <= -60f
}

internal fun shouldAutoReturnOnTopScroll(
    hasPreviousChapter: Boolean,
    alreadyTriggered: Boolean,
    canScrollBackward: Boolean,
    upwardScrollDeltaY: Float,
    isEmptyPages: Boolean
): Boolean {
    return hasPreviousChapter &&
        !alreadyTriggered &&
        !isEmptyPages &&
        !canScrollBackward &&
        upwardScrollDeltaY >= 60f
}

internal const val READER_CONTROLS_AUTO_HIDE_MS = 3_500L

internal fun shouldAutoHideReaderControls(
    areControlsVisible: Boolean,
    isSettingsOpen: Boolean,
    isDraggingScrollbar: Boolean,
    isAutoscrollActive: Boolean
): Boolean = areControlsVisible && !isSettingsOpen && !isDraggingScrollbar && !isAutoscrollActive

internal data class WebtoonScrollbarMetrics(
    val thumbSizeFraction: Float,
    val thumbOffsetFraction: Float
)

internal fun computeWebtoonScrollbarMetrics(
    firstVisibleIndex: Int,
    firstVisibleItemScrollOffset: Int,
    firstVisibleItemHeight: Int,
    visibleItemsCount: Int,
    totalItemsCount: Int
): WebtoonScrollbarMetrics {
    if (totalItemsCount <= 0 || visibleItemsCount <= 0 || totalItemsCount <= visibleItemsCount) {
        return WebtoonScrollbarMetrics(thumbSizeFraction = 1f, thumbOffsetFraction = 0f)
    }
    val itemFraction = if (firstVisibleItemHeight > 0) {
        (firstVisibleItemScrollOffset.toFloat() / firstVisibleItemHeight.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val thumbSize = (visibleItemsCount.toFloat() / totalItemsCount.toFloat()).coerceIn(0.08f, 1f)
    val scrollableItems = (totalItemsCount - visibleItemsCount).coerceAtLeast(1).toFloat()
    val progress = ((firstVisibleIndex + itemFraction) / scrollableItems).coerceIn(0f, 1f)
    val thumbOffset = progress * (1f - thumbSize)
    return WebtoonScrollbarMetrics(
        thumbSizeFraction = thumbSize,
        thumbOffsetFraction = thumbOffset
    )
}

/**
 * Maps a normalized scrollbar drag/tap fraction [0f..1f] to a LazyColumn target index
 * using the same scrollable-range basis as [computeWebtoonScrollbarMetrics].
 */
internal fun computeWebtoonScrollTargetIndex(
    trackFraction: Float,
    visibleItemsCount: Int,
    totalItemsCount: Int
): Int {
    if (totalItemsCount <= 0) return 0
    val maxFirstIndex = (totalItemsCount - visibleItemsCount.coerceAtLeast(1)).coerceAtLeast(0)
    return (trackFraction.coerceIn(0f, 1f) * maxFirstIndex).roundToInt().coerceIn(0, maxFirstIndex)
}

@Composable
private fun WebtoonVerticalScrollbar(
    listState: LazyListState,
    isControlsVisible: Boolean,
    onDraggingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val metrics by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            computeWebtoonScrollbarMetrics(
                firstVisibleIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                firstVisibleItemHeight = visibleItems.firstOrNull()?.size ?: 0,
                visibleItemsCount = visibleItems.size,
                totalItemsCount = layoutInfo.totalItemsCount
            )
        }
    }

    if (metrics.thumbSizeFraction >= 0.99f) return

    var isDraggingBar by remember { mutableStateOf(false) }
    val isScrolling = listState.isScrollInProgress || isDraggingBar
    val alpha by animateFloatAsState(
        targetValue = if (isScrolling || isControlsVisible) 0.95f else 0.22f,
        animationSpec = tween(durationMillis = if (isScrolling || isControlsVisible) 150 else 280)
    )
    val tokens = LocalGlassTokens.current
    val thumbColor = if (isScrolling) {
        MaterialTheme.colorScheme.primary
    } else {
        tokens.subtextOnGlass.copy(alpha = 0.80f)
    }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .width(28.dp)
            .graphicsLayer { this.alpha = alpha }
    ) {
        val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val thumbHeightPx = (trackHeightPx * metrics.thumbSizeFraction).coerceAtLeast(with(density) { 36.dp.toPx() })
        val maxOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
        val normalizedProgress = if (1f - metrics.thumbSizeFraction > 0f) {
            (metrics.thumbOffsetFraction / (1f - metrics.thumbSizeFraction)).coerceIn(0f, 1f)
        } else {
            0f
        }
        val thumbOffsetPx = (maxOffsetPx * normalizedProgress).roundToInt()

        fun scrollToTrackY(yPx: Float) {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            if (total <= 0) return
            val fraction = ((yPx - thumbHeightPx / 2f) / maxOffsetPx).coerceIn(0f, 1f)
            val targetIdx = computeWebtoonScrollTargetIndex(
                trackFraction = fraction,
                visibleItemsCount = layoutInfo.visibleItemsInfo.size,
                totalItemsCount = total
            )
            scope.launch {
                listState.scrollToItem(targetIdx)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(trackHeightPx, maxOffsetPx) {
                    detectTapGestures(
                        onTap = { offset -> scrollToTrackY(offset.y) }
                    )
                }
                .pointerInput(trackHeightPx, maxOffsetPx) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDraggingBar = true
                            onDraggingChanged(true)
                            scrollToTrackY(offset.y)
                        },
                        onDragEnd = {
                            isDraggingBar = false
                            onDraggingChanged(false)
                        },
                        onDragCancel = {
                            isDraggingBar = false
                            onDraggingChanged(false)
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            scrollToTrackY(change.position.y)
                        }
                    )
                },
            contentAlignment = Alignment.TopEnd
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .clip(CapsuleShape)
                    .background(tokens.borderMid)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, thumbOffsetPx) }
                        .height(with(density) { thumbHeightPx.toDp() })
                        .clip(CapsuleShape)
                        .background(thumbColor)
                )
            }
        }
    }
}

@Preview
@Composable
fun WebtoonReaderScreenPreview() {
    PanelTheme {
        val fakeSettings = FakeSettingsRepository()
        WebtoonReaderScreenContent(
            chapterTitle = "Episode 42",
            pages = emptyList(),
            settingsRepository = fakeSettings,
            readerPrefsRepository = FakeReaderPrefsRepository(fakeSettings),
            onBack = {}
        )
    }
}
