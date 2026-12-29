package ui.screens.splash

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import data.settings.AppLogoStyle
import data.settings.SettingsRepository
import data.settings.SplashMotionStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import panelreader.composeapp.generated.resources.Res
import panelreader.composeapp.generated.resources.logo_classic
import panelreader.composeapp.generated.resources.logo_glassmorphic
import ui.components.LiquidGlassEnding
import ui.components.LiquidGlassLogo
import ui.components.LiquidGlassLogoColor
import ui.screens.maintab.MainTabScreen
import ui.screens.welcome.WelcomeScreen
import ui.theme.GlassBorder
import ui.theme.LocalReduceMotion
import ui.theme.SubtextOnDarkScrim
import ui.theme.TextOnDarkScrim

private val SplashBackground = Color(0xFF080808)
private val WordmarkColor = Color(0xFFEBE6E2)
private val KanjiColor = Color(0x80FFFFFF)

internal val SplashFormats = listOf(
    "manhua",
    "manhwa",
    "manga",
    "comic",
    "novel"
)

/**
 * Computes the splash halo ring radius relative to the rendered logo box size so the ring
 * frames the logo cleanly on portrait, landscape, compact, and tablet screens without
 * clipping through the wordmark.
 */
internal fun computeSplashHaloRadius(
    logoSizePx: Float,
    minViewportDimPx: Float
): Float {
    val proportional = logoSizePx * 0.54f
    val maxAllowed = minViewportDimPx * 0.34f
    return minOf(proportional, maxAllowed).coerceAtLeast(1f)
}

