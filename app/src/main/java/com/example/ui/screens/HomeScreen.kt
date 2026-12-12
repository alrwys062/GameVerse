package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayHistoryEntity
import com.example.data.model.GameSite
import com.example.data.model.HomeCategoryTile
import com.example.data.model.OfflineGame
import com.example.data.model.SiteCategory
import com.example.data.model.defaultHomeCategories
import com.example.ui.components.GameVerseControllerGraphic
import com.example.ui.components.GameVerseSearchBar
import com.example.ui.components.formatDuration
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleLight

@Composable
fun HomeScreen(
    isArabic: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sites: List<GameSite>,
    offlineGames: List<OfflineGame>,
    recentHistory: List<PlayHistoryEntity>,
    onHeroStartClick: () -> Unit,
    onCategoryClick: (SiteCategory?, Boolean) -> Unit,
    onPlaySite: (GameSite) -> Unit,
    onPlayOffline: (OfflineGame) -> Unit,
    onPlayHistoryItem: (PlayHistoryEntity) -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    connectedDeviceCount: Int = 0,
    onOpenGamepadCenter: () -> Unit = {},
    onOpenKeyboardMapping: () -> Unit = {},
    onOpenMouseControl: () -> Unit = {},
    onOpenConnectedDevices: () -> Unit = {},
    onOpenProfiles: () -> Unit = {},
    onOpenGamingMode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filteredSites = remember(searchQuery, sites) {
        if (searchQuery.isBlank()) emptyList()
        else sites.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.url.contains(searchQuery, ignoreCase = true) ||
                it.category.arabicLabel.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredOffline = remember(searchQuery, offlineGames) {
        if (searchQuery.isBlank()) emptyList()
        else offlineGames.filter {
            it.titleAr.contains(searchQuery, ignoreCase = true) ||
                it.titleEn.contains(searchQuery, ignoreCase = true)
        }
    }

    val featuredPcSites = remember(sites) {
        sites.filter { it.featuredBadge != null || it.requiresPcControls }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with AI Assistant pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GameVerse",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenAiAssistant)
                        .testTag("home_ai_assistant_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isArabic) "مساعد الألعاب AI" else "AI Assistant",
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentCyan
                        )
                    }
                }
            }
        }

        // Search bar
        item {
            GameVerseSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = if (isArabic) "ابحث عن لعبة أو موقع" else "Search a game or site",
                testTag = "home_search_input"
            )
        }

        if (searchQuery.isNotBlank()) {
            if (filteredOffline.isEmpty() && filteredSites.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isArabic) "لا توجد نتائج مطابقة لـ \"$searchQuery\"" else "No results for \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                if (filteredOffline.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isArabic) "ألعاب أوفلاين (${filteredOffline.size})" else "Offline Games (${filteredOffline.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = AccentCyan
                        )
                    }
                    items(filteredOffline, key = { "search_off_${it.id}" }) { game ->
                        HomeQuickResultRow(
                            title = if (isArabic) game.titleAr else game.titleEn,
                            subtitle = if (isArabic) game.type.arabicLabel else game.type.englishLabel,
                            badgeColor = game.cardColor,
                            badgeText = (if (isArabic) game.titleAr else game.titleEn).take(1),
                            playLabel = if (isArabic) "العب" else "Play",
                            onClick = { onPlayOffline(game) }
                        )
                    }
                }
                if (filteredSites.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isArabic) "مواقع الألعاب (${filteredSites.size})" else "Game Sites (${filteredSites.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = AccentGold
                        )
                    }
                    items(filteredSites, key = { "search_site_${it.id}" }) { site ->
                        HomeQuickResultRow(
                            title = site.name,
                            subtitle = if (isArabic) site.category.arabicLabel else site.category.englishLabel,
                            badgeColor = site.accentColor(),
                            badgeText = site.initialLetter(),
                            playLabel = if (isArabic) "العب" else "Play",
                            onClick = { onPlaySite(site) }
                        )
                    }
                }
            }
        } else {
            // Hero Banner matching mockup
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PrimaryPurple, PrimaryPurpleLight)
                            )
                        )
                        .clickable { onHeroStartClick() }
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                        .testTag("home_hero_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isArabic) "العب فوراً" else "Play Instantly",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White
                            )
                            Text(
                                text = if (isArabic) "بدون تحميل" else "No Downloads Needed",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onHeroStartClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentGold,
                                    contentColor = CosmicBackground
                                ),
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_start_button")
                            ) {
                                Text(
                                    text = if (isArabic) "ابدأ" else "Start",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        GameVerseControllerGraphic(
                            modifier = Modifier.size(width = 112.dp, height = 84.dp),
                            bodyColor = Color.White,
                            dpadColor = PrimaryPurple
                        )
                    }
                }
            }

            // Featured Classic PC Strip (IGI 1, Easy Games, Play-Games)
            if (featuredPcSites.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isArabic) "ألعاب كمبيوتر كلاسيكية مميزة" else "Featured Classic PC Games",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(featuredPcSites, key = { "feat_${it.id}" }) { site ->
                                Surface(
                                    modifier = Modifier
                                        .width(196.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onPlaySite(site) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(site.accentColor()),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = site.initialLetter(),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = CosmicBackground
                                                )
                                            }
                                            site.featuredBadge?.let { badge ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = AccentGold.copy(alpha = 0.22f)
                                                ) {
                                                    Text(
                                                        text = badge,
                                                        color = AccentGold,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = site.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = (if (isArabic) site.descriptionAr else site.descriptionEn)
                                                ?: (if (isArabic) site.category.arabicLabel else site.category.englishLabel),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Gaming Control & External Hardware Hub
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "مركز التحكم والأجهزة" else "Control & Devices Hub",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (connectedDeviceCount > 0) com.example.ui.theme.AccentGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenConnectedDevices() }
                        ) {
                            Text(
                                text = if (isArabic) "$connectedDeviceCount أجهزة متصلة" else "$connectedDeviceCount Connected",
                                color = if (connectedDeviceCount > 0) com.example.ui.theme.AccentGreen else AccentCyan,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlHubQuickTile(
                            title = if (isArabic) "مركز Gamepad" else "Gamepad Center",
                            icon = Icons.Default.Gamepad,
                            accent = com.example.ui.theme.AccentGreen,
                            onClick = onOpenGamepadCenter,
                            modifier = Modifier.weight(1f).testTag("home_hub_gamepad")
                        )
                        ControlHubQuickTile(
                            title = if (isArabic) "الكيبورد" else "Keyboard",
                            icon = Icons.Default.Keyboard,
                            accent = AccentCyan,
                            onClick = onOpenKeyboardMapping,
                            modifier = Modifier.weight(1f).testTag("home_hub_keyboard")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlHubQuickTile(
                            title = if (isArabic) "الماوس FPS" else "Mouse Control",
                            icon = Icons.Default.Mouse,
                            accent = PrimaryPurple,
                            onClick = onOpenMouseControl,
                            modifier = Modifier.weight(1f).testTag("home_hub_mouse")
                        )
                        ControlHubQuickTile(
                            title = if (isArabic) "الأجهزة المتصلة" else "Devices",
                            icon = Icons.Default.BluetoothConnected,
                            accent = AccentGold,
                            onClick = onOpenConnectedDevices,
                            modifier = Modifier.weight(1f).testTag("home_hub_devices")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ControlHubQuickTile(
                            title = if (isArabic) "البروفايلات" else "Profiles",
                            icon = Icons.Default.Tune,
                            accent = com.example.ui.theme.AccentPink,
                            onClick = onOpenProfiles,
                            modifier = Modifier.weight(1f).testTag("home_hub_profiles")
                        )
                        ControlHubQuickTile(
                            title = if (isArabic) "وضع اللعب" else "Gaming Mode",
                            icon = Icons.Default.FilterCenterFocus,
                            accent = com.example.ui.theme.AccentGreen,
                            onClick = onOpenGamingMode,
                            modifier = Modifier.weight(1f).testTag("home_hub_gaming_mode")
                        )
                    }
                }
            }

            // 2-Column Categories Grid matching mockup
            item {
                val rows = defaultHomeCategories.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { tile ->
                                HomeCategoryCard(
                                    tile = tile,
                                    isArabic = isArabic,
                                    onClick = { onCategoryClick(tile.siteCategory, tile.openOffline) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Recently Played ("آخر ما لعبت")
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "آخر ما لعبت" else "Recently Played",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (recentHistory.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(AccentCyan.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = AccentCyan
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isArabic) "لم تلعب أي لعبة بعد" else "No recent games yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isArabic) "اختر موقعاً أو لعبة أوفلاين وستظهر هنا تلقائياً" else "Launch any online site or offline game to see it here",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(recentHistory, key = { it.itemId }) { item ->
                                Surface(
                                    modifier = Modifier
                                        .width(172.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onPlayHistoryItem(item) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (item.itemType == "OFFLINE") AccentCyan else PrimaryPurple
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = if (item.itemType == "OFFLINE") CosmicBackground else Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AccessTime,
                                                    contentDescription = null,
                                                    tint = AccentGold,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = formatDuration(item.totalPlaySeconds, isArabic),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AccentGold
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryCard(
    tile: HomeCategoryTile,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("category_${tile.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(tile.circleColor),
                contentAlignment = Alignment.Center
            ) {
                GameVerseControllerGraphic(
                    modifier = Modifier.size(width = 36.dp, height = 27.dp),
                    bodyColor = CosmicBackground,
                    dpadColor = tile.circleColor
                )
            }
            Text(
                text = if (isArabic) tile.titleAr else tile.titleEn,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeQuickResultRow(
    title: String,
    subtitle: String,
    badgeColor: Color,
    badgeText: String,
    playLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = CosmicBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(text = playLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ControlHubQuickTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
