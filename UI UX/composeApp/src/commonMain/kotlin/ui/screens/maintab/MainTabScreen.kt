package ui.screens.maintab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.platform.BuildEnvironment
import core.platform.PlatformBackHandler
import core.platform.currentTimeMillis
import core.util.runSuspendCatching
import data.library.CategoryRepository
import data.mock.PanelRepository
import data.profile.ProfileRepository
import data.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import ui.components.BottomNavScrollBehavior
import ui.components.PanelBottomNavBar
import ui.components.PanelTab
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.motion.rememberBottomNavScrollSpring
import ui.theme.LocalGlassTokens
import ui.theme.LocalReduceMotion
import ui.screens.browse.BrowseScreenContent
import ui.screens.browse.SourceDetailScreen
import ui.screens.details.TitleDetailsScreen
import ui.screens.extensions.ExtensionsScreen
import ui.screens.glasslab.GlassLabScreen
import ui.screens.library.LibraryScreenContent
import ui.screens.more.MoreScreenContent
import ui.screens.novelreader.NovelReaderScreen
import ui.screens.profile.ProfileScreen
import ui.screens.settings.AboutSettingsScreen
import ui.screens.settings.AppearanceSettingsScreen
import ui.screens.settings.BackupSettingsScreen
import ui.screens.settings.DownloadsSettingsScreen
import ui.screens.settings.LibrarySettingsScreen
import ui.screens.settings.GlobalReaderSettingsScreen
import ui.screens.settings.SourcesSettingsScreen
import ui.screens.settings.StorageSettingsScreen
import ui.screens.updates.UpdatesScreenContent
import ui.screens.webtoonreader.WebtoonReaderScreen
import ui.theme.GlassBorderStrong
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.ThemeMode

internal const val DOUBLE_TAP_TAB_WINDOW_MS = 450L

internal fun isDoubleTapTab(
    previousTab: PanelTab?,
    newTab: PanelTab,
    previousTapMs: Long,
    nowMs: Long,
    windowMs: Long = DOUBLE_TAP_TAB_WINDOW_MS
): Boolean = previousTab == newTab && previousTapMs > 0L && (nowMs - previousTapMs) in 0..windowMs

internal suspend fun triggerLaunchUpdateIfEnabled(
    settingsRepository: SettingsRepository,
    repository: PanelRepository
): Boolean {
    if (!settingsRepository.updateOnAppLaunch.value) return false
    return try {
        repository.refreshLibraryUpdates()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        false
    }
}

