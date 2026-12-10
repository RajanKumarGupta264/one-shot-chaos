package com.example.game.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val saveVersion: Int = 1,
    val highestUnlockedLevel: Int = 1,
    val coins: Int = 250,
    val xp: Int = 0,
    val selectedAgentId: String = "agent_zero",
    val selectedTrailId: String = "trail_gold",
    val unlockedAgentsCsv: String = "agent_zero",
    val unlockedTrailsCsv: String = "trail_gold",
    val unlockedAchievementsCsv: String = "",
    val claimedChestsCsv: String = "",
    // Boosters
    val boosterExtraShot: Int = 3,
    val boosterTrajectory: Int = 3,
    val boosterRewind: Int = 2,
    val boosterFreeze: Int = 2,
    val boosterPrecision: Int = 2,
    val boosterSolution: Int = 2,
    // Settings
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.40f,
    val sfxVolume: Float = 0.90f,
    val vibrationEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val graphicsQuality: String = "HIGH",
    // Real Gameplay Statistics
    val totalShotsFired: Int = 0,
    val totalRetries: Int = 0,
    val perfectShotCompletions: Int = 0,
    val bossVictories: Int = 0,
    val dailyCompletions: Int = 0,
    val totalPlayTimeSeconds: Long = 0L,
    val totalRicochets: Int = 0,
    val totalChainReactions: Int = 0,
    val totalPortalsUsed: Int = 0,
    val totalGravityFlips: Int = 0,
    val lastDailyChallengeDate: String = "",
    val lastDailyRewardDate: String = "",
    val endlessBestStage: Int = 0
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelId: Int,
    val stars: Int,
    val bestShots: Int,
    val completed: Boolean,
    val firstRewardClaimed: Boolean
)

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM level_progress")
    fun observeAllLevelProgress(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress")
    suspend fun getAllLevelProgressOnce(): List<LevelProgressEntity>

    @Query("SELECT * FROM level_progress WHERE levelId = :levelId")
    suspend fun getLevelProgress(levelId: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelProgress(progress: LevelProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelProgressList(list: List<LevelProgressEntity>)

    @Query("DELETE FROM level_progress")
    suspend fun clearAllLevelProgress()
}

@Database(
    entities = [PlayerProfileEntity::class, LevelProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "one_shot_chaos_v1.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
