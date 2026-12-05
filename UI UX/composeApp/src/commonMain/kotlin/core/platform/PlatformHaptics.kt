package core.platform

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role
import ui.theme.LocalHapticsEnabled

interface PlatformHaptics {
    fun performLongPress()
}

val LocalPlatformHaptics = staticCompositionLocalOf<PlatformHaptics?> { null }

@Composable
expect fun rememberPlatformHaptics(): PlatformHaptics

/**
 * Shared long-press modifier that triggers platform haptic feedback once per long-press
 * when the in-app Haptics setting ([LocalHapticsEnabled]) and system haptics are enabled.
 * Falls back to a normal [clickable] when [onLongClick] is null.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.hapticLongClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClickLabel: String? = null,
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = null,
    useLocalIndicationWhenNull: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val resolvedInteraction = interactionSource ?: remember { MutableInteractionSource() }
    val resolvedIndication = if (indication == null && useLocalIndicationWhenNull) {
        LocalIndication.current
    } else {
        indication
    }
    if (onLongClick == null) {
        Modifier.clickable(
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            interactionSource = resolvedInteraction,
            indication = resolvedIndication,
            onClick = onClick
        )
    } else {
        val hapticsEnabled = LocalHapticsEnabled.current
        val overrideHaptics = LocalPlatformHaptics.current
        val platformHaptics = overrideHaptics ?: rememberPlatformHaptics()
        Modifier.combinedClickable(
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onLongClickLabel = onLongClickLabel,
            interactionSource = resolvedInteraction,
            indication = resolvedIndication,
            onLongClick = {
                if (hapticsEnabled) {
                    platformHaptics.performLongPress()
                }
                onLongClick()
            },
            onClick = onClick
        )
    }
}
