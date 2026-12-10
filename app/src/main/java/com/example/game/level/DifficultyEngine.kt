package com.example.game.level

import com.example.game.model.DifficultyTier
import com.example.game.model.EnemyType
import com.example.game.model.WeaponType
import kotlin.math.roundToInt
import kotlin.math.sin

data class DifficultyProfile(
    val levelId: Int,
    val score: Float, // 1..100
    val tier: DifficultyTier,
    val bandName: String,
    val enemyCount: Int,
    val ammoMargin: Int,
    val availableWeapons: List<WeaponType>,
    val allowedEnemies: List<EnemyType>,
    val mechanicComplexity: Int // 1..5
)

object DifficultyEngine {

    fun classifyTier(levelId: Int): DifficultyTier = when {
        levelId % 100 == 0 -> DifficultyTier.BOSS_100
        levelId % 50 == 0 -> DifficultyTier.SUPER_HARD_50
        levelId % 25 == 0 -> DifficultyTier.HARD_25
        levelId % 10 == 0 -> DifficultyTier.SPECIAL_10
        else -> DifficultyTier.NORMAL
    }

    fun bandNameFor(levelId: Int): String = when {
        levelId <= 20 -> "Recruit Training"
        levelId <= 100 -> "Field Operations"
        levelId <= 300 -> "Tactical Strikes"
        levelId <= 750 -> "Precision Recon"
        levelId <= 1_500 -> "Shadow Protocol"
        levelId <= 3_000 -> "Expert Directive"
        levelId <= 5_000 -> "Master Warfare"
        levelId <= 7_500 -> "Grandmaster Ops"
        levelId <= 9_000 -> "Legendary Gauntlet"
        levelId <= 9_999 -> "Elite Mastery"
        levelId == 10_000 -> "Omega Finale"
        else -> "Endless Protocol"
    }

    fun computeProfile(levelId: Int): DifficultyProfile {
        val id = levelId.coerceAtLeast(1)
        val tier = classifyTier(id)

        // Smooth campaign difficulty base curve (1..100)
        val baseScore = when {
            id <= 20 -> 5f + (id - 1) * 0.55f
            id <= 100 -> 16f + (id - 20) * 0.16f
            id <= 300 -> 29f + (id - 100) * 0.065f
            id <= 750 -> 42f + (id - 300) * 0.031f
            id <= 1_500 -> 56f + (id - 750) * 0.016f
            id <= 3_000 -> 68f + (id - 1_500) * 0.008f
            id <= 5_000 -> 80f + (id - 3_000) * 0.0045f
            id <= 7_500 -> 89f + (id - 5_000) * 0.0024f
            id <= 9_000 -> 95f + (id - 7_500) * 0.002f
            id <= 9_999 -> 98f + (id - 9_000) * 0.0015f
            else -> 100f
        }

        // 10-level difficulty wave (gentle -> moderate -> peak at 8/9 -> milestone at 10 -> recovery at 1/2)
        val posInWave = ((id - 1) % 10) // 0..9
        val waveDelta = when (posInWave) {
            0 -> -4.5f // recovery breather
            1 -> -2.0f
            2 -> 0.5f
            3 -> 2.0f
            4 -> -1.0f
            5 -> 3.0f
            6 -> 4.5f
            7 -> 6.0f
            8 -> 3.5f
            else -> 7.5f // 10th level peak
        }

        val tierBonus = when (tier) {
            DifficultyTier.NORMAL -> 0f
            DifficultyTier.SPECIAL_10 -> 4.0f
            DifficultyTier.HARD_25 -> 7.5f
            DifficultyTier.SUPER_HARD_50 -> 11.0f
            DifficultyTier.BOSS_100 -> 14.0f
        }

        val finalScore = (baseScore + waveDelta + tierBonus).coerceIn(3f, 100f)

        val weapons = unlockedWeaponsFor(id)
        val enemies = unlockedEnemiesFor(id)

        val baseEnemyCount = when {
            id <= 5 -> 1 + (id / 3)
            id <= 20 -> 2 + (id % 2)
            id <= 100 -> 2 + ((finalScore / 28f).roundToInt()).coerceIn(0, 2)
            id <= 750 -> 3 + ((finalScore / 34f).roundToInt()).coerceIn(0, 2)
            else -> 3 + ((finalScore / 28f).roundToInt()).coerceIn(1, 3)
        }
        val enemyCount = when (tier) {
            DifficultyTier.BOSS_100 -> (baseEnemyCount + 1).coerceAtMost(5)
            DifficultyTier.SUPER_HARD_50 -> (baseEnemyCount + 1).coerceAtMost(6)
            else -> baseEnemyCount.coerceIn(1, 6)
        }

        val ammoMargin = when {
            id <= 20 -> 3
            id <= 100 -> 2
            id <= 1_500 -> if (tier == DifficultyTier.HARD_25 || tier == DifficultyTier.SUPER_HARD_50) 1 else 2
            else -> 1
        }

        val complexity = when {
            id <= 20 -> 1
            id <= 100 -> 2
            id <= 750 -> 3
            id <= 3_000 -> 4
            else -> 5
        }

        return DifficultyProfile(
            levelId = id,
            score = (finalScore * 10f).roundToInt() / 10f,
            tier = tier,
            bandName = bandNameFor(id),
            enemyCount = enemyCount,
            ammoMargin = ammoMargin,
            availableWeapons = weapons,
            allowedEnemies = enemies,
            mechanicComplexity = complexity
        )
    }

    fun unlockedWeaponsFor(levelId: Int): List<WeaponType> =
        WeaponType.entries.filter { it.unlockLevel <= levelId }.ifEmpty { listOf(WeaponType.STANDARD) }

    fun unlockedEnemiesFor(levelId: Int): List<EnemyType> = buildList {
        add(EnemyType.STANDARD)
        if (levelId >= 8) add(EnemyType.ARMORED)
        if (levelId >= 12) add(EnemyType.SHIELD)
        if (levelId >= 16) add(EnemyType.FLYING)
        if (levelId >= 28) add(EnemyType.HEAVY)
        if (levelId >= 45) add(EnemyType.ENERGY)
        if (levelId >= 75) add(EnemyType.INVISIBLE)
        if (levelId >= 120) add(EnemyType.MAGNETIC)
        if (levelId >= 180) add(EnemyType.TELEPORTING)
        if (levelId >= 260) add(EnemyType.ELITE)
    }
}
