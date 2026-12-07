package com.example.ui.components

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

enum class ShelfActionTile {
    ADD_APP,
    STORE,
    LIBRARY
}

enum class HomeFocusZone {
    TOP_BAR,
    SHELF,
    HERO
}

@Composable
fun rememberIsControllerConnected(): Boolean {
    val context = LocalContext.current
    var connected by remember { mutableStateOf(hasGameController(context)) }

    DisposableEffect(context) {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                connected = hasGameController(context)
            }

            override fun onInputDeviceRemoved(deviceId: Int) {
                connected = hasGameController(context)
            }

            override fun onInputDeviceChanged(deviceId: Int) {
                connected = hasGameController(context)
            }
        }
        inputManager?.registerInputDeviceListener(listener, null)
        onDispose {
            inputManager?.unregisterInputDeviceListener(listener)
        }
    }

    return connected
}

private fun hasGameController(context: Context): Boolean {
    val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return false
    return inputManager.inputDeviceIds.any { id ->
        if (id < 0) return@any false
        val device = inputManager.getInputDevice(id) ?: return@any false
        val sources = device.sources
        val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        (isGamepad || isJoystick) && !device.isVirtual
    }
}

@Composable
fun rememberConsoleFocusInteraction(): Pair<MutableInteractionSource, Boolean> {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    return interactionSource to isFocused
}

/**
 * Plays a smooth diagonal white light sweep from top-left to bottom-right with zero initial
 * touch delay. Reacts immediately on pointer down (before scrollable TapTimeout) as well as
 * controller/keyboard PressInteraction. Place after `.clip(...)` so the sheen stays inside bounds.
 */
fun Modifier.consoleTouchSheen(
    interactionSource: InteractionSource,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val sheen = remember { Animatable(0f) }
    var lastPointerTriggerMs by remember { mutableLongStateOf(0L) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                // Skip if pointer touch-down already launched the sweep within TapTimeout window
                val elapsed = SystemClock.uptimeMillis() - lastPointerTriggerMs
                if (elapsed > 260L) {
                    activeJob?.cancel()
                    activeJob = launch {
                        sheen.snapTo(0.01f)
                        sheen.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = 1050,
                                easing = CubicBezierEasing(0.20f, 0.78f, 0.38f, 1.0f)
                            )
                        )
                    }
                }
            }
        }
    }

    this
        .pointerInput(enabled) {
            coroutineScope {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    lastPointerTriggerMs = SystemClock.uptimeMillis()
                    activeJob?.cancel()
                    activeJob = launch {
                        sheen.snapTo(0.01f)
                        sheen.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = 1050,
                                easing = CubicBezierEasing(0.20f, 0.78f, 0.38f, 1.0f)
                            )
                        )
                    }
                }
            }
        }
        .drawWithContent {
            drawContent()
            val t = sheen.value
            val inFade = (t / 0.08f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
            val outFade = ((1f - t) / 0.42f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
            val envelope = inFade * outFade
            if (t > 0f && t < 1f && envelope > 0.002f) {
                val c = -0.10f + t * 1.55f
                val bandX = size.width * 0.46f
                val bandY = size.height * 0.46f
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.14f * envelope),
                        Color.White.copy(alpha = 0.42f * envelope),
                        Color.White.copy(alpha = 0.14f * envelope),
                        Color.Transparent
                    ),
                    start = Offset(c * size.width - bandX, c * size.height - bandY),
                    end = Offset(c * size.width + bandX, c * size.height + bandY)
                )
                drawRect(brush = sheenBrush)
            }
        }
}
