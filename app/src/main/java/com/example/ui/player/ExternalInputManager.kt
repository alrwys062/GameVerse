package com.example.ui.player

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ExternalInputDeviceInfo
import com.example.data.model.HardwareDeviceType
import com.example.data.model.KeyboardMappingProfile
import com.example.data.model.LiveKeyPressRecord
import com.example.data.model.LiveMouseMonitorState
import com.example.data.model.MouseControlProfile

object ExternalDeviceScanner {

    fun scanAllConnectedDevices(context: Context): List<ExternalInputDeviceInfo> {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return emptyList()
        return inputManager.inputDeviceIds.toList().mapNotNull { id ->
            val dev = inputManager.getInputDevice(id) ?: return@mapNotNull null
            if (dev.isVirtual) return@mapNotNull null

            val sources = dev.sources
            val isGamepad = GamepadUtils.isGamepadDevice(dev)
            val isMouse = (sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
                (sources and InputDevice.SOURCE_MOUSE_RELATIVE) == InputDevice.SOURCE_MOUSE_RELATIVE
            val isAlphaKeyboard = (sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
                dev.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC && !isGamepad

            val type = when {
                isGamepad -> HardwareDeviceType.GAMEPAD
                isMouse -> HardwareDeviceType.MOUSE
                isAlphaKeyboard -> HardwareDeviceType.KEYBOARD
                else -> return@mapNotNull null
            }

            ExternalInputDeviceInfo(
                id = id,
                name = dev.name ?: type.englishLabel,
                descriptor = dev.descriptor.orEmpty(),
                vendorId = dev.vendorId,
                productId = dev.productId,
                deviceType = type,
                transport = GamepadUtils.detectTransport(dev),
                brandHint = if (type == HardwareDeviceType.GAMEPAD) {
                    GamepadUtils.detectControllerBrand(dev.name.orEmpty(), dev.vendorId)
                } else {
                    dev.name ?: type.englishLabel
                },
                batteryPercent = GamepadUtils.readBatteryPercent(dev),
                supportsPointerCapture = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && type == HardwareDeviceType.MOUSE
            )
        }
    }

    fun isPhysicalKeyboardEvent(event: KeyEvent): Boolean {
        val dev = event.device ?: return false
        if (dev.isVirtual || GamepadUtils.isGamepadDevice(dev)) return false
        return (event.source and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
            dev.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
    }

    fun isMouseMotionEvent(event: MotionEvent): Boolean {
        val src = event.source
        return (src and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
            (src and InputDevice.SOURCE_MOUSE_RELATIVE) == InputDevice.SOURCE_MOUSE_RELATIVE
    }
}

class KeyboardInputProcessor(
    private val onKeyMapped: (androidKeyCode: Int, jsKey: String, jsCode: String, mouseAction: String, isDown: Boolean) -> Unit,
    private val onToggleHudShortcut: () -> Unit,
    private val onToggleMouseCaptureShortcut: () -> Unit
) {
    fun handleKeyEvent(event: KeyEvent, profile: KeyboardMappingProfile): Boolean {
        if (!ExternalDeviceScanner.isPhysicalKeyboardEvent(event)) return false
        val isDown = event.action == KeyEvent.ACTION_DOWN
        if (event.repeatCount > 0 && isDown) return true

        // Global shortcuts (Alt+H, Alt+M)
        if (isDown && event.isAltPressed) {
            if (event.keyCode == KeyEvent.KEYCODE_H) {
                onToggleHudShortcut()
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_M) {
                onToggleMouseCaptureShortcut()
                return true
            }
        }

        // Check Arrow <-> WASD mapping swap
        if (profile.useArrowsInsteadOfWasd) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    onKeyMapped(KeyEvent.KEYCODE_W, "w", "KeyW", "NONE", isDown)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    onKeyMapped(KeyEvent.KEYCODE_S, "s", "KeyS", "NONE", isDown)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    onKeyMapped(KeyEvent.KEYCODE_A, "a", "KeyA", "NONE", isDown)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    onKeyMapped(KeyEvent.KEYCODE_D, "d", "KeyD", "NONE", isDown)
                    return true
                }
            }
        }

        val binding = profile.bindings.firstOrNull { it.primaryKeyCode == event.keyCode }
        if (binding != null) {
            onKeyMapped(
                event.keyCode,
                binding.targetJsKey,
                binding.targetJsCode,
                binding.targetMouseAction,
                isDown
            )
            return true
        }

        // Function keys F1-F12 & standard keys pass-through to JS
        if (!profile.functionKeysEnabled && event.keyCode in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12) {
            return true
        }
        return false
    }

    companion object {
        fun keyCodeToReadableName(keyCode: Int): Pair<String, String> = when (keyCode) {
            KeyEvent.KEYCODE_W -> "w" to "KeyW"
            KeyEvent.KEYCODE_A -> "a" to "KeyA"
            KeyEvent.KEYCODE_S -> "s" to "KeyS"
            KeyEvent.KEYCODE_D -> "d" to "KeyD"
            KeyEvent.KEYCODE_SPACE -> " " to "Space"
            KeyEvent.KEYCODE_SHIFT_LEFT -> "Shift" to "ShiftLeft"
            KeyEvent.KEYCODE_CTRL_LEFT -> "Control" to "ControlLeft"
            KeyEvent.KEYCODE_R -> "r" to "KeyR"
            KeyEvent.KEYCODE_E -> "e" to "KeyE"
            KeyEvent.KEYCODE_F -> "f" to "KeyF"
            KeyEvent.KEYCODE_C -> "c" to "KeyC"
            KeyEvent.KEYCODE_Q -> "q" to "KeyQ"
            KeyEvent.KEYCODE_J -> "j" to "KeyJ"
            KeyEvent.KEYCODE_K -> "k" to "KeyK"
            KeyEvent.KEYCODE_ENTER -> "Enter" to "Enter"
            KeyEvent.KEYCODE_TAB -> "Tab" to "Tab"
            KeyEvent.KEYCODE_ESCAPE -> "Escape" to "Escape"
            KeyEvent.KEYCODE_DPAD_UP -> "ArrowUp" to "ArrowUp"
            KeyEvent.KEYCODE_DPAD_DOWN -> "ArrowDown" to "ArrowDown"
            KeyEvent.KEYCODE_DPAD_LEFT -> "ArrowLeft" to "ArrowLeft"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "ArrowRight" to "ArrowRight"
            in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12 -> {
                val n = (keyCode - KeyEvent.KEYCODE_F1 + 1)
                "F$n" to "F$n"
            }
            else -> {
                val label = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
                label.lowercase() to label
            }
        }
    }
}

class MouseInputProcessor(
    private val onMouseMoveDelta: (dx: Float, dy: Float) -> Unit,
    private val onMouseButtonAction: (action: String, isDown: Boolean) -> Unit,
    private val onMouseWheel: (deltaY: Float) -> Unit
) {
    private var lastHoverX: Float? = null
    private var lastHoverY: Float? = null
    private var prevButtonState: Int = 0

    fun handleCapturedPointerEvent(event: MotionEvent, profile: MouseControlProfile): Boolean {
        val sens = profile.pointerSpeed * (if (profile.fpsMode) profile.aimSensitivity else profile.moveSensitivity)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_HOVER_MOVE -> {
                val dx = event.getAxisValue(MotionEvent.AXIS_RELATIVE_X).let { rel ->
                    if (rel != 0f) rel else event.x
                }
                val dy = event.getAxisValue(MotionEvent.AXIS_RELATIVE_Y).let { rel ->
                    if (rel != 0f) rel else event.y
                }
                if (dx != 0f || dy != 0f) {
                    onMouseMoveDelta(dx * sens, dy * sens)
                }
                return true
            }
            MotionEvent.ACTION_SCROLL -> {
                val vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                if (vScroll > 0f) handleConfiguredAction(profile.scrollUpAction, true)
                else if (vScroll < 0f) handleConfiguredAction(profile.scrollDownAction, true)
                onMouseWheel(vScroll)
                return true
            }
            MotionEvent.ACTION_BUTTON_PRESS, MotionEvent.ACTION_BUTTON_RELEASE,
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP -> {
                syncMouseButtons(event.buttonState, profile)
                return true
            }
        }
        return false
    }

