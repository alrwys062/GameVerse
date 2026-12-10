package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import kotlinx.coroutines.flow.Flow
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
            defaultDesktopMode = prefs[Keys.DEFAULT_DESKTOP_MODE] ?: false
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setArabicRtl(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_ARABIC_RTL] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setAutoRotateInPlayer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ROTATE_PLAYER] = enabled }
    }

    suspend fun setBlockPopups(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BLOCK_POPUPS] = enabled }
    }

    suspend fun setDefaultDesktopMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_DESKTOP_MODE] = enabled }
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
