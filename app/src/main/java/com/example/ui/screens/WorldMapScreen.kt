package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.data.LevelProgressEntity
import com.example.game.data.PlayerProfileEntity
import com.example.game.level.DifficultyEngine
import com.example.game.model.DifficultyTier
import com.example.game.model.LEVELS_PER_WORLD
import com.example.game.model.MAX_CAMPAIGN_LEVEL
import com.example.game.model.TOTAL_WORLDS
import com.example.game.world.WorldCatalog
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun WorldMapScreen(
    profile: PlayerProfileEntity,
    levelProgressMap: Map<Int, LevelProgressEntity>,
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit,
    onClaimChest: (Int) -> Unit
) {
    val latestWorld = remember(profile.highestUnlockedLevel) {
        ((profile.highestUnlockedLevel - 1) / LEVELS_PER_WORLD) + 1
    }
    var selectedWorldIndex by remember { mutableIntStateOf(latestWorld.coerceIn(1, TOTAL_WORLDS)) }
    var showWorldPicker by remember { mutableStateOf(false) }

    val worldTheme = remember(selectedWorldIndex) { WorldCatalog.forWorld(selectedWorldIndex) }
    val worldStartLevel = (selectedWorldIndex - 1) * LEVELS_PER_WORLD + 1
    val worldEndLevel = selectedWorldIndex * LEVELS_PER_WORLD
    val levelsInWorld = remember(selectedWorldIndex) { (worldStartLevel..worldEndLevel).toList() }

    val claimedChests = remember(profile.claimedChestsCsv) {
        profile.claimedChestsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Automatically scroll to the player's latest unlocked level when opening the world
    LaunchedEffect(selectedWorldIndex, profile.highestUnlockedLevel) {
        if (profile.highestUnlockedLevel in worldStartLevel..worldEndLevel) {
            val targetIdx = (profile.highestUnlockedLevel - worldStartLevel - 2).coerceAtLeast(0)
            listState.scrollToItem(targetIdx)
        } else {
            listState.scrollToItem(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(worldTheme.skyTopHex), Color(worldTheme.skyBottomHex), MidnightNavy)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top World Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepSlate.copy(alpha = 0.85f))
                        .testTag("map_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DeepSlate.copy(alpha = 0.86f))
                        .border(1.5.dp, Color(worldTheme.platformAccentHex).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .clickable { showWorldPicker = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("map_world_selector"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "WORLD ${worldTheme.worldIndex} / $TOTAL_WORLDS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(worldTheme.platformAccentHex)
                        )
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Choose World",
                            tint = Color(worldTheme.platformAccentHex),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = worldTheme.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Levels $worldStartLevel – $worldEndLevel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = {
                        selectedWorldIndex = latestWorld
                        coroutineScope.launch {
                            val idx = (profile.highestUnlockedLevel - ((latestWorld - 1) * 100 + 1) - 2).coerceAtLeast(0)
                            listState.animateScrollToItem(idx)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(GoldenOrange)
                        .testTag("map_jump_current")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "Jump to Current Level", tint = MidnightNavy)
                }
            }

            // World Quick Switcher Strip (Prev / World Banner / Next)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = { if (selectedWorldIndex > 1) selectedWorldIndex-- },
                    enabled = selectedWorldIndex > 1,
                    modifier = Modifier.testTag("map_prev_world")
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = if (selectedWorldIndex > 1) ElectricCyan else TextMuted)
                    Text("Prev World", color = if (selectedWorldIndex > 1) ElectricCyan else TextMuted)
                }

                val worldStars = remember(levelProgressMap, selectedWorldIndex) {
                    (worldStartLevel..worldEndLevel).sumOf { levelProgressMap[it]?.stars ?: 0 }
                }
                Text(
                    text = "★ $worldStars / 300",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldenAmberLight
                )

                TextButton(
                    onClick = { if (selectedWorldIndex < TOTAL_WORLDS) selectedWorldIndex++ },
                    enabled = selectedWorldIndex < TOTAL_WORLDS,
                    modifier = Modifier.testTag("map_next_world")
                ) {
                    Text("Next World", color = if (selectedWorldIndex < TOTAL_WORLDS) ElectricCyan else TextMuted)
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = if (selectedWorldIndex < TOTAL_WORLDS) ElectricCyan else TextMuted)
                }
            }

            // Virtualized Winding Path of 100 Levels in Active World (10,000 total across 100 worlds)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 18.dp, horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items(levelsInWorld, key = { it }) { levelId ->
                    val indexInWorld = levelId - worldStartLevel
                    val progress = levelProgressMap[levelId]
                    val isUnlocked = levelId <= profile.highestUnlockedLevel
                    val isCurrent = levelId == profile.highestUnlockedLevel
                    val tier = remember(levelId) { DifficultyEngine.classifyTier(levelId) }
                    val hasChest = levelId % 25 == 0
                    val chestClaimed = levelId.toString() in claimedChests

                    WindingLevelNodeRow(
                        levelId = levelId,
                        indexInWorld = indexInWorld,
                        tier = tier,
                        stars = progress?.stars ?: 0,
                        completed = progress?.completed == true,
                        unlocked = isUnlocked,
                        isCurrent = isCurrent,
                        hasChest = hasChest,
                        chestClaimed = chestClaimed,
                        accentColor = Color(worldTheme.platformAccentHex),
                        onNodeClick = { if (isUnlocked) onSelectLevel(levelId) },
                        onChestClick = { onClaimChest(levelId) }
                    )
                }
            }
        }

        // World Selector Modal Sheet (Jump to any of the 100 Worlds!)
        if (showWorldPicker) {
            AlertDialog(
                onDismissRequest = { showWorldPicker = false },
                containerColor = DeepSlate,
                title = {
                    Text(
                        "SELECT WORLD (1–100)",
                        style = MaterialTheme.typography.headlineLarge,
                        color = GoldenOrange
                    )
                },
                text = {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(WorldCatalog.allWorlds, key = { it.worldIndex }) { w ->
                            val start = (w.worldIndex - 1) * 100 + 1
                            val end = w.worldIndex * 100
                            val unlockedWorld = profile.highestUnlockedLevel >= start
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (w.worldIndex == selectedWorldIndex) SlateElevated
                                        else MidnightNavy.copy(alpha = 0.7f)
                                    )
                                    .border(
                                        1.dp,
                                        if (w.worldIndex == selectedWorldIndex) Color(w.platformAccentHex) else SlateBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedWorldIndex = w.worldIndex
                                        showWorldPicker = false
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "World ${w.worldIndex}: ${w.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (unlockedWorld) TextPrimary else TextMuted
                                    )
                                    Text(
                                        "Levels $start–$end • Boss: ${w.bossName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (unlockedWorld) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (unlockedWorld) SuccessEmerald else TextMuted
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showWorldPicker = false }) {
                        Text("CLOSE", color = ElectricCyan)
                    }
                }
            )
        }
    }
}

