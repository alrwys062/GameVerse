package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val itemId: String,
    val itemType: String, // "SITE" or "OFFLINE"
    val title: String,
    val subtitle: String,
    val url: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey val itemId: String,
    val itemType: String, // "SITE" or "OFFLINE"
    val title: String,
    val subtitle: String,
    val url: String,
    val lastPlayedAt: Long = System.currentTimeMillis(),
    val totalPlaySeconds: Long = 0L,
    val playCount: Int = 1
)

@Entity(tableName = "imported_games")
data class ImportedGameEntity(
    @PrimaryKey val id: String,
    val title: String,
    val gameType: String, // OfflineGameType.name
    val localPath: String, // Relative path inside imported_games/
    val entryFile: String, // e.g., index.html or rom filename
    val fileSizeBytes: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT itemId FROM favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE itemId = :itemId")
    suspend fun deleteById(itemId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE itemId = :itemId)")
    suspend fun isFavorite(itemId: String): Boolean
}

@Dao
interface PlayHistoryDao {
    @Query("SELECT * FROM play_history ORDER BY lastPlayedAt DESC")
    fun observeAll(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 10): Flow<List<PlayHistoryEntity>>

    @Query("SELECT COALESCE(SUM(totalPlaySeconds), 0) FROM play_history")
    fun observeTotalPlaySeconds(): Flow<Long>

    @Query("SELECT * FROM play_history WHERE itemId = :itemId LIMIT 1")
    suspend fun getById(itemId: String): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PlayHistoryEntity)

    @Query("DELETE FROM play_history")
    suspend fun clearAll()
}

@Dao
interface ImportedGameDao {
    @Query("SELECT * FROM imported_games ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<ImportedGameEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(game: ImportedGameEntity)

    @Query("DELETE FROM imported_games WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM imported_games WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ImportedGameEntity?
}

@Database(
    entities = [FavoriteEntity::class, PlayHistoryEntity::class, ImportedGameEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playHistoryDao(): PlayHistoryDao
    abstract fun importedGameDao(): ImportedGameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "gameverse_local.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
