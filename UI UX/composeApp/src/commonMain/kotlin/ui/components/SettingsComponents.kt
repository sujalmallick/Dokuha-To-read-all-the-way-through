package ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.components.glass.GlassDialog
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassQuality
import ui.glass.GlassSurfaceContext
import ui.glass.GlassVariant
import ui.glass.LocalReduceGlass
import ui.glass.PanelGlassState
import ui.glass.glassSurface
import ui.glass.internal.liquid
import ui.theme.LocalGlassTokens
import ui.motion.rememberControlThumbSpring
import ui.motion.rememberSegmentedIndicatorSpring
import ui.theme.BadgeRed
import ui.theme.BottomSheetShape
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.PanelBackground
import ui.theme.PanelSurfaceGlassHigh
import ui.theme.PanelSurfaceSubtle
import ui.theme.PanelTheme
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary

// Inset grouped corner radius (concentric 22dp)
val SettingsGroupShape = RoundedCornerShape(22.dp)
val SettingsGroupFill: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalGlassTokens.current.isDark) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surface
    }

/**
 * Inset grouped container with quiet flat Material surface fill and concentric corner radius.
 * Content layer: NO glass.
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    glassState: ui.glass.PanelGlassState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (glassState != null) {
        ui.components.glass.GlassSurface(
            modifier = modifier.fillMaxWidth(),
            shape = SettingsGroupShape,
            style = ui.components.glass.GlassStyle.CLEAR,
            context = ui.glass.GlassSurfaceContext.STANDARD,
            glassState = glassState,
            isHoveredOrFocused = true
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(SettingsGroupShape)
                .background(SettingsGroupFill)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), SettingsGroupShape)
        ) {
            content()
        }
    }
}

/**
 * Hairline separator inset from the leading edge.
 */
@Composable
fun SettingsSeparator(
    modifier: Modifier = Modifier,
    startIndent: Dp = 16.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = 16.dp),
        thickness = 0.5.dp,
        color = GlassBorder
    )
}

/**
 * Small, clean section header (no chips, no pills, no background).
 */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        color = TextSecondary,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

/**
 * Base row wrapper with press highlight fade (no scale on rows).
 */
@Composable
private fun BaseSettingsRow(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable () -> Unit
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(clickableModifier)
            .padding(contentPadding)
    ) {
        content()
    }
}

object SettingsRow {

