package com.example.game.progression

data class AgentCharacter(
    val id: String,
    val name: String,
    val title: String,
    val suitHex: Long,
    val accentHex: Long,
    val visorHex: Long,
    val capeOrScarfHex: Long,
    val unlockLevel: Int,
    val coinCost: Int,
    val specialtyTag: String
)

data class ProjectileTrailCosmetic(
    val id: String,
    val name: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val coinCost: Int
)

data class PlayerRank(
    val index: Int,
    val name: String,
    val minXp: Int,
    val badgeHex: Long
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val coinReward: Int,
    val hidden: Boolean = false,
    val category: String = "Campaign"
)

data class PlayerStatsSnapshot(
    val highestUnlockedLevel: Int,
    val totalLevelsCompleted: Int,
    val totalStars: Int,
    val totalShotsFired: Int,
    val totalRetries: Int,
    val perfectShotCompletions: Int,
    val bossVictories: Int,
    val dailyCompletions: Int,
    val totalPlayTimeSeconds: Long,
    val totalRicochets: Int,
    val totalChainReactions: Int,
    val totalPortalsUsed: Int,
    val totalGravityFlips: Int,
    val unlockedAgentsCount: Int,
    val coins: Int,
    val xp: Int
)

object GameCatalogs {

    val agents: List<AgentCharacter> = listOf(
        AgentCharacter("agent_zero", "Agent Zero", "Tactical Specialist", 0xFF1E2D45, 0xFFFFB020, 0xFF42D9FF, 0xFFFF5151, 1, 0, "Iconic Tactical Suit"),
        AgentCharacter("shadow", "Shadow", "Night Infiltrator", 0xFF151924, 0xFF9B6DFF, 0xFF42D9FF, 0xFF6B3FD6, 10, 350, "Stealth Cloak"),
        AgentCharacter("ghost", "Ghost", "Silent Marksman", 0xFFD9E4F2, 0xFF42D9FF, 0xFF00B4D8, 0xFF8AA4C2, 25, 600, "Optic Shroud"),
        AgentCharacter("cyber_ninja", "Cyber Ninja", "Blade & Pulse Runner", 0xFF1A1F36, 0xFFFF5151, 0xFF36C98F, 0xFFFF5151, 50, 950, "Neon Scarf"),
        AgentCharacter("the_phantom", "The Phantom", "Mirage Operative", 0xFF28193D, 0xFFFFB020, 0xFF9B6DFF, 0xFF4F2D7F, 100, 1400, "Phantom Cape"),
        AgentCharacter("iron_agent", "Iron Agent", "Armored Vanguard", 0xFF475569, 0xFFFFB020, 0xFFFF5151, 0xFF64748B, 200, 1900, "Exo Plating"),
        AgentCharacter("frost_operative", "Frost Operative", "Cryo Recon", 0xFF1D4E6E, 0xFF8BE9FD, 0xFFE0FBFC, 0xFF42D9FF, 350, 2400, "Arctic Visor"),
        AgentCharacter("desert_ranger", "Desert Ranger", "Dune Sharpshooter", 0xFF6E4F33, 0xFFFFC857, 0xFF36C98F, 0xFFD9822B, 500, 2900, "Sand Cloak"),
        AgentCharacter("neon_assassin", "Neon Assassin", "Synth Striker", 0xFF1C1038, 0xFFFF4D94, 0xFF42D9FF, 0xFFFF4D94, 1000, 3800, "Holo Mantle"),
        AgentCharacter("quantum_agent", "Quantum Agent", "Phase Walker", 0xFF112A46, 0xFF36C98F, 0xFF9B6DFF, 0xFF42D9FF, 2500, 5000, "Rift Shroud"),
        AgentCharacter("legendary_commander", "Legendary Commander", "Supreme Director", 0xFF23192D, 0xFFFFD166, 0xFFFF5151, 0xFFFFB020, 5000, 7500, "Golden Mantle")
    )

