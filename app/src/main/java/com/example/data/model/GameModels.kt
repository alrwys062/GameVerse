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
enum class SiteCategory(
    val arabicLabel: String,
    val englishLabel: String,
    val badgeColorHex: Long
) {
    BROWSER("متصفح", "Browser", 0xFFFF5C8A),
    ANDROID_ONLINE("أندرويد أونلاين", "Android Online", 0xFF22D3EE),
    CLOUD_PC("سحابي (كمبيوتر)", "Cloud PC", 0xFF34D399),
    CLASSIC_PC("كمبيوتر قديم", "Classic PC / DOS", 0xFFFFC53D),
    FLASH("فلاش", "Flash", 0xFFFF8C42);

    fun color(): Color = Color(badgeColorHex)
}

@Serializable
data class GameSite(
    val id: String,
    val name: String,
    val url: String,
    val category: SiteCategory,
    val isCustom: Boolean = false,
    val requiresPcControls: Boolean = false,
    val descriptionAr: String? = null,
    val descriptionEn: String? = null,
    val featuredBadge: String? = null,
    val genreTags: List<GameGenreTag> = emptyList(),
    val iconSymbol: String? = null,
    val imageUri: String? = null,
    val customAccentColorHex: Long? = null,
    val openExternalBrowser: Boolean = false
) {
    fun initialLetter(): String {
        val customIcon = iconSymbol?.trim()
        if (!customIcon.isNullOrEmpty()) return customIcon.take(2)
        val clean = name.trim()
        return if (clean.isNotEmpty()) clean.first().toString() else "G"
    }

    fun accentColor(): Color {
        customAccentColorHex?.let { return Color(it) }
        val palette = listOf(AccentCyan, AccentPink, AccentGold, PrimaryPurple, AccentOrange, AccentGreen)
        val index = kotlin.math.abs(id.hashCode()) % palette.size
        return palette[index]
    }
}

enum class OfflineGameType(
    val arabicLabel: String,
    val englishLabel: String,
    val badgeColor: Color
) {
    BUILTIN_HTML5("HTML5 مدمجة", "Built-in HTML5", AccentCyan),
    IMPORTED_HTML5("HTML5 مستوردة", "Imported HTML5", PrimaryPurple),
    SWF_RUFFLE("فلاش (Ruffle)", "Flash (SWF)", AccentOrange),
    DOS_JSDOS("دوس (js-dos)", "DOS (js-dos)", AccentGold),
    ROM_NES("NES", "NES", AccentPink),
    ROM_SNES("SNES", "SNES", PrimaryPurple),
    ROM_GBA("GBA", "GBA", AccentCyan),
    ROM_GENESIS("Genesis", "Genesis", AccentGreen),
    ROM_PS1("PS1", "PlayStation 1", AccentOrange)
}

data class OfflineGame(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val type: OfflineGameType,
    val launchUrl: String,
    val cardColor: Color,
    val isBuiltIn: Boolean = true,
    val fileSizeBytes: Long = 0L,
    val addedAt: Long = 0L
)

data class HomeCategoryTile(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val circleColor: Color,
    val siteCategory: SiteCategory? = null,
    val openOffline: Boolean = false
)

val defaultHomeCategories = listOf(
    HomeCategoryTile(
        id = "cat_android",
        titleAr = "ألعاب أندرويد",
        titleEn = "Android Games",
        circleColor = AccentCyan,
        siteCategory = SiteCategory.ANDROID_ONLINE
    ),
    HomeCategoryTile(
        id = "cat_browser",
        titleAr = "ألعاب متصفح",
        titleEn = "Browser Games",
        circleColor = AccentPink,
        siteCategory = SiteCategory.BROWSER
    ),
    HomeCategoryTile(
        id = "cat_classic",
        titleAr = "كمبيوتر قديمة",
        titleEn = "Classic PC",
        circleColor = AccentGold,
        siteCategory = SiteCategory.CLASSIC_PC
    ),
    HomeCategoryTile(
        id = "cat_retro",
        titleAr = "ألعاب ريترو",
        titleEn = "Retro & ROMs",
        circleColor = PrimaryPurple,
        openOffline = true
    ),
    HomeCategoryTile(
        id = "cat_flash",
        titleAr = "ألعاب فلاش",
        titleEn = "Flash Games",
        circleColor = AccentOrange,
        siteCategory = SiteCategory.FLASH
    ),
    HomeCategoryTile(
        id = "cat_cloud",
        titleAr = "ألعاب سحابية",
        titleEn = "Cloud Gaming",
        circleColor = AccentGreen,
        siteCategory = SiteCategory.CLOUD_PC
    )
)

