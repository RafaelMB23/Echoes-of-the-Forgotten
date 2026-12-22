package com.example.game.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.core.AppLanguage
import com.example.game.core.CodexStrings
import com.example.game.core.GameDifficulty
import com.example.game.core.GameSettings
import com.example.game.core.GameStrings
import com.example.game.core.GraphicsQuality
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MoonIvory
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class OpcoesTab {
    AUDIO,
    VIDEO,
    CONTROLS,
    LANGUAGE,
    GAME,
    ABOUT,
}

private enum class OpcoesRowIcon {
    MUSIC,
    SPEAKER,
    MICROPHONE,
    FOREST,
    MOON,
    VIBRATION,
    MONITOR,
    GAMEPAD,
    GLOBE,
    STAR,
    INFO,
    BRIGHTNESS,
    SHIELD,
}

@Composable
fun PauseOverlay(
    language: AppLanguage = AppLanguage.PT_BR,
    onResume: () -> Unit,
    onOpenInventory: () -> Unit,
    onRespawn: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewGame: () -> Unit,
    onMainMenu: () -> Unit,
) {
    BackHandler(onBack = onResume)
    val strings = GameStrings.forLanguage(language)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.76f))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(366.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF50B1322), Color(0xFA060A14)),
                    )
                )
                .border(1.8.dp, BronzeBorderBright, RoundedCornerShape(10.dp))
                .padding(4.dp)
                .border(0.9.dp, BronzeBorder.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = strings.pauseTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 19.sp,
                        letterSpacing = 3.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = BronzeBorderBright,
                )
                RunicDivider(
                    color = BronzeBorderBright,
                    centerColor = EchoCyan,
                    modifier = Modifier.padding(vertical = 2.dp),
                )

                OrnamentalButton(
                    text = strings.pauseResume,
                    variant = OrnamentalButtonVariant.PRIMARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "resume_button",
                    onClick = onResume,
                )
                OrnamentalButton(
                    text = strings.pauseInventory,
                    variant = OrnamentalButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_inventory_button",
                    onClick = onOpenInventory,
                )
                OrnamentalButton(
                    text = strings.pauseRespawn,
                    variant = OrnamentalButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "respawn_button",
                    onClick = onRespawn,
                )
                OrnamentalButton(
                    text = strings.pauseSettings,
                    variant = OrnamentalButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_settings_button",
                    onClick = onOpenSettings,
                )
                OrnamentalButton(
                    text = strings.pauseNewGame,
                    variant = OrnamentalButtonVariant.GOLD,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "new_game_button",
                    onClick = onNewGame,
                )
                OrnamentalButton(
                    text = strings.pauseMainMenu,
                    variant = OrnamentalButtonVariant.GHOST,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "main_menu_button",
                    onClick = onMainMenu,
                )
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onResetControls: () -> Unit,
    onRestoreDefaults: () -> Unit = { onUpdateSettings { GameSettings(language = it.language) } },
    onAudioPreview: (String) -> Unit = {},
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val strings = GameStrings.forLanguage(settings.language)
    val codexStrings = CodexStrings.forLanguage(settings.language)
    val view = LocalView.current
    var activeTab by remember { mutableStateOf(OpcoesTab.AUDIO) }

    fun pulseHaptic(forceIfNextTrue: Boolean = settings.hapticsEnabled) {
        if (forceIfNextTrue) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8040812))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.92f)
                .padding(top = 14.dp, end = 12.dp, bottom = 4.dp, start = 6.dp),
        ) {
            // Main Obsidian + Bronze Ornate Frame matching 02_configuracoes_a7165353.png
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xF50A1220),
                                Color(0xF7070D17),
                                Color(0xFA050912),
                            )
                        )
                    )
                    .drawBehind {
                        val w = size.width
                        val h = size.height

                        // Subtle gothic spire shadow tint in lower-right background (matches photo atmosphere)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x281B3E6B), Color.Transparent),
                                center = Offset(w * 0.72f, h * 0.85f),
                                radius = w * 0.55f,
                            ),
                            radius = w * 0.55f,
                            center = Offset(w * 0.72f, h * 0.85f),
                        )

                        // Outer & inner bronze frame lines
                        drawRoundRect(
                            color = BronzeBorderBright.copy(alpha = 0.82f),
                            topLeft = Offset(1.5f, 1.5f),
                            size = Size(w - 3f, h - 3f),
                            cornerRadius = CornerRadius(8f, 8f),
                            style = Stroke(width = 1.6f),
                        )
                        drawRoundRect(
                            color = BronzeBorder.copy(alpha = 0.28f),
                            topLeft = Offset(6f, 6f),
                            size = Size(w - 12f, h - 12f),
                            cornerRadius = CornerRadius(5f, 5f),
                            style = Stroke(width = 1f),
                        )

                        // Ornate filigree corner flourishes on all 4 corners
                        val fc = BronzeBorderBright
                        val arm = 24f
                        val sw = 2.4f
                        // Top-left
                        drawLine(fc, Offset(2f, 2f + arm), Offset(2f, 2f), sw)
                        drawLine(fc, Offset(2f, 2f), Offset(2f + arm, 2f), sw)
                        drawCircle(fc, radius = 3.2f, center = Offset(8f, 8f))
                        // Top-right
                        drawLine(fc, Offset(w - 2f - arm, 2f), Offset(w - 2f, 2f), sw)
                        drawLine(fc, Offset(w - 2f, 2f), Offset(w - 2f, 2f + arm), sw)
                        // Bottom-left
                        drawLine(fc, Offset(2f, h - 2f - arm), Offset(2f, h - 2f), sw)
                        drawLine(fc, Offset(2f, h - 2f), Offset(2f + arm, h - 2f), sw)
                        drawCircle(fc, radius = 3.2f, center = Offset(8f, h - 8f))
                        // Bottom-right
                        drawLine(fc, Offset(w - 2f - arm, h - 2f), Offset(w - 2f, h - 2f), sw)
                        drawLine(fc, Offset(w - 2f, h - 2f), Offset(w - 2f, h - 2f - arm), sw)
                        drawCircle(fc, radius = 3.2f, center = Offset(w - 8f, h - 8f))
                    }
                    .padding(start = 14.dp, end = 14.dp, top = 22.dp, bottom = 8.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Two-column Split: Left Sidebar Tabs + Vertical Divider + Right Option Panel
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Left Navigation Rail (6 tabs)
                        Column(
                            modifier = Modifier
                                .width(148.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            val tabs = listOf(
                                Triple(OpcoesTab.AUDIO, strings.settingsTabAudio, OpcoesRowIcon.SPEAKER),
                                Triple(OpcoesTab.VIDEO, strings.settingsTabVideo, OpcoesRowIcon.MONITOR),
                                Triple(OpcoesTab.CONTROLS, strings.settingsTabControls, OpcoesRowIcon.GAMEPAD),
                                Triple(OpcoesTab.LANGUAGE, strings.settingsTabLanguage, OpcoesRowIcon.GLOBE),
                                Triple(OpcoesTab.GAME, strings.settingsTabGame, OpcoesRowIcon.STAR),
                                Triple(OpcoesTab.ABOUT, strings.settingsTabAbout, OpcoesRowIcon.INFO),
                            )
                            tabs.forEach { (tab, label, icon) ->
                                val selected = activeTab == tab
                                val tag = when (tab) {
                                    OpcoesTab.AUDIO -> "settings_tab_audio"
                                    OpcoesTab.VIDEO -> "settings_tab_video"
                                    OpcoesTab.CONTROLS -> "settings_tab_controls"
                                    OpcoesTab.LANGUAGE -> "settings_tab_language"
                                    OpcoesTab.GAME -> "settings_tab_game"
                                    OpcoesTab.ABOUT -> "settings_tab_about"
                                }
                                OpcoesSidebarTab(
                                    label = label,
                                    icon = icon,
                                    selected = selected,
                                    testTag = tag,
                                    onClick = {
                                        activeTab = tab
                                        onAudioPreview("sfx")
                                    },
                                )
                            }
                        }

                        // Vertical Ornamental Divider with cyan diamond aligned to active tab
                        val activeIdx = OpcoesTab.entries.indexOf(activeTab)
                        Canvas(
                            modifier = Modifier
                                .width(10.dp)
                                .fillMaxHeight(),
                        ) {
                            val cx = size.width * 0.5f
                            drawLine(
                                brush = Brush.verticalGradient(
                                    listOf(Color.Transparent, BronzeBorder.copy(alpha = 0.55f), BronzeBorder.copy(alpha = 0.55f), Color.Transparent)
                                ),
                                start = Offset(cx, 6f),
                                end = Offset(cx, size.height - 6f),
                                strokeWidth = 1.2f,
                            )
                            val markerY = ((activeIdx + 0.5f) / 6f) * size.height.coerceAtLeast(1f)
                            val diamond = Path().apply {
                                moveTo(cx, markerY - 5f)
                                lineTo(cx + 4f, markerY)
                                lineTo(cx, markerY + 5f)
                                lineTo(cx - 4f, markerY)
                                close()
                            }
                            drawPath(diamond, color = EchoCyan.copy(alpha = 0.85f))
                        }

                        // Right Option Content Area
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            when (activeTab) {
                                OpcoesTab.AUDIO -> {
                                    OpcoesCardGroup {
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.MUSIC,
                                            label = strings.settingsMusicLabel,
                                            value = settings.musicVolume,
                                            valueRange = 0f..1f,
                                            valueText = "${(settings.musicVolume * 100).roundToInt()}%",
                                            testTag = "slider_music",
                                            onValueChange = { v ->
                                                onUpdateSettings {
                                                    it.copy(
                                                        musicVolume = v,
                                                        soundEnabled = v > 0.01f || it.sfxVolume > 0.01f || it.voiceVolume > 0.01f || it.ambientVolume > 0.01f,
                                                    )
                                                }
                                            },
                                            onRelease = { onAudioPreview("music") },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.SPEAKER,
                                            label = strings.settingsSfxToggle,
                                            value = settings.sfxVolume,
                                            valueRange = 0f..1f,
                                            valueText = "${(settings.sfxVolume * 100).roundToInt()}%",
                                            testTag = "slider_sfx",
                                            onValueChange = { v ->
                                                onUpdateSettings {
                                                    it.copy(
                                                        sfxVolume = v,
                                                        soundEnabled = v > 0.01f || it.musicVolume > 0.01f || it.voiceVolume > 0.01f || it.ambientVolume > 0.01f,
                                                    )
                                                }
                                            },
                                            onRelease = { onAudioPreview("sfx") },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.MICROPHONE,
                                            label = strings.settingsVoicesLabel,
                                            value = settings.voiceVolume,
                                            valueRange = 0f..1f,
                                            valueText = "${(settings.voiceVolume * 100).roundToInt()}%",
                                            testTag = "slider_voices",
                                            onValueChange = { v ->
                                                onUpdateSettings {
                                                    it.copy(
                                                        voiceVolume = v,
                                                        soundEnabled = v > 0.01f || it.musicVolume > 0.01f || it.sfxVolume > 0.01f || it.ambientVolume > 0.01f,
                                                    )
                                                }
                                            },
                                            onRelease = { onAudioPreview("voice") },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.FOREST,
                                            label = strings.settingsAmbientLabel,
                                            value = settings.ambientVolume,
                                            valueRange = 0f..1f,
                                            valueText = "${(settings.ambientVolume * 100).roundToInt()}%",
                                            testTag = "slider_ambient",
                                            onValueChange = { v ->
                                                onUpdateSettings {
                                                    it.copy(
                                                        ambientVolume = v,
                                                        soundEnabled = v > 0.01f || it.musicVolume > 0.01f || it.sfxVolume > 0.01f || it.voiceVolume > 0.01f,
                                                    )
                                                }
                                            },
                                            onRelease = { onAudioPreview("ambient") },
                                        )
                                    }

                                    RunicDivider(
                                        color = BronzeBorder.copy(alpha = 0.45f),
                                        centerColor = CrackedBone.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(vertical = 1.dp),
                                    )

                                    OpcoesCardGroup {
                                        OpcoesToggleRow(
                                            icon = OpcoesRowIcon.MOON,
                                            label = strings.settingsNightModeLabel,
                                            checked = settings.nightMode,
                                            onText = strings.settingsToggleOn,
                                            offText = strings.settingsToggleOff,
                                            testTag = "toggle_night_mode",
                                            onCheckedChange = { c ->
                                                onUpdateSettings { it.copy(nightMode = c) }
                                                onAudioPreview("sfx")
                                            },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesToggleRow(
                                            icon = OpcoesRowIcon.VIBRATION,
                                            label = strings.settingsVibrationLabel,
                                            checked = settings.hapticsEnabled,
                                            onText = strings.settingsToggleOn,
                                            offText = strings.settingsToggleOff,
                                            testTag = "toggle_vibration",
                                            onCheckedChange = { c ->
                                                onUpdateSettings { it.copy(hapticsEnabled = c) }
                                                pulseHaptic(c)
                                            },
                                        )
                                    }
                                }

                                OpcoesTab.VIDEO -> {
                                    OpcoesCardGroup {
                                        OpcoesPillRow(
                                            icon = OpcoesRowIcon.MONITOR,
                                            label = strings.settingsQualityLabel,
                                        ) {
                                            listOf(
                                                GraphicsQuality.LOW to strings.settingsQualityLow,
                                                GraphicsQuality.MEDIUM to strings.settingsQualityMedium,
                                                GraphicsQuality.HIGH to strings.settingsQualityHigh,
                                            ).forEach { (q, qLabel) ->
                                                SelectablePill(
                                                    label = qLabel,
                                                    selected = settings.quality == q,
                                                    onClick = {
                                                        onUpdateSettings { it.copy(quality = q) }
                                                        onAudioPreview("sfx")
                                                    },
                                                )
                                            }
                                        }
                                        OpcoesRowDivider()
                                        OpcoesPillRow(
                                            icon = OpcoesRowIcon.MONITOR,
                                            label = strings.settingsFpsLabel,
                                        ) {
                                            listOf(30, 60).forEach { fps ->
                                                SelectablePill(
                                                    label = if (fps == 30) stringResource(R.string.settings_fps_30) else stringResource(R.string.settings_fps_60),
                                                    selected = settings.targetFps == fps,
                                                    onClick = {
                                                        onUpdateSettings { it.copy(targetFps = fps) }
                                                        onAudioPreview("sfx")
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    OpcoesCardGroup {
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.BRIGHTNESS,
                                            label = strings.settingsBrightnessLabel,
                                            value = settings.screenBrightness,
                                            valueRange = 0.60f..1.20f,
                                            valueText = "${(settings.screenBrightness * 100).roundToInt()}%",
                                            testTag = "slider_brightness",
                                            onValueChange = { v -> onUpdateSettings { it.copy(screenBrightness = v) } },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesToggleRow(
                                            icon = OpcoesRowIcon.MOON,
                                            label = strings.settingsNightModeLabel,
                                            checked = settings.nightMode,
                                            onText = strings.settingsToggleOn,
                                            offText = strings.settingsToggleOff,
                                            onCheckedChange = { c -> onUpdateSettings { it.copy(nightMode = c) } },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesToggleRow(
                                            icon = OpcoesRowIcon.SHIELD,
                                            label = strings.settingsCameraShakeLabel,
                                            checked = settings.cameraShakeEnabled,
                                            onText = strings.settingsToggleOn,
                                            offText = strings.settingsToggleOff,
                                            testTag = "toggle_camera_shake",
                                            onCheckedChange = { c -> onUpdateSettings { it.copy(cameraShakeEnabled = c) } },
                                        )
                                    }
                                }

                                OpcoesTab.CONTROLS -> {
                                    OpcoesCardGroup {
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.GAMEPAD,
                                            label = strings.settingsControlSize,
                                            value = settings.controlScale,
                                            valueRange = 0.75f..1.30f,
                                            valueText = "${(settings.controlScale * 100).roundToInt()}%",
                                            onValueChange = { v -> onUpdateSettings { it.copy(controlScale = v) } },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.BRIGHTNESS,
                                            label = strings.settingsControlOpacity,
                                            value = settings.controlOpacity,
                                            valueRange = 0.35f..1.0f,
                                            valueText = "${(settings.controlOpacity * 100).roundToInt()}%",
                                            onValueChange = { v -> onUpdateSettings { it.copy(controlOpacity = v) } },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesSliderRow(
                                            icon = OpcoesRowIcon.GAMEPAD,
                                            label = strings.settingsControlOffset,
                                            value = settings.controlBottomOffsetDp,
                                            valueRange = 6f..46f,
                                            valueText = "${settings.controlBottomOffsetDp.roundToInt()} dp",
                                            onValueChange = { v -> onUpdateSettings { it.copy(controlBottomOffsetDp = v) } },
                                        )
                                    }
                                    OpcoesCardGroup {
                                        OpcoesToggleRow(
                                            icon = OpcoesRowIcon.VIBRATION,
                                            label = strings.settingsVibrationLabel,
                                            checked = settings.hapticsEnabled,
                                            onText = strings.settingsToggleOn,
                                            offText = strings.settingsToggleOff,
                                            onCheckedChange = { c ->
                                                onUpdateSettings { it.copy(hapticsEnabled = c) }
                                                pulseHaptic(c)
                                            },
                                        )
                                        OpcoesRowDivider()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.End,
                                        ) {
                                            SelectablePill(
                                                label = strings.settingsResetControls,
                                                selected = false,
                                                testTag = "reset_controls_button",
                                                onClick = onResetControls,
                                            )
                                        }
                                    }
                                }

                                OpcoesTab.LANGUAGE -> {
                                    OpcoesCardGroup {
                                        OpcoesPillRow(
                                            icon = OpcoesRowIcon.GLOBE,
                                            label = strings.settingsLanguageLabel,
                                        ) {
                                            SelectablePill(
                                                label = "PT-BR",
                                                selected = settings.language == AppLanguage.PT_BR,
                                                testTag = "lang_pt_br",
                                                onClick = {
                                                    onUpdateSettings { it.copy(language = AppLanguage.PT_BR) }
                                                    onAudioPreview("sfx")
                                                },
                                            )
                                            SelectablePill(
                                                label = "EN",
                                                selected = settings.language == AppLanguage.EN,
                                                testTag = "lang_en",
                                                onClick = {
                                                    onUpdateSettings { it.copy(language = AppLanguage.EN) }
                                                    onAudioPreview("sfx")
                                                },
                                            )
                                        }
                                    }
                                    OpcoesCardGroup {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = strings.zoneCrypt,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EchoCyan,
                                            )
                                            Text(
                                                text = strings.menuTagline,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = CrackedBone,
                                            )
                                        }
                                    }
                                }

                                OpcoesTab.GAME -> {
                                    OpcoesCardGroup {
                                        OpcoesPillRow(
                                            icon = OpcoesRowIcon.STAR,
                                            label = strings.settingsDifficultyLabel,
                                        ) {
                                            listOf(
                                                GameDifficulty.EXPLORER to strings.settingsDiffExplorer,
                                                GameDifficulty.NORMAL to strings.settingsDiffNormal,
                                                GameDifficulty.NIGHTMARE to strings.settingsDiffNightmare,
                                            ).forEach { (diff, dLabel) ->
                                                SelectablePill(
                                                    label = dLabel,
                                                    selected = settings.difficulty == diff,
                                                    testTag = "difficulty_${diff.name.lowercase()}",
                                                    onClick = {
                                                        onUpdateSettings { it.copy(difficulty = diff) }
                                                        onAudioPreview("sfx")
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    OpcoesCardGroup {
                                        OpcoesToggleRow(
                                            icon = OpcoesRowIcon.STAR,
                                            label = strings.settingsAutoSaveLabel,
                                            checked = settings.autoSaveEnabled,
                                            onText = strings.settingsToggleOn,
                                            offText = strings.settingsToggleOff,
                                            testTag = "toggle_auto_save",
                                            onCheckedChange = { c -> onUpdateSettings { it.copy(autoSaveEnabled = c) } },
                                        )
                                        OpcoesRowDivider()
                                        OpcoesToggleRow(
                                            icon = OpcoesRowIcon.INFO,
                                            label = strings.settingsDebugHud,
                                            checked = settings.showDebugHud,
                                            onText = strings.settingsToggleOn,
                                            offText = strings.settingsToggleOff,
                                            testTag = "toggle_debug_hud",
                                            onCheckedChange = { c -> onUpdateSettings { it.copy(showDebugHud = c) } },
                                        )
                                    }
                                }

                                OpcoesTab.ABOUT -> {
                                    OpcoesCardGroup {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = codexStrings.creditsSubtitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmberGold,
                                            )
                                            Text(
                                                text = codexStrings.creditsBody,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MoonIvory,
                                            )
                                            Text(
                                                text = codexStrings.creditsTech,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = CrackedBone,
                                            )
                                            Text(
                                                text = strings.modalControls,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EchoCyan,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Bottom Action Buttons: "Restaurar Padrões" & "Aplicar" matching 02_configuracoes_a7165353.png
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OpcoesFooterButton(
                            label = strings.settingsRestoreDefaults,
                            isRestore = true,
                            testTag = "restore_defaults_button",
                            onClick = {
                                onRestoreDefaults()
                                pulseHaptic(settings.hapticsEnabled)
                            },
                        )
                        OpcoesFooterButton(
                            label = strings.settingsApply,
                            isRestore = false,
                            testTag = "apply_settings_button",
                            onClick = {
                                onAudioPreview("sfx")
                                pulseHaptic(settings.hapticsEnabled)
                                onClose()
                            },
                        )
                    }
                }
            }

            // Top Center Ornate "OPÇÕES" Header Plaque protruding over top border
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-16).dp)
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        val wing = 18f
                        val plaque = Path().apply {
                            moveTo(0f, h * 0.5f)
                            lineTo(wing, 2f)
                            lineTo(w - wing, 2f)
                            lineTo(w, h * 0.5f)
                            lineTo(w - wing, h - 2f)
                            lineTo(wing, h - 2f)
                            close()
                        }
                        drawPath(
                            plaque,
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF1A222E), Color(0xFF0A0F18))
                            ),
                        )
                        drawPath(plaque, color = BronzeBorderBright, style = Stroke(width = 1.6f))
                    }
                    .padding(horizontal = 24.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Circular dark gear medallion
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B1018))
                        .border(1.4.dp, BronzeBorderBright, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        drawOpcoesIcon(OpcoesRowIcon.STAR, MoonIvory, drawGearInstead = true)
                    }
                }
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        letterSpacing = 2.6.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color(0xFFEAD4A8),
                )
            }

            // Top-Right Circular "X" Close Button protruding cleanly (48.dp touch target)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-12).dp)
                    .size(48.dp)
                    .clickable(onClick = onClose)
                    .testTag("close_settings_button"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B111C))
                        .border(1.5.dp, BronzeBorderBright, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(13.dp)) {
                        drawLine(MoonIvory, Offset(0f, 0f), Offset(size.width, size.height), 2.5f, StrokeCap.Round)
                        drawLine(MoonIvory, Offset(size.width, 0f), Offset(0f, size.height), 2.5f, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

@Composable
private fun OpcoesSidebarTab(
    label: String,
    icon: OpcoesRowIcon,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(42.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(Color(0xEE114A78), Color(0xEE0B2D4F)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0x900B1320), Color(0x90080E18)))
                }
            )
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) Color(0xFF47CEFF) else Color(0xFF1D2C3F),
                shape = RoundedCornerShape(5.dp),
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                drawOpcoesIcon(icon, if (selected) Color(0xFF9DF0FF) else CrackedBone.copy(alpha = 0.78f))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (selected) Color.White else CrackedBone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OpcoesCardGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x940D1626))
            .border(1.dp, Color(0x382D425C), RoundedCornerShape(6.dp)),
    ) {
        content()
    }
}

