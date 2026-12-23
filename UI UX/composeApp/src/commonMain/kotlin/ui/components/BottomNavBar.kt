package ui.components

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.components.glass.GlassBottomDock
import ui.glass.PanelGlassState
import ui.glass.glassPress
import ui.motion.rememberTabIndicatorSpring
import ui.theme.CapsuleShape
import ui.theme.LocalGlassTokens
import ui.theme.LocalReduceMotion
import ui.theme.PanelTheme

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
 * Floating Liquid Glass capsule dock navigation bar.
 * Features:
 * - Liquid glass lens body with edge refraction rim
 * - Sliding glass lens indicator moving between tabs with a no-overshoot spring
 * - Gentle swell press feedback (~1.04)
 * - Flat ElectricBlue accent, no gradient slop
 */
@Composable
fun PanelBottomNavBar(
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
                // Sliding Glass Lens Indicator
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

                // Tab items row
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
            onTabSelected = {}
        )
    }
}
