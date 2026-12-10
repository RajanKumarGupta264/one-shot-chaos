package com.example.game.render

import androidx.compose.ui.graphics.Color
import com.example.game.model.ARENA_HEIGHT
import com.example.game.model.ARENA_WIDTH
import com.example.game.model.GraphicsQuality
import com.example.game.model.Vec2
import com.example.game.physics.SimEvent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind { SPARK, SMOKE, DEBRIS, WOOD, CONFETTI, ICE, PORTAL }

class PooledParticle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var size: Float = 6f
    var life: Float = 0f
    var maxLife: Float = 0.5f
    var color: Color = Color.White
    var kind: ParticleKind = ParticleKind.SPARK
    var rotation: Float = 0f
    var rotSpeed: Float = 0f
}

data class ShockwaveRing(
    val center: Vec2,
    var radius: Float,
    val maxRadius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class LightningBolt(
    val from: Vec2,
    val to: Vec2,
    var life: Float,
    val maxLife: Float
)

data class AmbientMote(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val alpha: Float,
    val phase: Float
)

/**
 * High-performance object-pooled particle, shockwave, lightning, screen-shake, and slow-mo system.
 */
class VfxController(initialQuality: GraphicsQuality = GraphicsQuality.HIGH) {

    var quality: GraphicsQuality = initialQuality
    var reducedMotion: Boolean = false

    private val pool = Array(240) { PooledParticle() }
    val shockwaves = mutableListOf<ShockwaveRing>()
    val lightningBolts = mutableListOf<LightningBolt>()
    val ambientMotes = mutableListOf<AmbientMote>()

    var shakeIntensity: Float = 0f
    var shakeOffsetX: Float = 0f
    var shakeOffsetY: Float = 0f
    var slowMoTimer: Float = 0f
    var timeScale: Float = 1f
        private set
    var recoilAmount: Float = 0f
    var muzzleFlashTimer: Float = 0f
    var muzzlePos: Vec2 = Vec2.ZERO
    var muzzleAngle: Float = 0f
    var bannerFlashText: String? = null
    var bannerFlashTimer: Float = 0f

    init {
        seedAmbientMotes()
    }

    fun clear() {
        pool.forEach { it.active = false }
        shockwaves.clear()
        lightningBolts.clear()
        shakeIntensity = 0f
        shakeOffsetX = 0f
        shakeOffsetY = 0f
        slowMoTimer = 0f
        timeScale = 1f
        recoilAmount = 0f
        muzzleFlashTimer = 0f
        bannerFlashText = null
        bannerFlashTimer = 0f
    }

    private fun seedAmbientMotes() {
        ambientMotes.clear()
        repeat(42) { i ->
            ambientMotes.add(
                AmbientMote(
                    x = Random.nextFloat() * ARENA_WIDTH,
                    y = Random.nextFloat() * ARENA_HEIGHT,
                    vx = Random.nextFloat() * 34f - 17f,
                    vy = 18f + Random.nextFloat() * 48f,
                    size = 2.5f + Random.nextFloat() * 5.5f,
                    alpha = 0.2f + Random.nextFloat() * 0.45f,
                    phase = i * 0.6f
                )
            )
        }
    }

    fun activeParticles(): List<PooledParticle> = pool.filter { it.active }

    fun handleEvent(ev: SimEvent) {
        when (ev) {
            is SimEvent.ShotFired -> {
                recoilAmount = 1f
                muzzleFlashTimer = 0.09f
                muzzlePos = ev.pos
                muzzleAngle = ev.angle
                addShake(6f)
                spawnBurst(ev.pos, 9, Color(0xFFFFD166), ParticleKind.SPARK, 360f, 0.25f)
            }
            is SimEvent.Ricochet -> {
                addShake(5f)
                spawnBurst(ev.pos, 10, Color(0xFF42D9FF), ParticleKind.SPARK, 420f, 0.28f)
                shockwaves.add(ShockwaveRing(ev.pos, 8f, 52f, Color(0xFF42D9FF), 0.18f, 0.18f))
            }
            is SimEvent.SurfaceHit -> {
                spawnBurst(ev.pos, 8, Color(0xFFFFB020), ParticleKind.SPARK, 280f, 0.25f)
                spawnBurst(ev.pos, 4, Color(0xFF94A3B8), ParticleKind.SMOKE, 110f, 0.38f)
            }
            is SimEvent.Explosion -> {
                addShake(22f * ev.intensity)
                shockwaves.add(ShockwaveRing(ev.pos, 16f, ev.radius * 1.15f, Color(0xFFFFB020), 0.34f, 0.34f))
                shockwaves.add(ShockwaveRing(ev.pos, 10f, ev.radius * 0.85f, Color(0xFFFF5151), 0.26f, 0.26f))
                spawnBurst(ev.pos, 24, Color(0xFFFF7A33), ParticleKind.SPARK, 560f, 0.55f)
                spawnBurst(ev.pos, 14, Color(0xFF334155), ParticleKind.SMOKE, 220f, 0.72f)
                spawnBurst(ev.pos, 10, Color(0xFF94A3B8), ParticleKind.DEBRIS, 480f, 0.65f)
                showCallout("CHAIN REACTION!")
            }
            is SimEvent.EnemyDamaged -> {
                addShake(8f)
                spawnBurst(ev.pos, 12, Color(0xFFFF5151), ParticleKind.SPARK, 380f, 0.35f)
                spawnBurst(ev.pos, 6, Color(0xFF64748B), ParticleKind.DEBRIS, 310f, 0.45f)
            }
            is SimEvent.EnemyDefeated -> {
                addShake(if (ev.isFinal) 18f else 12f)
                if (ev.isFinal && !reducedMotion) {
                    slowMoTimer = 0.42f
                }
                shockwaves.add(ShockwaveRing(ev.pos, 14f, 115f, Color(0xFFFF5151), 0.30f, 0.30f))
                spawnBurst(ev.pos, 18, Color(0xFFFFB020), ParticleKind.SPARK, 490f, 0.48f)
                spawnBurst(ev.pos, 12, Color(0xFF475569), ParticleKind.DEBRIS, 420f, 0.65f)
                spawnBurst(ev.pos, 8, Color(0xFF1E293B), ParticleKind.SMOKE, 160f, 0.65f)
            }
            is SimEvent.CrateBroken -> {
                addShake(7f)
                spawnBurst(ev.pos, 14, Color(0xFFD99B52), ParticleKind.WOOD, 390f, 0.55f)
            }
            is SimEvent.SwitchActivated -> {
                shockwaves.add(ShockwaveRing(ev.pos, 10f, 95f, Color(0xFF36C98F), 0.32f, 0.32f))
                spawnBurst(ev.pos, 14, Color(0xFF36C98F), ParticleKind.SPARK, 350f, 0.4f)
            }
            is SimEvent.PortalWarp -> {
                shockwaves.add(ShockwaveRing(ev.from, 10f, 80f, Color(0xFF42D9FF), 0.28f, 0.28f))
                shockwaves.add(ShockwaveRing(ev.to, 10f, 88f, Color(0xFF9B6DFF), 0.28f, 0.28f))
                spawnBurst(ev.to, 14, Color(0xFF9B6DFF), ParticleKind.PORTAL, 320f, 0.42f)
            }
            is SimEvent.ElectricArc -> {
                lightningBolts.add(LightningBolt(ev.from, ev.to, 0.26f, 0.26f))
                spawnBurst(ev.to, 10, Color(0xFF42D9FF), ParticleKind.SPARK, 360f, 0.32f)
            }
            is SimEvent.FreezePulse -> {
                shockwaves.add(ShockwaveRing(ev.pos, 14f, ev.radius, Color(0xFF8BE9FD), 0.38f, 0.38f))
                spawnBurst(ev.pos, 16, Color(0xFFE0FBFC), ParticleKind.ICE, 280f, 0.55f)
            }
            is SimEvent.GravityPulse -> {
                shockwaves.add(ShockwaveRing(ev.pos, 14f, ev.radius, Color(0xFF9B6DFF), 0.38f, 0.38f))
                spawnBurst(ev.pos, 16, Color(0xFF9B6DFF), ParticleKind.PORTAL, 310f, 0.52f)
            }
            is SimEvent.HostageHit -> {
                addShake(15f)
                spawnBurst(ev.pos, 18, Color(0xFFFF5151), ParticleKind.SPARK, 340f, 0.5f)
            }
            is SimEvent.LevelEnded -> {
                if (ev.outcome == com.example.game.model.LevelOutcome.VICTORY) {
                    spawnConfetti()
                }
            }
        }
    }

    fun showCallout(text: String) {
        bannerFlashText = text
        bannerFlashTimer = 1.0f
    }

    fun spawnConfetti() {
        val colors = listOf(
            Color(0xFFFFB020), Color(0xFF42D9FF), Color(0xFF36C98F),
            Color(0xFFFF5151), Color(0xFF9B6DFF), Color(0xFFFFD166)
        )
        repeat(48.coerceAtMost(quality.maxParticles / 2)) {
            val p = acquire() ?: return
            p.x = Random.nextFloat() * ARENA_WIDTH
            p.y = 180f + Random.nextFloat() * 260f
            p.vx = Random.nextFloat() * 280f - 140f
            p.vy = -220f - Random.nextFloat() * 240f
            p.size = 9f + Random.nextFloat() * 7f
            p.maxLife = 1.6f + Random.nextFloat() * 0.9f
            p.life = p.maxLife
            p.color = colors[Random.nextInt(colors.size)]
            p.kind = ParticleKind.CONFETTI
            p.rotation = Random.nextFloat() * 360f
            p.rotSpeed = Random.nextFloat() * 360f - 180f
        }
    }

    fun update(realDt: Float) {
        val dt = realDt.coerceAtMost(0.05f)
        if (slowMoTimer > 0f) {
            slowMoTimer = (slowMoTimer - dt).coerceAtLeast(0f)
            timeScale = if (slowMoTimer > 0f) 0.34f else 1f
        } else {
            timeScale = 1f
        }

        if (recoilAmount > 0f) recoilAmount = (recoilAmount - dt * 6.5f).coerceAtLeast(0f)
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)
        if (bannerFlashTimer > 0f) {
            bannerFlashTimer = (bannerFlashTimer - dt).coerceAtLeast(0f)
            if (bannerFlashTimer <= 0f) bannerFlashText = null
        }

        if (shakeIntensity > 0.2f && !reducedMotion) {
            shakeOffsetX = (Random.nextFloat() * 2f - 1f) * shakeIntensity
            shakeOffsetY = (Random.nextFloat() * 2f - 1f) * shakeIntensity
            shakeIntensity *= (1f - dt * 11f).coerceAtLeast(0f)
        } else {
            shakeIntensity = 0f
            shakeOffsetX = 0f
            shakeOffsetY = 0f
        }

        for (p in pool) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            val grav = when (p.kind) {
                ParticleKind.SMOKE -> -90f
                ParticleKind.CONFETTI -> 360f
                ParticleKind.DEBRIS, ParticleKind.WOOD -> 860f
                else -> 420f
            }
            p.vy += grav * dt
            p.vx *= (1f - 1.5f * dt).coerceAtLeast(0.75f)
            p.rotation += p.rotSpeed * dt
        }

        val swIter = shockwaves.iterator()
        while (swIter.hasNext()) {
            val sw = swIter.next()
            sw.life -= dt
            if (sw.life <= 0f) {
                swIter.remove()
            } else {
                val progress = 1f - (sw.life / sw.maxLife)
                sw.radius = sw.maxRadius * (0.15f + 0.85f * progress)
            }
        }

        val lbIter = lightningBolts.iterator()
        while (lbIter.hasNext()) {
            val lb = lbIter.next()
            lb.life -= dt
            if (lb.life <= 0f) lbIter.remove()
        }

        val moteLimit = (ambientMotes.size * quality.ambientDensity).toInt().coerceIn(8, ambientMotes.size)
        for (i in 0 until moteLimit) {
            val m = ambientMotes[i]
            m.x += m.vx * dt
            m.y += m.vy * dt
            if (m.y > ARENA_HEIGHT + 20f) { m.y = -20f; m.x = Random.nextFloat() * ARENA_WIDTH }
            if (m.x < -20f) m.x = ARENA_WIDTH + 20f
            if (m.x > ARENA_WIDTH + 20f) m.x = -20f
        }
    }

    private fun addShake(amount: Float) {
        if (reducedMotion) return
        shakeIntensity = (shakeIntensity + amount).coerceAtMost(26f)
    }

    private fun acquire(): PooledParticle? {
        val cap = quality.maxParticles.coerceAtMost(pool.size)
        for (i in 0 until cap) {
            if (!pool[i].active) {
                pool[i].active = true
                return pool[i]
            }
        }
        return null
    }

    private fun spawnBurst(
        pos: Vec2,
        count: Int,
        color: Color,
        kind: ParticleKind,
        maxSpeed: Float,
        maxLife: Float
    ) {
        val scaledCount = ((count * quality.ambientDensity).toInt()).coerceAtLeast(3)
        repeat(scaledCount) {
            val p = acquire() ?: return
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = maxSpeed * (0.25f + Random.nextFloat() * 0.75f)
            p.x = pos.x
            p.y = pos.y
            p.vx = cos(angle) * speed
            p.vy = sin(angle) * speed - if (kind == ParticleKind.DEBRIS || kind == ParticleKind.WOOD) 140f else 0f
            p.size = when (kind) {
                ParticleKind.SMOKE -> 14f + Random.nextFloat() * 14f
                ParticleKind.WOOD, ParticleKind.DEBRIS -> 7f + Random.nextFloat() * 7f
                else -> 4f + Random.nextFloat() * 5f
            }
            p.maxLife = maxLife * (0.65f + Random.nextFloat() * 0.55f)
            p.life = p.maxLife
            p.color = color
            p.kind = kind
            p.rotation = Random.nextFloat() * 360f
            p.rotSpeed = Random.nextFloat() * 400f - 200f
        }
    }
}