@Composable
private fun OpcoesRowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(1.dp)
            .background(Color(0x2847607E)),
    )
}

@Composable
private fun OpcoesSliderRow(
    icon: OpcoesRowIcon,
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    testTag: String? = null,
    onValueChange: (Float) -> Unit,
    onRelease: (() -> Unit)? = null,
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 12.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            drawOpcoesIcon(icon, CrackedBone.copy(alpha = 0.85f))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = MoonIvory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(122.dp),
        )
        // Custom glowing cyan track + circular/diamond cyan thumb matching 02_configuracoes_a7165353.png
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .pointerInput(valueRange) {
                    fun updateFromX(x: Float) {
                        val f = (x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * span)
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        updateFromX(down.position.x)
                        drag(down.id) { change ->
                            change.consume()
                            updateFromX(change.position.x)
                        }
                        onRelease?.invoke()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height * 0.5f
                val pad = 10f
                val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
                val thumbX = pad + trackW * fraction

                // Recessed dark track
                drawRoundRect(
                    color = Color(0xFF040811),
                    topLeft = Offset(pad, cy - 3.5f),
                    size = Size(trackW, 7f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawRoundRect(
                    color = Color(0x40334966),
                    topLeft = Offset(pad, cy - 3.5f),
                    size = Size(trackW, 7f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 1f),
                )

                // Active glowing cyan bar
                val activeW = (thumbX - pad).coerceAtLeast(0f)
                if (activeW > 1f) {
                    drawRoundRect(
                        color = EchoCyan.copy(alpha = 0.25f),
                        topLeft = Offset(pad, cy - 6f),
                        size = Size(activeW, 12f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF1477BD), Color(0xFF3FD3FF)),
                            startX = pad,
                            endX = thumbX,
                        ),
                        topLeft = Offset(pad, cy - 3f),
                        size = Size(activeW, 6f),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                    drawLine(
                        color = Color(0xBBE3FAFF),
                        start = Offset(pad + 2f, cy),
                        end = Offset(thumbX, cy),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round,
                    )
                }

                // Glowing cyan circular thumb with bright inner white 4-point diamond
                drawCircle(EchoCyan.copy(alpha = 0.35f), radius = 15f, center = Offset(thumbX, cy))
                drawCircle(Color(0xFF103F68), radius = 10f, center = Offset(thumbX, cy))
                drawCircle(Color(0xFF69E7FF), radius = 10f, center = Offset(thumbX, cy), style = Stroke(width = 2.2f))
                val diamond = Path().apply {
                    moveTo(thumbX, cy - 5.5f)
                    lineTo(thumbX + 5.5f, cy)
                    lineTo(thumbX, cy + 5.5f)
                    lineTo(thumbX - 5.5f, cy)
                    close()
                }
                drawPath(diamond, color = Color.White)
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MoonIvory,
            modifier = Modifier.width(44.dp),
        )
    }
}

