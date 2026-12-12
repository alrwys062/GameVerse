package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.model.ControlMode
import com.example.data.model.GameControlLayout
import com.example.data.model.GamepadProfile
import com.example.data.model.SiteOverrideSettings
import com.example.data.model.TouchControlConfig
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

    fun defaultLayoutFor(gameId: String, mode: ControlMode): GameControlLayout {
        val buttons = if (mode == ControlMode.PC) {
            listOf(
                TouchControlConfig("pc_jump", "قفز", android.view.KeyEvent.KEYCODE_SPACE, " ", "Space"),
                TouchControlConfig("pc_fire", "إطلاق", android.view.KeyEvent.KEYCODE_BUTTON_R1, "MOUSE_LEFT", "MouseLeft"),
                TouchControlConfig("pc_aim", "تصويب", android.view.KeyEvent.KEYCODE_BUTTON_L1, "MOUSE_RIGHT", "MouseRight"),
                TouchControlConfig("pc_reload", "تلقيم", android.view.KeyEvent.KEYCODE_R, "r", "KeyR"),
                TouchControlConfig("pc_crouch", "انحناء", android.view.KeyEvent.KEYCODE_CTRL_LEFT, "Control", "ControlLeft"),
                TouchControlConfig("pc_switch", "سلاح", android.view.KeyEvent.KEYCODE_1, "1", "Digit1")
            )
        } else {
            listOf(
                TouchControlConfig("btn_a", "A", android.view.KeyEvent.KEYCODE_BUTTON_A, "z", "KeyZ"),
                TouchControlConfig("btn_b", "B", android.view.KeyEvent.KEYCODE_BUTTON_B, "x", "KeyX"),
                TouchControlConfig("btn_x", "X", android.view.KeyEvent.KEYCODE_BUTTON_X, "s", "KeyS"),
                TouchControlConfig("btn_y", "Y", android.view.KeyEvent.KEYCODE_BUTTON_Y, "a", "KeyA"),
                TouchControlConfig("btn_l", "L", android.view.KeyEvent.KEYCODE_BUTTON_L1, "q", "KeyQ"),
                TouchControlConfig("btn_r", "R", android.view.KeyEvent.KEYCODE_BUTTON_R1, "e", "KeyE"),
                TouchControlConfig("btn_start", "START", android.view.KeyEvent.KEYCODE_ENTER, "Enter", "Enter"),
                TouchControlConfig("btn_select", "SELECT", android.view.KeyEvent.KEYCODE_SHIFT_RIGHT, "Shift", "ShiftRight")
            )
        }
        return GameControlLayout(gameId = gameId, mode = mode, buttons = buttons)
    }

    // --- Gamepad Profiles ---

    suspend fun getGamepadProfile(gameId: String, preferPc: Boolean = false): GamepadProfile =
        withContext(Dispatchers.IO) {
            val file = File(gamepadDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) {
                runCatching {
                    json.decodeFromString<GamepadProfile>(file.readText())
                }.getOrNull()?.let { return@withContext it }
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