    val trails: List<ProjectileTrailCosmetic> = listOf(
        ProjectileTrailCosmetic("trail_gold", "Golden Spark", 0xFFFFB020, 0xFFFFE082, 0),
        ProjectileTrailCosmetic("trail_cyan", "Hyper Cyan", 0xFF42D9FF, 0xFFE0FBFC, 250),
        ProjectileTrailCosmetic("trail_crimson", "Action Crimson", 0xFFFF5151, 0xFFFFB020, 400),
        ProjectileTrailCosmetic("trail_emerald", "Emerald Pulse", 0xFF36C98F, 0xFFA7F3D0, 550),
        ProjectileTrailCosmetic("trail_amethyst", "Quantum Violet", 0xFF9B6DFF, 0xFF42D9FF, 750),
        ProjectileTrailCosmetic("trail_solar", "Omega Solar", 0xFFFFD166, 0xFFFF5151, 1200)
    )

    val ranks: List<PlayerRank> = listOf(
        PlayerRank(1, "Rookie", 0, 0xFF94A3B8),
        PlayerRank(2, "Agent", 350, 0xFF42D9FF),
        PlayerRank(3, "Specialist", 1_100, 0xFF36C98F),
        PlayerRank(4, "Marksman", 2_600, 0xFFFFB020),
        PlayerRank(5, "Elite Agent", 5_500, 0xFFFF7A33),
        PlayerRank(6, "Master", 11_000, 0xFFFF5151),
        PlayerRank(7, "Grandmaster", 22_000, 0xFF9B6DFF),
        PlayerRank(8, "Legendary Agent", 42_000, 0xFFFFD166),
        PlayerRank(9, "Mythic Agent", 80_000, 0xFF42D9FF),
        PlayerRank(10, "Ultimate Master", 150_000, 0xFFFFB020)
    )

    fun rankForXp(xp: Int): PlayerRank =
        ranks.lastOrNull { xp >= it.minXp } ?: ranks.first()

    fun nextRankForXp(xp: Int): PlayerRank? =
        ranks.firstOrNull { xp < it.minXp }

    fun agentById(id: String): AgentCharacter =
        agents.firstOrNull { it.id == id } ?: agents.first()

    fun trailById(id: String): ProjectileTrailCosmetic =
        trails.firstOrNull { it.id == id } ?: trails.first()