@Composable
private fun OpcoesToggleRow(
    icon: OpcoesRowIcon,
    label: String,
    checked: Boolean,
    onText: String,
    offText: String,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            drawOpcoesIcon(icon, CrackedBone.copy(alpha = 0.85f))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = MoonIvory,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Glowing cyan pill switch with diamond thumb matching 02_configuracoes_a7165353.png
        Canvas(modifier = Modifier.size(width = 48.dp, height = 24.dp)) {
            val w = size.width
            val h = size.height
            val r = h * 0.5f
            drawRoundRect(
                color = if (checked) Color(0xFF0A3A60) else Color(0xFF0B111B),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(r, r),
            )
            drawRoundRect(
                color = if (checked) Color(0xFF45D2FF) else Color(0xFF3E4B5E),
                topLeft = Offset(1f, 1f),
                size = Size(w - 2f, h - 2f),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 1.6f),
            )
            val thumbCenter = Offset(if (checked) w - r else r, r)
            if (checked) {
                drawCircle(EchoCyan.copy(alpha = 0.35f), radius = r * 1.1f, center = thumbCenter)
            }
            drawCircle(
                color = if (checked) Color(0xFF4AE0FF) else Color(0xFF5D6B7E),
                radius = r - 3f,
                center = thumbCenter,
            )
            val d = Path().apply {
                moveTo(thumbCenter.x, thumbCenter.y - 4.2f)
                lineTo(thumbCenter.x + 4.2f, thumbCenter.y)
                lineTo(thumbCenter.x, thumbCenter.y + 4.2f)
                lineTo(thumbCenter.x - 4.2f, thumbCenter.y)
                close()
            }
            drawPath(d, color = if (checked) Color.White else Color(0xFF9EB0C4))
        }

        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (checked) onText else offText,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = if (checked) MoonIvory else AshGrey,
            modifier = Modifier.width(74.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun OpcoesPillRow(
    icon: OpcoesRowIcon,
    label: String,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                drawOpcoesIcon(icon, CrackedBone.copy(alpha = 0.85f))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = MoonIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            content()
        }
    }
}

