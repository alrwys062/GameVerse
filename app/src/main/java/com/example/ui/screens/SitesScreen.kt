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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.GameSite
import com.example.data.model.SiteCategory
import com.example.ui.components.GameVerseSearchBar
import com.example.ui.components.SiteEditorDialog
import com.example.ui.player.BookmarksListDialog
import com.example.ui.player.BrowserSecurityHelper
import com.example.ui.player.DownloadsListDialog
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple

@Composable
fun SitesScreen(
    isArabic: Boolean,
    sites: List<GameSite>,
    favoriteIds: Set<String>,
    bookmarks: List<BookmarkEntity> = emptyList(),
    downloads: List<DownloadRecordEntity> = emptyList(),
    selectedCategory: SiteCategory?,
    searchQuery: String,
    onSelectCategory: (SiteCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlaySite: (GameSite) -> Unit,
    onPlayBookmarkUrl: (String) -> Unit = {},
    onDeleteBookmark: (String) -> Unit = {},
    onClearDownloads: () -> Unit = {},
    onToggleFavorite: (GameSite) -> Unit,
    onAddSite: (name: String, url: String, category: SiteCategory) -> Unit,
    onUpdateSite: (id: String, name: String, url: String, category: SiteCategory) -> Unit,
    onDeleteSite: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSite by remember { mutableStateOf<GameSite?>(null) }
    var deletingSite by remember { mutableStateOf<GameSite?>(null) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showDownloadsDialog by remember { mutableStateOf(false) }

    val filteredSites = remember(sites, selectedCategory, searchQuery) {
        sites.filter { site ->
            val matchesCat = selectedCategory == null || site.category == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                site.name.contains(searchQuery, ignoreCase = true) ||
                site.url.contains(searchQuery, ignoreCase = true) ||
                (site.descriptionAr?.contains(searchQuery, ignoreCase = true) == true)
            matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header row with title + Bookmarks + Downloads + Add Site button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "مواقع الألعاب" else "Game Sites",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = { showBookmarksDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = if (isArabic) "الإشارات المرجعية" else "Bookmarks",
                            tint = AccentGold
                        )
                    }
                    IconButton(onClick = { showDownloadsDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = if (isArabic) "التنزيلات" else "Downloads",
                            tint = AccentGreen
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_site_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isArabic) "إضافة موقع" else "Add Site",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Search input
        item {
            GameVerseSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = if (isArabic) "ابحث في مواقع الألعاب..." else "Search sites...",
                testTag = "sites_search_input"
            )
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(if (isArabic) "الكل (${sites.size})" else "All (${sites.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentCyan,
                            selectedLabelColor = CosmicBackground
                        )
                    )
                }
                items(SiteCategory.entries) { cat ->
                    val count = sites.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                        label = { Text("${if (isArabic) cat.arabicLabel else cat.englishLabel} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cat.color(),
                            selectedLabelColor = CosmicBackground
                        )
                    )
                }
            }
        }

        if (filteredSites.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (isArabic) "لا توجد مواقع في هذا القسم" else "No sites match this filter",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(filteredSites, key = { it.id }) { site ->
                SiteListCard(
                    site = site,
                    isArabic = isArabic,
                    isFavorite = favoriteIds.contains(site.id),
                    onPlay = { onPlaySite(site) },
                    onToggleFavorite = { onToggleFavorite(site) },
                    onEdit = { editingSite = site },
                    onPinShortcut = {
                        BrowserSecurityHelper.createHomeShortcut(
                            context = context,
                            itemId = site.id,
                            itemType = "SITE",
                            title = site.name,
                            subtitle = if (isArabic) site.category.arabicLabel else site.category.englishLabel,
                            url = site.url,
                            requiresPcControls = site.requiresPcControls
                        )
                    },
                    onDelete = { deletingSite = site }
                )
            }
        }
    }

    if (showBookmarksDialog) {
        BookmarksListDialog(
            bookmarks = bookmarks,
            isArabic = isArabic,
            onOpenUrl = onPlayBookmarkUrl,
            onDeleteBookmark = onDeleteBookmark,
            onDismiss = { showBookmarksDialog = false }
        )
    }

    if (showDownloadsDialog) {
        DownloadsListDialog(
            downloads = downloads,
            isArabic = isArabic,
            onClearAll = onClearDownloads,
            onDismiss = { showDownloadsDialog = false }
        )
    }

    if (showAddDialog) {
        SiteEditorDialog(
            initialSite = null,
            isArabic = isArabic,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, url, cat ->
                onAddSite(name, url, cat)
                showAddDialog = false
            }
        )
    }

    editingSite?.let { site ->
        SiteEditorDialog(
            initialSite = site,
            isArabic = isArabic,
            onDismiss = { editingSite = null },
            onConfirm = { name, url, cat ->
                onUpdateSite(site.id, name, url, cat)
                editingSite = null
            }
        )
    }

    deletingSite?.let { site ->
        AlertDialog(
            onDismissRequest = { deletingSite = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(if (isArabic) "حذف الموقع" else "Delete Site") },
            text = {
                Text(
                    if (isArabic) "هل تريد حذف \"${site.name}\" من القائمة؟"
                    else "Remove \"${site.name}\" from sites?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSite(site.id)
                        deletingSite = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPink)
                ) {
                    Text(if (isArabic) "حذف" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSite = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SiteListCard(
    site: GameSite,
    isArabic: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onPinShortcut: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .testTag("site_card_${site.id}"),
        shape = RoundedCornerShape(20.dp),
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
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(site.accentColor()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = site.initialLetter(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    ),
                    color = CosmicBackground
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = site.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    site.featuredBadge?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AccentGold.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = badge,
                                color = AccentGold,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                val desc = if (isArabic) site.descriptionAr else site.descriptionEn
                Text(
                    text = desc ?: (if (isArabic) site.category.arabicLabel else site.category.englishLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isArabic) "مفضلة" else "Favorite",
                    tint = if (isFavorite) AccentPink else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = if (isArabic) "خيارات" else "Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (isArabic) "تعديل" else "Edit") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { menuExpanded = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isArabic) "تثبيت اختصار" else "Pin Shortcut") },
                        leadingIcon = { Icon(Icons.Default.AddToHomeScreen, contentDescription = null, tint = AccentCyan) },
                        onClick = { menuExpanded = false; onPinShortcut() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isArabic) "حذف" else "Delete", color = AccentPink) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = AccentPink) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }

            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("play_site_${site.id}")
            ) {
                Text(text = if (isArabic) "العب" else "Play", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
