package com.example.game.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.SoundEngine
import com.example.game.boss.BossEvent
import com.example.game.boss.BossGuardian
import com.example.game.core.AppLanguage
import com.example.game.core.GameDifficulty
import com.example.game.core.GameSettings
import com.example.game.core.GraphicsQuality
import com.example.game.core.InputState
import com.example.game.core.PlayerHudSnapshot
import com.example.game.core.ScreenRoute
import com.example.game.data.TraversalAbility
import com.example.game.engine.GameSimulation
import com.example.game.player.WardenEvent
import com.example.game.save.SaveData
import com.example.game.save.SaveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * MVVM ViewModel coordinating navigation, settings persistence (SharedPreferences),
 * atomic JSON save persistence (SaveRepository), procedural audio, and GameSimulation.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val saveRepo = SaveRepository(File(application.filesDir, "echoes_save_v1.json"))
    val soundEngine = SoundEngine()
    val simulation = GameSimulation()

    private val _route = MutableStateFlow(ScreenRoute.MAIN_MENU)
    val route: StateFlow<ScreenRoute> = _route.asStateFlow()

    private val _hasStartedSession = MutableStateFlow(saveRepo.hasSaveFile())
    val hasStartedSession: StateFlow<Boolean> = _hasStartedSession.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _inventoryOpen = MutableStateFlow(false)
    val inventoryOpen: StateFlow<Boolean> = _inventoryOpen.asStateFlow()

    private val _codexTab = MutableStateFlow(CodexTab.EQUIPMENT)
    val codexTab: StateFlow<CodexTab> = _codexTab.asStateFlow()

    private val _saveData = MutableStateFlow(SaveData())
    val saveData: StateFlow<SaveData> = _saveData.asStateFlow()

    private val _foundationModalOpen = MutableStateFlow(false)
    val foundationModalOpen: StateFlow<Boolean> = _foundationModalOpen.asStateFlow()

    private val _bossVictoryOpen = MutableStateFlow(false)
    val bossVictoryOpen: StateFlow<Boolean> = _bossVictoryOpen.asStateFlow()

    private val _victoryBossId = MutableStateFlow<String?>(null)
    val victoryBossId: StateFlow<String?> = _victoryBossId.asStateFlow()

    private val _unlockedAbilityOverlay = MutableStateFlow<TraversalAbility?>(null)
    val unlockedAbilityOverlay: StateFlow<TraversalAbility?> = _unlockedAbilityOverlay.asStateFlow()

    private val _hud = MutableStateFlow(simulation.buildHudSnapshot())
    val hud: StateFlow<PlayerHudSnapshot> = _hud.asStateFlow()

    init {
        syncSoundEngine(_settings.value)
        soundEngine.setAmbientLoopActive(shouldRunAmbient(_settings.value))
        val loaded = saveRepo.load()
        _saveData.value = loaded
        simulation.applySaveData(loaded)
        _hud.value = simulation.buildHudSnapshot()

        simulation.onSaveChanged = { next ->
            _saveData.value = next
            if (_settings.value.autoSaveEnabled) {
                saveRepo.save(next)
                _hasStartedSession.value = true
            }
        }
        simulation.onEvent = { event ->
            when (event) {
                is WardenEvent.Footstep -> soundEngine.playFootstep(event.running)
                is WardenEvent.Jumped -> soundEngine.playJump(event.isDoubleJump)
                is WardenEvent.Landed -> soundEngine.playLand(event.heavy)
                is WardenEvent.Dashed -> soundEngine.playDash()
                is WardenEvent.Attacked -> soundEngine.playAttack()
                is WardenEvent.EchoPulse -> soundEngine.playEchoPulse()
                is WardenEvent.ParryRaised -> soundEngine.playUiClick()
                is WardenEvent.Healed -> soundEngine.playHeal()
                is WardenEvent.Hurt -> soundEngine.playPlayerHurt()
                is WardenEvent.Died -> {
                    soundEngine.playEnemyDie()
                    _inventoryOpen.value = false
                    _route.value = ScreenRoute.DEAD
                    refreshHudSnapshot()
                }
                is WardenEvent.Respawned -> soundEngine.playShrineActivate()
            }
        }
        simulation.onCombatEvent = { event ->
            when (event) {
                is com.example.game.engine.CombatSoundEvent.Hit -> soundEngine.playHit(event.heavy)
                com.example.game.engine.CombatSoundEvent.Parry -> soundEngine.playParry()
                com.example.game.engine.CombatSoundEvent.EnemyDie -> soundEngine.playEnemyDie()
                com.example.game.engine.CombatSoundEvent.ProjectileFired -> soundEngine.playProjectile()
                com.example.game.engine.CombatSoundEvent.BellToll -> soundEngine.playBellToll()
                com.example.game.engine.CombatSoundEvent.SonarWave -> soundEngine.playSonarWave()
            }
        }
        simulation.onInteractActivated = {
            soundEngine.playShrineActivate()
        }
        simulation.onAbilityUnlocked = { ability ->
            simulation.clearInputs()
            _unlockedAbilityOverlay.value = ability
            refreshHudSnapshot()
        }
        simulation.onBossIdEvent = { bossId, event ->
            when (event) {
                BossEvent.Awakened, is BossEvent.PhaseChanged, BossEvent.Roar -> {
                    if (bossId == BossGuardian.BOSS_ID) soundEngine.playBossRoar() else soundEngine.playBellToll()
                }
                BossEvent.HeavySlam, BossEvent.CeilingFall -> {
                    if (bossId == BossGuardian.BOSS_ID) soundEngine.playBossSlam() else soundEngine.playBellToll()
                }
                BossEvent.ThornShot -> {
                    if (bossId == BossGuardian.BOSS_ID) soundEngine.playProjectile() else soundEngine.playSonarWave()
                }
                BossEvent.Defeated -> {
                    soundEngine.playBossDefeated()
                    _victoryBossId.value = bossId
                    _bossVictoryOpen.value = true
                    refreshHudSnapshot()
                }
            }
        }
    }

    fun startGame() {
        soundEngine.playUiClick()
        _hasStartedSession.value = true
        _settingsOpen.value = false
        _inventoryOpen.value = false
        _foundationModalOpen.value = false
        _unlockedAbilityOverlay.value = null
        _route.value = ScreenRoute.PLAYING
    }

    fun startNewGame() {
        soundEngine.playUiClick()
        saveRepo.clear()
        simulation.resetProgress()
        _saveData.value = simulation.saveData
        _hud.value = simulation.buildHudSnapshot()
        _settingsOpen.value = false
        _inventoryOpen.value = false
        _bossVictoryOpen.value = false
        _victoryBossId.value = null
        _unlockedAbilityOverlay.value = null
        _route.value = ScreenRoute.PLAYING
    }

    fun dismissBossVictory() {
        soundEngine.playUiClick()
        _bossVictoryOpen.value = false
        _victoryBossId.value = null
        simulation.consumePendingWallClimbAbility()?.let { ability ->
            simulation.clearInputs()
            _unlockedAbilityOverlay.value = ability
        }
        refreshHudSnapshot()
    }

    fun dismissAbilityUnlock() {
        soundEngine.playUiClick()
        _unlockedAbilityOverlay.value = null
        refreshHudSnapshot()
    }

    fun pauseGame() {
        if (_route.value == ScreenRoute.PLAYING) {
            soundEngine.playUiClick()
            simulation.clearInputs()
            persistCurrentSave()
            _route.value = ScreenRoute.PAUSED
        }
    }

    fun resumeGame() {
        soundEngine.playUiClick()
        _settingsOpen.value = false
        _inventoryOpen.value = false
        _unlockedAbilityOverlay.value = null
        _route.value = ScreenRoute.PLAYING
    }

    fun returnToMainMenu() {
        soundEngine.playUiClick()
        simulation.clearInputs()
        persistCurrentSave()
        _settingsOpen.value = false
        _inventoryOpen.value = false
        _unlockedAbilityOverlay.value = null
        _route.value = ScreenRoute.MAIN_MENU
    }

    fun respawnAtCheckpoint() {
        soundEngine.playUiClick()
        _unlockedAbilityOverlay.value = null
        simulation.respawnAtCheckpoint()
        _hud.value = simulation.buildHudSnapshot()
        _route.value = ScreenRoute.PLAYING
    }

    fun setSettingsOpen(open: Boolean) {
        soundEngine.playUiClick()
        _settingsOpen.value = open
    }

    fun setInventoryOpen(open: Boolean) {
        soundEngine.playUiClick()
        if (open) simulation.clearInputs()
        _inventoryOpen.value = open
        refreshHudSnapshot()
    }

    fun openCodex(tab: CodexTab) {
        soundEngine.playUiClick()
        simulation.clearInputs()
        _codexTab.value = tab
        _inventoryOpen.value = true
        refreshHudSnapshot()
    }

    fun unlockSkill(skillId: String) {
        if (simulation.unlockSkill(skillId)) {
            soundEngine.playShrineActivate()
            refreshHudSnapshot()
        }
    }

    fun equipWeapon(weaponId: String) {
        if (simulation.equipWeapon(weaponId)) {
            soundEngine.playUiClick()
            refreshHudSnapshot()
        }
    }

    fun toggleRelic(relicId: String) {
        if (simulation.toggleRelic(relicId)) {
            soundEngine.playUiClick()
            refreshHudSnapshot()
        }
    }

    fun useItem(itemId: String) {
        if (simulation.useItem(itemId)) {
            soundEngine.playHeal()
            refreshHudSnapshot()
        }
    }

    fun triggerRealityShift() {
        if (simulation.activateRealityShift(freeTrigger = false)) {
            _inventoryOpen.value = false
            refreshHudSnapshot()
        }
    }

    private fun persistCurrentSave() {
        val current = simulation.saveData
        _saveData.value = current
        if (_settings.value.autoSaveEnabled) {
            saveRepo.save(current)
        }
    }

    fun setFoundationModalOpen(open: Boolean) {
        soundEngine.playUiClick()
        _foundationModalOpen.value = open
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        _settings.update { current ->
            val next = transform(current)
            syncSoundEngine(next)
            soundEngine.setAmbientLoopActive(shouldRunAmbient(next))
            saveSettings(next)
            next
        }
    }

    fun restoreDefaultSettings() {
        updateSettings { current ->
            GameSettings(language = current.language)
        }
        soundEngine.playUiClick()
    }

    fun resetControlDefaults() {
        soundEngine.playUiClick()
        updateSettings {
            it.copy(
                controlScale = 1.0f,
                controlOpacity = 0.82f,
                controlBottomOffsetDp = 16f,
            )
        }
    }

    private fun syncSoundEngine(s: GameSettings) {
        soundEngine.enabled = s.soundEnabled
        soundEngine.musicVolume = s.musicVolume
        soundEngine.sfxVolume = s.sfxVolume
        soundEngine.voiceVolume = s.voiceVolume
        soundEngine.ambientVolume = s.ambientVolume
        soundEngine.nightMode = s.nightMode
    }

    private fun shouldRunAmbient(s: GameSettings): Boolean =
        s.soundEnabled && (s.musicVolume > 0.01f || s.ambientVolume > 0.01f)

    fun submitTouchInput(input: InputState) {
        simulation.updateTouchInput(input)
    }

    fun submitKeyboardInput(input: InputState) {
        simulation.updateKeyboardInput(input)
    }

    fun refreshHudSnapshot() {
        _hud.value = simulation.buildHudSnapshot()
    }

    private fun loadSettings(): GameSettings = runCatching {
        val qualityName = prefs.getString(KEY_QUALITY, GraphicsQuality.HIGH.name)
        val quality = GraphicsQuality.entries.firstOrNull { it.name == qualityName } ?: GraphicsQuality.HIGH
        val targetFps = if (prefs.getInt(KEY_FPS, 60) == 30) 30 else 60
        val lang = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.PT_BR.code))
        val diffName = prefs.getString(KEY_DIFFICULTY, GameDifficulty.NORMAL.name)
        val difficulty = GameDifficulty.entries.firstOrNull { it.name == diffName } ?: GameDifficulty.NORMAL
        GameSettings(
            quality = quality,
            targetFps = targetFps,
            controlScale = prefs.getFloat(KEY_CTRL_SCALE, 1.0f).coerceIn(0.75f, 1.35f),
            controlOpacity = prefs.getFloat(KEY_CTRL_OPACITY, 0.82f).coerceIn(0.35f, 1.0f),
            controlBottomOffsetDp = prefs.getFloat(KEY_CTRL_OFFSET, 16f).coerceIn(4f, 52f),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            showDebugHud = prefs.getBoolean(KEY_DEBUG, false),
            language = lang,
            musicVolume = prefs.getFloat(KEY_MUSIC_VOL, 0.80f).coerceIn(0f, 1f),
            sfxVolume = prefs.getFloat(KEY_SFX_VOL, 0.80f).coerceIn(0f, 1f),
            voiceVolume = prefs.getFloat(KEY_VOICE_VOL, 0.80f).coerceIn(0f, 1f),
            ambientVolume = prefs.getFloat(KEY_AMBIENT_VOL, 0.70f).coerceIn(0f, 1f),
            nightMode = prefs.getBoolean(KEY_NIGHT_MODE, true),
            screenBrightness = prefs.getFloat(KEY_BRIGHTNESS, 1.0f).coerceIn(0.60f, 1.25f),
            cameraShakeEnabled = prefs.getBoolean(KEY_CAMERA_SHAKE, true),
            difficulty = difficulty,
            autoSaveEnabled = prefs.getBoolean(KEY_AUTO_SAVE, true),
        )
    }.getOrDefault(GameSettings())

    private fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putString(KEY_QUALITY, settings.quality.name)
            .putInt(KEY_FPS, settings.targetFps)
            .putFloat(KEY_CTRL_SCALE, settings.controlScale)
            .putFloat(KEY_CTRL_OPACITY, settings.controlOpacity)
            .putFloat(KEY_CTRL_OFFSET, settings.controlBottomOffsetDp)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_DEBUG, settings.showDebugHud)
            .putString(KEY_LANGUAGE, settings.language.code)
            .putFloat(KEY_MUSIC_VOL, settings.musicVolume)
            .putFloat(KEY_SFX_VOL, settings.sfxVolume)
            .putFloat(KEY_VOICE_VOL, settings.voiceVolume)
            .putFloat(KEY_AMBIENT_VOL, settings.ambientVolume)
            .putBoolean(KEY_NIGHT_MODE, settings.nightMode)
            .putFloat(KEY_BRIGHTNESS, settings.screenBrightness)
            .putBoolean(KEY_CAMERA_SHAKE, settings.cameraShakeEnabled)
            .putString(KEY_DIFFICULTY, settings.difficulty.name)
            .putBoolean(KEY_AUTO_SAVE, settings.autoSaveEnabled)
            .apply()
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }

    companion object {
        private const val PREFS_NAME = "echoes_settings_v1"
        private const val KEY_QUALITY = "quality"
        private const val KEY_FPS = "target_fps"
        private const val KEY_CTRL_SCALE = "ctrl_scale"
        private const val KEY_CTRL_OPACITY = "ctrl_opacity"
        private const val KEY_CTRL_OFFSET = "ctrl_offset"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_DEBUG = "show_debug"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_MUSIC_VOL = "music_volume"
        private const val KEY_SFX_VOL = "sfx_volume"
        private const val KEY_VOICE_VOL = "voice_volume"
        private const val KEY_AMBIENT_VOL = "ambient_volume"
        private const val KEY_NIGHT_MODE = "night_mode"
        private const val KEY_BRIGHTNESS = "screen_brightness"
        private const val KEY_CAMERA_SHAKE = "camera_shake"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_AUTO_SAVE = "auto_save"
    }
}
