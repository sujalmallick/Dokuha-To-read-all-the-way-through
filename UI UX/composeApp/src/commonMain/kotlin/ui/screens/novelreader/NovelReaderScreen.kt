package ui.screens.novelreader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import core.logging.AppCoroutineExceptionHandler
import core.logging.launchSafe
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import core.platform.PlatformTts
import core.platform.TtsListener
import core.platform.rememberPlatformTts
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.download.DownloadManager
import core.platform.NetworkConnectivityProvider
import core.reader.ChapterPrefetchCoordinator
import core.source.NovelContent
import data.mock.PanelRepository
import data.settings.FakeReaderPrefsRepository
import data.settings.FakeSettingsRepository
import data.settings.NovelFont
import data.settings.NovelReaderTheme
import data.settings.ReaderPrefsRepository
import data.settings.ReaderSettingsScope
import data.settings.SettingsRepository
import data.settings.canonicalTitleKey
import data.settings.observeResolvedNovelSettings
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
import ui.components.glass.GlassIconButton
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassSurfaceContext
import ui.glass.GlassVariant
import ui.theme.LocalGlassTokens
import ui.glass.glassDimming
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.glassSurface
import ui.glass.nonGlassPress
import ui.glass.rememberPanelGlassState
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.PanelTheme
import ui.theme.TextPrimary
import ui.theme.TextSecondary

private val novelPersistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + AppCoroutineExceptionHandler)

data class NovelThemeColors(
    val dotColor: Color,
    val backgroundColor: Color,
    val textColor: Color
)

internal fun isNovelChapterFinished(
    paragraphCount: Int,
    lastVisibleItemIndex: Int,
    canScrollForward: Boolean
): Boolean {
    if (paragraphCount <= 0) return false
    return lastVisibleItemIndex >= paragraphCount || !canScrollForward
}

fun NovelReaderTheme.toColors(): NovelThemeColors {
    return when (this) {
        NovelReaderTheme.DARK -> NovelThemeColors(
            dotColor = Color(0xFF141926),
            backgroundColor = Color(0xFF090D15),
            textColor = Color(0xFFE2E8F0)
        )
        NovelReaderTheme.SEPIA -> NovelThemeColors(
            dotColor = Color(0xFF382A20),
            backgroundColor = Color(0xFF261D17),
            textColor = Color(0xFFDECBB6)
        )
        NovelReaderTheme.LIGHT -> NovelThemeColors(
            dotColor = Color(0xFFE8DCB8),
            backgroundColor = Color(0xFFF7F1DF),
            textColor = Color(0xFF241C16)
        )
        NovelReaderTheme.OLED -> NovelThemeColors(
            dotColor = Color(0xFF000000),
            backgroundColor = Color(0xFF000000),
            textColor = Color(0xFFD4D4D8)
        )
    }
}

fun NovelFont.toFontFamily(): FontFamily {
    return when (this) {
        NovelFont.SYSTEM -> FontFamily.Default
        NovelFont.SERIF -> FontFamily.Serif
        NovelFont.SANS_SERIF -> FontFamily.SansSerif
        NovelFont.MONOSPACE -> FontFamily.Monospace
    }
}

