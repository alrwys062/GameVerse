package com.example.data.repository

import android.content.Context
import com.example.data.model.ButtonShape
import com.example.data.model.ControlMode
import com.example.data.model.ControlProfile
import com.example.data.model.GamepadProfile
import com.example.data.model.GamingModeConfig
import com.example.data.model.KeyboardMappingProfile
import com.example.data.model.LayoutPreset
import com.example.data.model.MouseControlProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class InputProfilesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val profilesFile: File
        get() = File(context.filesDir, "control_profiles.json")

    private val keyboardDir: File
        get() = File(context.filesDir, "keyboard_mappings").apply { mkdirs() }

    private val mouseDir: File
        get() = File(context.filesDir, "mouse_profiles").apply { mkdirs() }

    private val gamingModeFile: File
        get() = File(context.filesDir, "gaming_mode_global.json")

    private val _profiles = MutableStateFlow<List<ControlProfile>>(emptyList())
    val profiles: StateFlow<List<ControlProfile>> = _profiles.asStateFlow()

    private val _globalGamingMode = MutableStateFlow(GamingModeConfig())
    val globalGamingMode: StateFlow<GamingModeConfig> = _globalGamingMode.asStateFlow()

    private fun sanitizeId(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "default" }

    fun builtInProfiles(): List<ControlProfile> = listOf(
        ControlProfile(
            id = "profile_fps_pro",
            nameAr = "FPS PRO",
            nameEn = "FPS PRO",
            preset = LayoutPreset.FPS,
            controlMode = ControlMode.PC,
            isBuiltIn = true,
            touchScale = 1.0f,
            touchAlpha = 0.80f,
            joystickScale = 1.05f,
            moveSensitivity = 1.15f,
            aimSensitivity = 1.55f,
            gamepadProfile = GamepadProfile(
                gameId = "profile_fps_pro",
                leftStickAsWasd = true,
                rightStickAsMouse = true,
                deadzone = 0.12f,
                sensitivity = 1.5f
            ),
            keyboardProfile = KeyboardMappingProfile(gameId = "profile_fps_pro"),
            mouseProfile = MouseControlProfile(gameId = "profile_fps_pro", aimSensitivity = 1.5f, fpsMode = true, enablePointerCapture = true),
            gamingMode = GamingModeConfig(hideToolbar = true, hideMenusAndBadges = true, preventAccidentalTouches = true)
        ),
        ControlProfile(
            id = "profile_racing_pro",
            nameAr = "RACING PRO",
            nameEn = "RACING PRO",
            preset = LayoutPreset.RACING,
            controlMode = ControlMode.CONSOLE,
            isBuiltIn = true,
            touchScale = 1.08f,
            touchAlpha = 0.85f,
            buttonShape = ButtonShape.ROUNDED_SQUARE,
            gamepadProfile = GamepadProfile(
                gameId = "profile_racing_pro",
                leftStickAsWasd = false,
                rightStickAsMouse = false,
                deadzone = 0.10f,
                sensitivity = 1.25f
            ),
            keyboardProfile = KeyboardMappingProfile(gameId = "profile_racing_pro", useArrowsInsteadOfWasd = true),
            mouseProfile = MouseControlProfile(gameId = "profile_racing_pro", fpsMode = false, enablePointerCapture = false),
            gamingMode = GamingModeConfig(hideToolbar = false, fullscreenEnabled = true)
        ),
        ControlProfile(
            id = "profile_gamepad_pro",
            nameAr = "GAMEPAD PRO",
            nameEn = "GAMEPAD PRO",
            preset = LayoutPreset.CLASSIC_GAMEPAD,
            controlMode = ControlMode.CONSOLE,
            isBuiltIn = true,
            gamepadProfile = GamepadProfile(gameId = "profile_gamepad_pro", deadzone = 0.14f, sensitivity = 1.2f),
            gamingMode = GamingModeConfig(gamepadWithoutTouch = true, hideTouchControls = true, fullscreenEnabled = true)
        ),
        ControlProfile(
            id = "profile_kb_mouse",
            nameAr = "KEYBOARD + MOUSE",
            nameEn = "KEYBOARD + MOUSE",
            preset = LayoutPreset.FPS,
            controlMode = ControlMode.PC,
            isBuiltIn = true,
            keyboardProfile = KeyboardMappingProfile(gameId = "profile_kb_mouse", functionKeysEnabled = true),
            mouseProfile = MouseControlProfile(gameId = "profile_kb_mouse", enablePointerCapture = true, hideCursorInGame = true, fpsMode = true),
            gamingMode = GamingModeConfig(hideTouchControls = true, hideToolbar = true, hideMenusAndBadges = true)
        ),
        ControlProfile(
            id = "profile_touch_control",
            nameAr = "TOUCH CONTROL",
            nameEn = "TOUCH CONTROL",
            preset = LayoutPreset.CLASSIC_GAMEPAD,
            controlMode = ControlMode.CONSOLE,
            isBuiltIn = true,
            touchScale = 1.05f,
            touchAlpha = 0.90f,
            gamingMode = GamingModeConfig(hideTouchControls = false, preventAccidentalTouches = true)
        ),
        ControlProfile(
            id = "profile_custom",
            nameAr = "CUSTOM PROFILE",
            nameEn = "CUSTOM PROFILE",
            preset = LayoutPreset.CUSTOM,
            controlMode = ControlMode.CONSOLE,
            isBuiltIn = true
        )
    )

    suspend fun loadAll() = withContext(Dispatchers.IO) {
        val defaults = builtInProfiles()
        val loaded = if (profilesFile.exists()) {
            runCatching { json.decodeFromString<List<ControlProfile>>(profilesFile.readText()) }.getOrNull()
        } else null

        if (loaded.isNullOrEmpty()) {
            profilesFile.writeText(json.encodeToString(defaults))
            _profiles.value = defaults
        } else {
            val loadedIds = loaded.map { it.id }.toSet()
            val missing = defaults.filter { it.id !in loadedIds }
            val merged = loaded + missing
            if (missing.isNotEmpty()) profilesFile.writeText(json.encodeToString(merged))
            _profiles.value = merged
        }

        if (gamingModeFile.exists()) {
            runCatching { json.decodeFromString<GamingModeConfig>(gamingModeFile.readText()) }
                .getOrNull()?.let { _globalGamingMode.value = it }
        }
    }

    suspend fun saveProfile(profile: ControlProfile) = withContext(Dispatchers.IO) {
        val current = _profiles.value
        val updated = if (current.any { it.id == profile.id }) {
            current.map { if (it.id == profile.id) profile else it }
        } else {
            listOf(profile) + current
        }
        profilesFile.writeText(json.encodeToString(updated))
        _profiles.value = updated
    }

    suspend fun createCustomProfile(nameAr: String, nameEn: String, baseProfile: ControlProfile?): ControlProfile {
        val base = baseProfile ?: builtInProfiles().first()
        val created = base.copy(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            nameAr = nameAr.trim().ifBlank { "ملف مخصص" },
            nameEn = nameEn.trim().ifBlank { "Custom Profile" },
            isBuiltIn = false
        )
        saveProfile(created)
        return created
    }

    suspend fun deleteProfile(profileId: String) = withContext(Dispatchers.IO) {
        val target = _profiles.value.firstOrNull { it.id == profileId } ?: return@withContext
        if (target.isBuiltIn) return@withContext
        val updated = _profiles.value.filterNot { it.id == profileId }
        profilesFile.writeText(json.encodeToString(updated))
        _profiles.value = updated
    }

    fun getProfileById(profileId: String?): ControlProfile? {
        if (profileId.isNullOrBlank()) return null
        return _profiles.value.firstOrNull { it.id == profileId }
    }

    // --- Keyboard Mapping ---

    suspend fun getKeyboardProfile(gameId: String = "global_default"): KeyboardMappingProfile =
        withContext(Dispatchers.IO) {
            val file = File(keyboardDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) {
                runCatching { json.decodeFromString<KeyboardMappingProfile>(file.readText()) }
                    .getOrNull()?.let { return@withContext it }
            }
            KeyboardMappingProfile(gameId = gameId)
        }

    suspend fun saveKeyboardProfile(profile: KeyboardMappingProfile) = withContext(Dispatchers.IO) {
        val file = File(keyboardDir, "${sanitizeId(profile.gameId)}.json")
        file.writeText(json.encodeToString(profile))
    }

    suspend fun resetKeyboardProfile(gameId: String = "global_default"): KeyboardMappingProfile =
        withContext(Dispatchers.IO) {
            val file = File(keyboardDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) file.delete()
            KeyboardMappingProfile(gameId = gameId)
        }

    // --- Mouse Control ---

    suspend fun getMouseProfile(gameId: String = "global_default"): MouseControlProfile =
        withContext(Dispatchers.IO) {
            val file = File(mouseDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) {
                runCatching { json.decodeFromString<MouseControlProfile>(file.readText()) }
                    .getOrNull()?.let { return@withContext it }
            }
            MouseControlProfile(gameId = gameId)
        }

    suspend fun saveMouseProfile(profile: MouseControlProfile) = withContext(Dispatchers.IO) {
        val file = File(mouseDir, "${sanitizeId(profile.gameId)}.json")
        file.writeText(json.encodeToString(profile))
    }

    suspend fun resetMouseProfile(gameId: String = "global_default"): MouseControlProfile =
        withContext(Dispatchers.IO) {
            val file = File(mouseDir, "${sanitizeId(gameId)}.json")
            if (file.exists()) file.delete()
            MouseControlProfile(gameId = gameId)
        }

    // --- Global Gaming Mode ---

    suspend fun saveGlobalGamingMode(config: GamingModeConfig) = withContext(Dispatchers.IO) {
        gamingModeFile.writeText(json.encodeToString(config))
        _globalGamingMode.value = config
    }
}
