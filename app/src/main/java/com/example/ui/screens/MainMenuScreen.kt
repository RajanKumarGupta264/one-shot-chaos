package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.LevelProgressEntity
import com.example.game.data.PlayerProfileEntity
import com.example.game.data.SaveRepository
import com.example.game.model.AgentAnimState
import com.example.game.model.WeaponType
import com.example.game.progression.GameCatalogs
import com.example.game.render.drawStylizedAgent
import com.example.game.world.WorldCatalog
import com.example.ui.theme.*
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    profile: PlayerProfileEntity,
    levelProgressMap: Map<Int, LevelProgressEntity>,
    onPlayClick: () -> Unit,
    onMapClick: () -> Unit,
    onModesClick: () -> Unit,
    onAgentsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onDailyRewardClick: () -> Unit
) {
    val totalStars = remember(levelProgressMap) { levelProgressMap.values.sumOf { it.stars } }
    val currentLevel = profile.highestUnlockedLevel
    val currentWorld = remember(currentLevel) { WorldCatalog.forLevel(currentLevel) }
    val currentAgent = remember(profile.selectedAgentId) { GameCatalogs.agentById(profile.selectedAgentId) }
    val currentRank = remember(profile.xp) { GameCatalogs.rankForXp(profile.xp) }
    val dailyAvailable = profile.lastDailyRewardDate != SaveRepository.todayDateKey()

    // Smooth continuous time for hero character animation & floating sparks
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            animTime += ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "play_pulse")
    val playScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_scale"
    )

    Box(modifier = Modifier.fillMaxSize().background(MidnightNavy)) {
        // Generated 2.5D Twilight Skyline Hero Art
        Image(
            painter = painterResource(id = R.drawable.img_menu_hero_bg_1796906955600),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Cinematic top/bottom vignette for crisp UI legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MidnightNavy.copy(alpha = 0.72f),
                            MidnightNavy.copy(alpha = 0.18f),
                            MidnightNavy.copy(alpha = 0.45f),
                            MidnightNavy.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // Floating hero particles & animated Agent Zero center stage
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle floating golden/cyan tactical sparks
            for (i in 0 until 20) {
                val px = ((i * 97f + animTime * (14f + i % 5 * 5f)) % size.width)
                val py = ((i * 151f - animTime * (18f + i % 4 * 6f)) % size.height + size.height) % size.height
                val col = if (i % 2 == 0) GoldenOrange else ElectricCyan
                drawCircle(col.copy(alpha = 0.28f), radius = (2.5f + i % 4).dp.toPx(), center = Offset(px, py))
            }

            // Glowing hero platform halo
            val heroCenter = Offset(size.width * 0.5f, size.height * 0.50f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricCyan.copy(alpha = 0.25f), Color.Transparent),
                    center = heroCenter,
                    radius = 120.dp.toPx()
                ),
                radius = 120.dp.toPx(),
                center = heroCenter
            )

            // Stylized Animated Secret Agent Hero Pose
            val heroAim = -0.22f + sin(animTime * 1.4f) * 0.12f
            drawStylizedAgent(
                center = heroCenter,
                scale = (size.minDimension / 210f).coerceIn(1.5f, 2.7f),
                agent = currentAgent,
                aimAngleRad = heroAim,
                weapon = WeaponType.RICOCHET,
                animState = AgentAnimState.IDLE,
                timeSec = animTime
            )
        }

        // Foreground HUD & Action Controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // TOP BAR: Profile Badge + Coins + Stars + Settings
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Rank & Profile Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(DeepSlate.copy(alpha = 0.88f))
                        .border(1.5.dp, Color(currentRank.badgeHex).copy(alpha = 0.65f), RoundedCornerShape(50))
                        .clickable(onClick = onProfileClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("menu_profile_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MilitaryTech,
                        contentDescription = "Player Rank",
                        tint = Color(currentRank.badgeHex),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = currentRank.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }

                // Currencies + Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyChip(
                        icon = Icons.Rounded.MonetizationOn,
                        value = "${profile.coins}",
                        tint = GoldenOrange,
                        tag = "menu_coins"
                    )
                    CurrencyChip(
                        icon = Icons.Rounded.Star,
                        value = "$totalStars",
                        tint = ElectricCyan,
                        tag = "menu_stars"
                    )
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DeepSlate.copy(alpha = 0.88f))
                            .border(1.dp, SlateBorder, CircleShape)
                            .testTag("menu_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = TextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ORIGINAL GAME LOGO
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(ActionRed.copy(alpha = 0.22f), GoldenOrange.copy(alpha = 0.26f), ElectricCyan.copy(alpha = 0.22f))
                            )
                        )
                        .border(1.dp, GoldenOrange.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "WORLD ${currentWorld.worldIndex} • ${currentWorld.name.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldenAmberLight
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ONE SHOT",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "CHAOS",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                    color = GoldenOrange,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(y = (-8).dp)
                )
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(y = (-6).dp)
                )
            }

            Spacer(Modifier.weight(1f))

            // Daily Drop floating pill (above Play button)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (dailyAvailable) SuccessEmerald.copy(alpha = 0.22f)
                        else DeepSlate.copy(alpha = 0.78f)
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (dailyAvailable) SuccessEmerald else SlateBorder,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable(onClick = onDailyRewardClick)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
                    .testTag("menu_daily_reward"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = "Daily Reward",
                    tint = if (dailyAvailable) SuccessEmerald else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (dailyAvailable) "CLAIM DAILY SUPPLY DROP (+120)" else "DAILY DROP CLAIMED",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (dailyAvailable) SuccessEmerald else TextSecondary
                )
            }

            Spacer(Modifier.height(14.dp))

            // PRIMARY FOCUS CTA: LARGE ANIMATED PLAY BUTTON
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .scale(playScale)
                    .height(68.dp)
                    .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = GoldenOrange, spotColor = GoldenOrange)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(GoldenAmberLight, GoldenOrange, GoldenOrangeDark)
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onPlayClick)
                    .testTag("menu_play_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MidnightNavy,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "PLAY LEVEL $currentLevel",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MidnightNavy
                        )
                        Text(
                            text = "10,000-LEVEL CAMPAIGN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MidnightNavy.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // CLEAN BOTTOM NAVIGATION DOCK
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(DeepSlate.copy(alpha = 0.90f))
                    .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MenuDockItem(Icons.Rounded.Map, "MAP", ElectricCyan, "dock_map", onMapClick)
                MenuDockItem(Icons.Rounded.SportsEsports, "MODES", ActionRed, "dock_modes", onModesClick)
                MenuDockItem(Icons.Rounded.Groups, "AGENTS", PremiumPurple, "dock_agents", onAgentsClick)
                MenuDockItem(Icons.Rounded.EmojiEvents, "PROFILE", GoldenOrange, "dock_profile", onProfileClick)
            }
        }
    }
}

@Composable
private fun CurrencyChip(icon: ImageVector, value: String, tint: Color, tag: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(DeepSlate.copy(alpha = 0.88f))
            .border(1.dp, SlateBorder, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

@Composable
private fun MenuDockItem(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 68.dp, minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}
