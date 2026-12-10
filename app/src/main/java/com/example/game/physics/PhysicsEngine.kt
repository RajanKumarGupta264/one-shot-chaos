package com.example.game.physics

import com.example.game.model.*
import kotlin.math.*

sealed interface SimEvent {
    data class ShotFired(val pos: Vec2, val angle: Float, val weapon: WeaponType) : SimEvent
    data class Ricochet(val pos: Vec2, val normal: Vec2, val weapon: WeaponType) : SimEvent
    data class SurfaceHit(val pos: Vec2, val surface: SurfaceType) : SimEvent
    data class Explosion(val pos: Vec2, val radius: Float, val intensity: Float) : SimEvent
    data class EnemyDamaged(val pos: Vec2, val enemyType: EnemyType, val remainingHp: Int) : SimEvent
    data class EnemyDefeated(val pos: Vec2, val enemyType: EnemyType, val isFinal: Boolean) : SimEvent
    data class CrateBroken(val pos: Vec2) : SimEvent
    data class SwitchActivated(val pos: Vec2, val switchId: String) : SimEvent
    data class PortalWarp(val from: Vec2, val to: Vec2) : SimEvent
    data class ElectricArc(val from: Vec2, val to: Vec2) : SimEvent
    data class FreezePulse(val pos: Vec2, val radius: Float) : SimEvent
    data class GravityPulse(val pos: Vec2, val radius: Float) : SimEvent
    data class HostageHit(val pos: Vec2) : SimEvent
    data class LevelEnded(val outcome: LevelOutcome, val stars: Int) : SimEvent
}

data class ActiveProjectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val weapon: WeaponType,
    var bouncesLeft: Int,
    var age: Float = 0f,
    var alive: Boolean = true,
    var portalCooldown: Float = 0f,
    val trail: MutableList<Vec2> = mutableListOf()
)

data class LiveEnemy(
    val id: String,
    val type: EnemyType,
    val baseX: Float,
    val baseY: Float,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    val radius: Float,
    var facingLeft: Boolean,
    val patrolRangeX: Float,
    val patrolRangeY: Float,
    val patrolSpeed: Float,
    val teleportAltPos: Vec2?,
    var alive: Boolean = true,
    var animState: EnemyAnimState = EnemyAnimState.IDLE,
    var hitFlash: Float = 0f,
    var frozenTimer: Float = 0f,
    var teleportTimer: Float = 0f,
    var phaseTime: Float = 0f,
    var shutdownProgress: Float = 0f
)

data class LivePlatform(
    val def: PlatformDef,
    var x: Float,
    var y: Float,
    var intact: Boolean = true,
    var barrierOpen: Boolean = false,
    var frozenTimer: Float = 0f,
    var hitFlash: Float = 0f
) {
    val left: Float get() = x
    val top: Float get() = y
    val right: Float get() = x + def.width
    val bottom: Float get() = y + def.height
    val isSolidForProjectile: Boolean
        get() = intact && !barrierOpen &&
            def.surface != SurfaceType.GRAVITY_ZONE &&
            def.surface != SurfaceType.MAGNET_FIELD
}

data class LiveProp(
    val def: PropDef,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var active: Boolean = true,
    var triggered: Boolean = false,
    var detached: Boolean = false,
    var gravityScale: Float = 1f,
    var angle: Float = 0f,
    var frozenTimer: Float = 0f,
    var hitFlash: Float = 0f
)

data class TrajectoryPreview(
    val points: List<Vec2>,
    val bouncePoints: List<Vec2>,
    val hitsEnemy: Boolean,
    val hitsHazard: Boolean,
    val hitsHostage: Boolean
)

data class ValidationResult(
    val valid: Boolean,
    val enemiesDefeated: Int,
    val totalEnemies: Int,
    val shotsUsed: Int,
    val reason: String
)

class PhysicsSimulation(val level: LevelDefinition) {

    val projectiles = mutableListOf<ActiveProjectile>()
    val enemies = mutableListOf<LiveEnemy>()
    val platforms = mutableListOf<LivePlatform>()
    val props = mutableListOf<LiveProp>()
    val events = mutableListOf<SimEvent>()

    var simTime: Float = 0f
        private set
    var ammoRemaining: Int = level.ammoCount
        private set
    var shotsFired: Int = 0
        private set
    var timeRemaining: Float = level.timeLimitSeconds.toFloat()
        private set
    var outcome: LevelOutcome = LevelOutcome.PLAYING
        private set
    var globalFreezeTimer: Float = 0f
        private set
    var settleTimer: Float = 0f
        private set
    var chainReactionCount: Int = 0
        private set
    var totalRicochetsInLevel: Int = 0
        private set
    var totalPortalsUsed: Int = 0
        private set
    var totalGravityFlips: Int = 0
        private set

    // Snapshot for Shot Rewind booster
    private var lastSnapshot: SimSnapshot? = null

    init {
        reset()
    }

    fun reset() {
        projectiles.clear()
        enemies.clear()
        platforms.clear()
        props.clear()
        events.clear()
        simTime = 0f
        ammoRemaining = level.ammoCount
        shotsFired = 0
        timeRemaining = level.timeLimitSeconds.toFloat()
        outcome = LevelOutcome.PLAYING
        globalFreezeTimer = 0f
        settleTimer = 0f
        chainReactionCount = 0
        totalRicochetsInLevel = 0
        totalPortalsUsed = 0
        totalGravityFlips = 0
        lastSnapshot = null

        level.enemies.forEach { e ->
            val maxHp = e.hpOverride ?: e.type.baseHp
            enemies.add(
                LiveEnemy(
                    id = e.id,
                    type = e.type,
                    baseX = e.x,
                    baseY = e.y,
                    x = e.x,
                    y = e.y,
                    hp = maxHp,
                    maxHp = maxHp,
                    radius = e.type.radius,
                    facingLeft = e.facingLeft,
                    patrolRangeX = e.patrolRangeX,
                    patrolRangeY = e.patrolRangeY,
                    patrolSpeed = e.patrolSpeed,
                    teleportAltPos = e.teleportAltPos
                )
            )
        }
        level.platforms.forEach { p ->
            platforms.add(LivePlatform(def = p, x = p.x, y = p.y))
        }
        level.props.forEach { pr ->
            props.add(LiveProp(def = pr, x = pr.x, y = pr.y))
        }
    }

    fun canFire(): Boolean =
        outcome == LevelOutcome.PLAYING &&
            ammoRemaining > 0 &&
            projectiles.none { it.alive }

    fun addBonusShot() {
        ammoRemaining += 1
        if (outcome == LevelOutcome.DEFEAT_NO_AMMO) {
            outcome = LevelOutcome.PLAYING
            settleTimer = 0f
        }
    }

    fun activateGlobalFreeze(durationSec: Float = 8f) {
        globalFreezeTimer = durationSec
        events.add(SimEvent.FreezePulse(Vec2(ARENA_WIDTH * 0.5f, ARENA_HEIGHT * 0.5f), 900f))
    }

