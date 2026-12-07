package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BackdropStyle
import com.example.ui.theme.ConsoleDeepNavy
import com.example.ui.theme.ConsoleMidnight
import com.example.ui.theme.ConsoleObsidian
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ConsoleBackdrop(
    backdropStyle: BackdropStyle,
    customWallpaperUri: String?,
    focusedAccentArgb: Long?,
    dynamicAccentGlow: Boolean,
    particlesEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val targetGlow = remember(focusedAccentArgb, dynamicAccentGlow) {
        if (dynamicAccentGlow && focusedAccentArgb != null) {
            Color(focusedAccentArgb.toInt())
        } else {
            Color.White
        }
    }
    val animatedGlowState = animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "backdropGlow"
    )

    val lightTransition = rememberInfiniteTransition(label = "backdropIdleLight")
    val lightPhaseState = lightTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "diagonalLightPhase"
    )

    val effectPhaseState = if (particlesEnabled) {
        val effectTransition = rememberInfiniteTransition(label = "backdropPs5Particles")
        effectTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 64_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "backdropParticlePhase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Box(modifier = modifier.fillMaxSize().background(ConsoleObsidian)) {
        val effectiveStyle = if (backdropStyle == BackdropStyle.CUSTOM_PHOTO && !customWallpaperUri.isNullOrBlank()) {
            BackdropStyle.CUSTOM_PHOTO
        } else {
            backdropStyle
        }

        if (effectiveStyle == BackdropStyle.CUSTOM_PHOTO) {
            val customBitmap by produceState<ImageBitmap?>(
                initialValue = null,
                key1 = customWallpaperUri
            ) {
                value = withContext(Dispatchers.IO) {
                    loadLocalWallpaperBitmap(context, customWallpaperUri)
                }
            }
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap!!,
                    contentDescription = stringResource(R.string.cd_backdrop),
                    contentScale = ContentScale.Crop,
                    alpha = 0.82f,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val plainBrush = when (effectiveStyle) {
                BackdropStyle.PURE_OBSIDIAN -> Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0B0E), ConsoleObsidian)
                )
                BackdropStyle.HORIZON_BLUE -> Brush.verticalGradient(
                    colors = listOf(ConsoleDeepNavy, ConsoleMidnight, ConsoleObsidian)
                )
                BackdropStyle.MEDIA_AURORA -> Brush.verticalGradient(
                    colors = listOf(Color(0xFF171920), Color(0xFF0D0E12), ConsoleObsidian)
                )
                BackdropStyle.CUSTOM_PHOTO -> Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0B0E), ConsoleObsidian)
                )
            }
            Box(modifier = Modifier.fillMaxSize().background(plainBrush))
        }

        // Slow idle light sweep, seamless organic drifting light particles & protective vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val vignetteBrush = Brush.verticalGradient(
                        0.0f to ConsoleObsidian.copy(alpha = 0.28f),
                        0.30f to Color.Transparent,
                        0.70f to ConsoleObsidian.copy(alpha = 0.22f),
                        1.0f to ConsoleObsidian.copy(alpha = 0.72f)
                    )
                    val particleRadiiPx = FloatArray(LIGHT_PARTICLES.size) { idx ->
                        LIGHT_PARTICLES[idx].radiusDp.dp.toPx()
                    }

                    onDrawBehind {
                        // Slow, seamless idle light sweep moving diagonally from top-left to bottom-right
                        val lightT = lightPhaseState.value.coerceIn(0f, 1f)
                        val lightSin = sin(PI * lightT).toFloat()
                        val lightEnvelope = (lightSin * lightSin).coerceIn(0f, 1f)
                        if (lightEnvelope > 0.002f) {
                            val w = size.width
                            val h = size.height
                            val travel = -0.25f + lightT * 1.50f
                            val cx = w * travel
                            val cy = h * travel
                            val bandHalfW = w * 0.42f
                            val bandHalfH = h * 0.42f
                            val lightTint = if (dynamicAccentGlow) {
                                val g = animatedGlowState.value
                                Color(
                                    red = g.red * 0.35f + 0.65f,
                                    green = g.green * 0.35f + 0.65f,
                                    blue = g.blue * 0.35f + 0.65f,
                                    alpha = 1f
                                )
                            } else {
                                Color(0xFFDCEBFF)
                            }
                            val sweepBrush = Brush.linearGradient(
                                0.0f to Color.Transparent,
                                0.25f to lightTint.copy(alpha = 0.030f * lightEnvelope),
                                0.50f to Color.White.copy(alpha = 0.068f * lightEnvelope),
                                0.75f to lightTint.copy(alpha = 0.030f * lightEnvelope),
                                1.0f to Color.Transparent,
                                start = Offset(cx - bandHalfW, cy - bandHalfH),
                                end = Offset(cx + bandHalfW, cy + bandHalfH)
                            )
                            drawRect(brush = sweepBrush)

                            val auraRadius = maxOf(w, h) * 0.58f
                            val auraBrush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.052f * lightEnvelope),
                                    lightTint.copy(alpha = 0.022f * lightEnvelope),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = auraRadius
                            )
                            drawRect(brush = auraBrush)
                        }

                        if (dynamicAccentGlow) {
                            val animatedGlow = animatedGlowState.value
                            val accentWash = Brush.linearGradient(
                                colors = listOf(
                                    animatedGlow.copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                            drawRect(brush = accentWash)
                        }

                        if (particlesEnabled) {
                            val phase = effectPhaseState.value.coerceIn(0f, 1f)
                            val theta = phase * 2.0 * PI
                            val w = size.width
                            val h = size.height
                            val paleYellowGlow = Color(0xFFF4E2A6)
                            val lightTint = if (dynamicAccentGlow) {
                                val animatedGlow = animatedGlowState.value
                                Color(
                                    red = animatedGlow.red * 0.22f + paleYellowGlow.red * 0.78f,
                                    green = animatedGlow.green * 0.22f + paleYellowGlow.green * 0.78f,
                                    blue = animatedGlow.blue * 0.22f + paleYellowGlow.blue * 0.78f,
                                    alpha = 1f
                                )
                            } else {
                                paleYellowGlow
                            }
                            val coreTint = Color(0xFFFFF3C8)

                            for (idx in LIGHT_PARTICLES.indices) {
                                val p = LIGHT_PARTICLES[idx]
                                val dx = sin(theta * p.freqX1 + p.phaseX1).toFloat() * p.ampX1 +
                                    cos(theta * p.freqX2 + p.phaseX2).toFloat() * p.ampX2
                                val dy = cos(theta * p.freqY1 + p.phaseY1).toFloat() * p.ampY1 +
                                    sin(theta * p.freqY2 + p.phaseY2).toFloat() * p.ampY2

                                val normX = (p.centerX + dx).coerceIn(0.015f, 0.985f)
                                val normY = (p.centerY + dy).coerceIn(0.02f, 0.97f)

                                val pulse = (0.5f - 0.5f * cos(theta * p.fadeFreq + p.fadePhase).toFloat())
                                    .coerceIn(0f, 1f)
                                val fadeCurve = 0.12f + 0.88f * (pulse * pulse)
                                val alpha = (p.baseAlpha * fadeCurve).coerceIn(0f, 0.40f)

                                if (alpha > 0.008f) {
                                    val x = w * normX
                                    val y = h * normY
                                    val radiusPx = particleRadiiPx[idx]
                                    if (p.isSoftBokeh) {
                                        drawCircle(
                                            color = lightTint.copy(alpha = alpha * 0.20f),
                                            radius = radiusPx * 3.4f,
                                            center = Offset(x, y)
                                        )
                                        drawCircle(
                                            color = lightTint.copy(alpha = alpha * 0.46f),
                                            radius = radiusPx * 1.85f,
                                            center = Offset(x, y)
                                        )
                                        drawCircle(
                                            color = coreTint.copy(alpha = (alpha * 0.65f).coerceAtMost(0.36f)),
                                            radius = radiusPx * 1.02f,
                                            center = Offset(x, y)
                                        )
                                    } else {
                                        drawCircle(
                                            color = lightTint.copy(alpha = alpha * 0.34f),
                                            radius = radiusPx * 2.6f,
                                            center = Offset(x, y)
                                        )
                                        drawCircle(
                                            color = coreTint.copy(alpha = (alpha * 1.15f).coerceAtMost(0.58f)),
                                            radius = radiusPx * 0.95f,
                                            center = Offset(x, y)
                                        )
                                    }
                                }
                            }
                        }

                        drawRect(brush = vignetteBrush)
                    }
                }
        )
    }
}

