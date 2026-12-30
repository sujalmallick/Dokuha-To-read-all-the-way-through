package ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassQuality
import ui.glass.GlassSurfaceContext
import ui.glass.glassPress
import ui.theme.GlassBorder
import ui.theme.LocalGlassTokens
import ui.theme.LocalReduceMotion

/**
 * Shared shimmer brush backed by a single [rememberInfiniteTransition].
 * Falls back to a static [SolidColor] when [LocalReduceMotion] is enabled.
 */
@Composable
fun rememberPanelShimmerBrush(): Brush {
    val reduceMotion = LocalReduceMotion.current
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    if (reduceMotion) {
        return remember(baseColor) { SolidColor(baseColor.copy(alpha = 0.6f)) }
    }

    val transition = rememberInfiniteTransition(label = "panelShimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "panelShimmerOffset"
    )
    return Brush.linearGradient(
        colors = listOf(
            baseColor.copy(alpha = 0.42f),
            baseColor.copy(alpha = 0.82f),
            baseColor.copy(alpha = 0.42f)
        ),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 160f)
    )
}

/**
 * Single placeholder row matching list/card proportions.
 * Pass a shared [shimmerBrush] from [PanelSkeletonCard] so rows animate in sync on one transition.
 */
@Composable
fun PanelSkeletonRow(
    shimmerBrush: Brush,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(shimmerBrush)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(shimmerBrush)
            )
        }
    }
}

/**
 * Glass card containing [rowCount] shimmer rows driven by a single shared animation transition.
 */
@Composable
fun PanelSkeletonCard(
    modifier: Modifier = Modifier,
    rowCount: Int = 3
) {
    val shimmerBrush = rememberPanelShimmerBrush()
    val shape = RoundedCornerShape(18.dp)
    val tokens = LocalGlassTokens.current

    GlassSurface(
        shape = shape,
        style = GlassStyle.REGULAR,
        context = GlassSurfaceContext.STANDARD,
        forcedQuality = GlassQuality.BALANCED,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            repeat(rowCount.coerceAtLeast(1)) { idx ->
                PanelSkeletonRow(shimmerBrush = shimmerBrush)
                if (idx < rowCount - 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

/**
 * Reusable empty-state view inside a subtle glass frame with optional primary action button.
 */
@Composable
fun PanelEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(18.dp)
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.regularTint)
            .border(1.dp, GlassBorder, shape)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.subtextOnGlass,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textOnGlass,
                textAlign = TextAlign.Center
            )
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.subtextOnGlass,
                    textAlign = TextAlign.Center
                )
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                PanelStateActionButton(
                    label = actionLabel,
                    accentColor = primary,
                    onClick = onAction
                )
            }
        }
    }
}

/**
 * Reusable error-state view with Retry CTA (`48.dp` minimum touch target).
 */
@Composable
fun PanelErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    retryLabel: String = "Retry",
    onRetry: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(18.dp)
    val errorColor = MaterialTheme.colorScheme.error

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.regularTint)
            .border(1.dp, errorColor.copy(alpha = 0.35f), shape)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = errorColor,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textOnGlass,
                textAlign = TextAlign.Center
            )
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.subtextOnGlass,
                    textAlign = TextAlign.Center
                )
            }
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(4.dp))
                PanelStateActionButton(
                    label = retryLabel,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = onRetry
                )
            }
        }
    }
}

@Composable
private fun PanelStateActionButton(
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 96.dp, minHeight = 48.dp)
            .clip(shape)
            .glassPress(interactionSource)
            .background(accentColor.copy(alpha = 0.16f))
            .border(1.dp, accentColor.copy(alpha = 0.45f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = accentColor
        )
    }
}
