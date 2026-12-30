package ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import core.platform.hapticLongClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.PlatformContext
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import core.download.DownloadStatus
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.glass.GlassVariant
import ui.glass.PanelGlassState
import ui.glass.glassDimming
import ui.glass.glassPress
import ui.glass.glassSurface
import ui.glass.nonGlassPress
import ui.theme.CoverGradients
import ui.theme.CoverImageShape
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.LocalGlassTokens
import ui.theme.PanelSurfaceGlass
import ui.theme.PanelSurfaceGlassHigh
import ui.theme.PanelSurfaceSubtle
import ui.theme.PanelTheme
import ui.theme.StarGold
import ui.theme.StatusOngoingGreen
import ui.theme.SubtextOnDarkScrim
import ui.theme.TextMuted
import ui.theme.TextOnDarkScrim
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.TextTertiary


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChapterRowItem(
    title: String,
    date: String,
    isRead: Boolean = false,
    isBookmarked: Boolean = false,
    isDownloaded: Boolean = false,
    downloadStatus: DownloadStatus? = null,
    downloadProgress: Float? = null,
    onClick: () -> Unit,
    onBookmarkClick: (() -> Unit)? = null,
    onDownloadClick: () -> Unit = {},
    onOptionsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    thumbnailUrl: String? = null
) {
    val isCompleted = isDownloaded || downloadStatus == DownloadStatus.COMPLETED
    val isDownloading = downloadStatus == DownloadStatus.DOWNLOADING
    val isQueued = downloadStatus == DownloadStatus.QUEUED
    val isPaused = downloadStatus == DownloadStatus.PAUSED
    val isError = downloadStatus == DownloadStatus.ERROR

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .hapticLongClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                onClick = onClick,
                onLongClick = onOptionsClick,
                onLongClickLabel = "Chapter options"
            )
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Read indicator circle
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(if (isRead) MaterialTheme.colorScheme.primary else GlassBorderStrong)
        )
        val cleanThumb = thumbnailUrl?.trim()?.takeIf {
            it.startsWith("http://", ignoreCase = true) ||
                it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("file:", ignoreCase = true) ||
                it.startsWith("/")
        }
        if (cleanThumb != null) {
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = rememberCoverImageRequest(cleanThumb, widthPx = 120, heightPx = 160),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (isRead) 0.55f else 1f,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        } else {
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isRead) TextSecondary else TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = date,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val primaryColor = MaterialTheme.colorScheme.primary
            if (onBookmarkClick != null) {
                PanelCircleIconButton(
                    icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark chapter",
                    size = 32.dp,
                    iconSize = 16.dp,
                    tint = if (isBookmarked) primaryColor else TextSecondary,
                    backgroundColor = if (isBookmarked) primaryColor.copy(alpha = 0.15f) else PanelSurfaceSubtle,
                    borderColor = if (isBookmarked) primaryColor.copy(alpha = 0.40f) else GlassBorderStrong,
                    onClick = onBookmarkClick
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp)
            ) {
                if (isDownloading) {
                    if (downloadProgress != null && downloadProgress > 0f) {
                        CircularProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.size(36.dp),
                            strokeWidth = 2.5.dp,
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.2f)
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            strokeWidth = 2.5.dp,
                            color = primaryColor,
                            trackColor = primaryColor.copy(alpha = 0.2f)
                        )
                    }
                } else if (isQueued) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 2.dp,
                        color = TextSecondary.copy(alpha = 0.6f),
                        trackColor = PanelSurfaceSubtle
                    )
                }

                val errorColor = MaterialTheme.colorScheme.error
                PanelCircleIconButton(
                    icon = when {
                        isCompleted -> Icons.Default.Check
                        isError -> Icons.Default.Refresh
                        isPaused -> Icons.Default.PlayArrow
                        isDownloading -> Icons.Default.Pause
                        else -> Icons.Default.FileDownload
                    },
                    contentDescription = when {
                        isCompleted -> "Delete downloaded chapter"
                        isError -> "Retry download"
                        isPaused -> "Resume download"
                        isDownloading -> "Pause download"
                        isQueued -> "Queued for download"
                        else -> "Download chapter"
                    },
                    size = 32.dp,
                    iconSize = 16.dp,
                    tint = when {
                        isCompleted -> primaryColor
                        isError -> errorColor
                        isDownloading -> primaryColor
                        isQueued -> TextSecondary
                        else -> TextPrimary
                    },
                    backgroundColor = when {
                        isCompleted -> primaryColor.copy(alpha = 0.15f)
                        isError -> errorColor.copy(alpha = 0.15f)
                        else -> PanelSurfaceSubtle
                    },
                    borderColor = when {
                        isCompleted -> primaryColor.copy(alpha = 0.40f)
                        isError -> errorColor.copy(alpha = 0.45f)
                        else -> GlassBorderStrong
                    },
                    onClick = onDownloadClick
                )
            }
        }
    }
}
@Composable
fun UpdateItemCard(
    title: String,
    chapter: String,
    gradientIndex: Int,
    onResume: () -> Unit,
    onClick: () -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    thumbnailUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val fontScale = LocalDensity.current.fontScale
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val primaryFill = if (tokens.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val primaryInk = if (tokens.isDark) Color(0xFF090D15) else MaterialTheme.colorScheme.surface

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .glassPress(interactionSource)
            .clip(shape)
            .background(cardContainerBackground(tokens.isDark))
            .border(width = 0.75.dp, brush = cardContainerBorder(tokens.isDark), shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        val stackActions = fontScale >= 1.5f && maxWidth < 360.dp

        @Composable
        fun CoverAndInfo(rowModifier: Modifier) {
            Row(
                modifier = rowModifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val coverShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .size(width = 46.dp, height = 58.dp)
                        .clip(coverShape)
                        .background(
                            brush = Brush.verticalGradient(
                                CoverGradients[gradientIndex.mod(CoverGradients.size)]
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    if (tokens.isDark) Color.White.copy(alpha = 0.45f) else GlassBorderStrong,
                                    if (tokens.isDark) Color.White.copy(alpha = 0.12f) else GlassBorder
                                )
                            ),
                            shape = coverShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val remoteUrl = safeRemoteImageUrl(thumbnailUrl)

                    if (remoteUrl != null) {
                        AsyncImage(
                            model = rememberCoverImageRequest(remoteUrl, widthPx = 240, heightPx = 360),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = title.take(1),
                            color = TextOnDarkScrim.copy(alpha = 0.45f),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = if (stackActions) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = chapter,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        @Composable
        fun ActionControls() {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDownloadClick != null) {
                    PanelCircleIconButton(
                        icon = Icons.Default.FileDownload,
                        contentDescription = "Download $title $chapter",
                        size = 36.dp,
                        iconSize = 18.dp,
                        backgroundColor = PanelSurfaceSubtle,
                        borderColor = GlassBorderStrong,
                        onClick = onDownloadClick
                    )
                }

                val resumeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .glassPress(resumeInteraction)
                        .clickable(
                            interactionSource = resumeInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onResume
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(primaryFill)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Resume",
                            color = primaryInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (stackActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CoverAndInfo(Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    ActionControls()
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverAndInfo(Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                ActionControls()
            }
        }
    }
}

fun formatRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val now = core.platform.currentTimeMillis()
    val diff = (now - timestamp).coerceAtLeast(0L)
    val seconds = diff / 1000L
    val minutes = seconds / 60L
    val hours = minutes / 60L
    val days = hours / 24L

    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        hours < 24L -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7L -> "${days}d ago"
        days < 30L -> "${days / 7L}w ago"
        else -> "${days / 30L}mo ago"
    }
}

@Composable
fun HistoryItemCard(
    title: String,
    chapter: String,
    timeText: String,
    progressText: String?,
    gradientIndex: Int,
    onResume: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    thumbnailUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val fontScale = LocalDensity.current.fontScale
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val primaryFill = if (tokens.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val primaryInk = if (tokens.isDark) Color(0xFF090D15) else MaterialTheme.colorScheme.surface

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .glassPress(interactionSource)
            .clip(shape)
            .background(cardContainerBackground(tokens.isDark))
            .border(width = 0.75.dp, brush = cardContainerBorder(tokens.isDark), shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onResume
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        val stackActions = fontScale >= 1.5f && maxWidth < 360.dp

        @Composable
        fun CoverAndInfo(rowModifier: Modifier) {
            Row(
                modifier = rowModifier,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val coverShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 62.dp)
                        .clip(coverShape)
                        .background(
                            brush = Brush.verticalGradient(
                                CoverGradients[gradientIndex.mod(CoverGradients.size)]
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    if (tokens.isDark) Color.White.copy(alpha = 0.45f) else GlassBorderStrong,
                                    if (tokens.isDark) Color.White.copy(alpha = 0.12f) else GlassBorder
                                )
                            ),
                            shape = coverShape
                        )
                        .clickable(role = Role.Button, onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    val remoteUrl = safeRemoteImageUrl(thumbnailUrl)

                    if (remoteUrl != null) {
                        AsyncImage(
                            model = rememberCoverImageRequest(remoteUrl, widthPx = 240, heightPx = 360),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = title.take(1),
                            color = TextOnDarkScrim.copy(alpha = 0.45f),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = if (stackActions) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = chapter,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val metaText = listOfNotNull(
                        progressText?.takeIf { it.isNotBlank() },
                        timeText.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (metaText.isNotBlank()) {
                        Text(
                            text = metaText,
                            fontSize = 12.sp,
                            color = TextSecondary.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        @Composable
        fun ActionControls() {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PanelCircleIconButton(
                    icon = Icons.Default.DeleteOutline,
                    contentDescription = "Remove $title from history",
                    size = 36.dp,
                    iconSize = 18.dp,
                    backgroundColor = tokens.destructiveTint,
                    borderColor = tokens.destructiveBorder,
                    tint = tokens.destructiveContent,
                    onClick = onDelete
                )

                val resumeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .glassPress(resumeInteraction)
                        .clickable(
                            interactionSource = resumeInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onResume
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(primaryFill)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Resume",
                            color = primaryInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (stackActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CoverAndInfo(Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    ActionControls()
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverAndInfo(Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                ActionControls()
            }
        }
    }
}

@Composable
fun ContinueReadingCompactCard(
    manga: core.source.SourceManga,
    chapter: core.source.SourceChapter,
    progressText: String,
    onResume: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val primaryFill = if (tokens.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val primaryInk = if (tokens.isDark) Color(0xFF090D15) else MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .width(170.dp)
            .clip(shape)
            .background(PanelSurfaceGlassHigh)
            .border(1.dp, GlassBorder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                role = Role.Button,
                onClick = onClick
            )
            .padding(10.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1E2330)),
                contentAlignment = Alignment.Center
            ) {
                val remoteUrl = safeRemoteImageUrl(manga.thumbnailUrl)
                if (remoteUrl != null) {
                    AsyncImage(
                        model = rememberCoverImageRequest(remoteUrl, widthPx = 360, heightPx = 300),
                        contentDescription = manga.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = manga.title.take(1),
                        color = TextOnDarkScrim.copy(alpha = 0.35f),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = onResume)
                        .padding(6.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(primaryFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume ${manga.title}",
                            tint = primaryInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = manga.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = chapter.name,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (progressText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = progressText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

internal data class StorageDonutSweeps(
    val mangaSweep: Float,
    val manhwaSweep: Float,
    val novelsSweep: Float,
    val othersSweep: Float = 0f
)

internal fun computeStorageDonutSweeps(
    totalGb: Float,
    mangaMb: Float,
    manhwaMb: Float,
    novelsMb: Float,
    othersMb: Float = 0f
): StorageDonutSweeps {
    val totalMb = totalGb * 1024f
    if (!totalMb.isFinite() || totalMb <= 0f) {
        return StorageDonutSweeps(mangaSweep = 0f, manhwaSweep = 0f, novelsSweep = 0f, othersSweep = 0f)
    }
    fun sweep(mb: Float, maxSweep: Float): Float {
        val safeMb = mb.takeIf { it.isFinite() && it > 0f } ?: 0f
        return ((safeMb / totalMb) * 360f * 6.5f).coerceIn(0f, maxSweep)
    }
    val rawManga = sweep(mangaMb, 220f)
    val rawManhwa = sweep(manhwaMb, 80f)
    val rawNovels = sweep(novelsMb, 40f)
    val rawOthers = sweep(othersMb, 80f)
    val totalSweep = rawManga + rawManhwa + rawNovels + rawOthers
    val scale = if (totalSweep > 360f && totalSweep.isFinite()) 360f / totalSweep else 1f
    return StorageDonutSweeps(
        mangaSweep = rawManga * scale,
        manhwaSweep = rawManhwa * scale,
        novelsSweep = rawNovels * scale,
        othersSweep = rawOthers * scale
    )
}
@Composable
fun DownloadQueueCard(
    title: String,
    chapter: String,
    progress: Float,
    downloadedMb: Long,
    totalMb: Long,
    etaMinutes: Int,
    isPaused: Boolean,
    gradientIndex: Int,
    onPauseToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    statusText: String? = null,
    isError: Boolean = false,
    onCancel: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .glassPress(interactionSource)
            .clip(shape)
            .background(cardContainerBackground(tokens.isDark))
            .border(width = 0.75.dp, brush = cardContainerBorder(tokens.isDark), shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail with gradient artwork placeholder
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
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                if (tokens.isDark) Color.White.copy(alpha = 0.45f) else GlassBorderStrong,
                                if (tokens.isDark) Color.White.copy(alpha = 0.12f) else GlassBorder
                            )
                        ),
                        shape = coverShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title.take(1),
                    color = TextOnDarkScrim.copy(alpha = 0.45f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = chapter,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Progress Bar with percentage
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PanelProgressBar(
                        progress = progress,
                        modifier = Modifier.weight(1f),
                        fillColor = MaterialTheme.colorScheme.primary,
                        trackColor = PanelSurfaceSubtle,
                        height = 4.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Status text
                Text(
                    text = statusText ?: "$downloadedMb MB of $totalMb MB • $etaMinutes mins left",
                    fontSize = 11.sp,
                    color = TextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Action Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PanelCircleIconButton(
                    icon = when {
                        isError -> Icons.Default.Refresh
                        isPaused -> Icons.Default.PlayArrow
                        else -> Icons.Default.Pause
                    },
                    contentDescription = when {
                        isError -> "Retry download"
                        isPaused -> "Resume download"
                        else -> "Pause download"
                    },
                    size = 48.dp,
                    iconSize = 20.dp,
                    backgroundColor = PanelSurfaceSubtle,
                    borderColor = GlassBorderStrong,
                    onClick = onPauseToggle
                )
                if (onCancel != null) {
                    PanelCircleIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Cancel download",
                        size = 48.dp,
                        iconSize = 18.dp,
                        backgroundColor = PanelSurfaceSubtle,
                        borderColor = GlassBorderStrong,
                        onClick = onCancel
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun CommonComponentsPreview() {
    PanelTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CategoryPillRow(
                categories = listOf("All", "Manga", "Manhwa", "Novels"),
                selectedCategory = "All",
                onCategorySelected = {}
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge()
                RatingBadge()
            }
            PanelProgressBar(progress = 0.68f)
            Box(modifier = Modifier.width(110.dp).aspectRatio(0.7f)) {
                PlaceholderCover(
                    title = "Solo Leveling",
                    subtitle = "Ch. 179"
                )
            }
        }
    }
}