private data class Ps5LightParticle(
    val centerX: Float,
    val centerY: Float,
    val radiusDp: Float,
    val isSoftBokeh: Boolean,
    val ampX1: Float,
    val ampX2: Float,
    val ampY1: Float,
    val ampY2: Float,
    val freqX1: Int,
    val freqX2: Int,
    val freqY1: Int,
    val freqY2: Int,
    val phaseX1: Double,
    val phaseX2: Double,
    val phaseY1: Double,
    val phaseY2: Double,
    val baseAlpha: Float,
    val fadeFreq: Int,
    val fadePhase: Double
)

private fun haltonSequence(index: Int, base: Int): Float {
    var result = 0f
    var fraction = 1f / base
    var i = index
    while (i > 0) {
        result += fraction * (i % base)
        i /= base
        fraction /= base
    }
    return result
}

// Integer frequencies guarantee C-infinity continuity (zero loop jump/stutter) while combining
// Halton spatial dispersion with multi-harmonic drift paths for rich, organic PS5 light particles.
private val LIGHT_PARTICLES: List<Ps5LightParticle> = List(160) { i ->
    val seed = i + 1
    val harmonicChoices = intArrayOf(-3, -2, -1, 1, 2, 3)
    val fineHarmonics = intArrayOf(-4, -3, -2, 2, 3, 4)

    val centerX = 0.03f + 0.94f * haltonSequence(seed + 4, 2)
    val centerY = 0.04f + 0.92f * haltonSequence(seed + 7, 3)
    val sizeJitter = haltonSequence(seed + 11, 5)
    val isBokeh = i % 5 == 0
    val radiusDp = when {
        isBokeh -> 1.75f + sizeJitter * 1.40f
        i % 2 == 0 -> 1.00f + sizeJitter * 0.55f
        else -> 0.58f + sizeJitter * 0.36f
    }
    val baseAlpha = when {
        isBokeh -> 0.14f + sizeJitter * 0.12f
        i % 2 == 0 -> 0.24f + sizeJitter * 0.14f
        else -> 0.20f + sizeJitter * 0.13f
    }

    Ps5LightParticle(
        centerX = centerX,
        centerY = centerY,
        radiusDp = radiusDp,
        isSoftBokeh = isBokeh,
        ampX1 = 0.036f + (haltonSequence(seed + 2, 7) * 0.036f),
        ampX2 = 0.014f + (haltonSequence(seed + 5, 11) * 0.018f),
        ampY1 = 0.040f + (haltonSequence(seed + 9, 5) * 0.040f),
        ampY2 = 0.015f + (haltonSequence(seed + 3, 7) * 0.018f),
        freqX1 = harmonicChoices[(i * 5 + 1) % harmonicChoices.size],
        freqX2 = fineHarmonics[(i * 7 + 3) % fineHarmonics.size],
        freqY1 = harmonicChoices[(i * 3 + 2) % harmonicChoices.size],
        freqY2 = fineHarmonics[(i * 11 + 4) % fineHarmonics.size],
        phaseX1 = (i * 1.6180339887) % (2.0 * PI),
        phaseX2 = (i * 2.4142135623) % (2.0 * PI),
        phaseY1 = (i * 2.2360679775) % (2.0 * PI),
        phaseY2 = (i * 1.7320508075) % (2.0 * PI),
        baseAlpha = baseAlpha,
        fadeFreq = 2 + (i % 4),
        fadePhase = (i * 0.942477796) % (2.0 * PI)
    )
}

private fun loadLocalWallpaperBitmap(
    context: android.content.Context,
    rawLocation: String?
): ImageBitmap? {
    if (rawLocation.isNullOrBlank()) return null
    return runCatching {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val path = if (rawLocation.startsWith("file://")) Uri.parse(rawLocation).path else rawLocation
        val bitmap = if (!path.isNullOrBlank() && File(path).exists()) {
            BitmapFactory.decodeFile(path, opts)
        } else {
            context.contentResolver.openInputStream(Uri.parse(rawLocation))?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }
        bitmap?.asImageBitmap()
    }.getOrNull()
}