data class NovelReaderScreen(
    val chapterUrl: String = "manga/the-wind-rises/ch-12",
    val chapterNumber: String = "Chapter 12",
    val chapterTitle: String = "The Wind Rises",
    val mangaUrl: String? = null,
    val sourceId: String? = null
) : Screen {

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
        val preloadOnlyOnWifi by settingsRepository.preloadOnlyOnWifi.collectAsState()
        val volumeKeyState = ui.volume.LocalVolumeKeyState.current

        androidx.compose.runtime.DisposableEffect(volumeKeyState) {
            volumeKeyState.isReaderActive.value = true
            onDispose { volumeKeyState.isReaderActive.value = false }
        }

        var currentChapterUrl by rememberSaveable(chapterUrl) { mutableStateOf(chapterUrl) }
        var currentChapterNumber by rememberSaveable(chapterNumber) { mutableStateOf(chapterNumber) }
        var currentChapterTitle by rememberSaveable(chapterTitle) { mutableStateOf(chapterTitle) }
        var refreshTrigger by remember { mutableStateOf(0) }

        val targetMangaUrl = remember(mangaUrl, currentChapterUrl) {
            mangaUrl ?: if (currentChapterUrl.contains("/")) currentChapterUrl.substringBeforeLast("/") else ""
        }
        val mangaDetails by remember(targetMangaUrl, sourceId) {
            repository.getMangaDetails(targetMangaUrl, sourceId)
        }.collectAsState(initial = null)
        val resolvedTitleKey = remember(mangaDetails?.title, targetMangaUrl) {
            canonicalTitleKey(mangaDetails?.title ?: targetMangaUrl, isNovel = true)
        }
        val chapters by remember(targetMangaUrl, sourceId) {
            repository.getChapters(targetMangaUrl, sourceId)
        }.collectAsState(initial = emptyList())
        var isLoading by remember(currentChapterUrl, refreshTrigger) { mutableStateOf(true) }
        var loadingTimedOut by remember(currentChapterUrl, refreshTrigger) { mutableStateOf(false) }
        val novelContent by remember(currentChapterUrl, sourceId, refreshTrigger) {
            kotlinx.coroutines.flow.flow {
                try {
                    repository.getNovelContent(currentChapterUrl, sourceId).collect { content ->
                        isLoading = false
                        emit(content)
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    isLoading = false
                    emit(null)
                }
            }
        }.collectAsState(initial = null)

        var prefetchedNovelContent by remember(currentChapterUrl) { mutableStateOf<NovelContent?>(null) }
        LaunchedEffect(currentChapterUrl, prefetchCoordinator) {
            val cached = prefetchCoordinator.getCachedNovelContent(currentChapterUrl)
            if (cached != null) {
                prefetchedNovelContent = cached
                isLoading = false
            }
        }
        val effectiveNovelContent = novelContent ?: prefetchedNovelContent

        LaunchedEffect(currentChapterUrl, novelContent, prefetchCoordinator) {
            val loaded = novelContent
            if (loaded != null) {
                prefetchCoordinator.cacheNovelContent(currentChapterUrl, loaded)
            }
        }

        LaunchedEffect(currentChapterUrl, refreshTrigger, effectiveNovelContent) {
            if (effectiveNovelContent == null && isLoading) {
                kotlinx.coroutines.delay(10_000L)
                if (effectiveNovelContent == null) {
                    isLoading = false
                    loadingTimedOut = true
                }
            }
        }

        val currentChapterIndex = chapters.indexOfFirst { it.url == currentChapterUrl || it.name == currentChapterTitle }
        val hasPrevious = if (chapters.isNotEmpty() && currentChapterIndex >= 0) {
            currentChapterIndex < chapters.lastIndex
        } else false
        val hasNext = if (chapters.isNotEmpty() && currentChapterIndex >= 0) {
            currentChapterIndex > 0
        } else false

        val nextChapterUrl = if (chapters.isNotEmpty() && currentChapterIndex > 0) {
            chapters[currentChapterIndex - 1].url
        } else null
        LaunchedEffect(currentChapterUrl, nextChapterUrl, preloadOnlyOnWifi, sourceId) {
            val targetNext = nextChapterUrl ?: return@LaunchedEffect
            prefetchCoordinator.prefetchNovelChapter(
                chapterUrl = targetNext,
                preloadOnlyOnWifi = preloadOnlyOnWifi,
                isUnmeteredWifi = networkProvider.isUnmeteredWifi(),
                isChapterDownloaded = downloadManager.isChapterDownloaded(targetMangaUrl, targetNext)
            ) {
                repository.getNovelContent(targetNext, sourceId).firstOrNull()
            }
        }

        val coroutineScope = rememberCoroutineScope { AppCoroutineExceptionHandler }
        var savedParagraphForChapter by remember(currentChapterUrl) { mutableIntStateOf(0) }
        var savedParagraphLoaded by remember(currentChapterUrl) { mutableStateOf(false) }
        val currentChapter = chapters.getOrNull(currentChapterIndex)
        LaunchedEffect(currentChapterUrl) {
            savedParagraphForChapter = repository.getSavedChapterPage(currentChapterUrl)
            savedParagraphLoaded = true
        }
        LaunchedEffect(currentChapterUrl, currentChapter?.url) {
            repository.recordHistory(currentChapterUrl)
        }
        val repoBookmarked by remember(repository, currentChapterUrl) {
            repository.isChapterBookmarked(currentChapterUrl)
        }.collectAsState(initial = false)
        var isCurrentBookmarked by remember(currentChapterUrl, currentChapter?.isBookmarked, repoBookmarked) {
            mutableStateOf(repoBookmarked || currentChapter?.isBookmarked == true)
        }

        NovelReaderScreenContent(
            chapterUrl = currentChapterUrl,
            chapterNumber = currentChapterNumber,
            chapterTitle = currentChapterTitle,
            novelContent = effectiveNovelContent,
            settingsRepository = settingsRepository,
            titleKey = resolvedTitleKey,
            readerPrefsRepository = readerPrefsRepository,
            isBookmarked = isCurrentBookmarked,
            onToggleBookmark = {
                val next = !isCurrentBookmarked
                isCurrentBookmarked = next
                coroutineScope.launchSafe(
                    tag = "NovelReaderScreen",
                    onError = { isCurrentBookmarked = !next }
                ) {
                    repository.setChapterBookmark(currentChapterUrl, next)
                }
            },
            onBack = { navigator.pop() },
            onPreviousChapter = {
                if (chapters.isNotEmpty() && currentChapterIndex in 0 until chapters.lastIndex) {
                    val prevChapter = chapters[currentChapterIndex + 1]
                    currentChapterUrl = prevChapter.url
                    currentChapterNumber = if (prevChapter.chapterNumber > 0) "Chapter ${prevChapter.chapterNumber}" else prevChapter.name
                    currentChapterTitle = prevChapter.name
                }
            },
            onNextChapter = {
                if (chapters.isNotEmpty() && currentChapterIndex > 0) {
                    val finishingUrl = currentChapterUrl
                    val finishingParagraph = effectiveNovelContent?.plainText
                        ?.split("\n\n", "\n")
                        ?.count { it.isNotBlank() }
                        ?.coerceAtLeast(1)
                        ?: 1
                    val markFinished = settingsRepository.autoMarkReadOnFinish.value
                    novelPersistenceScope.launch {
                        withContext(NonCancellable) {
                            repository.updateChapterProgress(finishingUrl, finishingParagraph, markFinished)
                        }
                    }
                    val nextChapter = chapters[currentChapterIndex - 1]
                    currentChapterUrl = nextChapter.url
                    currentChapterNumber = if (nextChapter.chapterNumber > 0) "Chapter ${nextChapter.chapterNumber}" else nextChapter.name
                    currentChapterTitle = nextChapter.name
                }
            },
            hasPreviousChapter = hasPrevious,
            hasNextChapter = hasNext,
            isLoading = isLoading && !loadingTimedOut && effectiveNovelContent == null,
            initialParagraphIndex = savedParagraphForChapter,
            initialPositionReady = savedParagraphLoaded,
            onProgressChange = { paragraphIndex, isCompleted ->
                val targetChapterUrl = currentChapterUrl
                novelPersistenceScope.launch {
                    withContext(NonCancellable) {
                        repository.updateChapterProgress(targetChapterUrl, paragraphIndex, isCompleted)
                    }
                }
            },
            onRetry = {
                loadingTimedOut = false
                isLoading = true
                refreshTrigger++
            }
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovelReaderScreenContent(
    chapterNumber: String,
    chapterTitle: String,
    novelContent: NovelContent?,
    onBack: () -> Unit,
    chapterUrl: String = "",
    settingsRepository: SettingsRepository,
    titleKey: String? = null,
    readerPrefsRepository: ReaderPrefsRepository,
    onPreviousChapter: () -> Unit = {},
    onNextChapter: () -> Unit = {},
    hasPreviousChapter: Boolean = true,
    hasNextChapter: Boolean = true,
    isLoading: Boolean = false,
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
    onProgressChange: (Int, Boolean) -> Unit = { _, _ -> },
    onRetry: (() -> Unit)? = null,
    initialParagraphIndex: Int = 0,
    initialPositionReady: Boolean = true,
    modifier: Modifier = Modifier
) {
    val glassState = rememberPanelGlassState()
    val repo = settingsRepository
    val prefsRepo = readerPrefsRepository
    val uiScope = rememberCoroutineScope { AppCoroutineExceptionHandler }
    val chapterKey = chapterUrl.ifBlank { chapterTitle }

    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }
    var settingsScope by rememberSaveable(titleKey) {
        mutableStateOf(ReaderSettingsScope.ALL_TITLES)
    }
    var hasInitializedScope by rememberSaveable(titleKey) { mutableStateOf(false) }

    LaunchedEffect(titleKey, prefsRepo) {
        if (!hasInitializedScope && titleKey != null) {
            val initialPrefs = prefsRepo.getPrefs(titleKey)
            if (initialPrefs?.hasNovelOverrides == true) {
                settingsScope = ReaderSettingsScope.THIS_TITLE
            }
            hasInitializedScope = true
        }
    }

    val resolvedNovel by remember(titleKey, repo, prefsRepo) {
        val overrideFlow = if (titleKey != null) prefsRepo.observePrefs(titleKey) else flowOf(null)
        observeResolvedNovelSettings(titleKey ?: "", repo, overrideFlow)
    }.collectAsState(initial = resolveReaderSettings(titleKey ?: "", repo, null))

    val isTitleScope = titleKey != null && settingsScope == ReaderSettingsScope.THIS_TITLE

    val selectedTheme = resolvedNovel.novelTheme
    val novelFont = resolvedNovel.novelFont
    val fontSize = resolvedNovel.novelFontSize
    val lineHeightMultiplier = resolvedNovel.novelLineHeight
    val autoMarkReadOnFinish by repo.autoMarkReadOnFinish.collectAsState()

    val themeColors = remember(selectedTheme) { selectedTheme.toColors() }
    val fontFamily = remember(novelFont) { novelFont.toFontFamily() }
    val lineHeight = (fontSize * lineHeightMultiplier).sp

    val tts = rememberPlatformTts()
    var isAudioPlayerVisible by remember(chapterKey) { mutableStateOf(false) }
    var isListening by remember(chapterKey) { mutableStateOf(false) }
    var currentSpeakingIndex by remember(chapterKey) { mutableIntStateOf(-1) }
    var ttsSpeed by remember { mutableFloatStateOf(1.0f) }
    val listState = rememberLazyListState()
    var savedScrollIndex by rememberSaveable(chapterKey) { mutableIntStateOf(0) }
    var savedScrollOffset by rememberSaveable(chapterKey) { mutableIntStateOf(0) }
    var restoredChapterScroll by remember(chapterKey) { mutableStateOf(false) }

    val volumeKeyNavEnabled = resolvedNovel.volumeKeyNavigation
    val volumeKeyState = ui.volume.LocalVolumeKeyState.current
    val volumeUpCount = volumeKeyState.upPresses.value
    val volumeDownCount = volumeKeyState.downPresses.value
    var lastHandledVolumeUp by remember { mutableIntStateOf(volumeUpCount) }
    var lastHandledVolumeDown by remember { mutableIntStateOf(volumeDownCount) }

    LaunchedEffect(volumeUpCount, volumeKeyNavEnabled) {
        if (volumeUpCount > lastHandledVolumeUp) {
            lastHandledVolumeUp = volumeUpCount
            if (volumeKeyNavEnabled) {
                val step = (listState.layoutInfo.viewportSize.height * 0.75f).coerceAtLeast(300f)
                listState.animateScrollBy(-step)
            }
        }
    }

    LaunchedEffect(volumeDownCount, volumeKeyNavEnabled) {
        if (volumeDownCount > lastHandledVolumeDown) {
            lastHandledVolumeDown = volumeDownCount
            if (volumeKeyNavEnabled) {
                val step = (listState.layoutInfo.viewportSize.height * 0.75f).coerceAtLeast(300f)
                listState.animateScrollBy(step)
            }
        }
    }

    DisposableEffect(tts, chapterKey) {
        onDispose { tts.stop() }
    }

    LaunchedEffect(chapterKey) {
        tts.stop()
        isListening = false
        isAudioPlayerVisible = false
        currentSpeakingIndex = -1
        if (savedScrollIndex == 0 && savedScrollOffset == 0) {
            listState.scrollToItem(0)
        }
    }

    val parsedParagraphs: List<String> = remember(novelContent) {
        novelContent?.plainText
            ?.split("\n\n", "\n")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
    }

    LaunchedEffect(chapterKey, parsedParagraphs.size, initialPositionReady, initialParagraphIndex) {
        if (!restoredChapterScroll && initialPositionReady && parsedParagraphs.isNotEmpty()) {
            restoredChapterScroll = true
            val targetIdx = maxOf(savedScrollIndex, initialParagraphIndex).coerceIn(0, parsedParagraphs.size)
            if (targetIdx > 0) {
                savedScrollIndex = targetIdx
                listState.scrollToItem(targetIdx, savedScrollOffset.coerceAtLeast(0))
            }
        }
    }

    var latestProgressIndex by remember(chapterKey) { mutableIntStateOf(0) }
    var latestProgressCompleted by remember(chapterKey) { mutableStateOf(false) }

    LaunchedEffect(listState, chapterKey, restoredChapterScroll, parsedParagraphs.size) {
        if (restoredChapterScroll && parsedParagraphs.isNotEmpty()) {
            snapshotFlow {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                Triple(
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    isNovelChapterFinished(parsedParagraphs.size, lastVisible, listState.canScrollForward)
                )
            }.collect { (index, offset, finished) ->
                savedScrollIndex = index
                savedScrollOffset = offset
                latestProgressIndex = index
                latestProgressCompleted = latestProgressCompleted || finished
            }
        }
    }

    LaunchedEffect(
        chapterKey,
        restoredChapterScroll,
        latestProgressIndex,
        latestProgressCompleted,
        parsedParagraphs.isNotEmpty(),
        autoMarkReadOnFinish
    ) {
        if (restoredChapterScroll && parsedParagraphs.isNotEmpty()) {
            val finishedNow = autoMarkReadOnFinish && latestProgressCompleted
            if (!finishedNow) {
                delay(400L)
            }
            onProgressChange(latestProgressIndex, finishedNow)
        }
    }

    DisposableEffect(chapterKey) {
        onDispose {
            if (restoredChapterScroll && parsedParagraphs.isNotEmpty()) {
                onProgressChange(latestProgressIndex, autoMarkReadOnFinish && latestProgressCompleted)
            }
        }
    }

    // Auto-scroll to currently spoken paragraph
    LaunchedEffect(currentSpeakingIndex, isListening) {
        if (currentSpeakingIndex >= 0 && isListening) {
            val target = (currentSpeakingIndex + 1).coerceIn(0, parsedParagraphs.size)
            listState.animateScrollToItem(target)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.backgroundColor)
    ) {
        // LAYER 1: Main Scrollable Reader Content (Sampled by Glass Overlays)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .glassSource(glassState),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = 84.dp,
                bottom = 120.dp
            )
        ) {
            // Chapter Header Block
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Column {
                    Text(
                        text = chapterNumber,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = themeColors.textColor,
                        letterSpacing = (-0.5).sp,
                        fontFamily = fontFamily
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = chapterTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        color = themeColors.textColor.copy(alpha = 0.75f),
                        fontFamily = fontFamily
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
            }

            // Paragraphs: render from novelContent or real empty state
            if (parsedParagraphs.isNotEmpty()) {
                parsedParagraphs.forEachIndexed { index, para ->
                    item(key = "para_$index") {
                        val isCurrentSpeech = isListening && currentSpeakingIndex == index
                        val highlightShape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(highlightShape)
                                .background(
                                    if (isCurrentSpeech) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (isCurrentSpeech) Modifier.border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), highlightShape)
                                    else Modifier
                                )
                                .padding(horizontal = if (isCurrentSpeech) 10.dp else 0.dp, vertical = if (isCurrentSpeech) 6.dp else 0.dp)
                        ) {
                            if (index == 0) {
                                val firstChar = para.take(1)
                                val restOfPara = para.drop(1)
                                val styledFirstPara = androidx.compose.ui.text.buildAnnotatedString {
                                    pushStyle(
                                        androidx.compose.ui.text.SpanStyle(
                                            fontSize = (fontSize * 1.65f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrentSpeech) MaterialTheme.colorScheme.primary else themeColors.textColor
                                        )
                                    )
                                    append(firstChar)
                                    pop()
                                    pushStyle(
                                        androidx.compose.ui.text.SpanStyle(
                                            fontSize = fontSize.sp,
                                            color = themeColors.textColor.copy(alpha = if (isCurrentSpeech) 1.0f else 0.9f)
                                        )
                                    )
                                    append(restOfPara)
                                    pop()
                                }
                                Text(
                                    text = styledFirstPara,
                                    lineHeight = lineHeight,
                                    fontFamily = fontFamily,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = para,
                                    fontSize = fontSize.sp,
                                    lineHeight = lineHeight,
                                    color = themeColors.textColor.copy(alpha = if (isCurrentSpeech) 1.0f else 0.9f),
                                    fontFamily = fontFamily
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            } else if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Loading chapter...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.textColor.copy(alpha = 0.7f),
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No chapter content found",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.textColor,
                                fontFamily = fontFamily
                            )
                            Text(
                                text = "This chapter could not be loaded or is empty.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.textColor.copy(alpha = 0.6f),
                                fontFamily = fontFamily
                            )
                            if (onRetry != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(themeColors.textColor.copy(alpha = 0.08f))
                                        .border(1.dp, themeColors.textColor.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) { onRetry() }
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Retry",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = themeColors.textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reading Progress Metadata Row
            item {
                val wordCount = remember(parsedParagraphs) {
                    parsedParagraphs.sumOf { p -> p.split("\\s+".toRegex()).count { it.isNotBlank() } }
                }
                val readTimeMinutes = (wordCount / 225).coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (parsedParagraphs.isNotEmpty()) "~$readTimeMinutes min read" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = themeColors.textColor.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = chapterNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = themeColors.textColor.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // End-of-Chapter Transition Card
            item {
                NovelEndOfChapterCard(
                    currentChapterNumber = chapterNumber,
                    hasNextChapter = hasNextChapter,
                    onNextChapter = onNextChapter,
                    glassState = glassState,
                    textColor = themeColors.textColor
                )
            }
        }

        // LAYER 2: Minimal Floating Pill Top Bar (Aidoku iOS 26 style)
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color(0xFFF8FAFC),
                style = GlassStyle.READER_HIGH_CONTRAST,
                context = GlassSurfaceContext.READER_OVERLAY,
                onClick = onBack
            )

            Text(
                text = chapterTitle,
                color = themeColors.textColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                    PanelCircleIconButton(
                        icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark chapter",
                        size = 48.dp,
                        iconSize = 19.dp,
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else Color(0xFFF8FAFC),
                        glassState = null,
                        backgroundColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        onClick = onToggleBookmark
                    )
                    PanelCircleIconButton(
                        icon = Icons.Default.MoreVert,
                        contentDescription = "Novel settings",
                        size = 48.dp,
                        iconSize = 20.dp,
                        tint = Color(0xFFF8FAFC),
                        glassState = null,
                        backgroundColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        onClick = { isSettingsOpen = true }
                    )
                }
            }
        }

        // LAYER 3: Floating Bottom Control Bar (BALANCED High-Contrast Reader Glass)
        val tokens = LocalGlassTokens.current
        // Bottom floating bars stacked in a Column so TTS audio bar never overlaps the control bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating Audio Player Glass Bar for TTS
            AnimatedVisibility(
                visible = isAudioPlayerVisible,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it }
            ) {
                NovelAudioPlayerBar(
                    currentParagraph = (currentSpeakingIndex + 1).coerceAtLeast(1),
                    totalParagraphs = parsedParagraphs.size,
                    speed = ttsSpeed,
                    isPlaying = isListening,
                    onTogglePlay = {
                        if (isListening) {
                            isListening = false
                            tts.pause()
                        } else {
                            isListening = true
                            tts.resume()
                        }
                    },
                    onPreviousParagraph = {
                        if (currentSpeakingIndex > 0) {
                            currentSpeakingIndex--
                            isListening = true
                            tts.speak(parsedParagraphs, currentSpeakingIndex, object : TtsListener {
                                override fun onParagraphStart(index: Int) { currentSpeakingIndex = index }
                                override fun onComplete() {
                                    isListening = false
                                    isAudioPlayerVisible = false
                                    currentSpeakingIndex = -1
                                }
                                override fun onError(message: String) { isListening = false }
                            })
                        }
                    },
                    onNextParagraph = {
                        if (currentSpeakingIndex < parsedParagraphs.lastIndex) {
                            currentSpeakingIndex++
                            isListening = true
                            tts.speak(parsedParagraphs, currentSpeakingIndex, object : TtsListener {
                                override fun onParagraphStart(index: Int) { currentSpeakingIndex = index }
                                override fun onComplete() {
                                    isListening = false
                                    isAudioPlayerVisible = false
                                    currentSpeakingIndex = -1
                                }
                                override fun onError(message: String) { isListening = false }
                            })
                        }
                    },
                    onCycleSpeed = {
                        ttsSpeed = when {
                            ttsSpeed <= 0.9f -> 1.0f
                            ttsSpeed <= 1.1f -> 1.25f
                            ttsSpeed <= 1.35f -> 1.5f
                            ttsSpeed <= 1.7f -> 2.0f
                            else -> 0.8f
                        }
                        tts.setSpeed(ttsSpeed)
                    },
                    onClose = {
                        isListening = false
                        isAudioPlayerVisible = false
                        tts.stop()
                        currentSpeakingIndex = -1
                    }
                )
            }

            // Bottom Floating Glass Control Bar
            val barContent = Color(0xFFF8FAFC)
            val prevBtn: @Composable () -> Unit = {
                PanelCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.NavigateBefore,
                    contentDescription = "Previous chapter",
                    size = 48.dp,
                    iconSize = 20.dp,
                    tint = if (hasPreviousChapter) barContent else barContent.copy(alpha = 0.35f),
                    glassState = null,
                    backgroundColor = Color.White.copy(alpha = 0.08f),
                    borderColor = Color.White.copy(alpha = 0.14f),
                    onClick = { if (hasPreviousChapter) onPreviousChapter() }
                )
            }
            val aaBtn: @Composable () -> Unit = {
                val aaInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CapsuleShape)
                        .nonGlassPress(aaInteraction)
                        .clickable(
                            interactionSource = aaInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                val nextSize = when {
                                    fontSize < 15f -> 16f
                                    fontSize < 17f -> 18f
                                    fontSize < 19f -> 20f
                                    fontSize < 21f -> 22f
                                    else -> 14f
                                }
                                if (isTitleScope) {
                                    uiScope.launchSafe(tag = "NovelReaderScreen", onError = {}) {
                                        prefsRepo.updatePrefs(titleKey) { it.copy(novelFontSize = nextSize) }
                                    }
                                } else {
                                    repo.setNovelFontSize(nextSize)
                                }
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = barContent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            val themeDotsRow: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NovelReaderTheme.entries.forEach { theme ->
                        val colors = theme.toColors()
                        val isSelected = theme == selectedTheme
                        val dotInteraction = remember { MutableInteractionSource() }
                        val primaryAccent = MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .nonGlassPress(dotInteraction)
                                .clickable(
                                    interactionSource = dotInteraction,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        if (isTitleScope) {
                                            uiScope.launchSafe(tag = "NovelReaderScreen", onError = {}) {
                                                prefsRepo.updatePrefs(titleKey) { it.copy(novelTheme = theme) }
                                            }
                                        } else {
                                            repo.setNovelTheme(theme)
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(colors.dotColor)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) primaryAccent else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
            val listenBtn: @Composable () -> Unit = {
                val ttsInteraction = remember { MutableInteractionSource() }
                val primaryAccent = MaterialTheme.colorScheme.primary
                Row(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CapsuleShape)
                        .background(if (isListening) primaryAccent.copy(alpha = 0.20f) else Color.Transparent)
                        .border(
                            width = if (isListening) 1.dp else 0.dp,
                            color = if (isListening) primaryAccent.copy(alpha = 0.40f) else Color.Transparent,
                            shape = CapsuleShape
                        )
                        .nonGlassPress(ttsInteraction)
                        .clickable(
                            interactionSource = ttsInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                if (isListening) {
                                    isListening = false
                                    tts.pause()
                                } else if (isAudioPlayerVisible) {
                                    isListening = true
                                    tts.resume()
                                } else if (parsedParagraphs.isNotEmpty()) {
                                    isAudioPlayerVisible = true
                                    isListening = true
                                    val startIdx = if (currentSpeakingIndex >= 0) currentSpeakingIndex else 0
                                    tts.speak(
                                        paragraphs = parsedParagraphs,
                                        startIndex = startIdx,
                                        listener = object : TtsListener {
                                            override fun onParagraphStart(index: Int) {
                                                currentSpeakingIndex = index
                                            }
                                            override fun onComplete() {
                                                isListening = false
                                                isAudioPlayerVisible = false
                                                currentSpeakingIndex = -1
                                            }
                                            override fun onError(message: String) {
                                                isListening = false
                                            }
                                        }
                                    )
                                }
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Pause else Icons.Default.Headphones,
                        contentDescription = "Listen",
                        tint = if (isListening) primaryAccent else barContent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isListening) "Playing" else "Listen",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isListening) primaryAccent else barContent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            val nextBtn: @Composable () -> Unit = {
                PanelCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.NavigateNext,
                    contentDescription = "Next chapter",
                    size = 48.dp,
                    iconSize = 20.dp,
                    tint = if (hasNextChapter) barContent else barContent.copy(alpha = 0.35f),
                    glassState = null,
                    backgroundColor = Color.White.copy(alpha = 0.08f),
                    borderColor = Color.White.copy(alpha = 0.14f),
                    onClick = { if (hasNextChapter) onNextChapter() }
                )
            }

            GlassSurface(
                modifier = Modifier.widthIn(max = 560.dp),
                shape = tokens.shapeMd,
                style = GlassStyle.READER_HIGH_CONTRAST,
                context = GlassSurfaceContext.READER_OVERLAY
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    val wrapControls = maxWidth < 400.dp || LocalDensity.current.fontScale >= 1.4f
                    if (wrapControls) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                prevBtn()
                                aaBtn()
                                listenBtn()
                                nextBtn()
                            }
                            themeDotsRow()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            prevBtn()
                            aaBtn()
                            themeDotsRow()
                            listenBtn()
                            nextBtn()
                        }
                    }
                }
            }
        }

        if (isSettingsOpen) {
            NovelSettingsBottomSheet(
                onDismiss = { isSettingsOpen = false },
                settingsRepository = repo,
                titleKey = titleKey,
                readerPrefsRepository = prefsRepo,
                scope = settingsScope,
                onScopeChanged = { chosen ->
                    settingsScope = chosen
                    hasInitializedScope = true
                }
            )
        }
    }
}