class MainTabScreen(
    private val initialTab: PanelTab = PanelTab.LIBRARY
) : Screen {

    @Composable
    override fun Content() {
        var currentTabName by rememberSaveable { mutableStateOf(initialTab.name) }
        var browseSearchFocusTrigger by rememberSaveable { mutableStateOf(0) }
        val currentTab = PanelTab.entries.firstOrNull { it.name == currentTabName } ?: PanelTab.LIBRARY
        val navigator = LocalNavigator.currentOrThrow
        val coroutineScope = rememberCoroutineScope()

        val repository: PanelRepository = koinInject()
        val categoryRepository: CategoryRepository = koinInject()
        val profileRepository: ProfileRepository = koinInject()
        val settingsRepository: SettingsRepository = koinInject()

        val glassState = rememberPanelGlassState()
        val tabStateHolder = rememberSaveableStateHolder()
        val updatesSnackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
        var isModalSheetOpen by rememberSaveable { mutableStateOf(false) }
        var incognitoSplashState by remember { mutableStateOf<Boolean?>(null) }
        var incognitoSplashTrigger by remember { mutableStateOf(0) }

        val scrollBehavior = BottomNavScrollBehavior.MINIMIZE
        var isNavMinimized by rememberSaveable { mutableStateOf(false) }
        var isNavHidden by rememberSaveable { mutableStateOf(false) }
        val reduceMotion = LocalReduceMotion.current
        val density = LocalDensity.current
        val hideThresholdPx = with(density) { 6.dp.toPx() }
        val expandThresholdPx = with(density) { 2.dp.toPx() }
        val scrollAccumRef = remember { floatArrayOf(0f) }

        val navScrollConnection = remember(scrollBehavior, hideThresholdPx, expandThresholdPx) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    // Use consumed.y (not available.y) so iOS rubber-band overscroll cannot flicker the bar
                    val dy = consumed.y
                    if (scrollBehavior == BottomNavScrollBehavior.NONE || dy == 0f) return Offset.Zero

                    if (dy < 0f) {
                        // Scrolling down content
                        scrollAccumRef[0] = (scrollAccumRef[0] - dy).coerceAtLeast(0f)
                        if (scrollAccumRef[0] >= hideThresholdPx) {
                            when (scrollBehavior) {
                                BottomNavScrollBehavior.MINIMIZE -> isNavMinimized = true
                                BottomNavScrollBehavior.HIDE -> isNavHidden = true
                                BottomNavScrollBehavior.NONE -> Unit
                            }
                        }
                    } else if (dy > expandThresholdPx) {
                        // Scrolling up content
                        scrollAccumRef[0] = 0f
                        isNavMinimized = false
                        isNavHidden = false
                    }
                    return Offset.Zero
                }
            }
        }

        val safePush: (Screen) -> Unit = { target ->
            if (navigator.lastItem is MainTabScreen) {
                navigator.push(target)
            }
        }

        val tabCoroutineScope = rememberCoroutineScope()
        var lastTabTapped by remember { mutableStateOf<PanelTab?>(null) }
        var lastTabTapAtMs by remember { mutableStateOf(0L) }
        val handleTabSelected: (PanelTab) -> Unit = { tab ->
            val now = currentTimeMillis()
            val shouldResumeFromDoubleTap = tab == PanelTab.UPDATES &&
                isDoubleTapTab(
                    previousTab = lastTabTapped,
                    newTab = tab,
                    previousTapMs = lastTabTapAtMs,
                    nowMs = now
                )
            lastTabTapped = tab
            lastTabTapAtMs = now
            // Tapping while minimized expands the bar and switches tabs in one simultaneous move
            if (isNavMinimized || isNavHidden) {
                isNavMinimized = false
                isNavHidden = false
                scrollAccumRef[0] = 0f
            }
            currentTabName = tab.name
            if (shouldResumeFromDoubleTap) {
                tabCoroutineScope.launch {
                    val resumePair = runSuspendCatching {
                        repository.getContinueReading().first()
                            ?: repository.getRecentlyReadManga(limit = 1L).first().firstOrNull()?.let { it.manga to it.chapter }
                    }.getOrNull()
                    if (resumePair != null) {
                        val (manga, chapter) = resumePair
                        val srcId = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                        if (manga.isNovel) {
                            safePush(NovelReaderScreen(chapter.url, "Chapter ${chapter.chapterNumber}", chapter.name, manga.url, srcId))
                        } else {
                            safePush(WebtoonReaderScreen(manga.url, chapter.url, chapter.name, srcId))
                        }
                    }
                }
            }
        }

        PlatformBackHandler(enabled = currentTab != PanelTab.LIBRARY && !isModalSheetOpen) {
            currentTabName = PanelTab.LIBRARY.name
        }

        LaunchedEffect(currentTab) {
            isModalSheetOpen = false
        }

        LaunchedEffect(Unit) {
            triggerLaunchUpdateIfEnabled(settingsRepository, repository)
        }

        LaunchedEffect(incognitoSplashTrigger) {
            if (incognitoSplashTrigger > 0) {
                delay(1500)
                incognitoSplashState = null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(navScrollConnection)
        ) {
            // Smooth seamless tab content switching with preserved per-tab scroll state.
            // Ambient background sits inside glassSource so the dock samples a consistent base even on empty areas.
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(140),
                label = "MainTabCrossfade",
                modifier = Modifier
                    .fillMaxSize()
                    .glassSource(glassState)
                    .background(MaterialTheme.colorScheme.background)
            ) { tab ->
                tabStateHolder.SaveableStateProvider(tab.name) {
                when (tab) {
                    PanelTab.LIBRARY -> {
                        LibraryScreenContent(
                            repository = repository,
                            categoryRepository = categoryRepository,
                            settingsRepository = settingsRepository,
                            downloadManager = koinInject(),
                            profileRepository = koinInject(),
                            sharedGlassState = glassState,
                            onOpenManga = { manga ->
                                safePush(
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
                                    safePush(NovelReaderScreen(chapter.url, "Chapter ${chapter.chapterNumber}", chapter.name, manga.url, sid))
                                } else {
                                    safePush(WebtoonReaderScreen(manga.url, chapter.url, chapter.name, sid))
                                }
                            },
                            onTabSelected = { currentTabName = it.name },
                            onOpenProfile = { safePush(ProfileScreen()) },
                            onGlobalSearch = {
                                browseSearchFocusTrigger++
                                currentTabName = PanelTab.BROWSE.name
                            },
                            showBottomBar = false,
                            onModalSheetVisibilityChanged = { isModalSheetOpen = it }
                        )
                    }
                    PanelTab.UPDATES -> {
                        val updateGroups by repository.getUpdates().collectAsState(initial = emptyList())
                        val historyGroups by repository.getHistory().collectAsState(initial = emptyList())
                        val updateErrors by repository.getUpdateErrors().collectAsState(initial = emptyList())
                        val upcomingReleases by repository.getUpcomingReleases().collectAsState(initial = emptyList())
                        val updatesDownloadManager: core.download.DownloadManager = koinInject()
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
                                            updatesSnackbarHostState.showSnackbar(msg)
                                        } catch (e: kotlinx.coroutines.CancellationException) {
                                            throw e
                                        } catch (_: Throwable) {
                                            updatesSnackbarHostState.showSnackbar("Failed to refresh updates")
                                        } finally {
                                            isRefreshingUpdates = false
                                        }
                                    }
                                }
                            },
                            onRetryUpdateError = { manga ->
                                coroutineScope.launch {
                                    try {
                                        val found = repository.refreshFilteredLibraryUpdates(setOf(manga.url))
                                        val msg = if (found > 0) "Found $found new for ${manga.title}" else "Retried ${manga.title}"
                                        updatesSnackbarHostState.showSnackbar(msg)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Throwable) {
                                        updatesSnackbarHostState.showSnackbar("Retry failed for ${manga.title}")
                                    }
                                }
                            },
                            onClearUpdateErrors = {
                                coroutineScope.launch { repository.clearUpdateErrors() }
                            },
                            onClearUpdates = {
                                coroutineScope.launch {
                                    try {
                                        repository.clearLibraryUpdates()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Throwable) {
                                        updatesSnackbarHostState.showSnackbar("Failed to clear updates")
                                    }
                                }
                            },
                            onDownloadUpdate = { manga, chapter ->
                                updatesDownloadManager.enqueue(manga, listOf(chapter))
                                coroutineScope.launch {
                                    updatesSnackbarHostState.showSnackbar("Queued ${chapter.name}")
                                }
                            },
                            onDownloadChapters = { manga, chapters ->
                                updatesDownloadManager.enqueue(manga, chapters)
                                coroutineScope.launch {
                                    updatesSnackbarHostState.showSnackbar("Queued ${chapters.size} chapters")
                                }
                            },
                            onOpenManga = { manga ->
                                safePush(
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
                                    safePush(NovelReaderScreen(chapter.url, "Chapter ${chapter.chapterNumber}", chapter.name, manga.url, sid))
                                } else {
                                    safePush(WebtoonReaderScreen(manga.url, chapter.url, chapter.name, sid))
                                }
                            },
                            onDeleteHistoryItem = { historyId ->
                                coroutineScope.launch {
                                    try {
                                        repository.deleteHistoryItem(historyId)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Throwable) {
                                        updatesSnackbarHostState.showSnackbar("Failed to remove history item")
                                    }
                                }
                            },
                            onClearAllHistory = {
                                coroutineScope.launch {
                                    try {
                                        repository.clearAllHistory()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Throwable) {
                                        updatesSnackbarHostState.showSnackbar("Failed to clear history")
                                    }
                                }
                            },
                            onTabSelected = { currentTabName = it.name },
                            showBottomBar = false,
                            sharedGlassState = glassState,
                            snackbarHostState = updatesSnackbarHostState
                        )
                    }
                    PanelTab.BROWSE -> {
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
                            focusSearchTrigger = browseSearchFocusTrigger,
                            sharedGlassState = glassState,
                            onOpenSource = { source -> safePush(SourceDetailScreen(source.id, source.name)) },
                            onSeeAllSources = { safePush(ExtensionsScreen()) },
                            onOpenManga = { manga ->
                                safePush(
                                    TitleDetailsScreen(
                                        mangaUrl = manga.url,
                                        initialTitle = manga.title,
                                        initialThumbnailUrl = manga.thumbnailUrl,
                                        sourceId = if (manga.sourceId != 0L) manga.sourceId.toString() else null
                                    )
                                )
                            },
                            onTabSelected = { currentTabName = it.name },
                            showBottomBar = false,
                            onModalSheetVisibilityChanged = { isModalSheetOpen = it }
                        )
                    }
                    PanelTab.MORE -> {
                        val profile by profileRepository.profile.collectAsState()
                        val themeMode by settingsRepository.themeMode.collectAsState()
                        val cacheSize by settingsRepository.cacheSize.collectAsState()
                        val isIncognito by settingsRepository.incognitoMode.collectAsState()

                        MoreScreenContent(
                            profile = profile,
                            themeModeName = themeMode.displayLabel,
                            cacheSize = cacheSize,
                            isIncognito = isIncognito,
                            onToggleIncognito = { enabled ->
                                settingsRepository.setIncognitoMode(enabled)
                                incognitoSplashState = enabled
                                incognitoSplashTrigger++
                            },
                            onOpenProfile = { safePush(ProfileScreen()) },
                            onNavigateAppearance = { safePush(AppearanceSettingsScreen()) },
                            onNavigateReader = { safePush(GlobalReaderSettingsScreen()) },
                            onNavigateLibrary = { safePush(LibrarySettingsScreen()) },
                            onNavigateDownloads = { safePush(DownloadsSettingsScreen()) },
                            onNavigateSources = { safePush(SourcesSettingsScreen()) },
                            onNavigateBackup = { safePush(BackupSettingsScreen()) },
                            onNavigateStorage = { safePush(StorageSettingsScreen()) },
                            onNavigateAbout = { safePush(AboutSettingsScreen()) },
                            onNavigateGlassLab = {
                                if (BuildEnvironment.isDebug) {
                                    safePush(GlassLabScreen())
                                }
                            },
                            onNavigateDebugTools = {
                                if (BuildEnvironment.isDebug) {
                                    safePush(ui.screens.debug.DebugToolsScreen())
                                }
                            },
                            onTabSelected = { currentTabName = it.name },
                            showBottomBar = false,
                            sharedGlassState = glassState
                        )
                    }
                }
                }
            }

            // Single, persistent bottom nav bar dock across all tabs (auto-hides when modal sheets/filter sheets are open)
            val hideScrollSpec = rememberBottomNavScrollSpring<Float>(visibilityThreshold = 0.002f)
            val hideProgress by animateFloatAsState(
                targetValue = if (scrollBehavior == BottomNavScrollBehavior.HIDE && isNavHidden) 1f else 0f,
                animationSpec = if (reduceMotion) snap() else hideScrollSpec,
                label = "bottomNavHideProgress"
            )
            val hideOffsetPx = with(density) { 104.dp.toPx() }

            AnimatedVisibility(
                visible = !isModalSheetOpen,
                enter = slideInVertically(initialOffsetY = { it * 2 }) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it * 2 }) + fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        if (reduceMotion) {
                            translationY = 0f
                            alpha = 1f - hideProgress
                        } else {
                            translationY = hideProgress * hideOffsetPx
                            alpha = 1f
                        }
                    }
            ) {
                PanelBottomNavBar(
                    selectedTab = currentTab,
                    onTabSelected = handleTabSelected,
                    glassState = glassState,
                    isMinimized = scrollBehavior == BottomNavScrollBehavior.MINIMIZE && isNavMinimized,
                    useAnimateUiMotion = true,
                    onAccessoryClick = {
                        // Leaves the bar minimized on accessory tap (matching Animate UI)
                        browseSearchFocusTrigger++
                        currentTabName = PanelTab.BROWSE.name
                    },
                    accessoryContentDescription = "Search",
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            // Centered Incognito Mode splash overlay
            AnimatedVisibility(
                visible = incognitoSplashState != null,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.86f, animationSpec = tween(220)),
                exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.92f, animationSpec = tween(220)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                val enabled = incognitoSplashState == true
                val accent = if (enabled) MaterialTheme.colorScheme.primary else TextSecondary
                val tokens = LocalGlassTokens.current
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(horizontal = 32.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.sheetTint)
                        .border(1.dp, GlassBorderStrong, RoundedCornerShape(22.dp))
                        .padding(horizontal = 28.dp, vertical = 22.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (enabled) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (enabled) "Incognito Mode On" else "Incognito Mode Off",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (enabled) "Reading history & progress paused" else "Reading history tracking resumed",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
