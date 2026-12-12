package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.input.InputManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiControlSuggestion
import com.example.data.ai.AiResult
import com.example.data.ai.GeminiAiService
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.GameDatabase
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.SecureKeyManager
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.ControlMode
import com.example.data.model.ControlProfile
import com.example.data.model.ExternalInputDeviceInfo
import com.example.data.model.GameControlLayout
import com.example.data.model.GameGenreTag
import com.example.data.model.GameSite
import com.example.data.model.GamepadProfile
import com.example.data.model.GamingModeConfig
import com.example.data.model.KeyboardMappingProfile
import com.example.data.model.MouseControlProfile
import com.example.data.model.OfflineGame
import com.example.data.model.SiteCategory
import com.example.data.model.SiteOverrideSettings
import com.example.data.offline.GameImporter
import com.example.data.repository.BackupManager
import com.example.data.repository.ControlLayoutRepository
import com.example.data.repository.GameRepository
import com.example.data.repository.InputProfilesRepository
import com.example.data.repository.SitesRepository
import com.example.ui.player.ExternalDeviceScanner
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

data class AiAssistantUiState(
    val isLoading: Boolean = false,
    val responseText: String? = null,
    val errorText: String? = null,
    val suggestedControlPreset: AiControlSuggestion? = null
)

data class KeyTestUiState(
    val isTesting: Boolean = false,
    val isSuccess: Boolean = false,
    val message: String? = null
)

class GameVerseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = GameDatabase.getInstance(application)
    val settingsStore = SettingsDataStore(application)
    val secureKeyManager = SecureKeyManager(application)
    val sitesRepository = SitesRepository(application)
    val controlLayoutRepository = ControlLayoutRepository(application)
    val inputProfilesRepository = InputProfilesRepository(application)
    val gameRepository = GameRepository(
        context = application,
        favoriteDao = database.favoriteDao(),
        playHistoryDao = database.playHistoryDao(),
        importedGameDao = database.importedGameDao(),
        bookmarkDao = database.bookmarkDao(),
        downloadDao = database.downloadDao()
    )
    val geminiAiService = GeminiAiService(application, secureKeyManager, settingsStore)

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val hasGeminiKey: StateFlow<Boolean> = secureKeyManager.hasApiKeyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val sites: StateFlow<List<GameSite>> = sitesRepository.sites
    val profiles: StateFlow<List<ControlProfile>> = inputProfilesRepository.profiles
    val globalGamingMode: StateFlow<GamingModeConfig> = inputProfilesRepository.globalGamingMode

    val favoriteIds: StateFlow<Set<String>> = gameRepository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favorites: StateFlow<List<FavoriteEntity>> = gameRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = gameRepository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadRecordEntity>> = gameRepository.downloads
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

    private val _connectedDevices = MutableStateFlow<List<ExternalInputDeviceInfo>>(emptyList())
    val connectedDevices: StateFlow<List<ExternalInputDeviceInfo>> = _connectedDevices.asStateFlow()

    private val _selectedSiteCategory = MutableStateFlow<SiteCategory?>(null)
    val selectedSiteCategory: StateFlow<SiteCategory?> = _selectedSiteCategory.asStateFlow()

    private val _selectedGenreTag = MutableStateFlow<GameGenreTag?>(null)
    val selectedGenreTag: StateFlow<GameGenreTag?> = _selectedGenreTag.asStateFlow()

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

    private val _aiState = MutableStateFlow(AiAssistantUiState())
    val aiState: StateFlow<AiAssistantUiState> = _aiState.asStateFlow()

    private val _keyTestState = MutableStateFlow(KeyTestUiState())
    val keyTestState: StateFlow<KeyTestUiState> = _keyTestState.asStateFlow()

    private val inputManager = application.getSystemService(Context.INPUT_SERVICE) as? InputManager
    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshConnectedDevices()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshConnectedDevices()
        override fun onInputDeviceChanged(deviceId: Int) = refreshConnectedDevices()
    }

    init {
        refreshConnectedDevices()
        inputManager?.registerInputDeviceListener(inputDeviceListener, null)
        viewModelScope.launch {
            sitesRepository.loadSites()
            inputProfilesRepository.loadAll()
            refreshCacheSize()
        }
    }

    override fun onCleared() {
        super.onCleared()
        inputManager?.unregisterInputDeviceListener(inputDeviceListener)
    }

    fun refreshConnectedDevices() {
        _connectedDevices.value = ExternalDeviceScanner.scanAllConnectedDevices(getApplication())
    }

    fun setHomeSearchQuery(query: String) { _homeSearchQuery.value = query }
    fun setSitesSearchQuery(query: String) { _sitesSearchQuery.value = query }
    fun setOfflineSearchQuery(query: String) { _offlineSearchQuery.value = query }
    fun selectSiteCategory(category: SiteCategory?) { _selectedSiteCategory.value = category }
    fun selectGenreTag(genreTag: GameGenreTag?) { _selectedGenreTag.value = genreTag }

    suspend fun saveSiteCoverImage(uri: Uri): Result<String> =
        sitesRepository.saveSiteCoverImage(uri)

    fun addSite(
        name: String,
        url: String,
        category: SiteCategory,
        requiresPcControls: Boolean = false,
        descriptionAr: String? = null,
        descriptionEn: String? = null,
        genreTags: List<GameGenreTag> = emptyList(),
        iconSymbol: String? = null,
        imageUri: String? = null,
        customAccentColorHex: Long? = null,
        openExternalBrowser: Boolean = false
    ) {
        viewModelScope.launch {
            sitesRepository.addSite(
                name = name,
                rawUrl = url,
                category = category,
                requiresPcControls = requiresPcControls,
                descriptionAr = descriptionAr,
                descriptionEn = descriptionEn,
                genreTags = genreTags,
                iconSymbol = iconSymbol,
                imageUri = imageUri,
                customAccentColorHex = customAccentColorHex,
                openExternalBrowser = openExternalBrowser
            )
        }
    }

    fun updateSite(
        id: String,
        name: String,
        url: String,
        category: SiteCategory,
        descriptionAr: String? = null,
        descriptionEn: String? = null,
        genreTags: List<GameGenreTag>? = null,
        iconSymbol: String? = null,
        imageUri: String? = null,
        customAccentColorHex: Long? = null,
        openExternalBrowser: Boolean? = null
    ) {
        viewModelScope.launch {
            sitesRepository.updateSite(
                id = id,
                name = name,
                rawUrl = url,
                category = category,
                descriptionAr = descriptionAr,
                descriptionEn = descriptionEn,
                genreTags = genreTags,
                iconSymbol = iconSymbol,
                imageUri = imageUri,
                customAccentColorHex = customAccentColorHex,
                openExternalBrowser = openExternalBrowser
            )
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
            gameRepository.toggleFavorite(site.id, "SITE", site.name, subtitle, site.url)
        }
    }

    fun toggleFavoriteOffline(game: OfflineGame) {
        viewModelScope.launch {
            val title = if (settings.value.isArabicRtl) game.titleAr else game.titleEn
            val subtitle = if (settings.value.isArabicRtl) game.type.arabicLabel else game.type.englishLabel
            gameRepository.toggleFavorite(game.id, "OFFLINE", title, subtitle, game.launchUrl)
        }
    }

    fun removeFavorite(itemId: String, title: String, subtitle: String, url: String, itemType: String) {
        viewModelScope.launch {
            gameRepository.toggleFavorite(itemId, itemType, title, subtitle, url)
        }
    }

    fun toggleBookmark(title: String, url: String) {
        viewModelScope.launch {
            val added = gameRepository.toggleBookmark(title, url)
            _statusBannerMessage.value = if (settings.value.isArabicRtl) {
                if (added) "تمت إضافة الإشارة المرجعية" else "تمت إزالة الإشارة المرجعية"
            } else {
                if (added) "Bookmark saved" else "Bookmark removed"
            }
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { gameRepository.deleteBookmark(id) }
    }

    fun addDownloadRecord(fileName: String, url: String, localPath: String, sizeBytes: Long, status: String) {
        viewModelScope.launch {
            gameRepository.addDownloadRecord(fileName, url, localPath, sizeBytes, status)
        }
    }

    fun deleteDownloadRecord(id: String) {
        viewModelScope.launch { gameRepository.deleteDownloadRecord(id) }
    }

    fun clearDownloads() {
        viewModelScope.launch { gameRepository.clearDownloads() }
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

    fun clearPlayHistory() {
        viewModelScope.launch { gameRepository.clearPlayHistory() }
    }

    fun deleteImportedGame(id: String) {
        viewModelScope.launch { gameRepository.deleteImportedGame(id) }
    }

    fun importGameFile(uri: Uri) {
        viewModelScope.launch {
            _importState.value = ImportProgressState(isImporting = true)
            val result = GameImporter.importFromUri(getApplication(), uri, gameRepository)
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

    fun clearImportStatus() { _importState.value = ImportProgressState() }
    fun clearStatusBanner() { _statusBannerMessage.value = null }

    // --- Control Layout, Gamepad, Keyboard, Mouse, Gaming Mode & Profiles ---

    suspend fun loadControlLayout(gameId: String, defaultMode: ControlMode): GameControlLayout =
        controlLayoutRepository.getControlLayout(gameId, defaultMode)

    fun saveControlLayout(layout: GameControlLayout) {
        viewModelScope.launch { controlLayoutRepository.saveControlLayout(layout) }
    }

    suspend fun resetControlLayout(gameId: String, mode: ControlMode): GameControlLayout =
        controlLayoutRepository.resetControlLayout(gameId, mode)

    suspend fun loadGamepadProfile(gameId: String, preferPc: Boolean): GamepadProfile =
        controlLayoutRepository.getGamepadProfile(gameId, preferPc)

    fun saveGamepadProfile(profile: GamepadProfile) {
        viewModelScope.launch { controlLayoutRepository.saveGamepadProfile(profile) }
    }

    suspend fun resetGamepadProfile(gameId: String, preferPc: Boolean): GamepadProfile =
        controlLayoutRepository.resetGamepadProfile(gameId, preferPc)

    suspend fun loadKeyboardProfile(gameId: String = "global_default"): KeyboardMappingProfile =
        inputProfilesRepository.getKeyboardProfile(gameId)

    fun saveKeyboardProfile(profile: KeyboardMappingProfile) {
        viewModelScope.launch { inputProfilesRepository.saveKeyboardProfile(profile) }
    }

    suspend fun resetKeyboardProfile(gameId: String = "global_default"): KeyboardMappingProfile =
        inputProfilesRepository.resetKeyboardProfile(gameId)

    suspend fun loadMouseProfile(gameId: String = "global_default"): MouseControlProfile =
        inputProfilesRepository.getMouseProfile(gameId)

    fun saveMouseProfile(profile: MouseControlProfile) {
        viewModelScope.launch { inputProfilesRepository.saveMouseProfile(profile) }
    }

    suspend fun resetMouseProfile(gameId: String = "global_default"): MouseControlProfile =
        inputProfilesRepository.resetMouseProfile(gameId)

    fun saveGlobalGamingMode(config: GamingModeConfig) {
        viewModelScope.launch { inputProfilesRepository.saveGlobalGamingMode(config) }
    }

    fun saveProfile(profile: ControlProfile) {
        viewModelScope.launch { inputProfilesRepository.saveProfile(profile) }
    }

    fun createCustomProfile(nameAr: String, nameEn: String, baseProfile: ControlProfile?) {
        viewModelScope.launch {
            val created = inputProfilesRepository.createCustomProfile(nameAr, nameEn, baseProfile)
            settingsStore.setActiveProfileId(created.id)
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch { inputProfilesRepository.deleteProfile(profileId) }
    }

    fun activateProfile(profileId: String) {
        viewModelScope.launch { settingsStore.setActiveProfileId(profileId) }
    }

    fun bindProfileToGame(gameId: String, profileId: String?) {
        viewModelScope.launch {
            val existing = controlLayoutRepository.getSiteOverride(gameId)
            controlLayoutRepository.saveSiteOverride(existing.copy(assignedProfileId = profileId))
        }
    }

    fun saveProfileAndGamingModeForGame(gameId: String, config: GamingModeConfig) {
        viewModelScope.launch {
            val existing = controlLayoutRepository.getSiteOverride(gameId)
            controlLayoutRepository.saveSiteOverride(
                existing.copy(
                    gamingMode = config,
                    toolbarLocked = config.hideToolbar,
                    immersiveCleanMode = config.hideMenusAndBadges,
                    showVirtualControls = if (config.hideTouchControls) false else null
                )
            )
        }
    }

    suspend fun loadSiteOverride(siteId: String): SiteOverrideSettings =
        controlLayoutRepository.getSiteOverride(siteId)

    fun saveSiteOverride(override: SiteOverrideSettings) {
        viewModelScope.launch { controlLayoutRepository.saveSiteOverride(override) }
    }

    // --- Settings Toggles ---

    fun setDarkMode(enabled: Boolean) { viewModelScope.launch { settingsStore.setDarkMode(enabled) } }
    fun setArabicRtl(enabled: Boolean) { viewModelScope.launch { settingsStore.setArabicRtl(enabled) } }
    fun setKeepScreenOn(enabled: Boolean) { viewModelScope.launch { settingsStore.setKeepScreenOn(enabled) } }
    fun setAutoRotateInPlayer(enabled: Boolean) { viewModelScope.launch { settingsStore.setAutoRotateInPlayer(enabled) } }
    fun setBlockPopups(enabled: Boolean) { viewModelScope.launch { settingsStore.setBlockPopups(enabled) } }
    fun setDefaultDesktopMode(enabled: Boolean) { viewModelScope.launch { settingsStore.setDefaultDesktopMode(enabled) } }
    fun setHapticEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setHapticEnabled(enabled) } }
    fun setDefaultControlMode(mode: String) { viewModelScope.launch { settingsStore.setDefaultControlMode(mode) } }
    fun setControlScale(scale: Float) { viewModelScope.launch { settingsStore.setControlScale(scale) } }
    fun setControlAlpha(alpha: Float) { viewModelScope.launch { settingsStore.setControlAlpha(alpha) } }
    fun setAutoHideTouchOnGamepad(enabled: Boolean) { viewModelScope.launch { settingsStore.setAutoHideTouchOnGamepad(enabled) } }
    fun setGamepadDeadzone(deadzone: Float) { viewModelScope.launch { settingsStore.setGamepadDeadzone(deadzone) } }
    fun setGamepadSensitivity(sensitivity: Float) { viewModelScope.launch { settingsStore.setGamepadSensitivity(sensitivity) } }
    fun setAdBlockerEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setAdBlockerEnabled(enabled) } }
    fun setSafeBrowsingEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setSafeBrowsingEnabled(enabled) } }
    fun setCacheBoostEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setCacheBoostEnabled(enabled) } }
    fun setAutoRetryOnFailure(enabled: Boolean) { viewModelScope.launch { settingsStore.setAutoRetryOnFailure(enabled) } }
    fun setShowFpsCounter(enabled: Boolean) { viewModelScope.launch { settingsStore.setShowFpsCounter(enabled) } }
    fun setBatterySaverMode(enabled: Boolean) { viewModelScope.launch { settingsStore.setBatterySaverMode(enabled) } }
    fun setPerformanceQuality(quality: String) { viewModelScope.launch { settingsStore.setPerformanceQuality(quality) } }
    fun setVideoFilter(filter: String) { viewModelScope.launch { settingsStore.setVideoFilter(filter) } }
    fun setAspectRatio(ratio: String) { viewModelScope.launch { settingsStore.setAspectRatio(ratio) } }
    fun setSoundEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setSoundEnabled(enabled) } }
    fun setDisconnectAlertEnabled(enabled: Boolean) { viewModelScope.launch { settingsStore.setDisconnectAlertEnabled(enabled) } }

    fun enableParentalLock(pin: String) { viewModelScope.launch { settingsStore.enableParentalLock(pin) } }
    fun disableParentalLock() { viewModelScope.launch { settingsStore.disableParentalLock() } }
    fun verifyParentalPin(pin: String): Boolean = settingsStore.verifyPin(pin, settings.value.parentalPinHash)

    fun saveGeminiApiKey(key: String) {
        viewModelScope.launch {
            secureKeyManager.saveGeminiApiKey(key)
            _keyTestState.value = KeyTestUiState()
            _statusBannerMessage.value = if (settings.value.isArabicRtl) {
                "تم تشفير وحفظ مفتاح Gemini API باستخدام Android Keystore ✓"
            } else {
                "Gemini API key encrypted & saved via Android Keystore ✓"
            }
        }
    }

    fun clearGeminiApiKey() {
        viewModelScope.launch {
            secureKeyManager.clearGeminiApiKey()
            _keyTestState.value = KeyTestUiState()
            _statusBannerMessage.value = if (settings.value.isArabicRtl) {
                "تم حذف المفتاح — تم الرجوع تلقائياً إلى Firebase AI Logic"
            } else {
                "Gemini API key cleared — switched back to Firebase AI Logic"
            }
        }
    }

    fun setGeminiRestModel(modelName: String) {
        viewModelScope.launch {
            val sanitized = geminiAiService.sanitizeModelName(modelName)
            settingsStore.setGeminiRestModel(sanitized)
            _statusBannerMessage.value = if (settings.value.isArabicRtl) {
                "تم اعتماد النموذج: $sanitized"
            } else {
                "Gemini model updated: $sanitized"
            }
        }
    }

    fun testGeminiApiKey(rawKeyInput: String? = null, modelOverride: String? = null) {
        val isArabic = settings.value.isArabicRtl
        viewModelScope.launch {
            _keyTestState.value = KeyTestUiState(isTesting = true)
            when (val res = geminiAiService.testApiKey(rawKeyInput, modelOverride)) {
                is AiResult.Success -> {
                    _keyTestState.value = KeyTestUiState(
                        isTesting = false,
                        isSuccess = true,
                        message = if (isArabic) {
                            "المفتاح يعمل (${res.data}) ✓"
                        } else {
                            "API key works (${res.data}) ✓"
                        }
                    )
                }
                is AiResult.Error -> {
                    _keyTestState.value = KeyTestUiState(
                        isTesting = false,
                        isSuccess = false,
                        message = if (isArabic) res.messageAr else res.messageEn
                    )
                }
            }
        }
    }

    // --- Backup & Restore ---

    fun exportFullBackup(uri: Uri) {
        viewModelScope.launch {
            val res = BackupManager.exportBackup(
                getApplication(),
                uri,
                settingsStore,
                sitesRepository,
                gameRepository,
                controlLayoutRepository
            )
            _statusBannerMessage.value = res.fold(
                onSuccess = {
                    if (settings.value.isArabicRtl) "تم تصدير النسخة الاحتياطية بنجاح"
                    else "Backup exported successfully"
                },
                onFailure = {
                    if (settings.value.isArabicRtl) "فشل التصدير: ${it.localizedMessage}"
                    else "Export failed: ${it.localizedMessage}"
                }
            )
        }
    }

    fun importFullBackup(uri: Uri) {
        viewModelScope.launch {
            val res = BackupManager.importBackup(
                getApplication(),
                uri,
                settingsStore,
                sitesRepository,
                gameRepository,
                controlLayoutRepository
            )
            _statusBannerMessage.value = res.fold(
                onSuccess = { msg -> msg },
                onFailure = {
                    if (settings.value.isArabicRtl) "فشل الاستيراد: ${it.localizedMessage}"
                    else "Restore failed: ${it.localizedMessage}"
                }
            )
        }
    }

    // --- Cache ---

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
                "تم مسح الكاش وملفات الارتباط بنجاح"
            } else {
                "Cache and cookies cleared"
            }
        }
    }

    // --- Gemini AI Assistant Actions (Firebase AI Logic) ---

    fun clearAiState() {
        _aiState.value = AiAssistantUiState()
    }

    fun aiRecommendGames(prompt: String) {
        val isArabic = settings.value.isArabicRtl
        viewModelScope.launch {
            _aiState.value = AiAssistantUiState(isLoading = true)
            val res = geminiAiService.recommendGames(prompt, sites.value, offlineGames.value, isArabic) { partial ->
                _aiState.value = AiAssistantUiState(isLoading = false, responseText = partial)
            }
            when (res) {
                is AiResult.Success -> _aiState.value = AiAssistantUiState(responseText = res.data)
                is AiResult.Error -> _aiState.value = AiAssistantUiState(errorText = if (isArabic) res.messageAr else res.messageEn)
            }
        }
    }

    fun aiSmartSearch(query: String) {
        val isArabic = settings.value.isArabicRtl
        viewModelScope.launch {
            _aiState.value = AiAssistantUiState(isLoading = true)
            val res = geminiAiService.smartSearch(query, sites.value, offlineGames.value, isArabic) { partial ->
                _aiState.value = AiAssistantUiState(isLoading = false, responseText = partial)
            }
            when (res) {
                is AiResult.Success -> _aiState.value = AiAssistantUiState(responseText = res.data)
                is AiResult.Error -> _aiState.value = AiAssistantUiState(errorText = if (isArabic) res.messageAr else res.messageEn)
            }
        }
    }

    fun aiExplainGameControls(title: String, urlOrType: String) {
        val isArabic = settings.value.isArabicRtl
        viewModelScope.launch {
            _aiState.value = AiAssistantUiState(isLoading = true)
            val res = geminiAiService.explainControlsAndSuggestPreset(title, urlOrType, isArabic) { partial ->
                if (partial.isNotBlank()) {
                    _aiState.value = AiAssistantUiState(isLoading = false, responseText = partial)
                }
            }
            when (res) {
                is AiResult.Success -> _aiState.value = AiAssistantUiState(
                    responseText = res.data.explanation,
                    suggestedControlPreset = res.data
                )
                is AiResult.Error -> _aiState.value = AiAssistantUiState(errorText = if (isArabic) res.messageAr else res.messageEn)
            }
        }
    }

    fun aiTranslatePageText(pageText: String) {
        val isArabic = settings.value.isArabicRtl
        viewModelScope.launch {
            _aiState.value = AiAssistantUiState(isLoading = true)
            val res = geminiAiService.translatePageTextToArabic(pageText) { partial ->
                _aiState.value = AiAssistantUiState(isLoading = false, responseText = partial)
            }
            when (res) {
                is AiResult.Success -> _aiState.value = AiAssistantUiState(responseText = res.data)
                is AiResult.Error -> _aiState.value = AiAssistantUiState(errorText = if (isArabic) res.messageAr else res.messageEn)
            }
        }
    }

    fun aiTroubleshoot(issue: String, contextInfo: String) {
        val isArabic = settings.value.isArabicRtl
        viewModelScope.launch {
            _aiState.value = AiAssistantUiState(isLoading = true)
            val res = geminiAiService.troubleshootPlayback(issue, contextInfo, isArabic) { partial ->
                _aiState.value = AiAssistantUiState(isLoading = false, responseText = partial)
            }
            when (res) {
                is AiResult.Success -> _aiState.value = AiAssistantUiState(responseText = res.data)
                is AiResult.Error -> _aiState.value = AiAssistantUiState(errorText = if (isArabic) res.messageAr else res.messageEn)
            }
        }
    }
}
