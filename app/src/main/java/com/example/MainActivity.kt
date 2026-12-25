package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.core.ScreenRoute
import com.example.game.ui.AbilityUnlockOverlay
import com.example.game.ui.BossVictoryOverlay
import com.example.game.ui.CodexOverlay
import com.example.game.ui.CodexTab
import com.example.game.ui.FoundationInfoModal
import com.example.game.ui.GameScreen
import com.example.game.ui.GameViewModel
import com.example.game.ui.MainMenuScreen
import com.example.game.ui.PauseOverlay
import com.example.game.ui.SettingsOverlay
import com.example.ui.theme.EchoesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBarsForImmersivePlay()

        setContent {
            EchoesTheme {
                val vm: GameViewModel = viewModel()
                val route by vm.route.collectAsStateWithLifecycle()
                val hasStarted by vm.hasStartedSession.collectAsStateWithLifecycle()
                val settings by vm.settings.collectAsStateWithLifecycle()
                val settingsOpen by vm.settingsOpen.collectAsStateWithLifecycle()
                val inventoryOpen by vm.inventoryOpen.collectAsStateWithLifecycle()
                val codexTab by vm.codexTab.collectAsStateWithLifecycle()
                val saveData by vm.saveData.collectAsStateWithLifecycle()
                val bossVictoryOpen by vm.bossVictoryOpen.collectAsStateWithLifecycle()
                val victoryBossId by vm.victoryBossId.collectAsStateWithLifecycle()
                val unlockedAbilityOverlay by vm.unlockedAbilityOverlay.collectAsStateWithLifecycle()
                val foundationOpen by vm.foundationModalOpen.collectAsStateWithLifecycle()
                val hud by vm.hud.collectAsStateWithLifecycle()
                val strings = com.example.game.core.GameStrings.forLanguage(settings.language)

                Box(modifier = Modifier.fillMaxSize()) {
                    when (route) {
                        ScreenRoute.MAIN_MENU -> {
                            val bossesDefeated = listOf(
                                com.example.game.boss.BossGuardian.BOSS_ID,
                                com.example.game.boss.BellkeeperBoss.BOSS_ID,
                            ).count { it in saveData.defeatedBossIds }
                            val summary = strings.menuProgressSummary(
                                saveData.collectedMemoryIds.size,
                                com.example.game.data.GameCatalog.memories.size,
                                saveData.unlockedRelicIds.size,
                                bossesDefeated,
                            )
                            MainMenuScreen(
                                hasStartedSession = hasStarted,
                                onPlayClick = vm::startGame,
                                onNewGameClick = vm::startNewGame,
                                onSettingsClick = { vm.setSettingsOpen(true) },
                                onFoundationClick = { vm.setFoundationModalOpen(true) },
                                onExitClick = { finishAffinity() },
                                progressSummary = summary,
                                language = settings.language,
                            )
                        }

                        ScreenRoute.PLAYING, ScreenRoute.PAUSED, ScreenRoute.DEAD -> {
                            GameScreen(
                                simulation = vm.simulation,
                                hud = hud,
                                settings = settings,
                                isPaused = route != ScreenRoute.PLAYING || settingsOpen || inventoryOpen || bossVictoryOpen || unlockedAbilityOverlay != null,
                                onTouchInput = vm::submitTouchInput,
                                onKeyInput = vm::submitKeyboardInput,
                                onRefreshHud = vm::refreshHudSnapshot,
                                onOpenInventory = { vm.openCodex(CodexTab.EQUIPMENT) },
                                onOpenMap = { vm.openCodex(CodexTab.MAP) },
                                onTriggerRealityShift = vm::triggerRealityShift,
                                onPauseRequest = vm::pauseGame,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = route == ScreenRoute.PAUSED && !settingsOpen && !inventoryOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        PauseOverlay(
                            language = settings.language,
                            onResume = vm::resumeGame,
                            onOpenInventory = { vm.openCodex(CodexTab.EQUIPMENT) },
                            onRespawn = vm::respawnAtCheckpoint,
                            onOpenSettings = { vm.setSettingsOpen(true) },
                            onNewGame = vm::startNewGame,
                            onMainMenu = vm::returnToMainMenu,
                        )
                    }

                    AnimatedVisibility(
                        visible = inventoryOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        CodexOverlay(
                            saveData = saveData,
                            world = vm.simulation.world,
                            selectedTab = codexTab,
                            availableSkillPoints = hud.availableSkillPoints,
                            memoryShiftActive = vm.simulation.isMemoryShiftActive,
                            playerX = hud.posX,
                            playerY = hud.posY,
                            language = settings.language,
                            onSelectTab = vm::openCodex,
                            onEquipWeapon = vm::equipWeapon,
                            onToggleRelic = vm::toggleRelic,
                            onUseItem = vm::useItem,
                            onUnlockSkill = vm::unlockSkill,
                            onTriggerRealityShift = vm::triggerRealityShift,
                            onClose = { vm.setInventoryOpen(false) },
                        )
                    }

                    AnimatedVisibility(
                        visible = route == ScreenRoute.DEAD,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        com.example.game.ui.DeathOverlay(
                            language = settings.language,
                            onRespawn = vm::respawnAtCheckpoint,
                            onMainMenu = vm::returnToMainMenu,
                        )
                    }

                    AnimatedVisibility(
                        visible = bossVictoryOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        BossVictoryOverlay(
                            bossId = victoryBossId,
                            language = settings.language,
                            onContinueExploring = vm::dismissBossVictory,
                            onMainMenu = {
                                vm.dismissBossVictory()
                                vm.returnToMainMenu()
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = unlockedAbilityOverlay != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        unlockedAbilityOverlay?.let { ability ->
                            AbilityUnlockOverlay(
                                ability = ability,
                                language = settings.language,
                                onDismiss = vm::dismissAbilityUnlock,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = settingsOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        SettingsOverlay(
                            settings = settings,
                            onUpdateSettings = vm::updateSettings,
                            onResetControls = vm::resetControlDefaults,
                            onRestoreDefaults = vm::restoreDefaultSettings,
                            onAudioPreview = { ch ->
                                when (ch) {
                                    "music" -> vm.soundEngine.playMusicPreview()
                                    "sfx" -> vm.soundEngine.playUiClick()
                                    "voice" -> vm.soundEngine.playVoicePreview()
                                    "ambient" -> vm.soundEngine.playAmbientPreview()
                                }
                            },
                            onClose = { vm.setSettingsOpen(false) },
                        )
                    }

                    AnimatedVisibility(
                        visible = foundationOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        FoundationInfoModal(
                            language = settings.language,
                            onDismiss = { vm.setFoundationModalOpen(false) },
                        )
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsForImmersivePlay()
        }
    }

    private fun hideSystemBarsForImmersivePlay() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
