package com.example.game.boss

import com.example.game.combat.ActiveHitbox
import com.example.game.combat.CombatTeam
import com.example.game.combat.HealthComponent
import com.example.game.core.Facing
import com.example.game.core.RectF2D
import com.example.game.enemies.EnemyProjectile
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class BossState {
    DORMANT,
    AWAKENING,
    IDLE_STALK,
    PREPARE_SLAM,
    ATTACK_SLAM,
    PREPARE_SWEEP,
    ATTACK_SWEEP,
    PREPARE_BARRAGE,
    ATTACK_BARRAGE,
    PREPARE_CEILING_FALL,
    ATTACK_CEILING_FALL,
    LEAP_PREPARE,
    LEAP_AIR,
    LEAP_LAND,
    PHASE_TRANSITION,
    RECOVERY,
    STAGGERED,
    DEAD,
}

data class BossRootSpike(
    val id: Int,
    val x: Float,
    val groundY: Float,
    val width: Float = 38f,
    val maxHeight: Float = 132f,
    var age: Float = 0f,
    val telegraphDuration: Float = 0.56f,
    val activeDuration: Float = 0.34f,
    val retractDuration: Float = 0.32f,
    val damage: Int = 22,
    var didHitPlayer: Boolean = false,
) {
    val totalDuration: Float get() = telegraphDuration + activeDuration + retractDuration
    val isFinished: Boolean get() = age >= totalDuration
    val isActive: Boolean get() = age in telegraphDuration..(telegraphDuration + activeDuration)

    val currentHeight: Float
        get() = when {
            age < telegraphDuration -> 10f * (age / telegraphDuration)
            age < telegraphDuration + activeDuration -> {
                val p = ((age - telegraphDuration) / 0.08f).coerceIn(0f, 1f)
                maxHeight * p
            }
            else -> {
                val p = ((age - telegraphDuration - activeDuration) / retractDuration).coerceIn(0f, 1f)
                maxHeight * (1f - p)
            }
        }

    val hitbox: RectF2D?
        get() = if (!isActive) null else RectF2D(
            left = x - width * 0.42f,
            top = groundY - currentHeight + 8f,
            right = x + width * 0.42f,
            bottom = groundY,
        )
}

data class BossShockwave(
    val x: Float,
    val y: Float,
    var radius: Float = 18f,
    val maxRadius: Float = 260f,
    var life: Float = 0.52f,
    val maxLife: Float = 0.52f,
    val isGold: Boolean = false,
)

data class BossFallingRock(
    val id: Int,
    val x: Float,
    val startY: Float,
    val groundY: Float,
    var y: Float = startY,
    var vy: Float = 0f,
    var age: Float = 0f,
    val telegraphDuration: Float = 0.68f,
    val radius: Float = 28f,
    val damage: Int = 20,
    var hasImpacted: Boolean = false,
    var impactFade: Float = 0.40f,
    var didHitPlayer: Boolean = false,
    val isRooted: Boolean = false,
) {
    val isFinished: Boolean get() = hasImpacted && impactFade <= 0f
    val isFalling: Boolean get() = age >= telegraphDuration && !hasImpacted
    val telegraphProgress: Float get() = (age / telegraphDuration).coerceIn(0f, 1f)

    val hitbox: RectF2D?
        get() = if (!isFalling) null else RectF2D(
            left = x - radius * 0.82f,
            top = y - radius * 0.82f,
            right = x + radius * 0.82f,
            bottom = y + radius * 0.82f,
        )
}

data class BossDissolveShard(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotation: Float,
    val rotSpeed: Float,
    val size: Float,
    var life: Float,
    val maxLife: Float,
    val isCyanRune: Boolean,
    val isStone: Boolean,
)

sealed interface BossEvent {
    data object Awakened : BossEvent
    data class PhaseChanged(val newPhase: Int) : BossEvent
    data object HeavySlam : BossEvent
    data object CeilingFall : BossEvent
    data object Roar : BossEvent
    data object Defeated : BossEvent
    data object ThornShot : BossEvent
}

/**
 * Multi-phase boss entity: The Rootbound Guardian ("O Guardião das Raízes").
 * Features telegraphed slam/sweep/leap/barrage patterns, rising ground root spikes,
 * parry stagger vulnerability, and 3 escalating combat phases.
 */