/**
 * Floating glass audio player control bar for novel Text-to-Speech playback.
 */
@Composable
fun NovelAudioPlayerBar(
    currentParagraph: Int,
    totalParagraphs: Int,
    speed: Float,
    onTogglePlay: () -> Unit,
    onPreviousParagraph: () -> Unit,
    onNextParagraph: () -> Unit,
    onCycleSpeed: () -> Unit,
    onClose: () -> Unit,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val playInteraction = remember { MutableInteractionSource() }

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = tokens.shapeMd,
        style = GlassStyle.READER_HIGH_CONTRAST,
        context = GlassSurfaceContext.READER_OVERLAY
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Paragraph indicator
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AUDIO READER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Para $currentParagraph / $totalParagraphs",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Center: Playback Controls (Prev, Play/Pause, Next)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Prev paragraph
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onPreviousParagraph),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                            contentDescription = "Previous Paragraph",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Play / Pause main button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onTogglePlay
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Resume",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Next paragraph
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onNextParagraph),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                            contentDescription = "Next Paragraph",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Right: Speed Stepper & Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Speed pill
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CapsuleShape)
                        .clickable(role = Role.Button, onClick = onCycleSpeed)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CapsuleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.5.dp, GlassBorder, CapsuleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${speed}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Close button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Audio Reader",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * End-of-Chapter transition card presented after the last paragraph of a novel.
 */