@Composable
private fun WindingLevelNodeRow(
    levelId: Int,
    indexInWorld: Int,
    tier: DifficultyTier,
    stars: Int,
    completed: Boolean,
    unlocked: Boolean,
    isCurrent: Boolean,
    hasChest: Boolean,
    chestClaimed: Boolean,
    accentColor: Color,
    onNodeClick: () -> Unit,
    onChestClick: () -> Unit
) {
    // Smooth winding horizontal fraction (-0.34 .. +0.34)
    val currBias = sin(indexInWorld * 0.72f) * 0.34f
    val nextBias = sin((indexInWorld + 1) * 0.72f) * 0.34f

    val nodeColor = when {
        !unlocked -> Color(0xFF283446)
        tier == DifficultyTier.BOSS_100 -> ActionRed
        tier == DifficultyTier.SUPER_HARD_50 -> PremiumPurple
        tier == DifficultyTier.HARD_25 -> Color(0xFFFF7A33)
        tier == DifficultyTier.SPECIAL_10 -> ElectricCyan
        completed -> SuccessEmerald
        else -> GoldenOrange
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        // Winding dashed path connector to next node
        Canvas(modifier = Modifier.fillMaxSize()) {
            val startX = size.width * (0.5f + currBias)
            val endX = size.width * (0.5f + nextBias)
            drawLine(
                color = if (unlocked) accentColor.copy(alpha = 0.55f) else SlateBorder.copy(alpha = 0.45f),
                start = Offset(startX, size.height * 0.45f),
                end = Offset(endX, size.height * 1.45f),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))
            )
        }

        // Level Node positioned along the sine path
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val centerX = maxWidth * (0.5f + currBias)
            val nodeSize = if (tier == DifficultyTier.BOSS_100 || isCurrent) 64.dp else 56.dp

            Row(
                modifier = Modifier
                    .offset(x = (centerX - nodeSize / 2).coerceIn(8.dp, maxWidth - nodeSize - 8.dp), y = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(nodeSize)
                            .clip(CircleShape)
                            .background(nodeColor)
                            .border(
                                width = if (isCurrent) 3.5.dp else 2.dp,
                                color = if (isCurrent) Color.White else MidnightNavy,
                                shape = CircleShape
                            )
                            .clickable(enabled = unlocked, onClick = onNodeClick)
                            .testTag("map_level_node_$levelId"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!unlocked) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = TextMuted, modifier = Modifier.size(16.dp))
                                Text("$levelId", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (tier == DifficultyTier.BOSS_100) {
                                    Icon(Icons.Rounded.Warning, contentDescription = "Boss", tint = Color.White, modifier = Modifier.size(16.dp))
                                } else if (isCurrent) {
                                    Icon(Icons.Rounded.PersonPinCircle, contentDescription = "Current", tint = MidnightNavy, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "$levelId",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (tier == DifficultyTier.BOSS_100 || tier == DifficultyTier.SUPER_HARD_50) Color.White else MidnightNavy
                                )
                            }
                        }
                    }

                    // 3-Star rating or Milestone tag
                    if (completed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (idx < stars) GoldenOrange else SlateBorder,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    } else if (tier != DifficultyTier.NORMAL) {
                        Text(
                            text = tier.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = nodeColor
                        )
                    }
                }

                // Claimable Milestone Treasure Chest every 25 levels!
                if (hasChest) {
                    Spacer(Modifier.width(10.dp))
                    val canClaim = unlocked && completed && !chestClaimed
                    IconButton(
                        onClick = onChestClick,
                        enabled = canClaim,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    chestClaimed -> DeepSlate.copy(alpha = 0.6f)
                                    canClaim -> GoldenOrange
                                    else -> DeepSlate.copy(alpha = 0.85f)
                                }
                            )
                            .border(1.5.dp, if (canClaim) Color.White else SlateBorder, RoundedCornerShape(14.dp))
                            .testTag("map_chest_$levelId")
                    ) {
                        Icon(
                            imageVector = if (chestClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.Inventory2,
                            contentDescription = "Treasure Chest",
                            tint = if (canClaim) MidnightNavy else if (chestClaimed) SuccessEmerald else GoldenOrange
                        )
                    }
                }
            }
        }
    }
}
