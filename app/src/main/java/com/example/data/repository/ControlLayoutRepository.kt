package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.view.KeyEvent
import com.example.data.model.ButtonShape
import com.example.data.model.ControlMode
import com.example.data.model.GameControlLayout
import com.example.data.model.GamepadProfile
import com.example.data.model.LayoutPreset
import com.example.data.model.SiteOverrideSettings
import com.example.data.model.TouchControlConfig
import com.example.data.model.defaultGamepadBindings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ControlLayoutRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val layoutsDir: File
        get() = File(context.filesDir, "control_layouts").apply { mkdirs() }

    private val gamepadDir: File
        get() = File(context.filesDir, "gamepad_profiles").apply { mkdirs() }

    private val siteOverridesDir: File
        get() = File(context.filesDir, "site_overrides").apply { mkdirs() }

    private fun sanitizeId(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "default" }

    // --- Touch Control Layouts ---

    suspend fun getControlLayout(gameId: String, defaultMode: ControlMode): GameControlLayout =
        withContext(Dispatchers.IO) {
            val file = File(layoutsDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) {
                runCatching {
                    json.decodeFromString<GameControlLayout>(file.readText())
                }.getOrNull()?.let { return@withContext it }
            }
            defaultLayoutFor(gameId, defaultMode)
        }

    suspend fun saveControlLayout(layout: GameControlLayout) = withContext(Dispatchers.IO) {
        val file = File(layoutsDir, "${sanitizeId(layout.gameId)}.json")
        file.writeText(json.encodeToString(layout))
    }

    suspend fun resetControlLayout(gameId: String, mode: ControlMode): GameControlLayout =
        withContext(Dispatchers.IO) {
            val file = File(layoutsDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) file.delete()
            defaultLayoutFor(gameId, mode)
        }

    fun layoutForPreset(gameId: String, preset: LayoutPreset): GameControlLayout {
        return when (preset) {
            LayoutPreset.FPS -> defaultLayoutFor(gameId, ControlMode.PC).copy(
                preset = LayoutPreset.FPS,
                aimSensitivity = 1.4f,
                moveSensitivity = 1.15f,
                defaultShape = ButtonShape.CIRCLE
            )
            LayoutPreset.RACING -> GameControlLayout(
                gameId = gameId,
                mode = ControlMode.CONSOLE,
                preset = LayoutPreset.RACING,
                defaultShape = ButtonShape.ROUNDED_SQUARE,
                buttonSpacing = 1.1f,
                buttons = listOf(
                    TouchControlConfig("btn_a", "GAS", KeyEvent.KEYCODE_DPAD_UP, "ArrowUp", "ArrowUp", colorHex = 0xFF34D399, shape = ButtonShape.ROUNDED_SQUARE),
                    TouchControlConfig("btn_b", "BRK", KeyEvent.KEYCODE_DPAD_DOWN, "ArrowDown", "ArrowDown", colorHex = 0xFFFF5C8A, shape = ButtonShape.ROUNDED_SQUARE),
                    TouchControlConfig("btn_x", "NITRO", KeyEvent.KEYCODE_SHIFT_LEFT, "Shift", "ShiftLeft", colorHex = 0xFF22D3EE),
                    TouchControlConfig("btn_y", "DRIFT", KeyEvent.KEYCODE_SPACE, " ", "Space", colorHex = 0xFFFFC53D),
                    TouchControlConfig("btn_l", "CAM", KeyEvent.KEYCODE_C, "c", "KeyC"),
                    TouchControlConfig("btn_r", "RST", KeyEvent.KEYCODE_R, "r", "KeyR"),
                    TouchControlConfig("btn_start", "START", KeyEvent.KEYCODE_ENTER, "Enter", "Enter"),
                    TouchControlConfig("btn_select", "MAP", KeyEvent.KEYCODE_M, "m", "KeyM")
                )
            )
            LayoutPreset.FIGHTING -> defaultLayoutFor(gameId, ControlMode.CONSOLE).copy(
                gameId = gameId,
                preset = LayoutPreset.FIGHTING,
                defaultShape = ButtonShape.CIRCLE,
                buttonSpacing = 1.05f,
                buttons = listOf(
                    TouchControlConfig("btn_a", "LK", KeyEvent.KEYCODE_Z, "z", "KeyZ", colorHex = 0xFF7C5CFF),
                    TouchControlConfig("btn_b", "HK", KeyEvent.KEYCODE_X, "x", "KeyX", colorHex = 0xFFFF5C8A),
                    TouchControlConfig("btn_x", "LP", KeyEvent.KEYCODE_A, "a", "KeyA", colorHex = 0xFF22D3EE),
                    TouchControlConfig("btn_y", "HP", KeyEvent.KEYCODE_S, "s", "KeyS", colorHex = 0xFFFFC53D),
                    TouchControlConfig("btn_l", "BLK", KeyEvent.KEYCODE_Q, "q", "KeyQ"),
                    TouchControlConfig("btn_r", "SP", KeyEvent.KEYCODE_E, "e", "KeyE"),
                    TouchControlConfig("btn_start", "START", KeyEvent.KEYCODE_ENTER, "Enter", "Enter"),
                    TouchControlConfig("btn_select", "SELECT", KeyEvent.KEYCODE_SHIFT_RIGHT, "Shift", "ShiftRight")
                )
            )
            LayoutPreset.ADVENTURE -> defaultLayoutFor(gameId, ControlMode.CONSOLE).copy(
                preset = LayoutPreset.ADVENTURE,
                defaultShape = ButtonShape.CIRCLE,
                buttons = listOf(
                    TouchControlConfig("btn_a", "JMP", KeyEvent.KEYCODE_SPACE, " ", "Space", colorHex = 0xFF7C5CFF),
                    TouchControlConfig("btn_b", "ATK", KeyEvent.KEYCODE_J, "j", "KeyJ", colorHex = 0xFFFF5C8A),
                    TouchControlConfig("btn_x", "USE", KeyEvent.KEYCODE_E, "e", "KeyE", colorHex = 0xFF22D3EE),
                    TouchControlConfig("btn_y", "INV", KeyEvent.KEYCODE_I, "i", "KeyI", colorHex = 0xFFFFC53D),
                    TouchControlConfig("btn_l", "RUN", KeyEvent.KEYCODE_SHIFT_LEFT, "Shift", "ShiftLeft"),
                    TouchControlConfig("btn_r", "MAP", KeyEvent.KEYCODE_M, "m", "KeyM"),
                    TouchControlConfig("btn_start", "START", KeyEvent.KEYCODE_ENTER, "Enter", "Enter"),
                    TouchControlConfig("btn_select", "SELECT", KeyEvent.KEYCODE_TAB, "Tab", "Tab")
                )
            )
            LayoutPreset.CLASSIC_GAMEPAD -> defaultLayoutFor(gameId, ControlMode.CONSOLE).copy(preset = LayoutPreset.CLASSIC_GAMEPAD)
            LayoutPreset.CUSTOM -> defaultLayoutFor(gameId, ControlMode.CONSOLE).copy(preset = LayoutPreset.CUSTOM)
        }
    }

    fun defaultLayoutFor(gameId: String, mode: ControlMode): GameControlLayout {
        val buttons = if (mode == ControlMode.PC) {
            listOf(
                TouchControlConfig("pc_jump", "قفز", KeyEvent.KEYCODE_SPACE, " ", "Space"),
                TouchControlConfig("pc_fire", "إطلاق", KeyEvent.KEYCODE_BUTTON_R1, "MOUSE_LEFT", "MouseLeft"),
                TouchControlConfig("pc_aim", "تصويب", KeyEvent.KEYCODE_BUTTON_L1, "MOUSE_RIGHT", "MouseRight"),
                TouchControlConfig("pc_reload", "تلقيم", KeyEvent.KEYCODE_R, "r", "KeyR"),
                TouchControlConfig("pc_crouch", "انحناء", KeyEvent.KEYCODE_CTRL_LEFT, "Control", "ControlLeft"),
                TouchControlConfig("pc_switch", "سلاح", KeyEvent.KEYCODE_1, "1", "Digit1")
            )
        } else {
            listOf(
                TouchControlConfig("btn_a", "A", KeyEvent.KEYCODE_BUTTON_A, "z", "KeyZ"),
                TouchControlConfig("btn_b", "B", KeyEvent.KEYCODE_BUTTON_B, "x", "KeyX"),
                TouchControlConfig("btn_x", "X", KeyEvent.KEYCODE_BUTTON_X, "s", "KeyS"),
                TouchControlConfig("btn_y", "Y", KeyEvent.KEYCODE_BUTTON_Y, "a", "KeyA"),
                TouchControlConfig("btn_l", "L", KeyEvent.KEYCODE_BUTTON_L1, "q", "KeyQ"),
                TouchControlConfig("btn_r", "R", KeyEvent.KEYCODE_BUTTON_R1, "e", "KeyE"),
                TouchControlConfig("btn_start", "START", KeyEvent.KEYCODE_ENTER, "Enter", "Enter"),
                TouchControlConfig("btn_select", "SELECT", KeyEvent.KEYCODE_SHIFT_RIGHT, "Shift", "ShiftRight")
            )
        }
        return GameControlLayout(
            gameId = gameId,
            mode = mode,
            buttons = buttons,
            preset = if (mode == ControlMode.PC) LayoutPreset.FPS else LayoutPreset.CLASSIC_GAMEPAD
        )
    }

    // --- Gamepad Profiles ---

    suspend fun getGamepadProfile(gameId: String, preferPc: Boolean = false): GamepadProfile =
        withContext(Dispatchers.IO) {
            val file = File(gamepadDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) {
                runCatching {
                    json.decodeFromString<GamepadProfile>(file.readText())
                }.getOrNull()?.let { loaded ->
                    val existingNames = loaded.bindings.map { it.gamepadButtonName }.toSet()
                    val missingDefaults = defaultGamepadBindings().filter { it.gamepadButtonName !in existingNames }
                    return@withContext if (missingDefaults.isNotEmpty()) {
                        loaded.copy(bindings = loaded.bindings + missingDefaults)
                    } else loaded
                }
            }
            GamepadProfile(
                gameId = gameId,
                leftStickAsWasd = preferPc,
                rightStickAsMouse = preferPc
            )
        }

    suspend fun saveGamepadProfile(profile: GamepadProfile) = withContext(Dispatchers.IO) {
        val file = File(gamepadDir, "${sanitizeId(profile.gameId)}.json")
        file.writeText(json.encodeToString(profile))
    }

    suspend fun resetGamepadProfile(gameId: String, preferPc: Boolean = false): GamepadProfile =
        withContext(Dispatchers.IO) {
            val file = File(gamepadDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) file.delete()
            GamepadProfile(
                gameId = gameId,
                leftStickAsWasd = preferPc,
                rightStickAsMouse = preferPc
            )
        }

    suspend fun exportGamepadProfileToUri(profile: GamepadProfile, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.encodeToString(profile).toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
            }
        }

    suspend fun importGamepadProfileFromUri(targetGameId: String, uri: Uri): Result<GamepadProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read profile file")
                val parsed = json.decodeFromString<GamepadProfile>(text).copy(gameId = targetGameId)
                saveGamepadProfile(parsed)
                parsed
            }
        }

    // --- Per-Site Override Settings ---

    suspend fun getSiteOverride(siteId: String): SiteOverrideSettings = withContext(Dispatchers.IO) {
        val file = File(siteOverridesDir, "${sanitizeId(siteId)}.json")
        if (file.exists()) {
            runCatching {
                json.decodeFromString<SiteOverrideSettings>(file.readText())
            }.getOrNull()?.let { return@withContext it }
        }
        SiteOverrideSettings(siteId = siteId)
    }

    suspend fun saveSiteOverride(override: SiteOverrideSettings) = withContext(Dispatchers.IO) {
        val file = File(siteOverridesDir, "${sanitizeId(override.siteId)}.json")
        file.writeText(json.encodeToString(override))
    }

    suspend fun exportAllConfigs(): Pair<List<GameControlLayout>, List<GamepadProfile>> =
        withContext(Dispatchers.IO) {
            val layouts = layoutsDir.listFiles()?.mapNotNull { f ->
                runCatching { json.decodeFromString<GameControlLayout>(f.readText()) }.getOrNull()
            } ?: emptyList()
            val gamepads = gamepadDir.listFiles()?.mapNotNull { f ->
                runCatching { json.decodeFromString<GamepadProfile>(f.readText()) }.getOrNull()
            } ?: emptyList()
            layouts to gamepads
        }

    suspend fun importAllConfigs(layouts: List<GameControlLayout>, gamepads: List<GamepadProfile>) {
        layouts.forEach { saveControlLayout(it) }
        gamepads.forEach { saveGamepadProfile(it) }
    }
}
