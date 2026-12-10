package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OfflineGame
import com.example.ui.components.GameVerseControllerGraphic
import com.example.ui.components.GameVerseSearchBar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentPink
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleLight
import com.example.ui.viewmodel.ImportProgressState

@Composable
fun OfflineScreen(
    isArabic: Boolean,
    games: List<OfflineGame>,
    favoriteIds: Set<String>,
    searchQuery: String,
    importState: ImportProgressState,
    onSearchQueryChange: (String) -> Unit,
    onPlayGame: (OfflineGame) -> Unit,
    onToggleFavorite: (OfflineGame) -> Unit,
    onImportFileUri: (android.net.Uri) -> Unit,
    onDeleteImportedGame: (String) -> Unit,
    onDismissImportStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFileUri(uri)
        }
    }

    var deletingGame by remember { mutableStateOf<OfflineGame?>(null) }

    val filteredGames = remember(games, searchQuery) {
        if (searchQuery.isBlank()) games
        else games.filter {
            it.titleAr.contains(searchQuery, ignoreCase = true) ||
                it.titleEn.contains(searchQuery, ignoreCase = true) ||
                it.type.arabicLabel.contains(searchQuery, ignoreCase = true) ||
                it.type.englishLabel.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 800.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = if (isArabic) "ألعابي أوفلاين" else "My Offline Games",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Big purple CTA button matching mockup
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(PrimaryPurple, PrimaryPurpleLight)
                        )
                    )
                    .clickable(enabled = !importState.isImporting) {
                        filePicker.launch(arrayOf("*/*"))
                    }
                    .padding(vertical = 20.dp, horizontal = 16.dp)
                    .testTag("import_game_card"),
                contentAlignment = Alignment.Center
            ) {
                if (importState.isImporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = if (isArabic) "جاري استيراد اللعبة..." else "Importing game...",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isArabic) "+ إضافة لعبة" else "+ Add Game",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "HTML5 • SWF • DOS • ROM (NES / SNES / GBA / Genesis / PS1)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (importState.message != null || importState.error != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val isError = importState.error != null
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isError) AccentPink.copy(alpha = 0.2f) else AccentCyan.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = importState.error ?: importState.message ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissImportStatus) {
                            Text(if (isArabic) "حسناً" else "OK", color = AccentCyan)
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GameVerseSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = if (isArabic) "ابحث في الألعاب الأوفلاين..." else "Search offline games...",
                testTag = "offline_search_input"
            )
        }

        items(filteredGames, key = { it.id }) { game ->
            OfflineGameTile(
                game = game,
                isArabic = isArabic,
                isFavorite = favoriteIds.contains(game.id),
                onPlay = { onPlayGame(game) },
                onToggleFavorite = { onToggleFavorite(game) },
                onDelete = { deletingGame = game }
            )
        }
    }

    deletingGame?.let { game ->
        AlertDialog(
            onDismissRequest = { deletingGame = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(if (isArabic) "حذف اللعبة" else "Delete Game") },
            text = {
                Text(
                    if (isArabic) "هل تريد حذف \"${game.titleAr}\" من الجهاز؟"
                    else "Remove \"${game.titleEn}\" from offline storage?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteImportedGame(game.id)
                        deletingGame = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPink)
                ) {
                    Text(if (isArabic) "حذف" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingGame = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun OfflineGameTile(
    game: OfflineGame,
    isArabic: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlay)
            .testTag("offline_game_${game.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(game.cardColor),
                contentAlignment = Alignment.Center
            ) {
                GameVerseControllerGraphic(
                    modifier = Modifier.size(width = 66.dp, height = 50.dp),
                    bodyColor = Color.White,
                    dpadColor = CosmicBackground
                )

                // Favorite button overlay
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CosmicBackground.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) AccentPink else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Delete button for imported games
                if (!game.isBuiltIn) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(CosmicBackground.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isArabic) game.titleAr else game.titleEn,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (!game.isBuiltIn) {
                    Text(
                        text = if (isArabic) game.type.arabicLabel else game.type.englishLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
