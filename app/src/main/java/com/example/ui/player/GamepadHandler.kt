package com.example.ui.player

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.data.model.GamepadProfile
import kotlin.math.abs

data class ConnectedGamepadInfo(
    val id: Int,
    val name: String
)

data class LiveGamepadState(
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val rightX: Float = 0f,
    val rightY: Float = 0f,
    val pressedButtons: Set<String> = emptySet()
)

object GamepadUtils {

    fun getConnectedGamepads(context: Context): List<ConnectedGamepadInfo> {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return emptyList()
        return inputManager.inputDeviceIds.toList().mapNotNull { id ->
            val dev = inputManager.getInputDevice(id) ?: return@mapNotNull null
            if (isGamepadDevice(dev)) {
                ConnectedGamepadInfo(id = id, name = dev.name ?: "Game Controller")
            } else null
        }
    }

    fun isGamepadDevice(device: InputDevice?): Boolean {
        if (device == null) return false
        val sources = device.sources
        val hasGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        return (hasGamepad || hasJoystick) && !device.isVirtual
    }

    fun keyCodeToGamepadName(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "A"
        KeyEvent.KEYCODE_BUTTON_B -> "B"
        KeyEvent.KEYCODE_BUTTON_X -> "X"
        KeyEvent.KEYCODE_BUTTON_Y -> "Y"
        KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
        KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
        KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
        KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
        KeyEvent.KEYCODE_BUTTON_START -> "START"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
        KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
        KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
        KeyEvent.KEYCODE_DPAD_UP -> "DPAD_UP"
        KeyEvent.KEYCODE_DPAD_DOWN -> "DPAD_DOWN"
        KeyEvent.KEYCODE_DPAD_LEFT -> "DPAD_LEFT"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "DPAD_RIGHT"
        else -> null
    }

    fun applyDeadzone(value: Float, deadzone: Float): Float {
        return if (abs(value) < deadzone) 0f else value
    }

    fun buildGamepadApiSyncScript(state: LiveGamepadState): String {
        val buttonsMap = listOf(
            "A", "B", "X", "Y", "L1", "R1", "L2", "R2",
            "SELECT", "START", "L3", "R3",
            "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT"
        ).joinToString(",") { name ->
            val pressed = if (state.pressedButtons.contains(name)) "true" else "false"
            "{pressed:$pressed,touched:$pressed,value:${if (state.pressedButtons.contains(name)) 1 else 0}}"
        }
        return """
            (function(){
                window.__gvGamepadState = {
                    id: 'GameVerse Virtualized Controller (STANDARD GAMEPAD)',
                    index: 0,
                    connected: true,
                    mapping: 'standard',
                    axes: [${state.leftX}, ${state.leftY}, ${state.rightX}, ${state.rightY}],
                    buttons: [$buttonsMap],
                    timestamp: performance.now()
                };
                if (!window.__gvGamepadPatched && navigator.getGamepads) {
                    window.__gvGamepadPatched = true;
                    const orig = navigator.getGamepads.bind(navigator);
                    navigator.getGamepads = function() {
                        const nativePads = orig ? Array.from(orig()) : [];
                        if (window.__gvGamepadState && (!nativePads[0])) {
                            nativePads[0] = window.__gvGamepadState;
                        }
                        return nativePads;
                    };
                }
            })();
        """.trimIndent()
    }
}

