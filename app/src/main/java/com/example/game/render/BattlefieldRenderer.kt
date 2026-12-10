package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.model.*
import com.example.game.physics.LivePlatform
import com.example.game.physics.LiveProp
import com.example.game.physics.PhysicsSimulation
import com.example.game.physics.TrajectoryPreview
import com.example.game.progression.AgentCharacter
import com.example.game.progression.ProjectileTrailCosmetic
import com.example.game.world.AmbientEffect
import com.example.game.world.BackdropStyle
import com.example.game.world.WorldTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class ArenaViewport(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
) {
    fun toScreen(x: Float, y: Float): Offset = Offset(offsetX + x * scale, offsetY + y * scale)
    fun toWorld(screen: Offset): Vec2 = Vec2((screen.x - offsetX) / scale, (screen.y - offsetY) / scale)
}

fun computeArenaViewport(canvasSize: Size): ArenaViewport {
    val scaleX = canvasSize.width / ARENA_WIDTH
    val scaleY = canvasSize.height / ARENA_HEIGHT
    val scale = minOf(scaleX, scaleY)
    val offsetX = (canvasSize.width - ARENA_WIDTH * scale) * 0.5f
    val offsetY = (canvasSize.height - ARENA_HEIGHT * scale) * 0.5f
    return ArenaViewport(scale, offsetX, offsetY)
}

/**
 * Full 5-layer stylized 2.5D cartoon battlefield renderer:
 * Layer 1: Atmospheric sky gradient + celestial glow + drifting clouds
 * Layer 2: Distant world silhouettes (20 distinct biome themes) with parallax
 * Layer 3: Midground structures, glowing windows & spotlight beams
 * Layer 4: Interactive 2.5D platforms, props, animated Agent, 11 Robot archetypes, trajectory, projectiles
 * Layer 5: Object-pooled VFX particles, shockwaves, lightning arcs, ambient biome weather
 */
