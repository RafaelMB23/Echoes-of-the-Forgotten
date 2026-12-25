package com.example.game.engine

import com.example.game.boss.BellkeeperBoss
import com.example.game.boss.BellkeeperState
import com.example.game.boss.BossEvent
import com.example.game.boss.BossGuardian
import com.example.game.boss.BossState
import com.example.game.combat.CombatPopup
import com.example.game.combat.PopupKind
import com.example.game.core.GameConfig
import com.example.game.core.GameSettings
import com.example.game.core.GameStrings
import com.example.game.core.InputState
import com.example.game.core.InteractPrompt
import com.example.game.core.PlayerHudSnapshot
import com.example.game.core.RectF2D
import com.example.game.core.SurfaceMaterial
import com.example.game.core.ToastMessage
import com.example.game.core.ZoneId
import com.example.game.data.EquipmentModifiers
import com.example.game.data.GameCatalog
import com.example.game.data.SkillModifiers
import com.example.game.data.SkillTreeCatalog
import com.example.game.data.TraversalAbility
import com.example.game.enemies.EnemyEntity
import com.example.game.enemies.EnemyProjectile
import com.example.game.enemies.EnemyState
import com.example.game.player.WardenAnimationState
import com.example.game.player.WardenEvent
import com.example.game.player.WardenPhysics
import com.example.game.rendering.ParticleSystem
import com.example.game.save.SaveData
import com.example.game.world.CameraController
import com.example.game.world.GameWorld
import com.example.game.world.InteractableType
import com.example.game.world.PropType
import com.example.game.world.WorldBuilder
import com.example.game.world.WorldPlatform
import kotlin.math.hypot

sealed interface CombatSoundEvent {
    data class Hit(val heavy: Boolean) : CombatSoundEvent
    data object Parry : CombatSoundEvent
    data object EnemyDie : CombatSoundEvent
    data object ProjectileFired : CombatSoundEvent
    data object BellToll : CombatSoundEvent
    data object SonarWave : CombatSoundEvent
}

/**
 * Owns the active game world simulation with a deterministic fixed-timestep accumulator.
 * Etapa B adds decoupled enemy AI updates, projectile simulation, hitstop freeze-frames,
 * hitbox/hurtbox resolution, downward pogo bounce, parry deflection, and floating popups.
 */