@Composable
private fun OpcoesFooterButton(
    label: String,
    isRestore: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val tip = 12f
                    val path = Path().apply {
                        moveTo(0f, h * 0.5f)
                        lineTo(tip, 0f)
                        lineTo(w - tip, 0f)
                        lineTo(w, h * 0.5f)
                        lineTo(w - tip, h)
                        lineTo(tip, h)
                        close()
                    }
                    drawPath(
                        path,
                        brush = Brush.verticalGradient(listOf(Color(0xFF132236), Color(0xFF09111C))),
                    )
                    drawPath(
                        path,
                        color = BronzeBorderBright.copy(alpha = 0.85f),
                        style = Stroke(width = 1.4f),
                    )
                }
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.5f
                if (isRestore) {
                    drawArc(
                        color = EchoCyan,
                        startAngle = -30f,
                        sweepAngle = 280f,
                        useCenter = false,
                        topLeft = Offset(w * 0.14f, h * 0.14f),
                        size = Size(w * 0.72f, h * 0.72f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round),
                    )
                    drawCircle(EchoCyan, radius = 2.2f, center = Offset(w * 0.84f, h * 0.34f))
                } else {
                    // Double checkmark matching "✓✓ Aplicar"
                    val c1 = Path().apply {
                        moveTo(w * 0.08f, h * 0.52f)
                        lineTo(w * 0.28f, h * 0.76f)
                        lineTo(w * 0.56f, h * 0.26f)
                    }
                    val c2 = Path().apply {
                        moveTo(w * 0.42f, h * 0.54f)
                        lineTo(w * 0.62f, h * 0.76f)
                        lineTo(w * 0.94f, h * 0.24f)
                    }
                    drawPath(c1, color = EchoCyan.copy(alpha = 0.55f), style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(c2, color = EchoCyan, style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    letterSpacing = 0.6.sp,
                ),
                color = MoonIvory,
            )
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (selected) EchoCyanDeep else AbyssBlack.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (selected) EchoCyan else BronzeBorder.copy(alpha = 0.55f)),
        modifier = Modifier
            .height(48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MoonIvory else AshGrey,
            )
        }
    }
}