fun DrawScope.renderBattlefield(
    sim: PhysicsSimulation,
    vfx: VfxController,
    world: WorldTheme,
    agent: AgentCharacter,
    trailCosmetic: ProjectileTrailCosmetic,
    selectedWeapon: WeaponType,
    isAiming: Boolean,
    aimAngleRad: Float,
    trajectory: TrajectoryPreview?,
    solutionHintAngleRad: Float?,
    precisionGuideActive: Boolean,
    timeSec: Float
): ArenaViewport {
    val baseVp = computeArenaViewport(size)
    val vp = ArenaViewport(
        scale = baseVp.scale,
        offsetX = baseVp.offsetX + vfx.shakeOffsetX * baseVp.scale,
        offsetY = baseVp.offsetY + vfx.shakeOffsetY * baseVp.scale
    )
    val toScreen = { x: Float, y: Float -> vp.toScreen(x, y) }

    // LAYER 1: Multi-stop Biome Sky Gradient & Horizon Glow
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(world.skyTopHex), Color(world.skyBottomHex), Color(world.farLayerHex))
        )
    )
    val glowCenter = toScreen(ARENA_WIDTH * 0.55f, ARENA_HEIGHT * 0.56f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(world.horizonGlowHex).copy(alpha = 0.34f),
                Color(world.horizonGlowHex).copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = glowCenter,
            radius = 540f * vp.scale
        ),
        radius = 540f * vp.scale,
        center = glowCenter
    )

    // Drifting clouds / starfield in upper sky
    drawUpperAtmosphere(world, vp, timeSec)

    // LAYER 2 & 3: Distant & Midground Biome Silhouettes with subtle parallax sway
    val sway = sin(timeSec * 0.45f) * 14f * vp.scale
    drawBiomeSilhouettes(world, vp, sway, timeSec)

    // Arena subtle tactical frame border
    val arenaTopLeft = toScreen(12f, 12f)
    val arenaSize = Size((ARENA_WIDTH - 24f) * vp.scale, (ARENA_HEIGHT - 24f) * vp.scale)
    drawRoundRect(
        color = Color(world.platformAccentHex).copy(alpha = 0.16f),
        topLeft = arenaTopLeft,
        size = arenaSize,
        cornerRadius = CornerRadius(18f * vp.scale, 18f * vp.scale),
        style = Stroke(width = 2.5f * vp.scale)
    )

    // LAYER 4A: Interactive Platforms & Force Zones
    for (plat in sim.platforms) {
        drawPlatform25D(plat, world, toScreen, vp.scale, timeSec)
    }

    // LAYER 4B: Interactive Props (TNT, Boulders, Portals, Switches, Coils, Hostages, Pendulums)
    for (prop in sim.props) {
        if (!prop.active) continue
        drawProp25D(prop, toScreen, vp.scale, timeSec, precisionGuideActive)
    }

    // Solution Hint Golden Trajectory Line (when Solution Hint booster active)
    if (solutionHintAngleRad != null && sim.outcome == LevelOutcome.PLAYING) {
        val hintPreview = sim.computeTrajectoryPreview(solutionHintAngleRad, selectedWeapon, extended = true)
        drawTrajectoryPath(hintPreview, toScreen, vp.scale, Color(0xFFFFD166), isHint = true, timeSec = timeSec)
    }

    // Active Aiming Dotted Trajectory Preview
    if (isAiming && trajectory != null) {
        val lineColor = when {
            trajectory.hitsHostage -> Color(0xFFFF5151)
            trajectory.hitsEnemy || trajectory.hitsHazard -> Color(0xFF36C98F)
            else -> Color(0xFF42D9FF)
        }
        drawTrajectoryPath(trajectory, toScreen, vp.scale, lineColor, isHint = false, timeSec = timeSec)
    }

    // LAYER 4C: Animated Secret Agent
    val agentAnim = when {
        sim.outcome == LevelOutcome.VICTORY -> AgentAnimState.CELEBRATE
        sim.outcome != LevelOutcome.PLAYING -> AgentAnimState.DEFEAT
        vfx.recoilAmount > 0.1f -> AgentAnimState.RECOIL
        isAiming -> AgentAnimState.AIMING
        else -> AgentAnimState.IDLE
    }
    drawStylizedAgent(
        center = toScreen(sim.level.playerPos.x, sim.level.playerPos.y),
        scale = vp.scale * 1.15f,
        agent = agent,
        aimAngleRad = aimAngleRad,
        weapon = selectedWeapon,
        animState = agentAnim,
        timeSec = timeSec,
        recoil = vfx.recoilAmount
    )

    // Muzzle flash burst
    if (vfx.muzzleFlashTimer > 0f) {
        val mp = toScreen(vfx.muzzlePos.x, vfx.muzzlePos.y)
        drawCircle(color = Color(0xFFFFF3B0), radius = 24f * vp.scale, center = mp)
        drawCircle(color = weaponAccentColor(selectedWeapon).copy(alpha = 0.6f), radius = 40f * vp.scale, center = mp)
    }

    // LAYER 4D: Hostile Robots (11 Archetypes)
    for (enemy in sim.enemies) {
        drawStylizedRobot(enemy, toScreen, vp.scale, timeSec)
        if (precisionGuideActive && enemy.alive) {
            val ec = toScreen(enemy.x, enemy.y)
            val pulseR = (enemy.radius + 14f + sin(timeSec * 8f) * 4f) * vp.scale
            drawCircle(
                color = Color(0xFFFFB020).copy(alpha = 0.75f),
                radius = pulseR,
                center = ec,
                style = Stroke(width = 2.5f * vp.scale)
            )
        }
    }

    // LAYER 4E: Active Projectiles & Glowing Trails
    val trailPrimary = Color(trailCosmetic.primaryHex)
    val trailSecondary = Color(trailCosmetic.secondaryHex)
    for (proj in sim.projectiles) {
        if (!proj.alive) continue
        val pts = proj.trail
        for (i in 1 until pts.size) {
            val frac = i.toFloat() / pts.size.toFloat()
            drawLine(
                color = trailPrimary.copy(alpha = frac * 0.85f),
                start = toScreen(pts[i - 1].x, pts[i - 1].y),
                end = toScreen(pts[i].x, pts[i].y),
                strokeWidth = (3f + frac * 10f) * vp.scale,
                cap = StrokeCap.Round
            )
        }
        val pScreen = toScreen(proj.x, proj.y)
        val wCol = weaponAccentColor(proj.weapon)
        drawCircle(color = wCol.copy(alpha = 0.35f), radius = 22f * vp.scale, center = pScreen)
        drawCircle(color = trailSecondary, radius = 11f * vp.scale, center = pScreen)
        drawCircle(color = Color.White, radius = 5.5f * vp.scale, center = pScreen)
    }

    // LAYER 5: Shockwaves, Electric Arcs, Pooled Particles & Foreground Ambient Weather
    for (sw in vfx.shockwaves) {
        val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = sw.color.copy(alpha = alpha * 0.8f),
            radius = sw.radius * vp.scale,
            center = toScreen(sw.center.x, sw.center.y),
            style = Stroke(width = (10f * alpha + 2f) * vp.scale)
        )
    }

    for (bolt in vfx.lightningBolts) {
        val alpha = (bolt.life / bolt.maxLife).coerceIn(0f, 1f)
        val a = toScreen(bolt.from.x, bolt.from.y)
        val b = toScreen(bolt.to.x, bolt.to.y)
        val mid = Offset(
            (a.x + b.x) * 0.5f + sin(timeSec * 60f) * 18f * vp.scale,
            (a.y + b.y) * 0.5f + cos(timeSec * 55f) * 18f * vp.scale
        )
        drawLine(Color(0xFF42D9FF).copy(alpha = alpha * 0.45f), a, mid, 12f * vp.scale, StrokeCap.Round)
        drawLine(Color(0xFF42D9FF).copy(alpha = alpha * 0.45f), mid, b, 12f * vp.scale, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = alpha), a, mid, 4f * vp.scale, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = alpha), mid, b, 4f * vp.scale, StrokeCap.Round)
    }

    for (p in vfx.activeParticles()) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val pos = toScreen(p.x, p.y)
        val sz = p.size * vp.scale
        when (p.kind) {
            ParticleKind.CONFETTI, ParticleKind.WOOD, ParticleKind.DEBRIS -> {
                rotate(p.rotation, pivot = pos) {
                    drawRoundRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(pos.x - sz * 0.5f, pos.y - sz * 0.35f),
                        size = Size(sz, sz * 0.7f),
                        cornerRadius = CornerRadius(2f * vp.scale, 2f * vp.scale)
                    )
                }
            }
            ParticleKind.SMOKE -> {
                drawCircle(
                    color = p.color.copy(alpha = alpha * 0.45f),
                    radius = sz * (1.5f - alpha * 0.5f),
                    center = pos
                )
            }
            else -> {
                drawCircle(color = p.color.copy(alpha = alpha), radius = sz * 0.65f, center = pos)
            }
        }
    }

    drawAmbientWeather(world.ambientEffect, vfx, toScreen, vp.scale)
    return vp
}

