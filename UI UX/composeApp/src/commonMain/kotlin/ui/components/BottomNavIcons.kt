package ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.theme.LocalGlassTokens
import ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private fun easeInOutCubic(t: Float): Float =
    if (t < 0.5f) 4f * t * t * t
    else 1f - (-2f * t + 2f).pow(3) / 2f

/**
 * 1. Library (Open Book) icon with a smooth 820ms curved Bezier page flip anchored at the center spine.
 */
@Composable
fun AnimatedLibraryIcon(
    triggerKey: Int,
    tint: Color,
    modifier: Modifier = Modifier.size(21.dp)
) {
    val reduceMotion = LocalReduceMotion.current
    val sheetFill = LocalGlassTokens.current.sheetTint.copy(alpha = 0.96f)
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey, reduceMotion) {
        if (triggerKey == 0 || reduceMotion) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = LinearEasing)
        )
        progress.snapTo(0f)
    }

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(
            width = 2f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            // Left resting page
            val leftPage = Path().apply {
                moveTo(2f, 5.5f)
                cubicTo(2f, 4.12f, 3.12f, 3f, 4.5f, 3f)
                lineTo(10f, 3f)
                cubicTo(11.1f, 3f, 12f, 3.9f, 12f, 5f)
                lineTo(12f, 19f)
                cubicTo(12f, 17.9f, 11.1f, 17f, 10f, 17f)
                lineTo(4.5f, 17f)
                cubicTo(3.12f, 17f, 2f, 18.12f, 2f, 19.5f)
                close()
            }
            // Right resting page
            val rightPage = Path().apply {
                moveTo(22f, 5.5f)
                cubicTo(22f, 4.12f, 20.88f, 3f, 19.5f, 3f)
                lineTo(14f, 3f)
                cubicTo(12.9f, 3f, 12f, 3.9f, 12f, 5f)
                lineTo(12f, 19f)
                cubicTo(12f, 17.9f, 12.9f, 17f, 14f, 17f)
                lineTo(19.5f, 17f)
                cubicTo(20.88f, 17f, 22f, 18.12f, 22f, 19.5f)
                close()
            }

            drawPath(leftPage, color = tint, style = stroke)
            drawPath(rightPage, color = tint, style = stroke)

            // Active curved Bezier page sweep
            val raw = progress.value
            if (raw > 0f && raw < 1f) {
                val p = easeInOutCubic(raw)
                val angle = (p * PI).toFloat()
                val cosA = cos(angle)
                val sinA = sin(angle) // always >= 0, zero sign-flip discontinuity

                val tipX = 12f + cosA * 10f
                val tipTopY = 3.0f - sinA * 2.8f
                val tipBotY = 17.0f - sinA * 2.0f

                // Continuous trailing paper bow
                val lag = sinA * 2.4f
                val midX = 12f + (tipX - 12f) * 0.52f + lag
                val ctrlTopY = 3.0f - sinA * 4.2f
                val ctrlBotY = 17.0f - sinA * 3.0f

                val turningSheet = Path().apply {
                    moveTo(12f, 5f)
                    quadraticTo(midX, ctrlTopY, tipX, tipTopY)
                    lineTo(tipX, tipBotY)
                    quadraticTo(midX, ctrlBotY, 12f, 19f)
                    close()
                }

                val alpha = when {
                    raw < 0.08f -> raw / 0.08f
                    raw > 0.82f -> (1f - raw) / 0.18f
                    else -> 1f
                }.coerceIn(0f, 1f)

                drawPath(turningSheet, color = sheetFill.copy(alpha = alpha * sheetFill.alpha))
                drawPath(turningSheet, color = tint.copy(alpha = alpha), style = stroke)
            }
        }
    }
}

/**
 * 2. Updates (Bell) icon with a 620ms pendulum swing from the top crown and clapper lag.
 */
@Composable
fun AnimatedUpdatesIcon(
    triggerKey: Int,
    tint: Color,
    modifier: Modifier = Modifier.size(21.dp)
) {
    val reduceMotion = LocalReduceMotion.current
    val rotation = remember { Animatable(0f) }
    val clapperX = remember { Animatable(0f) }

    LaunchedEffect(triggerKey, reduceMotion) {
        if (triggerKey == 0 || reduceMotion) {
            rotation.snapTo(0f)
            clapperX.snapTo(0f)
            return@LaunchedEffect
        }
        launch {
            rotation.snapTo(0f)
            rotation.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 620
                    0f at 0 using FastOutSlowInEasing
                    15f at 112 using FastOutSlowInEasing
                    -12f at 236 using FastOutSlowInEasing
                    7f at 360 using FastOutSlowInEasing
                    -3.5f at 484 using FastOutSlowInEasing
                    0f at 620
                }
            )
        }
        launch {
            clapperX.snapTo(0f)
            clapperX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 620
                    0f at 0 using FastOutSlowInEasing
                    -1.5f at 136 using FastOutSlowInEasing
                    1.3f at 272 using FastOutSlowInEasing
                    -0.7f at 410 using FastOutSlowInEasing
                    0f at 620
                }
            )
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 3.5f / 24f)
            rotationZ = rotation.value
        }
    ) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(
            width = 2f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            val bell = Path().apply {
                moveTo(18f, 8f)
                cubicTo(18f, 4.69f, 15.31f, 2f, 12f, 2f)
                cubicTo(8.69f, 2f, 6f, 4.69f, 6f, 8f)
                cubicTo(6f, 15f, 3f, 17f, 3f, 17f)
                lineTo(21f, 17f)
                cubicTo(21f, 17f, 18f, 15f, 18f, 8f)
            }
            drawPath(bell, color = tint, style = stroke)

            translate(left = clapperX.value, top = 0f) {
                val clapper = Path().apply {
                    moveTo(13.73f, 21f)
                    cubicTo(13.38f, 21.6f, 12.74f, 22f, 12f, 22f)
                    cubicTo(11.26f, 22f, 10.62f, 21.6f, 10.27f, 21f)
                }
                drawPath(clapper, color = tint, style = stroke)
            }
        }
    }
}