    fun handleGenericMotion(event: MotionEvent, profile: MouseControlProfile): Boolean {
        if (!ExternalDeviceScanner.isMouseMotionEvent(event)) return false
        val sens = profile.pointerSpeed * profile.moveSensitivity
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_MOVE -> {
                val px = lastHoverX
                val py = lastHoverY
                if (px != null && py != null) {
                    val dx = (event.x - px) * sens
                    val dy = (event.y - py) * sens
                    if (dx != 0f || dy != 0f) onMouseMoveDelta(dx, dy)
                }
                lastHoverX = event.x
                lastHoverY = event.y
                return true
            }
            MotionEvent.ACTION_SCROLL -> {
                val vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                if (vScroll > 0f) handleConfiguredAction(profile.scrollUpAction, true)
                else if (vScroll < 0f) handleConfiguredAction(profile.scrollDownAction, true)
                onMouseWheel(vScroll)
                return true
            }
            MotionEvent.ACTION_BUTTON_PRESS, MotionEvent.ACTION_BUTTON_RELEASE -> {
                syncMouseButtons(event.buttonState, profile)
                return true
            }
        }
        return false
    }

    private fun syncMouseButtons(state: Int, profile: MouseControlProfile) {
        val leftWas = (prevButtonState and MotionEvent.BUTTON_PRIMARY) != 0
        val leftNow = (state and MotionEvent.BUTTON_PRIMARY) != 0
        if (leftWas != leftNow) handleConfiguredAction(profile.leftButtonAction, leftNow)

        val rightWas = (prevButtonState and MotionEvent.BUTTON_SECONDARY) != 0
        val rightNow = (state and MotionEvent.BUTTON_SECONDARY) != 0
        if (rightWas != rightNow) handleConfiguredAction(profile.rightButtonAction, rightNow)

        val midWas = (prevButtonState and MotionEvent.BUTTON_TERTIARY) != 0
        val midNow = (state and MotionEvent.BUTTON_TERTIARY) != 0
        if (midWas != midNow) handleConfiguredAction(profile.middleButtonAction, midNow)

        prevButtonState = state
    }

    private fun handleConfiguredAction(action: String, isDown: Boolean) {
        onMouseButtonAction(action, isDown)
    }
}