private fun DrawScope.drawUpperAtmosphere(world: WorldTheme, vp: ArenaViewport, timeSec: Float) {
    // Twinkling stars in upper third
    for (i in 0 until 18) {
        val sx = ((i * 197 + world.worldIndex * 53) % 940) + 30f
        val sy = ((i * 113 + world.worldIndex * 29) % 420) + 60f
        val twinkle = 0.25f + 0.55f * abs(sin(timeSec * 1.4f + i))
        drawCircle(
            color = Color.White.copy(alpha = twinkle * 0.7f),
            radius = (1.6f + (i % 3)) * vp.scale,
            center = vp.toScreen(sx, sy)
        )
    }
    // Soft atmospheric clouds drifting gently
    for (c in 0 until 3) {
        val cx = ((c * 370f + timeSec * (10f + c * 4f)) % (ARENA_WIDTH + 240f)) - 120f
        val cy = 240f + c * 115f
        val pos = vp.toScreen(cx, cy)
        drawOval(
            color = Color.White.copy(alpha = 0.055f),
            topLeft = Offset(pos.x - 130f * vp.scale, pos.y - 28f * vp.scale),
            size = Size(260f * vp.scale, 56f * vp.scale)
        )
    }
}

private fun DrawScope.drawBiomeSilhouettes(
    world: WorldTheme,
    vp: ArenaViewport,
    sway: Float,
    timeSec: Float
) {
    val farColor = Color(world.farLayerHex)
    val midColor = Color(world.midLayerHex)
    val accent = Color(world.horizonGlowHex)
    val horizonY = vp.toScreen(0f, 1180f).y
    val bottomY = size.height

    // Layer 2: Distant skyline / peaks / towers
    val farPath = Path().apply {
        moveTo(0f, bottomY)
        val segments = 9
        for (i in 0..segments) {
            val x = (i.toFloat() / segments) * size.width + sway * 0.45f
            val h = when (world.backdropStyle) {
                BackdropStyle.CITY_SKYLINE, BackdropStyle.NEON_METROPOLIS, BackdropStyle.CYBER_GRID ->
                    (170f + ((i * 83 + world.worldIndex * 19) % 240)) * vp.scale
                BackdropStyle.ARCTIC_PEAKS, BackdropStyle.MOUNTAIN_CITADEL, BackdropStyle.VOLCANO_CALDERA ->
                    (190f + abs(sin(i * 1.3f + world.worldIndex)) * 280f) * vp.scale
                else ->
                    (150f + ((i * 67 + world.worldIndex * 31) % 210)) * vp.scale
            }
            lineTo(x, horizonY - h)
        }
        lineTo(size.width, bottomY)
        close()
    }
    drawPath(farPath, color = farColor.copy(alpha = 0.85f))

    // Layer 3: Midground architectural blocks with subtle glowing windows
    for (b in 0 until 7) {
        val bx = b * 155f - 20f
        val bw = 115f + (b % 3) * 28f
        val bh = 180f + ((b * 71 + world.worldIndex * 17) % 190)
        val topLeft = vp.toScreen(bx, 1260f - bh)
        val rectTopLeft = Offset(topLeft.x + sway, topLeft.y)
        drawRoundRect(
            color = midColor.copy(alpha = 0.82f),
            topLeft = rectTopLeft,
            size = Size(bw * vp.scale, (bh + 420f) * vp.scale),
            cornerRadius = CornerRadius(10f * vp.scale, 10f * vp.scale)
        )
        // Lit architectural accents
        val winGlow = accent.copy(alpha = 0.16f + 0.08f * sin(timeSec * 2f + b))
        for (row in 0 until 3) {
            drawRect(
                color = winGlow,
                topLeft = Offset(rectTopLeft.x + 18f * vp.scale, rectTopLeft.y + (26f + row * 34f) * vp.scale),
                size = Size((bw - 36f) * vp.scale, 10f * vp.scale)
            )
        }
    }
}

