package com.example.ui.player

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.data.model.GamepadProfile
import com.example.data.model.TransportType
import kotlin.math.abs

data class ConnectedGamepadInfo(
    val id: Int,
    val name: String,
    val brandHint: String = "Generic",
    val transport: TransportType = TransportType.WIRELESS_OTHER,
    val batteryPercent: Int? = null
)

data class LiveGamepadState(
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val rightX: Float = 0f,
    val rightY: Float = 0f,
    val rawLeftX: Float = 0f,
    val rawLeftY: Float = 0f,
    val rawRightX: Float = 0f,
    val rawRightY: Float = 0f,
    val l2Value: Float = 0f,
    val r2Value: Float = 0f,
    val pressedButtons: Set<String> = emptySet(),
    val lastDeviceName: String = ""
)

object GamepadUtils {

    fun getConnectedGamepads(context: Context): List<ConnectedGamepadInfo> {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return emptyList()
        return inputManager.inputDeviceIds.toList().mapNotNull { id ->
            val dev = inputManager.getInputDevice(id) ?: return@mapNotNull null
            if (isGamepadDevice(dev)) {
                val battery = readBatteryPercent(dev)
                ConnectedGamepadInfo(
                    id = id,
                    name = dev.name ?: "Game Controller",
                    brandHint = detectControllerBrand(dev.name.orEmpty(), dev.vendorId),
                    transport = detectTransport(dev),
                    batteryPercent = battery
                )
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

    fun detectControllerBrand(name: String, vendorId: Int): String {
        val lower = name.lowercase()
        return when {
            lower.contains("xbox") || vendorId == 0x045E -> "Xbox Controller"
            lower.contains("dualsense") || lower.contains("dualshock") || lower.contains("playstation") ||
                lower.contains("wireless controller") || vendorId == 0x054C -> "PlayStation Controller"
            lower.contains("nintendo") || lower.contains("pro controller") || vendorId == 0x057E -> "Nintendo Controller"
            lower.contains("gamesir") || lower.contains("8bitdo") || lower.contains("razer") || lower.contains("backbone") -> name.take(24)
            else -> "Android Gamepad"
        }
    }

    fun detectTransport(device: InputDevice): TransportType {
        val desc = device.descriptor.orEmpty().lowercase()
        val name = device.name.orEmpty().lowercase()
        val isExternal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) device.isExternal else true
        return when {
            desc.contains("bt") || desc.contains("bluetooth") || name.contains("bluetooth") || name.contains("wireless") ->
                TransportType.BLUETOOTH
            desc.contains("usb") || device.vendorId > 0 && isExternal && !desc.contains("uhid") ->
                TransportType.USB
            isExternal -> TransportType.BLUETOOTH
            else -> TransportType.WIRELESS_OTHER
        }
    }

    fun readBatteryPercent(device: InputDevice): Int? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return runCatching {
                val state = device.batteryState
                if (state.isPresent && !state.capacity.isNaN() && state.capacity >= 0f) {
                    (state.capacity * 100f).toInt().coerceIn(0, 100)
                } else null
            }.getOrNull()
        }
        return null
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

    fun buildGamepadApiSyncScript(state: LiveGamepadState, padCount: Int = 1): String {
        val buttonsMap = listOf(
            "A", "B", "X", "Y", "L1", "R1", "L2", "R2",
            "SELECT", "START", "L3", "R3",
            "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT"
        ).joinToString(",") { name ->
            val pressed = state.pressedButtons.contains(name)
            val analogVal = when (name) {
                "L2" -> if (state.l2Value > 0.05f) state.l2Value else if (pressed) 1f else 0f
                "R2" -> if (state.r2Value > 0.05f) state.r2Value else if (pressed) 1f else 0f
                else -> if (pressed) 1f else 0f
            }
            val isPressed = pressed || analogVal > 0.45f
            "{pressed:$isPressed,touched:$isPressed,value:$analogVal}"
        }
        return """
            (function(){
                var activeCount = ${padCount.coerceAtLeast(1)};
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
                        if (window.__gvGamepadState && !nativePads[0]) {
                            nativePads[0] = window.__gvGamepadState;
                        }
                        for (var i = 1; i < activeCount; i++) {
                            if (!nativePads[i]) {
                                nativePads[i] = {
                                    id: 'GameVerse External Controller #' + (i + 1) + ' (STANDARD GAMEPAD)',
                                    index: i,
                                    connected: true,
                                    mapping: 'standard',
                                    axes: [0,0,0,0],
                                    buttons: window.__gvGamepadState.buttons,
                                    timestamp: performance.now()
                                };
                            }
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
    private var analogL2Pressed = false
    private var analogR2Pressed = false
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
        liveState = liveState.copy(
            pressedButtons = updatedSet,
            lastDeviceName = event.device?.name.orEmpty()
        )
        onLiveStateChanged(liveState)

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
        return false
    }

    fun handleMotionEvent(event: MotionEvent, profile: GamepadProfile): Boolean {
        if (!GamepadUtils.isGamepadDevice(event.device)) return false
        if (event.action != MotionEvent.ACTION_MOVE) return false

        val dz = profile.deadzone
        val sens = profile.sensitivity
        val cal = profile.calibration

        val rawLx = event.getAxisValue(MotionEvent.AXIS_X)
        val rawLy = event.getAxisValue(MotionEvent.AXIS_Y)
        val rawRx = event.getAxisValue(MotionEvent.AXIS_Z)
        val rawRy = event.getAxisValue(MotionEvent.AXIS_RZ)

        val lx = GamepadUtils.applyDeadzone((rawLx - cal.leftCenterX).coerceIn(-1f, 1f), dz)
        val ly = GamepadUtils.applyDeadzone((rawLy - cal.leftCenterY).coerceIn(-1f, 1f), dz)
        val rx = GamepadUtils.applyDeadzone((rawRx - cal.rightCenterX).coerceIn(-1f, 1f), dz)
        val ryBase = GamepadUtils.applyDeadzone((rawRy - cal.rightCenterY).coerceIn(-1f, 1f), dz)
        val ry = if (cal.invertRightY) -ryBase else ryBase

        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

        val l2Axis = maxOf(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
        val r2Axis = maxOf(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))

        val nextL2Down = l2Axis > 0.45f
        val nextR2Down = r2Axis > 0.45f
        val updatedButtons = liveState.pressedButtons.toMutableSet()
        if (nextL2Down) updatedButtons.add("L2") else updatedButtons.remove("L2")
        if (nextR2Down) updatedButtons.add("R2") else updatedButtons.remove("R2")

        if (nextL2Down != analogL2Pressed) {
            analogL2Pressed = nextL2Down
            profile.bindings.firstOrNull { it.gamepadButtonName == "L2" }?.let { b ->
                onKeyMapped(b.targetAndroidKeyCode, b.targetJsKey, b.targetJsCode, b.targetMouseAction, nextL2Down)
            }
        }
        if (nextR2Down != analogR2Pressed) {
            analogR2Pressed = nextR2Down
            profile.bindings.firstOrNull { it.gamepadButtonName == "R2" }?.let { b ->
                onKeyMapped(b.targetAndroidKeyCode, b.targetJsKey, b.targetJsCode, b.targetMouseAction, nextR2Down)
            }
        }

        liveState = liveState.copy(
            leftX = lx,
            leftY = ly,
            rightX = rx,
            rightY = ry,
            rawLeftX = rawLx,
            rawLeftY = rawLy,
            rawRightX = rawRx,
            rawRightY = rawRy,
            l2Value = l2Axis,
            r2Value = r2Axis,
            pressedButtons = updatedButtons,
            lastDeviceName = event.device?.name.orEmpty()
        )
        onLiveStateChanged(liveState)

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
