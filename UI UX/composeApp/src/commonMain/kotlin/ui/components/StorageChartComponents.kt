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