private fun DrawScope.drawOpcoesIcon(
    icon: OpcoesRowIcon,
    color: Color,
    drawGearInstead: Boolean = false,
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val sw = (w * 0.10f).coerceAtLeast(1.5f)

    if (drawGearInstead) {
        val rOuter = w * 0.36f
        for (i in 0 until 8) {
            val ang = i * (Math.PI / 4.0)
            drawLine(
                color,
                Offset(cx + (rOuter * 0.78f * cos(ang)).toFloat(), cy + (rOuter * 0.78f * sin(ang)).toFloat()),
                Offset(cx + (rOuter * 1.24f * cos(ang)).toFloat(), cy + (rOuter * 1.24f * sin(ang)).toFloat()),
                strokeWidth = w * 0.16f,
            )
        }
        drawCircle(color, radius = rOuter * 0.88f, center = Offset(cx, cy), style = Stroke(width = w * 0.15f))
        drawCircle(color, radius = w * 0.12f, center = Offset(cx, cy))
        return
    }

    when (icon) {
        OpcoesRowIcon.MUSIC -> {
            drawLine(color, Offset(w * 0.36f, h * 0.20f), Offset(w * 0.36f, h * 0.74f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.74f, h * 0.14f), Offset(w * 0.74f, h * 0.68f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.36f, h * 0.20f), Offset(w * 0.74f, h * 0.14f), sw * 1.4f, StrokeCap.Round)
            drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.28f, h * 0.76f))
            drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.66f, h * 0.70f))
        }

        OpcoesRowIcon.SPEAKER -> {
            val cone = Path().apply {
                moveTo(w * 0.14f, h * 0.38f)
                lineTo(w * 0.34f, h * 0.38f)
                lineTo(w * 0.56f, h * 0.18f)
                lineTo(w * 0.56f, h * 0.82f)
                lineTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.14f, h * 0.62f)
                close()
            }
            drawPath(cone, color = color)
            drawArc(color, -45f, 90f, false, Offset(w * 0.48f, h * 0.28f), Size(w * 0.32f, h * 0.44f), style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(color, -45f, 90f, false, Offset(w * 0.48f, h * 0.16f), Size(w * 0.48f, h * 0.68f), style = Stroke(sw, cap = StrokeCap.Round))
        }

        OpcoesRowIcon.MICROPHONE -> {
            drawRoundRect(color, Offset(w * 0.36f, h * 0.14f), Size(w * 0.28f, h * 0.46f), CornerRadius(w * 0.14f, w * 0.14f))
            drawArc(color, 0f, 180f, false, Offset(w * 0.26f, h * 0.34f), Size(w * 0.48f, h * 0.38f), style = Stroke(sw, cap = StrokeCap.Round))
            drawLine(color, Offset(cx, h * 0.72f), Offset(cx, h * 0.88f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.32f, h * 0.88f), Offset(w * 0.68f, h * 0.88f), sw, StrokeCap.Round)
        }

        OpcoesRowIcon.FOREST -> {
            val topTri = Path().apply {
                moveTo(cx, h * 0.10f)
                lineTo(w * 0.74f, h * 0.44f)
                lineTo(w * 0.26f, h * 0.44f)
                close()
            }
            val midTri = Path().apply {
                moveTo(cx, h * 0.30f)
                lineTo(w * 0.82f, h * 0.66f)
                lineTo(w * 0.18f, h * 0.66f)
                close()
            }
            drawPath(topTri, color = color)
            drawPath(midTri, color = color)
            drawLine(color, Offset(cx, h * 0.66f), Offset(cx, h * 0.90f), sw * 1.4f, StrokeCap.Round)
        }

        OpcoesRowIcon.MOON -> {
            drawCircle(color, radius = w * 0.36f, center = Offset(cx, cy))
            drawCircle(Color(0xFF0B1320), radius = w * 0.30f, center = Offset(cx + w * 0.16f, cy - h * 0.10f))
        }

        OpcoesRowIcon.VIBRATION -> {
            drawRoundRect(color, Offset(w * 0.32f, h * 0.16f), Size(w * 0.36f, h * 0.68f), CornerRadius(3f, 3f), style = Stroke(sw))
            drawLine(color, Offset(w * 0.18f, h * 0.28f), Offset(w * 0.12f, h * 0.42f), sw * 0.85f, StrokeCap.Round)
            drawLine(color, Offset(w * 0.12f, h * 0.42f), Offset(w * 0.18f, h * 0.56f), sw * 0.85f, StrokeCap.Round)
            drawLine(color, Offset(w * 0.82f, h * 0.28f), Offset(w * 0.88f, h * 0.42f), sw * 0.85f, StrokeCap.Round)
            drawLine(color, Offset(w * 0.88f, h * 0.42f), Offset(w * 0.82f, h * 0.56f), sw * 0.85f, StrokeCap.Round)
        }

        OpcoesRowIcon.MONITOR -> {
            drawRoundRect(color, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.52f), CornerRadius(3f, 3f), style = Stroke(sw))
            drawLine(color, Offset(cx, h * 0.70f), Offset(cx, h * 0.84f), sw)
            drawLine(color, Offset(w * 0.30f, h * 0.84f), Offset(w * 0.70f, h * 0.84f), sw, StrokeCap.Round)
        }

        OpcoesRowIcon.GAMEPAD -> {
            drawRoundRect(color, Offset(w * 0.14f, h * 0.28f), Size(w * 0.72f, h * 0.44f), CornerRadius(w * 0.18f, w * 0.18f), style = Stroke(sw))
            drawLine(color, Offset(w * 0.30f, cy), Offset(w * 0.44f, cy), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.37f, cy - h * 0.08f), Offset(w * 0.37f, cy + h * 0.08f), sw, StrokeCap.Round)
            drawCircle(color, radius = w * 0.06f, center = Offset(w * 0.64f, cy - h * 0.05f))
            drawCircle(color, radius = w * 0.06f, center = Offset(w * 0.72f, cy + h * 0.05f))
        }

        OpcoesRowIcon.GLOBE -> {
            drawCircle(color, radius = w * 0.38f, center = Offset(cx, cy), style = Stroke(sw))
            drawOval(color, Offset(w * 0.30f, h * 0.12f), Size(w * 0.40f, h * 0.76f), style = Stroke(sw * 0.8f))
            drawLine(color, Offset(w * 0.12f, cy), Offset(w * 0.88f, cy), sw * 0.8f)
        }

        OpcoesRowIcon.STAR -> {
            val star = Path().apply {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) w * 0.42f else w * 0.18f
                    val a = -Math.PI / 2.0 + i * Math.PI / 5.0
                    val px = cx + (r * cos(a)).toFloat()
                    val py = cy + (r * sin(a)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(star, color = color)
        }

        OpcoesRowIcon.INFO -> {
            drawCircle(color, radius = w * 0.40f, center = Offset(cx, cy), style = Stroke(sw))
            drawCircle(color, radius = w * 0.07f, center = Offset(cx, h * 0.32f))
            drawLine(color, Offset(cx, h * 0.46f), Offset(cx, h * 0.72f), sw * 1.1f, StrokeCap.Round)
        }

        OpcoesRowIcon.BRIGHTNESS -> {
            drawCircle(color, radius = w * 0.22f, center = Offset(cx, cy), style = Stroke(sw))
            for (i in 0 until 8) {
                val a = i * (Math.PI / 4.0)
                drawLine(
                    color,
                    Offset(cx + (w * 0.30f * cos(a)).toFloat(), cy + (w * 0.30f * sin(a)).toFloat()),
                    Offset(cx + (w * 0.42f * cos(a)).toFloat(), cy + (w * 0.42f * sin(a)).toFloat()),
                    sw * 0.9f,
                    StrokeCap.Round,
                )
            }
        }

        OpcoesRowIcon.SHIELD -> {
            val s = Path().apply {
                moveTo(cx, h * 0.14f)
                lineTo(w * 0.80f, h * 0.26f)
                lineTo(w * 0.74f, h * 0.62f)
                lineTo(cx, h * 0.86f)
                lineTo(w * 0.26f, h * 0.62f)
                lineTo(w * 0.20f, h * 0.26f)
                close()
            }
            drawPath(s, color = color, style = Stroke(sw, join = StrokeJoin.Round))
        }
    }
}
