package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FavoriteEntity
import com.example.data.local.GameDatabase
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.GameSite
import com.example.data.model.OfflineGame
import com.example.data.model.SiteCategory
import com.example.data.repository.GameRepository
import com.example.data.repository.SitesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImportProgressState(
    val isImporting: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class GameVerseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = GameDatabase.getInstance(application)
    val settingsStore = SettingsDataStore(application)
    val sitesRepository = SitesRepository(application)
    val gameRepository = GameRepository(
        context = application,
        favoriteDao = database.favoriteDao(),
        playHistoryDao = database.playHistoryDao(),
        importedGameDao = database.importedGameDao()
    )

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val sites: StateFlow<List<GameSite>> = sitesRepository.sites

    val favoriteIds: StateFlow<Set<String>> = gameRepository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favorites: StateFlow<List<FavoriteEntity>> = gameRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<PlayHistoryEntity>> = gameRepository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fullHistory: StateFlow<List<PlayHistoryEntity>> = gameRepository.playHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalPlaySeconds: StateFlow<Long> = gameRepository.totalPlaySeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val offlineGames: StateFlow<List<OfflineGame>> = gameRepository.importedGames
        .combine(MutableStateFlow(gameRepository.builtInOfflineGames)) { imported, builtIn ->
            imported + builtIn
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            gameRepository.builtInOfflineGames
        )

    private val _selectedSiteCategory = MutableStateFlow<SiteCategory?>(null)
    val selectedSiteCategory: StateFlow<SiteCategory?> = _selectedSiteCategory.asStateFlow()

    private val _homeSearchQuery = MutableStateFlow("")
    val homeSearchQuery: StateFlow<String> = _homeSearchQuery.asStateFlow()

    private val _sitesSearchQuery = MutableStateFlow("")
    val sitesSearchQuery: StateFlow<String> = _sitesSearchQuery.asStateFlow()

    private val _offlineSearchQuery = MutableStateFlow("")
    val offlineSearchQuery: StateFlow<String> = _offlineSearchQuery.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _importState = MutableStateFlow(ImportProgressState())
    val importState: StateFlow<ImportProgressState> = _importState.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            sitesRepository.loadSites()
            refreshCacheSize()
        }
    }

    fun setHomeSearchQuery(query: String) {
        _homeSearchQuery.value = query
    }

    fun setSitesSearchQuery(query: String) {
        _sitesSearchQuery.value = query
    }

    fun setOfflineSearchQuery(query: String) {
        _offlineSearchQuery.value = query
    }

    fun selectSiteCategory(category: SiteCategory?) {
        _selectedSiteCategory.value = category
    }

    fun addSite(name: String, url: String, category: SiteCategory) {
        viewModelScope.launch {
            sitesRepository.addSite(name, url, category)
        }
    }

    fun updateSite(id: String, name: String, url: String, category: SiteCategory) {
        viewModelScope.launch {
            sitesRepository.updateSite(id, name, url, category)
        }
    }

    fun deleteSite(id: String) {
        viewModelScope.launch {
            sitesRepository.deleteSite(id)
        }
    }

    fun resetDefaultSites() {
        viewModelScope.launch {
            sitesRepository.resetDefaults()
            _statusBannerMessage.value = if (settings.value.isArabicRtl) {
                "تمت استعادة قائمة المواقع الافتراضية"
            } else {
                "Default sites restored"
            }
        }
    }

    fun toggleFavoriteSite(site: GameSite) {
        viewModelScope.launch {
            val subtitle = if (settings.value.isArabicRtl) site.category.arabicLabel else site.category.englishLabel
            gameRepository.toggleFavorite(
                itemId = site.id,
                itemType = "SITE",
                title = site.name,
                subtitle = subtitle,
                url = site.url
            )
        }
    }

    fun toggleFavoriteOffline(game: OfflineGame) {
        viewModelScope.launch {
            val title = if (settings.value.isArabicRtl) game.titleAr else game.titleEn
            val subtitle = if (settings.value.isArabicRtl) game.type.arabicLabel else game.type.englishLabel
            gameRepository.toggleFavorite(
                itemId = game.id,
                itemType = "OFFLINE",
                title = title,
                subtitle = subtitle,
                url = game.launchUrl
            )
        }
    }

    fun removeFavorite(itemId: String, title: String, subtitle: String, url: String, itemType: String) {
        viewModelScope.launch {
            gameRepository.toggleFavorite(itemId, itemType, title, subtitle, url)
        }
    }

    fun recordPlaySession(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String,
        url: String,
        durationSeconds: Long
    ) {
        viewModelScope.launch {
            gameRepository.recordPlaySession(itemId, itemType, title, subtitle, url, durationSeconds)
        }
    }

    fun deleteImportedGame(id: String) {
        viewModelScope.launch {
            gameRepository.deleteImportedGame(id)
        }
    }

    fun importGameFile(uri: Uri) {
        viewModelScope.launch {
            _importState.value = ImportProgressState(isImporting = true)
            val result = com.example.data.offline.GameImporter.importFromUri(
                getApplication(),
                uri,
                gameRepository
            )
            result.fold(
                onSuccess = { name ->
                    _importState.value = ImportProgressState(
                        isImporting = false,
                        message = if (settings.value.isArabicRtl) {
                            "تمت إضافة اللعبة بنجاح: $name"
                        } else {
                            "Added game: $name"
                        }
                    )
                },
                onFailure = { err ->
                    _importState.value = ImportProgressState(
                        isImporting = false,
                        error = err.localizedMessage ?: "Import failed"
                    )
                }
            )
        }
    }

    fun clearImportStatus() {
        _importState.value = ImportProgressState()
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDarkMode(enabled) }
    }

    fun setArabicRtl(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setArabicRtl(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setKeepScreenOn(enabled) }
    }

    fun setAutoRotateInPlayer(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoRotateInPlayer(enabled) }
    }

    fun setBlockPopups(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setBlockPopups(enabled) }
    }

    fun setDefaultDesktopMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDefaultDesktopMode(enabled) }
    }

    fun enableParentalLock(pin: String) {
        viewModelScope.launch { settingsStore.enableParentalLock(pin) }
    }

    fun disableParentalLock() {
        viewModelScope.launch { settingsStore.disableParentalLock() }
    }

    fun verifyParentalPin(pin: String): Boolean {
        return settingsStore.verifyPin(pin, settings.value.parentalPinHash)
    }

    fun clearPlayHistory() {
        viewModelScope.launch {
            gameRepository.clearPlayHistory()
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeBytes.value = gameRepository.calculateCacheSizeBytes()
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            gameRepository.clearAppAndWebCache()
            refreshCacheSize()
            _statusBannerMessage.value = if (settings.value.isArabicRtl) {
                "تم مسح ذاكرة التخزين المؤقت بنجاح"
            } else {
                "Cache cleared successfully"
            }
        }
    }
}
