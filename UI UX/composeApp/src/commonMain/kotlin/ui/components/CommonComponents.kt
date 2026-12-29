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
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import core.extensions.js.CloudflareChallengeHeuristics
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

internal const val MIN_COVER_DIMENSION_PX = 64
internal const val MAX_COVER_DIMENSION_PX = 1440
internal const val DEFAULT_COVER_WIDTH_PX = 360
internal const val DEFAULT_COVER_HEIGHT_PX = 540
internal val DEFAULT_COVER_PRECISION = Precision.INEXACT

/**
 * Computes a bounded decode [Size] for cover thumbnails so high-resolution
 * source images are downsampled instead of decoded at full resolution.
 */
internal fun computeCoverDecodeSize(
    widthPx: Int = DEFAULT_COVER_WIDTH_PX,
    heightPx: Int = DEFAULT_COVER_HEIGHT_PX
): Size {
    val safeWidth = widthPx.coerceIn(MIN_COVER_DIMENSION_PX, MAX_COVER_DIMENSION_PX)
    val safeHeight = heightPx.coerceIn(MIN_COVER_DIMENSION_PX, MAX_COVER_DIMENSION_PX)
    return Size(safeWidth, safeHeight)
}

/**
 * Builds a Coil [ImageRequest] with [Precision.INEXACT] downsampling for cover art.
 */
internal fun buildCoverImageRequest(
    context: PlatformContext,
    imageUrl: String,
    widthPx: Int = DEFAULT_COVER_WIDTH_PX,
    heightPx: Int = DEFAULT_COVER_HEIGHT_PX
): ImageRequest {
    return ImageRequest.Builder(context)
        .data(imageUrl)
        .size(computeCoverDecodeSize(widthPx = widthPx, heightPx = heightPx))
        .precision(DEFAULT_COVER_PRECISION)
        .build()
}

internal fun safeRemoteImageUrl(url: String?): String? =
    url?.takeIf {
        it.isNotBlank() &&
            (it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true))
    }

@Composable
internal fun rememberCoverImageRequest(
    imageUrl: String,
    widthPx: Int = DEFAULT_COVER_WIDTH_PX,
    heightPx: Int = DEFAULT_COVER_HEIGHT_PX
): ImageRequest {
    val context = LocalPlatformContext.current
    return remember(context, imageUrl, widthPx, heightPx) {
        buildCoverImageRequest(
            context = context,
            imageUrl = imageUrl,
            widthPx = widthPx,
            heightPx = heightPx
        )
    }
}

