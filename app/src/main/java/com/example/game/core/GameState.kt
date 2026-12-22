package com.example.game.core

import com.example.game.player.WardenState

enum class ScreenRoute {
    MAIN_MENU,
    PLAYING,
    PAUSED,
    DEAD,
}

enum class GameDifficulty(val damageTakenMult: Float, val echoGainMult: Float) {
    EXPLORER(damageTakenMult = 0.72f, echoGainMult = 1.25f),
    NORMAL(damageTakenMult = 1.0f, echoGainMult = 1.0f),
    NIGHTMARE(damageTakenMult = 1.45f, echoGainMult = 0.85f),
}

data class GameSettings(
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val controlScale: Float = 1.0f,
    val controlOpacity: Float = 0.82f,
    val controlBottomOffsetDp: Float = 16f,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showDebugHud: Boolean = false,
    val language: AppLanguage = AppLanguage.PT_BR,
    val musicVolume: Float = 0.80f,
    val sfxVolume: Float = 0.80f,
    val voiceVolume: Float = 0.80f,
    val ambientVolume: Float = 0.70f,
    val nightMode: Boolean = true,
    val screenBrightness: Float = 1.0f,
    val cameraShakeEnabled: Boolean = true,
    val difficulty: GameDifficulty = GameDifficulty.NORMAL,
    val autoSaveEnabled: Boolean = true,
)

data class PlayerHudSnapshot(
    val hp: Int = GameConfig.MAX_HP,
    val maxHp: Int = GameConfig.MAX_HP,
    val echoEnergy: Float = 65f,
    val maxEcho: Float = GameConfig.MAX_ECHO,
    val currentZone: ZoneId = ZoneId.CRYPT,
    val wardenState: WardenState = WardenState.IDLE,
    val facing: Facing = Facing.RIGHT,
    val posX: Float = GameConfig.SPAWN_X,
    val posY: Float = GameConfig.SPAWN_Y,
    val velX: Float = 0f,
    val velY: Float = 0f,
    val onGround: Boolean = false,
    val coyoteRemaining: Float = 0f,
    val jumpBufferRemaining: Float = 0f,
    val canDoubleJump: Boolean = true,
    val dashCooldown: Float = 0f,
    val parryCooldown: Float = 0f,
    val comboStep: Int = 0,
    val isChargingHeavy: Boolean = false,
    val enemiesDefeated: Int = 0,
    val totalEnemies: Int = 0,
    val fps: Int = 60,
    val activeParticles: Int = 0,
    val nearbyInteractPrompt: InteractPrompt? = null,
    val toastMessageKey: ToastMessage? = null,
    val memoriesFound: Int = 0,
    val totalMemories: Int = 3,
    val memoryShiftRemaining: Float = 0f,
    val memoryShiftTotal: Float = 12f,
    val zoneBannerPulseId: Int = 0,
    val activeCheckpointId: String = "shrine_crypt",
    val equippedWeaponId: String = "blade_ancestral",
    val equippedRelicCount: Int = 0,
    val customToastText: String? = null,
    val bossEncounterActive: Boolean = false,
    val bossIntroActive: Boolean = false,
    val activeBossId: String? = null,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 480,
    val bossPhase: Int = 1,
    val bossStagger: Float = 0f,
    val bossStaggered: Boolean = false,
    val bossDefeated: Boolean = false,
    val bellkeeperDefeated: Boolean = false,
    val availableSkillPoints: Int = 0,
    val unlockedAbilities: Set<String> = emptySet(),
    val isWallSliding: Boolean = false,
)

enum class InteractPrompt {
    SHRINE,
    MEMORY,
    CHEST,
    ABILITY,
}

enum class ToastMessage {
    CHECKPOINT_SAVED,
    MEMORY_ECHO,
    REALITY_SHIFTED,
    REWARD_UNLOCKED,
}