    fun canRewind(): Boolean = lastSnapshot != null && shotsFired > 0 && projectiles.none { it.alive }

    fun rewindLastShot(): Boolean {
        val snap = lastSnapshot ?: return false
        projectiles.clear()
        enemies.clear()
        enemies.addAll(snap.enemies.map { it.copy() })
        platforms.clear()
        platforms.addAll(snap.platforms.map { it.copy() })
        props.clear()
        props.addAll(snap.props.map { it.copy() })
        simTime = snap.simTime
        ammoRemaining = snap.ammoRemaining
        shotsFired = snap.shotsFired
        outcome = LevelOutcome.PLAYING
        settleTimer = 0f
        lastSnapshot = null
        return true
    }

    private fun captureSnapshot() {
        lastSnapshot = SimSnapshot(
            simTime = simTime,
            ammoRemaining = ammoRemaining,
            shotsFired = shotsFired,
            enemies = enemies.map { it.copy() },
            platforms = platforms.map { it.copy() },
            props = props.map { it.copy() }
        )
    }

    fun fireShot(aimAngleRad: Float, weapon: WeaponType): Boolean {
        if (!canFire()) return false
        captureSnapshot()
        ammoRemaining -= 1
        shotsFired += 1
        settleTimer = 0f

        val muzzleOffset = Vec2.fromAngle(aimAngleRad, 44f)
        val startPos = level.playerPos + muzzleOffset
        val speed = PROJECTILE_BASE_SPEED * weapon.speedMultiplier
        val velocity = Vec2.fromAngle(aimAngleRad, speed)

        val proj = ActiveProjectile(
            x = startPos.x,
            y = startPos.y,
            vx = velocity.x,
            vy = velocity.y,
            weapon = weapon,
            bouncesLeft = weapon.maxBounces
        )
        proj.trail.add(startPos)
        projectiles.add(proj)
        events.add(SimEvent.ShotFired(startPos, aimAngleRad, weapon))

        // Alert nearby enemies on shot fired
        enemies.forEach { if (it.alive && it.animState == EnemyAnimState.IDLE) it.animState = EnemyAnimState.ALERT }
        return true
    }

    fun drainEvents(): List<SimEvent> {
        if (events.isEmpty()) return emptyList()
        val copy = events.toList()
        events.clear()
        return copy
    }

    fun calculateStars(): Int {
        if (outcome != LevelOutcome.VICTORY) return 0
        return when {
            shotsFired <= level.optimalShots -> 3
            shotsFired <= level.optimalShots + 1 -> 2
            else -> 1
        }
    }

    fun isWorldSettled(): Boolean {
        if (projectiles.any { it.alive }) return false
        val movingProps = props.any { p ->
            p.active && (p.def.type == PropType.CRATE || p.def.type == PropType.STEEL_BOULDER ||
                (p.def.type == PropType.SWINGING_PENDULUM && p.detached)) &&
                (abs(p.vx) > 22f || abs(p.vy) > 22f)
        }
        return !movingProps
    }

    fun step(frameDt: Float) {
        if (outcome != LevelOutcome.PLAYING) {
            // Still animate enemy shutdown animations nicely
            enemies.forEach { e ->
                if (!e.alive && e.shutdownProgress < 1f) {
                    e.shutdownProgress = (e.shutdownProgress + frameDt * 2.4f).coerceAtMost(1f)
                }
            }
            return
        }

        val clampedDt = frameDt.coerceAtMost(0.05f)
        if (level.timeLimitSeconds > 0 && globalFreezeTimer <= 0f) {
            timeRemaining = (timeRemaining - clampedDt).coerceAtLeast(0f)
            if (timeRemaining <= 0f && enemies.any { it.alive }) {
                outcome = LevelOutcome.DEFEAT_TIME
                events.add(SimEvent.LevelEnded(outcome, 0))
                return
            }
        }

        val subSteps = 4
        val subDt = clampedDt / subSteps
        repeat(subSteps) {
            stepSub(subDt)
            if (outcome != LevelOutcome.PLAYING) return@repeat
        }

        // Clean dead projectiles
        projectiles.removeAll { !it.alive && it.age > 0.05f }

        // Evaluate victory / defeat once settled
        if (outcome == LevelOutcome.PLAYING) {
            val allDefeated = enemies.none { it.alive }
            if (allDefeated) {
                settleTimer += clampedDt
                if (settleTimer >= 0.35f || isWorldSettled()) {
                    outcome = LevelOutcome.VICTORY
                    events.add(SimEvent.LevelEnded(outcome, calculateStars()))
                }
            } else if (ammoRemaining <= 0 && projectiles.none { it.alive }) {
                if (isWorldSettled()) {
                    settleTimer += clampedDt
                    if (settleTimer >= 0.55f) {
                        outcome = LevelOutcome.DEFEAT_NO_AMMO
                        events.add(SimEvent.LevelEnded(outcome, 0))
                    }
                } else {
                    settleTimer = 0f
                }
            }
        }
    }

