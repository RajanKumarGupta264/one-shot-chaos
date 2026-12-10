package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.model.*
import com.example.game.physics.LiveEnemy
import com.example.game.progression.AgentCharacter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val InkOutline = Color(0xFF0A0F1A)

/**
 * Draws a stylized 2.5D cartoon Secret Agent character with breathing idle, blinking visor/eyes,
 * flowing scarf/cape, dynamic aiming arm, blaster weapon model, recoil, and victory/defeat poses.
 */
fun DrawScope.drawStylizedAgent(
    center: Offset,
    scale: Float,
    agent: AgentCharacter,
    aimAngleRad: Float,
    weapon: WeaponType,
    animState: AgentAnimState,
    timeSec: Float,
    recoil: Float = 0f
) {
    val suitColor = Color(agent.suitHex)
    val accentColor = Color(agent.accentHex)
    val visorColor = Color(agent.visorHex)
    val capeColor = Color(agent.capeOrScarfHex)

    val breathBob = sin(timeSec * 3.2f) * 2.8f * scale
    val celebrateHop = if (animState == AgentAnimState.CELEBRATE) -abs(sin(timeSec * 8f)) * 18f * scale else 0f
    val defeatSlump = if (animState == AgentAnimState.DEFEAT) 6f * scale else 0f
    val yOff = breathBob + celebrateHop + defeatSlump

    // Ground contact shadow
    drawOval(
        color = Color(0x55000000),
        topLeft = Offset(center.x - 32f * scale, center.y + 34f * scale),
        size = Size(64f * scale, 16f * scale)
    )

    // Flowing tactical scarf / cape behind torso
    val capeWave = sin(timeSec * 4.5f) * 8f * scale
    val capePath = Path().apply {
        moveTo(center.x - 8f * scale, center.y - 12f * scale + yOff)
        quadraticTo(
            center.x - 38f * scale, center.y + 4f * scale + yOff + capeWave * 0.5f,
            center.x - 44f * scale, center.y + 22f * scale + yOff + capeWave
        )
        lineTo(center.x - 22f * scale, center.y + 26f * scale + yOff + capeWave * 0.6f)
        quadraticTo(
            center.x - 16f * scale, center.y + 6f * scale + yOff,
            center.x - 2f * scale, center.y - 4f * scale + yOff
        )
        close()
    }
    drawPath(capePath, color = capeColor)
    drawPath(capePath, color = InkOutline, style = Stroke(width = 3f * scale))

    // Tactical Boots & Legs
    val legTopY = center.y + 12f * scale + yOff * 0.4f
    val footY = center.y + 38f * scale
    // Back leg
    drawRoundRect(
        color = suitColor.copy(alpha = 0.85f),
        topLeft = Offset(center.x - 15f * scale, legTopY),
        size = Size(12f * scale, footY - legTopY),
        cornerRadius = CornerRadius(5f * scale, 5f * scale)
    )
    drawRoundRect(
        color = InkOutline,
        topLeft = Offset(center.x - 15f * scale, legTopY),
        size = Size(12f * scale, footY - legTopY),
        cornerRadius = CornerRadius(5f * scale, 5f * scale),
        style = Stroke(width = 2.8f * scale)
    )
    // Front leg
    drawRoundRect(
        color = suitColor,
        topLeft = Offset(center.x + 2f * scale, legTopY),
        size = Size(13f * scale, footY - legTopY),
        cornerRadius = CornerRadius(5f * scale, 5f * scale)
    )
    drawRoundRect(
        color = InkOutline,
        topLeft = Offset(center.x + 2f * scale, legTopY),
        size = Size(13f * scale, footY - legTopY),
        cornerRadius = CornerRadius(5f * scale, 5f * scale),
        style = Stroke(width = 2.8f * scale)
    )

    // Torso / Trench Jacket with 2.5D shading + golden tactical belt
    val torsoTop = center.y - 18f * scale + yOff
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(suitColor.copy(alpha = 1f), Color(0xFF0E1522)),
            start = Offset(center.x - 18f * scale, torsoTop),
            end = Offset(center.x + 20f * scale, torsoTop + 36f * scale)
        ),
        topLeft = Offset(center.x - 18f * scale, torsoTop),
        size = Size(36f * scale, 35f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale)
    )
    // Lapel V highlight + accent tie/chest core
    val lapelPath = Path().apply {
        moveTo(center.x - 7f * scale, torsoTop + 2f * scale)
        lineTo(center.x + 3f * scale, torsoTop + 18f * scale)
        lineTo(center.x + 11f * scale, torsoTop + 2f * scale)
        close()
    }
    drawPath(lapelPath, color = Color(0xFFE2E8F0))
    drawLine(
        color = accentColor,
        start = Offset(center.x + 2f * scale, torsoTop + 4f * scale),
        end = Offset(center.x + 2f * scale, torsoTop + 17f * scale),
        strokeWidth = 4f * scale,
        cap = StrokeCap.Round
    )
    // Belt buckle
    drawRect(
        color = accentColor,
        topLeft = Offset(center.x - 17f * scale, torsoTop + 25f * scale),
        size = Size(34f * scale, 5.5f * scale)
    )
    drawRoundRect(
        color = InkOutline,
        topLeft = Offset(center.x - 18f * scale, torsoTop),
        size = Size(36f * scale, 35f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale),
        style = Stroke(width = 3.2f * scale)
    )

    // Stylized Hero Head
    val headCenter = Offset(center.x, center.y - 34f * scale + yOff)
    val headR = 17f * scale
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD6B3), Color(0xFFE6AA82)),
            center = Offset(headCenter.x - 4f * scale, headCenter.y - 4f * scale),
            radius = headR * 1.4f
        ),
        radius = headR,
        center = headCenter
    )
    drawCircle(color = InkOutline, radius = headR, center = headCenter, style = Stroke(width = 3.2f * scale))

    // Sleek Tactical Hair / Helmet crest
    val hairPath = Path().apply {
        moveTo(headCenter.x - 17f * scale, headCenter.y - 3f * scale)
        quadraticTo(headCenter.x - 14f * scale, headCenter.y - 24f * scale, headCenter.x + 6f * scale, headCenter.y - 21f * scale)
        quadraticTo(headCenter.x + 21f * scale, headCenter.y - 18f * scale, headCenter.x + 17f * scale, headCenter.y - 6f * scale)
        quadraticTo(headCenter.x + 2f * scale, headCenter.y - 11f * scale, headCenter.x - 17f * scale, headCenter.y - 3f * scale)
        close()
    }
    drawPath(hairPath, color = suitColor)
    drawPath(hairPath, color = InkOutline, style = Stroke(width = 2.6f * scale))

    // Tactical Glowing Visor / Sunglasses (with subtle blink shimmer)
    val blink = (timeSec % 4.2f) > 4.05f
    val visorH = if (blink) 3f * scale else 8.5f * scale
    drawRoundRect(
        color = Color(0xFF0A1120),
        topLeft = Offset(headCenter.x - 2f * scale, headCenter.y - 6f * scale),
        size = Size(20f * scale, visorH + 2f * scale),
        cornerRadius = CornerRadius(4f * scale, 4f * scale)
    )
    drawRoundRect(
        color = visorColor,
        topLeft = Offset(headCenter.x, headCenter.y - 5f * scale),
        size = Size(16f * scale, visorH),
        cornerRadius = CornerRadius(3f * scale, 3f * scale)
    )
    // Specular glint on visor
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(headCenter.x + 3f * scale, headCenter.y - 3f * scale),
        end = Offset(headCenter.x + 9f * scale, headCenter.y - 3f * scale),
        strokeWidth = 2f * scale,
        cap = StrokeCap.Round
    )

    // Aiming Arm & Custom Weapon Blaster
    val shoulder = Offset(center.x + 4f * scale, center.y - 8f * scale + yOff)
    val angleDeg = if (animState == AgentAnimState.CELEBRATE) -52f else (aimAngleRad * 180f / PI.toFloat())
    val kickOffset = -recoil * 10f * scale

    rotate(degrees = angleDeg, pivot = shoulder) {
        // Forearm sleeve
        drawRoundRect(
            color = suitColor,
            topLeft = Offset(shoulder.x + kickOffset, shoulder.y - 6f * scale),
            size = Size(24f * scale, 12f * scale),
            cornerRadius = CornerRadius(5f * scale, 5f * scale)
        )
        drawRoundRect(
            color = InkOutline,
            topLeft = Offset(shoulder.x + kickOffset, shoulder.y - 6f * scale),
            size = Size(24f * scale, 12f * scale),
            cornerRadius = CornerRadius(5f * scale, 5f * scale),
            style = Stroke(width = 2.6f * scale)
        )

        // Blaster body colored by active WeaponType
        val weaponAccent = weaponAccentColor(weapon)
        val gunX = shoulder.x + 20f * scale + kickOffset
        drawRoundRect(
            color = Color(0xFF283548),
            topLeft = Offset(gunX, shoulder.y - 9f * scale),
            size = Size(28f * scale, 14f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale)
        )
        // Energy core strip on blaster
        drawRoundRect(
            color = weaponAccent,
            topLeft = Offset(gunX + 5f * scale, shoulder.y - 5.5f * scale),
            size = Size(18f * scale, 5.5f * scale),
            cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale)
        )
        drawRoundRect(
            color = InkOutline,
            topLeft = Offset(gunX, shoulder.y - 9f * scale),
            size = Size(28f * scale, 14f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
            style = Stroke(width = 2.6f * scale)
        )
    }
}

