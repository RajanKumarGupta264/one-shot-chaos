package com.example.game.data

import com.example.game.model.*
import com.example.game.progression.AchievementDef
import com.example.game.progression.GameCatalogs
import com.example.game.progression.PlayerStatsSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class CompletionRewardResult(
    val coinsEarned: Int,
    val xpEarned: Int,
    val isFirstClear: Boolean,
    val newStarsDelta: Int,
    val newlyUnlockedAchievements: List<AchievementDef>
)

/**
 * Modular monetization abstraction. Keeps monetization cleanly disabled offline
 * with zero fake purchases or ads while preserving an extensible architecture.
 */
interface MonetizationService {
    val isEnabled: Boolean
    val adsRemoved: Boolean
    fun canShowRewardedOffer(): Boolean
}

class OfflineDisabledMonetizationService : MonetizationService {
    override val isEnabled: Boolean = false
    override val adsRemoved: Boolean = true
    override fun canShowRewardedOffer(): Boolean = false
}

class SaveRepository(private val dao: GameDao) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val levelProgressMapFlow: Flow<Map<Int, LevelProgressEntity>> =
        dao.observeAllLevelProgress().map { list -> list.associateBy { it.levelId } }

    suspend fun ensureInitialized(): PlayerProfileEntity {
        val existing = dao.getProfileOnce()
        if (existing != null) return existing
        val fresh = PlayerProfileEntity()
        dao.upsertProfile(fresh)
        return fresh
    }

    suspend fun recordShotFired(ricochets: Int = 0, chains: Int = 0, portals: Int = 0, gravFlips: Int = 0) {
        val p = ensureInitialized()
        dao.upsertProfile(
            p.copy(
                totalShotsFired = p.totalShotsFired + 1,
                totalRicochets = p.totalRicochets + ricochets,
                totalChainReactions = p.totalChainReactions + chains,
                totalPortalsUsed = p.totalPortalsUsed + portals,
                totalGravityFlips = p.totalGravityFlips + gravFlips
            )
        )
    }

    suspend fun recordRetry() {
        val p = ensureInitialized()
        dao.upsertProfile(p.copy(totalRetries = p.totalRetries + 1))
    }

    suspend fun addPlayTimeSeconds(deltaSec: Long) {
        if (deltaSec <= 0L) return
        val p = ensureInitialized()
        dao.upsertProfile(p.copy(totalPlayTimeSeconds = p.totalPlayTimeSeconds + deltaSec))
    }

    /**
     * Records a completed level with duplicate-reward protection:
     * Full first-clear coins & XP are granted only once per campaign level.
     * Replaying for higher stars awards only the incremental star bonus.
     */
    suspend fun recordLevelVictory(
        level: LevelDefinition,
        starsEarned: Int,
        shotsUsed: Int,
        ricochets: Int,
        chains: Int,
        portals: Int,
        gravityFlips: Int
    ): CompletionRewardResult {
        val current = ensureInitialized()
        val allProgress = dao.getAllLevelProgressOnce().associateBy { it.levelId }.toMutableMap()

        var coinsEarned: Int
        var xpEarned: Int
        var isFirstClear = false
        var newStarsDelta = 0
        var nextHighest = current.highestUnlockedLevel
        var bossWins = current.bossVictories
        var dailyWins = current.dailyCompletions
        var lastDailyDate = current.lastDailyChallengeDate
        var endlessBest = current.endlessBestStage

        when (level.mode) {
            GameMode.CAMPAIGN -> {
                val existing = allProgress[level.levelId]
                isFirstClear = existing == null || !existing.firstRewardClaimed
                val prevStars = existing?.stars ?: 0
                val bestStars = maxOf(prevStars, starsEarned.coerceIn(1, 3))
                newStarsDelta = (bestStars - prevStars).coerceAtLeast(0)
                val bestShots = if (existing == null) shotsUsed else minOf(existing.bestShots, shotsUsed)

                val updatedRow = LevelProgressEntity(
                    levelId = level.levelId,
                    stars = bestStars,
                    bestShots = bestShots,
                    completed = true,
                    firstRewardClaimed = true
                )
                dao.upsertLevelProgress(updatedRow)
                allProgress[level.levelId] = updatedRow

                val tierCoinBonus = when (level.difficultyTier) {
                    DifficultyTier.BOSS_100 -> 200
                    DifficultyTier.SUPER_HARD_50 -> 90
                    DifficultyTier.HARD_25 -> 60
                    DifficultyTier.SPECIAL_10 -> 45
                    DifficultyTier.NORMAL -> 25
                }
                coinsEarned = if (isFirstClear) tierCoinBonus + starsEarned * 15 else newStarsDelta * 15
                xpEarned = if (isFirstClear) 40 + starsEarned * 15 + (tierCoinBonus / 3) else newStarsDelta * 12

                if (level.levelId >= current.highestUnlockedLevel && level.levelId < MAX_CAMPAIGN_LEVEL) {
                    nextHighest = level.levelId + 1
                }
                if (isFirstClear && level.difficultyTier == DifficultyTier.BOSS_100) {
                    bossWins += 1
                }
            }
            GameMode.DAILY_CHALLENGE -> {
                val today = todayDateKey()
                val firstToday = current.lastDailyChallengeDate != today
                coinsEarned = if (firstToday) 150 + starsEarned * 25 else 20
                xpEarned = if (firstToday) 120 else 20
                if (firstToday) {
                    dailyWins += 1
                    lastDailyDate = today
                }
                isFirstClear = firstToday
            }
            GameMode.ENDLESS -> {
                val stage = (level.levelId - MAX_CAMPAIGN_LEVEL).coerceAtLeast(1)
                val isNewRecord = stage > current.endlessBestStage
                if (isNewRecord) endlessBest = stage
                coinsEarned = if (isNewRecord) 65 + starsEarned * 15 else 25
                xpEarned = 55
                isFirstClear = isNewRecord
            }
            GameMode.BOSS_RUSH -> {
                coinsEarned = 110 + starsEarned * 20
                xpEarned = 95
                bossWins += 1
                isFirstClear = true
            }
            else -> {
                coinsEarned = 45 + starsEarned * 10
                xpEarned = 45
                isFirstClear = true
            }
        }

        val perfectBonus = if (shotsUsed <= 1) 1 else 0
        var updatedProfile = current.copy(
            highestUnlockedLevel = nextHighest,
            coins = current.coins + coinsEarned,
            xp = current.xp + xpEarned,
            perfectShotCompletions = current.perfectShotCompletions + perfectBonus,
            bossVictories = bossWins,
            dailyCompletions = dailyWins,
            lastDailyChallengeDate = lastDailyDate,
            endlessBestStage = endlessBest,
            totalRicochets = current.totalRicochets + ricochets,
            totalChainReactions = current.totalChainReactions + chains,
            totalPortalsUsed = current.totalPortalsUsed + portals,
            totalGravityFlips = current.totalGravityFlips + gravityFlips
        )

        // Milestone booster grant every 10th first-clear level
        if (level.mode == GameMode.CAMPAIGN && isFirstClear && level.levelId % 10 == 0) {
            updatedProfile = updatedProfile.copy(
                boosterExtraShot = updatedProfile.boosterExtraShot + 1,
                boosterTrajectory = updatedProfile.boosterTrajectory + 1
            )
        }

        // Evaluate achievements
        val totalCompleted = allProgress.values.count { it.completed }
        val totalStars = allProgress.values.sumOf { it.stars }
        val alreadyUnlocked = updatedProfile.unlockedAchievementsCsv.split(",").filter { it.isNotBlank() }.toSet()
        val statsSnapshot = PlayerStatsSnapshot(
            highestUnlockedLevel = updatedProfile.highestUnlockedLevel,
            totalLevelsCompleted = totalCompleted,
            totalStars = totalStars,
            totalShotsFired = updatedProfile.totalShotsFired,
            totalRetries = updatedProfile.totalRetries,
            perfectShotCompletions = updatedProfile.perfectShotCompletions,
            bossVictories = updatedProfile.bossVictories,
            dailyCompletions = updatedProfile.dailyCompletions,
            totalPlayTimeSeconds = updatedProfile.totalPlayTimeSeconds,
            totalRicochets = updatedProfile.totalRicochets,
            totalChainReactions = updatedProfile.totalChainReactions,
            totalPortalsUsed = updatedProfile.totalPortalsUsed,
            totalGravityFlips = updatedProfile.totalGravityFlips,
            unlockedAgentsCount = updatedProfile.unlockedAgentsCsv.split(",").count { it.isNotBlank() },
            coins = updatedProfile.coins,
            xp = updatedProfile.xp
        )
        val newAchievements = GameCatalogs.evaluateUnlockedIds(statsSnapshot, alreadyUnlocked)
        if (newAchievements.isNotEmpty()) {
            val bonusCoins = newAchievements.sumOf { it.coinReward }
            val mergedIds = (alreadyUnlocked + newAchievements.map { it.id }).joinToString(",")
            updatedProfile = updatedProfile.copy(
                coins = updatedProfile.coins + bonusCoins,
                unlockedAchievementsCsv = mergedIds
            )
        }

        dao.upsertProfile(updatedProfile)
        return CompletionRewardResult(
            coinsEarned = coinsEarned,
            xpEarned = xpEarned,
            isFirstClear = isFirstClear,
            newStarsDelta = newStarsDelta,
            newlyUnlockedAchievements = newAchievements
        )
    }

    suspend fun claimDailyLoginReward(): Pair<Boolean, Int> {
        val p = ensureInitialized()
        val today = todayDateKey()
        if (p.lastDailyRewardDate == today) return false to 0
        val rewardCoins = 120
        dao.upsertProfile(
            p.copy(
                coins = p.coins + rewardCoins,
                boosterExtraShot = p.boosterExtraShot + 1,
                lastDailyRewardDate = today
            )
        )
        return true to rewardCoins
    }

    suspend fun claimMilestoneChest(chestLevelId: Int): Int {
        val p = ensureInitialized()
        val claimed = p.claimedChestsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        val key = chestLevelId.toString()
        if (key in claimed || p.highestUnlockedLevel <= chestLevelId) return 0
        claimed.add(key)
        val reward = 150 + (chestLevelId / 100) * 25
        dao.upsertProfile(
            p.copy(
                coins = p.coins + reward,
                boosterSolution = p.boosterSolution + 1,
                claimedChestsCsv = claimed.joinToString(",")
            )
        )
        return reward
    }

    suspend fun unlockOrSelectAgent(agentId: String): Boolean {
        val p = ensureInitialized()
        val agent = GameCatalogs.agentById(agentId)
        val owned = p.unlockedAgentsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (agent.id in owned) {
            dao.upsertProfile(p.copy(selectedAgentId = agent.id))
            return true
        }
        val canAfford = p.coins >= agent.coinCost
        val levelReached = p.highestUnlockedLevel >= agent.unlockLevel
        if (!canAfford && !levelReached) return false
        val cost = if (levelReached && agent.coinCost == 0) 0 else agent.coinCost
        if (p.coins < cost) return false
        owned.add(agent.id)
        dao.upsertProfile(
            p.copy(
                coins = p.coins - cost,
                selectedAgentId = agent.id,
                unlockedAgentsCsv = owned.joinToString(",")
            )
        )
        return true
    }

    suspend fun unlockOrSelectTrail(trailId: String): Boolean {
        val p = ensureInitialized()
        val trail = GameCatalogs.trailById(trailId)
        val owned = p.unlockedTrailsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (trail.id in owned) {
            dao.upsertProfile(p.copy(selectedTrailId = trail.id))
            return true
        }
        if (p.coins < trail.coinCost) return false
        owned.add(trail.id)
        dao.upsertProfile(
            p.copy(
                coins = p.coins - trail.coinCost,
                selectedTrailId = trail.id,
                unlockedTrailsCsv = owned.joinToString(",")
            )
        )
        return true
    }

    suspend fun consumeBooster(type: BoosterType): Boolean {
        val p = ensureInitialized()
        val updated = when (type) {
            BoosterType.EXTRA_SHOT -> if (p.boosterExtraShot > 0) p.copy(boosterExtraShot = p.boosterExtraShot - 1) else null
            BoosterType.TRAJECTORY_HINT -> if (p.boosterTrajectory > 0) p.copy(boosterTrajectory = p.boosterTrajectory - 1) else null
            BoosterType.SHOT_REWIND -> if (p.boosterRewind > 0) p.copy(boosterRewind = p.boosterRewind - 1) else null
            BoosterType.TIME_FREEZE -> if (p.boosterFreeze > 0) p.copy(boosterFreeze = p.boosterFreeze - 1) else null
            BoosterType.PRECISION_GUIDE -> if (p.boosterPrecision > 0) p.copy(boosterPrecision = p.boosterPrecision - 1) else null
            BoosterType.SOLUTION_HINT -> if (p.boosterSolution > 0) p.copy(boosterSolution = p.boosterSolution - 1) else null
        } ?: return false
        dao.upsertProfile(updated)
        return true
    }

    suspend fun buyBooster(type: BoosterType): Boolean {
        val p = ensureInitialized()
        if (p.coins < type.coinCost) return false
        val updated = when (type) {
            BoosterType.EXTRA_SHOT -> p.copy(coins = p.coins - type.coinCost, boosterExtraShot = p.boosterExtraShot + 1)
            BoosterType.TRAJECTORY_HINT -> p.copy(coins = p.coins - type.coinCost, boosterTrajectory = p.boosterTrajectory + 1)
            BoosterType.SHOT_REWIND -> p.copy(coins = p.coins - type.coinCost, boosterRewind = p.boosterRewind + 1)
            BoosterType.TIME_FREEZE -> p.copy(coins = p.coins - type.coinCost, boosterFreeze = p.boosterFreeze + 1)
            BoosterType.PRECISION_GUIDE -> p.copy(coins = p.coins - type.coinCost, boosterPrecision = p.boosterPrecision + 1)
            BoosterType.SOLUTION_HINT -> p.copy(coins = p.coins - type.coinCost, boosterSolution = p.boosterSolution + 1)
        }
        dao.upsertProfile(updated)
        return true
    }

    suspend fun updateSettings(
        masterVolume: Float? = null,
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        vibrationEnabled: Boolean? = null,
        reducedMotion: Boolean? = null,
        graphicsQuality: GraphicsQuality? = null
    ) {
        val p = ensureInitialized()
        dao.upsertProfile(
            p.copy(
                masterVolume = masterVolume ?: p.masterVolume,
                musicVolume = musicVolume ?: p.musicVolume,
                sfxVolume = sfxVolume ?: p.sfxVolume,
                vibrationEnabled = vibrationEnabled ?: p.vibrationEnabled,
                reducedMotion = reducedMotion ?: p.reducedMotion,
                graphicsQuality = graphicsQuality?.name ?: p.graphicsQuality
            )
        )
    }

    suspend fun exportSaveJson(): String {
        val p = ensureInitialized()
        val levels = dao.getAllLevelProgressOnce()
        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("highestUnlockedLevel", p.highestUnlockedLevel)
            put("coins", p.coins)
            put("xp", p.xp)
            put("selectedAgentId", p.selectedAgentId)
            put("selectedTrailId", p.selectedTrailId)
            put("unlockedAgentsCsv", p.unlockedAgentsCsv)
            put("unlockedTrailsCsv", p.unlockedTrailsCsv)
            put("unlockedAchievementsCsv", p.unlockedAchievementsCsv)
            put("claimedChestsCsv", p.claimedChestsCsv)
            put("boosterExtraShot", p.boosterExtraShot)
            put("boosterTrajectory", p.boosterTrajectory)
            put("boosterRewind", p.boosterRewind)
            put("boosterFreeze", p.boosterFreeze)
            put("boosterPrecision", p.boosterPrecision)
            put("boosterSolution", p.boosterSolution)
            put("totalShotsFired", p.totalShotsFired)
            put("totalRetries", p.totalRetries)
            put("perfectShotCompletions", p.perfectShotCompletions)
            put("bossVictories", p.bossVictories)
            put("dailyCompletions", p.dailyCompletions)
            put("totalPlayTimeSeconds", p.totalPlayTimeSeconds)
            val arr = JSONArray()
            levels.forEach { lp ->
                arr.put(JSONObject().apply {
                    put("id", lp.levelId)
                    put("stars", lp.stars)
                    put("bestShots", lp.bestShots)
                    put("completed", lp.completed)
                    put("claimed", lp.firstRewardClaimed)
                })
            }
            put("levels", arr)
        }
        return root.toString(2)
    }

    suspend fun importSaveJson(rawJson: String): Result<Int> = runCatching {
        val root = JSONObject(rawJson)
        val version = root.optInt("schemaVersion", -1)
        require(version == 1) { "Unsupported save version" }
        val current = ensureInitialized()
        val importedProfile = current.copy(
            highestUnlockedLevel = root.optInt("highestUnlockedLevel", 1).coerceIn(1, MAX_CAMPAIGN_LEVEL),
            coins = root.optInt("coins", 250).coerceAtLeast(0),
            xp = root.optInt("xp", 0).coerceAtLeast(0),
            selectedAgentId = root.optString("selectedAgentId", "agent_zero"),
            selectedTrailId = root.optString("selectedTrailId", "trail_gold"),
            unlockedAgentsCsv = root.optString("unlockedAgentsCsv", "agent_zero"),
            unlockedTrailsCsv = root.optString("unlockedTrailsCsv", "trail_gold"),
            unlockedAchievementsCsv = root.optString("unlockedAchievementsCsv", ""),
            claimedChestsCsv = root.optString("claimedChestsCsv", ""),
            boosterExtraShot = root.optInt("boosterExtraShot", 3).coerceAtLeast(0),
            boosterTrajectory = root.optInt("boosterTrajectory", 3).coerceAtLeast(0),
            boosterRewind = root.optInt("boosterRewind", 2).coerceAtLeast(0),
            boosterFreeze = root.optInt("boosterFreeze", 2).coerceAtLeast(0),
            boosterPrecision = root.optInt("boosterPrecision", 2).coerceAtLeast(0),
            boosterSolution = root.optInt("boosterSolution", 2).coerceAtLeast(0),
            totalShotsFired = root.optInt("totalShotsFired", 0).coerceAtLeast(0),
            totalRetries = root.optInt("totalRetries", 0).coerceAtLeast(0),
            perfectShotCompletions = root.optInt("perfectShotCompletions", 0).coerceAtLeast(0),
            bossVictories = root.optInt("bossVictories", 0).coerceAtLeast(0),
            dailyCompletions = root.optInt("dailyCompletions", 0).coerceAtLeast(0),
            totalPlayTimeSeconds = root.optLong("totalPlayTimeSeconds", 0L).coerceAtLeast(0L)
        )
        val arr = root.optJSONArray("levels") ?: JSONArray()
        val list = mutableListOf<LevelProgressEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.optInt("id", -1)
            if (id in 1..MAX_CAMPAIGN_LEVEL) {
                list.add(
                    LevelProgressEntity(
                        levelId = id,
                        stars = obj.optInt("stars", 1).coerceIn(1, 3),
                        bestShots = obj.optInt("bestShots", 1).coerceAtLeast(1),
                        completed = obj.optBoolean("completed", true),
                        firstRewardClaimed = obj.optBoolean("claimed", true)
                    )
                )
            }
        }
        dao.upsertProfile(importedProfile)
        dao.clearAllLevelProgress()
        dao.upsertLevelProgressList(list)
        list.size
    }

    companion object {
        fun todayDateKey(): String {
            val cal = Calendar.getInstance()
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            return "%04d-%02d-%02d".format(y, m, d)
        }
    }
}