class BossGuardian(
    val spawnX: Float = 4520f,
    val groundY: Float = 655f,
    val arenaMinX: Float = 3900f,
    val arenaMaxX: Float = 4840f,
) {
    val id: String = BOSS_ID
    val health = HealthComponent(MAX_HP, defaultInvulnSec = 0.03f)

    var x: Float = spawnX
        private set
    var y: Float = groundY
        private set
    var vx: Float = 0f
        private set
    var vy: Float = 0f
        private set

    var facing: Facing = Facing.LEFT
        private set
    var state: BossState = BossState.DORMANT
        private set
    var phase: Int = 1
        private set

    var staggerValue: Float = 0f
        private set
    var animTime: Float = 0f
        private set
    var deathFade: Float = 1f
        private set

    var stateTimer: Float = 0f
        private set
    private var attackCounter: Int = 0
    var leapTargetX: Float = spawnX
        private set
    private var shotFiredInState: Boolean = false
    private var spikeSeq: Int = 0
    private var pendingPhaseTarget: Int = 1
    private var slamImpactEmitted: Boolean = false

    var hitByCurrentPlayerSwing: Boolean = false
    val spikes: MutableList<BossRootSpike> = mutableListOf()
    val shockwaves: MutableList<BossShockwave> = mutableListOf()
    val fallingRocks: MutableList<BossFallingRock> = mutableListOf()
    val dissolveShards: MutableList<BossDissolveShard> = mutableListOf()
    private var rockSeq: Int = 0
    private var ceilingSpawnedInState: Boolean = false
    private var sweepWaveSpawned: Boolean = false

    val isEncounterActive: Boolean
        get() = state != BossState.DORMANT && state != BossState.DEAD

    val isIntroActive: Boolean
        get() = state == BossState.AWAKENING

    val isDefeated: Boolean
        get() = state == BossState.DEAD

    val staggerFraction: Float
        get() = (staggerValue / STAGGER_MAX).coerceIn(0f, 1f)

    val hurtbox: RectF2D
        get() = RectF2D(
            left = x - WIDTH * 0.5f,
            top = y - HEIGHT,
            right = x + WIDTH * 0.5f,
            bottom = y,
        )

    fun markAlreadyDefeated() {
        health.setMaxHp(MAX_HP)
        health.takeDamage(MAX_HP, invulnOverride = 0f)
        state = BossState.DEAD
        deathFade = 0f
        spikes.clear()
        shockwaves.clear()
        fallingRocks.clear()
        dissolveShards.clear()
    }

    fun resetToDormant() {
        health.resetFull()
        x = spawnX
        y = groundY
        vx = 0f
        vy = 0f
        facing = Facing.LEFT
        state = BossState.DORMANT
        phase = 1
        pendingPhaseTarget = 1
        staggerValue = 0f
        stateTimer = 0f
        attackCounter = 0
        deathFade = 1f
        hitByCurrentPlayerSwing = false
        slamImpactEmitted = false
        shotFiredInState = false
        ceilingSpawnedInState = false
        sweepWaveSpawned = false
        spikes.clear()
        shockwaves.clear()
        fallingRocks.clear()
        dissolveShards.clear()
    }

    fun awaken(onEvent: (BossEvent) -> Unit) {
        if (state != BossState.DORMANT) return
        state = BossState.AWAKENING
        stateTimer = 1.65f
        shockwaves.add(BossShockwave(x, groundY - 40f, maxRadius = 310f, life = 0.72f, maxLife = 0.72f, isGold = true))
        onEvent(BossEvent.Awakened)
    }

    fun update(
        dt: Float,
        playerX: Float,
        playerY: Float,
        playerAlive: Boolean,
        onSpawnProjectile: (EnemyProjectile) -> Unit,
        onEvent: (BossEvent) -> Unit,
    ) {
        animTime += dt
        health.tick(dt)

        // Update visual shockwaves and rising root spikes even during recovery/transition
        for (i in shockwaves.indices.reversed()) {
            val s = shockwaves[i]
            s.life -= dt
            val prog = 1f - (s.life / s.maxLife).coerceIn(0f, 1f)
            s.radius = 18f + (s.maxRadius - 18f) * prog
            if (s.life <= 0f) shockwaves.removeAt(i)
        }
        for (i in spikes.indices.reversed()) {
            val sp = spikes[i]
            sp.age += dt
            if (sp.isFinished) spikes.removeAt(i)
        }
        // Falling stone & root debris hazards from the ruined canopy
        for (i in fallingRocks.indices.reversed()) {
            val rk = fallingRocks[i]
            rk.age += dt
            if (rk.age >= rk.telegraphDuration && !rk.hasImpacted) {
                rk.vy += (if (phase >= 2) 1580f else 1280f) * dt
                rk.y += rk.vy * dt
                if (rk.y >= rk.groundY - rk.radius * 0.4f) {
                    rk.y = rk.groundY - rk.radius * 0.4f
                    rk.hasImpacted = true
                    shockwaves.add(BossShockwave(rk.x, rk.groundY, maxRadius = 86f, life = 0.30f, maxLife = 0.30f, isGold = false))
                    onEvent(BossEvent.CeilingFall)
                }
            } else if (rk.hasImpacted) {
                rk.impactFade -= dt
            }
            if (rk.isFinished) fallingRocks.removeAt(i)
        }
        // Update death dissolution shards
        for (i in dissolveShards.indices.reversed()) {
            val sh = dissolveShards[i]
            sh.life -= dt
            sh.x += sh.vx * dt
            sh.y += sh.vy * dt
            sh.vy -= if (sh.isCyanRune) 45f * dt else -110f * dt
            sh.rotation += sh.rotSpeed * dt
            if (sh.life <= 0f) dissolveShards.removeAt(i)
        }

        if (state == BossState.DEAD) {
            deathFade = (deathFade - dt * 0.72f).coerceAtLeast(0f)
            return
        }

        if (state == BossState.DORMANT) return

        // Gently decay stagger when not staggered
        if (state != BossState.STAGGERED && staggerValue > 0f) {
            staggerValue = (staggerValue - dt * 4.2f).coerceAtLeast(0f)
        }

        if (!playerAlive && state != BossState.AWAKENING) {
            vx *= 0.85f
            return
        }

        val dx = playerX - x
        val dist = abs(dx)

        stateTimer -= dt
        when (state) {
            BossState.DORMANT, BossState.DEAD -> Unit

            BossState.AWAKENING -> {
                if (stateTimer <= 0f) {
                    state = BossState.IDLE_STALK
                    stateTimer = 0.9f
                }
            }

            BossState.PHASE_TRANSITION -> {
                vx = 0f
                if (stateTimer <= 0f) {
                    phase = pendingPhaseTarget
                    state = BossState.IDLE_STALK
                    stateTimer = 0.55f
                }
            }

            BossState.STAGGERED -> {
                vx *= 0.82f
                if (stateTimer <= 0f) {
                    staggerValue = 0f
                    state = BossState.IDLE_STALK
                    stateTimer = 0.5f
                }
            }

            BossState.IDLE_STALK -> {
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                val moveSpeed = if (phase >= 2) 142f else 98f
                if (dist > 135f) {
                    vx = facing.sign * moveSpeed
                    x = (x + vx * dt).coerceIn(arenaMinX + 60f, arenaMaxX - 60f)
                } else {
                    vx = 0f
                }

                if (stateTimer <= 0f) {
                    chooseNextAttack(dist, dx)
                }
            }

            BossState.PREPARE_SLAM -> {
                vx = 0f
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                if (stateTimer <= 0f) {
                    state = BossState.ATTACK_SLAM
                    stateTimer = 0.34f
                    slamImpactEmitted = false
                }
            }

            BossState.ATTACK_SLAM -> {
                if (!slamImpactEmitted && stateTimer <= 0.24f) {
                    slamImpactEmitted = true
                    shockwaves.add(
                        BossShockwave(
                            x = x + facing.sign * 88f,
                            y = groundY,
                            maxRadius = if (phase >= 2) 250f else 198f,
                            life = 0.45f,
                            maxLife = 0.45f,
                        )
                    )
                    // Always erupt a wave of ground root spikes ahead (longer & faster in Phase 2)
                    spawnRootWave(
                        startX = x + facing.sign * 136f,
                        dir = facing.sign,
                        count = if (phase >= 2) 4 else 3,
                        spacing = 82f,
                    )
                    if (phase >= 2) {
                        spawnRootWave(
                            startX = x - facing.sign * 125f,
                            dir = -facing.sign,
                            count = 2,
                            spacing = 88f,
                        )
                    }
                    onEvent(BossEvent.HeavySlam)
                }
                if (stateTimer <= 0f) {
                    enterRecovery(baseSec = 0.85f)
                }
            }

            BossState.PREPARE_SWEEP -> {
                vx = 0f
                sweepWaveSpawned = false
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                if (stateTimer <= 0f) {
                    state = BossState.ATTACK_SWEEP
                    stateTimer = 0.36f
                }
            }

            BossState.ATTACK_SWEEP -> {
                // Ground root lunge charge forward + erupting root trail
                val lungeSpeed = if (phase >= 2) 290f else 225f
                x = (x + facing.sign * lungeSpeed * dt).coerceIn(arenaMinX + 60f, arenaMaxX - 60f)
                if (!sweepWaveSpawned && stateTimer <= 0.24f) {
                    sweepWaveSpawned = true
                    spawnRootWave(
                        startX = x + facing.sign * 112f,
                        dir = facing.sign,
                        count = if (phase >= 2) 3 else 2,
                        spacing = 78f,
                    )
                    shockwaves.add(BossShockwave(x + facing.sign * 72f, groundY, maxRadius = 155f, life = 0.34f, maxLife = 0.34f))
                }
                if (stateTimer <= 0f) {
                    enterRecovery(baseSec = 0.78f)
                }
            }

            BossState.PREPARE_BARRAGE -> {
                vx = 0f
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                shotFiredInState = false
                if (stateTimer <= 0f) {
                    state = BossState.ATTACK_BARRAGE
                    stateTimer = 0.38f
                }
            }

            BossState.ATTACK_BARRAGE -> {
                if (!shotFiredInState) {
                    shotFiredInState = true
                    fireThornBarrage(playerX, playerY, onSpawnProjectile)
                    onEvent(BossEvent.ThornShot)
                }
                if (stateTimer <= 0f) {
                    enterRecovery(baseSec = 0.80f)
                }
            }

            BossState.PREPARE_CEILING_FALL -> {
                vx = 0f
                ceilingSpawnedInState = false
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                if (stateTimer <= 0f) {
                    state = BossState.ATTACK_CEILING_FALL
                    stateTimer = 0.42f
                }
            }

            BossState.ATTACK_CEILING_FALL -> {
                if (!ceilingSpawnedInState) {
                    ceilingSpawnedInState = true
                    spawnCeilingFall(playerX)
                    onEvent(BossEvent.Roar)
                }
                if (stateTimer <= 0f) {
                    enterRecovery(baseSec = 0.86f)
                }
            }

            BossState.LEAP_PREPARE -> {
                vx = 0f
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                leapTargetX = playerX.coerceIn(arenaMinX + 90f, arenaMaxX - 90f)
                if (stateTimer <= 0f) {
                    state = BossState.LEAP_AIR
                    stateTimer = 0.85f
                    vy = -720f
                    vx = ((leapTargetX - x) / 0.72f).coerceIn(-480f, 480f)
                }
            }

            BossState.LEAP_AIR -> {
                vy += 1720f * dt
                x = (x + vx * dt).coerceIn(arenaMinX + 60f, arenaMaxX - 60f)
                y += vy * dt
                if (y >= groundY) {
                    y = groundY
                    vy = 0f
                    vx = 0f
                    state = BossState.LEAP_LAND
                    stateTimer = 0.36f
                    shockwaves.add(BossShockwave(x, groundY, maxRadius = 310f, life = 0.56f, maxLife = 0.56f, isGold = true))
                    val waveCount = if (phase >= 3) 3 else 2
                    spawnRootWave(x + 95f, 1f, waveCount, 88f)
                    spawnRootWave(x - 95f, -1f, waveCount, 88f)
                    onEvent(BossEvent.HeavySlam)
                }
            }

            BossState.LEAP_LAND -> {
                if (stateTimer <= 0f) {
                    enterRecovery(baseSec = 0.92f)
                }
            }

            BossState.RECOVERY -> {
                vx = 0f
                if (stateTimer <= 0f) {
                    state = BossState.IDLE_STALK
                    stateTimer = if (phase >= 2) 0.56f else 0.98f
                }
            }
        }
    }

    private fun chooseNextAttack(dist: Float, dx: Float) {
        facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
        attackCounter++
        if (phase == 1) {
            // Phase 1 (>50% HP): 3 clear telegraphed core patterns + thorn barrage at range
            when (attackCounter % 3) {
                1 -> {
                    state = if (dist <= 260f) BossState.PREPARE_SLAM else BossState.PREPARE_SWEEP
                    stateTimer = 0.72f
                }
                2 -> {
                    state = BossState.PREPARE_CEILING_FALL
                    stateTimer = 0.62f
                }
                else -> {
                    state = if (dist > 290f) BossState.PREPARE_BARRAGE else BossState.PREPARE_SWEEP
                    stateTimer = 0.60f
                }
            }
        } else {
            // Phase 2 (<=50% HP): faster windups + additional Leap Crush pattern & heavier combos
            when (attackCounter % 5) {
                0 -> {
                    state = BossState.LEAP_PREPARE
                    stateTimer = 0.52f
                }
                1 -> {
                    state = BossState.PREPARE_SLAM
                    stateTimer = 0.54f
                }
                2 -> {
                    state = BossState.PREPARE_CEILING_FALL
                    stateTimer = 0.48f
                }
                3 -> {
                    state = BossState.PREPARE_SWEEP
                    stateTimer = 0.48f
                }
                else -> {
                    state = BossState.PREPARE_BARRAGE
                    stateTimer = 0.46f
                }
            }
        }
    }

    private fun enterRecovery(baseSec: Float) {
        state = BossState.RECOVERY
        stateTimer = if (phase >= 2) baseSec * 0.66f else baseSec
    }

    private fun spawnCeilingFall(playerX: Float) {
        val count = if (phase >= 2) 5 else 3
        val telegraph = if (phase >= 2) 0.54f else 0.72f
        val baseOffsets = if (phase >= 2) {
            listOf(-280f, -140f, 0f, 145f, 295f)
        } else {
            listOf(-180f, 0f, 185f)
        }
        for (i in 0 until count) {
            val rx = (playerX + baseOffsets[i]).coerceIn(arenaMinX + 55f, arenaMaxX - 55f)
            fallingRocks.add(
                BossFallingRock(
                    id = ++rockSeq,
                    x = rx,
                    startY = groundY - 460f - (i % 2) * 55f,
                    groundY = groundY,
                    telegraphDuration = telegraph + i * 0.12f,
                    radius = if (i % 2 == 0) 28f else 24f,
                    damage = if (phase >= 2) 24 else 18,
                    isRooted = i % 2 == 1,
                )
            )
        }
    }

    private fun spawnRootWave(startX: Float, dir: Float, count: Int, spacing: Float) {
        for (i in 0 until count) {
            val sx = startX + dir * i * spacing
            if (sx < arenaMinX + 24f || sx > arenaMaxX - 24f) continue
            spikes.add(
                BossRootSpike(
                    id = ++spikeSeq,
                    x = sx,
                    groundY = groundY,
                    telegraphDuration = (if (phase >= 2) 0.36f else 0.46f) + i * 0.12f,
                    damage = if (phase >= 2) 25 else 20,
                )
            )
        }
    }

    private fun fireThornBarrage(
        playerX: Float,
        playerY: Float,
        onSpawnProjectile: (EnemyProjectile) -> Unit,
    ) {
        val originX = x + facing.sign * 26f
        val originY = y - 108f
        val baseAngle = kotlin.math.atan2(playerY - 36f - originY, playerX - originX)
        val count = when (phase) {
            1 -> 3
            2 -> 4
            else -> 5
        }
        val spread = 0.22f
        val speed = when (phase) {
            1 -> 305f
            2 -> 345f
            else -> 390f
        }
        for (i in 0 until count) {
            val offset = (i - (count - 1) * 0.5f) * spread
            val ang = baseAngle + offset
            onSpawnProjectile(
                EnemyProjectile(
                    id = "thorn_${animTime}_${i}_${++spikeSeq}",
                    x = originX,
                    y = originY,
                    vx = cos(ang) * speed,
                    vy = sin(ang) * speed,
                    damage = 18,
                    life = 3.2f,
                    radius = 12f,
                )
            )
        }
    }

    fun activeAttackHitbox(): ActiveHitbox? {
        return when (state) {
            BossState.ATTACK_SLAM -> {
                if (stateTimer > 0.27f || stateTimer < 0.06f) return null
                val rx = x + facing.sign * 92f
                ActiveHitbox(
                    ownerId = "${id}_slam",
                    team = CombatTeam.ENEMY,
                    rect = RectF2D(rx - 95f, groundY - 98f, rx + 95f, groundY + 6f),
                    damage = if (phase >= 3) 30 else 24,
                    knockbackDirX = facing.sign,
                    knockbackX = 320f,
                    knockbackY = -210f,
                    hitstopSec = 0.08f,
                    cameraTrauma = 0.34f,
                    canBeParried = true,
                )
            }
            BossState.ATTACK_SWEEP -> {
                val rx = x + facing.sign * 102f
                ActiveHitbox(
                    ownerId = "${id}_sweep",
                    team = CombatTeam.ENEMY,
                    rect = RectF2D(rx - 108f, y - 92f, rx + 108f, y - 14f),
                    damage = 22,
                    knockbackDirX = facing.sign,
                    knockbackX = 290f,
                    knockbackY = -165f,
                    hitstopSec = 0.065f,
                    cameraTrauma = 0.28f,
                    canBeParried = true,
                )
            }
            BossState.LEAP_LAND -> {
                if (stateTimer < 0.16f) return null
                ActiveHitbox(
                    ownerId = "${id}_crush",
                    team = CombatTeam.ENEMY,
                    rect = RectF2D(x - 115f, groundY - 120f, x + 115f, groundY + 6f),
                    damage = 28,
                    knockbackDirX = 0f,
                    knockbackX = 340f,
                    knockbackY = -240f,
                    hitstopSec = 0.09f,
                    cameraTrauma = 0.42f,
                    canBeParried = false,
                )
            }
            else -> null
        }
    }

    fun applyHit(rawDamage: Int, isHeavy: Boolean, onEvent: (BossEvent) -> Unit): Boolean {
        if (state == BossState.DORMANT || state == BossState.DEAD) return false
        val dmgMult = if (state == BossState.STAGGERED) 1.4f else 1f
        val effective = (rawDamage * dmgMult).toInt().coerceAtLeast(1)
        val dealt = health.takeDamage(effective)
        if (!dealt) return false

        if (state != BossState.STAGGERED && state != BossState.PHASE_TRANSITION) {
            staggerValue = (staggerValue + if (isHeavy) 24f else 10f).coerceAtMost(STAGGER_MAX)
            if (staggerValue >= STAGGER_MAX) {
                state = BossState.STAGGERED
                stateTimer = 2.2f
                onEvent(BossEvent.Roar)
            }
        }

        val hpPct = health.fraction
        if (!health.isAlive) {
            state = BossState.DEAD
            deathFade = 1f
            spikes.clear()
            fallingRocks.clear()
            spawnDissolveShards()
            shockwaves.add(BossShockwave(x, y - 80f, maxRadius = 400f, life = 1.05f, maxLife = 1.05f, isGold = true))
            onEvent(BossEvent.Defeated)
        } else if (phase == 1 && hpPct <= PHASE_2_THRESHOLD && state != BossState.PHASE_TRANSITION) {
            triggerPhaseTransition(2, onEvent)
        }
        return true
    }

    private fun spawnDissolveShards() {
        dissolveShards.clear()
        val count = 36
        for (i in 0 until count) {
            val ang = (i / count.toFloat()) * 6.28318f + (i % 3) * 0.18f
            val dist = 16f + (i % 5) * 18f
            val speed = 65f + (i % 6) * 28f
            dissolveShards.add(
                BossDissolveShard(
                    x = x + cos(ang) * dist,
                    y = y - 105f + sin(ang) * dist * 1.1f,
                    vx = cos(ang) * speed,
                    vy = -90f - (i % 4) * 35f + sin(ang) * 40f,
                    rotation = i * 0.5f,
                    rotSpeed = (if (i % 2 == 0) 1f else -1f) * (2.5f + (i % 4) * 1.4f),
                    size = 7f + (i % 5) * 3.5f,
                    life = 1.4f + (i % 4) * 0.28f,
                    maxLife = 2.24f,
                    isCyanRune = i % 3 == 0,
                    isStone = i % 3 == 1,
                )
            )
        }
    }

    fun staggerFromParry(onEvent: (BossEvent) -> Unit) {
        if (state == BossState.DEAD || state == BossState.DORMANT) return
        staggerValue = STAGGER_MAX
        state = BossState.STAGGERED
        stateTimer = 2.35f
        shockwaves.add(BossShockwave(x, y - 82f, maxRadius = 210f, life = 0.42f, maxLife = 0.42f, isGold = false))
        onEvent(BossEvent.Roar)
    }

    private fun triggerPhaseTransition(targetPhase: Int, onEvent: (BossEvent) -> Unit) {
        pendingPhaseTarget = targetPhase
        state = BossState.PHASE_TRANSITION
        stateTimer = 1.25f
        staggerValue = 0f
        y = groundY
        vy = 0f
        vx = 0f
        shockwaves.add(BossShockwave(x, groundY - 88f, maxRadius = 380f, life = 0.90f, maxLife = 0.90f, isGold = true))
        onEvent(BossEvent.PhaseChanged(targetPhase))
    }

    companion object {
        const val BOSS_ID = "boss_rootbound_guardian"
        const val MAX_HP = 480
        const val PHASE_2_THRESHOLD = 0.50f
        const val WIDTH = 112f
        const val HEIGHT = 186f
        const val STAGGER_MAX = 100f
    }
}
