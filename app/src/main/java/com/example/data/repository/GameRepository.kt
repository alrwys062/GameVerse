package com.example.data.repository

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.FavoriteDao
import com.example.data.local.FavoriteEntity
import com.example.data.local.ImportedGameDao
import com.example.data.local.ImportedGameEntity
import com.example.data.local.PlayHistoryDao
import com.example.data.local.PlayHistoryEntity
import com.example.data.model.OfflineGame
import com.example.data.model.OfflineGameType
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.PrimaryPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder
import java.util.UUID

class GameRepository(
    private val context: Context,
    private val favoriteDao: FavoriteDao,
    private val playHistoryDao: PlayHistoryDao,
    private val importedGameDao: ImportedGameDao,
    private val bookmarkDao: BookmarkDao,
    private val downloadDao: DownloadDao
) {
    val favorites: Flow<List<FavoriteEntity>> = favoriteDao.observeAll()
    val favoriteIds: Flow<Set<String>> = favoriteDao.observeFavoriteIds().map { it.toSet() }
    val playHistory: Flow<List<PlayHistoryEntity>> = playHistoryDao.observeAll()
    val recentHistory: Flow<List<PlayHistoryEntity>> = playHistoryDao.observeRecent(10)
    val totalPlaySeconds: Flow<Long> = playHistoryDao.observeTotalPlaySeconds()
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val downloads: Flow<List<DownloadRecordEntity>> = downloadDao.observeAll()

    val builtInOfflineGames: List<OfflineGame> = listOf(
        OfflineGame(
            id = "builtin_snake",
            titleAr = "الثعبان",
            titleEn = "Snake",
            type = OfflineGameType.BUILTIN_HTML5,
            launchUrl = "https://appassets.androidplatform.net/assets/games/snake.html",
            cardColor = AccentCyan,
            isBuiltIn = true
        ),
        OfflineGame(
            id = "builtin_tetris",
            titleAr = "مكعبات",
            titleEn = "Blocks",
            type = OfflineGameType.BUILTIN_HTML5,
            launchUrl = "https://appassets.androidplatform.net/assets/games/tetris.html",
            cardColor = AccentPink,
            isBuiltIn = true
        ),
        OfflineGame(
            id = "builtin_2048",
            titleAr = "2048",
            titleEn = "2048",
            type = OfflineGameType.BUILTIN_HTML5,
            launchUrl = "https://appassets.androidplatform.net/assets/games/game2048.html",
            cardColor = AccentGold,
            isBuiltIn = true
        ),
        OfflineGame(
            id = "builtin_tictactoe",
            titleAr = "إكس أو",
            titleEn = "Tic Tac Toe",
            type = OfflineGameType.BUILTIN_HTML5,
            launchUrl = "https://appassets.androidplatform.net/assets/games/tictactoe.html",
            cardColor = PrimaryPurple,
            isBuiltIn = true
        ),
        OfflineGame(
            id = "builtin_memory",
            titleAr = "الذاكرة",
            titleEn = "Memory",
            type = OfflineGameType.BUILTIN_HTML5,
            launchUrl = "https://appassets.androidplatform.net/assets/games/memory.html",
            cardColor = AccentGreen,
            isBuiltIn = true
        ),
        OfflineGame(
            id = "builtin_breakout",
            titleAr = "كسر الطوب",
            titleEn = "Brick Breaker",
            type = OfflineGameType.BUILTIN_HTML5,
            launchUrl = "https://appassets.androidplatform.net/assets/games/breakout.html",
            cardColor = AccentOrange,
            isBuiltIn = true
        )
    )

    val importedGames: Flow<List<OfflineGame>> = importedGameDao.observeAll().map { entities ->
        entities.map { entity -> entity.toOfflineGame() }
    }

    private fun ImportedGameEntity.toOfflineGame(): OfflineGame {
        val type = runCatching { OfflineGameType.valueOf(gameType) }
            .getOrDefault(OfflineGameType.IMPORTED_HTML5)
        val launchUrl = buildLaunchUrl(type, localPath, entryFile, title)
        return OfflineGame(
            id = id,
            titleAr = title,
            titleEn = title,
            type = type,
            launchUrl = launchUrl,
            cardColor = type.badgeColor,
            isBuiltIn = false,
            fileSizeBytes = fileSizeBytes,
            addedAt = addedAt
        )
    }

    private fun buildLaunchUrl(
        type: OfflineGameType,
        localPath: String,
        entryFile: String,
        title: String
    ): String {
        val base = "https://appassets.androidplatform.net"
        val encodedFileUrl = URLEncoder.encode("$base/imported/$localPath/$entryFile", "UTF-8")
        val encodedTitle = URLEncoder.encode(title, "UTF-8")
        return when (type) {
            OfflineGameType.BUILTIN_HTML5 -> "$base/assets/games/$entryFile"
            OfflineGameType.IMPORTED_HTML5 -> "$base/imported/$localPath/$entryFile"
            OfflineGameType.SWF_RUFFLE ->
                "$base/assets/emulators/ruffle_player.html?file=$encodedFileUrl&title=$encodedTitle"
            OfflineGameType.DOS_JSDOS ->
                "$base/assets/emulators/dos_player.html?file=$encodedFileUrl&title=$encodedTitle"
            OfflineGameType.ROM_NES ->
                "$base/assets/emulators/ejs_player.html?core=nes&file=$encodedFileUrl&title=$encodedTitle"
            OfflineGameType.ROM_SNES ->
                "$base/assets/emulators/ejs_player.html?core=snes&file=$encodedFileUrl&title=$encodedTitle"
            OfflineGameType.ROM_GBA ->
                "$base/assets/emulators/ejs_player.html?core=gba&file=$encodedFileUrl&title=$encodedTitle"
            OfflineGameType.ROM_GENESIS ->
                "$base/assets/emulators/ejs_player.html?core=segaMD&file=$encodedFileUrl&title=$encodedTitle"
            OfflineGameType.ROM_PS1 ->
                "$base/assets/emulators/ejs_player.html?core=psx&file=$encodedFileUrl&title=$encodedTitle"
        }
    }

    suspend fun toggleFavorite(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String,
        url: String
    ) {
        if (favoriteDao.isFavorite(itemId)) {
            favoriteDao.deleteById(itemId)
        } else {
            favoriteDao.insert(
                FavoriteEntity(
                    itemId = itemId,
                    itemType = itemType,
                    title = title,
                    subtitle = subtitle,
                    url = url
                )
            )
        }
    }

    suspend fun getAllFavoritesOnce(): List<FavoriteEntity> = favoriteDao.getAllOnce()

    suspend fun restoreFavorites(items: List<FavoriteEntity>) {
        items.forEach { favoriteDao.insert(it) }
    }

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        return if (bookmarkDao.existsByUrl(url)) {
            bookmarkDao.deleteByUrl(url)
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    id = "bm_${UUID.randomUUID().toString().take(8)}",
                    title = title.ifBlank { url },
                    url = url
                )
            )
            true
        }
    }

    suspend fun deleteBookmark(id: String) {
        bookmarkDao.deleteById(id)
    }

    suspend fun getAllBookmarksOnce(): List<BookmarkEntity> = bookmarkDao.getAllOnce()

    suspend fun restoreBookmarks(items: List<BookmarkEntity>) {
        items.forEach { bookmarkDao.insert(it) }
    }

    suspend fun addDownloadRecord(fileName: String, url: String, localPath: String, sizeBytes: Long, status: String) {
        downloadDao.insert(
            DownloadRecordEntity(
                id = "dl_${UUID.randomUUID().toString().take(8)}",
                fileName = fileName,
                url = url,
                localPath = localPath,
                sizeBytes = sizeBytes,
                status = status
            )
        )
    }

    suspend fun deleteDownloadRecord(id: String) = withContext(Dispatchers.IO) {
        downloadDao.deleteById(id)
    }

    suspend fun clearDownloads() = withContext(Dispatchers.IO) {
        File(context.filesDir, "downloads").takeIf { it.exists() }?.deleteRecursively()
        downloadDao.clearAll()
    }

    suspend fun recordPlaySession(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String,
        url: String,
        durationSeconds: Long
    ) {
        val existing = playHistoryDao.getById(itemId)
        val newEntry = if (existing != null) {
            existing.copy(
                title = title,
                subtitle = subtitle,
                url = url,
                lastPlayedAt = System.currentTimeMillis(),
                totalPlaySeconds = existing.totalPlaySeconds + durationSeconds.coerceAtLeast(1L),
                playCount = existing.playCount + 1
            )
        } else {
            PlayHistoryEntity(
                itemId = itemId,
                itemType = itemType,
                title = title,
                subtitle = subtitle,
                url = url,
                lastPlayedAt = System.currentTimeMillis(),
                totalPlaySeconds = durationSeconds.coerceAtLeast(1L),
                playCount = 1
            )
        }
        playHistoryDao.upsert(newEntry)
    }

    suspend fun clearPlayHistory() {
        playHistoryDao.clearAll()
    }

    suspend fun insertImportedGame(entity: ImportedGameEntity) {
        importedGameDao.insert(entity)
    }

    suspend fun deleteImportedGame(id: String) = withContext(Dispatchers.IO) {
        val entity = importedGameDao.getById(id)
        if (entity != null) {
            val dir = File(context.filesDir, "imported_games/${entity.localPath}")
            if (dir.exists()) dir.deleteRecursively()
        }
        importedGameDao.deleteById(id)
        favoriteDao.deleteById(id)
    }

    suspend fun calculateCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        fun dirSize(file: File): Long {
            if (!file.exists()) return 0L
            if (file.isFile) return file.length()
            return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
        }
        dirSize(context.cacheDir) + (context.codeCacheDir?.let { dirSize(it) } ?: 0L)
    }

    suspend fun clearAppAndWebCache() {
        withContext(Dispatchers.Main) {
            runCatching {
                WebView(context).apply {
                    clearCache(true)
                    clearHistory()
                    destroy()
                }
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
            }
        }
        withContext(Dispatchers.IO) {
            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        }
    }
}
