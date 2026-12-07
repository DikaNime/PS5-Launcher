package com.example

import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.HorizonHomeScreen
import com.example.ui.LauncherViewModel
import com.example.ui.theme.HorizonHomeTheme
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private var activeMotionKey: Int? = null
    private var motionPressedAt = 0L
    private var lastRepeatAt = 0L
    private var isRepeating = false
    private var lastHardwareDpadAt = 0L
    private var isFullscreenMode = false
    private var showNavigationBar = true
    private var showStatusBar = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, R.anim.launcher_enter, R.anim.launcher_exit)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, R.anim.launcher_enter, R.anim.launcher_exit)
        }
        applySystemBarVisibility()
        setContent {
            HorizonHomeTheme {
                val launcherViewModel: LauncherViewModel = viewModel()
                HorizonHomeScreen(
                    viewModel = launcherViewModel,
                    onSystemBarsChanged = { fullscreen, showNav, showStatus ->
                        isFullscreenMode = fullscreen
                        showNavigationBar = showNav
                        showStatusBar = showStatus
                        applySystemBarVisibility()
                    }
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBarVisibility()
        }
    }

    private fun applySystemBarVisibility() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        val shouldShowNav = !isFullscreenMode && showNavigationBar
        val shouldShowStatus = !isFullscreenMode && showStatusBar

        if (shouldShowNav) {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        }

        if (shouldShowStatus) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isSynthetic = (event.flags and KeyEvent.FLAG_SOFT_KEYBOARD) != 0
        if (!isSynthetic && isDpadKey(event.keyCode)) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                lastHardwareDpadAt = SystemClock.uptimeMillis()
                // Debounce accidental hardware bounce < 60ms if repeatCount == 0
                if (event.repeatCount == 0 && activeMotionKey == event.keyCode) {
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        val isController = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD

        if (!isController) {
            return super.dispatchGenericMotionEvent(ev)
        }

        if (ev.action == MotionEvent.ACTION_MOVE) {
            val now = SystemClock.uptimeMillis()
            val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val stickX = ev.getAxisValue(MotionEvent.AXIS_X)
            val stickY = ev.getAxisValue(MotionEvent.AXIS_Y)

            val hasHat = abs(hatX) >= 0.55f || abs(hatY) >= 0.55f
            val x = if (hasHat) hatX else stickX
            val y = if (hasHat) hatY else stickY

            // Ignore Hat axis briefly if controller already sent a physical DPAD key
            if (hasHat && now - lastHardwareDpadAt < 90L) {
                return true
            }

            val absX = abs(x)
            val absY = abs(y)
            val dominantMag = maxOf(absX, absY)

            val candidateKey = when {
                dominantMag >= 0.62f -> when {
                    absX >= absY && x > 0f -> KeyEvent.KEYCODE_DPAD_RIGHT
                    absX >= absY && x < 0f -> KeyEvent.KEYCODE_DPAD_LEFT
                    y > 0f -> KeyEvent.KEYCODE_DPAD_DOWN
                    else -> KeyEvent.KEYCODE_DPAD_UP
                }
                // Release promptly below 0.38f so thumb springback never triggers a second jump
                dominantMag < 0.38f -> null
                else -> activeMotionKey
            }

            if (candidateKey != null) {
                val prevKey = activeMotionKey
                if (prevKey != candidateKey) {
                    if (prevKey != null) {
                        sendSyntheticKey(KeyEvent.ACTION_UP, prevKey, ev.deviceId, now)
                    }
                    activeMotionKey = candidateKey
                    motionPressedAt = now
                    lastRepeatAt = now
                    isRepeating = false
                    sendSyntheticKey(KeyEvent.ACTION_DOWN, candidateKey, ev.deviceId, now)
                } else {
                    // Console-style repeat: wait 420ms before auto-repeating, then step every 165ms
                    val threshold = if (isRepeating) 165L else 420L
                    if (now - lastRepeatAt >= threshold) {
                        lastRepeatAt = now
                        isRepeating = true
                        sendSyntheticKey(KeyEvent.ACTION_UP, candidateKey, ev.deviceId, now)
                        sendSyntheticKey(KeyEvent.ACTION_DOWN, candidateKey, ev.deviceId, now)
                    }
                }
            } else {
                val prevKey = activeMotionKey
                if (prevKey != null) {
                    activeMotionKey = null
                    isRepeating = false
                    sendSyntheticKey(KeyEvent.ACTION_UP, prevKey, ev.deviceId, now)
                }
            }
        } else if (ev.action == MotionEvent.ACTION_CANCEL || ev.action == MotionEvent.ACTION_UP) {
            val prevKey = activeMotionKey
            if (prevKey != null) {
                activeMotionKey = null
                isRepeating = false
                sendSyntheticKey(KeyEvent.ACTION_UP, prevKey, ev.deviceId, SystemClock.uptimeMillis())
            }
        }

        // Always consume joystick/gamepad motion events so Android ViewRootImpl never double-fires DPAD keys
        return true
    }

    private fun sendSyntheticKey(action: Int, keyCode: Int, deviceId: Int, time: Long) {
        val keyEvent = KeyEvent(
            time,
            time,
            action,
            keyCode,
            0,
            0,
            deviceId,
            0,
            KeyEvent.FLAG_SOFT_KEYBOARD,
            InputDevice.SOURCE_GAMEPAD
        )
        super.dispatchKeyEvent(keyEvent)
    }

    private fun isDpadKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
            keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
            keyCode == KeyEvent.KEYCODE_DPAD_UP ||
            keyCode == KeyEvent.KEYCODE_DPAD_DOWN
}
