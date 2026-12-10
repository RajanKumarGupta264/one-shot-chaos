package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.audio.SoundEngine
import com.example.game.data.CompletionRewardResult
import com.example.game.data.PlayerProfileEntity
import com.example.game.model.*
import com.example.game.physics.PhysicsSimulation
import com.example.game.physics.SimEvent
import com.example.game.physics.TrajectoryPreview
import com.example.game.progression.GameCatalogs
import com.example.game.render.ArenaViewport
import com.example.game.render.VfxController
import com.example.game.render.renderBattlefield
import com.example.game.render.weaponAccentColor
import com.example.game.world.WorldCatalog
import com.example.ui.theme.*
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun GameplayScreen(
    level: LevelDefinition,
    profile: PlayerProfileEntity,
    soundEngine: SoundEngine,
    lastReward: CompletionRewardResult?,
    consecutiveFailures: Int,
    onShotFired: () -> Unit,
    onVictory: (LevelDefinition, Int, Int, Int, Int, Int, Int) -> Unit,
    onDefeat: () -> Unit,
    onNextLevel: () -> Unit,
    onBackToMap: () -> Unit,
    onUseBooster: (BoosterType, () -> Unit) -> Unit
) {
    val world = remember(level.worldIndex) { WorldCatalog.forWorld(level.worldIndex) }
    val agent = remember(profile.selectedAgentId) { GameCatalogs.agentById(profile.selectedAgentId) }
    val trail = remember(profile.selectedTrailId) { GameCatalogs.trailById(profile.selectedTrailId) }
    val quality = remember(profile.graphicsQuality) {
        runCatching { GraphicsQuality.valueOf(profile.graphicsQuality) }.getOrDefault(GraphicsQuality.HIGH)
    }

    // Core simulation & VFX instances keyed to level + restart nonce
    var restartNonce by remember(level.levelId, level.seed) { mutableIntStateOf(0) }
    val sim = remember(level.levelId, level.seed, restartNonce) { PhysicsSimulation(level) }
    val vfx = remember(level.levelId, level.seed, restartNonce) {
        VfxController(quality).apply { reducedMotion = profile.reducedMotion }
    }
    LaunchedEffect(quality, profile.reducedMotion) {
        vfx.quality = quality
        vfx.reducedMotion = profile.reducedMotion
    }

    // Lightweight HUD & aiming state
    var selectedWeapon by remember(level.levelId, restartNonce) {
        mutableStateOf(level.availableWeapons.firstOrNull() ?: WeaponType.STANDARD)
    }
    var isPaused by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var isAiming by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var isAimCancelled by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var aimAngleRad by remember(level.levelId, restartNonce) { mutableFloatStateOf(-0.25f) }
    var trajectory by remember(level.levelId, restartNonce) { mutableStateOf<TrajectoryPreview?>(null) }

    // Active per-level booster states
    var extendedLaserActive by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var precisionGuideActive by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var solutionHintActive by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var showHintToast by remember(level.levelId, restartNonce) { mutableStateOf(level.levelId <= 10 || level.mode == GameMode.TRAINING) }

    // Observed HUD counters updated cleanly from the simulation loop
    var frameTick by remember { mutableLongStateOf(0L) }
    var animTimeSec by remember(level.levelId, restartNonce) { mutableFloatStateOf(0f) }
    var ammoLeft by remember(level.levelId, restartNonce) { mutableIntStateOf(level.ammoCount) }
    var targetsLeft by remember(level.levelId, restartNonce) { mutableIntStateOf(level.enemies.size) }
    var timerSecLeft by remember(level.levelId, restartNonce) { mutableIntStateOf(level.timeLimitSeconds) }
    var outcome by remember(level.levelId, restartNonce) { mutableStateOf(LevelOutcome.PLAYING) }
    var resultReported by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var canRewindNow by remember(level.levelId, restartNonce) { mutableStateOf(false) }
    var viewportRef by remember { mutableStateOf(ArenaViewport(1f, 0f, 0f)) }

    // High-FPS independent game loop using Choreographer frame clock
    LaunchedEffect(sim, isPaused) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val realDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now

            if (!isPaused) {
                vfx.update(realDt)
                val scaledDt = realDt * vfx.timeScale
                sim.step(scaledDt)
                animTimeSec += realDt

                val events = sim.drainEvents()
                for (ev in events) {
                    vfx.handleEvent(ev)
                    dispatchEventAudio(ev, soundEngine)
                }

                ammoLeft = sim.ammoRemaining
                targetsLeft = sim.enemies.count { it.alive }
                timerSecLeft = sim.timeRemaining.toInt()
                canRewindNow = sim.canRewind()
                if (isAiming) {
                    trajectory = sim.computeTrajectoryPreview(aimAngleRad, selectedWeapon, extendedLaserActive)
                }

                if (sim.outcome != LevelOutcome.PLAYING && !resultReported) {
                    resultReported = true
                    outcome = sim.outcome
                    if (sim.outcome == LevelOutcome.VICTORY) {
                        val stars = sim.calculateStars()
                        onVictory(
                            level,
                            stars,
                            sim.shotsFired,
                            sim.totalRicochetsInLevel,
                            sim.chainReactionCount,
                            sim.totalPortalsUsed,
                            sim.totalGravityFlips
                        )
                    } else {
                        onDefeat()
                    }
                }
                frameTick++
            }
        }
    }

    val solutionHintAngle = remember(level, solutionHintActive, sim.shotsFired) {
        if (!solutionHintActive) null
        else level.knownSolution.getOrNull(sim.shotsFired.coerceAtMost(level.knownSolution.lastIndex))?.aimAngleRad
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
    ) {
        // FULL-BLEED INTERACTIVE 2.5D BATTLEFIELD CANVAS
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gameplay_canvas")
                .pointerInput(sim, selectedWeapon, isPaused, extendedLaserActive) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (isPaused || !sim.canFire()) return@awaitEachGesture

                        fun updateAimFromScreen(pos: Offset) {
                            val worldTouch = viewportRef.toWorld(pos)
                            val dx = worldTouch.x - sim.level.playerPos.x
                            val dy = worldTouch.y - sim.level.playerPos.y
                            val dist = hypot(dx, dy)
                            // Cancel zone: dragging right back onto the Agent cancels the shot safely!
                            if (dist < 68f) {
                                isAimCancelled = true
                            } else {
                                isAimCancelled = false
                                aimAngleRad = atan2(dy, dx)
                                trajectory = sim.computeTrajectoryPreview(aimAngleRad, selectedWeapon, extendedLaserActive)
                                soundEngine.playAimTick()
                            }
                        }

                        isAiming = true
                        showHintToast = false
                        updateAimFromScreen(down.position)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                // Release to fire (unless cancelled in cancel zone!)
                                if (!isAimCancelled && sim.canFire()) {
                                    if (sim.fireShot(aimAngleRad, selectedWeapon)) {
                                        onShotFired()
                                    }
                                }
                                isAiming = false
                                isAimCancelled = false
                                trajectory = null
                                break
                            } else {
                                updateAimFromScreen(change.position)
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            // Read frameTick so Compose invalidates draw cleanly at 60 FPS
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            viewportRef = renderBattlefield(
                sim = sim,
                vfx = vfx,
                world = world,
                agent = agent,
                trailCosmetic = trail,
                selectedWeapon = selectedWeapon,
                isAiming = isAiming && !isAimCancelled,
                aimAngleRad = aimAngleRad,
                trajectory = trajectory,
                solutionHintAngleRad = solutionHintAngle,
                precisionGuideActive = precisionGuideActive,
                timeSec = animTimeSec
            )
        }

        // TOP CLEAN MOBILE HUD (statusBarsPadding)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Level & World Indicator
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MidnightNavy.copy(alpha = 0.84f))
                        .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (level.mode == GameMode.CAMPAIGN) "LEVEL ${level.levelId}" else level.mode.displayName.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldenOrange
                        )
                        Text(
                            text = level.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Remaining Targets + Optional Timer + Pause
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (level.timeLimitSeconds > 0) {
                        HudBadge(
                            icon = Icons.Rounded.Timer,
                            text = "${timerSecLeft}s",
                            tint = if (timerSecLeft <= 6) ActionRed else ElectricCyan
                        )
                    }
                    HudBadge(
                        icon = Icons.Rounded.SmartToy,
                        text = "$targetsLeft/${level.enemies.size}",
                        tint = ActionRed
                    )
                    IconButton(
                        onClick = { isPaused = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MidnightNavy.copy(alpha = 0.86f))
                            .border(1.dp, SlateBorder, CircleShape)
                            .testTag("hud_pause_button")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = TextPrimary)
                    }
                }
            }

            // Helpful tactical tip banner for early levels or when user taps Hint
            AnimatedVisibility(visible = showHintToast && outcome == LevelOutcome.PLAYING) {
                Row(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DeepSlate.copy(alpha = 0.90f))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, tint = GoldenOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = level.hintText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Cancel aim indicator when dragging onto the cancel zone
            AnimatedVisibility(visible = isAiming && isAimCancelled) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(ActionRed.copy(alpha = 0.9f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("RELEASE TO CANCEL SHOT", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        // Dynamic mid-battle callout ("CHAIN REACTION!")
        vfx.bannerFlashText?.let { callout ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-110).dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GoldenOrange)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(callout, style = MaterialTheme.typography.headlineLarge, color = MidnightNavy)
            }
        }

        // BOTTOM CLEAN HUD DECK (navigationBarsPadding) — isolated from battlefield pointerInput
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Weapon Selector Row (if multiple blasters unlocked)
            if (level.availableWeapons.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(level.availableWeapons) { weapon ->
                        val active = weapon == selectedWeapon
                        val wCol = weaponAccentColor(weapon)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) wCol else MidnightNavy.copy(alpha = 0.84f))
                                .border(1.5.dp, wCol, RoundedCornerShape(12.dp))
                                .clickable {
                                    soundEngine.playButtonClick()
                                    selectedWeapon = weapon
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                .testTag("weapon_${weapon.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = weapon.displayName,
                                tint = if (active) MidnightNavy else wCol,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = weapon.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MidnightNavy else TextPrimary
                            )
                        }
                    }
                }
            }

            // Primary Ammo + Booster + Quick Actions Deck
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MidnightNavy.copy(alpha = 0.88f))
                    .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Ammo Counter Pills
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GpsFixed, contentDescription = "Shots", tint = GoldenOrange, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$ammoLeft",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (ammoLeft <= 1) ActionRed else GoldenAmberLight
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("SHOTS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }

                // Compact Booster Action Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BoosterMiniBtn(
                        icon = Icons.Rounded.AddCircleOutline,
                        count = profile.boosterExtraShot,
                        tint = GoldenOrange,
                        tag = "booster_extra_shot"
                    ) {
                        onUseBooster(BoosterType.EXTRA_SHOT) {
                            sim.addBonusShot()
                            ammoLeft = sim.ammoRemaining
                            outcome = LevelOutcome.PLAYING
                            resultReported = false
                        }
                    }
                    BoosterMiniBtn(
                        icon = Icons.Rounded.Timeline,
                        count = profile.boosterTrajectory,
                        tint = ElectricCyan,
                        tag = "booster_laser"
                    ) {
                        if (!extendedLaserActive) {
                            onUseBooster(BoosterType.TRAJECTORY_HINT) { extendedLaserActive = true }
                        }
                    }
                    BoosterMiniBtn(
                        icon = Icons.Rounded.Undo,
                        count = profile.boosterRewind,
                        tint = PremiumPurple,
                        enabled = canRewindNow,
                        tag = "booster_rewind"
                    ) {
                        onUseBooster(BoosterType.SHOT_REWIND) {
                            if (sim.rewindLastShot()) {
                                ammoLeft = sim.ammoRemaining
                                targetsLeft = sim.enemies.count { it.alive }
                            }
                        }
                    }
                    BoosterMiniBtn(
                        icon = Icons.Rounded.AcUnit,
                        count = profile.boosterFreeze,
                        tint = Color(0xFF8BE9FD),
                        tag = "booster_freeze"
                    ) {
                        onUseBooster(BoosterType.TIME_FREEZE) { sim.activateGlobalFreeze(8f) }
                    }
                    BoosterMiniBtn(
                        icon = Icons.Rounded.Lightbulb,
                        count = profile.boosterSolution,
                        tint = SuccessEmerald,
                        tag = "booster_hint"
                    ) {
                        if (!solutionHintActive) {
                            onUseBooster(BoosterType.SOLUTION_HINT) {
                                solutionHintActive = true
                                precisionGuideActive = true
                                showHintToast = true
                            }
                        } else {
                            showHintToast = !showHintToast
                        }
                    }
                    // Instant unlimited retry button
                    IconButton(
                        onClick = {
                            soundEngine.playButtonClick()
                            restartNonce++
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(DeepSlate)
                            .testTag("hud_restart_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart Level", tint = TextPrimary)
                    }
                }
            }
        }

        // VICTORY OVERLAY
        AnimatedVisibility(
            visible = outcome == LevelOutcome.VICTORY,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut()
        ) {
            val stars = sim.calculateStars()
            val callout = remember(sim.shotsFired, sim.chainReactionCount, level.difficultyTier) {
                when {
                    level.difficultyTier == DifficultyTier.BOSS_100 -> "LEGENDARY!"
                    sim.chainReactionCount >= 2 -> "CHAIN REACTION!"
                    sim.shotsFired <= 1 -> "PERFECT SHOT!"
                    stars == 3 -> "GENIUS MOVE!"
                    else -> "INCREDIBLE!"
                }
            }
            OutcomeOverlayCard(
                isVictory = true,
                headline = callout,
                subtitle = "Level ${level.levelId} Cleared in ${sim.shotsFired} Shot${if (sim.shotsFired == 1) "" else "s"}",
                stars = stars,
                coinsEarned = lastReward?.coinsEarned ?: 0,
                xpEarned = lastReward?.xpEarned ?: 0,
                primaryLabel = if (level.mode == GameMode.CAMPAIGN && level.levelId >= MAX_CAMPAIGN_LEVEL) "ENDLESS MODE" else "NEXT LEVEL",
                onPrimary = onNextLevel,
                onReplay = { restartNonce++ },
                onMap = onBackToMap
            )
        }

        // DEFEAT OVERLAY (Lightweight, instant retry, optional hint after failures)
        AnimatedVisibility(
            visible = outcome != LevelOutcome.PLAYING && outcome != LevelOutcome.VICTORY,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            val reason = when (outcome) {
                LevelOutcome.DEFEAT_HOSTAGE -> "Friendly Rescue Drone was hit!"
                LevelOutcome.DEFEAT_TIME -> "Security timer expired!"
                else -> "Out of ammunition — ${targetsLeft} rogue bot${if (targetsLeft == 1) "" else "s"} remaining."
            }
            OutcomeOverlayCard(
                isVictory = false,
                headline = "SO CLOSE!",
                subtitle = reason,
                stars = 0,
                coinsEarned = 0,
                xpEarned = 0,
                primaryLabel = "INSTANT RETRY",
                offerHintButton = consecutiveFailures >= 2,
                onOfferHint = {
                    onUseBooster(BoosterType.SOLUTION_HINT) {
                        restartNonce++
                        solutionHintActive = true
                    }
                },
                onPrimary = { restartNonce++ },
                onReplay = { restartNonce++ },
                onMap = onBackToMap
            )
        }

        // PAUSE OVERLAY
        if (isPaused && outcome == LevelOutcome.PLAYING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightNavy.copy(alpha = 0.80f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(DeepSlate)
                        .border(1.5.dp, SlateBorder, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("MISSION PAUSED", style = MaterialTheme.typography.headlineLarge, color = GoldenOrange)
                    Text(level.title, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(
                        onClick = { isPaused = false },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenOrange, contentColor = MidnightNavy),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button")
                    ) {
                        Text("RESUME", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            isPaused = false
                            restartNonce++
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("RESTART LEVEL", color = ElectricCyan)
                    }
                    TextButton(
                        onClick = onBackToMap,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("EXIT TO MAP", color = ActionRed)
                    }
                }
            }
        }
    }
}