class GamepadInputProcessor(
    private val onKeyMapped: (androidKeyCode: Int, jsKey: String, jsCode: String, mouseAction: String, isDown: Boolean) -> Unit,
    private val onMouseLookDelta: (dx: Float, dy: Float) -> Unit,
    private val onLiveStateChanged: (LiveGamepadState) -> Unit
) {
    private var activeWasdKeys = mutableSetOf<String>()
    private var liveState = LiveGamepadState()

    fun handleKeyEvent(event: KeyEvent, profile: GamepadProfile): Boolean {
        if (!GamepadUtils.isGamepadDevice(event.device) &&
            (event.source and InputDevice.SOURCE_DPAD) != InputDevice.SOURCE_DPAD
        ) {
            return false
        }
        val btnName = GamepadUtils.keyCodeToGamepadName(event.keyCode) ?: return false
        val isDown = event.action == KeyEvent.ACTION_DOWN
        if (event.repeatCount > 0 && isDown) return true

        val updatedSet = liveState.pressedButtons.toMutableSet()
        if (isDown) updatedSet.add(btnName) else updatedSet.remove(btnName)
        liveState = liveState.copy(pressedButtons = updatedSet)
        onLiveStateChanged(liveState)

        // Direct D-pad defaults
        when (btnName) {
            "DPAD_UP" -> {
                onKeyMapped(KeyEvent.KEYCODE_DPAD_UP, "ArrowUp", "ArrowUp", "NONE", isDown)
                return true
            }
            "DPAD_DOWN" -> {
                onKeyMapped(KeyEvent.KEYCODE_DPAD_DOWN, "ArrowDown", "ArrowDown", "NONE", isDown)
                return true
            }
            "DPAD_LEFT" -> {
                onKeyMapped(KeyEvent.KEYCODE_DPAD_LEFT, "ArrowLeft", "ArrowLeft", "NONE", isDown)
                return true
            }
            "DPAD_RIGHT" -> {
                onKeyMapped(KeyEvent.KEYCODE_DPAD_RIGHT, "ArrowRight", "ArrowRight", "NONE", isDown)
                return true
            }
        }

        val binding = profile.bindings.firstOrNull { it.gamepadButtonName == btnName }
        if (binding != null) {
            onKeyMapped(
                binding.targetAndroidKeyCode,
                binding.targetJsKey,
                binding.targetJsCode,
                binding.targetMouseAction,
                isDown
            )
            return true
        }
        return false
    }

    fun handleMotionEvent(event: MotionEvent, profile: GamepadProfile): Boolean {
        if (!GamepadUtils.isGamepadDevice(event.device)) return false
        if (event.action != MotionEvent.ACTION_MOVE) return false

        val dz = profile.deadzone
        val sens = profile.sensitivity

        val lx = GamepadUtils.applyDeadzone(event.getAxisValue(MotionEvent.AXIS_X), dz)
        val ly = GamepadUtils.applyDeadzone(event.getAxisValue(MotionEvent.AXIS_Y), dz)
        val rx = GamepadUtils.applyDeadzone(event.getAxisValue(MotionEvent.AXIS_Z), dz)
        val ry = GamepadUtils.applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RZ), dz)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

        liveState = liveState.copy(leftX = lx, leftY = ly, rightX = rx, rightY = ry)
        onLiveStateChanged(liveState)

        // Left stick / Hat -> WASD or Arrow keys
        val desired = mutableSetOf<String>()
        val effX = if (abs(hatX) > 0.5f) hatX else lx
        val effY = if (abs(hatY) > 0.5f) hatY else ly

        if (profile.leftStickAsWasd) {
            if (effY < -0.35f) desired.add("W")
            if (effY > 0.35f) desired.add("S")
            if (effX < -0.35f) desired.add("A")
            if (effX > 0.35f) desired.add("D")
        } else {
            if (effY < -0.35f) desired.add("UP")
            if (effY > 0.35f) desired.add("DOWN")
            if (effX < -0.35f) desired.add("LEFT")
            if (effX > 0.35f) desired.add("RIGHT")
        }

        val released = activeWasdKeys - desired
        val pressed = desired - activeWasdKeys

        released.forEach { k -> dispatchDirectionKey(k, false) }
        pressed.forEach { k -> dispatchDirectionKey(k, true) }
        activeWasdKeys = desired

        // Right stick -> Mouse camera look for PC games
        if (profile.rightStickAsMouse && (rx != 0f || ry != 0f)) {
            onMouseLookDelta(rx * 18f * sens, ry * 18f * sens)
        }

        return true
    }

    private fun dispatchDirectionKey(tag: String, isDown: Boolean) {
        when (tag) {
            "W" -> onKeyMapped(KeyEvent.KEYCODE_W, "w", "KeyW", "NONE", isDown)
            "S" -> onKeyMapped(KeyEvent.KEYCODE_S, "s", "KeyS", "NONE", isDown)
            "A" -> onKeyMapped(KeyEvent.KEYCODE_A, "a", "KeyA", "NONE", isDown)
            "D" -> onKeyMapped(KeyEvent.KEYCODE_D, "d", "KeyD", "NONE", isDown)
            "UP" -> onKeyMapped(KeyEvent.KEYCODE_DPAD_UP, "ArrowUp", "ArrowUp", "NONE", isDown)
            "DOWN" -> onKeyMapped(KeyEvent.KEYCODE_DPAD_DOWN, "ArrowDown", "ArrowDown", "NONE", isDown)
            "LEFT" -> onKeyMapped(KeyEvent.KEYCODE_DPAD_LEFT, "ArrowLeft", "ArrowLeft", "NONE", isDown)
            "RIGHT" -> onKeyMapped(KeyEvent.KEYCODE_DPAD_RIGHT, "ArrowRight", "ArrowRight", "NONE", isDown)
        }
    }
}