    // 50 Meaningful Achievements across campaign, precision, physics, bosses, economy & hidden milestones
    val achievements: List<AchievementDef> = listOf(
        AchievementDef("first_shot", "First Shot", "Fire your very first tactical shot", 50, false, "Combat"),
        AchievementDef("first_victory", "Mission Debrief", "Complete Level 1", 60, false, "Campaign"),
        AchievementDef("perfect_aim", "Perfect Aim", "Complete a level in a single optimal shot", 75, false, "Precision"),
        AchievementDef("five_levels", "Warming Up", "Complete 5 campaign levels", 80, false, "Campaign"),
        AchievementDef("ten_levels", "Special Operative", "Complete 10 campaign levels", 120, false, "Campaign"),
        AchievementDef("twenty_five_levels", "Hard Target", "Complete 25 campaign levels", 160, false, "Campaign"),
        AchievementDef("fifty_levels", "Half Century", "Complete 50 campaign levels", 220, false, "Campaign"),
        AchievementDef("hundred_levels", "Hundred Levels", "Conquer 100 campaign levels", 350, false, "Campaign"),
        AchievementDef("two_fifty_levels", "Field Veteran", "Complete 250 campaign levels", 500, false, "Campaign"),
        AchievementDef("five_hundred_levels", "Tactical Legend", "Complete 500 campaign levels", 700, false, "Campaign"),
        AchievementDef("thousand_levels", "Thousand Levels", "Complete 1,000 campaign levels", 1200, false, "Campaign"),
        AchievementDef("two_thousand_levels", "Master Strategist", "Complete 2,000 campaign levels", 1600, false, "Campaign"),
        AchievementDef("five_thousand_levels", "Grandmaster", "Complete 5,000 campaign levels", 2500, false, "Campaign"),
        AchievementDef("ultimate_champion", "Ultimate Champion", "Conquer Level 10,000 Omega Finale", 5000, false, "Campaign"),
        AchievementDef("stars_15", "Rising Star", "Earn 15 total campaign stars", 75, false, "Stars"),
        AchievementDef("stars_50", "Star Collector", "Earn 50 total campaign stars", 120, false, "Stars"),
        AchievementDef("stars_150", "Constellation", "Earn 150 total campaign stars", 220, false, "Stars"),
        AchievementDef("stars_500", "Supernova", "Earn 500 total campaign stars", 450, false, "Stars"),
        AchievementDef("stars_1500", "Galactic Precision", "Earn 1,500 total campaign stars", 900, false, "Stars"),
        AchievementDef("stars_5000", "Star Emperor", "Earn 5,000 total campaign stars", 2000, false, "Stars"),
        AchievementDef("one_shot_5", "One Shot Specialist", "Achieve 5 perfect one-shot clears", 100, false, "Precision"),
        AchievementDef("one_shot_25", "One Shot Master", "Achieve 25 perfect one-shot clears", 250, false, "Precision"),
        AchievementDef("one_shot_100", "One Shot Legend", "Achieve 100 perfect one-shot clears", 600, false, "Precision"),
        AchievementDef("one_shot_500", "Untouchable Aim", "Achieve 500 perfect one-shot clears", 1500, false, "Precision"),
        AchievementDef("ricochet_10", "Bank Shot Rookie", "Score 10 ricochet rebounds", 70, false, "Physics"),
        AchievementDef("ricochet_100", "Pinball Tactician", "Score 100 ricochet rebounds", 200, false, "Physics"),
        AchievementDef("ricochet_500", "Geometry Wizard", "Score 500 ricochet rebounds", 500, false, "Physics"),
        AchievementDef("chain_5", "Chain Reaction", "Trigger 5 environmental chain reactions", 80, false, "Physics"),
        AchievementDef("chain_50", "Chain Reaction Master", "Trigger 50 environmental chain reactions", 240, false, "Physics"),
        AchievementDef("chain_250", "Chaos Architect", "Trigger 250 environmental chain reactions", 600, false, "Physics"),
        AchievementDef("portal_5", "Portal Initiate", "Warp projectiles through 5 portals", 90, false, "Physics"),
        AchievementDef("portal_50", "Portal Expert", "Warp projectiles through 50 portals", 280, false, "Physics"),
        AchievementDef("gravity_5", "Anti-Gravity", "Flip gravity 5 times in puzzles", 90, false, "Physics"),
        AchievementDef("gravity_50", "Gravity Genius", "Flip gravity 50 times in puzzles", 300, false, "Physics"),
        AchievementDef("boss_1", "Boss Hunter", "Defeat your first Overlord Boss", 200, false, "Boss"),
        AchievementDef("boss_5", "Giant Slayer", "Defeat 5 World Bosses", 450, false, "Boss"),
        AchievementDef("boss_20", "Overlord Bane", "Defeat 20 World Bosses", 900, false, "Boss"),
        AchievementDef("boss_50", "Titan Conqueror", "Defeat 50 World Bosses", 1800, false, "Boss"),
        AchievementDef("daily_1", "Daily Operative", "Complete a Daily Operation", 100, false, "Modes"),
        AchievementDef("daily_7", "Weekly Routine", "Complete 7 Daily Operations", 300, false, "Modes"),
        AchievementDef("daily_30", "Unstoppable Agent", "Complete 30 Daily Operations", 850, false, "Modes"),
        AchievementDef("shots_100", "Trigger Discipline", "Fire 100 shots across all missions", 90, false, "Combat"),
        AchievementDef("shots_1000", "Sharpshooter", "Fire 1,000 shots across all missions", 350, false, "Combat"),
        AchievementDef("agents_3", "Strike Team", "Unlock 3 distinct Agents", 180, false, "Collection"),
        AchievementDef("agents_6", "Task Force", "Unlock 6 distinct Agents", 420, false, "Collection"),
        AchievementDef("agents_11", "Full Roster", "Unlock all 11 Legendary Agents", 1500, false, "Collection"),
        AchievementDef("coins_2000", "Vault Stash", "Hold 2,000 coins in reserve", 150, true, "Hidden"),
        AchievementDef("retries_20", "Relentless", "Persist through 20 mission retries", 110, true, "Hidden"),
        AchievementDef("puzzle_master", "Puzzle Master", "Reach Specialist Rank or higher", 250, true, "Hidden"),
        AchievementDef("marathon_agent", "Night Shift", "Play for at least 30 minutes total", 200, true, "Hidden")
    )

