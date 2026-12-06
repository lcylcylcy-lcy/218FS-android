package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val profileId: String,
    val nickname: String,
    val saveJson: String,
    val isActive: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "leaderboard_cache")
data class LeaderboardCacheEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val nickname: String,
    val mode: String, // "timed" | "survival"
    val heroId: String,
    val heroName: String,
    val kills: Int,
    val survivalSec: Int,
    val score: Double,
    val updatedAt: Long
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val action: String, // "saveProfile" | "submitScore"
    val payloadJson: String,
    val createdAt: Long
)

@Entity(tableName = "github_sync")
data class GitHubSyncEntity(
    @PrimaryKey val id: String = "lcylcylcy-lcy/218FS",
    val repoSlug: String = "lcylcylcy-lcy/218FS",
    val currentSha: String = "753ccd2",
    val latestCommitMessage: String = "feat: optimize UI layout and responsive scaling",
    val latestCommitDate: String = "2026-12-06T14:52:34Z",
    val latestReleaseTag: String = "",
    val latestReleaseUrl: String = "https://github.com/lcylcylcy-lcy/218FS/releases",
    val syncedWebhookUrl: String = "",
    val syncedStageCount: Int = 40,
    val syncedHeroCount: Int = 15,
    val syncedGearCount: Int = 60,
    val commitsJson: String = "[]",
    val statusMessage: String = "已同步本地離線資料庫",
    val lastSyncedAt: Long = 0L
)

@Dao
interface SaveSlotDao {
    @Query("SELECT * FROM save_slots WHERE isActive = 1 LIMIT 1")
    fun observeActiveSave(): Flow<SaveSlotEntity?>

    @Query("SELECT * FROM save_slots WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveSave(): SaveSlotEntity?

    @Query("SELECT * FROM save_slots ORDER BY updatedAt DESC")
    fun observeAllSlots(): Flow<List<SaveSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(slot: SaveSlotEntity)

    @Query("UPDATE save_slots SET isActive = 0")
    suspend fun clearActiveFlags()
}

@Dao
interface LeaderboardDao {
    @Query("SELECT * FROM leaderboard_cache WHERE mode = :mode ORDER BY score DESC, kills DESC")
    fun observeByMode(mode: String): Flow<List<LeaderboardCacheEntity>>

    @Query("DELETE FROM leaderboard_cache WHERE mode = :mode")
    suspend fun clearMode(mode: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LeaderboardCacheEntity>)

    @Query("DELETE FROM leaderboard_cache WHERE id = :entryId")
    suspend fun deleteEntry(entryId: String)
}

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync ORDER BY createdAt ASC")
    suspend fun getAllPending(): List<PendingSyncEntity>

    @Query("SELECT COUNT(*) FROM pending_sync")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingSyncEntity)

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface GitHubSyncDao {
    @Query("SELECT * FROM github_sync LIMIT 1")
    fun observeSyncState(): Flow<GitHubSyncEntity?>

    @Query("SELECT * FROM github_sync LIMIT 1")
    suspend fun getSyncState(): GitHubSyncEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GitHubSyncEntity)
}