@Serializable
enum class ControlMode {
    CONSOLE,
    PC
}

@Serializable
enum class VideoFilterMode(val arabicLabel: String, val englishLabel: String) {
    NONE("بدون فلتر", "None"),
    CRT("شاشة CRT", "CRT Scanlines"),
    SMOOTH("تنعيم الصورة", "Smooth"),
    RETRO("ريترو دافئ", "Retro Warm")
}

@Serializable
enum class AspectRatioMode(val arabicLabel: String, val englishLabel: String) {
    FIT("ملائم للشاشة", "Fit Screen"),
    STRETCH("ملء الشاشة", "Stretch"),
    RATIO_4_3("4:3 كلاسيك", "4:3 Classic"),
    RATIO_16_9("16:9 عريض", "16:9 Wide")
}

@Serializable
enum class PerformanceQuality(val arabicLabel: String, val englishLabel: String) {
    HIGH("عالية (60 FPS)", "High (60 FPS)"),
    BALANCED("متوازنة", "Balanced"),
    SAVER("توفير البطارية", "Battery Saver")
}

@Serializable
data class TouchControlConfig(
    val id: String,
    val label: String,
    val androidKeyCode: Int,
    val jsKey: String,
    val jsCode: String,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val alpha: Float = 0.85f,
    val colorHex: Long? = null,
    val shape: ButtonShape? = null,
    val visible: Boolean = true
)

@Serializable
data class GameControlLayout(
    val gameId: String,
    val mode: ControlMode = ControlMode.CONSOLE,
    val buttons: List<TouchControlConfig> = emptyList(),
    val globalScale: Float = 1f,
    val globalAlpha: Float = 0.88f,
    val preset: LayoutPreset = LayoutPreset.CLASSIC_GAMEPAD,
    val buttonSpacing: Float = 1.0f,
    val joystickScale: Float = 1.0f,
    val moveSensitivity: Float = 1.0f,
    val aimSensitivity: Float = 1.2f,
    val defaultShape: ButtonShape = ButtonShape.CIRCLE,
    val isLayoutLocked: Boolean = false
)

@Serializable
data class GamepadBinding(
    val gamepadButtonName: String,
    val targetAndroidKeyCode: Int,
    val targetJsKey: String,
    val targetJsCode: String,
    val targetMouseAction: String = "NONE" // "NONE", "LEFT_CLICK", "RIGHT_CLICK"
)

@Serializable
data class GamepadProfile(
    val gameId: String,
    val leftStickAsWasd: Boolean = false,
    val rightStickAsMouse: Boolean = false,
    val deadzone: Float = 0.15f,
    val sensitivity: Float = 1.0f,
    val multiControllerEnabled: Boolean = true,
    val calibration: StickCalibration = StickCalibration(),
    val bindings: List<GamepadBinding> = defaultGamepadBindings()
)

