package ui.screens.downloads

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.download.DownloadJob
import core.download.DownloadManager
import core.download.DownloadStatus
import core.platform.PlatformBackHandler
import core.source.SourceManga
import ui.glass.BindGlassScrollState
import ui.theme.LocalGlassTokens
import core.source.StorageInfo
import data.mock.MockDownloadItem
import data.mock.PanelRepository
import kotlin.math.roundToInt
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.DownloadQueueCard
import ui.components.PanelBottomNavBar
import ui.components.PanelCircleIconButton
import ui.components.PanelTab
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.screens.browse.BrowseScreen
import ui.screens.details.TitleDetailsScreen
import ui.screens.library.LibraryScreen
import ui.screens.maintab.MainTabScreen
import ui.screens.updates.UpdatesScreen
import ui.theme.CoverGradients
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.TextTertiary

class DownloadsScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val downloadManager: DownloadManager = koinInject()

        val storageInfo by downloadManager.storageInfo.collectAsState()
        val queue by downloadManager.queue.collectAsState()
        val completed by downloadManager.completedDownloads.collectAsState()

        DownloadsScreenContent(
            storageInfo = storageInfo,
            queue = queue,
            completed = completed,
            onPauseToggle = { job ->
                when (job.status) {
                    DownloadStatus.PAUSED -> downloadManager.resume(job.id)
                    DownloadStatus.ERROR -> downloadManager.retry(job.id)
                    else -> downloadManager.pause(job.id)
                }
            },
            onCancel = { job -> downloadManager.cancel(job.id) },
            onPauseAll = { downloadManager.pauseAll() },
            onResumeAll = { downloadManager.resumeAll() },
            onClearCompleted = { downloadManager.clearCompleted() },
            onDeleteCompleted = { job ->
                downloadManager.deleteDownloadedChapter(job.manga.url, job.chapter.url)
            },
            onBack = if (navigator.canPop) { { navigator.pop() } } else null,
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
            onTabSelected = { tab ->
                navigator.replaceAll(MainTabScreen(tab))
            }
        )
    }
}

