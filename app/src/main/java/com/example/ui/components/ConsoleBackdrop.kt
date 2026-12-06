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
                animation = tween(durationMillis = 56_000, easing = LinearEasing),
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
                            val lightTint = if (dynamicAccentGlow) {
                                val animatedGlow = animatedGlowState.value
                                Color(
                                    red = animatedGlow.red * 0.42f + 0.58f,
                                    green = animatedGlow.green * 0.42f + 0.58f,
                                    blue = animatedGlow.blue * 0.42f + 0.58f,
                                    alpha = 1f
                                )
                            } else {
                                Color(0xFFEAF3FF)
                            }

                            for (p in LIGHT_PARTICLES) {
                                val dx = sin(theta * p.freqX1 + p.phaseX1).toFloat() * p.ampX1 +
                                    cos(theta * p.freqX2 + p.phaseX2).toFloat() * p.ampX2
                                val dy = cos(theta * p.freqY1 + p.phaseY1).toFloat() * p.ampY1 +
                                    sin(theta * p.freqY2 + p.phaseY2).toFloat() * p.ampY2

                                val normX = (p.centerX + dx).coerceIn(0.02f, 0.98f)
                                val normY = (p.centerY + dy).coerceIn(0.03f, 0.96f)

                                val pulse = (0.5f - 0.5f * cos(theta * p.fadeFreq + p.fadePhase).toFloat())
                                    .coerceIn(0f, 1f)
                                val fadeCurve = 0.12f + 0.88f * (pulse * pulse)
                                val alpha = (p.baseAlpha * fadeCurve).coerceIn(0f, 0.44f)

                                if (alpha > 0.008f) {
                                    val x = w * normX
                                    val y = h * normY
                                    val radiusPx = p.radiusDp.dp.toPx()
                                    drawCircle(
                                        color = lightTint.copy(alpha = alpha * 0.24f),
                                        radius = radiusPx * 3.4f,
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = lightTint.copy(alpha = alpha * 0.58f),
                                        radius = radiusPx * 1.75f,
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = (alpha * 1.35f).coerceAtMost(0.72f)),
                                        radius = radiusPx * 0.90f,
                                        center = Offset(x, y)
                                    )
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

// Integer frequencies guarantee C-infinity continuity (zero loop jump/stutter) while combining
// distinct harmonics & phases gives every particle an organic, random-looking slow drift path.
private val LIGHT_PARTICLES = listOf(
    Ps5LightParticle(0.11f, 0.22f, 1.25f, 0.055f, 0.025f, 0.065f, 0.028f, 1, 2, 1, -3, 0.4, 1.7, 2.3, 0.9, 0.34f, 2, 0.3),
    Ps5LightParticle(0.21f, 0.64f, 1.50f, 0.062f, 0.022f, 0.058f, 0.030f, -1, 3, 2, 1, 1.5, 0.6, 3.8, 2.1, 0.40f, 3, 1.8),
    Ps5LightParticle(0.31f, 0.36f, 1.05f, 0.048f, 0.028f, 0.072f, 0.024f, 2, -1, 1, 2, 2.9, 4.1, 0.8, 3.5, 0.30f, 2, 3.4),
    Ps5LightParticle(0.40f, 0.78f, 1.38f, 0.058f, 0.024f, 0.052f, 0.032f, 1, -2, -1, 3, 4.4, 2.2, 1.9, 5.1, 0.38f, 3, 4.7),
    Ps5LightParticle(0.49f, 0.26f, 1.62f, 0.066f, 0.026f, 0.064f, 0.025f, -2, 1, 1, -2, 0.9, 3.3, 4.6, 1.4, 0.42f, 2, 2.1),
    Ps5LightParticle(0.58f, 0.52f, 1.12f, 0.052f, 0.030f, 0.060f, 0.028f, 1, 3, -2, 1, 3.6, 0.5, 2.7, 4.2, 0.34f, 3, 5.5),
    Ps5LightParticle(0.66f, 0.76f, 1.32f, 0.060f, 0.020f, 0.056f, 0.026f, -1, 2, 2, -1, 5.1, 1.9, 0.4, 2.8, 0.36f, 2, 1.1),
    Ps5LightParticle(0.74f, 0.19f, 1.02f, 0.046f, 0.026f, 0.068f, 0.022f, 2, -3, 1, 2, 2.0, 5.4, 3.1, 0.6, 0.30f, 3, 2.9),
    Ps5LightParticle(0.81f, 0.58f, 1.54f, 0.056f, 0.024f, 0.062f, 0.030f, -1, -2, 1, 3, 4.0, 2.8, 5.3, 1.7, 0.40f, 2, 4.2),
    Ps5LightParticle(0.89f, 0.37f, 1.20f, 0.048f, 0.022f, 0.064f, 0.024f, 1, 2, -1, 2, 1.2, 4.5, 2.0, 3.9, 0.34f, 3, 0.7),
    Ps5LightParticle(0.16f, 0.84f, 1.28f, 0.054f, 0.026f, 0.050f, 0.024f, 2, 1, -2, 1, 3.3, 0.8, 4.9, 2.4, 0.32f, 2, 5.0),
    Ps5LightParticle(0.36f, 0.15f, 1.15f, 0.050f, 0.028f, 0.056f, 0.022f, -2, 1, 2, -1, 5.6, 3.0, 1.1, 4.8, 0.32f, 3, 3.6),
    Ps5LightParticle(0.54f, 0.86f, 1.08f, 0.060f, 0.024f, 0.048f, 0.026f, 1, -2, 1, 2, 2.5, 5.1, 3.4, 0.3, 0.31f, 2, 1.6),
    Ps5LightParticle(0.71f, 0.43f, 1.44f, 0.058f, 0.025f, 0.066f, 0.026f, -1, 3, -1, 2, 0.7, 2.4, 5.8, 3.1, 0.37f, 3, 4.4),
    Ps5LightParticle(0.86f, 0.79f, 1.34f, 0.050f, 0.022f, 0.054f, 0.028f, 2, -1, -2, 1, 4.7, 1.3, 0.6, 5.4, 0.35f, 2, 2.5),
    Ps5LightParticle(0.25f, 0.49f, 1.18f, 0.052f, 0.030f, 0.062f, 0.024f, 1, 2, 2, -3, 1.8, 3.9, 2.5, 1.2, 0.33f, 3, 0.2),
    Ps5LightParticle(0.45f, 0.59f, 0.98f, 0.046f, 0.028f, 0.058f, 0.028f, -2, 3, 1, -2, 3.9, 0.4, 4.3, 2.9, 0.29f, 2, 3.1),
    Ps5LightParticle(0.62f, 0.29f, 1.42f, 0.060f, 0.022f, 0.060f, 0.026f, 1, -3, 2, 1, 5.2, 2.7, 1.6, 4.5, 0.36f, 3, 5.8)
)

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