class SplashScreen(
    private val motionStyle: SplashMotionStyle? = null,
    private val logoStyle: AppLogoStyle? = null,
    private val isPreview: Boolean = false
) : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository: SettingsRepository = koinInject()
        var replayKey by remember { mutableIntStateOf(0) }

        Box(modifier = Modifier.fillMaxSize()) {
            key(replayKey) {
                SplashScreenContent(
                    logoStyle = logoStyle,
                    motionStyle = motionStyle,
                    autoFinish = !isPreview,
                    onFinished = {
                        val isOnboarded = runCatching { settingsRepository.isOnboardingCompleted.value }.getOrDefault(false)
                        if (navigator.size > 1) {
                            navigator.pop()
                        } else if (isOnboarded) {
                            navigator.replaceAll(MainTabScreen())
                        } else {
                            navigator.replaceAll(WelcomeScreen())
                        }
                    }
                )
            }

            if (isPreview) {
                // Floating top controls: Close and Replay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, GlassBorder, CircleShape)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { navigator.pop() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Preview",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, GlassBorder, CircleShape)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { replayKey++ },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Replay Preview",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Multi-concept Dokuha Splash Screen with silky smooth logo entrance,
 * expanding typography, rotating format tagline (MANHWA / MANHUA / MANGA / COMIC / WEBNOVEL),
 * and 6 custom motion styles that adapt cleanly to both fullscreen and compact preview cards.
 */
@Composable
fun SplashScreenContent(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    logoStyle: AppLogoStyle? = null,
    motionStyle: SplashMotionStyle? = null,
    autoFinish: Boolean = true
) {
    val settingsRepo: SettingsRepository? = runCatching { koinInject<SettingsRepository>() }.getOrNull()
    val currentSelectedStyle by (settingsRepo?.appLogoStyle ?: remember { MutableStateFlow(AppLogoStyle.GLASSMORPHIC) }).collectAsState()
    val currentSelectedMotion by (settingsRepo?.splashMotionStyle ?: remember { MutableStateFlow(SplashMotionStyle.LUNAR_SILVER_GLOW) }).collectAsState()
    val activeStyle = logoStyle ?: currentSelectedStyle
    val activeMotion = motionStyle ?: currentSelectedMotion
    val reduceMotion = LocalReduceMotion.current

    var hasFinished by rememberSaveable { mutableStateOf(false) }
    val safeFinish: () -> Unit = remember(onFinished) {
        {
            if (!hasFinished) {
                hasFinished = true
                onFinished()
            }
        }
    }

    // Logo entrance animatables
    val logoAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.78f) }
    val glowIntensity = remember { Animatable(if (reduceMotion) 0.35f else 0f) }
    val glowScale = remember { Animatable(if (reduceMotion) 1.0f else 0.72f) }

    // Typography animatables
    val wordmarkAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val wordmarkOffsetYDp = remember { Animatable(if (reduceMotion) 0f else 16f) }
    val wordmarkSpacing = remember { Animatable(if (reduceMotion) 9f else 3.5f) }
    val kanjiAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val formatAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var formatIndex by rememberSaveable { mutableIntStateOf(0) }
    var hasStartedTimeline by rememberSaveable { mutableStateOf(false) }

    // Specialized motion animatables
    val sliceProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val sliceShine = remember { Animatable(if (reduceMotion) 0.2f else 0f) }
    val sliceFlash = remember { Animatable(0f) }
    val inkRipple = remember { Animatable(if (reduceMotion) 0.7f else 0f) }
    val prismAngle = remember { Animatable(0f) }

    // Breathing motion for background ribbon curves (disabled when reduceMotion is active)
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_breathe")
    val animatedRibbonBreathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (reduceMotion) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ribbon_breathe"
    )
    val ribbonBreathe = if (reduceMotion) 0f else animatedRibbonBreathe

    val logoPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (reduceMotion) 1f else 1.022f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )

    // Rotate manhua -> manhwa -> manga -> comic -> novel (~360ms per word, ends on novel)
    LaunchedEffect(autoFinish) {
        if (autoFinish) {
            while (formatIndex < SplashFormats.lastIndex && !hasFinished) {
                delay(360L)
                if (!hasFinished && formatIndex < SplashFormats.lastIndex) {
                    formatIndex++
                }
            }
            if (hasFinished && formatIndex != SplashFormats.lastIndex) {
                formatIndex = SplashFormats.lastIndex
            }
        } else {
            while (true) {
                delay(750L)
                formatIndex = (formatIndex + 1) % SplashFormats.size
            }
        }
    }

    // Choreograph the active concept timeline
    val initialMotion = remember { activeMotion }
    val initialReduceMotion = remember { reduceMotion }
    LaunchedEffect(Unit) {
        if (hasStartedTimeline) {
            logoAlpha.snapTo(1f)
            logoScale.snapTo(1f)
            glowIntensity.snapTo(0.32f)
            wordmarkAlpha.snapTo(1f)
            wordmarkOffsetYDp.snapTo(0f)
            wordmarkSpacing.snapTo(9f)
            kanjiAlpha.snapTo(1f)
            formatAlpha.snapTo(1f)
            if (autoFinish && !hasFinished) {
                var waitedMs = 0L
                while (formatIndex < SplashFormats.lastIndex && !hasFinished && waitedMs < 3_000L) {
                    delay(40L)
                    waitedMs += 40L
                }
                if (!hasFinished && waitedMs < 2_600L) {
                    delay(320L)
                }
                safeFinish()
            }
            return@LaunchedEffect
        }
        hasStartedTimeline = true

        if (initialReduceMotion) {
            logoAlpha.snapTo(1f)
            logoScale.snapTo(1f)
            glowIntensity.snapTo(0.35f)
            glowScale.snapTo(1f)
            wordmarkAlpha.snapTo(1f)
            wordmarkOffsetYDp.snapTo(0f)
            wordmarkSpacing.snapTo(9f)
            kanjiAlpha.snapTo(1f)
            formatAlpha.snapTo(1f)
            if (autoFinish) {
                delay(750L)
                safeFinish()
            }
            return@LaunchedEffect
        }

        // Brief settle so entrance plays visibly after native OS launch fade
        delay(40)

        // 1. Logo entrance with smooth scale settle
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1f, animationSpec = tween(720, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        }

        when (initialMotion) {
            SplashMotionStyle.LUNAR_SILVER_GLOW -> {
                // Concept 5: Lunar Silver Glow with expanding bloom then soft resting aura
                launch {
                    launch {
                        glowIntensity.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
                    }
                    glowScale.animateTo(1.12f, animationSpec = tween(800, easing = FastOutSlowInEasing))
                    delay(350)
                    launch {
                        glowIntensity.animateTo(
                            0.28f,
                            animationSpec = tween(900, easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f))
                        )
                    }
                    launch {
                        glowScale.animateTo(
                            0.88f,
                            animationSpec = tween(900, easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f))
                        )
                    }
                }
            }
            SplashMotionStyle.MANGA_RAZOR_SLICE -> {
                // Concept 2: Katana slice across screen with center flash and silver edge gleam
                launch {
                    glowIntensity.animateTo(0.95f, animationSpec = tween(550, easing = FastOutSlowInEasing))
                }
                launch {
                    sliceProgress.animateTo(1f, animationSpec = tween(680, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
                }
                launch {
                    sliceShine.animateTo(1f, animationSpec = tween(420, easing = LinearEasing))
                    launch {
                        sliceFlash.animateTo(1f, animationSpec = tween(160, easing = FastOutSlowInEasing))
                        sliceFlash.animateTo(0f, animationSpec = tween(480, easing = FastOutSlowInEasing))
                    }
                    sliceShine.animateTo(0.22f, animationSpec = tween(520, easing = FastOutSlowInEasing))
                }
            }
            SplashMotionStyle.INK_DROP -> {
                // Concept 3: Sumi-e ink drop expansion with visible ring aura
                launch {
                    inkRipple.animateTo(1f, animationSpec = tween(1500, easing = FastOutSlowInEasing))
                }
                launch {
                    glowIntensity.animateTo(0.85f, animationSpec = tween(750, easing = FastOutSlowInEasing))
                    delay(500)
                    glowIntensity.animateTo(0.38f, animationSpec = tween(900, easing = FastOutSlowInEasing))
                }
            }
            SplashMotionStyle.DIMENSIONAL_GLASS -> {
                // Concept 4: Orbiting prismatic lens flare and spectral halo
                launch {
                    glowIntensity.animateTo(1f, animationSpec = tween(800, easing = FastOutSlowInEasing))
                }
                launch {
                    prismAngle.animateTo(360f, animationSpec = tween(2500, easing = LinearEasing))
                }
            }
            SplashMotionStyle.AMBIENT_RIBBON -> {
                // Concept 1: Breathing architectural ribbons & soft backlight
                launch {
                    glowIntensity.animateTo(1f, animationSpec = tween(850, easing = FastOutSlowInEasing))
                }
            }
            SplashMotionStyle.LIQUID_GLASS -> {
                // Concept 6: Ambient backlight beneath 3D LiquidGlassLogo
                launch {
                    glowIntensity.animateTo(0.85f, animationSpec = tween(850, easing = FastOutSlowInEasing))
                }
            }
        }

        // 2. Wordmark reveal with expanding letter spacing (dp-scaled vertical settle)
        launch {
            delay(260)
            launch {
                wordmarkAlpha.animateTo(1f, animationSpec = tween(460, easing = FastOutSlowInEasing))
            }
            launch {
                wordmarkOffsetYDp.animateTo(0f, animationSpec = tween(460, easing = FastOutSlowInEasing))
            }
            launch {
                wordmarkSpacing.animateTo(9f, animationSpec = tween(560, easing = FastOutSlowInEasing))
            }
        }

        // 3. Kanji + rotating format label reveal (format label visible immediately for all 5 words)
        launch {
            delay(420)
            kanjiAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            formatAlpha.animateTo(1f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        }

        // 4. Auto-transition only after all 5 words complete and settle (bounded by hard timeout)
        if (autoFinish) {
            var waitedMs = 0L
            while (formatIndex < SplashFormats.lastIndex && !hasFinished && waitedMs < 3_000L) {
                delay(40L)
                waitedMs += 40L
            }
            if (!hasFinished && waitedMs < 2_600L) {
                delay(320L)
            }
            safeFinish()
        }
    }

    var rootPosInRoot by remember { mutableStateOf(Offset.Zero) }
    var measuredLogoCenter by remember { mutableStateOf<Offset?>(null) }
    var measuredLogoSizePx by remember { mutableStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SplashBackground)
            .onGloballyPositioned { coords ->
                rootPosInRoot = coords.positionInRoot()
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = safeFinish
            )
    ) {
        val isCompact = maxHeight < 420.dp
        val logoSize = if (isCompact) {
            (maxHeight * 0.34f).coerceIn(52.dp, 88.dp)
        } else {
            156.dp
        }
        val logoSizeFallbackPx = with(LocalDensity.current) { logoSize.toPx() }
        val wordmarkGap = if (isCompact) 20.dp else 32.dp
        val kanjiGap = if (isCompact) 4.dp else 8.dp
        val wordmarkFontSize = if (isCompact) 13.sp else 20.sp
        val kanjiFontSize = if (isCompact) 9.sp else 11.sp
        val letterSpacingSp = if (isCompact) {
            (wordmarkSpacing.value * 0.65f).sp
        } else {
            wordmarkSpacing.value.sp
        }
        val kanjiLetterSpacingSp = if (isCompact) 3.sp else 4.sp

        // Canvas background rendering anchored directly to the measured logo center across all orientations
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val center = measuredLogoCenter ?: Offset(w * 0.5f, h * if (isCompact) 0.36f else 0.44f)
            val radiusBase = minOf(w, h)
            val effectiveLogoPx = if (measuredLogoSizePx > 0f) measuredLogoSizePx else logoSizeFallbackPx
            val ringRadius = computeSplashHaloRadius(effectiveLogoPx, radiusBase)

            when (activeMotion) {
                SplashMotionStyle.LUNAR_SILVER_GLOW -> {
                    // Concept 5: Lunar Silver Glow (softened bloom + logo-anchored concentric rings)
                    val currentGlow = glowIntensity.value
                    val currentScale = glowScale.value
                    if (currentGlow > 0f) {
                        val baseRadius = (ringRadius * 2.15f * currentScale).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFE2E8F0).copy(alpha = 0.36f * currentGlow),
                                    Color(0xFF94A3B8).copy(alpha = 0.20f * currentGlow),
                                    Color(0xFF475569).copy(alpha = 0.08f * currentGlow),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = baseRadius
                            ),
                            radius = baseRadius,
                            center = center
                        )

                        drawCircle(
                            color = Color(0xFFE2E8F0).copy(alpha = 0.26f * currentGlow),
                            radius = (ringRadius * currentScale).coerceAtLeast(1f),
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )

                        drawCircle(
                            color = Color(0xFF94A3B8).copy(alpha = 0.12f * currentGlow),
                            radius = (ringRadius * 1.12f * currentScale).coerceAtLeast(1f),
                            center = center,
                            style = Stroke(width = 0.75.dp.toPx())
                        )
                    }
                }
                SplashMotionStyle.MANGA_RAZOR_SLICE -> {
                    // Concept 2: Manga Razor Slice with impact flash & silver gleam
                    val progress = sliceProgress.value
                    val shine = sliceShine.value
                    val flash = sliceFlash.value

                    if (glowIntensity.value > 0f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF334155).copy(alpha = 0.55f * glowIntensity.value),
                                    Color(0xFF1E293B).copy(alpha = 0.25f * glowIntensity.value),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = (radiusBase * 0.62f).coerceAtLeast(1f)
                            ),
                            radius = (radiusBase * 0.62f).coerceAtLeast(1f),
                            center = center
                        )
                    }

                    if (flash > 0f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f * flash),
                                    Color(0xFF93C5FD).copy(alpha = 0.25f * flash),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = (radiusBase * 0.45f * (0.6f + 0.4f * flash)).coerceAtLeast(1f)
                            ),
                            radius = (radiusBase * 0.45f).coerceAtLeast(1f),
                            center = center
                        )
                    }

                    val startX = w * 1.12f
                    val startY = h * 0.12f
                    val endX = -w * 0.12f
                    val endY = h * 0.78f
                    val currentCutX = startX + (endX - startX) * progress
                    val currentCutY = startY + (endY - startY) * progress

                    if (progress > 0.01f && shine > 0.01f) {
                        // Soft outer steel aura
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF94A3B8).copy(alpha = 0.45f * shine),
                                    Color(0xFFE2E8F0).copy(alpha = 0.55f * shine),
                                    Color.Transparent
                                ),
                                start = Offset(startX, startY),
                                end = Offset(currentCutX, currentCutY)
                            ),
                            start = Offset(startX, startY),
                            end = Offset(currentCutX, currentCutY),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Sharp silver katana edge
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFE2E8F0).copy(alpha = 0.92f * shine),
                                    Color.White.copy(alpha = shine),
                                    Color(0xFFCBD5E1).copy(alpha = 0.80f * shine),
                                    Color.Transparent
                                ),
                                start = Offset(startX, startY),
                                end = Offset(currentCutX, currentCutY)
                            ),
                            start = Offset(startX, startY),
                            end = Offset(currentCutX, currentCutY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                SplashMotionStyle.INK_DROP -> {
                    // Concept 3: Sumi-e Ink Drop Expansion + core bloom
                    val glow = glowIntensity.value
                    if (glow > 0f) {
                        val inkCoreRadius = (radiusBase * 0.58f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF3F3F46).copy(alpha = 0.58f * glow),
                                    Color(0xFF27272A).copy(alpha = 0.32f * glow),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = inkCoreRadius
                            ),
                            radius = inkCoreRadius,
                            center = center
                        )
                    }

                    val ripple = inkRipple.value
                    if (ripple > 0f) {
                        val ringAlpha = (1f - ripple * 0.72f).coerceIn(0f, 1f)
                        val r1 = (radiusBase * 0.24f * (0.4f + ripple)).coerceAtLeast(1f)
                        val r2 = (radiusBase * 0.42f * (0.3f + ripple)).coerceAtLeast(1f)
                        val r3 = (radiusBase * 0.62f * (0.2f + ripple)).coerceAtLeast(1f)

                        drawCircle(
                            color = Color(0xFF3F3F46).copy(alpha = 0.30f * ringAlpha),
                            radius = r1,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFFA1A1AA).copy(alpha = 0.28f * ringAlpha),
                            radius = r1,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFF27272A).copy(alpha = 0.24f * ringAlpha),
                            radius = r2,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFF71717A).copy(alpha = 0.22f * ringAlpha),
                            radius = r2,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFF52525B).copy(alpha = 0.16f * ringAlpha),
                            radius = r3,
                            center = center,
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }
                }
                SplashMotionStyle.DIMENSIONAL_GLASS -> {
                    // Concept 4: Rotating Prism Flare and Chromatic Dispersion Halo
                    val currentGlow = glowIntensity.value
                    val angle = prismAngle.value
                    if (currentGlow > 0f) {
                        val flareRadius = (radiusBase * 0.68f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF38BDF8).copy(alpha = 0.32f * currentGlow),
                                    Color(0xFFA855F7).copy(alpha = 0.24f * currentGlow),
                                    Color(0xFF0F172A).copy(alpha = 0.12f * currentGlow),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = flareRadius
                            ),
                            radius = flareRadius,
                            center = center
                        )

                        // Horizontal anamorphic optical streak
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF38BDF8).copy(alpha = 0.35f * currentGlow),
                                    Color.White.copy(alpha = 0.45f * currentGlow),
                                    Color(0xFFA855F7).copy(alpha = 0.35f * currentGlow),
                                    Color.Transparent
                                ),
                                startX = w * 0.08f,
                                endX = w * 0.92f
                            ),
                            start = Offset(w * 0.08f, center.y),
                            end = Offset(w * 0.92f, center.y),
                            strokeWidth = 1.5.dp.toPx()
                        )

                        rotate(degrees = angle, pivot = center) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFF38BDF8).copy(alpha = 0.55f * currentGlow),
                                        Color(0xFFA855F7).copy(alpha = 0.45f * currentGlow),
                                        Color(0xFFF43F5E).copy(alpha = 0.38f * currentGlow),
                                        Color(0xFF22D3EE).copy(alpha = 0.45f * currentGlow),
                                        Color(0xFF38BDF8).copy(alpha = 0.55f * currentGlow)
                                    ),
                                    center = center
                                ),
                                radius = (radiusBase * 0.32f).coerceAtLeast(1f),
                                center = center,
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }

                        rotate(degrees = -angle * 0.6f, pivot = center) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xFFA855F7).copy(alpha = 0.40f * currentGlow),
                                        Color.White.copy(alpha = 0.45f * currentGlow),
                                        Color.Transparent
                                    ),
                                    center = center
                                ),
                                startAngle = 0f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(center.x - radiusBase * 0.40f, center.y - radiusBase * 0.40f),
                                size = Size(radiusBase * 0.80f, radiusBase * 0.80f),
                                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                SplashMotionStyle.AMBIENT_RIBBON, SplashMotionStyle.LIQUID_GLASS -> {
                    // Concept 1 & Concept 6 backdrop: Flowing volumetric ribbons + backlight
                    val currentGlow = glowIntensity.value
                    if (currentGlow > 0f) {
                        val glowTint = if (activeMotion == SplashMotionStyle.LIQUID_GLASS) {
                            Color(0xFF1D4ED8).copy(alpha = 0.24f * currentGlow)
                        } else {
                            Color(0xFF334155).copy(alpha = 0.45f * currentGlow)
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowTint,
                                    Color(0xFF18181B).copy(alpha = 0.45f * currentGlow),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = (radiusBase * 0.72f).coerceAtLeast(1f)
                            ),
                            radius = (radiusBase * 0.72f).coerceAtLeast(1f),
                            center = center
                        )
                    }

                    val tlShift = ribbonBreathe * if (isCompact) 14f else 36f
                    val pathTl1 = Path().apply {
                        moveTo(0f, 0f)
                        cubicTo(
                            w * 0.14f, h * 0.06f + tlShift,
                            w * 0.34f, h * 0.16f - tlShift,
                            0f, h * 0.38f
                        )
                        close()
                    }
                    drawPath(
                        path = pathTl1,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF3F3F46).copy(alpha = 0.42f),
                                Color(0xFF27272A).copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w * 0.34f, h * 0.38f)
                        )
                    )
                    drawPath(
                        path = Path().apply {
                            moveTo(0f, h * 0.38f)
                            cubicTo(
                                w * 0.34f, h * 0.16f - tlShift,
                                w * 0.14f, h * 0.06f + tlShift,
                                0f, 0f
                            )
                        },
                        color = Color.White.copy(alpha = 0.10f),
                        style = Stroke(width = 0.9.dp.toPx())
                    )

                    val brShift = (1f - ribbonBreathe) * if (isCompact) 12f else 32f
                    val pathBr1 = Path().apply {
                        moveTo(w, h * 0.56f)
                        cubicTo(
                            w * 0.72f, h * 0.70f - brShift,
                            w * 0.50f, h * 0.85f + brShift,
                            w * 0.18f, h
                        )
                        lineTo(w, h)
                        close()
                    }
                    drawPath(
                        path = pathBr1,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF3F3F46).copy(alpha = 0.38f),
                                Color(0xFF27272A).copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(w, h * 0.58f),
                            end = Offset(w * 0.24f, h)
                        )
                    )
                    drawPath(
                        path = Path().apply {
                            moveTo(w, h * 0.56f)
                            cubicTo(
                                w * 0.72f, h * 0.70f - brShift,
                                w * 0.50f, h * 0.85f + brShift,
                                w * 0.18f, h
                            )
                        },
                        color = Color.White.copy(alpha = 0.09f),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }
            }
        }

        // Unified Branded Center Content across ALL 6 concepts
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .then(if (isCompact) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
                .padding(horizontal = if (isCompact) 16.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val masterLogoRes = if (activeStyle == AppLogoStyle.GLASSMORPHIC) {
                Res.drawable.logo_glassmorphic
            } else {
                Res.drawable.logo_classic
            }

            val logoAnchorModifier = Modifier.onGloballyPositioned { coords ->
                val pos = coords.positionInRoot() - rootPosInRoot
                measuredLogoCenter = Offset(
                    x = pos.x + coords.size.width / 2f,
                    y = pos.y + coords.size.height / 2f
                )
                measuredLogoSizePx = minOf(coords.size.width, coords.size.height).toFloat()
            }

            if (activeMotion == SplashMotionStyle.LIQUID_GLASS) {
                LiquidGlassLogo(
                    logo = painterResource(masterLogoRes),
                    modifier = logoAnchorModifier
                        .height(if (isCompact) 92.dp else 220.dp)
                        .fillMaxWidth(),
                    ending = LiquidGlassEnding.LOGO,
                    logoColor = LiquidGlassLogoColor.ORIGINAL,
                    reduceMotion = reduceMotion
                )
            } else {
                Box(
                    modifier = logoAnchorModifier
                        .size(logoSize)
                        .graphicsLayer {
                            scaleX = logoScale.value * logoPulse
                            scaleY = logoScale.value * logoPulse
                            alpha = logoAlpha.value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(masterLogoRes),
                        contentDescription = "Dokuha Logo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (activeMotion == SplashMotionStyle.LIQUID_GLASS) wordmarkGap * 0.45f else wordmarkGap))

            // Uppercase "DOKUHA" with clean letterSpacing (no double spaces) and optical centering
            val wordmarkOpticalOffsetDp = with(LocalDensity.current) { letterSpacingSp.toDp() }
            val wordmarkOffsetYPx = with(LocalDensity.current) { wordmarkOffsetYDp.value.dp.toPx() }
            Text(
                text = "DOKUHA",
                fontSize = wordmarkFontSize,
                fontWeight = FontWeight.Light,
                color = WordmarkColor,
                letterSpacing = letterSpacingSp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = wordmarkOpticalOffsetDp)
                    .graphicsLayer {
                        alpha = wordmarkAlpha.value
                        translationY = wordmarkOffsetYPx
                    }
            )

            Spacer(modifier = Modifier.height(kanjiGap))

            // Kanji Mark: 「 読 破 」 (compensate trailing letterSpacing for optical centering)
            val kanjiOpticalOffsetDp = with(LocalDensity.current) { kanjiLetterSpacingSp.toDp() }
            Text(
                text = "「 読 破 」",
                fontSize = kanjiFontSize,
                fontWeight = FontWeight.Normal,
                color = KanjiColor,
                letterSpacing = kanjiLetterSpacingSp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = kanjiOpticalOffsetDp)
                    .alpha(kanjiAlpha.value * 0.85f)
            )
        }

        // Clean editorial kinetic tagline anchored at the bottom (fixed widest-word slot prevents horizontal jump)
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val taglineFontSize = if (isCompact) 10.sp else 13.sp
        val staticTaglineStyle = TextStyle(
            fontSize = taglineFontSize,
            fontWeight = FontWeight.Light,
            letterSpacing = if (isCompact) 0.5.sp else 1.0.sp
        )
        val rotatingWordStyle = TextStyle(
            fontSize = taglineFontSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (isCompact) 0.8.sp else 1.4.sp
        )
        val silverWordBrush = remember {
            Brush.linearGradient(
                colors = listOf(
                    TextOnDarkScrim,
                    WordmarkColor,
                    SubtextOnDarkScrim.copy(alpha = 0.92f)
                )
            )
        }
        val maxWordWidthDp = remember(textMeasurer, rotatingWordStyle, density) {
            val maxPx = SplashFormats.maxOf { word ->
                textMeasurer.measure(text = word, style = rotatingWordStyle).size.width
            }
            with(density) { maxPx.toDp() }
        }
        val slotHeightPx = remember(textMeasurer, rotatingWordStyle) {
            textMeasurer.measure(text = SplashFormats.first(), style = rotatingWordStyle).size.height
        }
        val slotHeightDp = remember(slotHeightPx, density) {
            with(density) { slotHeightPx.toDp() }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(if (isCompact) Modifier else Modifier.navigationBarsPadding())
                .padding(horizontal = 24.dp)
                .padding(bottom = if (isCompact) 14.dp else 32.dp)
                .alpha(formatAlpha.value),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "not a single weak",
                style = staticTaglineStyle,
                color = WordmarkColor.copy(alpha = 0.56f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(if (isCompact) 5.dp else 7.dp))
            SplashTickerWordSlot(
                formatIndex = formatIndex,
                reduceMotion = reduceMotion,
                stopImmediately = hasFinished,
                slotWidth = maxWordWidthDp,
                slotHeight = slotHeightDp,
                slotHeightPx = slotHeightPx.toFloat(),
                wordStyle = rotatingWordStyle.copy(brush = silverWordBrush)
            )
        }
    }
}