private fun DrawScope.drawPlatform25D(
    plat: LivePlatform,
    world: WorldTheme,
    toScreen: (Float, Float) -> Offset,
    scale: Float,
    timeSec: Float
) {
    if (!plat.intact || plat.barrierOpen) return
    val tl = toScreen(plat.x, plat.y)
    val sz = Size(plat.def.width * scale, plat.def.height * scale)
    val corner = CornerRadius(7f * scale, 7f * scale)
    val outline = Color(0xFF0A0F1A)

    when (plat.def.surface) {
        SurfaceType.GRAVITY_ZONE -> {
            drawRoundRect(
                color = Color(0xFF9B6DFF).copy(alpha = 0.16f),
                topLeft = tl,
                size = sz,
                cornerRadius = CornerRadius(16f * scale, 16f * scale)
            )
            drawRoundRect(
                color = Color(0xFF9B6DFF).copy(alpha = 0.55f),
                topLeft = tl,
                size = sz,
                cornerRadius = CornerRadius(16f * scale, 16f * scale),
                style = Stroke(
                    width = 2.5f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f * scale, 10f * scale), timeSec * 40f)
                )
            )
            return
        }
        SurfaceType.MAGNET_FIELD -> {
            drawRoundRect(
                color = Color(0xFFFF5151).copy(alpha = 0.14f),
                topLeft = tl,
                size = sz,
                cornerRadius = CornerRadius(18f * scale, 18f * scale)
            )
            return
        }
        SurfaceType.ENERGY_BARRIER -> {
            val pulse = 0.65f + 0.35f * sin(timeSec * 10f)
            drawRoundRect(
                color = Color(0xFFFF5151).copy(alpha = 0.32f * pulse),
                topLeft = Offset(tl.x - 6f * scale, tl.y),
                size = Size(sz.width + 12f * scale, sz.height),
                cornerRadius = corner
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFF7575), Color(0xFFFF3838))),
                topLeft = tl,
                size = sz,
                cornerRadius = corner
            )
            return
        }
        else -> {}
    }

    // 2.5D Drop shadow
    drawRoundRect(
        color = Color(0x55000000),
        topLeft = Offset(tl.x + 5f * scale, tl.y + 8f * scale),
        size = sz,
        cornerRadius = corner
    )

    val (topCol, botCol, stripCol) = when (plat.def.surface) {
        SurfaceType.REFLECTIVE_METAL -> Triple(Color(0xFF7BE8FF), Color(0xFF1F6E8C), Color(0xFFE0FBFC))
        SurfaceType.DESTRUCTIBLE_WOOD -> Triple(Color(0xFFC98643), Color(0xFF7B481F), Color(0xFFE9B97B))
        SurfaceType.MOVING_PLATFORM -> Triple(Color(0xFFFFB020), Color(0xFFA86400), Color(0xFFFFE082))
        SurfaceType.SPRING_PAD -> Triple(Color(0xFF36C98F), Color(0xFF167954), Color(0xFFA7F3D0))
        SurfaceType.CONVEYOR_BELT -> Triple(Color(0xFF475569), Color(0xFF1E293B), Color(0xFFFFB020))
        else -> Triple(Color(world.platformPrimaryHex), Color(0xFF152030), Color(world.platformAccentHex))
    }

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(topCol, botCol), startY = tl.y, endY = tl.y + sz.height),
        topLeft = tl,
        size = sz,
        cornerRadius = corner
    )
    // Top specular bevel bar
    drawRoundRect(
        color = stripCol.copy(alpha = if (plat.hitFlash > 0.1f) 0.95f else 0.55f),
        topLeft = Offset(tl.x + 3f * scale, tl.y + 2f * scale),
        size = Size((sz.width - 6f * scale).coerceAtLeast(2f), (6f * scale).coerceAtMost(sz.height * 0.35f)),
        cornerRadius = CornerRadius(3f * scale, 3f * scale)
    )
    if (plat.frozenTimer > 0f) {
        drawRoundRect(color = Color(0x888BE9FD), topLeft = tl, size = sz, cornerRadius = corner)
    }
    drawRoundRect(color = outline, topLeft = tl, size = sz, cornerRadius = corner, style = Stroke(2.8f * scale))
}

