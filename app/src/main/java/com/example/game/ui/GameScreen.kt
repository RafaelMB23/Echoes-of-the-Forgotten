package com.example.game.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.imageResource
import com.example.R
import com.example.game.boss.BellkeeperRenderer
import com.example.game.boss.BossRenderer
import com.example.game.combat.PopupKind
import com.example.game.core.GameConfig
import com.example.game.core.GameSettings
import com.example.game.core.InputState
import com.example.game.core.PlayerHudSnapshot
import com.example.game.engine.GameSimulation
import com.example.game.rendering.EnemyRenderer
import com.example.game.rendering.ParallaxRenderer
import com.example.game.rendering.WardenRenderer
import com.example.game.rendering.WorldRenderer
import com.example.game.rendering.ZoneBackdropSet
import com.example.game.rendering.rememberGameSpriteAtlas
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import kotlinx.coroutines.isActive

@Composable
fun GameScreen(
    simulation: GameSimulation,
    hud: PlayerHudSnapshot,
    settings: GameSettings,
    isPaused: Boolean,
    onTouchInput: (InputState) -> Unit,
    onKeyInput: (InputState) -> Unit,
    onRefreshHud: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenMap: () -> Unit = onOpenInventory,
    onTriggerRealityShift: () -> Unit,
    onPauseRequest: () -> Unit,
) {
    BackHandler(enabled = !isPaused, onBack = onPauseRequest)

    val cryptBackdrop = ImageBitmap.imageResource(id = R.drawable.img_biome_crypt)
    val gladeBackdrop = ImageBitmap.imageResource(id = R.drawable.img_stage_far_woods)
    val ruinsBackdrop = ImageBitmap.imageResource(id = R.drawable.img_biome_ruins_sanctum)
    val belfryBackdrop = ImageBitmap.imageResource(id = R.drawable.img_biome_sunken_belfry)
    val backdrops = remember(cryptBackdrop, gladeBackdrop, ruinsBackdrop, belfryBackdrop) {
        ZoneBackdropSet(
            crypt = cryptBackdrop,
            glade = gladeBackdrop,
            ruinsSanctum = ruinsBackdrop,
            sunkenBelfry = belfryBackdrop,
        )
    }
    val spriteAtlas = rememberGameSpriteAtlas()
    val focusRequester = remember { FocusRequester() }
    val popupPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    var frameCounter by remember { mutableLongStateOf(0L) }
    var virtualViewWidth by remember { mutableStateOf(1140f) }
    val pressedKeys = remember { mutableSetOf<Key>() }

    LaunchedEffect(isPaused) {
        if (isPaused) {
            pressedKeys.clear()
        } else {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(isPaused, settings.targetFps, virtualViewWidth) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var lastHudUpdateNanos = 0L
        val minFrameNanos = if (settings.targetFps <= 30) 31_000_000L else 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val elapsedNanos = frameNanos - lastNanos
                if (elapsedNanos < minFrameNanos) return@withFrameNanos

                val rawDt = (elapsedNanos / 1_000_000_000f).coerceIn(0f, GameConfig.MAX_FRAME_DT)
                lastNanos = frameNanos

                simulation.advanceFrame(
                    rawDt = rawDt,
                    viewWidth = virtualViewWidth,
                    viewHeight = GameConfig.VIRTUAL_VIEW_HEIGHT,
                    settings = settings,
                )
                frameCounter++

                if (frameNanos - lastHudUpdateNanos > 75_000_000L) {
                    lastHudUpdateNanos = frameNanos
                    onRefreshHud()
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                val isDown = keyEvent.type == KeyEventType.KeyDown
                val isUp = keyEvent.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onKeyEvent false

                val k = keyEvent.key
                val isNewDown = isDown && pressedKeys.add(k)
                if (isUp) pressedKeys.remove(k)

                if (isNewDown && k == Key.Escape) {
                    onPauseRequest()
                    return@onKeyEvent true
                }
                if (isNewDown && (k == Key.I || k == Key.Tab)) {
                    onOpenInventory()
                    return@onKeyEvent true
                }
                if (isNewDown && k == Key.M) {
                    onOpenMap()
                    return@onKeyEvent true
                }
                if (isNewDown && k == Key.V) {
                    onTriggerRealityShift()
                    return@onKeyEvent true
                }

                val moveX = when {
                    (Key.D in pressedKeys || Key.DirectionRight in pressedKeys) -> 1f
                    (Key.A in pressedKeys || Key.DirectionLeft in pressedKeys) -> -1f
                    else -> 0f
                }
                val moveY = when {
                    (Key.S in pressedKeys || Key.DirectionDown in pressedKeys) -> 1f
                    (Key.W in pressedKeys || Key.DirectionUp in pressedKeys) -> -1f
                    else -> 0f
                }
                val jumpKey = k == Key.Spacebar || k == Key.W || k == Key.DirectionUp
                onKeyInput(
                    InputState(
                        moveX = moveX,
                        moveY = moveY,
                        jumpHeld = Key.Spacebar in pressedKeys || Key.W in pressedKeys || Key.DirectionUp in pressedKeys,
                        jumpJustPressed = isNewDown && jumpKey,
                        dashJustPressed = isNewDown && (k == Key.ShiftLeft || k == Key.ShiftRight || k == Key.K),
                        attackHeld = Key.J in pressedKeys,
                        attackJustPressed = isNewDown && k == Key.J,
                        skillJustPressed = isNewDown && (k == Key.L || k == Key.U),
                        parryJustPressed = isNewDown && (k == Key.Q || k == Key.F),
                        healJustPressed = isNewDown && (k == Key.R || k == Key.H),
                        interactJustPressed = isNewDown && k == Key.E,
                    )
                )
                true
            },
    ) {
        val aspect = (constraints.maxWidth.toFloat() / constraints.maxHeight.toFloat().coerceAtLeast(1f))
        val targetViewHeight = GameConfig.VIRTUAL_VIEW_HEIGHT
        val targetViewWidth = (targetViewHeight * aspect).coerceIn(820f, 1680f)
        virtualViewWidth = targetViewWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = frameCounter
            if (tick < 0L) return@Canvas

            val sx = size.width / targetViewWidth
            val sy = size.height / targetViewHeight

            val camX = simulation.camera.x + simulation.camera.shakeOffsetX
            val camY = simulation.camera.y + simulation.camera.shakeOffsetY
            val camLeft = camX - targetViewWidth * 0.5f
            val camTop = camY - targetViewHeight * 0.5f
            val camRight = camLeft + targetViewWidth

            scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                ParallaxRenderer.drawBackgroundLayers(
                    scope = this,
                    farBackdrop = gladeBackdrop,
                    cameraX = camX,
                    cameraY = camY,
                    viewWidth = targetViewWidth,
                    viewHeight = targetViewHeight,
                    world = simulation.world,
                    time = simulation.worldTime,
                    quality = settings.quality,
                    atmosphere = simulation.atmosphere,
                    backdrops = backdrops,
                )

                translate(left = -camLeft, top = -camTop) {
                    WorldRenderer.drawWorld(
                        scope = this,
                        world = simulation.world,
                        camLeft = camLeft,
                        camRight = camRight,
                        time = simulation.worldTime,
                        showDebugHitboxes = settings.showDebugHud,
                        playerHitbox = simulation.physics.hitbox,
                        memoryShiftActive = simulation.isMemoryShiftActive,
                        bossGateOpen = simulation.boss.isDefeated,
                        sprites = spriteAtlas,
                    )

                    // Render Enemies
                    for (enemy in simulation.enemies) {
                        if (enemy.x < camLeft - 140f || enemy.x > camRight + 140f) continue
                        EnemyRenderer.drawEnemy(this, enemy, sprites = spriteAtlas)
                        if (settings.showDebugHud && enemy.health.isAlive) {
                            val hb = enemy.hurtbox
                            drawRect(
                                color = EmberGold.copy(alpha = 0.7f),
                                topLeft = Offset(hb.left, hb.top),
                                size = Size(hb.width, hb.height),
                                style = Stroke(width = 1.6f),
                            )
                            val eAtk = enemy.activeAttackHitbox()?.rect
                            if (eAtk != null) {
                                drawRect(
                                    color = CrimsonVital.copy(alpha = 0.85f),
                                    topLeft = Offset(eAtk.left, eAtk.top),
                                    size = Size(eAtk.width, eAtk.height),
                                    style = Stroke(width = 2.2f),
                                )
                            }
                        }
                    }

                    // Render spectral boss arena seal when fighting The Rootbound Guardian
                    if (simulation.boss.isEncounterActive) {
                        val pulse = 0.72f + 0.28f * kotlin.math.sin(simulation.worldTime * 6f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, EmberGold.copy(alpha = 0.45f * pulse), EchoCyan.copy(alpha = 0.75f * pulse), Color.Transparent),
                                startX = 3812f,
                                endX = 3884f,
                            ),
                            topLeft = Offset(3812f, 180f),
                            size = Size(72f, 475f),
                        )
                        drawLine(
                            color = EchoCyan.copy(alpha = 0.9f * pulse),
                            start = Offset(3868f, 190f),
                            end = Offset(3868f, 655f),
                            strokeWidth = 3.5f,
                        )
                    }

                    // Render east lock barrier until The Rootbound Guardian is defeated
                    if (!simulation.boss.isDefeated && camRight >= 4880f && camLeft <= 5000f) {
                        val pulse = 0.7f + 0.3f * kotlin.math.sin(simulation.worldTime * 3.8f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, EmberGold.copy(alpha = 0.25f * pulse), Color(0xFF4A3526).copy(alpha = 0.85f), Color.Transparent),
                                startX = 4908f,
                                endX = 4968f,
                            ),
                            topLeft = Offset(4908f, 160f),
                            size = Size(60f, 495f),
                        )
                        drawLine(
                            color = EmberGold.copy(alpha = 0.78f * pulse),
                            start = Offset(4926f, 180f),
                            end = Offset(4926f, 655f),
                            strokeWidth = 3.2f,
                        )
                    }

                    // Render The Rootbound Guardian Boss
                    if (simulation.boss.x >= camLeft - 260f && simulation.boss.x <= camRight + 260f) {
                        BossRenderer.drawBoss(this, simulation.boss, sprites = spriteAtlas)
                        if (settings.showDebugHud && !simulation.boss.isDefeated) {
                            val bh = simulation.boss.hurtbox
                            drawRect(EmberGold.copy(alpha = 0.8f), Offset(bh.left, bh.top), Size(bh.width, bh.height), style = Stroke(width = 2f))
                            simulation.boss.activeAttackHitbox()?.rect?.let { ba ->
                                drawRect(CrimsonVital.copy(alpha = 0.9f), Offset(ba.left, ba.top), Size(ba.width, ba.height), style = Stroke(width = 2.4f))
                            }
                        }
                    }

                    // Render spectral arena seal when fighting The Hollow Bellkeeper
                    if (simulation.bellkeeper.isEncounterActive) {
                        val pulse = 0.72f + 0.28f * kotlin.math.sin(simulation.worldTime * 6f)
                        val silverViolet = Color(0xFFC4B5FD)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, silverViolet.copy(alpha = 0.42f * pulse), EchoCyan.copy(alpha = 0.5f * pulse), Color.Transparent),
                                startX = 6050f,
                                endX = 6116f,
                            ),
                            topLeft = Offset(6050f, 160f),
                            size = Size(66f, 495f),
                        )
                        drawLine(
                            color = silverViolet.copy(alpha = 0.92f * pulse),
                            start = Offset(6094f, 175f),
                            end = Offset(6094f, 655f),
                            strokeWidth = 3.5f,
                        )
                    }

                    // Render The Hollow Bellkeeper Boss
                    if (simulation.bellkeeper.x >= camLeft - 420f && simulation.bellkeeper.x <= camRight + 420f || simulation.bellkeeper.isEncounterActive) {
                        BellkeeperRenderer.drawBellkeeper(this, simulation.bellkeeper)
                        if (settings.showDebugHud && !simulation.bellkeeper.isDefeated) {
                            val bh = simulation.bellkeeper.hurtbox
                            drawRect(EmberGold.copy(alpha = 0.8f), Offset(bh.left, bh.top), Size(bh.width, bh.height), style = Stroke(width = 2f))
                            simulation.bellkeeper.activeAttackHitbox()?.rect?.let { ba ->
                                drawRect(CrimsonVital.copy(alpha = 0.9f), Offset(ba.left, ba.top), Size(ba.width, ba.height), style = Stroke(width = 2.4f))
                            }
                        }
                    }

                    // Render Enemy & Deflected Projectiles
                    for (proj in simulation.projectiles) {
                        if (proj.x < camLeft - 60f || proj.x > camRight + 60f) continue
                        EnemyRenderer.drawProjectile(this, proj, simulation.worldTime)
                    }

                    // Render The Warden
                    WardenRenderer.drawWarden(
                        scope = this,
                        physics = simulation.physics,
                        anim = simulation.animation,
                        weaponId = hud.equippedWeaponId,
                        sprites = spriteAtlas,
                    )

                    // Player active attack hitbox in Debug view
                    if (settings.showDebugHud) {
                        val pAtk = simulation.physics.activeAttackHitbox()?.rect
                        if (pAtk != null) {
                            drawRect(
                                color = EchoCyan.copy(alpha = 0.9f),
                                topLeft = Offset(pAtk.left, pAtk.top),
                                size = Size(pAtk.width, pAtk.height),
                                style = Stroke(width = 2.4f),
                            )
                        }
                    }

                    simulation.particles.draw(this, camLeft, camRight, simulation.atmosphere.sporeColor)

                    // Floating combat popups (damage, PARRY!, heal)
                    if (simulation.popups.isNotEmpty()) {
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            for (p in simulation.popups) {
                                val alpha = ((p.life / p.maxLife) * 1.4f).coerceIn(0f, 1f)
                                popupPaint.textSize = when (p.kind) {
                                    PopupKind.PARRY -> 24f
                                    PopupKind.HEAVY -> 22f
                                    else -> 17f
                                }
                                popupPaint.color = when (p.kind) {
                                    PopupKind.NORMAL -> android.graphics.Color.argb((alpha * 255).toInt(), 232, 228, 216)
                                    PopupKind.HEAVY -> android.graphics.Color.argb((alpha * 255).toInt(), 230, 181, 102)
                                    PopupKind.PLAYER_HURT -> android.graphics.Color.argb((alpha * 255).toInt(), 209, 84, 98)
                                    PopupKind.PARRY -> android.graphics.Color.argb((alpha * 255).toInt(), 124, 232, 255)
                                    PopupKind.HEAL -> android.graphics.Color.argb((alpha * 255).toInt(), 110, 231, 183)
                                }
                                nc.drawText(p.text, p.x, p.y, popupPaint)
                            }
                        }
                    }
                }

                ParallaxRenderer.drawForegroundLayers(
                    scope = this,
                    cameraX = camX,
                    viewWidth = targetViewWidth,
                    viewHeight = targetViewHeight,
                    time = simulation.worldTime,
                    quality = settings.quality,
                    atmosphere = simulation.atmosphere,
                )

                // Spectral edge veil while Memory Reality-Shift is active
                if (simulation.isMemoryShiftActive) {
                    val pulse = 0.72f + 0.28f * kotlin.math.sin(simulation.worldTime * 3.8f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                EchoCyan.copy(alpha = 0.14f * pulse),
                                EmberGold.copy(alpha = 0.08f * pulse),
                            ),
                            center = Offset(targetViewWidth * 0.5f, targetViewHeight * 0.5f),
                            radius = targetViewWidth * 0.62f,
                        ),
                        size = Size(targetViewWidth, targetViewHeight),
                    )
                }

                // Subtle crimson hurt flash & low-HP breathing warning vignette
                val lowHp = hud.hp > 0 && hud.hp <= (hud.maxHp * 0.25f)
                val hurtFlash = simulation.physics.isHurtFlash
                if (hurtFlash || lowHp) {
                    val lowPulse = if (lowHp) 0.55f + 0.45f * kotlin.math.sin(simulation.worldTime * 5.2f) else 0f
                    val intensity = if (hurtFlash) 0.36f else 0.18f * lowPulse
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, CrimsonVital.copy(alpha = intensity)),
                            center = Offset(targetViewWidth * 0.5f, targetViewHeight * 0.5f),
                            radius = targetViewWidth * 0.64f,
                        ),
                        size = Size(targetViewWidth, targetViewHeight),
                    )
                }
            }
        }

        // Apply Video Brightness & Night Mode visual comfort calibration
        if (settings.screenBrightness < 0.99f) {
            val darkAlpha = ((1f - settings.screenBrightness) * 0.72f).coerceIn(0f, 0.50f)
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AbyssBlack.copy(alpha = darkAlpha)),
            )
        } else if (settings.screenBrightness > 1.02f) {
            val liftAlpha = ((settings.screenBrightness - 1f) * 0.25f).coerceIn(0f, 0.14f)
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = liftAlpha)),
            )
        }
        if (settings.nightMode) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x14080D1A)),
            )
        }

        GameHud(
            hud = hud,
            showDebugHud = settings.showDebugHud,
            language = settings.language,
            onInventoryClick = onOpenInventory,
            onMapClick = onOpenMap,
            onPauseClick = onPauseRequest,
        )

        if (!isPaused) {
            TouchControlsOverlay(
                settings = settings,
                nearbyInteractPrompt = hud.nearbyInteractPrompt,
                dashReady = hud.dashCooldown <= 0.01f,
                parryReady = hud.parryCooldown <= 0.01f,
                echoReady = hud.echoEnergy >= GameConfig.SPECIAL_ECHO_COST,
                canHeal = hud.echoEnergy >= GameConfig.HEAL_ECHO_COST && hud.hp < hud.maxHp,
                onInputChanged = onTouchInput,
            )
        }
    }
}