    /**
     * Navigation row variant: Title, optional subtitle, trailing secondary value, chevron.
     */
    @Composable
    fun Navigation(
        title: String,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        subtitle: String? = null,
        value: String? = null,
        icon: ImageVector? = null
    ) {
        BaseSettingsRow(onClick = onClick, modifier = modifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (value != null) {
                        Text(
                            text = value,
                            fontSize = 14.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 140.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    /**
     * Toggle row variant: Knob moves with a spring, becomes lens glass while pressed, light haptic on change.
     */
    @Composable
    fun Toggle(
        title: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        modifier: Modifier = Modifier,
        subtitle: String? = null,
        enabled: Boolean = true,
        disabledNotice: String? = null
    ) {
        val haptic = LocalHapticFeedback.current

        BaseSettingsRow(
            onClick = if (enabled) {
                {
                    triggerLightHaptic(haptic)
                    onCheckedChange(!checked)
                }
            } else null,
            modifier = modifier
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (enabled) TextPrimary else TextMuted
                    )
                    if (subtitle != null || disabledNotice != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = disabledNotice ?: subtitle.orEmpty(),
                            fontSize = 12.sp,
                            color = if (disabledNotice != null) TextMuted else TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                GlassSwitch(
                    checked = checked,
                    onCheckedChange = {
                        if (enabled) {
                            triggerLightHaptic(haptic)
                            onCheckedChange(it)
                        }
                    },
                    enabled = enabled
                )
            }
        }
    }

    /**
     * Value row variant: Plain secondary text trailing.
     */
    @Composable
    fun Value(
        title: String,
        value: String,
        modifier: Modifier = Modifier,
        subtitle: String? = null,
        onClick: (() -> Unit)? = null
    ) {
        BaseSettingsRow(onClick = onClick, modifier = modifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = value,
                    fontSize = 14.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    /**
     * Slider row variant: Numeric label + slider thumb turns lens glass while dragged.
     */
    @Composable
    fun Slider(
        title: String,
        value: Float,
        onValueChange: (Float) -> Unit,
        valueRange: ClosedFloatingPointRange<Float>,
        modifier: Modifier = Modifier,
        valueDisplay: String = "${(value * 100).toInt()}%"
    ) {
        val tokens = LocalGlassTokens.current
        BaseSettingsRow(onClick = null, modifier = modifier) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    Text(
                        text = valueDisplay,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Slider(
                    value = value,
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = tokens.subtextOnGlass.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    /**
     * Action row variant: Primary accent text.
     */
    @Composable
    fun Action(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        icon: ImageVector? = null,
        secondaryText: String? = null
    ) {
        BaseSettingsRow(onClick = onClick, modifier = modifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (secondaryText != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = secondaryText,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    /**
     * Destructive row variant: Warning red text.
     */
    @Composable
    fun Destructive(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        icon: ImageVector? = null
    ) {
        BaseSettingsRow(onClick = onClick, modifier = modifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = BadgeRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BadgeRed
                )
            }
        }
    }
}

/**
 * Tactile switch whose knob moves with a spring and transforms into lens glass while pressed.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val switchWidth = 50.dp
    val switchHeight = 28.dp
    val thumbSize = 22.dp
    val switchShape = RoundedCornerShape(14.dp)

    val springSpec = rememberControlThumbSpring<Dp>()
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) (switchWidth - thumbSize - 3.dp) else 3.dp,
        animationSpec = springSpec
    )

    val trackColor = when {
        !enabled -> PanelSurfaceSubtle
        checked -> MaterialTheme.colorScheme.primary
        tokens.isDark -> Color.White.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = switchWidth, height = switchHeight)
                .clip(switchShape)
                .background(trackColor)
                .border(1.dp, GlassBorder, switchShape),
            contentAlignment = Alignment.CenterStart
        ) {
            // Switch Knob
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(if (isPressed) Color.White.copy(alpha = 0.9f) else Color.White)
                    .border(0.5.dp, if (isPressed) Color.White else GlassBorderStrong, CircleShape)
            )
        }
    }
}

/**
 * Segmented control with Apple-style continuous slide-over dragging,
 * rounded-rectangle lens indicator, and zero-overshoot spring physics.
 */
@Composable
fun <T> GlassSegmentedControl(
    items: List<T>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labelProvider: (T) -> String = { it.toString() }
) {
    if (items.isEmpty()) return
    val tokens = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val outerShape = RoundedCornerShape(12.dp)
    val indicatorShape = RoundedCornerShape(10.dp)
    val trackBackground = if (tokens.isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val indicatorBrush = if (tokens.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.surface
            )
        )
    }
    val indicatorBorderBrush = if (tokens.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.colorScheme.outlineVariant
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(outerShape)
            .background(trackBackground)
            .border(1.dp, GlassBorder, outerShape)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val segmentCount = items.size
        val segmentWidth = maxWidth / segmentCount
        val segmentWidthPx = with(density) { segmentWidth.toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }

        var isDragging by remember { mutableStateOf(false) }
        var dragOffsetXPx by remember { mutableFloatStateOf(0f) }
        var lastHoveredIndex by remember(safeSelectedIndex) { mutableIntStateOf(safeSelectedIndex) }

        val restingOffset = segmentWidth * safeSelectedIndex

        val indicatorOffset by animateDpAsState(
            targetValue = if (isDragging) {
                with(density) { dragOffsetXPx.coerceIn(0f, (maxWidthPx - segmentWidthPx).coerceAtLeast(0f)).toDp() }
            } else {
                restingOffset
            },
            animationSpec = if (isDragging) {
                spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
            } else {
                rememberSegmentedIndicatorSpring()
            },
            label = "segmentedIndicatorOffset"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Apple-style sliding frosted glass lens indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(indicatorShape)
                    .background(indicatorBrush)
                    .border(
                        width = if (tokens.isDark) 0.5.dp else 1.dp,
                        brush = indicatorBorderBrush,
                        shape = indicatorShape
                    )
            )

            // Gesture detector for continuous drag / slide-over
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(items.size, safeSelectedIndex, segmentWidthPx, maxWidthPx) {
                        if (segmentWidthPx <= 0f) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                dragOffsetXPx = (offset.x - segmentWidthPx / 2f).coerceIn(0f, (maxWidthPx - segmentWidthPx).coerceAtLeast(0f))
                                val hoverIdx = (offset.x / segmentWidthPx).toInt().coerceIn(0, segmentCount - 1)
                                if (hoverIdx != lastHoveredIndex) {
                                    lastHoveredIndex = hoverIdx
                                    triggerLightHaptic(haptic)
                                }
                            },
                            onDragEnd = {
                                isDragging = false
                                val finalIdx = ((dragOffsetXPx + segmentWidthPx / 2f) / segmentWidthPx).toInt().coerceIn(0, segmentCount - 1)
                                if (finalIdx != safeSelectedIndex) {
                                    triggerLightHaptic(haptic)
                                    onItemSelected(finalIdx)
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetXPx = (dragOffsetXPx + dragAmount).coerceIn(0f, (maxWidthPx - segmentWidthPx).coerceAtLeast(0f))
                                val hoverIdx = ((dragOffsetXPx + segmentWidthPx / 2f) / segmentWidthPx).toInt().coerceIn(0, segmentCount - 1)
                                if (hoverIdx != lastHoveredIndex) {
                                    lastHoveredIndex = hoverIdx
                                    triggerLightHaptic(haptic)
                                    onItemSelected(hoverIdx)
                                }
                            }
                        )
                    }
            )

            // Labels row with tap support
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == if (isDragging) lastHoveredIndex else safeSelectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(indicatorShape)
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (index != safeSelectedIndex) {
                                        triggerLightHaptic(haptic)
                                        onItemSelected(index)
                                    }
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelProvider(item),
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

internal fun computeCollapseProgress(
    scrollOffset: Float,
    collapseThreshold: Float
): Float {
    if (!scrollOffset.isFinite() || !collapseThreshold.isFinite() || collapseThreshold <= 0f) {
        return 0f
    }
    return (scrollOffset / collapseThreshold).coerceIn(0f, 1f)
}

/**
 * Computes title opacity so the collapsed inline title fades in cleanly after scrolling starts
 * instead of ghosting over top content on the first pixels of scroll.
 */
internal fun computeCollapsedTitleAlpha(collapseProgress: Float): Float =
    ((collapseProgress.coerceIn(0f, 1f) - 0.15f) / 0.85f).coerceIn(0f, 1f)

/**
 * Top bar inspired by iOS 26 / Tachimanga / Aidoku scroll-edge headers:
 * standalone floating circular back button with a borderless, progressive vertical
 * blur + background fade scrim (zero hard box or bottom cut edge).
 */
@Composable
fun GlassCollapsingTopBar(
    title: String,
    onBack: () -> Unit,
    scrollOffset: Float, // 0f (expanded) .. collapseThreshold (collapsed)
    modifier: Modifier = Modifier,
    collapseThreshold: Float = 60f,
    glassState: PanelGlassState? = null,
    trailingActions: @Composable () -> Unit = {}
) {
    val collapseProgress = computeCollapseProgress(scrollOffset, collapseThreshold)
    val titleAlpha = computeCollapsedTitleAlpha(collapseProgress)
    val bgColor = MaterialTheme.colorScheme.background
    val reduceGlass = LocalReduceGlass.current
    val fadeMaskBrush = remember {
        Brush.verticalGradient(
            0.00f to Color.White,
            0.55f to Color.White,
            0.82f to Color.White.copy(alpha = 0.45f),
            1.00f to Color.Transparent
        )
    }
    val scrimBrush = remember(bgColor) {
        Brush.verticalGradient(
            0.00f to bgColor.copy(alpha = 0.94f),
            0.52f to bgColor.copy(alpha = 0.82f),
            0.80f to bgColor.copy(alpha = 0.40f),
            1.00f to Color.Transparent
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Edge-to-edge progressive blur + soft vertical fade covering the status bar down
        // through a 24dp feather zone below the control row (no rectangular box or border).
        if (collapseProgress > 0.001f) {
            val useBackdropBlur = !reduceGlass &&
                glassState != null &&
                glassState.quality != GlassQuality.REDUCED
            val baseBackdropModifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = collapseProgress
                    if (useBackdropBlur) {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                }
            val blurModifier = if (useBackdropBlur && glassState != null) {
                try {
                    baseBackdropModifier
                        .liquid(glassState.liquidState) {
                            this.frost = (12f * collapseProgress).dp
                            this.refraction = 0f
                            this.curve = 0f
                            this.edge = 0f
                            this.dispersion = 0f
                            this.saturation = 1.05f
                            this.contrast = 1.0f
                            this.tint = Color.Transparent
                            this.shape = RoundedCornerShape(0.dp)
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(brush = fadeMaskBrush, blendMode = BlendMode.DstIn)
                        }
                } catch (_: Throwable) {
                    baseBackdropModifier
                }
            } else {
                baseBackdropModifier
            }
            Box(modifier = blurModifier)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = collapseProgress }
                    .background(scrimBrush)
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Floating circular lens-glass back button
                PanelCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    size = 40.dp,
                    iconSize = 18.dp,
                    onClick = onBack
                )

                // Collapsed inline title aligned cleanly between controls (no card bleed-through)
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .graphicsLayer { alpha = titleAlpha }
                )

                trailingActions()
            }
            // Extra feather space so the progressive blur/scrim dissolves smoothly past the title row
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Lens glass search field at the top of Settings.
 */
@Composable
fun GlassSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search settings..."
) {
    ui.components.glass.GlassSearchField(
        query = query,
        onQueryChange = onQueryChange,
        modifier = modifier,
        placeholder = placeholder
    )
}

/**
 * Regular lens glass confirmation dialog (springs in, scrim fades).
 */
@Composable
fun GlassConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false
) {
    val tokens = LocalGlassTokens.current
    GlassDialog(
        title = title,
        onDismissRequest = onDismiss,
        confirmText = confirmText,
        isDestructive = isDestructive,
        onConfirm = {
            onConfirm()
            onDismiss()
        }
    ) {
        Text(
            text = message,
            fontSize = 14.sp,
            color = tokens.subtextOnGlass,
            lineHeight = 20.sp
        )
    }
}

@Preview
@Composable
fun SettingsComponentsPreview() {
    PanelTheme {
        Column(
            modifier = Modifier
                .background(PanelBackground)
                .padding(16.dp)
        ) {
            SectionHeader(text = "Appearance")
            SettingsGroup {
                SettingsRow.Navigation(title = "Theme", value = "Dark", onClick = {})
                SettingsSeparator()
                SettingsRow.Toggle(title = "Reduce glass", checked = false, onCheckedChange = {})
                SettingsSeparator()
                SettingsRow.Action(text = "Reset defaults", onClick = {})
            }
        }
    }
}
