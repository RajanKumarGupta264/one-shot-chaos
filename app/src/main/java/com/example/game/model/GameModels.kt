package com.example.game.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

const val ARENA_WIDTH = 1000f
const val ARENA_HEIGHT = 1600f
const val PROJECTILE_BASE_SPEED = 1480f
const val MAX_CAMPAIGN_LEVEL = 10_000
const val TOTAL_WORLDS = 100
const val LEVELS_PER_WORLD = 100

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)
    operator fun div(scalar: Float) = Vec2(x / scalar, y / scalar)

    fun dot(other: Vec2): Float = x * other.x + y * other.y
    fun length(): Float = hypot(x, y)
    fun distanceTo(other: Vec2): Float = hypot(x - other.x, y - other.y)
    fun angle(): Float = atan2(y, x)

    fun normalized(): Vec2 {
        val len = length()
        return if (len > 1e-5f) Vec2(x / len, y / len) else Vec2(1f, 0f)
    }

    fun reflect(normal: Vec2): Vec2 {
        val d = 2f * dot(normal)
        return Vec2(x - d * normal.x, y - d * normal.y)
    }

    companion object {
        val ZERO = Vec2(0f, 0f)
        fun fromAngle(radians: Float, magnitude: Float = 1f) =
            Vec2(cos(radians) * magnitude, sin(radians) * magnitude)
    }
}

enum class WeaponType(
    val displayName: String,
    val shortName: String,
    val description: String,
    val maxBounces: Int,
    val speedMultiplier: Float,
    val unlockLevel: Int
) {
    STANDARD(
        displayName = "Standard Blaster",
        shortName = "STD",
        description = "Precision kinetic bolt. Reflects cleanly off metallic mirrors.",
        maxBounces = 2,
        speedMultiplier = 1.0f,
        unlockLevel = 1
    ),
    RICOCHET(
        displayName = "Ricochet Blaster",
        shortName = "RICO",
        description = "High-energy disc that rebounds up to 6 times off walls & steel.",
        maxBounces = 6,
        speedMultiplier = 1.05f,
        unlockLevel = 4
    ),
    PULSE(
        displayName = "Pulse Blaster",
        shortName = "PULSE",
        description = "Detonates on contact with a shockwave that blasts shields & crates.",
        maxBounces = 1,
        speedMultiplier = 0.92f,
        unlockLevel = 12
    ),
    ENERGY(
        displayName = "Energy Blaster",
        shortName = "NRG",
        description = "Plasma lance that activates switches and slices wooden crates.",
        maxBounces = 3,
        speedMultiplier = 1.12f,
        unlockLevel = 22
    ),
    ELECTRIC(
        displayName = "Electric Blaster",
        shortName = "VOLT",
        description = "Chains high-voltage arcs to nearby coils and clustered robots.",
        maxBounces = 2,
        speedMultiplier = 1.08f,
        unlockLevel = 38
    ),
    FREEZE(
        displayName = "Freeze Blaster",
        shortName = "CRYO",
        description = "Locks moving platforms, pendulums, and patrolling robots in ice.",
        maxBounces = 2,
        speedMultiplier = 1.0f,
        unlockLevel = 65
    ),
    GRAVITY(
        displayName = "Gravity Blaster",
        shortName = "GRAV",
        description = "Inverts gravity on crates & boulders and launches heavy objects.",
        maxBounces = 2,
        speedMultiplier = 0.96f,
        unlockLevel = 105
    ),
    PORTAL(
        displayName = "Portal Blaster",
        shortName = "WARP",
        description = "Phase-tuned bolt that boosts speed through teleportation portals.",
        maxBounces = 4,
        speedMultiplier = 1.10f,
        unlockLevel = 160
    )
}

enum class EnemyType(
    val displayName: String,
    val baseHp: Int,
    val radius: Float,
    val scoreValue: Int
) {
    STANDARD("Scout Bot", 1, 34f, 100),
    ARMORED("Armored Bot", 2, 38f, 180),
    SHIELD("Aegis Bot", 1, 36f, 200),
    FLYING("Aero Drone", 1, 32f, 170),
    HEAVY("Goliath Bot", 3, 46f, 260),
    INVISIBLE("Stealth Bot", 1, 34f, 220),
    TELEPORTING("Blink Bot", 1, 34f, 240),
    MAGNETIC("Magno Bot", 1, 36f, 230),
    ENERGY("Volt Core Bot", 1, 36f, 250),
    ELITE("Vanguard Elite", 2, 38f, 320),
    BOSS("Overlord Boss", 5, 62f, 1000)
}

enum class SurfaceType {
    SOLID_STONE,
    REFLECTIVE_METAL,
    DESTRUCTIBLE_WOOD,
    MOVING_PLATFORM,
    ENERGY_BARRIER,
    SPRING_PAD,
    CONVEYOR_BELT,
    GRAVITY_ZONE,
    MAGNET_FIELD
}

