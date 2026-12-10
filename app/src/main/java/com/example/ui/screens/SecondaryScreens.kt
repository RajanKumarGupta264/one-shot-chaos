package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.game.data.LevelProgressEntity
import com.example.game.data.PlayerProfileEntity
import com.example.game.model.*
import com.example.game.progression.GameCatalogs
import com.example.game.render.drawStylizedAgent
import com.example.ui.theme.*
import kotlin.math.sin

@Composable
private fun ScreenTopHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(DeepSlate)
                .testTag("screen_back_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.headlineLarge, color = GoldenOrange)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
fun GameModesScreen(
    profile: PlayerProfileEntity,
    onBack: () -> Unit,
    onLaunchMode: (GameMode, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopHeader("GAME MODES", "8 tactical challenge modes — 100% playable offline", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Banner for Boss & Special Operations
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.5.dp, GoldenOrange.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .clickable { onLaunchMode(GameMode.DAILY_CHALLENGE, 1) }
                        .testTag("mode_card_daily_hero")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_boss_banner_1796906963222),
                        contentDescription = "Daily Operation Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(MidnightNavy.copy(alpha = 0.92f), Color.Transparent)))
                            .padding(18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column {
                            Text("FEATURED OPERATION", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            Spacer(Modifier.height(4.dp))
                            Text("DAILY CHALLENGE", style = MaterialTheme.typography.headlineLarge, color = GoldenOrange)
                            Text("Fresh puzzle seeded for today • +150 Coins", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }

            val modes = listOf(
                Triple(GameMode.ONE_SHOT, Icons.Rounded.GpsFixed, ActionRed),
                Triple(GameMode.RESCUE, Icons.Rounded.HealthAndSafety, SuccessEmerald),
                Triple(GameMode.TIME_ATTACK, Icons.Rounded.Timer, GoldenOrange),
                Triple(GameMode.BOSS_RUSH, Icons.Rounded.Whatshot, ActionRed),
                Triple(GameMode.ENDLESS, Icons.Rounded.AllInclusive, PremiumPurple),
                Triple(GameMode.TRAINING, Icons.Rounded.School, ElectricCyan)
            )
            items(modes) { (mode, icon, accent) ->
                val startStage = when (mode) {
                    GameMode.ENDLESS -> (profile.endlessBestStage + 1).coerceAtLeast(1)
                    GameMode.BOSS_RUSH -> (profile.bossVictories + 1).coerceIn(1, TOTAL_WORLDS)
                    else -> 1
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepSlate)
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .clickable { onLaunchMode(mode, startStage) }
                        .padding(16.dp)
                        .testTag("mode_card_${mode.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mode.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(mode.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Icon(Icons.Rounded.PlayCircle, contentDescription = "Play", tint = accent, modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}

@Composable
fun AgentHangarScreen(
    profile: PlayerProfileEntity,
    onBack: () -> Unit,
    onSelectAgent: (String) -> Unit,
    onSelectTrail: (String) -> Unit
) {
    val ownedAgents = remember(profile.unlockedAgentsCsv) {
        profile.unlockedAgentsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    val ownedTrails = remember(profile.unlockedTrailsCsv) {
        profile.unlockedTrailsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    val selectedAgent = remember(profile.selectedAgentId) { GameCatalogs.agentById(profile.selectedAgentId) }

    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            animTime += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopHeader("AGENT HANGAR", "Coins: ${profile.coins} • 11 Secret Agents & 6 Trails", onBack)

        // Live Animated Preview Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(SlateElevated, MidnightDeep)))
                .border(1.5.dp, Color(selectedAgent.accentHex).copy(alpha = 0.6f), RoundedCornerShape(22.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.28f, size.height * 0.56f)
                drawStylizedAgent(
                    center = center,
                    scale = 1.9f,
                    agent = selectedAgent,
                    aimAngleRad = -0.15f + sin(animTime * 1.8f) * 0.1f,
                    weapon = WeaponType.RICOCHET,
                    animState = AgentAnimState.IDLE,
                    timeSec = animTime
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.56f)
                    .padding(16.dp)
            ) {
                Text("DEPLOYED AGENT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Text(selectedAgent.name, style = MaterialTheme.typography.headlineLarge, color = GoldenOrange)
                Text(selectedAgent.title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(selectedAgent.specialtyTag, style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("SECRET AGENTS (11)", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
            }
            items(GameCatalogs.agents, key = { it.id }) { agent ->
                val isOwned = agent.id in ownedAgents
                val isEquipped = agent.id == profile.selectedAgentId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isEquipped) SlateElevated else DeepSlate)
                        .border(1.5.dp, if (isEquipped) GoldenOrange else SlateBorder, RoundedCornerShape(16.dp))
                        .clickable { onSelectAgent(agent.id) }
                        .padding(14.dp)
                        .testTag("agent_item_${agent.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(agent.suitHex))
                                .border(2.5.dp, Color(agent.accentHex), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp, 8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(agent.visorHex))
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(agent.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${agent.title} • ${agent.specialtyTag}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }

                    val badgeText = when {
                        isEquipped -> "ACTIVE"
                        isOwned -> "EQUIP"
                        else -> "${agent.coinCost} 🪙"
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isEquipped) SuccessEmerald else if (isOwned) ElectricCyan else GoldenOrange)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(badgeText, style = MaterialTheme.typography.labelMedium, color = MidnightNavy)
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("COSMETIC PROJECTILE TRAILS", style = MaterialTheme.typography.titleMedium, color = PremiumPurple)
            }
            items(GameCatalogs.trails, key = { it.id }) { trail ->
                val owned = trail.id in ownedTrails
                val equipped = trail.id == profile.selectedTrailId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DeepSlate)
                        .border(1.dp, if (equipped) Color(trail.primaryHex) else SlateBorder, RoundedCornerShape(16.dp))
                        .clickable { onSelectTrail(trail.id) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp, 14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(Color(trail.primaryHex), Color(trail.secondaryHex))))
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(trail.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = if (equipped) "EQUIPPED" else if (owned) "SELECT" else "${trail.coinCost} Coins",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (equipped) SuccessEmerald else GoldenOrange
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileAndAchievementsScreen(
    profile: PlayerProfileEntity,
    levelProgressMap: Map<Int, LevelProgressEntity>,
    onBack: () -> Unit
) {
    val rank = remember(profile.xp) { GameCatalogs.rankForXp(profile.xp) }
    val nextRank = remember(profile.xp) { GameCatalogs.nextRankForXp(profile.xp) }
    val completedCount = remember(levelProgressMap) { levelProgressMap.values.count { it.completed } }
    val totalStars = remember(levelProgressMap) { levelProgressMap.values.sumOf { it.stars } }
    val unlockedSet = remember(profile.unlockedAchievementsCsv) {
        profile.unlockedAchievementsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    val currentWorld = ((profile.highestUnlockedLevel - 1) / 100) + 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopHeader("AGENT DOSSIER", "${unlockedSet.size} / ${GameCatalogs.achievements.size} Achievements Unlocked", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Rank Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(DeepSlate)
                        .border(1.5.dp, Color(rank.badgeHex), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = Color(rank.badgeHex), modifier = Modifier.size(36.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(rank.name.uppercase(), style = MaterialTheme.typography.headlineLarge, color = Color(rank.badgeHex))
                            Text("${profile.xp} XP" + (nextRank?.let { " / ${it.minXp} XP to ${it.name}" } ?: " (MAX RANK)"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    if (nextRank != null) {
                        Spacer(Modifier.height(10.dp))
                        val progress = ((profile.xp - rank.minXp).toFloat() / (nextRank.minXp - rank.minXp).coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                            color = Color(rank.badgeHex),
                            trackColor = MidnightNavy
                        )
                    }
                }
            }

            // Real Tracked Statistics Grid
            item {
                val playMins = profile.totalPlayTimeSeconds / 60L
                val stats = listOf(
                    "Levels Cleared" to "$completedCount / 10,000",
                    "Highest Level" to "${profile.highestUnlockedLevel}",
                    "Current World" to "World $currentWorld / 100",
                    "Total Stars" to "$totalStars ★",
                    "Total Shots" to "${profile.totalShotsFired}",
                    "Perfect 1-Shots" to "${profile.perfectShotCompletions}",
                    "Boss Victories" to "${profile.bossVictories}",
                    "Daily Ops Done" to "${profile.dailyCompletions}",
                    "Total Retries" to "${profile.totalRetries}",
                    "Play Time" to "${playMins}m ${profile.totalPlayTimeSeconds % 60}s"
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepSlate)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("FIELD STATISTICS", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    stats.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { (k, v) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MidnightNavy.copy(alpha = 0.7f))
                                        .padding(10.dp)
                                ) {
                                    Text(k, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(v, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("ACHIEVEMENTS (${GameCatalogs.achievements.size})", style = MaterialTheme.typography.titleMedium, color = GoldenOrange)
            }

            items(GameCatalogs.achievements, key = { it.id }) { ach ->
                val done = ach.id in unlockedSet
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (done) SlateElevated else DeepSlate.copy(alpha = 0.72f))
                        .border(1.dp, if (done) SuccessEmerald else SlateBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (done) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (done) GoldenOrange else TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!done && ach.hidden) "Hidden Achievement" else ach.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (done) TextPrimary else TextSecondary
                        )
                        Text(
                            text = if (!done && ach.hidden) "Keep exploring to discover this milestone." else ach.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    Text("+${ach.coinReward}", style = MaterialTheme.typography.labelMedium, color = if (done) SuccessEmerald else GoldenOrange)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    profile: PlayerProfileEntity,
    onBack: () -> Unit,
    onUpdateSettings: (Float?, Float?, Float?, Boolean?, Boolean?, GraphicsQuality?) -> Unit,
    onExportSave: ((String) -> Unit) -> Unit,
    onImportSave: (String) -> Unit,
    onDebugJumpLevel: (Int) -> Unit
) {
    var saveDialogJson by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var debugLevelText by remember { mutableStateOf("${profile.highestUnlockedLevel}") }
    val currentQuality = runCatching { GraphicsQuality.valueOf(profile.graphicsQuality) }.getOrDefault(GraphicsQuality.HIGH)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopHeader("SETTINGS", "Audio, graphics, accessibility & local save backup", onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Audio Controls
            SettingsCard("AUDIO & HAPTICS") {
                VolumeSliderRow("Master Volume", profile.masterVolume) { onUpdateSettings(it, null, null, null, null, null) }
                VolumeSliderRow("Music Volume", profile.musicVolume) { onUpdateSettings(null, it, null, null, null, null) }
                VolumeSliderRow("SFX Volume", profile.sfxVolume) { onUpdateSettings(null, null, it, null, null, null) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Vibration Feedback", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Switch(
                        checked = profile.vibrationEnabled,
                        onCheckedChange = { onUpdateSettings(null, null, null, it, null, null) }
                    )
                }
            }

            // Graphics & Accessibility
            SettingsCard("GRAPHICS & ACCESSIBILITY") {
                Text("Graphics Quality", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        val active = q == currentQuality
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) GoldenOrange else MidnightNavy)
                                .clickable { onUpdateSettings(null, null, null, null, null, q) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(q.label, style = MaterialTheme.typography.labelMedium, color = if (active) MidnightNavy else TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reduced Motion", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Text("Disables camera shake and slow-mo flashes", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Switch(
                        checked = profile.reducedMotion,
                        onCheckedChange = { onUpdateSettings(null, null, null, null, it, null) }
                    )
                }
            }

            // Local Save Backup Export / Import
            SettingsCard("OFFLINE SAVE DATA") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onExportSave { json -> saveDialogJson = json } },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightNavy),
                        modifier = Modifier.weight(1f).testTag("settings_export_save")
                    ) {
                        Text("EXPORT JSON")
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.weight(1f).testTag("settings_import_save")
                    ) {
                        Text("IMPORT JSON", color = GoldenOrange)
                    }
                }
            }

            // Development-only QA Level Jump (hidden in release builds!)
            if (BuildConfig.DEBUG) {
                SettingsCard("QA DEBUG LEVEL JUMP (DEBUG BUILD ONLY)") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = debugLevelText,
                            onValueChange = { debugLevelText = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Level (1–10000)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val target = debugLevelText.toIntOrNull()?.coerceIn(1, MAX_CAMPAIGN_LEVEL) ?: 1
                                onDebugJumpLevel(target)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PremiumPurple)
                        ) {
                            Text("JUMP")
                        }
                    }
                }
            }
        }
    }

    saveDialogJson?.let { json ->
        AlertDialog(
            onDismissRequest = { saveDialogJson = null },
            containerColor = DeepSlate,
            title = { Text("Exported Save JSON", color = ElectricCyan) },
            text = {
                OutlinedTextField(
                    value = json,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { saveDialogJson = null }) { Text("DONE", color = GoldenOrange) }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = DeepSlate,
            title = { Text("Restore Save JSON", color = GoldenOrange) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("Paste exported JSON here") },
                    modifier = Modifier.fillMaxWidth().height(200.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onImportSave(importText)
                    showImportDialog = false
                }) { Text("RESTORE", color = SuccessEmerald) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("CANCEL", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DeepSlate)
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun VolumeSliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = GoldenOrange)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            colors = SliderDefaults.colors(thumbColor = GoldenOrange, activeTrackColor = GoldenOrange)
        )
    }
}
