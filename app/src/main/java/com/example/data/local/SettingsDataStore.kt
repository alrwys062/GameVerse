package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioMode
import com.example.data.model.PerformanceQuality
import com.example.data.model.VideoFilterMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gameverse_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val IS_ARABIC_RTL = booleanPreferencesKey("is_arabic_rtl")
        val PARENTAL_LOCK_ENABLED = booleanPreferencesKey("parental_lock_enabled")
        val PARENTAL_PIN_HASH = stringPreferencesKey("parental_pin_hash")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_ROTATE_PLAYER = booleanPreferencesKey("auto_rotate_player")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val DEFAULT_DESKTOP_MODE = booleanPreferencesKey("default_desktop_mode")

        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val DEFAULT_CONTROL_MODE = stringPreferencesKey("default_control_mode")
        val CONTROL_SCALE = floatPreferencesKey("control_scale")
        val CONTROL_ALPHA = floatPreferencesKey("control_alpha")

        val AUTO_HIDE_TOUCH_ON_GAMEPAD = booleanPreferencesKey("auto_hide_touch_on_gamepad")
        val GAMEPAD_DEADZONE = floatPreferencesKey("gamepad_deadzone")
        val GAMEPAD_SENSITIVITY = floatPreferencesKey("gamepad_sensitivity")

        val AD_BLOCKER_ENABLED = booleanPreferencesKey("ad_blocker_enabled")
        val SAFE_BROWSING_ENABLED = booleanPreferencesKey("safe_browsing_enabled")
        val CACHE_BOOST_ENABLED = booleanPreferencesKey("cache_boost_enabled")
        val AUTO_RETRY_ON_FAILURE = booleanPreferencesKey("auto_retry_on_failure")

        val SHOW_FPS_COUNTER = booleanPreferencesKey("show_fps_counter")
        val BATTERY_SAVER_MODE = booleanPreferencesKey("battery_saver_mode")
        val PERFORMANCE_QUALITY = stringPreferencesKey("performance_quality")
        val VIDEO_FILTER = stringPreferencesKey("video_filter")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val DISCONNECT_ALERT_ENABLED = booleanPreferencesKey("disconnect_alert_enabled")
        val GEMINI_REST_MODEL = stringPreferencesKey("gemini_rest_model")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            isArabicRtl = prefs[Keys.IS_ARABIC_RTL] ?: true,
            parentalLockEnabled = prefs[Keys.PARENTAL_LOCK_ENABLED] ?: false,
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH] ?: "",
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            autoRotateInPlayer = prefs[Keys.AUTO_ROTATE_PLAYER] ?: true,
            blockPopups = prefs[Keys.BLOCK_POPUPS] ?: true,
            defaultDesktopMode = prefs[Keys.DEFAULT_DESKTOP_MODE] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            defaultControlMode = prefs[Keys.DEFAULT_CONTROL_MODE] ?: "AUTO",
            controlScale = prefs[Keys.CONTROL_SCALE] ?: 1.0f,
            controlAlpha = prefs[Keys.CONTROL_ALPHA] ?: 0.88f,
            autoHideTouchOnGamepad = prefs[Keys.AUTO_HIDE_TOUCH_ON_GAMEPAD] ?: true,
            gamepadDeadzone = prefs[Keys.GAMEPAD_DEADZONE] ?: 0.15f,
            gamepadSensitivity = prefs[Keys.GAMEPAD_SENSITIVITY] ?: 1.2f,
            adBlockerEnabled = prefs[Keys.AD_BLOCKER_ENABLED] ?: true,
            safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING_ENABLED] ?: true,
            cacheBoostEnabled = prefs[Keys.CACHE_BOOST_ENABLED] ?: true,
            autoRetryOnFailure = prefs[Keys.AUTO_RETRY_ON_FAILURE] ?: true,
            showFpsCounter = prefs[Keys.SHOW_FPS_COUNTER] ?: false,
            batterySaverMode = prefs[Keys.BATTERY_SAVER_MODE] ?: false,
            performanceQuality = prefs[Keys.PERFORMANCE_QUALITY] ?: PerformanceQuality.BALANCED.name,
            videoFilter = prefs[Keys.VIDEO_FILTER] ?: VideoFilterMode.NONE.name,
            aspectRatio = prefs[Keys.ASPECT_RATIO] ?: AspectRatioMode.FIT.name,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "profile_gamepad_pro",
            disconnectAlertEnabled = prefs[Keys.DISCONNECT_ALERT_ENABLED] ?: true,
            geminiRestModel = prefs[Keys.GEMINI_REST_MODEL] ?: "gemini-3.5-flash-lite"
        )
    }

    suspend fun getCurrent(): AppSettings = settingsFlow.first()

    suspend fun restoreSettings(s: AppSettings) {
        context.dataStore.edit { p ->
            p[Keys.DARK_MODE] = s.darkMode
            p[Keys.IS_ARABIC_RTL] = s.isArabicRtl
            p[Keys.KEEP_SCREEN_ON] = s.keepScreenOn
            p[Keys.AUTO_ROTATE_PLAYER] = s.autoRotateInPlayer
            p[Keys.BLOCK_POPUPS] = s.blockPopups
            p[Keys.DEFAULT_DESKTOP_MODE] = s.defaultDesktopMode
            p[Keys.HAPTIC_ENABLED] = s.hapticFeedbackEnabled
            p[Keys.DEFAULT_CONTROL_MODE] = s.defaultControlMode
            p[Keys.CONTROL_SCALE] = s.controlScale
            p[Keys.CONTROL_ALPHA] = s.controlAlpha
            p[Keys.AUTO_HIDE_TOUCH_ON_GAMEPAD] = s.autoHideTouchOnGamepad
            p[Keys.GAMEPAD_DEADZONE] = s.gamepadDeadzone
            p[Keys.GAMEPAD_SENSITIVITY] = s.gamepadSensitivity
            p[Keys.AD_BLOCKER_ENABLED] = s.adBlockerEnabled
            p[Keys.SAFE_BROWSING_ENABLED] = s.safeBrowsingEnabled
            p[Keys.CACHE_BOOST_ENABLED] = s.cacheBoostEnabled
            p[Keys.AUTO_RETRY_ON_FAILURE] = s.autoRetryOnFailure
            p[Keys.SHOW_FPS_COUNTER] = s.showFpsCounter
            p[Keys.BATTERY_SAVER_MODE] = s.batterySaverMode
            p[Keys.PERFORMANCE_QUALITY] = s.performanceQuality
            p[Keys.VIDEO_FILTER] = s.videoFilter
            p[Keys.ASPECT_RATIO] = s.aspectRatio
            p[Keys.SOUND_ENABLED] = s.soundEnabled
            p[Keys.ACTIVE_PROFILE_ID] = s.activeProfileId
            p[Keys.DISCONNECT_ALERT_ENABLED] = s.disconnectAlertEnabled
            p[Keys.GEMINI_REST_MODEL] = s.geminiRestModel
        }
    }

    suspend fun setDarkMode(enabled: Boolean) { context.dataStore.edit { it[Keys.DARK_MODE] = enabled } }
    suspend fun setArabicRtl(enabled: Boolean) { context.dataStore.edit { it[Keys.IS_ARABIC_RTL] = enabled } }
    suspend fun setKeepScreenOn(enabled: Boolean) { context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled } }
    suspend fun setAutoRotateInPlayer(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTO_ROTATE_PLAYER] = enabled } }
    suspend fun setBlockPopups(enabled: Boolean) { context.dataStore.edit { it[Keys.BLOCK_POPUPS] = enabled } }
    suspend fun setDefaultDesktopMode(enabled: Boolean) { context.dataStore.edit { it[Keys.DEFAULT_DESKTOP_MODE] = enabled } }

    suspend fun setHapticEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled } }
    suspend fun setDefaultControlMode(mode: String) { context.dataStore.edit { it[Keys.DEFAULT_CONTROL_MODE] = mode } }
    suspend fun setControlScale(scale: Float) { context.dataStore.edit { it[Keys.CONTROL_SCALE] = scale } }
    suspend fun setControlAlpha(alpha: Float) { context.dataStore.edit { it[Keys.CONTROL_ALPHA] = alpha } }

    suspend fun setAutoHideTouchOnGamepad(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTO_HIDE_TOUCH_ON_GAMEPAD] = enabled } }
    suspend fun setGamepadDeadzone(deadzone: Float) { context.dataStore.edit { it[Keys.GAMEPAD_DEADZONE] = deadzone } }
    suspend fun setGamepadSensitivity(sensitivity: Float) { context.dataStore.edit { it[Keys.GAMEPAD_SENSITIVITY] = sensitivity } }

    suspend fun setAdBlockerEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.AD_BLOCKER_ENABLED] = enabled } }
    suspend fun setSafeBrowsingEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.SAFE_BROWSING_ENABLED] = enabled } }
    suspend fun setCacheBoostEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.CACHE_BOOST_ENABLED] = enabled } }
    suspend fun setAutoRetryOnFailure(enabled: Boolean) { context.dataStore.edit { it[Keys.AUTO_RETRY_ON_FAILURE] = enabled } }

    suspend fun setShowFpsCounter(enabled: Boolean) { context.dataStore.edit { it[Keys.SHOW_FPS_COUNTER] = enabled } }
    suspend fun setBatterySaverMode(enabled: Boolean) { context.dataStore.edit { it[Keys.BATTERY_SAVER_MODE] = enabled } }
    suspend fun setPerformanceQuality(quality: String) { context.dataStore.edit { it[Keys.PERFORMANCE_QUALITY] = quality } }
    suspend fun setVideoFilter(filter: String) { context.dataStore.edit { it[Keys.VIDEO_FILTER] = filter } }
    suspend fun setAspectRatio(ratio: String) { context.dataStore.edit { it[Keys.ASPECT_RATIO] = ratio } }
    suspend fun setSoundEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled } }
    suspend fun setActiveProfileId(profileId: String) { context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId } }
    suspend fun setDisconnectAlertEnabled(enabled: Boolean) { context.dataStore.edit { it[Keys.DISCONNECT_ALERT_ENABLED] = enabled } }
    suspend fun setGeminiRestModel(model: String) {
        val clean = model.trim().removePrefix("models/").ifBlank { "gemini-3.5-flash-lite" }
        context.dataStore.edit { it[Keys.GEMINI_REST_MODEL] = clean }
    }

    suspend fun enableParentalLock(pin: String) {
        val hash = hashPin(pin)
        context.dataStore.edit {
            it[Keys.PARENTAL_LOCK_ENABLED] = true
            it[Keys.PARENTAL_PIN_HASH] = hash
        }
    }

    suspend fun disableParentalLock() {
        context.dataStore.edit {
            it[Keys.PARENTAL_LOCK_ENABLED] = false
        }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return false
        return hashPin(pin) == storedHash
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("gv_salt_$pin".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
