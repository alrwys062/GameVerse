package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.GameSite
import com.example.data.model.OfflineGame
import com.example.ui.components.BottomNavTab
import com.example.ui.components.GameVerseBottomBar
import com.example.ui.components.ParentalPinDialog
import com.example.ui.navigation.PlayerLaunchArgs
import com.example.ui.player.BrowserSecurityHelper
import com.example.ui.player.GamePlayerScreen
import com.example.ui.screens.AiAssistantDialog
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OfflineScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SitesScreen
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.GameVerseTheme
import com.example.ui.viewmodel.GameVerseViewModel

@Composable
fun GameVerseApp(
    viewModel: GameVerseViewModel,
    pendingShortcutLaunch: PlayerLaunchArgs? = null,
    onConsumeShortcutLaunch: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sites by viewModel.sites.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val fullHistory by viewModel.fullHistory.collectAsStateWithLifecycle()
    val totalPlaySeconds by viewModel.totalPlaySeconds.collectAsStateWithLifecycle()
    val offlineGames by viewModel.offlineGames.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedSiteCategory.collectAsStateWithLifecycle()
    val homeSearch by viewModel.homeSearchQuery.collectAsStateWithLifecycle()
    val sitesSearch by viewModel.sitesSearchQuery.collectAsStateWithLifecycle()
    val offlineSearch by viewModel.offlineSearchQuery.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val hasGeminiKey by viewModel.hasGeminiKey.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    val isArabic = settings.isArabicRtl
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    var pendingPlayerLaunch by remember { mutableStateOf<PlayerLaunchArgs?>(null) }
    var activePlayerLaunch by remember { mutableStateOf<PlayerLaunchArgs?>(null) }
    var showAiAssistantDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BottomNavTab.HOME.route

    fun launchWithParentalGate(args: PlayerLaunchArgs) {
        if (args.itemType == "SITE" && settings.parentalLockEnabled) {
            pendingPlayerLaunch = args
        } else {
            activePlayerLaunch = args
        }
    }

    androidx.compose.runtime.LaunchedEffect(pendingShortcutLaunch) {
        if (pendingShortcutLaunch != null) {
            launchWithParentalGate(pendingShortcutLaunch)
            onConsumeShortcutLaunch()
        }
    }

    fun launchSite(site: GameSite) {
        val subtitle = if (isArabic) site.category.arabicLabel else site.category.englishLabel
        launchWithParentalGate(
            PlayerLaunchArgs(
                itemId = site.id,
                itemType = "SITE",
                title = site.name,
                subtitle = subtitle,
                url = site.url,
                requiresPcControls = site.requiresPcControls
            )
        )
    }

    fun launchOffline(game: OfflineGame) {
        val title = if (isArabic) game.titleAr else game.titleEn
        val subtitle = if (isArabic) game.type.arabicLabel else game.type.englishLabel
        launchWithParentalGate(
            PlayerLaunchArgs(
                itemId = game.id,
                itemType = "OFFLINE",
                title = title,
                subtitle = subtitle,
                url = game.launchUrl
            )
        )
    }

    fun navigateToTab(tab: BottomNavTab) {
        navController.navigate(tab.route) {
            popUpTo(BottomNavTab.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    GameVerseTheme(darkTheme = settings.darkMode) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            val activePlayer = activePlayerLaunch
            if (activePlayer != null) {
                GamePlayerScreen(
                    args = activePlayer,
                    settings = settings,
                    viewModel = viewModel,
                    bookmarks = bookmarks,
                    downloads = downloads,
                    onExit = { elapsedSeconds ->
                        viewModel.recordPlaySession(
                            itemId = activePlayer.itemId,
                            itemType = activePlayer.itemType,
                            title = activePlayer.title,
                            subtitle = activePlayer.subtitle,
                            url = activePlayer.url,
                            durationSeconds = elapsedSeconds
                        )
                        activePlayerLaunch = null
                    },
                    onNavigateToOffline = {
                        activePlayerLaunch = null
                        navigateToTab(BottomNavTab.OFFLINE)
                    }
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val useNavRail = maxWidth >= 680.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                BottomNavTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = if (isArabic) tab.titleAr else tab.titleEn
                                            )
                                        },
                                        label = {
                                            Text(if (isArabic) tab.titleAr else tab.titleEn)
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = AccentCyan,
                                            selectedTextColor = AccentCyan,
                                            indicatorColor = AccentCyan.copy(alpha = 0.16f)
                                        )
                                    )
                                }
                            }
                        }

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = innerPadding.calculateTopPadding())
                                    .statusBarsPadding(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = BottomNavTab.HOME.route
                                ) {
                                    composable(BottomNavTab.HOME.route) {
                                        HomeScreen(
                                            isArabic = isArabic,
                                            searchQuery = homeSearch,
                                            onSearchQueryChange = viewModel::setHomeSearchQuery,
                                            sites = sites,
                                            offlineGames = offlineGames,
                                            recentHistory = recentHistory,
                                            onHeroStartClick = {
                                                // Launch instant built-in game or open Offline/Sites
                                                val firstOffline = offlineGames.firstOrNull()
                                                if (firstOffline != null) {
                                                    launchOffline(firstOffline)
                                                } else {
                                                    navigateToTab(BottomNavTab.SITES)
                                                }
                                            },
                                            onCategoryClick = { siteCategory, openOffline ->
                                                if (openOffline) {
                                                    navigateToTab(BottomNavTab.OFFLINE)
                                                } else {
                                                    viewModel.selectSiteCategory(siteCategory)
                                                    navigateToTab(BottomNavTab.SITES)
                                                }
                                            },
                                            onPlaySite = ::launchSite,
                                            onPlayOffline = ::launchOffline,
                                            onPlayHistoryItem = { item ->
                                                launchWithParentalGate(
                                                    PlayerLaunchArgs(
                                                        itemId = item.itemId,
                                                        itemType = item.itemType,
                                                        title = item.title,
                                                        subtitle = item.subtitle,
                                                        url = item.url,
                                                        requiresPcControls = BrowserSecurityHelper.isPcGameSiteUrl(item.url)
                                                    )
                                                )
                                            },
                                            onOpenAiAssistant = {
                                                viewModel.clearAiState()
                                                showAiAssistantDialog = true
                                            }
                                        )
                                    }

                                    composable(BottomNavTab.SITES.route) {
                                        SitesScreen(
                                            isArabic = isArabic,
                                            sites = sites,
                                            favoriteIds = favoriteIds,
                                            bookmarks = bookmarks,
                                            downloads = downloads,
                                            selectedCategory = selectedCategory,
                                            searchQuery = sitesSearch,
                                            onSelectCategory = viewModel::selectSiteCategory,
                                            onSearchQueryChange = viewModel::setSitesSearchQuery,
                                            onPlaySite = ::launchSite,
                                            onPlayBookmarkUrl = { url ->
                                                launchWithParentalGate(
                                                    PlayerLaunchArgs(
                                                        itemId = "bm_${url.hashCode()}",
                                                        itemType = "SITE",
                                                        title = url.substringAfter("://").substringBefore("/"),
                                                        subtitle = if (isArabic) "إشارة مرجعية" else "Bookmark",
                                                        url = url,
                                                        requiresPcControls = BrowserSecurityHelper.isPcGameSiteUrl(url)
                                                    )
                                                )
                                            },
                                            onDeleteBookmark = viewModel::deleteBookmark,
                                            onClearDownloads = viewModel::clearDownloads,
                                            onToggleFavorite = viewModel::toggleFavoriteSite,
                                            onAddSite = viewModel::addSite,
                                            onUpdateSite = viewModel::updateSite,
                                            onDeleteSite = viewModel::deleteSite
                                        )
                                    }

                                    composable(BottomNavTab.OFFLINE.route) {
                                        OfflineScreen(
                                            isArabic = isArabic,
                                            games = offlineGames,
                                            favoriteIds = favoriteIds,
                                            searchQuery = offlineSearch,
                                            importState = importState,
                                            onSearchQueryChange = viewModel::setOfflineSearchQuery,
                                            onPlayGame = ::launchOffline,
                                            onToggleFavorite = viewModel::toggleFavoriteOffline,
                                            onImportFileUri = viewModel::importGameFile,
                                            onDeleteImportedGame = viewModel::deleteImportedGame,
                                            onDismissImportStatus = viewModel::clearImportStatus
                                        )
                                    }

                                    composable(BottomNavTab.FAVORITES.route) {
                                        FavoritesScreen(
                                            isArabic = isArabic,
                                            favorites = favorites,
                                            history = fullHistory,
                                            totalPlaySeconds = totalPlaySeconds,
                                            onPlayFavorite = { fav ->
                                                launchWithParentalGate(
                                                    PlayerLaunchArgs(
                                                        itemId = fav.itemId,
                                                        itemType = fav.itemType,
                                                        title = fav.title,
                                                        subtitle = fav.subtitle,
                                                        url = fav.url
                                                    )
                                                )
                                            },
                                            onRemoveFavorite = { fav ->
                                                viewModel.removeFavorite(
                                                    fav.itemId,
                                                    fav.title,
                                                    fav.subtitle,
                                                    fav.url,
                                                    fav.itemType
                                                )
                                            },
                                            onPlayHistory = { item ->
                                                launchWithParentalGate(
                                                    PlayerLaunchArgs(
                                                        itemId = item.itemId,
                                                        itemType = item.itemType,
                                                        title = item.title,
                                                        subtitle = item.subtitle,
                                                        url = item.url
                                                    )
                                                )
                                            },
                                            onClearHistory = viewModel::clearPlayHistory
                                        )
                                    }

                                    composable(BottomNavTab.SETTINGS.route) {
                                        SettingsScreen(
                                            settings = settings,
                                            hasGeminiKey = hasGeminiKey,
                                            cacheSizeBytes = cacheSizeBytes,
                                            statusBanner = statusBanner,
                                            viewModel = viewModel,
                                            onOpenAiAssistant = {
                                                viewModel.clearAiState()
                                                showAiAssistantDialog = true
                                            },
                                            onDismissStatusBanner = viewModel::clearStatusBanner
                                        )
                                    }
                                }

                                if (!useNavRail) {
                                    GameVerseBottomBar(
                                        currentRoute = currentRoute,
                                        isArabic = isArabic,
                                        onSelectTab = ::navigateToTab,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }
                        }
                    }

                    pendingPlayerLaunch?.let { pending ->
                        ParentalPinDialog(
                            isSettingPin = false,
                            isArabic = isArabic,
                            onDismiss = { pendingPlayerLaunch = null },
                            onVerifyOrSave = { pin ->
                                val ok = viewModel.verifyParentalPin(pin)
                                if (ok) {
                                    activePlayerLaunch = pending
                                    pendingPlayerLaunch = null
                                }
                                ok
                            }
                        )
                    }

                    if (showAiAssistantDialog) {
                        AiAssistantDialog(
                            isArabic = isArabic,
                            hasGeminiKey = hasGeminiKey,
                            aiState = aiState,
                            onRecommend = viewModel::aiRecommendGames,
                            onSmartSearch = viewModel::aiSmartSearch,
                            onExplainControls = { game -> viewModel.aiExplainGameControls(game, "GameVerse") },
                            onTroubleshoot = { issue -> viewModel.aiTroubleshoot(issue, "General GameVerse Player") },
                            onApplyPreset = { mode ->
                                viewModel.setDefaultControlMode(mode.name)
                            },
                            onOpenSettingsForKey = { navigateToTab(BottomNavTab.SETTINGS) },
                            onDismiss = { showAiAssistantDialog = false }
                        )
                    }
                }
            }
        }
    }
}
