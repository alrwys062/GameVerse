package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.PlayHistoryEntity
import com.example.data.model.GameGenreTag
import com.example.data.model.GameSite
import com.example.data.model.SiteCategory
import com.example.ui.components.GameVerseSearchBar
import com.example.ui.components.SiteEditorDraft
import com.example.ui.components.SiteEditorDialog
import com.example.ui.player.BookmarksListDialog
import com.example.ui.player.BrowserSecurityHelper
import com.example.ui.player.CustomTabsHelper
import com.example.ui.player.DownloadsListDialog
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SitesScreen(
    isArabic: Boolean,
    sites: List<GameSite>,
    favoriteIds: Set<String>,
    recentHistory: List<PlayHistoryEntity> = emptyList(),
    bookmarks: List<BookmarkEntity> = emptyList(),
    downloads: List<DownloadRecordEntity> = emptyList(),
    selectedCategory: SiteCategory?,
    selectedGenreTag: GameGenreTag? = null,
    searchQuery: String,
    onSelectCategory: (SiteCategory?) -> Unit,
    onSelectGenreTag: (GameGenreTag?) -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onPlaySite: (GameSite) -> Unit,
    onPlayBookmarkUrl: (String) -> Unit = {},
    onDeleteBookmark: (String) -> Unit = {},
    onClearDownloads: () -> Unit = {},
    onToggleFavorite: (GameSite) -> Unit,
    onPickCoverImage: suspend (Uri) -> Result<String> = { Result.failure(IllegalStateException("Unavailable")) },
    onAddSite: (SiteEditorDraft) -> Unit,
    onUpdateSite: (id: String, draft: SiteEditorDraft) -> Unit,
    onDeleteSite: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSite by remember { mutableStateOf<GameSite?>(null) }
    var deletingSite by remember { mutableStateOf<GameSite?>(null) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showDownloadsDialog by remember { mutableStateOf(false) }

    val recentSites = remember(recentHistory, sites) {
        recentHistory.filter { it.itemType == "SITE" }.take(8).map { hist ->
            sites.firstOrNull { it.id == hist.itemId } ?: GameSite(
                id = hist.itemId,
                name = hist.title,
                url = hist.url,
                category = SiteCategory.BROWSER,
                requiresPcControls = BrowserSecurityHelper.isPcGameSiteUrl(hist.url)
            )
        }
    }

    val filteredSites = remember(sites, selectedCategory, selectedGenreTag, searchQuery) {
        sites.filter { site ->
            val matchesCat = selectedCategory == null || site.category == selectedCategory
            val matchesGenre = selectedGenreTag == null || site.genreTags.contains(selectedGenreTag)
            val matchesQuery = searchQuery.isBlank() ||
                site.name.contains(searchQuery, ignoreCase = true) ||
                site.url.contains(searchQuery, ignoreCase = true) ||
                (site.descriptionAr?.contains(searchQuery, ignoreCase = true) == true) ||
                (site.descriptionEn?.contains(searchQuery, ignoreCase = true) == true)
            matchesCat && matchesGenre && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 780.dp)
            .testTag("sites_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header row: GAME WEBSITES + Bookmarks + Downloads + Add Site button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GAME WEBSITES",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = AccentCyan
                    )
                    Text(
                        text = if (isArabic) "مكتبة مواقع الألعاب (${sites.size})" else "Online Game Sites (${sites.size})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                placeholder = if (isArabic) "ابحث في مواقع الألعاب أو التصنيفات..." else "Search websites or genres...",
                testTag = "sites_search_input"
            )
        }

        // Recently opened sites horizontal strip
        if (recentSites.isNotEmpty() && searchQuery.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, tint = AccentGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isArabic) "المواقع المفتوحة مؤخراً" else "Recently Opened Sites",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentGold
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentSites, key = { "recent_${it.id}" }) { site ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onPlaySite(site) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(site.accentColor()),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = site.initialLetter(),
                                            color = CosmicBackground,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Text(
                                        text = site.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Platform category filter chips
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

        // 15 Genre Tags filter strip
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("genre_filter_row")
            ) {
                item {
                    FilterChip(
                        selected = selectedGenreTag == null,
                        onClick = { onSelectGenreTag(null) },
                        label = { Text(if (isArabic) "كل التصنيفات" else "All Genres") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(GameGenreTag.entries) { tag ->
                    FilterChip(
                        selected = selectedGenreTag == tag,
                        onClick = { onSelectGenreTag(if (selectedGenreTag == tag) null else tag) },
                        label = { Text(if (isArabic) tag.arabicLabel else tag.englishLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tag.color(),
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
                        text = if (isArabic) "لا توجد مواقع مطابقة للتصفية الحالية" else "No sites match this filter",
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
                    onOpenExternal = { CustomTabsHelper.openInCustomTab(context, site.url) },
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
            onPickCoverImage = onPickCoverImage,
            onDismiss = { showAddDialog = false },
            onConfirm = { draft ->
                onAddSite(draft)
                showAddDialog = false
            }
        )
    }

    editingSite?.let { site ->
        SiteEditorDialog(
            initialSite = site,
            isArabic = isArabic,
            onPickCoverImage = onPickCoverImage,
            onDismiss = { editingSite = null },
            onConfirm = { draft ->
                onUpdateSite(site.id, draft)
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
    onOpenExternal: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onPinShortcut: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val coverBitmap by produceState<Bitmap?>(initialValue = null, site.imageUri) {
        value = site.imageUri?.let { path ->
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(path)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }.getOrNull()
            }
        }
    }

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
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(site.accentColor()),
                contentAlignment = Alignment.Center
            ) {
                if (coverBitmap != null) {
                    Image(
                        bitmap = coverBitmap!!.asImageBitmap(),
                        contentDescription = site.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = site.initialLetter(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        ),
                        color = CosmicBackground
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                    if (site.openExternalBrowser) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = "External Browser",
                            tint = AccentCyan,
                            modifier = Modifier.size(15.dp)
                        )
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
                if (site.genreTags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        site.genreTags.take(3).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = tag.color().copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (isArabic) tag.arabicLabel else tag.englishLabel,
                                    color = tag.color(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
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
                        text = { Text(if (isArabic) "تعديل وتخصيص" else "Edit & Customize") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { menuExpanded = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isArabic) "فتح في المتصفح الخارجي" else "Open in External Browser") },
                        leadingIcon = { Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = AccentCyan) },
                        onClick = { menuExpanded = false; onOpenExternal() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isArabic) "تثبيت اختصار" else "Pin Shortcut") },
                        leadingIcon = { Icon(Icons.Default.AddToHomeScreen, contentDescription = null, tint = AccentGold) },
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
