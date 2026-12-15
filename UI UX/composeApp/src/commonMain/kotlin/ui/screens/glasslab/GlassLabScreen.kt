package ui.screens.glasslab

import core.logging.AppLogger
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.platform.BuildEnvironment
import ui.glass.BindGlassScrollState
import ui.glass.GlassTuning
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.glassSurface
import ui.glass.rememberPanelGlassState
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.LocalGlassTokens

/**
 * Debug-only Glass Lab screen for tuning Apple iOS 26 Liquid Glass optical parameters on real hardware.
 * Reachable from MoreScreen.
 */
class GlassLabScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        if (!BuildEnvironment.isDebug) {
            LaunchedEffect(Unit) { navigator.pop() }
            return
        }
        GlassLabScreenContent(onBack = { navigator.pop() })
    }
}

@Composable
fun GlassLabScreenContent(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassState = rememberPanelGlassState()
    val scrollState = rememberLazyListState()
    BindGlassScrollState(glassState, scrollState)

    // Live Lens Tuning States
    var frostDp by remember { mutableFloatStateOf(1.0f) }
    var refraction by remember { mutableFloatStateOf(0.60f) }
    var curve by remember { mutableFloatStateOf(0.60f) }
    var edge by remember { mutableFloatStateOf(0.15f) }
    var dispersion by remember { mutableFloatStateOf(0.15f) }
    var saturation by remember { mutableFloatStateOf(1.15f) }
    var contrast by remember { mutableFloatStateOf(1.00f) }
    var tintAlpha by remember { mutableFloatStateOf(0.06f) }
    var isDarkTint by remember { mutableStateOf(false) }

    val currentTuning = remember(
        frostDp, refraction, curve, edge, dispersion, saturation, contrast, tintAlpha, isDarkTint
    ) {
        val baseColor = if (isDarkTint) Color.Black else Color.White
        GlassTuning(
            frost = frostDp.dp,
            refraction = refraction,
            curve = curve,
            edge = edge,
            dispersion = dispersion,
            saturation = saturation,
            contrast = contrast,
            tint = baseColor.copy(alpha = tintAlpha)
        )
    }

    val tokens = LocalGlassTokens.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (tokens.isDark) Color(0xFF020617) else MaterialTheme.colorScheme.background)
    ) {
        // LAYER 1: Colorful Background Source Layer (sampled by glass overlays)
        // Marked with glassSource
        ColorfulBackdrop(
            isDark = tokens.isDark,
            modifier = Modifier
                .fillMaxSize()
                .glassSource(glassState)
        )

        // LAYER 2: Glass Overlays & Interactive Tuners
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .glassSurface(glassState, tuning = currentTuning, shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = tokens.textOnGlass
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Liquid Glass Lab",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textOnGlass
                        )
                        Text(
                            text = "Apple iOS 26 Lens Refraction Tuner",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 3 Live Sample Glass Surfaces
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "LIVE SAMPLES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.subtextOnGlass,
                        letterSpacing = 1.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    // Sample 1: Circular Action Button (CircleShape)
                    val circleInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .glassPress(circleInteraction)
                            .glassSurface(glassState, shape = CircleShape, tuning = currentTuning)
                            .clickable(interactionSource = circleInteraction, indication = null, role = Role.Button) { },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Sample 2: Floating Capsule Bar (CapsuleShape)
                    val capsuleInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .defaultMinSize(minHeight = 48.dp)
                            .glassPress(capsuleInteraction)
                            .glassSurface(glassState, shape = CapsuleShape, tuning = currentTuning)
                            .clickable(interactionSource = capsuleInteraction, indication = null, role = Role.Button) { }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Floating Capsule Lens",
                                    color = tokens.textOnGlass,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = tokens.subtextOnGlass,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Sample 3: Large Modal Sheet Surface (RoundedCornerShape 28dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSurface(
                                glassState,
                                shape = RoundedCornerShape(28.dp),
                                tuning = currentTuning
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Text(
                                text = "Continuous Curved Sheet (28dp)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textOnGlass
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Refracts and disperses the colorful backdrop along edges while maintaining high optical clarity in the center. Notice the specular rim lighting.",
                                fontSize = 13.sp,
                                color = tokens.subtextOnGlass,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // Controls Panel
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                        Text(
                            text = "LENS CONTROLS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp
                        )

                        // 1. Frost
                        SliderRow(
                            label = "Frost (Blur)",
                            valueText = "${(frostDp * 10).toInt() / 10f} dp",
                            value = frostDp,
                            range = 0f..5f,
                            onValueChange = { frostDp = it }
                        )

                        // 2. Refraction
                        SliderRow(
                            label = "Refraction",
                            valueText = "${(refraction * 100).toInt() / 100f}",
                            value = refraction,
                            range = 0f..1.5f,
                            onValueChange = { refraction = it }
                        )

                        // 3. Curve
                        SliderRow(
                            label = "Curve",
                            valueText = "${(curve * 100).toInt() / 100f}",
                            value = curve,
                            range = 0f..1.5f,
                            onValueChange = { curve = it }
                        )

                        // 4. Edge (Rim Lighting)
                        SliderRow(
                            label = "Edge (Rim Light)",
                            valueText = "${(edge * 100).toInt() / 100f}",
                            value = edge,
                            range = 0f..0.5f,
                            onValueChange = { edge = it }
                        )

                        // 5. Dispersion (Chromatic)
                        SliderRow(
                            label = "Dispersion (RGB)",
                            valueText = "${(dispersion * 100).toInt() / 100f}",
                            value = dispersion,
                            range = 0f..0.5f,
                            onValueChange = { dispersion = it }
                        )

                        // 6. Saturation
                        SliderRow(
                            label = "Saturation",
                            valueText = "${(saturation * 100).toInt() / 100f}",
                            value = saturation,
                            range = 0.5f..2.5f,
                            onValueChange = { saturation = it }
                        )

                        // 7. Contrast
                        SliderRow(
                            label = "Contrast",
                            valueText = "${(contrast * 100).toInt() / 100f}",
                            value = contrast,
                            range = 0.5f..2.0f,
                            onValueChange = { contrast = it }
                        )

                        // 8. Tint Alpha & Base Color
                        SliderRow(
                            label = if (isDarkTint) "Dark Tint Alpha" else "Clear Tint Alpha",
                            valueText = "${(tintAlpha * 100).toInt()}%",
                            value = tintAlpha,
                            range = 0f..0.5f,
                            onValueChange = { tintAlpha = it }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tint Base Color",
                                fontSize = 13.sp,
                                color = tokens.textOnGlass
                            )
                            Button(
                                onClick = {
                                    isDarkTint = !isDarkTint
                                    if (isDarkTint && tintAlpha < 0.15f) tintAlpha = 0.18f
                                    if (!isDarkTint && tintAlpha > 0.15f) tintAlpha = 0.06f
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDarkTint) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                                    contentColor = if (isDarkTint) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = CapsuleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = if (isDarkTint) "Dark (18%)" else "Clear (6%)",
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Print / Copy Values Button
                        Button(
                            onClick = {
                                val logMessage = """
                                    // ===== FROZEN GLASS TUNING =====
                                    GlassTuning(
                                        frost = ${frostDp}f.dp,
                                        refraction = ${refraction}f,
                                        curve = ${curve}f,
                                        edge = ${edge}f,
                                        dispersion = ${dispersion}f,
                                        saturation = ${saturation}f,
                                        contrast = ${contrast}f,
                                        tint = ${if (isDarkTint) "Color.Black" else "Color.White"}.copy(alpha = ${tintAlpha}f)
                                    )
                                """.trimIndent()
                                AppLogger.d("GlassLabScreen", logMessage)
                            },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                            shape = CapsuleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = "Print Values to Log",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                color = tokens.textOnGlass
            )
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = tokens.borderMid
            )
        )
    }
}

/**
 * High-contrast, multi-hued backdrop designed to reveal lens curvature, chromatic dispersion,
 * edge lighting, and refraction.
 */
@Composable
private fun ColorfulBackdrop(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val bgColors = if (isDark) {
            listOf(Color(0xFF0F172A), Color(0xFF0B0F19), Color(0xFF020617))
        } else {
            listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9), Color(0xFFE2E8F0))
        }
        val blobAlpha = if (isDark) 1f else 0.30f

        // Background gradient
        drawRect(brush = Brush.verticalGradient(colors = bgColors))

        // Vibrant geometric elements that provide sharp edges to refract
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF2A85).copy(alpha = blobAlpha), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.2f),
                radius = (size.width * 0.45f).coerceAtLeast(1f)
            ),
            center = Offset(size.width * 0.25f, size.height * 0.2f),
            radius = (size.width * 0.45f).coerceAtLeast(1f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF007AFF).copy(alpha = blobAlpha), Color.Transparent),
                center = Offset(size.width * 0.8f, size.height * 0.35f),
                radius = (size.width * 0.5f).coerceAtLeast(1f)
            ),
            center = Offset(size.width * 0.8f, size.height * 0.35f),
            radius = (size.width * 0.5f).coerceAtLeast(1f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF00E5FF).copy(alpha = blobAlpha), Color.Transparent),
                center = Offset(size.width * 0.3f, size.height * 0.65f),
                radius = (size.width * 0.4f).coerceAtLeast(1f)
            ),
            center = Offset(size.width * 0.3f, size.height * 0.65f),
            radius = (size.width * 0.4f).coerceAtLeast(1f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF9500).copy(alpha = blobAlpha), Color.Transparent),
                center = Offset(size.width * 0.75f, size.height * 0.8f),
                radius = (size.width * 0.45f).coerceAtLeast(1f)
            ),
            center = Offset(size.width * 0.75f, size.height * 0.8f),
            radius = (size.width * 0.45f).coerceAtLeast(1f)
        )
    }
}