@Composable
fun PlaceholderCover(
    title: String,
    modifier: Modifier = Modifier,
    shape: Shape = CoverImageShape,
    subtitle: String? = null,
    gradientIndex: Int = 0
) {
    val gradientColors = CoverGradients[gradientIndex.mod(CoverGradients.size)]
    
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = gradientColors
                )
            )
            .border(1.dp, GlassBorderStrong, shape),
        contentAlignment = Alignment.BottomStart
    ) {
        // Subtle top atmospheric glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                        radius = 300f
                    )
                )
        )
        
        // Dark gradient overlay at bottom for text legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        0.4f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.85f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextOnDarkScrim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtextOnDarkScrim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    statusText: String = "Ongoing",
    isOngoing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .clip(badgeShape)
            .background(PanelSurfaceGlassHigh)
            .border(1.dp, GlassBorder, badgeShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isOngoing) StatusOngoingGreen else TextMuted)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = statusText,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun RatingBadge(
    ratingText: String = "4.8 (12.4K)",
    modifier: Modifier = Modifier
) {
    val badgeShape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .clip(badgeShape)
            .background(PanelSurfaceGlassHigh)
            .border(1.dp, GlassBorder, badgeShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = StarGold,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = ratingText,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun CategoryPillRow(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    onEditCategoriesClick: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val pillShape = RoundedCornerShape(12.dp)
    val distinctCategories = remember(categories) { categories.distinct() }
    val selectedFill = if (tokens.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val selectedInk = if (tokens.isDark) Color(0xFF090D15) else MaterialTheme.colorScheme.surface

    LazyRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(distinctCategories, key = { it }) { category ->
            val isSelected = category == selectedCategory
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(pillShape)
                    .background(if (isSelected) selectedFill else PanelSurfaceGlassHigh)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) selectedFill else GlassBorder,
                        shape = pillShape
                    )
                    .semantics { selected = isSelected }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onCategorySelected(category) }
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = category,
                    color = if (isSelected) selectedInk else TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (onEditCategoriesClick != null) {
            item(key = "edit_categories") {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(pillShape)
                        .background(PanelSurfaceGlassHigh)
                        .border(1.dp, GlassBorder, pillShape)
                        .semantics { contentDescription = "Edit categories" }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onEditCategoriesClick
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Edit",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MangaCoverCard(
    title: String,
    subtitle: String,
    gradientIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnailUrl: String? = null,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    unreadCount: Int? = null,
    showUnreadBadge: Boolean = true,
    progress: Float? = null,
    onLongClick: (() -> Unit)? = null
) {
    val rippleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val clickModifier = Modifier.hapticLongClickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = rippleColor),
        onClick = onClick,
        onLongClick = onLongClick
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(clickModifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(CoverImageShape)
                .background(
                    brush = Brush.verticalGradient(
                        CoverGradients[gradientIndex.mod(CoverGradients.size)]
                    )
                )
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else GlassBorderStrong,
                    shape = CoverImageShape
                )
        ) {
            val remoteUrl = safeRemoteImageUrl(thumbnailUrl)

            if (remoteUrl != null) {
                AsyncImage(
                    model = rememberCoverImageRequest(remoteUrl),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Subtle atmosphere
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                                radius = 250f
                            )
                        )
                )
                // Title initial watermark in center
                Text(
                    text = title.take(1),
                    color = Color.White.copy(alpha = 0.14f),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Selection indicator badge
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color.Black.copy(alpha = 0.55f)
                        )
                        .border(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.45f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else if (showUnreadBadge && unreadCount != null && unreadCount > 0) {
                // Dynamic unread count badge pill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (progress != null && progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 13.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
    }
}

@Composable
fun GenreChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val chipShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                else Modifier
            )
            .clip(chipShape)
            .background(PanelSurfaceGlassHigh)
            .border(1.dp, GlassBorder, chipShape)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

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
    modifier: Modifier = Modifier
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
        Spacer(modifier = Modifier.width(14.dp))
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
fun PanelProgressBar(
    progress: Float, // 0f..1f
    modifier: Modifier = Modifier,
    fillColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = PanelSurfaceSubtle,
    height: Dp = 4.dp
) {
    val barShape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(barShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(barShape)
                .background(fillColor)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0
) {
    val tokens = LocalGlassTokens.current
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = tokens.subtextOnGlass.copy(alpha = 0.25f)
        ),
        modifier = modifier
    )
}

@Composable
fun PanelSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = TextSecondary,
            uncheckedTrackColor = PanelSurfaceSubtle,
            uncheckedBorderColor = GlassBorder
        ),
        modifier = modifier
    )
}

@Composable
fun ReaderModeTile(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(14.dp)
    val contentTint = if (isSelected) MaterialTheme.colorScheme.onPrimary else TextSecondary
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(tileShape)
            .background(if (isSelected) MaterialTheme.colorScheme.primary else PanelSurfaceGlassHigh)
            .border(
                width = 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else GlassBorder,
                shape = tileShape
            )
            .semantics { selected = isSelected }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = 12.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = contentTint,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PanelSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search titles, authors, genres...",
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null
) {
    ui.components.glass.GlassSearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = placeholder,
        modifier = modifier,
        glassState = glassState
    )
}

@Composable
private fun cardContainerBackground(isDark: Boolean): Brush = if (isDark) {
    Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.04f)
        )
    )
} else {
    val surface = MaterialTheme.colorScheme.surface
    Brush.verticalGradient(listOf(surface, surface))
}

@Composable
private fun cardContainerBorder(isDark: Boolean): Brush = if (isDark) {
    Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.35f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.18f)
        )
    )
} else {
    val outline = MaterialTheme.colorScheme.outlineVariant
    Brush.verticalGradient(listOf(outline, outline))
}

@Composable
private fun resolveCardAvatarColor(avatarColor: Color, isDark: Boolean): Color = when {
    avatarColor == Color.Unspecified -> TextPrimary
    !isDark && avatarColor == Color.White -> TextPrimary
    else -> avatarColor
}