private val TickerEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
internal fun SplashTickerWordSlot(
    formatIndex: Int,
    reduceMotion: Boolean,
    stopImmediately: Boolean,
    slotWidth: androidx.compose.ui.unit.Dp,
    slotHeight: androidx.compose.ui.unit.Dp,
    slotHeightPx: Float,
    wordStyle: TextStyle
) {
    val clampedTarget = formatIndex.coerceIn(0, SplashFormats.lastIndex)
    var displayedIndex by rememberSaveable { mutableIntStateOf(clampedTarget) }
    var exitingIndex by remember { mutableIntStateOf(clampedTarget) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(clampedTarget, reduceMotion, stopImmediately) {
        if (stopImmediately) {
            exitingIndex = clampedTarget
            displayedIndex = clampedTarget
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (displayedIndex != clampedTarget) {
            exitingIndex = displayedIndex
            displayedIndex = clampedTarget
            progress.snapTo(0f)
            val durationMs = if (reduceMotion) 160 else 280
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
        }
    }

    Box(
        modifier = Modifier
            .testTag("splash_ticker_slot")
            .width(slotWidth)
            .height(slotHeight)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        if (progress.value < 1f && exitingIndex != displayedIndex) {
            Text(
                text = SplashFormats[exitingIndex],
                style = wordStyle,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    val p = progress.value
                    if (reduceMotion) {
                        alpha = (1f - p).coerceIn(0f, 1f)
                        translationY = 0f
                        scaleX = 1f
                        scaleY = 1f
                    } else {
                        // Exit completes in ~220ms of the 440ms window
                        val exitT = TickerEaseOut.transform((p / 0.50f).coerceIn(0f, 1f))
                        translationY = -slotHeightPx * 0.72f * exitT
                        alpha = (1f - exitT).coerceIn(0f, 1f)
                        val s = 1f - 0.04f * exitT
                        scaleX = s
                        scaleY = s
                    }
                }
            )
        }

        Text(
            text = SplashFormats[displayedIndex],
            style = wordStyle,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                val p = progress.value
                if (reduceMotion) {
                    alpha = p.coerceIn(0f, 1f)
                    translationY = 0f
                    scaleX = 1f
                    scaleY = 1f
                } else {
                    // Enter starts after ~60ms overlap and runs ~380ms
                    val enterT = TickerEaseOut.transform(((p - 0.136f) / 0.864f).coerceIn(0f, 1f))
                    translationY = slotHeightPx * 0.72f * (1f - enterT)
                    alpha = enterT.coerceIn(0f, 1f)
                    val s = 0.96f + 0.04f * enterT
                    scaleX = s
                    scaleY = s
                }
            }
        )
    }
}
