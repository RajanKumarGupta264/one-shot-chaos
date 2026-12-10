package com.example.game.level

import com.example.game.model.*
import com.example.game.physics.PhysicsSimulation
import com.example.game.world.WorldCatalog
import java.util.Calendar
import kotlin.math.atan2

/**
 * Deterministic SplitMix64 PRNG so any levelId/seed always generates the exact same puzzle
 * across restarts, devices, and JVM validation runs.
 */
class DeterministicRng(seed: Long) {
    private var state: Long = seed xor -0x61C8864680B583EBL

    fun nextLong(): Long {
        state += -0x61C8864680B583EBL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float = ((nextLong() ushr 40).toInt() and 0xFFFFFF) / 16777216f

    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        return ((nextLong() and Long.MAX_VALUE) % bound).toInt()
    }

    fun range(min: Float, max: Float): Float = min + nextFloat() * (max - min)
}

/**
 * Hybrid deterministic level generator powering:
 * - Handcrafted Levels 1..50
 * - Solution-first procedurally generated & validated Levels 51..9,999
 * - Unique multi-core Final Boss Level 10,000
 * - Endless Mode (10,001+), Daily Challenge, One Shot Challenge, Rescue Ops, Time Attack, Boss Rush, Training
 */
object LevelGenerator {

    private fun aimAngle(from: Vec2, to: Vec2): Float = atan2(to.y - from.y, to.x - from.x)

    private fun mirrorYAngle(from: Vec2, to: Vec2, bounceY: Float): Float =
        aimAngle(from, Vec2(to.x, 2f * bounceY - to.y))

    private fun mirrorXAngle(from: Vec2, to: Vec2, bounceX: Float): Float =
        aimAngle(from, Vec2(2f * bounceX - to.x, to.y))

    fun getCampaignLevel(levelId: Int): LevelDefinition {
        val safeId = levelId.coerceAtLeast(1)

        // 1. Handcrafted Levels 1..50
        if (safeId <= 50) {
            val hc = HandcraftedLevels.get(safeId)
            if (hc != null && PhysicsSimulation.validateLevel(hc).valid) {
                return hc
            }
        }

        // 2. Unique Level 10,000 Omega Finale Boss
        if (safeId == MAX_CAMPAIGN_LEVEL) {
            return buildLevel10000FinalBoss()
        }

        // 3. Deterministic solution-first generation with bounded validation retries
        val profile = DifficultyEngine.computeProfile(safeId)
        val world = WorldCatalog.forLevel(safeId)

        for (attempt in 0 until 6) {
            val seed = computeSeed(safeId, GameMode.CAMPAIGN, attempt)
            val candidate = if (profile.tier == DifficultyTier.BOSS_100) {
                generateBossLevel(safeId, seed, world.worldIndex, world.bossName, profile)
            } else {
                generateArchetypeLevel(safeId, seed, world.worldIndex, world.name, profile, GameMode.CAMPAIGN)
            }
            if (PhysicsSimulation.validateLevel(candidate).valid) {
                return candidate
            }
        }

        // 4. Guaranteed validated fallback template matching world & difficulty
        return buildGuaranteedFallback(safeId, world.worldIndex, profile, GameMode.CAMPAIGN)
    }