private fun dispatchEventAudio(ev: SimEvent, sound: SoundEngine) {
    when (ev) {
        is SimEvent.ShotFired -> sound.playShoot(ev.weapon)
        is SimEvent.Ricochet -> sound.playRicochet()
        is SimEvent.Explosion -> sound.playExplosion()
        is SimEvent.EnemyDamaged -> sound.playRobotHit()
        is SimEvent.EnemyDefeated -> sound.playRobotShutdown()
        is SimEvent.SwitchActivated -> sound.playSwitch()
        is SimEvent.PortalWarp -> sound.playPortal()
        is SimEvent.ElectricArc -> sound.playElectric()
        else -> {}
    }
}

@Composable
private fun HudBadge(icon: ImageVector, text: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MidnightNavy.copy(alpha = 0.84f))
            .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    }
}

@Composable
private fun BoosterMiniBtn(
    icon: ImageVector,
    count: Int,
    tint: Color,
    enabled: Boolean = true,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) DeepSlate else DeepSlate.copy(alpha = 0.4f))
            .border(1.dp, if (enabled) tint.copy(alpha = 0.6f) else SlateBorder, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else TextMuted, modifier = Modifier.size(22.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = TextPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 3.dp, bottom = 1.dp)
        )
    }
}

@Composable
private fun OutcomeOverlayCard(
    isVictory: Boolean,
    headline: String,
    subtitle: String,
    stars: Int,
    coinsEarned: Int,
    xpEarned: Int,
    primaryLabel: String,
    offerHintButton: Boolean = false,
    onOfferHint: () -> Unit = {},
    onPrimary: () -> Unit,
    onReplay: () -> Unit,
    onMap: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy.copy(alpha = 0.78f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 350.dp)
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(listOf(SlateElevated, DeepSlate))
                )
                .border(2.dp, if (isVictory) GoldenOrange else ActionRed, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.displayMedium,
                color = if (isVictory) GoldenOrange else ActionRed,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            if (isVictory) {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Star",
                            tint = if (idx < stars) GoldenOrange else SlateBorder,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RewardPill(Icons.Rounded.MonetizationOn, "+$coinsEarned", GoldenOrange)
                    RewardPill(Icons.Rounded.Bolt, "+$xpEarned XP", ElectricCyan)
                }
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = onPrimary,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isVictory) SuccessEmerald else GoldenOrange,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("outcome_primary_button")
            ) {
                Text(primaryLabel, style = MaterialTheme.typography.headlineLarge)
            }

            if (offerHintButton) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOfferHint,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = GoldenOrange)
                    Spacer(Modifier.width(6.dp))
                    Text("RETRY WITH TACTICAL HINT", color = GoldenOrange)
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                if (isVictory) {
                    TextButton(onClick = onReplay, modifier = Modifier.testTag("outcome_replay_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("REPLAY", color = ElectricCyan)
                    }
                }
                TextButton(onClick = onMap, modifier = Modifier.testTag("outcome_map_button")) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = TextSecondary)
                    Spacer(Modifier.width(4.dp))
                    Text("WORLD MAP", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun RewardPill(icon: ImageVector, label: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MidnightNavy.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = color)
    }
}