class GameSimulation(
    initialWorld: GameWorld = WorldBuilder.buildForgottenWoods(),
) {
    var world: GameWorld = initialWorld
        private set

    val physics = WardenPhysics(GameConfig.SPAWN_X, GameConfig.SPAWN_Y)
    val animation = WardenAnimationState()
    val camera = CameraController(world.width, world.height)
    val particles = ParticleSystem(world.width, world.height)
    val atmosphere = com.example.game.rendering.AtmosphereBlender()

    val enemies: MutableList<EnemyEntity> = world.enemySpawns.map { EnemyEntity(it) }.toMutableList()
    val boss = BossGuardian()
    val bellkeeper = BellkeeperBoss()
    val projectiles: MutableList<EnemyProjectile> = mutableListOf()
    val popups: MutableList<CombatPopup> = mutableListOf()

    var worldTime: Float = 0f
        private set
    private var accumulator: Float = 0f
    private var hitstopTimer: Float = 0f
    private var emberTimer: Float = 0f
    private var lastZone: ZoneId = ZoneId.CRYPT
    private var zoneBannerPulseId: Int = 1
    private var activeCheckpointId: String = "shrine_crypt"
    var saveData: SaveData = SaveData()
        private set
    var memoryShiftRemaining: Float = 0f
        private set
    var memoryShiftTotal: Float = GameCatalog.BASE_MEMORY_SHIFT_DURATION
        private set
    val isMemoryShiftActive: Boolean get() = memoryShiftRemaining > 0f

    private var toastMessage: ToastMessage? = null
    private var customToastText: String? = null
    private var toastTimer: Float = 0f
    private var lastSwingIdTracked: Int = -1

    private var fpsAccum: Float = 0f
    private var fpsFrames: Int = 0
    var currentFps: Int = 60
        private set

    private var pendingTouchInput: InputState = InputState()
    private var pendingKeyInput: InputState = InputState()

    var onEvent: ((WardenEvent) -> Unit)? = null
    var onCombatEvent: ((CombatSoundEvent) -> Unit)? = null
    var onBossEvent: ((BossEvent) -> Unit)? = null
    var onBossIdEvent: ((String, BossEvent) -> Unit)? = null
    var onInteractActivated: ((InteractableType) -> Unit)? = null
    var onSaveChanged: ((SaveData) -> Unit)? = null
    var onPlayerDied: (() -> Unit)? = null
    var onAbilityUnlocked: ((TraversalAbility) -> Unit)? = null

    private var gateHintCooldown: Float = 0f
    private var wallSlideSparkTimer: Float = 0f
    private var pendingWallClimbBanner: Boolean = false

    private var cameraInitialized: Boolean = false
    private var deathNotified: Boolean = false
    private var activeLanguage: com.example.game.core.AppLanguage = com.example.game.core.AppLanguage.PT_BR

    init {
        syncPhysicsProgression()
    }

    fun updateTouchInput(input: InputState) {
        pendingTouchInput = input.copy(
            jumpJustPressed = input.jumpJustPressed || pendingTouchInput.jumpJustPressed,
            dashJustPressed = input.dashJustPressed || pendingTouchInput.dashJustPressed,
            attackJustPressed = input.attackJustPressed || pendingTouchInput.attackJustPressed,
            skillJustPressed = input.skillJustPressed || pendingTouchInput.skillJustPressed,
            parryJustPressed = input.parryJustPressed || pendingTouchInput.parryJustPressed,
            healJustPressed = input.healJustPressed || pendingTouchInput.healJustPressed,
            interactJustPressed = input.interactJustPressed || pendingTouchInput.interactJustPressed,
        )
    }

    fun updateKeyboardInput(input: InputState) {
        pendingKeyInput = input.copy(
            jumpJustPressed = input.jumpJustPressed || pendingKeyInput.jumpJustPressed,
            dashJustPressed = input.dashJustPressed || pendingKeyInput.dashJustPressed,
            attackJustPressed = input.attackJustPressed || pendingKeyInput.attackJustPressed,
            skillJustPressed = input.skillJustPressed || pendingKeyInput.skillJustPressed,
            parryJustPressed = input.parryJustPressed || pendingKeyInput.parryJustPressed,
            healJustPressed = input.healJustPressed || pendingKeyInput.healJustPressed,
            interactJustPressed = input.interactJustPressed || pendingKeyInput.interactJustPressed,
        )
    }

    fun clearInputs() {
        pendingTouchInput = InputState()
        pendingKeyInput = InputState()
    }

    fun advanceFrame(
        rawDt: Float,
        viewWidth: Float,
        viewHeight: Float,
        settings: GameSettings,
    ) {
        activeLanguage = settings.language
        physics.difficultyDamageMult = settings.difficulty.damageTakenMult
        physics.difficultyEchoMult = settings.difficulty.echoGainMult
        camera.shakeEnabled = settings.cameraShakeEnabled
        val clampedDt = rawDt.coerceIn(0f, GameConfig.MAX_FRAME_DT)
        worldTime += clampedDt

        fpsFrames++
        fpsAccum += clampedDt
        if (fpsAccum >= 0.45f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 144)
            fpsFrames = 0
            fpsAccum = 0f
        }

        if (!cameraInitialized && viewWidth > 10f && viewHeight > 10f) {
            camera.snapTo(physics.x, physics.y, viewWidth, viewHeight)
            animation.reset(physics.x, physics.y - 46f)
            atmosphere.snapTo(world.zoneAt(physics.x, physics.y))
            cameraInitialized = true
        }

        if (toastTimer > 0f) {
            toastTimer -= clampedDt
            if (toastTimer <= 0f) {
                toastMessage = null
                customToastText = null
            }
        }
        if (gateHintCooldown > 0f) {
            gateHintCooldown = (gateHintCooldown - clampedDt).coerceAtLeast(0f)
        }

        // Brief impact freeze-frame (hitstop) for punchy melee/parry feel
        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - clampedDt).coerceAtLeast(0f)
            particles.update(clampedDt * 0.25f, settings.quality)
            updatePopups(clampedDt)
            return
        }

        accumulator += clampedDt
        var steps = 0
        while (accumulator >= GameConfig.FIXED_DT && steps < 4) {
            val merged = InputState.merge(pendingTouchInput, pendingKeyInput)
            pendingTouchInput = pendingTouchInput.clearOneShot()
            pendingKeyInput = pendingKeyInput.clearOneShot()

            if (memoryShiftRemaining > 0f) {
                memoryShiftRemaining = (memoryShiftRemaining - GameConfig.FIXED_DT).coerceAtLeast(0f)
            }

            val extraWalls = mutableListOf<WorldPlatform>()
            if (!boss.isDefeated) {
                extraWalls.add(
                    WorldPlatform(
                        id = "guardian_east_lock",
                        rect = RectF2D(4920f, 0f, 4960f, 1080f),
                        material = SurfaceMaterial.ANCIENT_ROOT,
                        hasMoss = false,
                    )
                )
            }
            if (boss.isEncounterActive) {
                extraWalls.add(
                    WorldPlatform(
                        id = "boss_arena_seal",
                        rect = RectF2D(3828f, 0f, 3868f, 1080f),
                        material = SurfaceMaterial.ANCIENT_ROOT,
                        hasMoss = false,
                    )
                )
            }
            if (bellkeeper.isEncounterActive) {
                extraWalls.add(
                    WorldPlatform(
                        id = "belfry_arena_seal",
                        rect = RectF2D(6064f, 0f, 6100f, 1080f),
                        material = SurfaceMaterial.CRYPT_STONE,
                        hasMoss = false,
                    )
                )
            }
            val activeWorld = if (extraWalls.isNotEmpty()) {
                world.copy(platforms = world.platforms + extraWalls)
            } else {
                world
            }
            physics.step(GameConfig.FIXED_DT, merged, activeWorld, memoryShiftActive = isMemoryShiftActive)
            handleInteract(merged)
            checkAbilityGatesAndBreakables(merged)
            if (physics.isWallSliding) {
                wallSlideSparkTimer -= GameConfig.FIXED_DT
                if (wallSlideSparkTimer <= 0f) {
                    wallSlideSparkTimer = 0.09f
                    particles.emitFootstepDust(physics.x + physics.touchingWallDir * 14f, physics.y - 26f, running = false)
                }
            } else {
                wallSlideSparkTimer = 0f
            }
            updateEnemiesAndCombat(GameConfig.FIXED_DT)
            updateBossAndHazards(GameConfig.FIXED_DT)
            updateBellkeeperAndHazards(GameConfig.FIXED_DT)
            handlePhysicsEvents()

            animation.update(
                dt = GameConfig.FIXED_DT,
                centerX = physics.x,
                feetY = physics.y,
                velX = physics.velX,
                velY = physics.velY,
                facing = physics.facing,
                state = physics.state,
                onFootstep = {
                    val running = kotlin.math.abs(physics.velX) > 215f
                    particles.emitFootstepDust(physics.x, physics.y, running)
                    onEvent?.invoke(WardenEvent.Footstep(physics.x, physics.y, running))
                },
            )

            camera.update(
                dt = GameConfig.FIXED_DT,
                targetX = physics.x,
                targetY = physics.y,
                facing = physics.facing,
                velX = physics.velX,
                viewWidth = viewWidth,
                viewHeight = viewHeight,
            )

            val zone = world.zoneAt(physics.x, physics.y)
            if (zone != lastZone) {
                lastZone = zone
                zoneBannerPulseId++
                if (zone.name !in saveData.discoveredZoneIds) {
                    saveData = saveData.copy(discoveredZoneIds = saveData.discoveredZoneIds + zone.name)
                    onSaveChanged?.invoke(saveData)
                }
            }
            atmosphere.update(GameConfig.FIXED_DT, zone)

            accumulator -= GameConfig.FIXED_DT
            steps++
        }

        updatePopups(clampedDt)

        emberTimer -= clampedDt
        if (emberTimer <= 0f) {
            emberTimer = 0.22f
            for (prop in world.gameplayProps) {
                if (prop.type == PropType.BRAZIER && kotlin.math.abs(prop.x - camera.x) < viewWidth * 0.7f) {
                    particles.emitEmber(prop.x, prop.y - 76f * prop.scale)
                }
            }
        }

        particles.update(clampedDt, settings.quality)
    }

    private fun updateEnemiesAndCombat(dt: Float) {
        // Reset per-swing hit flags on new attack swing
        if (physics.attackSwingId != lastSwingIdTracked) {
            lastSwingIdTracked = physics.attackSwingId
            for (e in enemies) e.hitByCurrentPlayerSwing = false
            boss.hitByCurrentPlayerSwing = false
            bellkeeper.hitByCurrentPlayerSwing = false
        }

        val playerAtk = physics.activeAttackHitbox()
        val playerHurtbox = physics.hitbox

        // 1. Update enemies & resolve Player -> Enemy hits
        for (enemy in enemies) {
            enemy.update(
                dt = dt,
                playerX = physics.x,
                playerY = physics.y,
                playerAlive = physics.isAlive,
                world = world,
                onSpawnProjectile = { proj ->
                    projectiles.add(proj)
                    onCombatEvent?.invoke(CombatSoundEvent.ProjectileFired)
                },
            )

            if (enemy.state == EnemyState.DEAD) continue

            // Player attack hitting enemy
            if (playerAtk != null && !enemy.hitByCurrentPlayerSwing && playerAtk.rect.intersects(enemy.hurtbox)) {
                val kbDir = if (playerAtk.knockbackDirX != 0f) {
                    playerAtk.knockbackDirX
                } else {
                    if (enemy.x >= physics.x) 1f else -1f
                }
                if (enemy.applyHit(playerAtk.damage, kbDir, playerAtk.knockbackX, playerAtk.knockbackY)) {
                    enemy.hitByCurrentPlayerSwing = true
                    physics.gainEcho(playerAtk.echoGain)
                    if (playerAtk.isDownward) {
                        physics.pogoBounce()
                    }
                    val cx = (playerAtk.rect.centerX + enemy.x) * 0.5f
                    val cy = enemy.y - enemy.kind.height * 0.5f
                    particles.emitImpactSparks(cx, cy, playerAtk.isHeavy)
                    camera.addTrauma(playerAtk.cameraTrauma)
                    hitstopTimer = maxOf(hitstopTimer, playerAtk.hitstopSec)
                    popups.add(
                        CombatPopup(
                            text = "${playerAtk.damage}",
                            x = enemy.x,
                            y = enemy.y - enemy.kind.height - 16f,
                            vy = -58f,
                            life = 0.72f,
                            maxLife = 0.72f,
                            kind = if (playerAtk.isHeavy) PopupKind.HEAVY else PopupKind.NORMAL,
                        )
                    )
                    if (!enemy.health.isAlive) {
                        physics.gainEcho(enemy.kind.echoReward)
                        val nextKills = saveData.enemyKillCounts.toMutableMap()
                        val key = enemy.kind.name
                        nextKills[key] = (nextKills[key] ?: 0) + 1
                        saveData = saveData.copy(
                            totalEnemiesDefeated = saveData.totalEnemiesDefeated + 1,
                            enemyKillCounts = nextKills,
                        )
                        particles.emitEchoBurst(enemy.x, enemy.y - enemy.kind.height * 0.5f)
                        hitstopTimer = maxOf(hitstopTimer, 0.085f)
                        onCombatEvent?.invoke(CombatSoundEvent.EnemyDie)
                    } else {
                        onCombatEvent?.invoke(CombatSoundEvent.Hit(playerAtk.isHeavy))
                    }
                }
            }

            // Enemy active attack hitting Player (with Parry check!)
            val enemyAtk = enemy.activeAttackHitbox()
            if (enemyAtk != null && physics.isAlive && enemyAtk.rect.intersects(playerHurtbox)) {
                if (physics.isParryActive && enemyAtk.canBeParried) {
                    enemy.staggerFromParry()
                    physics.grantParryReward()
                    hitstopTimer = 0.11f
                    camera.addTrauma(0.32f)
                    particles.emitParryBurst(physics.x + physics.facing.sign * 20f, physics.y - 38f)
                    popups.add(
                        CombatPopup(
                            text = "PARRY!",
                            x = physics.x,
                            y = physics.y - 84f,
                            vy = -52f,
                            life = 0.85f,
                            maxLife = 0.85f,
                            kind = PopupKind.PARRY,
                        )
                    )
                    onCombatEvent?.invoke(CombatSoundEvent.Parry)
                } else if (physics.applyDamage(enemyAtk.damage, enemyAtk.knockbackDirX, enemyAtk.knockbackX, enemyAtk.knockbackY)) {
                    hitstopTimer = enemyAtk.hitstopSec
                    camera.addTrauma(enemyAtk.cameraTrauma)
                    particles.emitImpactSparks(physics.x, physics.y - 36f, enemyAtk.isHeavy)
                    popups.add(
                        CombatPopup(
                            text = "-${enemyAtk.damage}",
                            x = physics.x,
                            y = physics.y - 80f,
                            vy = -48f,
                            life = 0.78f,
                            maxLife = 0.78f,
                            kind = PopupKind.PLAYER_HURT,
                        )
                    )
                }
            }
        }

        // 2. Update Projectiles & allow slashing/parrying them back!
        for (i in projectiles.indices.reversed()) {
            val proj = projectiles[i]
            proj.x += proj.vx * dt
            proj.y += proj.vy * dt
            proj.life -= dt

            var remove = proj.life <= 0f
            if (!remove) {
                for (platform in world.platforms) {
                    if (!platform.isOneWay && proj.hitbox.intersects(platform.rect)) {
                        particles.emitImpactSparks(proj.x, proj.y, heavy = false)
                        remove = true
                        break
                    }
                }
            }

            if (!remove && !proj.fromPlayer) {
                // Player slash deflects projectile back at sender!
                if (playerAtk != null && proj.hitbox.intersects(playerAtk.rect)) {
                    proj.fromPlayer = true
                    proj.vx = -proj.vx * 1.45f
                    proj.vy = -proj.vy * 1.25f
                    proj.damage = 28
                    proj.life = 1.8f
                    physics.gainEcho(10f)
                    particles.emitParryBurst(proj.x, proj.y)
                    hitstopTimer = 0.055f
                    onCombatEvent?.invoke(CombatSoundEvent.Parry)
                } else if (physics.isAlive && proj.hitbox.intersects(playerHurtbox)) {
                    if (physics.isParryActive) {
                        proj.fromPlayer = true
                        proj.vx = -proj.vx * 1.6f
                        proj.vy = -proj.vy * 1.4f
                        proj.damage = 34
                        proj.life = 2.0f
                        physics.grantParryReward()
                        hitstopTimer = 0.095f
                        particles.emitParryBurst(proj.x, proj.y)
                        popups.add(CombatPopup("PARRY!", physics.x, physics.y - 84f, -52f, 0.85f, 0.85f, PopupKind.PARRY))
                        onCombatEvent?.invoke(CombatSoundEvent.Parry)
                    } else if (physics.applyDamage(proj.damage, if (proj.vx >= 0f) 1f else -1f, 220f, -150f)) {
                        particles.emitImpactSparks(proj.x, proj.y, heavy = false)
                        popups.add(CombatPopup("-${proj.damage}", physics.x, physics.y - 80f, -48f, 0.78f, 0.78f, PopupKind.PLAYER_HURT))
                        remove = true
                    }
                }
            } else if (!remove && proj.fromPlayer) {
                for (enemy in enemies) {
                    if (enemy.state == EnemyState.DEAD) continue
                    if (proj.hitbox.intersects(enemy.hurtbox)) {
                        if (enemy.applyHit(proj.damage, if (proj.vx >= 0f) 1f else -1f, 260f, -120f)) {
                            particles.emitImpactSparks(proj.x, proj.y, heavy = true)
                            popups.add(CombatPopup("${proj.damage}", enemy.x, enemy.y - enemy.kind.height - 16f, -56f, 0.78f, 0.78f, PopupKind.HEAVY))
                            onCombatEvent?.invoke(if (enemy.health.isAlive) CombatSoundEvent.Hit(true) else CombatSoundEvent.EnemyDie)
                        }
                        remove = true
                        break
                    }
                }
                if (!remove && boss.isEncounterActive && proj.hitbox.intersects(boss.hurtbox)) {
                    if (boss.applyHit(proj.damage, isHeavy = true, onEvent = ::handleBossEvent)) {
                        particles.emitImpactSparks(proj.x, proj.y, heavy = true)
                        popups.add(CombatPopup("${proj.damage}", boss.x, boss.y - BossGuardian.HEIGHT - 18f, -56f, 0.85f, 0.85f, PopupKind.HEAVY))
                        onCombatEvent?.invoke(CombatSoundEvent.Hit(true))
                    }
                    remove = true
                }
                if (!remove && bellkeeper.isEncounterActive && proj.hitbox.intersects(bellkeeper.hurtbox)) {
                    if (bellkeeper.applyHit(proj.damage, isHeavy = true, onEvent = ::handleBellkeeperEvent)) {
                        particles.emitImpactSparks(proj.x, proj.y, heavy = true)
                        popups.add(CombatPopup("${proj.damage}", bellkeeper.x, bellkeeper.y - BellkeeperBoss.HEIGHT - 18f, -56f, 0.85f, 0.85f, PopupKind.HEAVY))
                        onCombatEvent?.invoke(CombatSoundEvent.Hit(true))
                    }
                    remove = true
                }
            }

            if (remove) projectiles.removeAt(i)
        }
    }

    private fun updateBossAndHazards(dt: Float) {
        // Fair respawn: auto-bind the Ruins shrine right outside the arena if player passes it before fighting
        if (physics.x in 3440f..3720f && physics.isAlive && !boss.isDefeated && activeCheckpointId == "shrine_crypt") {
            val ruinsShrine = world.interactables.firstOrNull { it.id == "shrine_ruins" }
            if (ruinsShrine != null) {
                physics.setCheckpoint(ruinsShrine.x, ruinsShrine.y - 6f)
                activeCheckpointId = ruinsShrine.id
                world = world.copy(
                    interactables = world.interactables.map {
                        if (it.id == ruinsShrine.id) it.copy(activated = true) else it
                    }
                )
                saveData = saveData.copy(
                    checkpointId = ruinsShrine.id,
                    checkpointX = ruinsShrine.x,
                    checkpointY = ruinsShrine.y - 6f,
                    activatedShrineIds = saveData.activatedShrineIds + ruinsShrine.id,
                )
                onSaveChanged?.invoke(saveData)
            }
        }

        // Trigger encounter once player crosses the Sanctum threshold
        if (physics.x >= 3940f && physics.isAlive && boss.state == BossState.DORMANT) {
            boss.awaken(::handleBossEvent)
        }

        boss.update(
            dt = dt,
            playerX = physics.x,
            playerY = physics.y,
            playerAlive = physics.isAlive,
            onSpawnProjectile = { proj ->
                projectiles.add(proj)
                onCombatEvent?.invoke(CombatSoundEvent.ProjectileFired)
            },
            onEvent = ::handleBossEvent,
        )

        if (!boss.isEncounterActive) return

        val playerAtk = physics.activeAttackHitbox()
        val playerHurtbox = physics.hitbox

        // Player melee hitting Boss
        if (playerAtk != null && !boss.hitByCurrentPlayerSwing && playerAtk.rect.intersects(boss.hurtbox)) {
            if (boss.applyHit(playerAtk.damage, playerAtk.isHeavy, ::handleBossEvent)) {
                boss.hitByCurrentPlayerSwing = true
                physics.gainEcho(playerAtk.echoGain)
                if (playerAtk.isDownward) physics.pogoBounce()
                val cx = (playerAtk.rect.centerX + boss.x) * 0.5f
                val cy = boss.y - BossGuardian.HEIGHT * 0.45f
                val crit = boss.state == BossState.STAGGERED
                particles.emitRootboundHitBurst(cx, cy, playerAtk.isHeavy || crit)
                camera.addTrauma(playerAtk.cameraTrauma)
                hitstopTimer = maxOf(hitstopTimer, if (crit) 0.085f else playerAtk.hitstopSec)
                val shownDmg = if (crit) (playerAtk.damage * 1.4f).toInt() else playerAtk.damage
                popups.add(
                    CombatPopup(
                        text = if (crit) "$shownDmg!" else "$shownDmg",
                        x = boss.x,
                        y = boss.y - BossGuardian.HEIGHT - 20f,
                        vy = -60f,
                        life = 0.78f,
                        maxLife = 0.78f,
                        kind = if (crit || playerAtk.isHeavy) PopupKind.HEAVY else PopupKind.NORMAL,
                    )
                )
                onCombatEvent?.invoke(CombatSoundEvent.Hit(playerAtk.isHeavy || crit))
            }
        }

        // Boss melee attack hitting Player (with Parry stagger!)
        val bossAtk = boss.activeAttackHitbox()
        if (bossAtk != null && physics.isAlive && bossAtk.rect.intersects(playerHurtbox)) {
            if (physics.isParryActive && bossAtk.canBeParried) {
                boss.staggerFromParry(::handleBossEvent)
                physics.grantParryReward()
                hitstopTimer = 0.13f
                camera.addTrauma(0.38f)
                particles.emitParryBurst(physics.x + physics.facing.sign * 22f, physics.y - 42f)
                popups.add(CombatPopup("PARRY!", physics.x, physics.y - 88f, -54f, 0.9f, 0.9f, PopupKind.PARRY))
                onCombatEvent?.invoke(CombatSoundEvent.Parry)
            } else if (physics.applyDamage(
                    bossAtk.damage,
                    if (bossAtk.knockbackDirX != 0f) bossAtk.knockbackDirX else if (physics.x >= boss.x) 1f else -1f,
                    bossAtk.knockbackX,
                    bossAtk.knockbackY,
                )
            ) {
                hitstopTimer = bossAtk.hitstopSec
                camera.addTrauma(bossAtk.cameraTrauma)
                particles.emitImpactSparks(physics.x, physics.y - 38f, heavy = true)
                popups.add(CombatPopup("-${bossAtk.damage}", physics.x, physics.y - 82f, -48f, 0.78f, 0.78f, PopupKind.PLAYER_HURT))
            }
        }

        // Rising ground root spikes hazard collision
        for (sp in boss.spikes) {
            val hb = sp.hitbox ?: continue
            if (!sp.didHitPlayer && physics.isAlive && hb.intersects(playerHurtbox)) {
                sp.didHitPlayer = true
                if (physics.applyDamage(sp.damage, if (physics.x >= sp.x) 1f else -1f, 220f, -260f)) {
                    hitstopTimer = 0.06f
                    camera.addTrauma(0.28f)
                    particles.emitImpactSparks(physics.x, physics.y - 32f, heavy = true)
                    popups.add(CombatPopup("-${sp.damage}", physics.x, physics.y - 82f, -48f, 0.78f, 0.78f, PopupKind.PLAYER_HURT))
                }
            }
        }

        // Falling ceiling boulders & roots collision
        for (rk in boss.fallingRocks) {
            val hb = rk.hitbox ?: continue
            if (!rk.didHitPlayer && physics.isAlive && hb.intersects(playerHurtbox)) {
                rk.didHitPlayer = true
                if (physics.applyDamage(rk.damage, if (physics.x >= rk.x) 1f else -1f, 200f, -220f)) {
                    hitstopTimer = 0.07f
                    camera.addTrauma(0.32f)
                    particles.emitRootboundHitBurst(physics.x, physics.y - 36f, heavy = true)
                    popups.add(CombatPopup("-${rk.damage}", physics.x, physics.y - 82f, -48f, 0.78f, 0.78f, PopupKind.PLAYER_HURT))
                }
            }
        }
    }

    private fun updateBellkeeperAndHazards(dt: Float) {
        if (physics.x >= 6190f && physics.isAlive && bellkeeper.state == BellkeeperState.DORMANT) {
            bellkeeper.awaken(::handleBellkeeperEvent)
        }

        bellkeeper.update(
            dt = dt,
            playerX = physics.x,
            playerY = physics.y,
            playerAlive = physics.isAlive,
            onSpawnProjectile = { proj ->
                projectiles.add(proj)
                onCombatEvent?.invoke(CombatSoundEvent.SonarWave)
            },
            onEvent = ::handleBellkeeperEvent,
        )

        if (!bellkeeper.isEncounterActive) return

        val playerAtk = physics.activeAttackHitbox()
        val playerHurtbox = physics.hitbox

        if (playerAtk != null && !bellkeeper.hitByCurrentPlayerSwing && playerAtk.rect.intersects(bellkeeper.hurtbox)) {
            if (bellkeeper.applyHit(playerAtk.damage, playerAtk.isHeavy, ::handleBellkeeperEvent)) {
                bellkeeper.hitByCurrentPlayerSwing = true
                physics.gainEcho(playerAtk.echoGain)
                if (playerAtk.isDownward) physics.pogoBounce()
                val cx = (playerAtk.rect.centerX + bellkeeper.x) * 0.5f
                val cy = bellkeeper.y - BellkeeperBoss.HEIGHT * 0.5f
                val crit = bellkeeper.state == BellkeeperState.STAGGERED
                particles.emitImpactSparks(cx, cy, playerAtk.isHeavy || crit)
                camera.addTrauma(playerAtk.cameraTrauma)
                hitstopTimer = maxOf(hitstopTimer, if (crit) 0.085f else playerAtk.hitstopSec)
                val shownDmg = if (crit) (playerAtk.damage * 1.45f).toInt() else playerAtk.damage
                popups.add(
                    CombatPopup(
                        text = if (crit) "$shownDmg!" else "$shownDmg",
                        x = bellkeeper.x,
                        y = bellkeeper.y - BellkeeperBoss.HEIGHT - 20f,
                        vy = -60f,
                        life = 0.78f,
                        maxLife = 0.78f,
                        kind = if (crit || playerAtk.isHeavy) PopupKind.HEAVY else PopupKind.NORMAL,
                    )
                )
                onCombatEvent?.invoke(CombatSoundEvent.Hit(playerAtk.isHeavy || crit))
            }
        }

        val bellAtk = bellkeeper.activeAttackHitbox()
        if (bellAtk != null && physics.isAlive && bellAtk.rect.intersects(playerHurtbox)) {
            if (physics.isParryActive && bellAtk.canBeParried) {
                bellkeeper.staggerFromParry(::handleBellkeeperEvent)
                physics.grantParryReward()
                hitstopTimer = 0.13f
                camera.addTrauma(0.38f)
                particles.emitParryBurst(physics.x + physics.facing.sign * 22f, physics.y - 42f)
                popups.add(CombatPopup("PARRY!", physics.x, physics.y - 88f, -54f, 0.9f, 0.9f, PopupKind.PARRY))
                onCombatEvent?.invoke(CombatSoundEvent.Parry)
            } else if (physics.applyDamage(
                    bellAtk.damage,
                    if (bellAtk.knockbackDirX != 0f) bellAtk.knockbackDirX else if (physics.x >= bellkeeper.x) 1f else -1f,
                    bellAtk.knockbackX,
                    bellAtk.knockbackY,
                )
            ) {
                hitstopTimer = bellAtk.hitstopSec
                camera.addTrauma(bellAtk.cameraTrauma)
                particles.emitImpactSparks(physics.x, physics.y - 38f, heavy = true)
                popups.add(CombatPopup("-${bellAtk.damage}", physics.x, physics.y - 82f, -48f, 0.78f, 0.78f, PopupKind.PLAYER_HURT))
            }
        }

        for (sw in bellkeeper.sonarWaves) {
            if (!sw.didHitPlayer && physics.isAlive && sw.hitbox.intersects(playerHurtbox)) {
                sw.didHitPlayer = true
                if (physics.applyDamage(sw.damage, sw.dir, 260f, -210f)) {
                    hitstopTimer = 0.06f
                    camera.addTrauma(0.28f)
                    particles.emitImpactSparks(physics.x, physics.y - 34f, heavy = false)
                    popups.add(CombatPopup("-${sw.damage}", physics.x, physics.y - 82f, -48f, 0.78f, 0.78f, PopupKind.PLAYER_HURT))
                }
            }
        }
    }

    private fun handleBossEvent(event: BossEvent) {
        val strings = GameStrings.forLanguage(activeLanguage)
        when (event) {
            BossEvent.Awakened -> {
                camera.addTrauma(0.55f)
                particles.emitEchoBurst(boss.x, boss.y - 90f)
                toastMessage = ToastMessage.REWARD_UNLOCKED
                customToastText = strings.toastGuardianAwakened
                toastTimer = 2.8f
            }
            is BossEvent.PhaseChanged -> {
                camera.addTrauma(0.60f)
                particles.emitEchoBurst(boss.x, boss.y - 100f)
                toastMessage = ToastMessage.REALITY_SHIFTED
                customToastText = strings.toastGuardianPhase(event.newPhase)
                toastTimer = 2.4f
            }
            BossEvent.HeavySlam -> {
                camera.addTrauma(0.45f)
                particles.emitLandingBurst(boss.x + boss.facing.sign * 85f, boss.groundY, heavy = true)
            }
            BossEvent.CeilingFall -> {
                camera.addTrauma(0.24f)
                particles.emitLandingBurst(boss.fallingRocks.lastOrNull { it.hasImpacted }?.x ?: boss.x, boss.groundY, heavy = true)
            }
            BossEvent.Roar -> {
                camera.addTrauma(0.32f)
            }
            BossEvent.ThornShot -> Unit
            BossEvent.Defeated -> {
                hitstopTimer = 0.16f
                camera.addTrauma(0.75f)
                particles.emitEchoBurst(boss.x, boss.y - 96f)
                particles.emitRootboundHitBurst(boss.x, boss.y - 108f, heavy = true)
                particles.emitHealBurst(boss.x, boss.y - 72f)
                val nextInv = saveData.inventoryCounts.toMutableMap()
                nextInv["item_echo_vial"] = (nextInv["item_echo_vial"] ?: 0) + 1
                nextInv["item_ancient_ember"] = (nextInv["item_ancient_ember"] ?: 0) + 1
                val nextKills = saveData.enemyKillCounts.toMutableMap()
                nextKills[BossGuardian.BOSS_ID] = (nextKills[BossGuardian.BOSS_ID] ?: 0) + 1
                val nextAbilities = saveData.unlockedAbilities + TraversalAbility.WALL_CLIMB.id
                val unlockedNewWallClimb = TraversalAbility.WALL_CLIMB.id !in saveData.unlockedAbilities
                saveData = saveData.copy(
                    defeatedBossIds = saveData.defeatedBossIds + BossGuardian.BOSS_ID,
                    unlockedRelicIds = saveData.unlockedRelicIds + "relic_guardian_crown",
                    collectedMemoryIds = saveData.collectedMemoryIds + "memory_rootbound_guardian",
                    unlockedAbilities = nextAbilities,
                    inventoryCounts = nextInv,
                    enemyKillCounts = nextKills,
                )
                syncPhysicsProgression()
                onSaveChanged?.invoke(saveData)
                if (unlockedNewWallClimb) {
                    pendingWallClimbBanner = true
                }
            }
        }
        onBossEvent?.invoke(event)
        onBossIdEvent?.invoke(BossGuardian.BOSS_ID, event)
    }

    private fun handleBellkeeperEvent(event: BossEvent) {
        val strings = GameStrings.forLanguage(activeLanguage)
        when (event) {
            BossEvent.Awakened -> {
                camera.addTrauma(0.55f)
                particles.emitEchoBurst(bellkeeper.x, bellkeeper.y - 80f)
                onCombatEvent?.invoke(CombatSoundEvent.BellToll)
                toastMessage = ToastMessage.REWARD_UNLOCKED
                customToastText = strings.toastBellkeeperAwakened
                toastTimer = 2.8f
            }
            is BossEvent.PhaseChanged -> {
                camera.addTrauma(0.60f)
                particles.emitEchoBurst(bellkeeper.x, bellkeeper.y - 88f)
                onCombatEvent?.invoke(CombatSoundEvent.BellToll)
                toastMessage = ToastMessage.REALITY_SHIFTED
                customToastText = strings.toastBellkeeperPhase(event.newPhase)
                toastTimer = 2.4f
            }
            BossEvent.HeavySlam -> {
                camera.addTrauma(0.45f)
                onCombatEvent?.invoke(CombatSoundEvent.BellToll)
                particles.emitLandingBurst(bellkeeper.x, bellkeeper.groundY, heavy = true)
            }
            BossEvent.CeilingFall -> Unit
            BossEvent.Roar -> {
                camera.addTrauma(0.32f)
            }
            BossEvent.ThornShot -> {
                onCombatEvent?.invoke(CombatSoundEvent.SonarWave)
            }
            BossEvent.Defeated -> {
                hitstopTimer = 0.16f
                camera.addTrauma(0.75f)
                onCombatEvent?.invoke(CombatSoundEvent.BellToll)
                particles.emitEchoBurst(bellkeeper.x, bellkeeper.y - 80f)
                particles.emitHealBurst(bellkeeper.x, bellkeeper.y - 60f)
                val nextInv = saveData.inventoryCounts.toMutableMap()
                nextInv["item_echo_vial"] = (nextInv["item_echo_vial"] ?: 0) + 1
                val nextKills = saveData.enemyKillCounts.toMutableMap()
                nextKills[BellkeeperBoss.BOSS_ID] = (nextKills[BellkeeperBoss.BOSS_ID] ?: 0) + 1
                saveData = saveData.copy(
                    defeatedBossIds = saveData.defeatedBossIds + BellkeeperBoss.BOSS_ID,
                    unlockedRelicIds = saveData.unlockedRelicIds + "relic_belfry_heart",
                    inventoryCounts = nextInv,
                    enemyKillCounts = nextKills,
                )
                onSaveChanged?.invoke(saveData)
            }
        }
        onBossEvent?.invoke(event)
        onBossIdEvent?.invoke(BellkeeperBoss.BOSS_ID, event)
    }

    private fun updatePopups(dt: Float) {
        for (i in popups.indices.reversed()) {
            val p = popups[i]
            p.y += p.vy * dt
            p.vy *= 0.92f
            p.life -= dt
            if (p.life <= 0f) popups.removeAt(i)
        }
    }

    private fun handlePhysicsEvents() {
        for (event in physics.drainEvents()) {
            when (event) {
                is WardenEvent.Jumped -> {
                    particles.emitJumpBurst(event.x, event.y, event.isDoubleJump)
                    animation.triggerSquash(if (event.isDoubleJump) 0.80f else 0.84f, if (event.isDoubleJump) 1.24f else 1.18f)
                }
                is WardenEvent.Landed -> {
                    particles.emitLandingBurst(event.x, event.y, event.heavy)
                    animation.triggerSquash(if (event.heavy) 1.28f else 1.14f, if (event.heavy) 0.74f else 0.88f)
                    if (event.heavy) camera.addTrauma(0.32f)
                }
                is WardenEvent.Dashed -> {
                    particles.emitDashTrail(event.x, event.y, event.dir)
                    animation.triggerSquash(1.22f, 0.82f)
                    camera.addTrauma(0.18f)
                }
                is WardenEvent.EchoPulse -> {
                    particles.emitEchoBurst(event.x, event.y)
                    camera.addTrauma(0.28f)
                }
                is WardenEvent.Healed -> {
                    particles.emitHealBurst(event.x, event.y)
                    popups.add(CombatPopup("+${event.amount}", physics.x, physics.y - 84f, -45f, 0.85f, 0.85f, PopupKind.HEAL))
                }
                is WardenEvent.Attacked -> {
                    camera.addTrauma(if (event.isHeavy) 0.16f else 0.08f)
                }
                is WardenEvent.Died -> {
                    if (!deathNotified) {
                        deathNotified = true
                        onPlayerDied?.invoke()
                    }
                }
                is WardenEvent.Respawned -> {
                    deathNotified = false
                    animation.reset(physics.x, physics.y - 46f)
                    camera.snapTo(physics.x, physics.y, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT)
                }
                is WardenEvent.Footstep, is WardenEvent.ParryRaised, is WardenEvent.Hurt -> Unit
            }
            onEvent?.invoke(event)
        }
    }

    fun applySaveData(data: SaveData) {
        saveData = data
        activeCheckpointId = data.checkpointId
        physics.setCheckpoint(data.checkpointX, data.checkpointY)
        physics.applyModifiers(
            EquipmentModifiers.compute(data.equippedWeaponId, data.equippedRelicIds),
            SkillModifiers.compute(data.unlockedSkillIds),
        )
        syncPhysicsProgression()
        world = world.copy(
            interactables = world.interactables.map { item ->
                val done = when (item.type) {
                    InteractableType.SHRINE_CHECKPOINT -> item.id in data.activatedShrineIds
                    InteractableType.MEMORY_FRAGMENT -> item.id in data.collectedMemoryIds
                    InteractableType.RELIC_CHEST -> item.id in data.openedChestIds
                    InteractableType.ABILITY_ALTAR -> item.rewardId != null && item.rewardId in data.unlockedAbilities
                }
                item.copy(activated = done)
            }
        )
        if (BossGuardian.BOSS_ID in data.defeatedBossIds) {
            boss.markAlreadyDefeated()
        } else {
            boss.resetToDormant()
        }
        if (BellkeeperBoss.BOSS_ID in data.defeatedBossIds) {
            bellkeeper.markAlreadyDefeated()
        } else {
            bellkeeper.resetToDormant()
        }
        respawnAtCheckpoint()
    }

    private fun syncPhysicsProgression() {
        physics.syncProgression(
            abilities = saveData.unlockedAbilities
                .mapNotNull { TraversalAbility.fromId(it) }
                .toSet(),
            openedDoors = saveData.openedRuneDoors,
        )
    }

    fun consumePendingWallClimbAbility(): TraversalAbility? {
        if (!pendingWallClimbBanner) return null
        pendingWallClimbBanner = false
        return TraversalAbility.WALL_CLIMB
    }

    fun unlockAbility(ability: TraversalAbility): Boolean {
        if (ability.id in saveData.unlockedAbilities) return false
        val next = saveData.unlockedAbilities + ability.id
        saveData = saveData.copy(unlockedAbilities = next)
        syncPhysicsProgression()
        world = world.copy(
            interactables = world.interactables.map { item ->
                if (item.type == InteractableType.ABILITY_ALTAR && item.rewardId == ability.id) {
                    item.copy(activated = true)
                } else item
            }
        )
        particles.emitEchoBurst(physics.x, physics.y - 42f)
        particles.emitHealBurst(physics.x, physics.y - 36f)
        camera.addTrauma(0.32f)
        onSaveChanged?.invoke(saveData)
        onInteractActivated?.invoke(InteractableType.ABILITY_ALTAR)
        onAbilityUnlocked?.invoke(ability)
        return true
    }

    private fun checkAbilityGatesAndBreakables(input: InputState) {
        val strings = GameStrings.forLanguage(activeLanguage)
        val playerAtk = physics.activeAttackHitbox()
        val pBox = physics.hitbox

        for (platform in world.platforms) {
            if (platform.id in saveData.openedRuneDoors) continue

            // 1. Cracked floors / ceilings shattered exclusively by DOWN_STRIKE
            if (platform.breakableByDownStrike) {
                val hitByDownStrike = playerAtk != null && playerAtk.isDownward && playerAtk.rect.intersects(platform.rect)
                if (hitByDownStrike) {
                    val nextDoors = saveData.openedRuneDoors + platform.id
                    saveData = saveData.copy(openedRuneDoors = nextDoors)
                    syncPhysicsProgression()
                    physics.pogoBounce()
                    hitstopTimer = 0.08f
                    camera.addTrauma(0.45f)
                    particles.emitLandingBurst(platform.rect.centerX, platform.rect.centerY, heavy = true)
                    particles.emitEchoBurst(platform.rect.centerX, platform.rect.centerY)
                    toastMessage = ToastMessage.REWARD_UNLOCKED
                    customToastText = strings.toastFloorShattered
                    toastTimer = 2.8f
                    onSaveChanged?.invoke(saveData)
                    onCombatEvent?.invoke(CombatSoundEvent.Hit(heavy = true))
                    continue
                }
                // Gentle discovery hint if player stands on cracked stone without DOWN_STRIKE yet
                val standingNear = pBox.right > platform.rect.left && pBox.left < platform.rect.right &&
                    kotlin.math.abs(pBox.bottom - platform.rect.top) < 6f
                if (standingNear && !physics.hasAbility(TraversalAbility.DOWN_STRIKE) && gateHintCooldown <= 0f) {
                    gateHintCooldown = 4.2f
                    toastMessage = ToastMessage.MEMORY_ECHO
                    customToastText = strings.toastCrackedFloorHint
                    toastTimer = 2.8f
                }
                continue
            }

            // 2. Rune-sealed doors opened by possessing the required ability
            val reqId = platform.requiredAbility
            if (reqId != null) {
                val reqAbility = TraversalAbility.fromId(reqId) ?: continue
                val nearDoor = pBox.expand(42f).intersects(platform.rect)
                if (nearDoor) {
                    if (physics.hasAbility(reqAbility)) {
                        val nextDoors = saveData.openedRuneDoors + platform.id
                        saveData = saveData.copy(openedRuneDoors = nextDoors)
                        syncPhysicsProgression()
                        camera.addTrauma(0.32f)
                        particles.emitEchoBurst(platform.rect.centerX, platform.rect.centerY)
                        particles.emitRootboundHitBurst(platform.rect.centerX, platform.rect.centerY, heavy = true)
                        toastMessage = ToastMessage.REALITY_SHIFTED
                        customToastText = strings.toastRuneDoorOpened(reqAbility.title(activeLanguage))
                        toastTimer = 2.8f
                        onSaveChanged?.invoke(saveData)
                        onInteractActivated?.invoke(InteractableType.ABILITY_ALTAR)
                    } else if (gateHintCooldown <= 0f || input.interactJustPressed) {
                        gateHintCooldown = 3.0f
                        toastMessage = ToastMessage.MEMORY_ECHO
                        customToastText = strings.toastRuneDoorLocked(reqAbility.subtitle(activeLanguage))
                        toastTimer = 2.6f
                    }
                }
                continue
            }

            // 3. Permanent shortcuts connecting visited zones (open on approach from the unlocked side)
            if (platform.isShortcutGate && pBox.expand(36f).intersects(platform.rect)) {
                val nextDoors = saveData.openedRuneDoors + platform.id
                saveData = saveData.copy(openedRuneDoors = nextDoors)
                syncPhysicsProgression()
                camera.addTrauma(0.24f)
                particles.emitEchoBurst(platform.rect.centerX, platform.rect.centerY)
                toastMessage = ToastMessage.CHECKPOINT_SAVED
                customToastText = strings.toastShortcutOpened
                toastTimer = 2.6f
                onSaveChanged?.invoke(saveData)
                onInteractActivated?.invoke(InteractableType.SHRINE_CHECKPOINT)
            }
        }
    }

    fun activateRealityShift(freeTrigger: Boolean = false): Boolean {
        if (!freeTrigger && saveData.collectedMemoryIds.isEmpty()) return false
        val duration = GameCatalog.BASE_MEMORY_SHIFT_DURATION *
            physics.modifiers.memoryDurationMult *
            physics.skillModifiers.memoryDurationMult
        memoryShiftTotal = duration
        memoryShiftRemaining = duration
        particles.emitEchoBurst(physics.x, physics.y - 36f)
        camera.addTrauma(0.28f)
        toastMessage = ToastMessage.REALITY_SHIFTED
        customToastText = GameStrings.forLanguage(activeLanguage).toastRealityShifted
        toastTimer = 3.2f
        onInteractActivated?.invoke(InteractableType.MEMORY_FRAGMENT)
        return true
    }

    fun availableSkillPoints(): Int {
        val earned = SkillTreeCatalog.earnedSkillPoints(
            totalEnemiesDefeated = saveData.totalEnemiesDefeated,
            collectedMemories = saveData.collectedMemoryIds.size,
            defeatedBosses = saveData.defeatedBossIds.size,
        )
        return (earned - SkillTreeCatalog.spentSkillPoints(saveData.unlockedSkillIds)).coerceAtLeast(0)
    }

    fun unlockSkill(skillId: String): Boolean {
        val node = SkillTreeCatalog.nodeById(skillId) ?: return false
        if (!SkillTreeCatalog.canUnlock(node, saveData.unlockedSkillIds, availableSkillPoints())) return false
        val nextUnlocked = saveData.unlockedSkillIds + skillId
        saveData = saveData.copy(unlockedSkillIds = nextUnlocked)
        physics.applyModifiers(
            EquipmentModifiers.compute(saveData.equippedWeaponId, saveData.equippedRelicIds),
            SkillModifiers.compute(nextUnlocked),
        )
        particles.emitEchoBurst(physics.x, physics.y - 40f)
        toastMessage = ToastMessage.REWARD_UNLOCKED
        customToastText = node.name(activeLanguage)
        toastTimer = 2.4f
        onSaveChanged?.invoke(saveData)
        return true
    }

    fun equipWeapon(weaponId: String): Boolean {
        if (weaponId !in saveData.unlockedWeaponIds) return false
        saveData = saveData.copy(equippedWeaponId = weaponId)
        physics.applyModifiers(
            EquipmentModifiers.compute(saveData.equippedWeaponId, saveData.equippedRelicIds),
            SkillModifiers.compute(saveData.unlockedSkillIds),
        )
        onSaveChanged?.invoke(saveData)
        return true
    }

    fun toggleRelic(relicId: String): Boolean {
        if (relicId !in saveData.unlockedRelicIds) return false
        val current = saveData.equippedRelicIds.toMutableList()
        if (relicId in current) {
            current.remove(relicId)
        } else {
            if (current.size >= GameCatalog.MAX_EQUIPPED_RELICS) current.removeAt(0)
            current.add(relicId)
        }
        saveData = saveData.copy(equippedRelicIds = current)
        physics.applyModifiers(
            EquipmentModifiers.compute(saveData.equippedWeaponId, saveData.equippedRelicIds),
            SkillModifiers.compute(saveData.unlockedSkillIds),
        )
        onSaveChanged?.invoke(saveData)
        return true
    }

    fun useItem(itemId: String): Boolean {
        val qty = saveData.inventoryCounts[itemId] ?: 0
        if (qty <= 0) return false
        val def = GameCatalog.itemById(itemId) ?: return false
        if (!def.consumable) return false
        if (itemId == "item_echo_vial") {
            physics.applyConsumableVial()
        }
        val nextInv = saveData.inventoryCounts.toMutableMap()
        nextInv[itemId] = (qty - 1).coerceAtLeast(0)
        saveData = saveData.copy(inventoryCounts = nextInv)
        toastMessage = ToastMessage.REWARD_UNLOCKED
        customToastText = GameStrings.forLanguage(activeLanguage).toastItemUsed(GameCatalog.itemName(def.id, activeLanguage))
        toastTimer = 2.0f
        onSaveChanged?.invoke(saveData)
        return true
    }

    fun resetProgress() {
        world = WorldBuilder.buildForgottenWoods()
        enemies.clear()
        enemies.addAll(world.enemySpawns.map { EnemyEntity(it) })
        projectiles.clear()
        popups.clear()
        memoryShiftRemaining = 0f
        memoryShiftTotal = GameCatalog.BASE_MEMORY_SHIFT_DURATION
        toastMessage = null
        customToastText = null
        toastTimer = 0f
        lastZone = ZoneId.CRYPT
        zoneBannerPulseId++
        boss.resetToDormant()
        bellkeeper.resetToDormant()
        applySaveData(SaveData())
        onSaveChanged?.invoke(saveData)
    }

    private fun handleInteract(input: InputState) {
        if (!input.interactJustPressed) return
        val target = findNearbyInteractable() ?: return
        when (target.type) {
            InteractableType.SHRINE_CHECKPOINT -> {
                physics.setCheckpoint(target.x, target.y - 6f)
                physics.restoreFullVitals()
                enemies.forEach { it.respawn() }
                projectiles.clear()
                activeCheckpointId = target.id
                world = world.copy(
                    interactables = world.interactables.map {
                        if (it.id == target.id) it.copy(activated = true) else it
                    }
                )
                saveData = saveData.copy(
                    checkpointId = target.id,
                    checkpointX = target.x,
                    checkpointY = target.y - 6f,
                    activatedShrineIds = saveData.activatedShrineIds + target.id,
                )
                onSaveChanged?.invoke(saveData)
                particles.emitHealBurst(target.x, target.y - 46f)
                toastMessage = ToastMessage.CHECKPOINT_SAVED
                customToastText = null
                toastTimer = 2.6f
                camera.addTrauma(0.2f)
                onInteractActivated?.invoke(target.type)
            }
            InteractableType.MEMORY_FRAGMENT -> {
                if (!target.activated) {
                    world = world.copy(
                        interactables = world.interactables.map {
                            if (it.id == target.id) it.copy(activated = true) else it
                        }
                    )
                    physics.gainEcho(35f)
                    saveData = saveData.copy(
                        collectedMemoryIds = saveData.collectedMemoryIds + target.id,
                    )
                    onSaveChanged?.invoke(saveData)
                    activateRealityShift(freeTrigger = true)
                    toastMessage = ToastMessage.MEMORY_ECHO
                    customToastText = null
                    toastTimer = 4.2f
                    camera.addTrauma(0.35f)
                }
            }
            InteractableType.RELIC_CHEST -> {
                if (!target.activated) {
                    world = world.copy(
                        interactables = world.interactables.map {
                            if (it.id == target.id) it.copy(activated = true) else it
                        }
                    )
                    val rewardId = target.rewardId
                    val strings = GameStrings.forLanguage(activeLanguage)
                    var rewardLabel = strings.toastTreasure
                    var nextWeapons = saveData.unlockedWeaponIds
                    var nextRelics = saveData.unlockedRelicIds
                    if (rewardId != null) {
                        val weapon = GameCatalog.weapons.firstOrNull { it.id == rewardId }
                        val relic = GameCatalog.relics.firstOrNull { it.id == rewardId }
                        when {
                            weapon != null -> {
                                nextWeapons = nextWeapons + weapon.id
                                rewardLabel = strings.toastWeaponUnlocked(GameCatalog.weaponName(weapon.id, activeLanguage))
                            }
                            relic != null -> {
                                nextRelics = nextRelics + relic.id
                                rewardLabel = strings.toastRelicUnlocked(GameCatalog.relicName(relic.id, activeLanguage))
                            }
                        }
                    }
                    saveData = saveData.copy(
                        openedChestIds = saveData.openedChestIds + target.id,
                        unlockedWeaponIds = nextWeapons,
                        unlockedRelicIds = nextRelics,
                    )
                    onSaveChanged?.invoke(saveData)
                    particles.emitHealBurst(target.x, target.y - 34f)
                    toastMessage = ToastMessage.REWARD_UNLOCKED
                    customToastText = rewardLabel
                    toastTimer = 3.6f
                    camera.addTrauma(0.22f)
                    onInteractActivated?.invoke(target.type)
                }
            }
            InteractableType.ABILITY_ALTAR -> {
                if (!target.activated) {
                    val ability = TraversalAbility.fromId(target.rewardId)
                    if (ability != null) {
                        unlockAbility(ability)
                    }
                }
            }
        }
    }

    private fun findNearbyInteractable() = world.interactables.firstOrNull { item ->
        if ((item.type == InteractableType.MEMORY_FRAGMENT || item.type == InteractableType.RELIC_CHEST || item.type == InteractableType.ABILITY_ALTAR) && item.activated) {
            return@firstOrNull false
        }
        hypot(item.x - physics.x, (item.y - 36f) - (physics.y - 34f)) <= item.radius
    }

    fun respawnAtCheckpoint() {
        deathNotified = false
        projectiles.clear()
        popups.clear()
        enemies.forEach { it.respawn() }
        if (!boss.isDefeated) {
            boss.resetToDormant()
        }
        if (!bellkeeper.isDefeated) {
            bellkeeper.resetToDormant()
        }
        physics.respawnAtCheckpoint()
        animation.reset(physics.x, physics.y - 46f)
        particles.emitEchoBurst(physics.x, physics.y - 36f)
    }

    fun buildHudSnapshot(): PlayerHudSnapshot {
        val nearby = findNearbyInteractable()
        val prompt = when (nearby?.type) {
            InteractableType.SHRINE_CHECKPOINT -> InteractPrompt.SHRINE
            InteractableType.MEMORY_FRAGMENT -> InteractPrompt.MEMORY
            InteractableType.RELIC_CHEST -> InteractPrompt.CHEST
            InteractableType.ABILITY_ALTAR -> InteractPrompt.ABILITY
            null -> null
        }
        val totalMemories = world.interactables.count { it.type == InteractableType.MEMORY_FRAGMENT }
        val foundMemories = world.interactables.count { it.type == InteractableType.MEMORY_FRAGMENT && it.activated }
        val defeated = enemies.count { !it.health.isAlive }

        val bellActive = bellkeeper.isEncounterActive
        val guardianActive = boss.isEncounterActive
        val activeBossId = when {
            bellActive -> BellkeeperBoss.BOSS_ID
            guardianActive -> BossGuardian.BOSS_ID
            else -> null
        }

        return PlayerHudSnapshot(
            hp = physics.hp,
            maxHp = physics.health.maxHp,
            echoEnergy = physics.echoEnergy,
            maxEcho = GameConfig.MAX_ECHO,
            currentZone = lastZone,
            wardenState = physics.state,
            facing = physics.facing,
            posX = physics.x,
            posY = physics.y,
            velX = physics.velX,
            velY = physics.velY,
            onGround = physics.onGround,
            coyoteRemaining = physics.coyoteTimer,
            jumpBufferRemaining = physics.jumpBufferTimer,
            canDoubleJump = physics.canDoubleJump,
            dashCooldown = physics.dashCooldownTimer,
            parryCooldown = physics.parryCooldownTimer,
            comboStep = physics.comboStep,
            isChargingHeavy = physics.isChargingHeavy,
            enemiesDefeated = defeated,
            totalEnemies = enemies.size,
            fps = currentFps,
            activeParticles = particles.activeCount,
            nearbyInteractPrompt = prompt,
            toastMessageKey = toastMessage,
            memoriesFound = foundMemories,
            totalMemories = totalMemories,
            memoryShiftRemaining = memoryShiftRemaining,
            memoryShiftTotal = memoryShiftTotal,
            zoneBannerPulseId = zoneBannerPulseId,
            activeCheckpointId = activeCheckpointId,
            equippedWeaponId = saveData.equippedWeaponId,
            equippedRelicCount = saveData.equippedRelicIds.size,
            customToastText = customToastText,
            bossEncounterActive = bellActive || guardianActive,
            bossIntroActive = guardianActive && boss.isIntroActive,
            activeBossId = activeBossId,
            bossHp = if (bellActive) bellkeeper.health.hp else boss.health.hp,
            bossMaxHp = if (bellActive) BellkeeperBoss.MAX_HP else BossGuardian.MAX_HP,
            bossPhase = if (bellActive) bellkeeper.phase else boss.phase,
            bossStagger = if (bellActive) bellkeeper.staggerFraction else boss.staggerFraction,
            bossStaggered = if (bellActive) bellkeeper.state == BellkeeperState.STAGGERED else boss.state == BossState.STAGGERED,
            bossDefeated = boss.isDefeated,
            bellkeeperDefeated = bellkeeper.isDefeated,
            availableSkillPoints = availableSkillPoints(),
            unlockedAbilities = saveData.unlockedAbilities,
            isWallSliding = physics.isWallSliding,
        )
    }
}
