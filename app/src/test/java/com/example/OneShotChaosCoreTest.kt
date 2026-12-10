package com.example

import com.example.game.level.DifficultyEngine
import com.example.game.level.LevelGenerator
import com.example.game.model.*
import com.example.game.physics.PhysicsSimulation
import com.example.game.progression.GameCatalogs
import com.example.game.world.WorldCatalog
import org.junit.Assert.*
import org.junit.Test

class OneShotChaosCoreTest {

    @Test
    fun validateAll50HandcraftedIntroductoryLevels() {
        for (levelId in 1..50) {
            val level = LevelGenerator.getCampaignLevel(levelId)
            val result = PhysicsSimulation.validateLevel(level)
            assertTrue(
                "Handcrafted level $levelId (${level.title}) failed validation: ${result.reason}",
                result.valid
            )
            assertEquals("Level $levelId should defeat all enemies", level.enemies.size, result.enemiesDefeated)
        }
    }

    @Test
    fun validateRequiredMilestoneLevelsAndAll100WorldBosses() {
        val requiredMilestones = listOf(1, 10, 50, 100, 500, 1_000, 2_500, 5_000, 7_500, 9_999, 10_000)
        for (id in requiredMilestones) {
            val level = LevelGenerator.getCampaignLevel(id)
            val result = PhysicsSimulation.validateLevel(level)
            assertTrue("Milestone level $id failed validation: ${result.reason}", result.valid)
        }

        // Validate every world (1..100): one normal level + its World Boss (every 100th level)
        for (worldIdx in 1..TOTAL_WORLDS) {
            val sampleId = (worldIdx - 1) * 100 + 37
            val sampleLevel = LevelGenerator.getCampaignLevel(sampleId)
            assertTrue(
                "World $worldIdx sample level $sampleId failed validation",
                PhysicsSimulation.validateLevel(sampleLevel).valid
            )

            val bossId = worldIdx * 100
            val bossLevel = LevelGenerator.getCampaignLevel(bossId)
            assertEquals(DifficultyTier.BOSS_100, bossLevel.difficultyTier)
            assertTrue(
                "World $worldIdx boss level $bossId failed validation",
                PhysicsSimulation.validateLevel(bossLevel).valid
            )
        }
    }

    @Test
    fun deterministicGenerationProducesIdenticalPuzzlesAcrossRuns() {
        val checkIds = listOf(7, 42, 125, 1_450, 6_789, 10_000)
        for (id in checkIds) {
            val first = LevelGenerator.getCampaignLevel(id)
            val second = LevelGenerator.getCampaignLevel(id)
            assertEquals(first.seed, second.seed)
            assertEquals(first.playerPos, second.playerPos)
            assertEquals(first.enemies, second.enemies)
            assertEquals(first.platforms, second.platforms)
            assertEquals(first.props, second.props)
            assertEquals(first.knownSolution, second.knownSolution)
        }
    }

    @Test
    fun difficultyClassificationPrecedenceAndProgressionCurve() {
        assertEquals(DifficultyTier.NORMAL, DifficultyEngine.classifyTier(7))
        assertEquals(DifficultyTier.SPECIAL_10, DifficultyEngine.classifyTier(10))
        assertEquals(DifficultyTier.HARD_25, DifficultyEngine.classifyTier(25))
        assertEquals(DifficultyTier.SUPER_HARD_50, DifficultyEngine.classifyTier(50))
        assertEquals(DifficultyTier.BOSS_100, DifficultyEngine.classifyTier(100))
        assertEquals(DifficultyTier.BOSS_100, DifficultyEngine.classifyTier(10_000))

        val early = DifficultyEngine.computeProfile(5)
        val mid = DifficultyEngine.computeProfile(1_200)
        val endgame = DifficultyEngine.computeProfile(9_950)
        assertTrue("Difficulty must rise from early (${early.score}) to mid (${mid.score})", mid.score > early.score)
        assertTrue("Difficulty must rise from mid (${mid.score}) to endgame (${endgame.score})", endgame.score > mid.score)
        assertEquals(100, WorldCatalog.allWorlds.size)
    }

    @Test
    fun allEightGameModesGenerateValidatedPlayableLevels() {
        for (mode in GameMode.entries) {
            val lvl = LevelGenerator.getModeLevel(mode, 1)
            val res = PhysicsSimulation.validateLevel(lvl)
            assertTrue("Mode $mode stage 1 failed validation: ${res.reason}", res.valid)
        }
        assertEquals(11, GameCatalogs.agents.size)
        assertEquals(10, GameCatalogs.ranks.size)
        assertTrue("Must have at least 50 achievements", GameCatalogs.achievements.size >= 50)
    }

    @Test
    fun saveRepositoryUnlocksLevelsPreventsDuplicateRewardsAndTracksAchievements() = kotlinx.coroutines.test.runTest {
        val fakeDao = InMemoryGameDao()
        val repo = com.example.game.data.SaveRepository(fakeDao)
        repo.ensureInitialized()
        repo.recordShotFired()

        val lvl1 = LevelGenerator.getCampaignLevel(1)
        val firstWin = repo.recordLevelVictory(lvl1, starsEarned = 3, shotsUsed = 1, ricochets = 0, chains = 0, portals = 0, gravityFlips = 0)
        assertTrue(firstWin.isFirstClear)
        assertTrue(firstWin.coinsEarned > 0)
        assertTrue("Should unlock First Shot & First Victory & Perfect Aim achievements", firstWin.newlyUnlockedAchievements.isNotEmpty())
        assertEquals(2, fakeDao.getProfileOnce()!!.highestUnlockedLevel)

        // Replay must not duplicate first-clear coins
        val replayWin = repo.recordLevelVictory(lvl1, starsEarned = 3, shotsUsed = 1, ricochets = 0, chains = 0, portals = 0, gravityFlips = 0)
        assertFalse(replayWin.isFirstClear)
        assertEquals(0, replayWin.coinsEarned)

        // Booster consumption decrements inventory
        val beforeBoosters = fakeDao.getProfileOnce()!!.boosterExtraShot
        assertTrue(repo.consumeBooster(BoosterType.EXTRA_SHOT))
        assertEquals(beforeBoosters - 1, fakeDao.getProfileOnce()!!.boosterExtraShot)
    }
}

private class InMemoryGameDao : com.example.game.data.GameDao {
    private val profileFlow = kotlinx.coroutines.flow.MutableStateFlow<com.example.game.data.PlayerProfileEntity?>(null)
    private val levelsFlow = kotlinx.coroutines.flow.MutableStateFlow<Map<Int, com.example.game.data.LevelProgressEntity>>(emptyMap())

    override fun observeProfile() = profileFlow
    override suspend fun getProfileOnce() = profileFlow.value
    override suspend fun upsertProfile(profile: com.example.game.data.PlayerProfileEntity) {
        profileFlow.value = profile
    }
    override fun observeAllLevelProgress() = kotlinx.coroutines.flow.flowOf(levelsFlow.value.values.toList())
    override suspend fun getAllLevelProgressOnce() = levelsFlow.value.values.toList()
    override suspend fun getLevelProgress(levelId: Int) = levelsFlow.value[levelId]
    override suspend fun upsertLevelProgress(progress: com.example.game.data.LevelProgressEntity) {
        levelsFlow.value = levelsFlow.value + (progress.levelId to progress)
    }
    override suspend fun upsertLevelProgressList(list: List<com.example.game.data.LevelProgressEntity>) {
        levelsFlow.value = levelsFlow.value + list.associateBy { it.levelId }
    }
    override suspend fun clearAllLevelProgress() {
        levelsFlow.value = emptyMap()
    }
}