private fun DrawScope.drawProp25D(
    prop: LiveProp,
    toScreen: (Float, Float) -> Offset,
    scale: Float,
    timeSec: Float,
    highlightTargets: Boolean
) {
    val c = toScreen(prop.x, prop.y)
    val r = prop.def.radius * scale
    val ink = Color(0xFF0A0F1A)

    when (prop.def.type) {
        PropType.TNT_BARREL -> {
            drawOval(Color(0x4D000000), Offset(c.x - r * 0.85f, c.y + r * 0.72f), Size(r * 1.7f, r * 0.38f))
            val tl = Offset(c.x - r * 0.82f, c.y - r * 0.95f)
            val sz = Size(r * 1.64f, r * 1.9f)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFD92626), Color(0xFF991B1B)), tl.x, tl.x + sz.width),
                topLeft = tl, size = sz, cornerRadius = CornerRadius(9f * scale, 9f * scale)
            )
            // Golden hazard band
            drawRect(Color(0xFFFFB020), Offset(tl.x, c.y - r * 0.25f), Size(sz.width, r * 0.5f))
            drawRoundRect(ink, tl, sz, CornerRadius(9f * scale, 9f * scale), style = Stroke(3f * scale))
            // Warning diamond
            val d = r * 0.22f
            val path = Path().apply {
                moveTo(c.x, c.y - d); lineTo(c.x + d, c.y); lineTo(c.x, c.y + d); lineTo(c.x - d, c.y); close()
            }
            drawPath(path, Color(0xFF101827))
        }
        PropType.CRATE -> {
            val tl = Offset(c.x - r, c.y - r)
            val sz = Size(r * 2f, r * 2f)
            drawRoundRect(Color(0xFFC98643), tl, sz, CornerRadius(6f * scale, 6f * scale))
            drawLine(Color(0xFF7B481F), tl, Offset(tl.x + sz.width, tl.y + sz.height), 4f * scale)
            drawLine(Color(0xFF7B481F), Offset(tl.x + sz.width, tl.y), Offset(tl.x, tl.y + sz.height), 4f * scale)
            drawRoundRect(ink, tl, sz, CornerRadius(6f * scale, 6f * scale), style = Stroke(3f * scale))
        }
        PropType.STEEL_BOULDER -> {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFCBD5E1), Color(0xFF475569), Color(0xFF1E293B)),
                    center = Offset(c.x - r * 0.3f, c.y - r * 0.3f),
                    radius = r * 1.3f
                ),
                radius = r, center = c
            )
            drawCircle(ink, r, c, style = Stroke(3.2f * scale))
        }
        PropType.SWITCH_BUTTON -> {
            val col = if (prop.triggered) Color(0xFF64748B) else Color(0xFF36C98F)
            drawCircle(col.copy(alpha = 0.28f), r * 1.35f, c)
            drawCircle(col, r * 0.88f, c)
            drawCircle(Color.White.copy(alpha = 0.65f), r * 0.32f, Offset(c.x - r * 0.2f, c.y - r * 0.2f))
            drawCircle(ink, r * 0.88f, c, style = Stroke(3f * scale))
        }
        PropType.ELECTRIC_COIL -> {
            val pulse = 0.7f + 0.3f * sin(timeSec * 12f)
            drawCircle(Color(0xFF42D9FF).copy(alpha = 0.26f * pulse), r * 1.55f, c)
            drawCircle(Color(0xFF1E293B), r * 0.88f, c)
            drawCircle(Color(0xFF42D9FF), r * 0.52f, c)
            drawCircle(Color.White, r * 0.22f, c)
            drawCircle(ink, r * 0.88f, c, style = Stroke(3f * scale))
        }
        PropType.PORTAL_A, PropType.PORTAL_B -> {
            val col = if (prop.def.type == PropType.PORTAL_A) Color(0xFF42D9FF) else Color(0xFF9B6DFF)
            drawCircle(col.copy(alpha = 0.25f), r * 1.35f, c)
            rotate(timeSec * 120f * if (prop.def.type == PropType.PORTAL_A) 1f else -1f, pivot = c) {
                drawCircle(
                    color = col,
                    radius = r * 0.92f,
                    center = c,
                    style = Stroke(width = 6f * scale, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f * scale, 10f * scale)))
                )
            }
            drawCircle(Color(0xFF0A101B), r * 0.56f, c)
            drawCircle(col.copy(alpha = 0.75f), r * 0.32f, c)
        }
        PropType.HOSTAGE_BOT -> {
            val bob = sin(timeSec * 4f) * 3f * scale
            val hc = Offset(c.x, c.y + bob)
            drawCircle(Color(0xFF36C98F).copy(alpha = 0.22f), r * 1.35f, hc)
            drawRoundRect(
                color = Color(0xFF36C98F),
                topLeft = Offset(hc.x - r * 0.75f, hc.y - r * 0.75f),
                size = Size(r * 1.5f, r * 1.5f),
                cornerRadius = CornerRadius(r * 0.45f, r * 0.45f)
            )
            // Friendly happy eyes
            drawCircle(Color(0xFF0A101B), r * 0.14f, Offset(hc.x - r * 0.25f, hc.y - r * 0.12f))
            drawCircle(Color(0xFF0A101B), r * 0.14f, Offset(hc.x + r * 0.25f, hc.y - r * 0.12f))
            drawRoundRect(
                color = ink,
                topLeft = Offset(hc.x - r * 0.75f, hc.y - r * 0.75f),
                size = Size(r * 1.5f, r * 1.5f),
                cornerRadius = CornerRadius(r * 0.45f, r * 0.45f),
                style = Stroke(3f * scale)
            )
        }
        PropType.SWINGING_PENDULUM -> {
            val anchor = toScreen(prop.def.x, prop.def.y)
            if (!prop.detached) {
                drawLine(Color(0xFFFFB020), anchor, c, strokeWidth = 4.5f * scale)
                drawCircle(Color(0xFF64748B), 9f * scale, anchor)
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF94A3B8), Color(0xFF1E293B)), Offset(c.x - r * 0.25f, c.y - r * 0.25f), r * 1.2f),
                radius = r, center = c
            )
            drawCircle(ink, r, c, style = Stroke(3.2f * scale))
        }
    }

    if (highlightTargets && prop.def.type in setOf(PropType.TNT_BARREL, PropType.SWITCH_BUTTON, PropType.ELECTRIC_COIL, PropType.PORTAL_A)) {
        drawCircle(
            color = Color(0xFFFFD166).copy(alpha = 0.8f),
            radius = r * 1.38f + sin(timeSec * 8f) * 3f * scale,
            center = c,
            style = Stroke(2.5f * scale)
        )
    }
}