fun defaultGamepadBindings(): List<GamepadBinding> = listOf(
    GamepadBinding("A", KeyEvent.KEYCODE_SPACE, " ", "Space", "NONE"),
    GamepadBinding("B", KeyEvent.KEYCODE_X, "x", "KeyX", "NONE"),
    GamepadBinding("X", KeyEvent.KEYCODE_Z, "z", "KeyZ", "NONE"),
    GamepadBinding("Y", KeyEvent.KEYCODE_R, "r", "KeyR", "NONE"),
    GamepadBinding("L1", KeyEvent.KEYCODE_Q, "q", "KeyQ", "RIGHT_CLICK"),
    GamepadBinding("R1", KeyEvent.KEYCODE_E, "e", "KeyE", "LEFT_CLICK"),
    GamepadBinding("L2", KeyEvent.KEYCODE_CTRL_LEFT, "Control", "ControlLeft", "RIGHT_CLICK"),
    GamepadBinding("R2", KeyEvent.KEYCODE_F, "f", "KeyF", "LEFT_CLICK"),
    GamepadBinding("L3", KeyEvent.KEYCODE_SHIFT_LEFT, "Shift", "ShiftLeft", "NONE"),
    GamepadBinding("R3", KeyEvent.KEYCODE_C, "c", "KeyC", "NONE"),
    GamepadBinding("START", KeyEvent.KEYCODE_ENTER, "Enter", "Enter", "NONE"),
    GamepadBinding("SELECT", KeyEvent.KEYCODE_TAB, "Tab", "Tab", "NONE"),
    GamepadBinding("DPAD_UP", KeyEvent.KEYCODE_DPAD_UP, "ArrowUp", "ArrowUp", "NONE"),
    GamepadBinding("DPAD_DOWN", KeyEvent.KEYCODE_DPAD_DOWN, "ArrowDown", "ArrowDown", "NONE"),
    GamepadBinding("DPAD_LEFT", KeyEvent.KEYCODE_DPAD_LEFT, "ArrowLeft", "ArrowLeft", "NONE"),
    GamepadBinding("DPAD_RIGHT", KeyEvent.KEYCODE_DPAD_RIGHT, "ArrowRight", "ArrowRight", "NONE")
)

@Serializable
data class SiteOverrideSettings(
    val siteId: String,
    val desktopMode: Boolean? = null,
    val muted: Boolean = false,
    val orientation: String = "AUTO", // "AUTO", "LANDSCAPE", "PORTRAIT"
    val controlMode: String = "AUTO", // "AUTO", "CONSOLE", "PC"
    val toolbarLocked: Boolean = false,
    val showVirtualControls: Boolean? = null,
    val immersiveCleanMode: Boolean = false,
    val assignedProfileId: String? = null,
    val gamingMode: GamingModeConfig? = null
)

@Serializable
data class AppSettings(
    val darkMode: Boolean = true,
    val isArabicRtl: Boolean = true,
    val parentalLockEnabled: Boolean = false,
    val parentalPinHash: String = "",
    val keepScreenOn: Boolean = true,
    val autoRotateInPlayer: Boolean = true,
    val blockPopups: Boolean = true,
    val defaultDesktopMode: Boolean = false,
    // Controls
    val hapticFeedbackEnabled: Boolean = true,
    val defaultControlMode: String = "AUTO",
    val controlScale: Float = 1.0f,
    val controlAlpha: Float = 0.88f,
    // Gamepad
    val autoHideTouchOnGamepad: Boolean = true,
    val gamepadDeadzone: Float = 0.15f,
    val gamepadSensitivity: Float = 1.2f,
    // Browser
    val adBlockerEnabled: Boolean = true,
    val safeBrowsingEnabled: Boolean = true,
    val cacheBoostEnabled: Boolean = true,
    val autoRetryOnFailure: Boolean = true,
    // Performance & Screen & Audio
    val showFpsCounter: Boolean = false,
    val batterySaverMode: Boolean = false,
    val performanceQuality: String = PerformanceQuality.BALANCED.name,
    val videoFilter: String = VideoFilterMode.NONE.name,
    val aspectRatio: String = AspectRatioMode.FIT.name,
    val soundEnabled: Boolean = true,
    // Active Profile & External Devices
    val activeProfileId: String = "profile_gamepad_pro",
    val disconnectAlertEnabled: Boolean = true,
    // Gemini REST Model (used when user supplies their own Gemini API key)
    val geminiRestModel: String = "gemini-3.5-flash-lite"
)
