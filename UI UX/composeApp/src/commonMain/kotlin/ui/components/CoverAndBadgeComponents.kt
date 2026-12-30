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