private fun DrawScope.drawTrajectoryPath(
    preview: TrajectoryPreview,
    toScreen: (Float, Float) -> Offset,
    scale: Float,
    color: Color,
    isHint: Boolean,
    timeSec: Float
) {
    val pts = preview.points
    if (pts.size < 2) return
    val path = Path().apply {
        val first = toScreen(pts.first().x, pts.first().y)
        moveTo(first.x, first.y)
        for (i in 1 until pts.size) {
            val pt = toScreen(pts[i].x, pts[i].y)
            lineTo(pt.x, pt.y)
        }
    }
    drawPath(
        path = path,
        color = color.copy(alpha = if (isHint) 0.78f else 0.9f),
        style = Stroke(
            width = (if (isHint) 5f else 4.5f) * scale,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(14f * scale, 12f * scale),
                phase = -timeSec * 120f * scale
            )
        )
    )
    // Highlight bounce nodes & end reticle
    for (bp in preview.bouncePoints) {
        val sc = toScreen(bp.x, bp.y)
        drawCircle(color = color, radius = 8f * scale, center = sc)
        drawCircle(color = Color.White, radius = 3.5f * scale, center = sc)
    }
    val end = toScreen(pts.last().x, pts.last().y)
    drawCircle(color = color.copy(alpha = 0.35f), radius = 18f * scale, center = end)
    drawCircle(color = color, radius = 12f * scale, center = end, style = Stroke(2.8f * scale))
}