@Composable
fun DownloadsScreenContent(
    storageInfo: StorageInfo,
    queue: List<DownloadJob> = emptyList(),
    completed: List<DownloadJob> = emptyList(),
    initialDownloads: List<MockDownloadItem> = emptyList(),
    onPauseToggle: (DownloadJob) -> Unit = {},
    onCancel: (DownloadJob) -> Unit = {},
    onPauseAll: () -> Unit = {},
    onResumeAll: () -> Unit = {},
    onClearCompleted: () -> Unit = {},
    onDeleteCompleted: (DownloadJob) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onOpenManga: (SourceManga) -> Unit,
    onTabSelected: (PanelTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val glassState = rememberPanelGlassState()
    val bgGlassState = rememberPanelGlassState()
    val listState = rememberLazyListState()
    BindGlassScrollState(glassState, listState)
    BindGlassScrollState(bgGlassState, listState)

    PlatformBackHandler(enabled = onBack != null) {
        onBack?.invoke()
    }

    val effectiveQueue = remember(queue, initialDownloads) {
        if (queue.isNotEmpty() || initialDownloads.isEmpty()) queue
        else initialDownloads.map { item ->
            DownloadJob(
                id = item.id,
                manga = item.manga,
                chapter = item.chapter,
                progress = item.progress,
                downloadedBytes = item.downloadedBytes,
                totalBytes = item.totalBytes,
                etaSeconds = item.etaMinutes * 60,
                status = if (item.isPaused) DownloadStatus.PAUSED else DownloadStatus.DOWNLOADING
            )
        }
    }

    val anyActive = effectiveQueue.any {
        it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle ambient liquid glow orbs behind content (sibling background glass source)
        Canvas(modifier = Modifier.fillMaxSize().glassSource(bgGlassState)) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x18FFFFFF),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = (size.width * 0.7f).coerceAtLeast(1f)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x1038BDF8), // ultra-faint liquid cyan refraction
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.60f),
                    radius = (size.width * 0.8f).coerceAtLeast(1f)
                )
            )
        }

        // LAYER 1: Scrollable Content Layer (marked with glassSource)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .glassSource(glassState),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 110.dp
            )
        ) {
            // Header Bar
            item(key = "downloads_header") {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        PanelCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            size = 48.dp,
                            iconSize = 20.dp,
                            glassState = bgGlassState,
                            onClick = onBack
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = "Downloads",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.5).sp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Minimal Aesthetic Storage Breakdown Card (Liquid Glass)
            item(key = "downloads_storage") {
                AestheticStorageWidget(
                    storageInfo = storageInfo,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Downloading Queue Section Header with Quick Actions
            item(key = "downloads_queue_header") {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Queue (${effectiveQueue.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (effectiveQueue.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.clearTint)
                                .border(0.75.dp, tokens.borderMid, RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    if (anyActive) onPauseAll() else onResumeAll()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (anyActive) "Pause All" else "Resume All",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (anyActive) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Download Queue Items
            if (effectiveQueue.isEmpty()) {
                item(key = "downloads_queue_empty") {
                    ui.components.glass.GlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        style = ui.components.glass.GlassStyle.CLEAR,
                        context = ui.glass.GlassSurfaceContext.STANDARD,
                        glassState = bgGlassState,
                        isHoveredOrFocused = true,
                        forcedQuality = ui.glass.GlassQuality.FULL,
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Queue is Empty",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Chapters selected for offline reading appear here",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            } else {
                itemsIndexed(effectiveQueue, key = { _, item -> item.id }) { index, item ->
                    val downloadedMb = item.downloadedBytes / (1024 * 1024)
                    val totalMb = item.totalBytes / (1024 * 1024)
                    val etaMins = (item.etaSeconds / 60).coerceAtLeast(1)

                    val statusText = when (item.status) {
                        DownloadStatus.DOWNLOADING -> {
                            val speedMb = (item.speedBytesPerSec / (1024f * 1024f) * 10f).roundToInt() / 10f
                            "$downloadedMb MB of $totalMb MB • $speedMb MB/s • ${item.etaSeconds}s left"
                        }
                        DownloadStatus.QUEUED -> "$downloadedMb MB of $totalMb MB • Queued"
                        DownloadStatus.PAUSED -> "$downloadedMb MB of $totalMb MB • Paused"
                        DownloadStatus.ERROR -> "Error: ${item.error ?: "Download interrupted"}"
                        DownloadStatus.COMPLETED -> "$totalMb MB • Completed"
                    }

                    DownloadQueueCard(
                        title = item.manga.title,
                        chapter = item.chapter.name,
                        progress = item.progress,
                        downloadedMb = downloadedMb,
                        totalMb = totalMb,
                        etaMinutes = etaMins,
                        isPaused = item.status == DownloadStatus.PAUSED,
                        isError = item.status == DownloadStatus.ERROR,
                        gradientIndex = index,
                        statusText = statusText,
                        onPauseToggle = { onPauseToggle(item) },
                        onCancel = { onCancel(item) },
                        onClick = { onOpenManga(item.manga) },
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                item(key = "downloads_queue_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Completed Downloads Section
            if (completed.isNotEmpty()) {
                item(key = "downloads_completed_header") {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Downloaded (${completed.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.clearTint)
                                .border(0.75.dp, tokens.borderMid, RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button, onClick = onClearCompleted)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Clear All",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                itemsIndexed(completed, key = { _, item -> item.id }) { index, item ->
                    val totalMb = item.totalBytes / (1024 * 1024)
                    CompletedChapterCard(
                        title = item.manga.title,
                        chapter = item.chapter.name,
                        totalMb = totalMb,
                        gradientIndex = index,
                        onDelete = { onDeleteCompleted(item) },
                        onClick = { onOpenManga(item.manga) },
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // LAYER 2: Floating Liquid Glass Bottom Navigation Bar (Sibling Overlay)
        PanelBottomNavBar(
            selectedTab = PanelTab.MORE,
            onTabSelected = onTabSelected,
            glassState = glassState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        )
    }
}

@Composable
fun CompletedChapterCard(
    title: String,
    chapter: String,
    totalMb: Long,
    gradientIndex: Int,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)

    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.regularTint,
                        tokens.clearTint
                    )
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        tokens.borderHighlightTopLeft,
                        tokens.borderBottomRight
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val coverShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 62.dp)
                    .clip(coverShape)
                    .background(
                        brush = Brush.verticalGradient(
                            CoverGradients[gradientIndex.mod(CoverGradients.size)]
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.35f), coverShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title.take(1),
                    color = Color.White.copy(alpha = 0.35f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = chapter,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$totalMb MB • Ready for Offline",
                        fontSize = 11.sp,
                        color = primaryColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            PanelCircleIconButton(
                icon = Icons.Default.Delete,
                contentDescription = "Delete download",
                size = 48.dp,
                iconSize = 18.dp,
                backgroundColor = LocalGlassTokens.current.clearTint,
                borderColor = LocalGlassTokens.current.borderMid,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onDelete
            )
        }
    }
}

/**
 * Minimal, aesthetic storage breakdown widget with Liquid Glass container,
 * horizontal segmented liquid capsule bar, and refined typography.
 */
@Composable
fun AestheticStorageWidget(
    storageInfo: StorageInfo,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val usedGb = storageInfo.usedGb.takeIf { it.isFinite() && it >= 0f } ?: 0f
    val totalGb = storageInfo.totalGb.takeIf { it.isFinite() && it > 0f } ?: 0f
    val freeGb = (totalGb - usedGb).coerceAtLeast(0f)
    val totalMb = totalGb * 1024f
    val safeMangaMb = storageInfo.mangaMb.takeIf { it.isFinite() && it >= 0f } ?: 0f
    val safeManhwaMb = storageInfo.manhwaMb.takeIf { it.isFinite() && it >= 0f } ?: 0f
    val safeNovelsMb = storageInfo.novelsMb.takeIf { it.isFinite() && it >= 0f } ?: 0f
    val safeOthersMb = storageInfo.othersMb.takeIf { it.isFinite() && it >= 0f } ?: 0f
    fun safeFraction(mb: Float): Float =
        if (totalMb > 0f && mb > 0f) (mb / totalMb).coerceIn(0f, 1f) else 0f
    val mangaFraction = safeFraction(safeMangaMb)
    val manhwaFraction = safeFraction(safeManhwaMb)
    val novelsFraction = safeFraction(safeNovelsMb)
    val othersFraction = safeFraction(safeOthersMb)
    val freeFraction = (1f - (mangaFraction + manhwaFraction + novelsFraction + othersFraction))
        .let { if (it.isFinite()) it.coerceIn(0f, 1f) else 1f }

    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.regularTint)
            .border(
                width = 0.75.dp,
                color = tokens.borderMid,
                shape = shape
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row: Storage label & Free Space Pill Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Storage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${usedGb} GB used of ${totalGb.toInt()} GB",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Minimal Frosted Pill Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.clearTint)
                        .border(0.5.dp, tokens.borderMid, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${(freeGb * 10).roundToInt() / 10f} GB Free",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Multi-segment horizontal liquid capsule bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(3.5.dp))
                    .background(tokens.clearTint)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Manga Segment
                    if (mangaFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(mangaFraction.coerceAtLeast(0.04f))
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    // Manhwa Segment (Titanium Slate)
                    if (manhwaFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(manhwaFraction.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .background(Color(0xFF94A3B8))
                        )
                    }
                    // Novels Segment (Muted Titanium)
                    if (novelsFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(novelsFraction.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(Color(0xFF64748B))
                        )
                    }
                    // Free space remaining
                    Box(
                        modifier = Modifier
                            .weight(freeFraction.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .background(Color.Transparent)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Minimal Legend Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StorageLegendItem(
                    color = MaterialTheme.colorScheme.primary,
                    label = "Manga ${(safeMangaMb / 1024f * 10).roundToInt() / 10f} GB"
                )
                StorageLegendItem(
                    color = Color(0xFF94A3B8),
                    label = "Manhwa ${safeManhwaMb.toInt()} MB"
                )
                StorageLegendItem(
                    color = Color(0xFF64748B),
                    label = "Novels ${safeNovelsMb.toInt()} MB"
                )
            }
        }
    }
}

@Composable
fun StorageLegendItem(
    color: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Normal
        )
    }
}

@Preview
@Composable
fun DownloadsScreenPreview() {
    PanelTheme {
        DownloadsScreenContent(
            storageInfo = StorageInfo(),
            queue = emptyList(),
            completed = emptyList(),
            onOpenManga = {},
            onTabSelected = {}
        )
    }
}