/**
 * 3. Browse (Compass) icon with a 780ms full 360° bouncing needle spin and subtle ring pop.
 */
@Composable
fun AnimatedBrowseIcon(
    triggerKey: Int,
    tint: Color,
    modifier: Modifier = Modifier.size(21.dp)
) {
    val reduceMotion = LocalReduceMotion.current
    val needleRotation = remember { Animatable(0f) }
    val ringScale = remember { Animatable(1f) }

    LaunchedEffect(triggerKey, reduceMotion) {
        if (triggerKey == 0 || reduceMotion) {
            needleRotation.snapTo(0f)
            ringScale.snapTo(1f)
            return@LaunchedEffect
        }
        launch {
            needleRotation.snapTo(0f)
            needleRotation.animateTo(
                targetValue = 360f,
                animationSpec = keyframes {
                    durationMillis = 780
                    0f at 0 using FastOutSlowInEasing
                    392f at 358 using FastOutSlowInEasing
                    348f at 515 using FastOutSlowInEasing
                    366f at 640 using FastOutSlowInEasing
                    358f at 718 using FastOutSlowInEasing
                    360f at 780
                }
            )
            needleRotation.snapTo(0f)
        }
        launch {
            ringScale.snapTo(1f)
            ringScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 720
                    1f at 0 using FastOutSlowInEasing
                    1.05f at 180 using FastOutSlowInEasing
                    0.99f at 504 using FastOutSlowInEasing
                    1f at 720
                }
            )
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = ringScale.value
            scaleY = ringScale.value
        }
    ) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(
            width = 2f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            drawCircle(
                color = tint,
                radius = 9f,
                center = Offset(12f, 12f),
                style = stroke
            )
            rotate(degrees = needleRotation.value, pivot = Offset(12f, 12f)) {
                val needle = Path().apply {
                    moveTo(16.24f, 7.76f)
                    lineTo(14.12f, 14.12f)
                    lineTo(7.76f, 16.24f)
                    lineTo(9.88f, 9.88f)
                    close()
                }
                drawPath(needle, color = tint, style = stroke)
            }
        }
    }
}

/**
 * 4. More (3 horizontal dots) icon with a staggered 440ms vertical wave (0 / 55 / 110ms delays).
 */
@Composable
fun AnimatedMoreIcon(
    triggerKey: Int,
    tint: Color,
    modifier: Modifier = Modifier.size(21.dp)
) {
    val reduceMotion = LocalReduceMotion.current
    val yOffsets = remember { List(3) { Animatable(0f) } }
    val scales = remember { List(3) { Animatable(1f) } }

    LaunchedEffect(triggerKey, reduceMotion) {
        if (triggerKey == 0 || reduceMotion) {
            yOffsets.forEach { it.snapTo(0f) }
            scales.forEach { it.snapTo(1f) }
            return@LaunchedEffect
        }
        val delays = listOf(0L, 55L, 110L)
        delays.forEachIndexed { i, startDelay ->
            launch {
                delay(startDelay)
                yOffsets[i].snapTo(0f)
                yOffsets[i].animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 440
                        0f at 0 using FastOutSlowInEasing
                        -2.8f at 154 using FastOutSlowInEasing
                        0.5f at 308 using FastOutSlowInEasing
                        0f at 440
                    }
                )
            }
            launch {
                delay(startDelay)
                scales[i].snapTo(1f)
                scales[i].animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = 440
                        1f at 0 using FastOutSlowInEasing
                        1.24f at 154 using FastOutSlowInEasing
                        0.96f at 308 using FastOutSlowInEasing
                        1f at 440
                    }
                )
            }
        }
    }

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val centersX = floatArrayOf(5f, 12f, 19f)

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            for (i in 0..2) {
                drawAnimatedDot(
                    cx = centersX[i],
                    cy = 12f + yOffsets[i].value,
                    radius = 2f * scales[i].value,
                    color = tint
                )
            }
        }
    }
}

private fun DrawScope.drawAnimatedDot(cx: Float, cy: Float, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
}

/**
 * 5. Search accessory icon replicating @animate-ui/icons/search verbatim:
 * transform-origin: bottom right, rotate: [0, 17, -10, 5, -1, 0], duration: 800ms, easeInOut.
 */
@Composable
fun AnimatedSearchIcon(
    triggerKey: Int,
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    val reduceMotion = LocalReduceMotion.current
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(triggerKey, reduceMotion) {
        if (triggerKey == 0 || reduceMotion) {
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        rotation.snapTo(0f)
        rotation.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 800
                0f at 0 using FastOutSlowInEasing
                17f at 160 using FastOutSlowInEasing
                -10f at 320 using FastOutSlowInEasing
                5f at 480 using FastOutSlowInEasing
                -1f at 640 using FastOutSlowInEasing
                0f at 800
            }
        )
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            transformOrigin = TransformOrigin(1f, 1f) // bottom right
            rotationZ = rotation.value
        }
    ) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(
            width = 2f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
            drawCircle(
                color = tint,
                radius = 8f,
                center = Offset(11f, 11f),
                style = stroke
            )
            drawLine(
                color = tint,
                start = Offset(21f, 21f),
                end = Offset(16.66f, 16.66f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
        }
    }
}