private fun DrawScope.drawAmbientWeather(
    effect: AmbientEffect,
    vfx: VfxController,
    toScreen: (Float, Float) -> Offset,
    scale: Float
) {
    val color = when (effect) {
        AmbientEffect.SNOW -> Color(0xFFE0FBFC)
        AmbientEffect.EMBERS -> Color(0xFFFF7A33)
        AmbientEffect.LEAVES -> Color(0xFF36C98F)
        AmbientEffect.RAIN -> Color(0xFF8BE9FD)
        AmbientEffect.NEON_SPARKS -> Color(0xFF42D9FF)
        AmbientEffect.BUBBLES -> Color(0xFFA5F3FC)
        AmbientEffect.VOID_MOTES -> Color(0xFF9B6DFF)
        else -> Color(0xFFFFD166)
    }
    val count = (vfx.ambientMotes.size * vfx.quality.ambientDensity).toInt().coerceIn(8, vfx.ambientMotes.size)
    for (i in 0 until count) {
        val m = vfx.ambientMotes[i]
        val p = toScreen(m.x, m.y)
        if (effect == AmbientEffect.RAIN) {
            drawLine(
                color = color.copy(alpha = m.alpha * 0.65f),
                start = p,
                end = Offset(p.x - 4f * scale, p.y + 18f * scale),
                strokeWidth = 2f * scale
            )
        } else if (effect == AmbientEffect.BUBBLES) {
            drawCircle(color.copy(alpha = m.alpha), m.size * 1.4f * scale, p, style = Stroke(1.6f * scale))
        } else {
            drawCircle(color.copy(alpha = m.alpha), m.size * scale, p)
        }
    }
}
