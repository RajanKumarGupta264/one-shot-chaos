package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GameMode
import com.example.game.model.MAX_CAMPAIGN_LEVEL
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OneShotChaosTheme {
                OneShotChaosApp(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}

@Composable
fun OneShotChaosApp(viewModel: GameViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val levelProgressMap by viewModel.levelProgressMap.collectAsStateWithLifecycle()
    val activeLevel by viewModel.activeLevel.collectAsStateWithLifecycle()
    val lastReward by viewModel.lastReward.collectAsStateWithLifecycle()
    val achievementBanner by viewModel.achievementBanner.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val consecutiveFailures by viewModel.consecutiveFailures.collectAsStateWithLifecycle()

    // System back button handling on all secondary screens
    BackHandler(enabled = screen != AppScreen.MainMenu) {
        viewModel.navigateBack()
    }

    Box(modifier = Modifier.fillMaxSize().background(MidnightNavy)) {
        when (val current = screen) {
            AppScreen.MainMenu -> {
                MainMenuScreen(
                    profile = profile,
                    levelProgressMap = levelProgressMap,
                    onPlayClick = { viewModel.playCurrentCampaignLevel() },
                    onMapClick = { viewModel.navigateTo(AppScreen.WorldMap) },
                    onModesClick = { viewModel.navigateTo(AppScreen.GameModes) },
                    onAgentsClick = { viewModel.navigateTo(AppScreen.AgentHangar) },
                    onProfileClick = { viewModel.navigateTo(AppScreen.Profile) },
                    onSettingsClick = { viewModel.navigateTo(AppScreen.Settings) },
                    onDailyRewardClick = { viewModel.claimDailyReward() }
                )
            }
            AppScreen.WorldMap -> {
                WorldMapScreen(
                    profile = profile,
                    levelProgressMap = levelProgressMap,
                    onBack = { viewModel.navigateBack() },
                    onSelectLevel = { levelId -> viewModel.launchLevel(GameMode.CAMPAIGN, levelId) },
                    onClaimChest = { chestId -> viewModel.claimChest(chestId) }
                )
            }
            AppScreen.GameModes -> {
                GameModesScreen(
                    profile = profile,
                    onBack = { viewModel.navigateBack() },
                    onLaunchMode = { mode, stage -> viewModel.launchLevel(mode, stage) }
                )
            }
            AppScreen.AgentHangar -> {
                AgentHangarScreen(
                    profile = profile,
                    onBack = { viewModel.navigateBack() },
                    onSelectAgent = { viewModel.selectOrUnlockAgent(it) },
                    onSelectTrail = { viewModel.selectOrUnlockTrail(it) }
                )
            }
            AppScreen.Profile -> {
                ProfileAndAchievementsScreen(
                    profile = profile,
                    levelProgressMap = levelProgressMap,
                    onBack = { viewModel.navigateBack() }
                )
            }
            AppScreen.Settings -> {
                SettingsScreen(
                    profile = profile,
                    onBack = { viewModel.navigateBack() },
                    onUpdateSettings = { m, mu, s, v, r, g ->
                        viewModel.updateSettings(m, mu, s, v, r, g)
                    },
                    onExportSave = { cb -> viewModel.exportSave(cb) },
                    onImportSave = { json -> viewModel.importSave(json) },
                    onDebugJumpLevel = { lvl -> viewModel.launchLevel(GameMode.CAMPAIGN, lvl) }
                )
            }
            is AppScreen.Gameplay -> {
                val lvl = activeLevel
                if (lvl != null) {
                    GameplayScreen(
                        level = lvl,
                        profile = profile,
                        soundEngine = viewModel.soundEngine,
                        lastReward = lastReward,
                        consecutiveFailures = consecutiveFailures,
                        onShotFired = { viewModel.recordShotFired() },
                        onVictory = { def, stars, shots, rico, chains, portals, grav ->
                            viewModel.recordLevelVictory(def, stars, shots, rico, chains, portals, grav)
                        },
                        onDefeat = { viewModel.recordLevelDefeat() },
                        onNextLevel = {
                            if (current.mode == GameMode.CAMPAIGN && current.stageNumber >= MAX_CAMPAIGN_LEVEL) {
                                viewModel.launchLevel(GameMode.ENDLESS, 1)
                            } else {
                                viewModel.launchLevel(current.mode, current.stageNumber + 1)
                            }
                        },
                        onBackToMap = { viewModel.navigateBack() },
                        onUseBooster = { type, grant -> viewModel.consumeBooster(type, grant) }
                    )
                }
            }
        }

        // Animated Achievement Unlocked Banner Overlay
        AnimatedVisibility(
            visible = achievementBanner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp, start = 18.dp, end = 18.dp)
        ) {
            achievementBanner?.let { ach ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepSlate)
                        .border(2.dp, GoldenOrange, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldenOrange, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("ACHIEVEMENT UNLOCKED!", style = MaterialTheme.typography.labelSmall, color = GoldenOrange)
                        Text("${ach.title} (+${ach.coinReward} Coins)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                }
            }
        }

        // Clean Toast Notification Banner
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 20.dp, end = 20.dp)
        ) {
            toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SlateElevated)
                        .border(1.dp, ElectricCyan, RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(msg, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }
    }
}
