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


@Composable
fun SourceCard(
    name: String,
    type: String,
    languages: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    avatarColor: Color = Color.Unspecified,
    iconUrl: String? = null,
    baseUrl: String? = null,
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
            PanelSourceAvatar(
                name = name,
                iconUrl = iconUrl,
                accentColor = resolvedAvatarColor,
                baseUrl = baseUrl,
                size = 42.dp,
                monogramChars = 1
            )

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