enum class PropType {
    TNT_BARREL,
    CRATE,
    STEEL_BOULDER,
    SWITCH_BUTTON,
    ELECTRIC_COIL,
    PORTAL_A,
    PORTAL_B,
    HOSTAGE_BOT,
    SWINGING_PENDULUM
}

enum class GameMode(
    val displayName: String,
    val subtitle: String
) {
    CAMPAIGN("Campaign", "10,000 handcrafted & validated levels across 100 worlds"),
    ONE_SHOT("One Shot Challenge", "Single bullet. Total precision. Zero margin for error"),
    RESCUE("Rescue Ops", "Eliminate rogue bots without harming friendly drones"),
    TIME_ATTACK("Time Attack", "Beat tactical puzzles before the security timer hits zero"),
    BOSS_RUSH("Boss Battles", "Confront multi-core Overlord Bosses from every world"),
    DAILY_CHALLENGE("Daily Operation", "A fresh deterministic tactical puzzle every calendar day"),
    ENDLESS("Endless Chaos", "Infinite validated puzzles beyond Level 10,000"),
    TRAINING("Tactical Range", "Master all 8 blasters and environmental physics mechanics")
}

enum class DifficultyTier(val label: String) {
    NORMAL("Standard"),
    SPECIAL_10("Special Op"),
    HARD_25("Hard"),
    SUPER_HARD_50("Super Hard"),
    BOSS_100("Boss Battle")
}

enum class BoosterType(
    val displayName: String,
    val description: String,
    val coinCost: Int
) {
    EXTRA_SHOT("Extra Shot", "+1 bonus round for the current level", 60),
    TRAJECTORY_HINT("Laser Sight", "Extended full-path reflection trajectory", 45),
    SHOT_REWIND("Shot Rewind", "Undo your last shot and restore battlefield", 75),
    TIME_FREEZE("Chrono Freeze", "Freeze all moving platforms & patrolling bots", 80),
    PRECISION_GUIDE("Precision Guide", "Highlight optimal weak spots & chain targets", 50),
    SOLUTION_HINT("Tactical Hint", "Display the verified golden aim line", 100)
}

data class PlatformDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val surface: SurfaceType,
    val moveRangeX: Float = 0f,
    val moveRangeY: Float = 0f,
    val moveSpeed: Float = 0f,
    val movePhase: Float = 0f,
    val linkedSwitchId: String? = null,
    val gravityStrength: Float = -680f,
    val conveyorSpeed: Float = 95f
)

data class EnemyDef(
    val id: String,
    val x: Float,
    val y: Float,
    val type: EnemyType,
    val hpOverride: Int? = null,
    val facingLeft: Boolean = true,
    val patrolRangeX: Float = 0f,
    val patrolRangeY: Float = 0f,
    val patrolSpeed: Float = 0f,
    val teleportAltPos: Vec2? = null
)

data class PropDef(
    val id: String,
    val x: Float,
    val y: Float,
    val type: PropType,
    val radius: Float = 30f,
    val linkedId: String? = null,
    val exitAngleRad: Float = 0f,
    val tetherLength: Float = 150f,
    val swingAmplitude: Float = 0.65f
)

data class SolutionShot(
    val aimAngleRad: Float,
    val weapon: WeaponType = WeaponType.STANDARD,
    val delayBeforeShotSec: Float = 0f
)

data class LevelDefinition(
    val levelId: Int,
    val seed: Long,
    val worldIndex: Int,
    val title: String,
    val mode: GameMode = GameMode.CAMPAIGN,
    val difficultyScore: Float,
    val difficultyTier: DifficultyTier,
    val playerPos: Vec2,
    val enemies: List<EnemyDef>,
    val platforms: List<PlatformDef>,
    val props: List<PropDef>,
    val ammoCount: Int,
    val optimalShots: Int,
    val availableWeapons: List<WeaponType>,
    val timeLimitSeconds: Int = 0,
    val knownSolution: List<SolutionShot>,
    val isHandcrafted: Boolean = false,
    val hintText: String = "Drag to aim, release to fire!"
)

enum class EnemyAnimState { IDLE, ALERT, DAMAGED, SHUTDOWN }

enum class AgentAnimState { IDLE, AIMING, RECOIL, CELEBRATE, DEFEAT }

enum class LevelOutcome { PLAYING, VICTORY, DEFEAT_NO_AMMO, DEFEAT_HOSTAGE, DEFEAT_TIME }

enum class GraphicsQuality(val label: String, val maxParticles: Int, val ambientDensity: Float) {
    LOW("Low", 40, 0.35f),
    MEDIUM("Medium", 90, 0.65f),
    HIGH("High", 150, 1.0f),
    ULTRA("Ultra", 220, 1.35f)
}