@Composable
fun NovelEndOfChapterCard(
    currentChapterNumber: String,
    hasNextChapter: Boolean,
    onNextChapter: () -> Unit,
    glassState: ui.glass.PanelGlassState,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val buttonInteraction = remember { MutableInteractionSource() }

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = tokens.shapeLg,
        style = GlassStyle.READER_HIGH_CONTRAST,
        context = GlassSurfaceContext.READER_OVERLAY
    ) {
        Box(
            modifier = Modifier.padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Chapter Complete",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFCBD5E1),
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$currentChapterNumber Finished",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF8FAFC)
            )
            Spacer(modifier = Modifier.height(18.dp))

            if (hasNextChapter) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .glassPress(buttonInteraction)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(
                            interactionSource = buttonInteraction,
                            indication = null,
                            role = Role.Button,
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
                            style = MaterialTheme.typography.titleMedium,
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
            } else {
                Text(
                    text = "You're all caught up!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ui.theme.SubtextOnDarkScrim
                )
            }
        }
        }
    }
}

@Preview
@Composable
fun NovelReaderScreenPreview() {
    PanelTheme {
        val fakeSettings = FakeSettingsRepository()
        NovelReaderScreenContent(
            chapterNumber = "Chapter 12",
            chapterTitle = "The Wind Rises",
            novelContent = null,
            settingsRepository = fakeSettings,
            readerPrefsRepository = FakeReaderPrefsRepository(fakeSettings),
            onBack = {}
        )
    }
}