/**
 * Real Android Input Capture view for live hardware diagnostics inside
 * Gamepad Center, Keyboard Mapping, Mouse Control, and Connected Devices screens.
 */
@Composable
fun HardwareInputCaptureHost(
    modifier: Modifier = Modifier,
    onKeyEventCaptured: (KeyEvent) -> Boolean = { false },
    onMotionEventCaptured: (MotionEvent) -> Boolean = { false },
    onCapturedPointerEvent: (MotionEvent) -> Boolean = { false }
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            object : View(ctx) {
                init {
                    isFocusable = true
                    isFocusableInTouchMode = true
                    requestFocus()
                }

                override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
                    if (event != null && onKeyEventCaptured(event)) return true
                    return super.onKeyDown(keyCode, event)
                }

                override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
                    if (event != null && onKeyEventCaptured(event)) return true
                    return super.onKeyUp(keyCode, event)
                }

                override fun onGenericMotionEvent(event: MotionEvent?): Boolean {
                    if (event != null && onMotionEventCaptured(event)) return true
                    return super.onGenericMotionEvent(event)
                }

                override fun onCapturedPointerEvent(event: MotionEvent?): Boolean {
                    if (event != null && onCapturedPointerEvent(event)) return true
                    return super.onCapturedPointerEvent(event)
                }
            }
        }
    )
}