fun weaponAccentColor(weapon: WeaponType): Color = when (weapon) {
    WeaponType.STANDARD -> Color(0xFFFFB020)
    WeaponType.RICOCHET -> Color(0xFF42D9FF)
    WeaponType.PULSE -> Color(0xFFFF5151)
    WeaponType.ENERGY -> Color(0xFF36C98F)
    WeaponType.ELECTRIC -> Color(0xFF60EFFF)
    WeaponType.FREEZE -> Color(0xFF8BE9FD)
    WeaponType.GRAVITY -> Color(0xFF9B6DFF)
    WeaponType.PORTAL -> Color(0xFFD96BFF)
}

/**
 * Draws all 11 distinctive stylized hostile robots with animations, shield arcs, boss cores,
 * freeze encasements, damage flashes, and sparking shutdown animations.
 */
fun DrawScope.drawStylizedRobot(
    enemy: LiveEnemy,
    toScreen: (Float, Float) -> Offset,
    scale: Float,
    timeSec: Float
) {
    if (!enemy.alive && enemy.shutdownProgress >= 1f) return

    val baseCenter = toScreen(enemy.x, enemy.y)
    val r = enemy.radius * scale
    val hoverBob = if (enemy.type == EnemyType.FLYING || enemy.type == EnemyType.BOSS) {
        sin(timeSec * 4.5f + enemy.baseX) * 6f * scale
    } else {
        sin(timeSec * 3.0f + enemy.baseX) * 2f * scale
    }
    val collapseOffset = if (!enemy.alive) enemy.shutdownProgress * 22f * scale else 0f
    val center = Offset(baseCenter.x, baseCenter.y + hoverBob + collapseOffset)

    val baseAlpha = when {
        !enemy.alive -> (1f - enemy.shutdownProgress).coerceIn(0f, 1f)
        enemy.type == EnemyType.INVISIBLE -> 0.32f + 0.48f * abs(sin(timeSec * 2.2f))
        else -> 1f
    }

    val bodyPrimary = when (enemy.type) {
        EnemyType.STANDARD -> Color(0xFF475569)
        EnemyType.ARMORED -> Color(0xFF64748B)
        EnemyType.SHIELD -> Color(0xFF2B4C7E)
        EnemyType.FLYING -> Color(0xFF334155)
        EnemyType.HEAVY -> Color(0xFF5C2B29)
        EnemyType.INVISIBLE -> Color(0xFF4C3F78)
        EnemyType.TELEPORTING -> Color(0xFF582C83)
        EnemyType.MAGNETIC -> Color(0xFF8C2F39)
        EnemyType.ENERGY -> Color(0xFF1E5C4E)
        EnemyType.ELITE -> Color(0xFF2B2440)
        EnemyType.BOSS -> Color(0xFF3A1826)
    }

    val visorGlow = when (enemy.type) {
        EnemyType.ENERGY -> Color(0xFF36C98F)
        EnemyType.SHIELD, EnemyType.FLYING -> Color(0xFF42D9FF)
        EnemyType.TELEPORTING, EnemyType.INVISIBLE -> Color(0xFF9B6DFF)
        EnemyType.BOSS -> Color(0xFFFFB020)
        else -> Color(0xFFFF5151)
    }

    val flashColor = if (enemy.hitFlash > 0.1f) Color.White else bodyPrimary

    // Contact shadow
    if (enemy.type != EnemyType.FLYING) {
        drawOval(
            color = Color(0x50000000).copy(alpha = 0.35f * baseAlpha),
            topLeft = Offset(baseCenter.x - r * 0.85f, baseCenter.y + r * 0.78f),
            size = Size(r * 1.7f, r * 0.42f)
        )
    } else {
        // Thruster flame underneath Aero Drone
        val flameH = (12f + sin(timeSec * 24f) * 5f) * scale
        drawOval(
            color = Color(0xFF42D9FF).copy(alpha = 0.75f * baseAlpha),
            topLeft = Offset(center.x - r * 0.35f, center.y + r * 0.75f),
            size = Size(r * 0.7f, flameH)
        )
    }

    // Antenna / Boss Crown Horns
    if (enemy.type == EnemyType.BOSS) {
        val leftHorn = Path().apply {
            moveTo(center.x - r * 0.65f, center.y - r * 0.55f)
            lineTo(center.x - r * 0.95f, center.y - r * 1.25f)
            lineTo(center.x - r * 0.25f, center.y - r * 0.85f)
            close()
        }
        val rightHorn = Path().apply {
            moveTo(center.x + r * 0.65f, center.y - r * 0.55f)
            lineTo(center.x + r * 0.95f, center.y - r * 1.25f)
            lineTo(center.x + r * 0.25f, center.y - r * 0.85f)
            close()
        }
        drawPath(leftHorn, color = Color(0xFFFFB020).copy(alpha = baseAlpha))
        drawPath(rightHorn, color = Color(0xFFFFB020).copy(alpha = baseAlpha))
        drawPath(leftHorn, color = InkOutline.copy(alpha = baseAlpha), style = Stroke(3f * scale))
        drawPath(rightHorn, color = InkOutline.copy(alpha = baseAlpha), style = Stroke(3f * scale))
    } else {
        drawLine(
            color = Color(0xFF94A3B8).copy(alpha = baseAlpha),
            start = Offset(center.x, center.y - r * 0.85f),
            end = Offset(center.x, center.y - r * 1.28f),
            strokeWidth = 3.5f * scale,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = visorGlow.copy(alpha = baseAlpha),
            radius = 5.5f * scale,
            center = Offset(center.x, center.y - r * 1.32f)
        )
    }

    // Chassis Silhouette
    val chassisRect = Size(r * 1.85f, r * 1.72f)
    val chassisTopLeft = Offset(center.x - chassisRect.width * 0.5f, center.y - chassisRect.height * 0.5f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(flashColor.copy(alpha = baseAlpha), Color(0xFF151E2E).copy(alpha = baseAlpha)),
            startY = chassisTopLeft.y,
            endY = chassisTopLeft.y + chassisRect.height
        ),
        topLeft = chassisTopLeft,
        size = chassisRect,
        cornerRadius = CornerRadius(r * 0.42f, r * 0.42f)
    )
    // Top specular highlight bevel
    drawRoundRect(
        color = Color.White.copy(alpha = 0.18f * baseAlpha),
        topLeft = Offset(chassisTopLeft.x + r * 0.18f, chassisTopLeft.y + r * 0.1f),
        size = Size(chassisRect.width - r * 0.36f, r * 0.28f),
        cornerRadius = CornerRadius(r * 0.14f, r * 0.14f)
    )
    drawRoundRect(
        color = InkOutline.copy(alpha = baseAlpha),
        topLeft = chassisTopLeft,
        size = chassisRect,
        cornerRadius = CornerRadius(r * 0.42f, r * 0.42f),
        style = Stroke(width = 3.4f * scale)
    )

    // Armor shoulder plates for ARMORED / HEAVY / ELITE / BOSS
    if (enemy.type in setOf(EnemyType.ARMORED, EnemyType.HEAVY, EnemyType.ELITE, EnemyType.BOSS)) {
        drawRoundRect(
            color = Color(0xFFFFB020).copy(alpha = baseAlpha),
            topLeft = Offset(chassisTopLeft.x - r * 0.16f, center.y - r * 0.15f),
            size = Size(r * 0.28f, r * 0.65f),
            cornerRadius = CornerRadius(4f * scale, 4f * scale)
        )
        drawRoundRect(
            color = Color(0xFFFFB020).copy(alpha = baseAlpha),
            topLeft = Offset(chassisTopLeft.x + chassisRect.width - r * 0.12f, center.y - r * 0.15f),
            size = Size(r * 0.28f, r * 0.65f),
            cornerRadius = CornerRadius(4f * scale, 4f * scale)
        )
    }

    // Glowing Visor Band + Scanning Pupil
    val visorTopLeft = Offset(center.x - r * 0.66f, center.y - r * 0.32f)
    val visorSize = Size(r * 1.32f, r * 0.46f)
    drawRoundRect(
        color = Color(0xFF090D16).copy(alpha = baseAlpha),
        topLeft = visorTopLeft,
        size = visorSize,
        cornerRadius = CornerRadius(r * 0.18f, r * 0.18f)
    )
    val scanX = sin(timeSec * 3.5f + enemy.baseY) * r * 0.32f + if (enemy.facingLeft) -r * 0.12f else r * 0.12f
    drawCircle(
        color = visorGlow.copy(alpha = 0.38f * baseAlpha),
        radius = r * 0.28f,
        center = Offset(center.x + scanX, visorTopLeft.y + visorSize.height * 0.5f)
    )
    drawCircle(
        color = visorGlow.copy(alpha = baseAlpha),
        radius = r * 0.16f,
        center = Offset(center.x + scanX, visorTopLeft.y + visorSize.height * 0.5f)
    )

    // Frontal Energy Shield Arc for SHIELD Bot
    if (enemy.alive && enemy.type == EnemyType.SHIELD) {
        val shieldX = if (enemy.facingLeft) center.x - r * 1.05f else center.x + r * 1.05f
        drawLine(
            color = Color(0xFF42D9FF).copy(alpha = 0.38f),
            start = Offset(shieldX, center.y - r * 1.05f),
            end = Offset(shieldX, center.y + r * 0.95f),
            strokeWidth = 14f * scale,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFBDF4FF),
            start = Offset(shieldX, center.y - r * 1.0f),
            end = Offset(shieldX, center.y + r * 0.9f),
            strokeWidth = 5f * scale,
            cap = StrokeCap.Round
        )
    }

    // Ice Encasement overlay when frozen
    if (enemy.frozenTimer > 0f && enemy.alive) {
        drawRoundRect(
            color = Color(0x888BE9FD),
            topLeft = Offset(chassisTopLeft.x - 5f * scale, chassisTopLeft.y - 5f * scale),
            size = Size(chassisRect.width + 10f * scale, chassisRect.height + 10f * scale),
            cornerRadius = CornerRadius(r * 0.3f, r * 0.3f)
        )
    }

    // Segmented HP Bar above multi-HP robots (Armored / Heavy / Elite / Boss)
    if (enemy.alive && enemy.maxHp > 1) {
        val barW = r * 1.8f
        val barH = 7f * scale
        val barX = center.x - barW * 0.5f
        val barY = center.y - r * 1.48f
        drawRoundRect(
            color = Color(0xCC0F172A),
            topLeft = Offset(barX - 2f * scale, barY - 2f * scale),
            size = Size(barW + 4f * scale, barH + 4f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale)
        )
        val frac = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
        drawRoundRect(
            color = if (enemy.type == EnemyType.BOSS) Color(0xFFFFB020) else Color(0xFFFF5151),
            topLeft = Offset(barX, barY),
            size = Size(barW * frac, barH),
            cornerRadius = CornerRadius(3f * scale, 3f * scale)
        )
    }
}
