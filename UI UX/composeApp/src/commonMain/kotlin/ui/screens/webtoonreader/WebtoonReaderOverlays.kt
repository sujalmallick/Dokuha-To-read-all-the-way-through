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


/**
 * In-Reader Mode Switcher segmented control allowing users to switch reading modes instantly.
 */
@Composable
internal fun ReaderModeSwitcher(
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
            var loadedTallImage by remember(imageUrl, retryKey, cropBorders) { mutableStateOf<coil3.Image?>(null) }
            var slicedTiles by remember(imageUrl, retryKey, cropBorders) {
                mutableStateOf<List<androidx.compose.ui.graphics.ImageBitmap>>(emptyList())
            }
            LaunchedEffect(loadedTallImage) {
                val img = loadedTallImage ?: return@LaunchedEffect
                val tiles = withContext(Dispatchers.Default) {
                    sliceTallImageForRender(img)
                }
                if (tiles.isNotEmpty()) {
                    slicedTiles = tiles
                }
            }

            if (slicedTiles.isNotEmpty()) {
                Column(modifier = modifier.fillMaxWidth()) {
                    slicedTiles.forEachIndexed { tileIdx, tile ->
                        androidx.compose.foundation.Image(
                            bitmap = tile,
                            contentDescription = if (tileIdx == 0) "Slice ${sliceIndex + 1}" else null,
                            contentScale = ContentScale.FillWidth,
                            colorFilter = appliedFilter,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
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
                                loadedTallImage = null
                                loadError = formatImageLoadError(imageUrl, state.result.throwable.message)
                            }
                            is coil3.compose.AsyncImagePainter.State.Success -> {
                                isImageLoaded = true
                                loadError = null
                                val img = state.result.image
                                val needsSlice = computeTallImageSlices(img.width, img.height).isNotEmpty()
                                if (needsSlice) {
                                    loadedTallImage = img
                                }
                            }
                            else -> {}
                        }
                    }
                )
            }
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
