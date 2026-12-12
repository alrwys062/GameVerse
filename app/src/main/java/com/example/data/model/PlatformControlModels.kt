package com.example.data.model

import android.view.KeyEvent
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.PrimaryPurple
import kotlinx.serialization.Serializable

@Serializable
enum class GameGenreTag(
    val arabicLabel: String,
    val englishLabel: String,
    val colorHex: Long
) {
    ACTION_FIGHTING("الأكشن والقتال", "Action & Fighting", 0xFFFF5C8A),
    FPS_WAR("الحرب والتصويب FPS", "FPS & War", 0xFFFF8C42),
    RACING("السيارات والسباقات", "Cars & Racing", 0xFF22D3EE),
    OPEN_WORLD("العالم المفتوح", "Open World", 0xFF34D399),
    ADVENTURE("المغامرات", "Adventure", 0xFF7C5CFF),
    SIMULATION("المحاكاة", "Simulation", 0xFFFFC53D),
    HORROR("الرعب", "Horror", 0xFFE11D48),
    PUZZLE("الذكاء والألغاز", "Puzzle & Brain", 0xFF38BDF8),
    SPORTS("كرة القدم والرياضة", "Football & Sports", 0xFF10B981),
    KIDS("ألعاب الأطفال", "Kids", 0xFFF472B6),
    ARCADE("Arcade", "Arcade", 0xFFA78BFA),
    HTML5("HTML5", "HTML5", 0xFF22D3EE),
    MULTIPLAYER("Multiplayer", "Multiplayer", 0xFF34D399),
    RETRO("كلاسيكية Retro", "Classic Retro", 0xFFFFC53D),
    INDIE("ألعاب Indie", "Indie Games", 0xFF9B7BFF);

    fun color(): Color = Color(colorHex)
}

@Serializable
enum class ButtonShape(val arabicLabel: String, val englishLabel: String) {
    CIRCLE("دائري", "Circle"),
    ROUNDED_SQUARE("مربع ناعم", "Rounded"),
    PILL("كبسولة", "Pill")
}

@Serializable
enum class LayoutPreset(val arabicLabel: String, val englishLabel: String) {
    CLASSIC_GAMEPAD("تخطيط يد التحكم الكلاسيكي", "Classic Gamepad Layout"),
    FPS("تخطيط التصويب FPS", "FPS Layout"),
    RACING("تخطيط السباقات", "Racing Layout"),
    ADVENTURE("تخطيط المغامرات", "Adventure Layout"),
    FIGHTING("تخطيط القتال", "Fighting Layout"),
    CUSTOM("تخطيط مخصص", "Custom Layout")
}

@Serializable
data class StickCalibration(
    val leftCenterX: Float = 0f,
    val leftCenterY: Float = 0f,
    val rightCenterX: Float = 0f,
    val rightCenterY: Float = 0f,
    val invertRightY: Boolean = false
)

@Serializable
data class KeyboardActionBinding(
    val actionId: String,
    val actionLabelAr: String,
    val actionLabelEn: String,
    val primaryKeyCode: Int,
    val primaryKeyName: String,
    val targetJsKey: String,
    val targetJsCode: String,
    val targetMouseAction: String = "NONE",
    val virtualOffsetX: Float = 0f,
    val virtualOffsetY: Float = 0f
)

@Serializable
data class KeyboardMappingProfile(
    val gameId: String = "global_default",
    val useArrowsInsteadOfWasd: Boolean = false,
    val functionKeysEnabled: Boolean = true,
    val hudToggleShortcut: String = "Alt+H",
    val mouseCaptureShortcut: String = "Alt+M",
    val bindings: List<KeyboardActionBinding> = defaultKeyboardBindings()
)

