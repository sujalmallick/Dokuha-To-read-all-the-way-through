package ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.components.glass.GlassBottomDock
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassSurfaceContext
import ui.glass.PanelGlassState
import ui.glass.glassPress
import ui.glass.nonGlassPress
import ui.motion.PanelMotion
import ui.motion.rememberBottomNavHighlightSpring
import ui.motion.rememberBottomNavScrollSpring
import ui.motion.rememberTabIndicatorSpring
import ui.theme.CapsuleShape
import ui.theme.LocalGlassTokens
import ui.theme.LocalReduceMotion
import ui.theme.PanelTheme
import kotlin.math.roundToInt

enum class PanelTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIBRARY("Library", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    UPDATES("Updates", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    BROWSE("Browse", Icons.Filled.Explore, Icons.Outlined.Explore),
    MORE("More", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz)
}

/**
 * Scroll-driven behaviors matching Animate UI's BottomNavigation primitive.
 */
enum class BottomNavScrollBehavior {
    NONE,
    MINIMIZE,
    HIDE
}

/**
 * Label layout modes matching Animate UI's BottomNavigationLabel primitive.
 */
enum class BottomNavLabelMode {
    /** Labels sit beneath every icon and fold vertically while minimized. */
    BELOW,
    /** Label appears beside the active item only, expanding the gliding highlight pill with it. */
    ACTIVE_BESIDE
}

/**
 * Floating Liquid Glass capsule dock navigation bar.
 *
 * When [useAnimateUiMotion] is enabled (opt-in so legacy screens & screenshots stay unchanged):
 * - Single shared highlight pill glides on Animate UI's exact spring (stiffness 300, damping 30)
 * - Scroll-driven minimize shrinks items and optional accessory pill (stiffness 300, damping 35)
 * - Labels fade asymmetrically (100ms out / 200ms in) and fold cleanly into zero room
 * - Pressed items scale down to 0.97f via [nonGlassPress]
 * - Tab content colors cross-transition over 300ms
 * - Bespoke Compose Multiplatform icon micro-interactions play on selection
 * - Optional detached Search accessory button stays beside the dock and keeps the bar minimized on tap
 */
@Composable
fun PanelBottomNavBar(
    selectedTab: PanelTab,
    onTabSelected: (PanelTab) -> Unit,
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null,
    isMinimized: Boolean = false,
    labelMode: BottomNavLabelMode = BottomNavLabelMode.BELOW,
    useAnimateUiMotion: Boolean = false,
    onAccessoryClick: (() -> Unit)? = null,
    accessoryContentDescription: String = "Search"
) {
    if (!useAnimateUiMotion) {
        LegacyPanelBottomNavBar(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            modifier = modifier,
            glassState = glassState
        )
        return
    }

    val tokens = LocalGlassTokens.current
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary
    val selectedContentColor = if (tokens.isDark) {
        lerp(accent, tokens.textOnGlass, 0.35f)
    } else {
        lerp(accent, tokens.textOnGlass, 0.58f)
    }
    val unselectedContentColor = if (tokens.isDark) {
        lerp(tokens.subtextOnGlass, tokens.sheetTint.copy(alpha = 1f), 0.22f)
    } else {
        tokens.subtextOnGlass
    }

    val highlightSpringDp = rememberBottomNavHighlightSpring<Dp>()
    val highlightSpringFloat = rememberBottomNavHighlightSpring<Float>()
    val scrollSpringFloat = rememberBottomNavScrollSpring<Float>(visibilityThreshold = 0.002f)

    val triggerCounts = remember { mutableStateMapOf<PanelTab, Int>() }
    var accessoryTriggerCount by remember { mutableIntStateOf(0) }

    // Track per-tab measured x/width in px for ACTIVE_BESIDE mode
    val tabOffsetsPx = remember { mutableStateMapOf<PanelTab, Float>() }
    val tabWidthsPx = remember { mutableStateMapOf<PanelTab, Float>() }

    val hasAccessory = onAccessoryClick != null
    val tabCount = PanelTab.entries.size
    val idealExpandedWidth = (70.dp * tabCount) + 8.dp + if (hasAccessory) 10.dp + 68.dp else 0.dp
    val idealMinimizedWidth = (46.dp * tabCount) + 8.dp + if (hasAccessory) 10.dp + 56.dp else 0.dp

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val hasBoundedWidth = maxWidth != Dp.Infinity
        val rawExpandedScale = if (hasBoundedWidth) maxWidth / idealExpandedWidth else 1f
        val autoMinimize = hasBoundedWidth && labelMode == BottomNavLabelMode.BELOW && rawExpandedScale < 0.84f
        val effectiveMinimized = isMinimized || autoMinimize
        val scale = if (!hasBoundedWidth) {
            1f
        } else if (effectiveMinimized) {
            (maxWidth / idealMinimizedWidth).coerceIn(0.75f, 1f)
        } else {
            rawExpandedScale.coerceIn(0.84f, 1f)
        }

        val minProgress by animateFloatAsState(
            targetValue = if (effectiveMinimized) 1f else 0f,
            animationSpec = scrollSpringFloat,
            label = "bottomNavMinProgress"
        )
        val clampedMin = minProgress.coerceIn(0f, 1f)

        val labelAlphaSpec = if (reduceMotion) {
            snap()
        } else {
            tween<Float>(
                durationMillis = if (effectiveMinimized) {
                    PanelMotion.BottomNavLabelFadeOutMs
                } else {
                    PanelMotion.BottomNavLabelFadeInMs
                }
            )
        }
        val colorSpec = if (reduceMotion) {
            snap()
        } else {
            tween<Color>(durationMillis = PanelMotion.BottomNavColorTransitionMs)
        }

        val rowGap = 10.dp * scale
        val dockInnerPadding = 4.dp * scale
        val itemHeight = lerp(60.dp, 48.dp, clampedMin) * scale
        val dockMinHeight = lerp(68.dp, 56.dp, clampedMin) * scale
        val accessorySize = dockMinHeight
        val tabIconSize = 21.dp * scale
        val searchIconSize = 20.dp * scale
        val labelFontSize = (11f * scale).sp
        val labelLineHeight = (13f * scale).sp

        Row(
            horizontalArrangement = Arrangement.spacedBy(rowGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassBottomDock(
                glassState = glassState,
                wrapWidth = true,
                minHeight = dockMinHeight
            ) {
                Box(
                    modifier = Modifier
                        .padding(dockInnerPadding)
                        .height(itemHeight)
                        .clip(CapsuleShape)
                ) {
                    if (labelMode == BottomNavLabelMode.BELOW) {
                        val tabWidth = lerp(70.dp, 46.dp, clampedMin) * scale
                        val indicatorOffset by animateDpAsState(
                            targetValue = tabWidth * selectedTab.ordinal,
                            animationSpec = highlightSpringDp,
                            label = "tabIndicatorOffsetAnimateUi"
                        )

                        // Single gliding highlight pill handed from previous item to new item
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(tabWidth)
                                .fillMaxHeight()
                                .clip(CapsuleShape)
                                .background(accent.copy(alpha = if (tokens.isDark) 0.24f else 0.16f))
                                .border(
                                    tokens.borderWidth,
                                    accent.copy(alpha = if (tokens.isDark) 0.55f else 0.45f),
                                    CapsuleShape
                                )
                        )

                        Row(
                            modifier = Modifier.selectableGroup(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PanelTab.entries.forEach { tab ->
                                val isSelected = tab == selectedTab
                                val contentColor by animateColorAsState(
                                    targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                                    animationSpec = colorSpec,
                                    label = "tabColor_${tab.name}"
                                )
                                val labelAlpha by animateFloatAsState(
                                    targetValue = if (effectiveMinimized) 0f else 1f,
                                    animationSpec = labelAlphaSpec,
                                    label = "tabLabelAlpha_${tab.name}"
                                )
                                val interactionSource = remember { MutableInteractionSource() }
                                val labelOpen = (1f - clampedMin).coerceIn(0f, 1f)

                                Column(
                                    modifier = Modifier
                                        .width(tabWidth)
                                        .fillMaxHeight()
                                        .then(
                                            if (reduceMotion) Modifier
                                            else Modifier.nonGlassPress(interactionSource = interactionSource, pressedScale = 0.97f)
                                        )
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = tab.title
                                        }
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null,
                                            role = Role.Tab,
                                            onClick = {
                                                triggerCounts[tab] = (triggerCounts[tab] ?: 0) + 1
                                                onTabSelected(tab)
                                            }
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    AnimatedPanelTabIcon(
                                        tab = tab,
                                        triggerKey = triggerCounts[tab] ?: 0,
                                        tint = contentColor,
                                        size = tabIconSize
                                    )
                                    Spacer(modifier = Modifier.height(lerp(0.dp, 2.dp, labelOpen) * scale))
                                    // Full label height so iOS/Android glyph descenders never clip inside the capsule
                                    Box(
                                        modifier = Modifier
                                            .height(lerp(0.dp, 18.dp, labelOpen) * scale)
                                            .alpha(labelAlpha),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tab.title,
                                            color = contentColor,
                                            fontSize = labelFontSize,
                                            lineHeight = labelLineHeight,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            letterSpacing = (-0.2).sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                    // ACTIVE_BESIDE mode: only the selected item opens its label beside its icon
                    val targetOffsetPx = tabOffsetsPx[selectedTab] ?: 0f
                    val targetWidthPx = tabWidthsPx[selectedTab] ?: with(density) { 48.dp.toPx() }
                    val animatedOffsetPx by animateFloatAsState(
                        targetValue = targetOffsetPx,
                        animationSpec = highlightSpringFloat,
                        label = "tabBesideOffsetPx"
                    )
                    val animatedWidthPx by animateFloatAsState(
                        targetValue = targetWidthPx,
                        animationSpec = highlightSpringFloat,
                        label = "tabBesideWidthPx"
                    )

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                            .width(with(density) { animatedWidthPx.coerceAtLeast(0f).toDp() })
                            .fillMaxHeight()
                            .clip(CapsuleShape)
                            .background(accent.copy(alpha = if (tokens.isDark) 0.24f else 0.16f))
                            .border(
                                tokens.borderWidth,
                                accent.copy(alpha = if (tokens.isDark) 0.55f else 0.45f),
                                CapsuleShape
                            )
                    )

                    Row(
                        modifier = Modifier.selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PanelTab.entries.forEach { tab ->
                            val isSelected = tab == selectedTab
                            val contentColor by animateColorAsState(
                                targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                                animationSpec = colorSpec,
                                label = "tabBesideColor_${tab.name}"
                            )
                            val openTarget = if (isSelected && !effectiveMinimized) 1f else 0f
                            val openProgress by animateFloatAsState(
                                targetValue = openTarget,
                                animationSpec = highlightSpringFloat,
                                label = "tabBesideOpen_${tab.name}"
                            )
                            val clampedOpen = openProgress.coerceIn(0f, 1f)
                            val interactionSource = remember { MutableInteractionSource() }
                            val padX = lerp(0.dp, 12.dp, clampedOpen)

                            Row(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        tabOffsetsPx[tab] = coords.positionInParent().x
                                        tabWidthsPx[tab] = coords.size.width.toFloat()
                                    }
                                    .height(itemHeight)
                                    .defaultMinSize(minWidth = 48.dp)
                                    .then(
                                        if (reduceMotion) Modifier
                                        else Modifier.nonGlassPress(interactionSource = interactionSource, pressedScale = 0.97f)
                                    )
                                    .semantics {
                                        selected = isSelected
                                        contentDescription = tab.title
                                    }
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = {
                                            triggerCounts[tab] = (triggerCounts[tab] ?: 0) + 1
                                            onTabSelected(tab)
                                        }
                                    )
                                    .padding(horizontal = padX),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                AnimatedPanelTabIcon(
                                    tab = tab,
                                    triggerKey = triggerCounts[tab] ?: 0,
                                    tint = contentColor,
                                    size = tabIconSize
                                )
                                if (clampedOpen > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = lerp(0.dp, 6.dp, clampedOpen))
                                            .width(lerp(0.dp, 54.dp, clampedOpen))
                                            .alpha(clampedOpen),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = tab.title,
                                            color = contentColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (onAccessoryClick != null) {
            val accInteraction = remember { MutableInteractionSource() }
            GlassSurface(
                modifier = Modifier
                    .size(accessorySize)
                    .then(
                        if (reduceMotion) Modifier
                        else Modifier.nonGlassPress(interactionSource = accInteraction, pressedScale = 0.94f)
                    )
                    .semantics { contentDescription = accessoryContentDescription }
                    .clickable(
                        interactionSource = accInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            accessoryTriggerCount++
                            onAccessoryClick()
                        }
                    ),
                shape = CapsuleShape,
                style = GlassStyle.SHEET,
                context = GlassSurfaceContext.STANDARD,
                glassState = glassState,
                isHoveredOrFocused = true
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedSearchIcon(
                        triggerKey = accessoryTriggerCount,
                        tint = unselectedContentColor,
                        modifier = Modifier.size(searchIconSize)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun AnimatedPanelTabIcon(
    tab: PanelTab,
    triggerKey: Int,
    tint: Color,
    size: Dp = 21.dp
) {
    val iconModifier = Modifier.size(size)
    when (tab) {
        PanelTab.LIBRARY -> AnimatedLibraryIcon(triggerKey = triggerKey, tint = tint, modifier = iconModifier)
        PanelTab.UPDATES -> AnimatedUpdatesIcon(triggerKey = triggerKey, tint = tint, modifier = iconModifier)
        PanelTab.BROWSE -> AnimatedBrowseIcon(triggerKey = triggerKey, tint = tint, modifier = iconModifier)
        PanelTab.MORE -> AnimatedMoreIcon(triggerKey = triggerKey, tint = tint, modifier = iconModifier)
    }
}

@Composable
private fun LegacyPanelBottomNavBar(
    selectedTab: PanelTab,
    onTabSelected: (PanelTab) -> Unit,
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null
) {
    val tokens = LocalGlassTokens.current
    val reduceMotion = LocalReduceMotion.current
    val isCompactVertical = LocalDensity.current.fontScale >= 1.5f
    val accent = MaterialTheme.colorScheme.primary
    val selectedContentColor = if (tokens.isDark) {
        lerp(accent, tokens.textOnGlass, 0.35f)
    } else {
        lerp(accent, tokens.textOnGlass, 0.58f)
    }
    val unselectedContentColor = if (tokens.isDark) {
        lerp(tokens.subtextOnGlass, tokens.sheetTint.copy(alpha = 1f), 0.22f)
    } else {
        tokens.subtextOnGlass
    }

    GlassBottomDock(
        modifier = modifier,
        glassState = glassState
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val tabCount = PanelTab.entries.size
            val tabWidth = maxWidth / tabCount
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedTab.ordinal,
                animationSpec = rememberTabIndicatorSpring(),
                label = "tabIndicatorOffset"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(CapsuleShape)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(CapsuleShape)
                        .background(accent.copy(alpha = if (tokens.isDark) 0.24f else 0.16f))
                        .border(
                            tokens.borderWidth,
                            accent.copy(alpha = if (tokens.isDark) 0.55f else 0.45f),
                            CapsuleShape
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PanelTab.entries.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val contentColor = if (isSelected) selectedContentColor else unselectedContentColor
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .then(
                                    if (reduceMotion) Modifier
                                    else Modifier.glassPress(interactionSource = interactionSource, pressedScale = tokens.floatingPressScale)
                                )
                                .semantics { selected = isSelected }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onTabSelected(tab) }
                                )
                                .padding(horizontal = 2.dp, vertical = if (isCompactVertical) 2.dp else 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(if (isSelected) 22.dp else 20.dp)
                            )
                            Spacer(modifier = Modifier.height(if (isCompactVertical) 1.dp else 3.dp))
                            Text(
                                text = tab.title,
                                color = contentColor,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = (-0.2).sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun PanelBottomNavBarPreview() {
    PanelTheme {
        PanelBottomNavBar(
            selectedTab = PanelTab.LIBRARY,
            onTabSelected = {},
            useAnimateUiMotion = true,
            onAccessoryClick = {}
        )
    }
}
