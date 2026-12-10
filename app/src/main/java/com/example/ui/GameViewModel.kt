package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundEngine
import com.example.game.data.*
import com.example.game.level.LevelGenerator
import com.example.game.model.*
import com.example.game.progression.AchievementDef
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object MainMenu : AppScreen
    data object WorldMap : AppScreen
    data object GameModes : AppScreen
    data object AgentHangar : AppScreen
    data object Profile : AppScreen
    data object Settings : AppScreen
    data class Gameplay(val mode: GameMode, val stageNumber: Int) : AppScreen
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val database = GameDatabase.getInstance(application)
    val repository = SaveRepository(database.gameDao())
    val soundEngine = SoundEngine(application)
    val monetization: MonetizationService = OfflineDisabledMonetizationService()

    private val _screen = MutableStateFlow<AppScreen>(AppScreen.MainMenu)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val levelProgressMap: StateFlow<Map<Int, LevelProgressEntity>> = repository.levelProgressMapFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _activeLevel = MutableStateFlow<LevelDefinition?>(null)
    val activeLevel: StateFlow<LevelDefinition?> = _activeLevel.asStateFlow()

    private val _lastReward = MutableStateFlow<CompletionRewardResult?>(null)
    val lastReward: StateFlow<CompletionRewardResult?> = _lastReward.asStateFlow()

    private val _achievementBanner = MutableStateFlow<AchievementDef?>(null)
    val achievementBanner: StateFlow<AchievementDef?> = _achievementBanner.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _consecutiveFailures = MutableStateFlow(0)
    val consecutiveFailures: StateFlow<Int> = _consecutiveFailures.asStateFlow()

    private var sessionStartMs: Long = System.currentTimeMillis()
    private var audioUnlocked = false

    init {
        viewModelScope.launch {
            val initProfile = repository.ensureInitialized()
            applyAudioSettings(initProfile)
        }
        viewModelScope.launch {
            profile.collect { p -> applyAudioSettings(p) }
        }
    }

    private fun applyAudioSettings(p: PlayerProfileEntity) {
        soundEngine.masterVolume = p.masterVolume
        soundEngine.musicVolume = p.musicVolume
        soundEngine.sfxVolume = p.sfxVolume
        soundEngine.vibrationEnabled = p.vibrationEnabled
    }

    fun onFirstUserInteraction() {
        if (!audioUnlocked) {
            audioUnlocked = true
            soundEngine.startMusicIfAllowed()
        }
    }

    fun onAppPaused() {
        soundEngine.pauseMusic()
        val elapsedSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceIn(0L, 3600L)
        sessionStartMs = System.currentTimeMillis()
        if (elapsedSec > 0L) {
            viewModelScope.launch { repository.addPlayTimeSeconds(elapsedSec) }
        }
    }

    fun onAppResumed() {
        sessionStartMs = System.currentTimeMillis()
        if (audioUnlocked) {
            soundEngine.startMusicIfAllowed()
        }
    }

    fun navigateTo(target: AppScreen) {
        onFirstUserInteraction()
        soundEngine.playButtonClick()
        _screen.value = target
    }

    fun navigateBack() {
        soundEngine.playButtonClick()
        _screen.value = when (_screen.value) {
            is AppScreen.Gameplay -> {
                val cur = _screen.value as AppScreen.Gameplay
                if (cur.mode == GameMode.CAMPAIGN) AppScreen.WorldMap else AppScreen.GameModes
            }
            AppScreen.MainMenu -> AppScreen.MainMenu
            else -> AppScreen.MainMenu
        }
    }

    fun launchLevel(mode: GameMode, stageNumber: Int) {
        onFirstUserInteraction()
        soundEngine.playButtonClick()
        _lastReward.value = null
        _consecutiveFailures.value = 0
        val level = LevelGenerator.getModeLevel(mode, stageNumber)
        _activeLevel.value = level
        _screen.value = AppScreen.Gameplay(mode, stageNumber)
    }

    fun playCurrentCampaignLevel() {
        val nextLevel = profile.value.highestUnlockedLevel.coerceIn(1, MAX_CAMPAIGN_LEVEL)
        launchLevel(GameMode.CAMPAIGN, nextLevel)
    }

    fun recordShotFired() {
        viewModelScope.launch { repository.recordShotFired() }
    }

    fun recordLevelDefeat() {
        _consecutiveFailures.value = _consecutiveFailures.value + 1
        soundEngine.playDefeat()
        viewModelScope.launch { repository.recordRetry() }
    }

    fun recordLevelVictory(
        level: LevelDefinition,
        stars: Int,
        shotsUsed: Int,
        ricochets: Int,
        chains: Int,
        portals: Int,
        gravityFlips: Int
    ) {
        _consecutiveFailures.value = 0
        soundEngine.playVictory()
        viewModelScope.launch {
            val reward = repository.recordLevelVictory(
                level = level,
                starsEarned = stars,
                shotsUsed = shotsUsed,
                ricochets = ricochets,
                chains = chains,
                portals = portals,
                gravityFlips = gravityFlips
            )
            _lastReward.value = reward
            if (reward.newlyUnlockedAchievements.isNotEmpty()) {
                showAchievementSequence(reward.newlyUnlockedAchievements)
            }
        }
    }

    private fun showAchievementSequence(list: List<AchievementDef>) {
        viewModelScope.launch {
            for (ach in list) {
                _achievementBanner.value = ach
                soundEngine.playCoin()
                delay(2800L)
            }
            _achievementBanner.value = null
        }
    }

    fun claimDailyReward() {
        onFirstUserInteraction()
        viewModelScope.launch {
            val (claimed, coins) = repository.claimDailyLoginReward()
            if (claimed) {
                soundEngine.playCoin()
                showToast("Daily Drop Claimed: +$coins Coins & +1 Extra Shot!")
            } else {
                showToast("Today's Daily Drop is already claimed. Come back tomorrow!")
            }
        }
    }

    fun claimChest(chestLevelId: Int) {
        viewModelScope.launch {
            val reward = repository.claimMilestoneChest(chestLevelId)
            if (reward > 0) {
                soundEngine.playCoin()
                showToast("Milestone Chest Opened: +$reward Coins & +1 Tactical Hint!")
            }
        }
    }

    fun selectOrUnlockAgent(agentId: String) {
        soundEngine.playButtonClick()
        viewModelScope.launch {
            val ok = repository.unlockOrSelectAgent(agentId)
            if (ok) {
                soundEngine.playCoin()
                showToast("Agent Ready for Deployment!")
            } else {
                showToast("Not enough coins yet — complete more missions!")
            }
        }
    }

    fun selectOrUnlockTrail(trailId: String) {
        soundEngine.playButtonClick()
        viewModelScope.launch {
            val ok = repository.unlockOrSelectTrail(trailId)
            if (ok) {
                soundEngine.playCoin()
                showToast("Projectile Trail Equipped!")
            } else {
                showToast("Not enough coins to unlock this trail.")
            }
        }
    }

    fun consumeBooster(type: BoosterType, onGranted: () -> Unit) {
        viewModelScope.launch {
            val ok = repository.consumeBooster(type)
            if (ok) {
                soundEngine.playSwitch()
                onGranted()
            } else {
                val bought = repository.buyBooster(type)
                if (bought && repository.consumeBooster(type)) {
                    soundEngine.playCoin()
                    onGranted()
                } else {
                    showToast("Need ${type.coinCost} coins for ${type.displayName}!")
                }
            }
        }
    }

    fun updateSettings(
        masterVolume: Float? = null,
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        vibrationEnabled: Boolean? = null,
        reducedMotion: Boolean? = null,
        graphicsQuality: GraphicsQuality? = null
    ) {
        viewModelScope.launch {
            repository.updateSettings(
                masterVolume, musicVolume, sfxVolume,
                vibrationEnabled, reducedMotion, graphicsQuality
            )
        }
    }

    fun exportSave(onResult: (String) -> Unit) {
        viewModelScope.launch {
            onResult(repository.exportSaveJson())
        }
    }

    fun importSave(json: String) {
        viewModelScope.launch {
            val res = repository.importSaveJson(json)
            if (res.isSuccess) {
                soundEngine.playCoin()
                showToast("Save Data Restored (${res.getOrNull()} cleared levels)!")
            } else {
                showToast("Invalid save file format.")
            }
        }
    }

    fun showToast(message: String) {
        viewModelScope.launch {
            _toastMessage.value = message
            delay(2400L)
            if (_toastMessage.value == message) _toastMessage.value = null
        }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}