fun defaultKeyboardBindings(): List<KeyboardActionBinding> = listOf(
    KeyboardActionBinding("move_up", "التقدم للأمام", "Move Forward", KeyEvent.KEYCODE_W, "W", "w", "KeyW", virtualOffsetX = 0f, virtualOffsetY = -56f),
    KeyboardActionBinding("move_down", "التراجع للخلف", "Move Back", KeyEvent.KEYCODE_S, "S", "s", "KeyS", virtualOffsetX = 0f, virtualOffsetY = 56f),
    KeyboardActionBinding("move_left", "التحرك يساراً", "Move Left", KeyEvent.KEYCODE_A, "A", "a", "KeyA", virtualOffsetX = -56f, virtualOffsetY = 0f),
    KeyboardActionBinding("move_right", "التحرك يميناً", "Move Right", KeyEvent.KEYCODE_D, "D", "d", "KeyD", virtualOffsetX = 56f, virtualOffsetY = 0f),
    KeyboardActionBinding("fire", "إطلاق النار", "Fire / Attack", KeyEvent.KEYCODE_J, "J", "MOUSE_LEFT", "MouseLeft", targetMouseAction = "LEFT_CLICK", virtualOffsetX = 120f, virtualOffsetY = 20f),
    KeyboardActionBinding("aim", "التصويب", "Aim / Scope", KeyEvent.KEYCODE_K, "K", "MOUSE_RIGHT", "MouseRight", targetMouseAction = "RIGHT_CLICK", virtualOffsetX = 120f, virtualOffsetY = -44f),
    KeyboardActionBinding("jump", "القفز", "Jump", KeyEvent.KEYCODE_SPACE, "Space", " ", "Space", virtualOffsetX = 56f, virtualOffsetY = 30f),
    KeyboardActionBinding("crouch", "الانحناء", "Crouch", KeyEvent.KEYCODE_C, "C", "Control", "ControlLeft", virtualOffsetX = -10f, virtualOffsetY = 30f),
    KeyboardActionBinding("sprint", "الجري السريع", "Sprint", KeyEvent.KEYCODE_SHIFT_LEFT, "Shift", "Shift", "ShiftLeft", virtualOffsetX = -110f, virtualOffsetY = -40f),
    KeyboardActionBinding("reload", "إعادة التلقيم", "Reload", KeyEvent.KEYCODE_R, "R", "r", "KeyR", virtualOffsetX = 56f, virtualOffsetY = -44f),
    KeyboardActionBinding("interact", "تفاعل / استخدام", "Interact", KeyEvent.KEYCODE_E, "E", "e", "KeyE", virtualOffsetX = -10f, virtualOffsetY = -44f)
)

@Serializable
data class MouseControlProfile(
    val gameId: String = "global_default",
    val pointerSpeed: Float = 1.0f,
    val moveSensitivity: Float = 1.0f,
    val aimSensitivity: Float = 1.2f,
    val hideCursorInGame: Boolean = false,
    val enablePointerCapture: Boolean = true,
    val fpsMode: Boolean = true,
    val leftButtonAction: String = "LEFT_CLICK",
    val rightButtonAction: String = "RIGHT_CLICK",
    val middleButtonAction: String = "KEY_R",
    val scrollUpAction: String = "WHEEL_UP",
    val scrollDownAction: String = "WHEEL_DOWN"
)

@Serializable
data class GamingModeConfig(
    val hideToolbar: Boolean = false,
    val hideMenusAndBadges: Boolean = false,
    val lockControlLayout: Boolean = false,
    val hideTouchControls: Boolean = false,
    val fullscreenEnabled: Boolean = true,
    val preventAccidentalTouches: Boolean = true,
    val gamepadWithoutTouch: Boolean = true,
    val hudToggleShortcut: String = "Alt+H"
)

@Serializable
data class ControlProfile(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val preset: LayoutPreset,
    val controlMode: ControlMode = ControlMode.CONSOLE,
    val isBuiltIn: Boolean = false,
    val touchScale: Float = 1.0f,
    val touchAlpha: Float = 0.88f,
    val joystickScale: Float = 1.0f,
    val buttonSpacing: Float = 1.0f,
    val moveSensitivity: Float = 1.0f,
    val aimSensitivity: Float = 1.2f,
    val buttonShape: ButtonShape = ButtonShape.CIRCLE,
    val gamepadProfile: GamepadProfile = GamepadProfile(gameId = id),
    val keyboardProfile: KeyboardMappingProfile = KeyboardMappingProfile(gameId = id),
    val mouseProfile: MouseControlProfile = MouseControlProfile(gameId = id),
    val gamingMode: GamingModeConfig = GamingModeConfig()
)

enum class HardwareDeviceType(val arabicLabel: String, val englishLabel: String, val accent: Color) {
    GAMEPAD("يد تحكم", "Gamepad", AccentGreen),
    KEYBOARD("لوحة مفاتيح", "Keyboard", AccentCyan),
    MOUSE("فأرة (ماوس)", "Mouse", PrimaryPurple)
}

enum class TransportType(val arabicLabel: String, val englishLabel: String) {
    BLUETOOTH("بلوتوث", "Bluetooth"),
    USB("USB", "USB"),
    WIRELESS_OTHER("لاسلكي / نظام", "Wireless / Built-in")
}

data class ExternalInputDeviceInfo(
    val id: Int,
    val name: String,
    val descriptor: String,
    val vendorId: Int,
    val productId: Int,
    val deviceType: HardwareDeviceType,
    val transport: TransportType,
    val brandHint: String,
    val batteryPercent: Int? = null,
    val supportsPointerCapture: Boolean = false
)

data class LiveKeyPressRecord(
    val keyCode: Int,
    val keyName: String,
    val jsCode: String,
    val sourceLabel: String,
    val timestampMs: Long
)

data class LiveMouseMonitorState(
    val lastDeltaX: Float = 0f,
    val lastDeltaY: Float = 0f,
    val lastScrollY: Float = 0f,
    val pressedButtons: Set<String> = emptySet(),
    val isPointerCaptured: Boolean = false
)
