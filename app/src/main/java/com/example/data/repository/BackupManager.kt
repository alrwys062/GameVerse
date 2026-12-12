package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.BookmarkEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.GameControlLayout
import com.example.data.model.GameSite
import com.example.data.model.GamepadProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupFavorite(
    val itemId: String,
    val itemType: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val addedAt: Long
)

@Serializable
data class BackupBookmark(
    val id: String,
    val title: String,
    val url: String,
    val createdAt: Long
)

@Serializable
data class GameVerseBackupPayload(
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val settings: AppSettings,
    val sites: List<GameSite>,
    val favorites: List<BackupFavorite>,
    val bookmarks: List<BackupBookmark>,
    val controlLayouts: List<GameControlLayout>,
    val gamepadProfiles: List<GamepadProfile>
)

object BackupManager {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun exportBackup(
        context: Context,
        uri: Uri,
        settingsStore: SettingsDataStore,
        sitesRepository: SitesRepository,
        gameRepository: GameRepository,
        controlLayoutRepository: ControlLayoutRepository
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val currentSettings = settingsStore.getCurrent().copy(parentalPinHash = "")
            val sites = sitesRepository.sites.value
            val favs = gameRepository.getAllFavoritesOnce().map {
                BackupFavorite(it.itemId, it.itemType, it.title, it.subtitle, it.url, it.addedAt)
            }
            val bms = gameRepository.getAllBookmarksOnce().map {
                BackupBookmark(it.id, it.title, it.url, it.createdAt)
            }
            val (layouts, gamepads) = controlLayoutRepository.exportAllConfigs()

            val payload = GameVerseBackupPayload(
                settings = currentSettings,
                sites = sites,
                favorites = favs,
                bookmarks = bms,
                controlLayouts = layouts,
                gamepadProfiles = gamepads
            )

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.encodeToString(payload).toByteArray(Charsets.UTF_8))
            } ?: error("Cannot open output stream for backup")
        }
    }

    suspend fun importBackup(
        context: Context,
        uri: Uri,
        settingsStore: SettingsDataStore,
        sitesRepository: SitesRepository,
        gameRepository: GameRepository,
        controlLayoutRepository: ControlLayoutRepository
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Cannot read backup file")
            val payload = json.decodeFromString<GameVerseBackupPayload>(text)
            settingsStore.restoreSettings(payload.settings)
            if (payload.sites.isNotEmpty()) {
                sitesRepository.replaceAllSites(payload.sites)
            }
            gameRepository.restoreFavorites(
                payload.favorites.map {
                    FavoriteEntity(it.itemId, it.itemType, it.title, it.subtitle, it.url, it.addedAt)
                }
            )
            gameRepository.restoreBookmarks(
                payload.bookmarks.map {
                    BookmarkEntity(it.id, it.title, it.url, it.createdAt)
                }
            )
            controlLayoutRepository.importAllConfigs(payload.controlLayouts, payload.gamepadProfiles)
            "تمت استعادة ${payload.sites.size} موقعاً و${payload.favorites.size} مفضلة"
        }
    }
}
