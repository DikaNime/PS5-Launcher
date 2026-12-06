package com.example.ui.components

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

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
 * Plays a smooth diagonal white light sweep from top-left to bottom-right whenever
 * the button is touched or pressed. Place after `.clip(...)` so the sheen stays inside bounds.
 */
fun Modifier.consoleTouchSheen(
    interactionSource: InteractionSource,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val sheen = remember { Animatable(0f) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                launch {
                    sheen.snapTo(0f)
                    sheen.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 520,
                            easing = CubicBezierEasing(0.22f, 0.85f, 0.30f, 1.0f)
                        )
                    )
                }
            }
        }
    }

    drawWithContent {
        drawContent()
        val t = sheen.value
        val envelope = sin(PI * t).toFloat().coerceIn(0f, 1f)
        if (t in 0.005f..0.995f && envelope > 0.01f) {
            val c = -0.32f + t * 1.64f
            val bandX = size.width * 0.42f
            val bandY = size.height * 0.42f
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