@Composable
fun SourceCard(
    name: String,
    type: String,
    languages: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    avatarColor: Color = Color.Unspecified,
    iconUrl: String? = null,
    glassState: PanelGlassState? = null
) {
    val tokens = LocalGlassTokens.current
    val resolvedAvatarColor = resolveCardAvatarColor(avatarColor, tokens.isDark)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)

    val containerModifier = if (glassState != null) {
        modifier
            .fillMaxWidth()
            .glassPress(interactionSource)
    } else {
        modifier
            .fillMaxWidth()
            .glassPress(interactionSource)
            .clip(shape)
            .background(cardContainerBackground(tokens.isDark))
            .border(width = 1.dp, brush = cardContainerBorder(tokens.isDark), shape = shape)
    }

    val cardBody: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Source logo avatar in liquid glass frame
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                resolvedAvatarColor.copy(alpha = 0.22f),
                                resolvedAvatarColor.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                if (tokens.isDark) Color.White.copy(alpha = 0.35f) else GlassBorderStrong,
                                resolvedAvatarColor.copy(alpha = 0.30f)
                            )
                        ),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(1),
                    color = resolvedAvatarColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!iconUrl.isNullOrBlank()) {
                    val context = LocalPlatformContext.current
                    val refererOrigin = remember(iconUrl) {
                        val schemeEnd = iconUrl.indexOf("://")
                        if (schemeEnd > 0) {
                            val rest = iconUrl.substring(schemeEnd + 3).substringBefore('/').substringBefore('?').substringBefore('#')
                            if (rest.isNotBlank()) "${iconUrl.substring(0, schemeEnd)}://$rest" else null
                        } else null
                    }
                    val iconRequest = remember(context, iconUrl, refererOrigin) {
                        ImageRequest.Builder(context)
                            .data(iconUrl)
                            .crossfade(true)
                            .apply {
                                val headers = NetworkHeaders.Builder().apply {
                                    add("User-Agent", CloudflareChallengeHeuristics.defaultReaderUserAgent())
                                    if (refererOrigin != null) {
                                        add("Referer", refererOrigin)
                                    }
                                }.build()
                                httpHeaders(headers)
                            }
                            .build()
                    }
                    AsyncImage(
                        model = iconRequest,
                        contentDescription = "$name icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Name and type
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = type,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Plain secondary text replacing language tags
            Text(
                text = languages.joinToString(" · "),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 100.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        }
    }

    if (glassState != null) {
        ui.components.glass.GlassSurface(
            modifier = containerModifier,
            shape = shape,
            style = ui.components.glass.GlassStyle.CLEAR,
            glassState = glassState,
            isHoveredOrFocused = true
        ) {
            cardBody()
        }
    } else {
        Box(modifier = containerModifier) {
            cardBody()
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ExtensionItemCard(
    name: String,
    version: String,
    isInstalled: Boolean,
    hasUpdate: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    lang: String? = null,
    avatarColor: Color = Color.Unspecified,
    onDeleteClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val resolvedAvatarColor = resolveCardAvatarColor(avatarColor, tokens.isDark)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val pillShape = RoundedCornerShape(10.dp)
    val primaryFill = if (tokens.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val primaryInk = if (tokens.isDark) Color(0xFF090D15) else MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onLongClick != null)
                    Modifier
                        .clip(shape)
                        .hapticLongClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            useLocalIndicationWhenNull = false,
                            onClick = {},
                            onLongClick = onLongClick
                        )
                else
                    Modifier.clip(shape)
            )
            .glassPress(interactionSource)
            .background(cardContainerBackground(tokens.isDark))
            .border(width = 1.dp, brush = cardContainerBorder(tokens.isDark), shape = shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Extension icon avatar in liquid glass frame
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                resolvedAvatarColor.copy(alpha = 0.22f),
                                resolvedAvatarColor.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                if (tokens.isDark) Color.White.copy(alpha = 0.35f) else GlassBorderStrong,
                                resolvedAvatarColor.copy(alpha = 0.30f)
                            )
                        ),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(2).uppercase(),
                    color = resolvedAvatarColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Name & Version
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!lang.isNullOrBlank() && lang != "ALL") {
                        Spacer(modifier = Modifier.width(6.dp))
                        val primaryColor = MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(primaryColor.copy(alpha = 0.15f))
                                .border(0.5.dp, primaryColor.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = lang.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = version,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            when {
                hasUpdate -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val actionInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .glassPress(actionInteraction)
                                .clickable(
                                    interactionSource = actionInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onActionClick
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(
                                        if (tokens.isDark) Color.White.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.primaryContainer
                                    )
                                    .border(
                                        0.5.dp,
                                        if (tokens.isDark) Color.White.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                        pillShape
                                    )
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Update",
                                    color = if (tokens.isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onDeleteClick != null) {
                            val deleteInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .glassPress(deleteInteraction)
                                    .clickable(
                                        interactionSource = deleteInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onDeleteClick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(tokens.destructiveTint)
                                        .border(0.5.dp, tokens.destructiveBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Uninstall $name",
                                        tint = tokens.destructiveContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                isInstalled -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(PanelSurfaceSubtle)
                                .border(0.5.dp, GlassBorder, pillShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Installed",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (onDeleteClick != null) {
                            val deleteInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .glassPress(deleteInteraction)
                                    .clickable(
                                        interactionSource = deleteInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onDeleteClick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(tokens.destructiveTint)
                                        .border(0.5.dp, tokens.destructiveBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Uninstall $name",
                                        tint = tokens.destructiveContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    val actionInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .glassPress(actionInteraction)
                            .clickable(
                                interactionSource = actionInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onActionClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(primaryFill)
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Install",
                                color = primaryInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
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
    if (!totalGb.isFinite() || totalGb <= 0f) {
        return StorageDonutSweeps(mangaSweep = 0f, manhwaSweep = 0f, novelsSweep = 0f, othersSweep = 0f)
    }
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
    if (totalSweep > 360f && totalSweep.isFinite()) {
        val scale = 360f / totalSweep
        return StorageDonutSweeps(
            mangaSweep = rawManga * scale,
            manhwaSweep = rawManhwa * scale,
            novelsSweep = rawNovels * scale,
            othersSweep = rawOthers * scale
        )
    }
    return StorageDonutSweeps(
        mangaSweep = rawManga,
        manhwaSweep = rawManhwa,
        novelsSweep = rawNovels,
        othersSweep = rawOthers
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageDonutChart(
    usedGb: Float,
    totalGb: Float,
    mangaMb: Float,
    manhwaMb: Float,
    novelsMb: Float,
    othersMb: Float,
    modifier: Modifier = Modifier,
    showLegend: Boolean = false
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val manhwaColor = Color(0xFF06B6D4)
    val novelsColor = Color(0xFFA855F7)
    val othersColor = Color(0xFF64748B)
    val inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val safeUsedGb = if (usedGb.isFinite() && usedGb >= 0f) usedGb else 0f

    @Composable
    fun DonutCircle(donutModifier: Modifier) {
        Box(
            modifier = donutModifier
                .size(76.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "$safeUsedGb GB used"
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (!size.width.isFinite() || !size.height.isFinite() || size.minDimension <= 0f) {
                    return@Canvas
                }
                val strokeWidth = 8.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                if (diameter <= 0f) return@Canvas
                val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

                // Background inactive track
                drawArc(
                    color = inactiveTrackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                val sweeps = computeStorageDonutSweeps(
                    totalGb = totalGb,
                    mangaMb = mangaMb,
                    manhwaMb = manhwaMb,
                    novelsMb = novelsMb,
                    othersMb = othersMb
                )

                var startAngle = -90f
                if (sweeps.mangaSweep > 0f) {
                    drawArc(
                        color = primaryColor,
                        startAngle = startAngle,
                        sweepAngle = sweeps.mangaSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweeps.mangaSweep
                }

                if (sweeps.manhwaSweep > 0f) {
                    drawArc(
                        color = manhwaColor,
                        startAngle = startAngle,
                        sweepAngle = sweeps.manhwaSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweeps.manhwaSweep
                }

                if (sweeps.novelsSweep > 0f) {
                    drawArc(
                        color = novelsColor,
                        startAngle = startAngle,
                        sweepAngle = sweeps.novelsSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweeps.novelsSweep
                }

                if (sweeps.othersSweep > 0f) {
                    drawArc(
                        color = othersColor,
                        startAngle = startAngle,
                        sweepAngle = sweeps.othersSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = "$safeUsedGb GB",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "used",
                    fontSize = 9.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }

    if (!showLegend) {
        DonutCircle(modifier)
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DonutCircle(Modifier)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StorageLegendDot("Manga", primaryColor)
                StorageLegendDot("Manhwa", manhwaColor)
                StorageLegendDot("Novels", novelsColor)
                StorageLegendDot("Others", othersColor)
            }
        }
    }
}

@Composable
private fun StorageLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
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