    fun evaluateUnlockedIds(stats: PlayerStatsSnapshot, alreadyUnlocked: Set<String>): List<AchievementDef> {
        val newlyUnlocked = mutableListOf<AchievementDef>()
        for (ach in achievements) {
            if (ach.id in alreadyUnlocked) continue
            val met = when (ach.id) {
                "first_shot" -> stats.totalShotsFired >= 1
                "first_victory" -> stats.totalLevelsCompleted >= 1
                "perfect_aim" -> stats.perfectShotCompletions >= 1
                "five_levels" -> stats.totalLevelsCompleted >= 5
                "ten_levels" -> stats.totalLevelsCompleted >= 10
                "twenty_five_levels" -> stats.totalLevelsCompleted >= 25
                "fifty_levels" -> stats.totalLevelsCompleted >= 50
                "hundred_levels" -> stats.totalLevelsCompleted >= 100
                "two_fifty_levels" -> stats.totalLevelsCompleted >= 250
                "five_hundred_levels" -> stats.totalLevelsCompleted >= 500
                "thousand_levels" -> stats.totalLevelsCompleted >= 1_000
                "two_thousand_levels" -> stats.totalLevelsCompleted >= 2_000
                "five_thousand_levels" -> stats.totalLevelsCompleted >= 5_000
                "ultimate_champion" -> stats.highestUnlockedLevel >= 10_000 && stats.totalLevelsCompleted >= 1 && stats.bossVictories >= 1
                "stars_15" -> stats.totalStars >= 15
                "stars_50" -> stats.totalStars >= 50
                "stars_150" -> stats.totalStars >= 150
                "stars_500" -> stats.totalStars >= 500
                "stars_1500" -> stats.totalStars >= 1_500
                "stars_5000" -> stats.totalStars >= 5_000
                "one_shot_5" -> stats.perfectShotCompletions >= 5
                "one_shot_25" -> stats.perfectShotCompletions >= 25
                "one_shot_100" -> stats.perfectShotCompletions >= 100
                "one_shot_500" -> stats.perfectShotCompletions >= 500
                "ricochet_10" -> stats.totalRicochets >= 10
                "ricochet_100" -> stats.totalRicochets >= 100
                "ricochet_500" -> stats.totalRicochets >= 500
                "chain_5" -> stats.totalChainReactions >= 5
                "chain_50" -> stats.totalChainReactions >= 50
                "chain_250" -> stats.totalChainReactions >= 250
                "portal_5" -> stats.totalPortalsUsed >= 5
                "portal_50" -> stats.totalPortalsUsed >= 50
                "gravity_5" -> stats.totalGravityFlips >= 5
                "gravity_50" -> stats.totalGravityFlips >= 50
                "boss_1" -> stats.bossVictories >= 1
                "boss_5" -> stats.bossVictories >= 5
                "boss_20" -> stats.bossVictories >= 20
                "boss_50" -> stats.bossVictories >= 50
                "daily_1" -> stats.dailyCompletions >= 1
                "daily_7" -> stats.dailyCompletions >= 7
                "daily_30" -> stats.dailyCompletions >= 30
                "shots_100" -> stats.totalShotsFired >= 100
                "shots_1000" -> stats.totalShotsFired >= 1_000
                "agents_3" -> stats.unlockedAgentsCount >= 3
                "agents_6" -> stats.unlockedAgentsCount >= 6
                "agents_11" -> stats.unlockedAgentsCount >= 11
                "coins_2000" -> stats.coins >= 2_000
                "retries_20" -> stats.totalRetries >= 20
                "puzzle_master" -> rankForXp(stats.xp).index >= 3
                "marathon_agent" -> stats.totalPlayTimeSeconds >= 1800L
                else -> false
            }
            if (met) newlyUnlocked.add(ach)
        }
        return newlyUnlocked
    }
}
