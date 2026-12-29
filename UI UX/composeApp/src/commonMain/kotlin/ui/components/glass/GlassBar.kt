package ui.components.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ui.glass.GlassQuality
import ui.glass.GlassSurfaceContext
import ui.glass.PanelGlassState
import ui.theme.CapsuleShape
import ui.theme.LocalGlassTokens

/**
 * Standardized rounded-rectangle Glass Top Bar.
 */
@Composable
fun GlassTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null,
    context: GlassSurfaceContext = GlassSurfaceContext.STANDARD,
    forcedQuality: GlassQuality? = null,
    shape: Shape = LocalGlassTokens.current.shapeMd,
    backContentDescription: String = "Back",
    trailingActions: @Composable RowScope.() -> Unit = {}
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = shape,
        style = GlassStyle.REGULAR,
        context = context,
        glassState = glassState,
        forcedQuality = forcedQuality
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBack != null) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = backContentDescription,
                    onClick = onBack,
                    style = GlassStyle.CLEAR,
                    backdropHint = GlassBackdropHint.AUTO,
                    glassState = null,
                    forcedQuality = GlassQuality.BALANCED
                )
            }
            Text(
                text = title,
                color = tokens.textOnGlass,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = if (onBack == null) 8.dp else 0.dp)
                    .semantics { heading() }
            )
            trailingActions()
        }
    }
}

/**
 * Floating bottom navigation dock.
 * This is the ONLY component in the design system that uses [CapsuleShape].
 */
@Composable
fun GlassBottomDock(
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null,
    forcedQuality: GlassQuality? = null,
    wrapWidth: Boolean = false,
    minHeight: Dp = 64.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val widthModifier = if (wrapWidth) Modifier.wrapContentWidth() else Modifier.fillMaxWidth()
    Box(modifier = modifier) {
        GlassSurface(
            modifier = widthModifier
                .heightIn(min = minHeight),
            shape = CapsuleShape,
            style = GlassStyle.SHEET,
            context = GlassSurfaceContext.STANDARD,
            glassState = glassState,
            isHoveredOrFocused = true,
            forcedQuality = forcedQuality
        ) {
            Box(
                modifier = widthModifier
                    .defaultMinSize(minHeight = minHeight),
                contentAlignment = Alignment.Center,
                content = content
            )
        }
    }
}