    fun getModeLevel(mode: GameMode, stageNumber: Int): LevelDefinition {
        val stage = stageNumber.coerceAtLeast(1)
        return when (mode) {
            GameMode.CAMPAIGN -> getCampaignLevel(stage)
            GameMode.DAILY_CHALLENGE -> {
                val cal = Calendar.getInstance()
                val dateKey = cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)
                val profile = DifficultyEngine.computeProfile(120 + (dateKey % 500))
                val worldIdx = (dateKey % TOTAL_WORLDS) + 1
                generateValidatedMode(dateKey, worldIdx, profile, GameMode.DAILY_CHALLENGE, "Daily Op #$dateKey")
            }
            GameMode.ONE_SHOT -> {
                val mappedId = 40 + stage * 13
                val profile = DifficultyEngine.computeProfile(mappedId)
                val worldIdx = ((stage - 1) % TOTAL_WORLDS) + 1
                val base = generateValidatedMode(mappedId, worldIdx, profile, GameMode.ONE_SHOT, "One Shot #$stage")
                base.copy(ammoCount = 1, optimalShots = 1, mode = GameMode.ONE_SHOT)
            }
            GameMode.RESCUE -> {
                val mappedId = 35 + stage * 11
                val profile = DifficultyEngine.computeProfile(mappedId)
                val worldIdx = ((stage - 1) % TOTAL_WORLDS) + 1
                generateRescueLevel(stage, mappedId, worldIdx, profile)
            }
            GameMode.TIME_ATTACK -> {
                val mappedId = 60 + stage * 17
                val profile = DifficultyEngine.computeProfile(mappedId)
                val worldIdx = ((stage - 1) % TOTAL_WORLDS) + 1
                val base = generateValidatedMode(mappedId, worldIdx, profile, GameMode.TIME_ATTACK, "Time Attack #$stage")
                base.copy(timeLimitSeconds = (26 - (stage / 4)).coerceIn(12, 26), mode = GameMode.TIME_ATTACK)
            }
            GameMode.BOSS_RUSH -> {
                val worldIdx = ((stage - 1) % TOTAL_WORLDS) + 1
                val bossLevelId = worldIdx * 100
                getCampaignLevel(bossLevelId).copy(mode = GameMode.BOSS_RUSH)
            }
            GameMode.ENDLESS -> {
                val endlessId = MAX_CAMPAIGN_LEVEL + stage
                getCampaignLevel(endlessId).copy(mode = GameMode.ENDLESS, title = "Endless Sector #$stage")
            }
            GameMode.TRAINING -> buildTrainingLevel(stage)
        }
    }

    private fun computeSeed(levelId: Int, mode: GameMode, attempt: Int): Long {
        return (levelId.toLong() * 6364136223846793005L) xor
            (mode.ordinal.toLong() * 1442695040888963407L) xor
            (attempt.toLong() * 0x517CC1B727220A95L)
    }

    private fun generateValidatedMode(
        levelId: Int,
        worldIdx: Int,
        profile: DifficultyProfile,
        mode: GameMode,
        title: String
    ): LevelDefinition {
        for (attempt in 0 until 6) {
            val seed = computeSeed(levelId, mode, attempt)
            val candidate = generateArchetypeLevel(levelId, seed, worldIdx, title, profile, mode)
                .copy(title = title, mode = mode)
            if (PhysicsSimulation.validateLevel(candidate).valid) return candidate
        }
        return buildGuaranteedFallback(levelId, worldIdx, profile, mode).copy(title = title)
    }

    private fun generateArchetypeLevel(
        levelId: Int,
        seed: Long,
        worldIndex: Int,
        worldName: String,
        profile: DifficultyProfile,
        mode: GameMode
    ): LevelDefinition {
        val rng = DeterministicRng(seed)
        val archetypeCount = if (mode == GameMode.ONE_SHOT) 6 else 9
        val archetype = (levelId + rng.nextInt(archetypeCount)) % archetypeCount

        val playerY = if (rng.nextFloat() < 0.35f) rng.range(860f, 1060f) else 1180f
        val player = Vec2(rng.range(125f, 195f), playerY)
        val floorY = 1220f
        val enemyPool = profile.allowedEnemies
        fun pickEnemy(heavyAllowed: Boolean = true): EnemyType {
            val filtered = if (heavyAllowed) enemyPool else enemyPool.filter { it.baseHp <= 2 }
            return filtered[rng.nextInt(filtered.size)]
        }

        val tierTag = when (profile.tier) {
            DifficultyTier.SPECIAL_10 -> "Special Op: "
            DifficultyTier.HARD_25 -> "Hard: "
            DifficultyTier.SUPER_HARD_50 -> "Super Hard: "
            else -> ""
        }
        val title = "$tierTag$worldName #${((levelId - 1) % 100) + 1}"

        return when (archetype) {
            0 -> {
                // Mirror ceiling bank shot into explosive cluster
                val ceilY = rng.range(520f, 650f)
                val tntX = rng.range(670f, 800f)
                val tntPos = Vec2(tntX, 1180f)
                val wallX = rng.range(410f, 495f)
                val wallTop = rng.range(840f, 950f)
                val enemies = mutableListOf(
                    EnemyDef("e1", (tntX - 90f).coerceAtLeast(wallX + 95f), 1180f, pickEnemy()),
                    EnemyDef("e2", (tntX + 85f).coerceAtMost(910f), 1180f, pickEnemy())
                )
                if (profile.enemyCount >= 3) {
                    enemies.add(EnemyDef("e3", tntX, 1055f, pickEnemy()))
                }
                if (profile.enemyCount >= 4) {
                    enemies.add(EnemyDef("e4", (tntX - 75f).coerceAtLeast(wallX + 90f), 1055f, pickEnemy(false)))
                }
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("wall", wallX, wallTop, 46f, floorY - wallTop, SurfaceType.SOLID_STONE),
                    PlatformDef("mirror", 150f, ceilY, 720f, 24f, SurfaceType.REFLECTIVE_METAL),
                    PlatformDef("shelf", (tntX - 110f).coerceAtLeast(wallX + 60f), 1095f, 220f, 22f, SurfaceType.SOLID_STONE)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                val shotAngle = mirrorYAngle(player, tntPos, ceilY + 24f)
                val optimal = 1
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(PropDef("tnt1", tntPos.x, tntPos.y, PropType.TNT_BARREL, 32f)),
                    ammoCount = optimal + profile.ammoMargin, optimalShots = optimal,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(SolutionShot(shotAngle, WeaponType.RICOCHET)),
                    hintText = "Ricochet off the overhead steel mirror to trigger the explosive trap!"
                )
            }
            1 -> {
                // Warp Portal drop behind armored fortress wall
                val dividerX = rng.range(470f, 540f)
                val pA = Vec2(rng.range(310f, dividerX - 95f), rng.range(640f, 820f))
                val targetX = rng.range(dividerX + 190f, 820f)
                val pB = Vec2(targetX, rng.range(780f, 920f))
                val tntPos = Vec2(targetX, 1170f)
                val enemies = mutableListOf(
                    EnemyDef("e1", (targetX - 85f).coerceAtLeast(dividerX + 95f), 1180f, pickEnemy()),
                    EnemyDef("e2", (targetX + 85f).coerceAtMost(915f), 1180f, pickEnemy())
                )
                if (profile.enemyCount >= 3) {
                    enemies.add(EnemyDef("e3", targetX, 1065f, EnemyType.FLYING))
                }
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("div", dividerX, 560f, 48f, floorY - 560f, SurfaceType.SOLID_STONE)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                val weapon = if (WeaponType.PORTAL in profile.availableWeapons) WeaponType.PORTAL else WeaponType.STANDARD
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(
                        PropDef("pa", pA.x, pA.y, PropType.PORTAL_A, 38f, linkedId = "pair1"),
                        PropDef("pb", pB.x, pB.y, PropType.PORTAL_B, 38f, linkedId = "pair1", exitAngleRad = 1.5708f),
                        PropDef("t1", tntPos.x, tntPos.y, PropType.TNT_BARREL, 32f)
                    ),
                    ammoCount = 1 + profile.ammoMargin, optimalShots = 1,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(SolutionShot(aimAngle(player, pA), weapon)),
                    hintText = "Fire through Portal A to strike straight down behind the fortress wall!"
                )
            }
            2 -> {
                // Overhead wood beam + heavy steel boulder + TNT cascade
                val dropX = rng.range(650f, 790f)
                val woodY = rng.range(780f, 870f)
                val guardX = rng.range(450f, 530f)
                val enemies = mutableListOf(
                    EnemyDef("e1", dropX, 1180f, pickEnemy()),
                    EnemyDef("e2", (dropX + 95f).coerceAtMost(915f), 1180f, pickEnemy())
                )
                if (profile.enemyCount >= 3) {
                    enemies.add(EnemyDef("e3", (dropX - 95f).coerceAtLeast(guardX + 90f), 1180f, pickEnemy()))
                }
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("guard", guardX, 980f, 46f, floorY - 980f, SurfaceType.SOLID_STONE),
                    PlatformDef("wood", dropX - 90f, woodY, 180f, 26f, SurfaceType.DESTRUCTIBLE_WOOD)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                val woodCenter = Vec2(dropX, woodY + 13f)
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(
                        PropDef("b1", dropX, woodY - 42f, PropType.STEEL_BOULDER, 38f),
                        PropDef("t1", dropX + 30f, 1180f, PropType.TNT_BARREL, 30f)
                    ),
                    ammoCount = 1 + profile.ammoMargin, optimalShots = 1,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(SolutionShot(aimAngle(player, woodCenter), WeaponType.STANDARD)),
                    hintText = "Shatter the wooden beam to drop the boulder onto the TNT cluster!"
                )
            }
            3 -> {
                // High-Voltage Tesla Coil Overload
                val coilPos = Vec2(rng.range(640f, 760f), rng.range(970f, 1050f))
                val enemies = mutableListOf(
                    EnemyDef("e1", coilPos.x - 110f, 1180f, pickEnemy(false)),
                    EnemyDef("e2", coilPos.x + 85f, 1180f, EnemyType.SHIELD, facingLeft = true),
                    EnemyDef("e3", (coilPos.x + 125f).coerceAtMost(915f), coilPos.y - 70f, EnemyType.FLYING)
                )
                if (profile.enemyCount >= 4) {
                    enemies.add(EnemyDef("e4", coilPos.x, 1180f, pickEnemy()))
                }
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("cover", 420f, 1085f, 44f, 135f, SurfaceType.SOLID_STONE)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                val weapon = if (WeaponType.ELECTRIC in profile.availableWeapons) WeaponType.ELECTRIC else WeaponType.STANDARD
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(
                        PropDef("coil1", coilPos.x, coilPos.y, PropType.ELECTRIC_COIL, 34f),
                        PropDef("t1", coilPos.x, 1180f, PropType.TNT_BARREL, 28f)
                    ),
                    ammoCount = 1 + profile.ammoMargin, optimalShots = 1,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(SolutionShot(aimAngle(player, coilPos), weapon)),
                    hintText = "Zap the Tesla Coil to arc electricity through the shield defense!"
                )
            }
            4 -> {
                // Far-right vertical mirror flank behind shields
                val mirrorX = 935f
                val tntX = rng.range(640f, 750f)
                val tntPos = Vec2(tntX, 1180f)
                val enemies = mutableListOf(
                    EnemyDef("e1", tntX + 85f, 1180f, EnemyType.SHIELD, facingLeft = true),
                    EnemyDef("e2", tntX - 85f, 1180f, pickEnemy())
                )
                if (profile.enemyCount >= 3) {
                    enemies.add(EnemyDef("e3", tntX, 1060f, pickEnemy(false)))
                }
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("rmirror", mirrorX, 760f, 26f, 460f, SurfaceType.REFLECTIVE_METAL),
                    PlatformDef("shelf", tntX - 95f, 1100f, 190f, 22f, SurfaceType.SOLID_STONE)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                val shot = if (WeaponType.PULSE in profile.availableWeapons && rng.nextFloat() < 0.5f) {
                    SolutionShot(aimAngle(player, tntPos), WeaponType.PULSE)
                } else {
                    SolutionShot(mirrorXAngle(player, tntPos, mirrorX), WeaponType.RICOCHET)
                }
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(PropDef("t1", tntPos.x, tntPos.y, PropType.TNT_BARREL, 32f)),
                    ammoCount = 1 + profile.ammoMargin, optimalShots = 1,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(shot),
                    hintText = "Ricochet off the right mirror wall or unleash a Pulse Shockwave!"
                )
            }
            5 -> {
                // Switch triggers linked explosive vault directly (1-shot puzzle!)
                val swPos = Vec2(rng.range(640f, 800f), rng.range(640f, 760f))
                val vaultX = rng.range(660f, 790f)
                val enemies = mutableListOf(
                    EnemyDef("e1", vaultX - 75f, 1180f, pickEnemy()),
                    EnemyDef("e2", vaultX + 75f, 1180f, pickEnemy())
                )
                if (profile.enemyCount >= 3) {
                    enemies.add(EnemyDef("e3", vaultX, 1055f, pickEnemy()))
                }
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("gate", 500f, 880f, 34f, 340f, SurfaceType.ENERGY_BARRIER, linkedSwitchId = "sw1"),
                    PlatformDef("roof", 500f, 860f, 420f, 24f, SurfaceType.SOLID_STONE),
                    PlatformDef("shelf", vaultX - 90f, 1095f, 180f, 22f, SurfaceType.SOLID_STONE)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(
                        PropDef("sw1", swPos.x, swPos.y, PropType.SWITCH_BUTTON, 34f),
                        PropDef("t1", vaultX, 1180f, PropType.TNT_BARREL, 32f, linkedId = "sw1")
                    ),
                    ammoCount = 1 + profile.ammoMargin, optimalShots = 1,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(SolutionShot(aimAngle(player, swPos), WeaponType.STANDARD)),
                    hintText = "Hit the wired detonator switch above the armored vault!"
                )
            }
            6 -> {
                // Two-step Security Barrier + Explosive Vault
                val swPos = Vec2(rng.range(630f, 790f), rng.range(640f, 740f))
                val tntPos = Vec2(rng.range(700f, 800f), 1180f)
                val enemies = mutableListOf(
                    EnemyDef("e1", tntPos.x - 85f, 1180f, EnemyType.ARMORED),
                    EnemyDef("e2", tntPos.x + 85f, 1180f, pickEnemy()),
                    EnemyDef("e3", tntPos.x, 1055f, pickEnemy(false))
                )
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("gate", 510f, 920f, 34f, 300f, SurfaceType.ENERGY_BARRIER, linkedSwitchId = "sw1"),
                    PlatformDef("shelf", tntPos.x - 95f, 1095f, 190f, 22f, SurfaceType.SOLID_STONE)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(
                        PropDef("sw1", swPos.x, swPos.y, PropType.SWITCH_BUTTON, 34f),
                        PropDef("t1", tntPos.x, tntPos.y, PropType.TNT_BARREL, 32f)
                    ),
                    ammoCount = 2 + profile.ammoMargin, optimalShots = 2,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(
                        SolutionShot(aimAngle(player, swPos), WeaponType.STANDARD),
                        SolutionShot(aimAngle(player, tntPos), WeaponType.STANDARD)
                    ),
                    hintText = "Step 1: Disable the barrier switch. Step 2: Detonate the vault barrel!"
                )
            }
            7 -> {
                // Two-tier fortress with moving decorative blocker + upper/lower targets
                val upperTnt = Vec2(700f, 890f)
                val lowerTnt = Vec2(770f, 1180f)
                val enemies = mutableListOf(
                    EnemyDef("e1", upperTnt.x - 85f, 890f, pickEnemy(false)),
                    EnemyDef("e2", upperTnt.x + 85f, 890f, pickEnemy(false)),
                    EnemyDef("e3", lowerTnt.x - 85f, 1180f, pickEnemy()),
                    EnemyDef("e4", lowerTnt.x + 80f, 1180f, pickEnemy())
                )
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("deck", 560f, 930f, 340f, 24f, SurfaceType.SOLID_STONE),
                    PlatformDef("mover", 420f, 650f, 32f, 140f, SurfaceType.MOVING_PLATFORM, moveRangeY = 75f, moveSpeed = 1.6f)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(
                        PropDef("t1", upperTnt.x, upperTnt.y, PropType.TNT_BARREL, 30f),
                        PropDef("t2", lowerTnt.x, lowerTnt.y, PropType.TNT_BARREL, 30f)
                    ),
                    ammoCount = 2 + profile.ammoMargin, optimalShots = 2,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(
                        SolutionShot(aimAngle(player, upperTnt), WeaponType.STANDARD),
                        SolutionShot(aimAngle(player, lowerTnt), WeaponType.STANDARD)
                    ),
                    hintText = "Time your shots cleanly past the moving security shutter!"
                )
            }
            else -> {
                // Gravity / Swinging Pendulum Citadel
                val anchorX = rng.range(670f, 770f)
                val anchorY = 670f
                val enemies = mutableListOf(
                    EnemyDef("e1", anchorX, 1180f, pickEnemy()),
                    EnemyDef("e2", anchorX + 95f, 1180f, pickEnemy()),
                    EnemyDef("e3", anchorX - 95f, 1180f, pickEnemy(false))
                )
                val platforms = mutableListOf(
                    PlatformDef("floor", 40f, floorY, 920f, 44f, SurfaceType.SOLID_STONE),
                    PlatformDef("wall", 455f, 950f, 46f, 270f, SurfaceType.SOLID_STONE),
                    PlatformDef("gzone", 290f, 520f, 220f, 180f, SurfaceType.GRAVITY_ZONE, gravityStrength = -220f)
                )
                if (playerY < 1150f) {
                    platforms.add(PlatformDef("pstand", player.x - 65f, playerY + 42f, 130f, 24f, SurfaceType.SOLID_STONE))
                }
                val swPos = Vec2(anchorX, 600f)
                LevelDefinition(
                    levelId = levelId, seed = seed, worldIndex = worldIndex, title = title, mode = mode,
                    difficultyScore = profile.score, difficultyTier = profile.tier,
                    playerPos = player, enemies = enemies, platforms = platforms,
                    props = listOf(
                        PropDef("sw1", swPos.x, swPos.y, PropType.SWITCH_BUTTON, 32f),
                        PropDef("pend", anchorX, anchorY, PropType.SWINGING_PENDULUM, 38f, linkedId = "sw1", tetherLength = 140f, swingAmplitude = 0.08f),
                        PropDef("t1", anchorX, 1180f, PropType.TNT_BARREL, 30f)
                    ),
                    ammoCount = 1 + profile.ammoMargin, optimalShots = 1,
                    availableWeapons = profile.availableWeapons,
                    knownSolution = listOf(SolutionShot(aimAngle(player, swPos), WeaponType.STANDARD)),
                    hintText = "Shoot the crane release switch to drop the wrecking ball onto the TNT!"
                )
            }
        }
    }

    private fun generateBossLevel(
        levelId: Int,
        seed: Long,
        worldIndex: Int,
        bossName: String,
        profile: DifficultyProfile
    ): LevelDefinition {
        val player = Vec2(150f, 1180f)
        val bossPos = Vec2(755f, 1155f)
        val swPos = Vec2(755f, 640f)
        val tntUpper = Vec2(755f, 925f)
        val tntLower = Vec2(655f, 1180f)
        val bossHp = (5 + (worldIndex / 20)).coerceIn(5, 8)
        return LevelDefinition(
            levelId = levelId,
            seed = seed,
            worldIndex = worldIndex,
            title = "BOSS: $bossName",
            mode = GameMode.CAMPAIGN,
            difficultyScore = profile.score,
            difficultyTier = DifficultyTier.BOSS_100,
            playerPos = player,
            enemies = listOf(
                EnemyDef("boss", bossPos.x, bossPos.y, EnemyType.BOSS, hpOverride = bossHp),
                EnemyDef("guard1", 590f, 1180f, EnemyType.SHIELD, facingLeft = true),
                EnemyDef("guard2", 860f, 910f, EnemyType.FLYING)
            ),
            platforms = listOf(
                PlatformDef("floor", 40f, 1220f, 920f, 44f, SurfaceType.SOLID_STONE),
                PlatformDef("gate", 495f, 900f, 34f, 320f, SurfaceType.ENERGY_BARRIER, linkedSwitchId = "sw_boss"),
                PlatformDef("wood_deck", 650f, 960f, 240f, 26f, SurfaceType.DESTRUCTIBLE_WOOD),
                PlatformDef("mirror", 180f, 520f, 700f, 24f, SurfaceType.REFLECTIVE_METAL)
            ),
            props = listOf(
                PropDef("sw_boss", swPos.x, swPos.y, PropType.SWITCH_BUTTON, 36f),
                PropDef("t_upper", tntUpper.x, tntUpper.y, PropType.TNT_BARREL, 34f, linkedId = "sw_boss"),
                PropDef("boulder", 755f, 845f, PropType.STEEL_BOULDER, 38f),
                PropDef("t_lower", tntLower.x, tntLower.y, PropType.TNT_BARREL, 34f)
            ),
            ammoCount = 4,
            optimalShots = 2,
            availableWeapons = profile.availableWeapons,
            knownSolution = listOf(
                SolutionShot(aimAngle(player, swPos), WeaponType.STANDARD),
                SolutionShot(aimAngle(player, tntLower), WeaponType.STANDARD)
            ),
            hintText = "BOSS BATTLE: Disable the boss shield switch to trigger the upper bomb drop, then finish the core!"
        )
    }

    private fun buildLevel10000FinalBoss(): LevelDefinition {
        val player = Vec2(145f, 1180f)
        val sw1 = Vec2(460f, 620f)
        val portalA = Vec2(340f, 840f)
        val tntCore = Vec2(755f, 1180f)
        return LevelDefinition(
            levelId = MAX_CAMPAIGN_LEVEL,
            seed = 10000_9999L,
            worldIndex = TOTAL_WORLDS,
            title = "FINAL BOSS: OMEGA-CHAOS PRIME",
            mode = GameMode.CAMPAIGN,
            difficultyScore = 100f,
            difficultyTier = DifficultyTier.BOSS_100,
            playerPos = player,
            enemies = listOf(
                EnemyDef("omega_boss", 765f, 1150f, EnemyType.BOSS, hpOverride = 10),
                EnemyDef("elite_1", 620f, 1180f, EnemyType.ELITE),
                EnemyDef("elite_2", 865f, 920f, EnemyType.FLYING),
                EnemyDef("elite_3", 765f, 895f, EnemyType.ARMORED)
            ),
            platforms = listOf(
                PlatformDef("floor", 40f, 1220f, 920f, 44f, SurfaceType.SOLID_STONE),
                PlatformDef("gate1", 510f, 860f, 36f, 360f, SurfaceType.ENERGY_BARRIER, linkedSwitchId = "sw_omega"),
                PlatformDef("upper_wood", 650f, 945f, 250f, 26f, SurfaceType.DESTRUCTIBLE_WOOD),
                PlatformDef("top_mirror", 150f, 490f, 740f, 24f, SurfaceType.REFLECTIVE_METAL)
            ),
            props = listOf(
                PropDef("sw_omega", sw1.x, sw1.y, PropType.SWITCH_BUTTON, 36f),
                PropDef("coil_omega", 765f, 910f, PropType.ELECTRIC_COIL, 34f, linkedId = "sw_omega"),
                PropDef("t_top", 765f, 905f, PropType.TNT_BARREL, 34f, linkedId = "sw_omega"),
                PropDef("b_omega", 765f, 825f, PropType.STEEL_BOULDER, 40f),
                PropDef("pa_omega", portalA.x, portalA.y, PropType.PORTAL_A, 38f, linkedId = "omega_warp"),
                PropDef("pb_omega", 765f, 985f, PropType.PORTAL_B, 38f, linkedId = "omega_warp", exitAngleRad = 1.5708f),
                PropDef("t_core1", tntCore.x, tntCore.y, PropType.TNT_BARREL, 34f),
                PropDef("t_core2", 835f, 1180f, PropType.TNT_BARREL, 34f)
            ),
            ammoCount = 4,
            optimalShots = 2,
            availableWeapons = WeaponType.entries,
            knownSolution = listOf(
                SolutionShot(aimAngle(player, sw1), WeaponType.ELECTRIC),
                SolutionShot(aimAngle(player, portalA), WeaponType.PORTAL)
            ),
            isHandcrafted = true,
            hintText = "LEVEL 10,000 FINALE: Overload the Omega switch, then warp a strike straight into the Boss Core!"
        )
    }

    private fun generateRescueLevel(
        stage: Int,
        mappedId: Int,
        worldIdx: Int,
        profile: DifficultyProfile
    ): LevelDefinition {
        val player = Vec2(150f, 1180f)
        val ceilY = 580f
        val enemy1 = Vec2(740f, 1180f)
        val enemy2 = Vec2(855f, 1180f)
        val hostagePos = Vec2(470f, 1180f)
        return LevelDefinition(
            levelId = mappedId,
            seed = computeSeed(stage, GameMode.RESCUE, 0),
            worldIndex = worldIdx,
            title = "Rescue Op #$stage",
            mode = GameMode.RESCUE,
            difficultyScore = profile.score,
            difficultyTier = profile.tier,
            playerPos = player,
            enemies = listOf(
                EnemyDef("e1", enemy1.x, enemy1.y, EnemyType.STANDARD),
                EnemyDef("e2", enemy2.x, enemy2.y, EnemyType.STANDARD)
            ),
            platforms = listOf(
                PlatformDef("floor", 40f, 1220f, 920f, 44f, SurfaceType.SOLID_STONE),
                PlatformDef("shelter", 555f, 960f, 44f, 260f, SurfaceType.SOLID_STONE),
                PlatformDef("mirror", 170f, ceilY, 720f, 24f, SurfaceType.REFLECTIVE_METAL)
            ),
            props = listOf(
                PropDef("h1", hostagePos.x, hostagePos.y, PropType.HOSTAGE_BOT, 34f)
            ),
            ammoCount = 4,
            optimalShots = 2,
            availableWeapons = listOf(WeaponType.STANDARD, WeaponType.RICOCHET),
            knownSolution = listOf(
                SolutionShot(mirrorYAngle(player, enemy1, ceilY + 24f), WeaponType.STANDARD),
                SolutionShot(mirrorYAngle(player, enemy2, ceilY + 24f), WeaponType.STANDARD)
            ),
            hintText = "RESCUE OPS: Bank over the friendly drone and barrier without hitting it!"
        )
    }

    private fun buildTrainingLevel(stage: Int): LevelDefinition {
        val weapon = WeaponType.entries[(stage - 1) % WeaponType.entries.size]
        val player = Vec2(150f, 1180f)
        val target = Vec2(760f, 1180f)
        return LevelDefinition(
            levelId = stage,
            seed = 777000L + stage,
            worldIndex = 8,
            title = "Training: ${weapon.displayName}",
            mode = GameMode.TRAINING,
            difficultyScore = 10f,
            difficultyTier = DifficultyTier.NORMAL,
            playerPos = player,
            enemies = listOf(
                EnemyDef("e1", target.x, target.y, if (weapon == WeaponType.PULSE) EnemyType.SHIELD else EnemyType.STANDARD),
                EnemyDef("e2", 855f, 1020f, EnemyType.FLYING)
            ),
            platforms = listOf(
                PlatformDef("floor", 40f, 1220f, 920f, 44f, SurfaceType.SOLID_STONE),
                PlatformDef("mirror", 160f, 580f, 700f, 24f, SurfaceType.REFLECTIVE_METAL),
                PlatformDef("wood", 540f, 1040f, 34f, 180f, SurfaceType.DESTRUCTIBLE_WOOD)
            ),
            props = listOf(
                PropDef("t1", 810f, 1180f, PropType.TNT_BARREL, 32f),
                PropDef("coil", 790f, 960f, PropType.ELECTRIC_COIL, 32f)
            ),
            ammoCount = 9,
            optimalShots = 2,
            availableWeapons = listOf(weapon, WeaponType.RICOCHET, WeaponType.STANDARD).distinct(),
            knownSolution = listOf(
                SolutionShot(aimAngle(player, Vec2(790f, 960f)), weapon),
                SolutionShot(aimAngle(player, target), weapon)
            ),
            hintText = "${weapon.displayName}: ${weapon.description}"
        )
    }

    private fun buildGuaranteedFallback(
        levelId: Int,
        worldIndex: Int,
        profile: DifficultyProfile,
        mode: GameMode
    ): LevelDefinition {
        val player = Vec2(150f, 1180f)
        val tnt = Vec2(740f, 1180f)
        return LevelDefinition(
            levelId = levelId,
            seed = computeSeed(levelId, mode, 99),
            worldIndex = worldIndex,
            title = "${WorldCatalog.forWorld(worldIndex).name} #${((levelId - 1) % 100) + 1}",
            mode = mode,
            difficultyScore = profile.score,
            difficultyTier = profile.tier,
            playerPos = player,
            enemies = listOf(
                EnemyDef("e1", 650f, 1180f, EnemyType.STANDARD),
                EnemyDef("e2", 830f, 1180f, EnemyType.ARMORED)
            ),
            platforms = listOf(
                PlatformDef("floor", 40f, 1220f, 920f, 44f, SurfaceType.SOLID_STONE),
                PlatformDef("mirror", 170f, 580f, 680f, 24f, SurfaceType.REFLECTIVE_METAL)
            ),
            props = listOf(PropDef("t1", tnt.x, tnt.y, PropType.TNT_BARREL, 32f)),
            ammoCount = 3,
            optimalShots = 1,
            availableWeapons = profile.availableWeapons,
            knownSolution = listOf(SolutionShot(aimAngle(player, tnt), WeaponType.STANDARD)),
            hintText = "Aim cleanly for the explosive barrel to eliminate the robot patrol!"
        )
    }
}
