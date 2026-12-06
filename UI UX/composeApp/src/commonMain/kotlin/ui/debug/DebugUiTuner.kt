package ui.debug

import androidx.compose.runtime.staticCompositionLocalOf
import core.platform.BuildEnvironment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Live UI tuning parameters for Debug builds.
 * In Release builds (`BuildEnvironment.isDebug == false`), [DebugUiTunerState] keeps these at defaults.
 */
data class DebugUiTuning(
    val buttonMinHeightDp: Float = DEFAULT_BUTTON_MIN_HEIGHT_DP,
    val buttonHorizontalPaddingDp: Float = DEFAULT_BUTTON_H_PADDING_DP,
    val buttonVerticalPaddingDp: Float = DEFAULT_BUTTON_V_PADDING_DP,
    val chipHorizontalPaddingDp: Float = DEFAULT_CHIP_H_PADDING_DP,
    val chipVerticalPaddingDp: Float = DEFAULT_CHIP_V_PADDING_DP,
    val cornerRadiusScale: Float = 1.0f,
    val spacingScale: Float = 1.0f,
    val glassTintScale: Float = 1.0f,
    val glassBorderScale: Float = 1.0f,
    val showFpsOverlay: Boolean = false
) {
    fun clamped(): DebugUiTuning = copy(
        buttonMinHeightDp = buttonMinHeightDp.coerceIn(40f, 56f),
        buttonHorizontalPaddingDp = buttonHorizontalPaddingDp.coerceIn(12f, 32f),
        buttonVerticalPaddingDp = buttonVerticalPaddingDp.coerceIn(6f, 20f),
        chipHorizontalPaddingDp = chipHorizontalPaddingDp.coerceIn(8f, 24f),
        chipVerticalPaddingDp = chipVerticalPaddingDp.coerceIn(4f, 16f),
        cornerRadiusScale = cornerRadiusScale.coerceIn(0.5f, 1.5f),
        spacingScale = spacingScale.coerceIn(0.75f, 1.25f),
        glassTintScale = glassTintScale.coerceIn(0.5f, 1.5f),
        glassBorderScale = glassBorderScale.coerceIn(0.5f, 1.5f)
    )

    companion object {
        const val DEFAULT_BUTTON_MIN_HEIGHT_DP = 48f
        const val DEFAULT_BUTTON_H_PADDING_DP = 20f
        const val DEFAULT_BUTTON_V_PADDING_DP = 12f
        const val DEFAULT_CHIP_H_PADDING_DP = 12f
        const val DEFAULT_CHIP_V_PADDING_DP = 8f
    }
}

/**
 * Holds live [DebugUiTuning] state for Debug builds.
 */
object DebugUiTunerState {
    private val _tuning = MutableStateFlow(DebugUiTuning())
    val tuning: StateFlow<DebugUiTuning> = _tuning.asStateFlow()

    fun update(
        isDebugEnabled: Boolean = BuildEnvironment.isDebug,
        transform: (DebugUiTuning) -> DebugUiTuning
    ) {
        if (!isDebugEnabled) return
        _tuning.update { current -> transform(current).clamped() }
    }

    fun reset(isDebugEnabled: Boolean = BuildEnvironment.isDebug) {
        if (!isDebugEnabled) return
        _tuning.value = DebugUiTuning()
    }

    fun exportSummary(current: DebugUiTuning = _tuning.value): String {
        fun fmt(value: Float): String {
            val rounded = (value * 100f).roundToInt() / 100f
            return rounded.toString()
        }
        return buildString {
            appendLine("// Dokuha Debug UI Tuner Values")
            appendLine("buttonMinHeight = ${fmt(current.buttonMinHeightDp)}.dp")
            appendLine(
                "buttonPadding = PaddingValues(horizontal = ${fmt(current.buttonHorizontalPaddingDp)}.dp, " +
                    "vertical = ${fmt(current.buttonVerticalPaddingDp)}.dp)"
            )
            appendLine(
                "chipPadding = PaddingValues(horizontal = ${fmt(current.chipHorizontalPaddingDp)}.dp, " +
                    "vertical = ${fmt(current.chipVerticalPaddingDp)}.dp)"
            )
            appendLine("cornerRadiusScale = ${fmt(current.cornerRadiusScale)}f")
            appendLine("spacingScale = ${fmt(current.spacingScale)}f")
            appendLine("glassTintScale = ${fmt(current.glassTintScale)}f")
            append("glassBorderScale = ${fmt(current.glassBorderScale)}f")
        }
    }
}

val LocalDebugUiTuning = staticCompositionLocalOf { DebugUiTuning() }
