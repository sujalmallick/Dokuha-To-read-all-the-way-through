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

internal sealed interface PagedNextAction {
    data class ScrollToPage(val pageIndex: Int) : PagedNextAction
    data object AdvanceChapter : PagedNextAction
    data object None : PagedNextAction
}

internal fun computePagerPageCount(
    baseContentCount: Int,
    showChapterTransitionPages: Boolean
): Int {
    val safeBase = baseContentCount.coerceAtLeast(0)
    return if (showChapterTransitionPages) safeBase + 1 else safeBase
}

internal fun resolvePagedNextAction(
    currentPage: Int,
    baseContentCount: Int,
    showChapterTransitionPages: Boolean,
    hasNextChapter: Boolean
): PagedNextAction {
    val safeBase = baseContentCount.coerceAtLeast(0)
    val maxPageIndex = if (showChapterTransitionPages) safeBase else (safeBase - 1).coerceAtLeast(0)
    return when {
        currentPage < maxPageIndex -> PagedNextAction.ScrollToPage(currentPage + 1)
        !showChapterTransitionPages && hasNextChapter -> PagedNextAction.AdvanceChapter
        else -> PagedNextAction.None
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
internal fun WebtoonVerticalScrollbar(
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