    private fun stepSub(dt: Float) {
        simTime += dt
        if (globalFreezeTimer > 0f) {
            globalFreezeTimer = (globalFreezeTimer - dt).coerceAtLeast(0f)
        }

        // 1. Update platforms
        for (p in platforms) {
            if (p.hitFlash > 0f) p.hitFlash = (p.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (p.frozenTimer > 0f) p.frozenTimer = (p.frozenTimer - dt).coerceAtLeast(0f)
            if (p.def.surface == SurfaceType.MOVING_PLATFORM && p.intact && p.frozenTimer <= 0f && globalFreezeTimer <= 0f) {
                val wave = sin(simTime * p.def.moveSpeed + p.def.movePhase)
                p.x = p.def.x + p.def.moveRangeX * wave
                p.y = p.def.y + p.def.moveRangeY * wave
            }
        }

        // 2. Update enemies (patrols, teleports, animations)
        for (e in enemies) {
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (!e.alive) {
                e.shutdownProgress = (e.shutdownProgress + dt * 2.5f).coerceAtMost(1f)
                continue
            }
            if (e.frozenTimer > 0f) {
                e.frozenTimer = (e.frozenTimer - dt).coerceAtLeast(0f)
                continue
            }
            if (globalFreezeTimer > 0f) continue

            e.phaseTime += dt
            if (e.patrolRangeX != 0f || e.patrolRangeY != 0f) {
                val wave = sin(e.phaseTime * e.patrolSpeed)
                val newX = e.baseX + e.patrolRangeX * wave
                val newY = e.baseY + e.patrolRangeY * wave
                if (abs(newX - e.x) > 0.01f) {
                    e.facingLeft = newX < e.x
                }
                e.x = newX
                e.y = newY
            }
            if (e.type == EnemyType.TELEPORTING && e.teleportAltPos != null) {
                e.teleportTimer += dt
                if (e.teleportTimer >= 2.8f) {
                    e.teleportTimer = 0f
                    val nearBase = hypot(e.x - e.baseX, e.y - e.baseY) < 20f
                    val dest = if (nearBase) e.teleportAltPos else Vec2(e.baseX, e.baseY)
                    events.add(SimEvent.PortalWarp(Vec2(e.x, e.y), dest))
                    e.x = dest.x
                    e.y = dest.y
                }
            }
        }

        // 3. Update dynamic props (crates, steel boulders, swinging pendulums)
        updateProps(dt)

        // 4. Update projectiles with swept collision
        for (proj in projectiles) {
            if (!proj.alive) continue
            updateProjectile(proj, dt)
        }
    }

    private fun updateProps(dt: Float) {
        val gravity = 980f
        for (pr in props) {
            if (pr.hitFlash > 0f) pr.hitFlash = (pr.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (!pr.active) continue
            if (pr.frozenTimer > 0f) {
                pr.frozenTimer = (pr.frozenTimer - dt).coerceAtLeast(0f)
                continue
            }

            when (pr.def.type) {
                PropType.SWINGING_PENDULUM -> {
                    if (!pr.detached) {
                        if (globalFreezeTimer <= 0f) {
                            pr.angle = sin(simTime * 2.1f) * pr.def.swingAmplitude
                        }
                        pr.x = pr.def.x + sin(pr.angle) * pr.def.tetherLength
                        pr.y = pr.def.y + cos(pr.angle) * pr.def.tetherLength
                    } else {
                        stepFallingBody(pr, dt, gravity)
                    }
                }
                PropType.CRATE, PropType.STEEL_BOULDER -> {
                    stepFallingBody(pr, dt, gravity)
                }
                else -> {}
            }
        }
    }

    private fun stepFallingBody(pr: LiveProp, dt: Float, gravity: Float) {
        val r = pr.def.radius
        var gScale = pr.gravityScale
        for (plat in platforms) {
            if (plat.def.surface == SurfaceType.GRAVITY_ZONE &&
                pr.x in plat.left..plat.right && pr.y in plat.top..plat.bottom
            ) {
                gScale = plat.def.gravityStrength / gravity
            }
        }
        pr.vy += gravity * gScale * dt
        pr.x += pr.vx * dt
        pr.y += pr.vy * dt
        pr.vx *= (1f - 1.2f * dt).coerceAtLeast(0.8f)

        // Arena bounds
        if (pr.x < r) { pr.x = r; pr.vx = abs(pr.vx) * 0.5f }
        if (pr.x > ARENA_WIDTH - r) { pr.x = ARENA_WIDTH - r; pr.vx = -abs(pr.vx) * 0.5f }
        if (pr.y > ARENA_HEIGHT - r) { pr.y = ARENA_HEIGHT - r; pr.vy = 0f; pr.vx *= 0.85f }
        if (pr.y < r) { pr.y = r; pr.vy = abs(pr.vy) * 0.3f }

        // Platform resting & spring/conveyor response
        for (plat in platforms) {
            if (!plat.isSolidForProjectile) continue
            if (pr.x + r > plat.left && pr.x - r < plat.right &&
                pr.y + r > plat.top && pr.y - r < plat.bottom
            ) {
                val overlapTop = (pr.y + r) - plat.top
                val overlapBottom = plat.bottom - (pr.y - r)
                val overlapLeft = (pr.x + r) - plat.left
                val overlapRight = plat.right - (pr.x - r)
                val minOverlap = min(min(overlapTop, overlapBottom), min(overlapLeft, overlapRight))
                when (minOverlap) {
                    overlapTop -> {
                        pr.y = plat.top - r
                        when (plat.def.surface) {
                            SurfaceType.SPRING_PAD -> {
                                pr.vy = -780f
                                plat.hitFlash = 1f
                            }
                            SurfaceType.CONVEYOR_BELT -> {
                                pr.vy = 0f
                                pr.vx = plat.def.conveyorSpeed
                            }
                            else -> {
                                if (pr.vy > 480f && pr.def.type == PropType.CRATE) {
                                    // Heavy drop settles with impact
                                    pr.vy = 0f
                                } else {
                                    pr.vy = if (abs(pr.vy) > 120f) -pr.vy * 0.22f else 0f
                                }
                            }
                        }
                    }
                    overlapBottom -> {
                        pr.y = plat.bottom + r
                        pr.vy = abs(pr.vy) * 0.25f
                    }
                    overlapLeft -> {
                        pr.x = plat.left - r
                        pr.vx = -abs(pr.vx) * 0.35f
                    }
                    else -> {
                        pr.x = plat.right + r
                        pr.vx = abs(pr.vx) * 0.35f
                    }
                }
            }
        }

        // Falling/moving crate or boulder crushes enemies or triggers TNT/switches!
        val speed = hypot(pr.vx, pr.vy)
        if (speed > 135f) {
            for (e in enemies) {
                if (!e.alive) continue
                val dist = hypot(pr.x - e.x, pr.y - e.y)
                if (dist < r + e.radius + 6f) {
                    val dmg = if (pr.def.type == PropType.STEEL_BOULDER || pr.def.type == PropType.SWINGING_PENDULUM) 5 else 3
                    damageEnemy(e, dmg, bypassShield = true)
                    chainReactionCount++
                }
            }
            for (other in props) {
                if (!other.active || other.def.id == pr.def.id) continue
                val dist = hypot(pr.x - other.x, pr.y - other.y)
                if (dist < r + other.def.radius) {
                    if (other.def.type == PropType.TNT_BARREL) {
                        detonateTnt(other)
                    } else if (other.def.type == PropType.SWITCH_BUTTON && !other.triggered) {
                        activateSwitch(other)
                    } else if (other.def.type == PropType.HOSTAGE_BOT) {
                        other.active = false
                        events.add(SimEvent.HostageHit(Vec2(other.x, other.y)))
                        outcome = LevelOutcome.DEFEAT_HOSTAGE
                        events.add(SimEvent.LevelEnded(outcome, 0))
                    }
                }
            }
        }
    }

    private fun updateProjectile(proj: ActiveProjectile, dt: Float) {
        proj.age += dt
        if (proj.portalCooldown > 0f) proj.portalCooldown = (proj.portalCooldown - dt).coerceAtLeast(0f)
        if (proj.age > 4.2f) {
            proj.alive = false
            return
        }

        // Environmental force zones (Gravity Zone & Magnet Field + Magnetic Robots)
        for (plat in platforms) {
            if (proj.x in plat.left..plat.right && proj.y in plat.top..plat.bottom) {
                if (plat.def.surface == SurfaceType.GRAVITY_ZONE) {
                    proj.vy += plat.def.gravityStrength * dt * 1.15f
                } else if (plat.def.surface == SurfaceType.MAGNET_FIELD) {
                    val cx = (plat.left + plat.right) * 0.5f
                    val cy = (plat.top + plat.bottom) * 0.5f
                    val toCenter = Vec2(cx - proj.x, cy - proj.y).normalized()
                    proj.vx += toCenter.x * 780f * dt
                    proj.vy += toCenter.y * 780f * dt
                }
            }
        }
        // Subtle magnetic pull from alive MAGNETIC bots (only on standard/ricochet)
        if (proj.weapon == WeaponType.STANDARD || proj.weapon == WeaponType.RICOCHET) {
            for (e in enemies) {
                if (e.alive && e.type == EnemyType.MAGNETIC) {
                    val d = Vec2(e.x - proj.x, e.y - proj.y)
                    val dist = d.length()
                    if (dist in 45f..210f) {
                        val pull = (1f - dist / 210f) * 520f
                        val dir = d.normalized()
                        proj.vx += dir.x * pull * dt
                        proj.vy += dir.y * pull * dt
                    }
                }
            }
        }

        val start = Vec2(proj.x, proj.y)
        val end = Vec2(proj.x + proj.vx * dt, proj.y + proj.vy * dt)

        // Check swept hit against enemies
        for (e in enemies) {
            if (!e.alive) continue
            val hitT = segmentCircleIntersection(start, end, Vec2(e.x, e.y), e.radius + 9f)
            if (hitT != null) {
                val hitPos = Vec2(start.x + (end.x - start.x) * hitT, start.y + (end.y - start.y) * hitT)
                handleProjectileEnemyHit(proj, e, hitPos)
                if (!proj.alive) return
            }
        }

        // Check swept hit against props
        for (pr in props) {
            if (!pr.active) continue
            val hitRadius = pr.def.radius + 10f
            val hitT = segmentCircleIntersection(start, end, Vec2(pr.x, pr.y), hitRadius)
            if (hitT != null) {
                val hitPos = Vec2(start.x + (end.x - start.x) * hitT, start.y + (end.y - start.y) * hitT)
                handleProjectilePropHit(proj, pr, hitPos)
                if (!proj.alive) return
            }
            // Also check tether cut on Swinging Pendulum!
            if (pr.def.type == PropType.SWINGING_PENDULUM && !pr.detached) {
                val anchor = Vec2(pr.def.x, pr.def.y)
                val bob = Vec2(pr.x, pr.y)
                if (segmentsIntersect(start, end, anchor, bob)) {
                    pr.detached = true
                    pr.vx = cos(pr.angle) * 140f
                    pr.vy = 180f
                    events.add(SimEvent.CrateBroken(Vec2((anchor.x + bob.x) * 0.5f, (anchor.y + bob.y) * 0.5f)))
                }
            }
        }

        // Check swept hit against platforms & arena borders
        var closestT = 2f
        var hitNormal = Vec2.ZERO
        var hitPlatform: LivePlatform? = null

        // Arena wall boundaries (treat arena perimeter as bouncy for Ricochet/Portal, solid otherwise)
        val margin = 12f
        if (end.x < margin && proj.vx < 0f) {
            val t = ((margin - start.x) / (end.x - start.x)).coerceIn(0f, 1f)
            if (t < closestT) { closestT = t; hitNormal = Vec2(1f, 0f); hitPlatform = null }
        }
        if (end.x > ARENA_WIDTH - margin && proj.vx > 0f) {
            val t = (((ARENA_WIDTH - margin) - start.x) / (end.x - start.x)).coerceIn(0f, 1f)
            if (t < closestT) { closestT = t; hitNormal = Vec2(-1f, 0f); hitPlatform = null }
        }
        if (end.y < margin && proj.vy < 0f) {
            val t = ((margin - start.y) / (end.y - start.y)).coerceIn(0f, 1f)
            if (t < closestT) { closestT = t; hitNormal = Vec2(0f, 1f); hitPlatform = null }
        }
        if (end.y > ARENA_HEIGHT - margin && proj.vy > 0f) {
            val t = (((ARENA_HEIGHT - margin) - start.y) / (end.y - start.y)).coerceIn(0f, 1f)
            if (t < closestT) { closestT = t; hitNormal = Vec2(0f, -1f); hitPlatform = null }
        }

        for (plat in platforms) {
            if (!plat.isSolidForProjectile) continue
            val hit = segmentAabbIntersection(
                start, end,
                plat.left - 8f, plat.top - 8f, plat.right + 8f, plat.bottom + 8f
            )
            if (hit != null && hit.first < closestT) {
                closestT = hit.first
                hitNormal = hit.second
                hitPlatform = plat
            }
        }

        if (closestT <= 1f) {
            val hitPos = Vec2(
                start.x + (end.x - start.x) * closestT,
                start.y + (end.y - start.y) * closestT
            )
            proj.x = hitPos.x + hitNormal.x * 2.5f
            proj.y = hitPos.y + hitNormal.y * 2.5f
            proj.trail.add(hitPos)
            handleProjectileSurfaceHit(proj, hitPlatform, hitPos, hitNormal)
        } else {
            proj.x = end.x
            proj.y = end.y
            if (proj.trail.isEmpty() || proj.trail.last().distanceTo(end) > 16f) {
                proj.trail.add(end)
                if (proj.trail.size > 28) proj.trail.removeAt(0)
            }
        }
    }

    private fun handleProjectileEnemyHit(proj: ActiveProjectile, enemy: LiveEnemy, hitPos: Vec2) {
        // Shield robot blocks frontal non-pulse/non-electric shots
        if (enemy.type == EnemyType.SHIELD && proj.weapon != WeaponType.PULSE && proj.weapon != WeaponType.ELECTRIC) {
            val incomingFromLeft = proj.vx > 0f
            val shieldFacesLeft = enemy.facingLeft
            if (incomingFromLeft == shieldFacesLeft) {
                // Ricochet off front shield!
                val normal = Vec2(if (shieldFacesLeft) -1f else 1f, -0.25f).normalized()
                if (proj.bouncesLeft > 0) {
                    val v = Vec2(proj.vx, proj.vy).reflect(normal)
                    proj.vx = v.x
                    proj.vy = v.y
                    proj.bouncesLeft -= 1
                    proj.x = hitPos.x + normal.x * 12f
                    proj.y = hitPos.y + normal.y * 12f
                    events.add(SimEvent.Ricochet(hitPos, normal, proj.weapon))
                    totalRicochetsInLevel++
                } else {
                    proj.alive = false
                    events.add(SimEvent.SurfaceHit(hitPos, SurfaceType.REFLECTIVE_METAL))
                }
                return
            }
        }

        when (proj.weapon) {
            WeaponType.PULSE -> {
                triggerPulseShockwave(hitPos)
                damageEnemy(enemy, 2, bypassShield = true)
                proj.alive = false
            }
            WeaponType.ELECTRIC -> {
                damageEnemy(enemy, 2, bypassShield = true)
                chainElectricArc(hitPos, excludeEnemyId = enemy.id)
                proj.alive = false
            }
            WeaponType.FREEZE -> {
                enemy.frozenTimer = 6.5f
                damageEnemy(enemy, 1, bypassShield = false)
                events.add(SimEvent.FreezePulse(hitPos, 110f))
                proj.alive = false
            }
            WeaponType.GRAVITY -> {
                damageEnemy(enemy, 1, bypassShield = true)
                triggerGravityPulse(hitPos)
                proj.alive = false
            }
            WeaponType.ENERGY -> {
                damageEnemy(enemy, 2, bypassShield = false)
                // Energy lance pierces through 1-HP robots if it still has bounce energy!
                if (enemy.alive || proj.bouncesLeft <= 0) {
                    proj.alive = false
                } else {
                    proj.bouncesLeft -= 1
                }
            }
            else -> {
                val dmg = if (proj.weapon == WeaponType.RICOCHET && proj.bouncesLeft < proj.weapon.maxBounces) 2 else 1
                damageEnemy(enemy, dmg, bypassShield = false)
                // Kinetic piercing if enemy defeated in one shot and ricochet still active? Keep clean:
                // Ricochet & Portal continue on defeat for stylish multi-kills!
                if (enemy.alive) {
                    proj.alive = false
                } else if (proj.weapon == WeaponType.STANDARD || proj.weapon == WeaponType.RICOCHET || proj.weapon == WeaponType.PORTAL) {
                    // Clean pass-through on confirmed kill for multi-bot lineup one-shots!
                    proj.x = hitPos.x + Vec2(proj.vx, proj.vy).normalized().x * (enemy.radius + 14f)
                    proj.y = hitPos.y + Vec2(proj.vx, proj.vy).normalized().y * (enemy.radius + 14f)
                } else {
                    proj.alive = false
                }
            }
        }
    }

    private fun handleProjectilePropHit(proj: ActiveProjectile, prop: LiveProp, hitPos: Vec2) {
        prop.hitFlash = 1f
        when (prop.def.type) {
            PropType.TNT_BARREL -> {
                detonateTnt(prop)
                proj.alive = false
            }
            PropType.CRATE -> {
                if (proj.weapon == WeaponType.ENERGY || proj.weapon == WeaponType.PULSE) {
                    prop.active = false
                    events.add(SimEvent.CrateBroken(Vec2(prop.x, prop.y)))
                    if (proj.weapon == WeaponType.PULSE) {
                        triggerPulseShockwave(hitPos)
                        proj.alive = false
                    }
                } else if (proj.weapon == WeaponType.GRAVITY) {
                    prop.gravityScale = -prop.gravityScale
                    prop.vy = -420f
                    totalGravityFlips++
                    events.add(SimEvent.GravityPulse(Vec2(prop.x, prop.y), 140f))
                    proj.alive = false
                } else {
                    // Push crate with kinetic momentum!
                    val dir = Vec2(proj.vx, proj.vy).normalized()
                    prop.vx += dir.x * 460f
                    prop.vy += dir.y * 260f - 90f
                    events.add(SimEvent.CrateBroken(hitPos))
                    proj.alive = false
                }
            }
            PropType.STEEL_BOULDER -> {
                val dir = Vec2(proj.vx, proj.vy).normalized()
                if (proj.weapon == WeaponType.GRAVITY) {
                    prop.gravityScale = -prop.gravityScale
                    prop.vy = -460f * prop.gravityScale
                    totalGravityFlips++
                    events.add(SimEvent.GravityPulse(Vec2(prop.x, prop.y), 160f))
                } else {
                    prop.vx += dir.x * 380f
                    prop.vy += dir.y * 180f - 40f
                }
                if (proj.weapon == WeaponType.PULSE) triggerPulseShockwave(hitPos)
                proj.alive = false
            }
            PropType.SWITCH_BUTTON -> {
                activateSwitch(prop)
                if (proj.weapon != WeaponType.ENERGY && proj.weapon != WeaponType.RICOCHET) {
                    proj.alive = false
                }
            }
            PropType.ELECTRIC_COIL -> {
                chainElectricArc(Vec2(prop.x, prop.y), excludeEnemyId = null, bonusRange = 280f)
                proj.alive = false
            }
            PropType.PORTAL_A, PropType.PORTAL_B -> {
                if (proj.portalCooldown <= 0f) {
                    val partnerType = if (prop.def.type == PropType.PORTAL_A) PropType.PORTAL_B else PropType.PORTAL_A
                    val partner = props.firstOrNull {
                        it.active && it.def.type == partnerType &&
                            (prop.def.linkedId == null || it.def.linkedId == prop.def.linkedId)
                    }
                    if (partner != null) {
                        val speed = hypot(proj.vx, proj.vy) * if (proj.weapon == WeaponType.PORTAL) 1.15f else 1.0f
                        val outDir = if (partner.def.exitAngleRad != 0f) {
                            Vec2.fromAngle(partner.def.exitAngleRad)
                        } else {
                            Vec2(proj.vx, proj.vy).normalized()
                        }
                        events.add(SimEvent.PortalWarp(Vec2(prop.x, prop.y), Vec2(partner.x, partner.y)))
                        proj.x = partner.x + outDir.x * (partner.def.radius + 18f)
                        proj.y = partner.y + outDir.y * (partner.def.radius + 18f)
                        proj.vx = outDir.x * speed
                        proj.vy = outDir.y * speed
                        proj.portalCooldown = 0.14f
                        proj.trail.add(Vec2(partner.x, partner.y))
                        totalPortalsUsed++
                    }
                }
            }
            PropType.HOSTAGE_BOT -> {
                prop.active = false
                proj.alive = false
                events.add(SimEvent.HostageHit(Vec2(prop.x, prop.y)))
                outcome = LevelOutcome.DEFEAT_HOSTAGE
                events.add(SimEvent.LevelEnded(outcome, 0))
            }
            PropType.SWINGING_PENDULUM -> {
                prop.detached = true
                val dir = Vec2(proj.vx, proj.vy).normalized()
                prop.vx += dir.x * 260f
                prop.vy += 180f
                proj.alive = false
            }
        }
    }

    private fun handleProjectileSurfaceHit(
        proj: ActiveProjectile,
        plat: LivePlatform?,
        hitPos: Vec2,
        normal: Vec2
    ) {
        if (plat != null) plat.hitFlash = 1f
        val surface = plat?.def?.surface ?: SurfaceType.REFLECTIVE_METAL

        when (surface) {
            SurfaceType.DESTRUCTIBLE_WOOD -> {
                plat?.intact = false
                events.add(SimEvent.CrateBroken(hitPos))
                if (proj.weapon == WeaponType.PULSE) {
                    triggerPulseShockwave(hitPos)
                    proj.alive = false
                } else if (proj.weapon != WeaponType.ENERGY) {
                    proj.alive = false
                }
                return
            }
            SurfaceType.MOVING_PLATFORM -> {
                if (proj.weapon == WeaponType.FREEZE && plat != null) {
                    plat.frozenTimer = 7.5f
                    events.add(SimEvent.FreezePulse(hitPos, 130f))
                    proj.alive = false
                    return
                }
            }
            SurfaceType.SPRING_PAD -> {
                val reflected = Vec2(proj.vx, proj.vy).reflect(normal) * 1.12f
                proj.vx = reflected.x
                proj.vy = reflected.y
                events.add(SimEvent.Ricochet(hitPos, normal, proj.weapon))
                totalRicochetsInLevel++
                return
            }
            else -> {}
        }

        if (proj.weapon == WeaponType.PULSE) {
            triggerPulseShockwave(hitPos)
            proj.alive = false
            return
        }

        val canBounce = when {
            surface == SurfaceType.REFLECTIVE_METAL -> proj.bouncesLeft > 0
            plat == null -> proj.bouncesLeft > 0 // Arena edges reflect cleanly for stylish bank shots!
            proj.weapon == WeaponType.RICOCHET || proj.weapon == WeaponType.PORTAL -> proj.bouncesLeft > 0
            else -> false
        }

        if (canBounce) {
            val reflected = Vec2(proj.vx, proj.vy).reflect(normal)
            proj.vx = reflected.x
            proj.vy = reflected.y
            proj.bouncesLeft -= 1
            events.add(SimEvent.Ricochet(hitPos, normal, proj.weapon))
            totalRicochetsInLevel++
        } else {
            proj.alive = false
            events.add(SimEvent.SurfaceHit(hitPos, surface))
        }
    }

    private fun activateSwitch(switchProp: LiveProp) {
        if (switchProp.triggered) return
        switchProp.triggered = true
        val switchId = switchProp.def.id
        events.add(SimEvent.SwitchActivated(Vec2(switchProp.x, switchProp.y), switchId))

        // Open linked energy barriers or drop linked wood supports
        for (plat in platforms) {
            if (plat.def.linkedSwitchId == switchId) {
                if (plat.def.surface == SurfaceType.ENERGY_BARRIER) {
                    plat.barrierOpen = true
                } else {
                    plat.intact = false
                    events.add(SimEvent.CrateBroken(Vec2(plat.x + plat.def.width * 0.5f, plat.y + plat.def.height * 0.5f)))
                }
            }
        }
        // Detach linked pendulums or trigger linked coils/TNT!
        for (pr in props) {
            if (pr.active && pr.def.linkedId == switchId && pr.def.id != switchId) {
                when (pr.def.type) {
                    PropType.SWINGING_PENDULUM -> pr.detached = true
                    PropType.ELECTRIC_COIL -> chainElectricArc(Vec2(pr.x, pr.y), null, bonusRange = 300f)
                    PropType.TNT_BARREL -> detonateTnt(pr)
                    else -> {}
                }
            }
        }
    }

    private fun detonateTnt(barrel: LiveProp) {
        if (!barrel.active) return
        barrel.active = false
        val center = Vec2(barrel.x, barrel.y)
        val blastRadius = 210f
        chainReactionCount++
        events.add(SimEvent.Explosion(center, blastRadius, 1.0f))

        // Destroy nearby wooden platforms
        for (plat in platforms) {
            if (plat.intact && plat.def.surface == SurfaceType.DESTRUCTIBLE_WOOD) {
                val cx = plat.x + plat.def.width * 0.5f
                val cy = plat.y + plat.def.height * 0.5f
                if (center.distanceTo(Vec2(cx, cy)) <= blastRadius + max(plat.def.width, plat.def.height) * 0.45f) {
                    plat.intact = false
                    events.add(SimEvent.CrateBroken(Vec2(cx, cy)))
                }
            }
        }

        // Damage nearby enemies
        for (e in enemies) {
            if (!e.alive) continue
            val dist = center.distanceTo(Vec2(e.x, e.y))
            if (dist <= blastRadius + e.radius) {
                damageEnemy(e, 4, bypassShield = true)
            }
        }

        // Chain-react other props
        for (other in props) {
            if (!other.active) continue
            val dist = center.distanceTo(Vec2(other.x, other.y))
            if (dist <= blastRadius + other.def.radius) {
                when (other.def.type) {
                    PropType.TNT_BARREL -> detonateTnt(other)
                    PropType.CRATE, PropType.STEEL_BOULDER -> {
                        val push = (Vec2(other.x, other.y) - center).normalized()
                        other.vx += push.x * 580f
                        other.vy += push.y * 580f - 180f
                    }
                    PropType.SWITCH_BUTTON -> activateSwitch(other)
                    PropType.HOSTAGE_BOT -> {
                        other.active = false
                        events.add(SimEvent.HostageHit(Vec2(other.x, other.y)))
                        outcome = LevelOutcome.DEFEAT_HOSTAGE
                        events.add(SimEvent.LevelEnded(outcome, 0))
                    }
                    else -> {}
                }
            }
        }
    }

    private fun triggerPulseShockwave(center: Vec2) {
        val radius = 190f
        events.add(SimEvent.Explosion(center, radius, 0.65f))
        for (e in enemies) {
            if (!e.alive) continue
            if (center.distanceTo(Vec2(e.x, e.y)) <= radius + e.radius) {
                damageEnemy(e, 2, bypassShield = true)
            }
        }
        for (pr in props) {
            if (!pr.active) continue
            val dist = center.distanceTo(Vec2(pr.x, pr.y))
            if (dist <= radius + pr.def.radius) {
                when (pr.def.type) {
                    PropType.TNT_BARREL -> detonateTnt(pr)
                    PropType.CRATE, PropType.STEEL_BOULDER -> {
                        val dir = (Vec2(pr.x, pr.y) - center).normalized()
                        pr.vx += dir.x * 620f
                        pr.vy += dir.y * 420f - 140f
                    }
                    PropType.SWITCH_BUTTON -> activateSwitch(pr)
                    PropType.SWINGING_PENDULUM -> pr.detached = true
                    else -> {}
                }
            }
        }
    }

    private fun triggerGravityPulse(center: Vec2) {
        val radius = 220f
        totalGravityFlips++
        events.add(SimEvent.GravityPulse(center, radius))
        for (pr in props) {
            if (!pr.active) continue
            if (center.distanceTo(Vec2(pr.x, pr.y)) <= radius + pr.def.radius) {
                if (pr.def.type == PropType.CRATE || pr.def.type == PropType.STEEL_BOULDER) {
                    pr.gravityScale = -pr.gravityScale
                    pr.vy = -440f * sign(pr.gravityScale.takeIf { it != 0f } ?: 1f)
                }
            }
        }
    }

    private fun chainElectricArc(origin: Vec2, excludeEnemyId: String?, bonusRange: Float = 240f) {
        for (e in enemies) {
            if (!e.alive || e.id == excludeEnemyId) continue
            if (origin.distanceTo(Vec2(e.x, e.y)) <= bonusRange) {
                events.add(SimEvent.ElectricArc(origin, Vec2(e.x, e.y)))
                damageEnemy(e, 2, bypassShield = true)
                chainReactionCount++
            }
        }
        for (pr in props) {
            if (!pr.active) continue
            if (origin.distanceTo(Vec2(pr.x, pr.y)) <= bonusRange) {
                if (pr.def.type == PropType.SWITCH_BUTTON && !pr.triggered) {
                    events.add(SimEvent.ElectricArc(origin, Vec2(pr.x, pr.y)))
                    activateSwitch(pr)
                } else if (pr.def.type == PropType.TNT_BARREL) {
                    events.add(SimEvent.ElectricArc(origin, Vec2(pr.x, pr.y)))
                    detonateTnt(pr)
                }
            }
        }
    }

    private fun damageEnemy(enemy: LiveEnemy, amount: Int, bypassShield: Boolean) {
        if (!enemy.alive) return
        enemy.hp -= amount
        enemy.hitFlash = 1f
        if (enemy.hp <= 0) {
            enemy.alive = false
            enemy.animState = EnemyAnimState.SHUTDOWN
            val isFinal = enemies.none { it.alive }
            events.add(SimEvent.EnemyDefeated(Vec2(enemy.x, enemy.y), enemy.type, isFinal))
        } else {
            enemy.animState = EnemyAnimState.DAMAGED
            events.add(SimEvent.EnemyDamaged(Vec2(enemy.x, enemy.y), enemy.type, enemy.hp))
        }
    }

    fun computeTrajectoryPreview(
        aimAngleRad: Float,
        weapon: WeaponType,
        extended: Boolean = false
    ): TrajectoryPreview {
        val points = mutableListOf<Vec2>()
        val bouncePoints = mutableListOf<Vec2>()
        var pos = level.playerPos + Vec2.fromAngle(aimAngleRad, 44f)
        val speed = PROJECTILE_BASE_SPEED * weapon.speedMultiplier
        var vel = Vec2.fromAngle(aimAngleRad, speed)
        var bouncesLeft = if (extended) weapon.maxBounces else min(weapon.maxBounces, 2)
        var hitsEnemy = false
        var hitsHazard = false
        var hitsHostage = false
        var portalCd = 0f

        points.add(pos)
        val stepDt = 0.008f
        val maxSteps = if (extended) 260 else 135

        for (stepIdx in 0 until maxSteps) {
            if (portalCd > 0f) portalCd -= stepDt
            for (plat in platforms) {
                if (pos.x in plat.left..plat.right && pos.y in plat.top..plat.bottom) {
                    if (plat.def.surface == SurfaceType.GRAVITY_ZONE) {
                        vel = Vec2(vel.x, vel.y + plat.def.gravityStrength * stepDt * 1.15f)
                    } else if (plat.def.surface == SurfaceType.MAGNET_FIELD) {
                        val c = Vec2((plat.left + plat.right) * 0.5f, (plat.top + plat.bottom) * 0.5f)
                        val dir = (c - pos).normalized()
                        vel = Vec2(vel.x + dir.x * 780f * stepDt, vel.y + dir.y * 780f * stepDt)
                    }
                }
            }

            val next = pos + vel * stepDt

            // Enemy hit check
            var stop = false
            for (e in enemies) {
                if (!e.alive) continue
                val t = segmentCircleIntersection(pos, next, Vec2(e.x, e.y), e.radius + 9f)
                if (t != null) {
                    points.add(Vec2(pos.x + (next.x - pos.x) * t, pos.y + (next.y - pos.y) * t))
                    hitsEnemy = true
                    stop = true
                    break
                }
            }
            if (stop) break

            // Prop hit check
            for (pr in props) {
                if (!pr.active) continue
                val t = segmentCircleIntersection(pos, next, Vec2(pr.x, pr.y), pr.def.radius + 10f)
                if (t != null) {
                    val hp = Vec2(pos.x + (next.x - pos.x) * t, pos.y + (next.y - pos.y) * t)
                    if ((pr.def.type == PropType.PORTAL_A || pr.def.type == PropType.PORTAL_B) && portalCd <= 0f) {
                        val partnerType = if (pr.def.type == PropType.PORTAL_A) PropType.PORTAL_B else PropType.PORTAL_A
                        val partner = props.firstOrNull {
                            it.active && it.def.type == partnerType &&
                                (pr.def.linkedId == null || it.def.linkedId == pr.def.linkedId)
                        }
                        if (partner != null) {
                            points.add(hp)
                            bouncePoints.add(hp)
                            val outDir = if (partner.def.exitAngleRad != 0f) Vec2.fromAngle(partner.def.exitAngleRad) else vel.normalized()
                            pos = Vec2(partner.x, partner.y) + outDir * (partner.def.radius + 18f)
                            vel = outDir * vel.length()
                            points.add(pos)
                            portalCd = 0.14f
                            continue
                        }
                    } else {
                        points.add(hp)
                        if (pr.def.type == PropType.HOSTAGE_BOT) hitsHostage = true
                        if (pr.def.type == PropType.TNT_BARREL || pr.def.type == PropType.SWITCH_BUTTON || pr.def.type == PropType.ELECTRIC_COIL) {
                            hitsHazard = true
                        }
                        stop = true
                        break
                    }
                }
            }
            if (stop) break

            // Platform & arena wall hit
            var closestT = 2f
            var hitNormal = Vec2.ZERO
            var hitPlat: LivePlatform? = null
            val margin = 12f
            if (next.x < margin && vel.x < 0f) {
                val t = ((margin - pos.x) / (next.x - pos.x)).coerceIn(0f, 1f)
                if (t < closestT) { closestT = t; hitNormal = Vec2(1f, 0f); hitPlat = null }
            }
            if (next.x > ARENA_WIDTH - margin && vel.x > 0f) {
                val t = (((ARENA_WIDTH - margin) - pos.x) / (next.x - pos.x)).coerceIn(0f, 1f)
                if (t < closestT) { closestT = t; hitNormal = Vec2(-1f, 0f); hitPlat = null }
            }
            if (next.y < margin && vel.y < 0f) {
                val t = ((margin - pos.y) / (next.y - pos.y)).coerceIn(0f, 1f)
                if (t < closestT) { closestT = t; hitNormal = Vec2(0f, 1f); hitPlat = null }
            }
            if (next.y > ARENA_HEIGHT - margin && vel.y > 0f) {
                val t = (((ARENA_HEIGHT - margin) - pos.y) / (next.y - pos.y)).coerceIn(0f, 1f)
                if (t < closestT) { closestT = t; hitNormal = Vec2(0f, -1f); hitPlat = null }
            }
            for (plat in platforms) {
                if (!plat.isSolidForProjectile) continue
                val hit = segmentAabbIntersection(pos, next, plat.left - 8f, plat.top - 8f, plat.right + 8f, plat.bottom + 8f)
                if (hit != null && hit.first < closestT) {
                    closestT = hit.first
                    hitNormal = hit.second
                    hitPlat = plat
                }
            }

            if (closestT <= 1f) {
                val hp = Vec2(pos.x + (next.x - pos.x) * closestT, pos.y + (next.y - pos.y) * closestT)
                points.add(hp)
                val surface = hitPlat?.def?.surface ?: SurfaceType.REFLECTIVE_METAL
                val canBounce = surface == SurfaceType.SPRING_PAD ||
                    ((surface == SurfaceType.REFLECTIVE_METAL || hitPlat == null ||
                        weapon == WeaponType.RICOCHET || weapon == WeaponType.PORTAL) && bouncesLeft > 0)
                if (canBounce && weapon != WeaponType.PULSE && surface != SurfaceType.DESTRUCTIBLE_WOOD) {
                    bouncePoints.add(hp)
                    vel = vel.reflect(hitNormal)
                    pos = hp + hitNormal * 3f
                    if (surface != SurfaceType.SPRING_PAD) bouncesLeft -= 1
                } else {
                    break
                }
            } else {
                pos = next
                if (stepIdx % 3 == 0) points.add(pos)
            }
        }

        return TrajectoryPreview(points, bouncePoints, hitsEnemy, hitsHazard, hitsHostage)
    }

    private data class SimSnapshot(
        val simTime: Float,
        val ammoRemaining: Int,
        val shotsFired: Int,
        val enemies: List<LiveEnemy>,
        val platforms: List<LivePlatform>,
        val props: List<LiveProp>
    )

    companion object {
        fun validateLevel(level: LevelDefinition): ValidationResult {
            // Structural bounds verification
            if (level.enemies.isEmpty()) {
                return ValidationResult(false, 0, 0, 0, "No enemies spawned")
            }
            if (level.ammoCount < level.knownSolution.size || level.knownSolution.isEmpty()) {
                return ValidationResult(false, 0, level.enemies.size, 0, "Insufficient ammo for known solution")
            }
            if (level.playerPos.x !in 40f..(ARENA_WIDTH - 40f) || level.playerPos.y !in 120f..(ARENA_HEIGHT - 80f)) {
                return ValidationResult(false, 0, level.enemies.size, 0, "Player spawn out of bounds")
            }
            for (e in level.enemies) {
                if (e.x !in 40f..(ARENA_WIDTH - 40f) || e.y !in 100f..(ARENA_HEIGHT - 80f)) {
                    return ValidationResult(false, 0, level.enemies.size, 0, "Enemy ${e.id} out of bounds")
                }
            }

            // Deterministic headless simulation replay of known solution
            val sim = PhysicsSimulation(level)
            val fixedDt = 1f / 60f
            for (shot in level.knownSolution) {
                var wait = shot.delayBeforeShotSec
                while (wait > 0f && sim.outcome == LevelOutcome.PLAYING) {
                    sim.step(fixedDt)
                    wait -= fixedDt
                }
                if (sim.outcome != LevelOutcome.PLAYING) break
                if (!sim.canFire()) {
                    // Allow world to settle before next shot
                    var settleGuard = 0
                    while (!sim.canFire() && settleGuard < 240 && sim.outcome == LevelOutcome.PLAYING) {
                        sim.step(fixedDt)
                        settleGuard++
                    }
                }
                val fired = sim.fireShot(shot.aimAngleRad, shot.weapon)
                if (!fired && sim.outcome == LevelOutcome.PLAYING) {
                    return ValidationResult(false, sim.enemies.count { !it.alive }, level.enemies.size, sim.shotsFired, "Unable to fire solution shot")
                }
                var ticks = 0
                while (ticks < 240 && sim.outcome == LevelOutcome.PLAYING) {
                    sim.step(fixedDt)
                    ticks++
                    if (sim.projectiles.none { it.alive } && sim.isWorldSettled() && ticks > 24) break
                }
            }
            // Extra settling ticks for final victory evaluation
            var tail = 0
            while (tail < 60 && sim.outcome == LevelOutcome.PLAYING) {
                sim.step(fixedDt)
                tail++
            }
            val defeated = sim.enemies.count { !it.alive }
            return ValidationResult(
                valid = sim.outcome == LevelOutcome.VICTORY,
                enemiesDefeated = defeated,
                totalEnemies = level.enemies.size,
                shotsUsed = sim.shotsFired,
                reason = if (sim.outcome == LevelOutcome.VICTORY) "Solved deterministically" else "Outcome: ${sim.outcome}"
            )
        }

        fun segmentCircleIntersection(p0: Vec2, p1: Vec2, center: Vec2, radius: Float): Float? {
            val d = p1 - p0
            val f = p0 - center
            val a = d.dot(d)
            if (a < 1e-6f) return null
            val b = 2f * f.dot(d)
            val c = f.dot(f) - radius * radius
            var disc = b * b - 4f * a * c
            if (disc < 0f) return null
            disc = sqrt(disc)
            val t1 = (-b - disc) / (2f * a)
            val t2 = (-b + disc) / (2f * a)
            if (t1 in 0f..1f) return t1
            if (t2 in 0f..1f) return 0f
            return null
        }

        fun segmentAabbIntersection(
            p0: Vec2,
            p1: Vec2,
            minX: Float,
            minY: Float,
            maxX: Float,
            maxY: Float
        ): Pair<Float, Vec2>? {
            val dx = p1.x - p0.x
            val dy = p1.y - p0.y
            var tMin = 0f
            var tMax = 1f
            var hitNormal = Vec2.ZERO

            if (abs(dx) < 1e-6f) {
                if (p0.x < minX || p0.x > maxX) return null
            } else {
                val invD = 1f / dx
                var t1 = (minX - p0.x) * invD
                var t2 = (maxX - p0.x) * invD
                var nx = -1f
                if (t1 > t2) {
                    val tmp = t1; t1 = t2; t2 = tmp; nx = 1f
                }
                if (t1 > tMin) {
                    tMin = t1
                    hitNormal = Vec2(nx, 0f)
                }
                tMax = min(tMax, t2)
                if (tMin > tMax) return null
            }

            if (abs(dy) < 1e-6f) {
                if (p0.y < minY || p0.y > maxY) return null
            } else {
                val invD = 1f / dy
                var t1 = (minY - p0.y) * invD
                var t2 = (maxY - p0.y) * invD
                var ny = -1f
                if (t1 > t2) {
                    val tmp = t1; t1 = t2; t2 = tmp; ny = 1f
                }
                if (t1 > tMin) {
                    tMin = t1
                    hitNormal = Vec2(0f, ny)
                }
                tMax = min(tMax, t2)
                if (tMin > tMax) return null
            }

            if (hitNormal == Vec2.ZERO) {
                // Started inside AABB; push out via shortest axis
                val dl = abs(p0.x - minX)
                val dr = abs(maxX - p0.x)
                val dt = abs(p0.y - minY)
                val db = abs(maxY - p0.y)
                val m = min(min(dl, dr), min(dt, db))
                hitNormal = when (m) {
                    dl -> Vec2(-1f, 0f)
                    dr -> Vec2(1f, 0f)
                    dt -> Vec2(0f, -1f)
                    else -> Vec2(0f, 1f)
                }
            }
            return tMin to hitNormal
        }

        private fun segmentsIntersect(a: Vec2, b: Vec2, c: Vec2, d: Vec2): Boolean {
            fun ccw(p1: Vec2, p2: Vec2, p3: Vec2) =
                (p3.y - p1.y) * (p2.x - p1.x) > (p2.y - p1.y) * (p3.x - p1.x)
            return ccw(a, c, d) != ccw(b, c, d) && ccw(a, b, c) != ccw(a, b, d)
        }
    }
}
