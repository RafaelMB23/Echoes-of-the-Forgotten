package com.example.game.boss

import com.example.game.combat.ActiveHitbox
import com.example.game.combat.CombatTeam
import com.example.game.combat.HealthComponent
import com.example.game.core.Facing
import com.example.game.core.RectF2D
import com.example.game.enemies.EnemyProjectile
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class BellkeeperState {
    DORMANT,
    AWAKENING,
    HOVER_STALK,
    PREPARE_SWEEP,
    ATTACK_SWEEP,
    PREPARE_SONAR,
    ATTACK_SONAR,
    DIVE_PREPARE,
    DIVE_SLAM,
    PHASE_TRANSITION,
    RECOVERY,
    STAGGERED,
    DEAD,
}

data class BellSonarWave(
    val id: Int,
    var x: Float,
    val groundY: Float,
    val dir: Float,
    val speed: Float = 360f,
    val width: Float = 42f,
    val height: Float = 54f,
    var life: Float = 2.6f,
    val maxLife: Float = 2.6f,
    val damage: Int = 20,
    var didHitPlayer: Boolean = false,
) {
    val isFinished: Boolean get() = life <= 0f
    val hitbox: RectF2D
        get() = RectF2D(
            left = x - width * 0.5f,
            top = groundY - height,
            right = x + width * 0.5f,
            bottom = groundY,
        )
}

/**
 * Second multi-phase boss: The Hollow Bellkeeper ("O Sineiro Oco").
 * Hovering bronze-robed sentinel wielding a colossal censer-bell inside the Bell Arena.
 * Features parryable bell sweeps, jumpable low sonar waves, deflected orbs, and dive slams.
 */
class BellkeeperBoss(
    val spawnX: Float = 6760f,
    val groundY: Float = 655f,
    val arenaMinX: Float = 6120f,
    val arenaMaxX: Float = 7120f,
) {
    val id: String = BOSS_ID
    val health = HealthComponent(MAX_HP, defaultInvulnSec = 0.03f)

    var x: Float = spawnX
        private set
    var y: Float = groundY - HOVER_HEIGHT
        private set
    var vx: Float = 0f
        private set
    var vy: Float = 0f
        private set
    var diveTargetX: Float = spawnX
        private set

    var facing: Facing = Facing.LEFT
        private set
    var state: BellkeeperState = BellkeeperState.DORMANT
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
    private var shotFiredInState: Boolean = false
    private var waveSeq: Int = 0
    private var slamImpactEmitted: Boolean = false

    var hitByCurrentPlayerSwing: Boolean = false
    val sonarWaves: MutableList<BellSonarWave> = mutableListOf()
    val shockwaves: MutableList<BossShockwave> = mutableListOf()

    val isEncounterActive: Boolean
        get() = state != BellkeeperState.DORMANT && state != BellkeeperState.DEAD

    val isDefeated: Boolean
        get() = state == BellkeeperState.DEAD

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
        state = BellkeeperState.DEAD
        deathFade = 0f
        sonarWaves.clear()
        shockwaves.clear()
    }

    fun resetToDormant() {
        health.resetFull()
        x = spawnX
        y = groundY - HOVER_HEIGHT
        vx = 0f
        vy = 0f
        diveTargetX = spawnX
        facing = Facing.LEFT
        state = BellkeeperState.DORMANT
        phase = 1
        staggerValue = 0f
        stateTimer = 0f
        attackCounter = 0
        deathFade = 1f
        hitByCurrentPlayerSwing = false
        shotFiredInState = false
        slamImpactEmitted = false
        sonarWaves.clear()
        shockwaves.clear()
    }

    fun awaken(onEvent: (BossEvent) -> Unit) {
        if (state != BellkeeperState.DORMANT) return
        state = BellkeeperState.AWAKENING
        stateTimer = 1.45f
        shockwaves.add(BossShockwave(x, y - 70f, maxRadius = 320f, life = 0.72f, maxLife = 0.72f, isGold = false))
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

        for (i in shockwaves.indices.reversed()) {
            val s = shockwaves[i]
            s.life -= dt
            val prog = 1f - (s.life / s.maxLife).coerceIn(0f, 1f)
            s.radius = 18f + (s.maxRadius - 18f) * prog
            if (s.life <= 0f) shockwaves.removeAt(i)
        }
        for (i in sonarWaves.indices.reversed()) {
            val w = sonarWaves[i]
            w.x += w.dir * w.speed * dt
            w.life -= dt
            if (w.isFinished || w.x < arenaMinX - 80f || w.x > arenaMaxX + 80f) {
                sonarWaves.removeAt(i)
            }
        }

        if (state == BellkeeperState.DEAD) {
            deathFade = (deathFade - dt * 0.55f).coerceAtLeast(0f)
            return
        }
        if (state == BellkeeperState.DORMANT) return

        if (state != BellkeeperState.STAGGERED && staggerValue > 0f) {
            staggerValue = (staggerValue - dt * 4.5f).coerceAtLeast(0f)
        }

        if (!playerAlive && state != BellkeeperState.AWAKENING) {
            vx *= 0.85f
            return
        }

        val dx = playerX - x
        val dist = abs(dx)
        stateTimer -= dt

        val hoverTargetY = groundY - HOVER_HEIGHT + sin(animTime * 2.8f) * 18f

        when (state) {
            BellkeeperState.DORMANT, BellkeeperState.DEAD -> Unit

            BellkeeperState.AWAKENING -> {
                y += (hoverTargetY - y) * 4f * dt
                if (stateTimer <= 0f) {
                    state = BellkeeperState.HOVER_STALK
                    stateTimer = 0.78f
                }
            }

            BellkeeperState.PHASE_TRANSITION -> {
                vx = 0f
                y += ((groundY - HOVER_HEIGHT - 36f) - y) * 5f * dt
                if (stateTimer <= 0f) {
                    phase = 2
                    spawnSonarPair(x)
                    state = BellkeeperState.HOVER_STALK
                    stateTimer = 0.5f
                }
            }

            BellkeeperState.STAGGERED -> {
                vx *= 0.84f
                y += ((groundY - 12f) - y) * 6f * dt
                if (stateTimer <= 0f) {
                    staggerValue = 0f
                    state = BellkeeperState.HOVER_STALK
                    stateTimer = 0.55f
                }
            }

            BellkeeperState.HOVER_STALK -> {
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                val moveSpeed = if (phase == 2) 168f else 128f
                if (dist > 145f) {
                    vx = facing.sign * moveSpeed
                    x = (x + vx * dt).coerceIn(arenaMinX + 60f, arenaMaxX - 60f)
                } else {
                    vx = 0f
                }
                y += (hoverTargetY - y) * 5.2f * dt

                if (stateTimer <= 0f) {
                    chooseNextAttack(dist, dx)
                }
            }

            BellkeeperState.PREPARE_SWEEP -> {
                vx = 0f
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                y += ((groundY - 18f) - y) * 7f * dt
                if (stateTimer <= 0f) {
                    state = BellkeeperState.ATTACK_SWEEP
                    stateTimer = 0.34f
                }
            }

            BellkeeperState.ATTACK_SWEEP -> {
                x = (x + facing.sign * 255f * dt).coerceIn(arenaMinX + 60f, arenaMaxX - 60f)
                y += ((groundY - 10f) - y) * 8f * dt
                if (stateTimer <= 0f) {
                    enterRecovery(0.76f)
                }
            }

            BellkeeperState.PREPARE_SONAR -> {
                vx = 0f
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                shotFiredInState = false
                y += ((groundY - HOVER_HEIGHT - 28f) - y) * 5f * dt
                if (stateTimer <= 0f) {
                    state = BellkeeperState.ATTACK_SONAR
                    stateTimer = 0.42f
                }
            }

            BellkeeperState.ATTACK_SONAR -> {
                if (!shotFiredInState) {
                    shotFiredInState = true
                    spawnSonarPair(x)
                    fireSonarOrbs(playerX, playerY, onSpawnProjectile)
                    onEvent(BossEvent.ThornShot)
                }
                if (stateTimer <= 0f) {
                    enterRecovery(0.84f)
                }
            }

            BellkeeperState.DIVE_PREPARE -> {
                vx = 0f
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                diveTargetX = playerX.coerceIn(arenaMinX + 80f, arenaMaxX - 80f)
                y += ((groundY - 210f) - y) * 6.5f * dt
                x += (diveTargetX - x) * 1.4f * dt
                if (stateTimer <= 0f) {
                    state = BellkeeperState.DIVE_SLAM
                    stateTimer = 0.48f
                    slamImpactEmitted = false
                    vy = 860f
                }
            }

            BellkeeperState.DIVE_SLAM -> {
                if (!slamImpactEmitted) {
                    y += vy * dt
                    if (y >= groundY) {
                        y = groundY
                        vy = 0f
                        slamImpactEmitted = true
                        shockwaves.add(BossShockwave(x, groundY, maxRadius = 285f, life = 0.54f, maxLife = 0.54f, isGold = false))
                        spawnSonarPair(x)
                        onEvent(BossEvent.HeavySlam)
                    }
                }
                if (stateTimer <= 0f) {
                    enterRecovery(0.88f)
                }
            }

            BellkeeperState.RECOVERY -> {
                vx = 0f
                y += (hoverTargetY - y) * 4.2f * dt
                if (stateTimer <= 0f) {
                    state = BellkeeperState.HOVER_STALK
                    stateTimer = if (phase == 2) 0.62f else 0.92f
                }
            }
        }
    }

    private fun chooseNextAttack(dist: Float, dx: Float) {
        facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
        attackCounter++
        if (phase == 1) {
            when (attackCounter % 3) {
                1 -> {
                    if (dist <= 280f) {
                        state = BellkeeperState.PREPARE_SWEEP
                        stateTimer = 0.62f
                    } else {
                        state = BellkeeperState.PREPARE_SONAR
                        stateTimer = 0.66f
                    }
                }
                2 -> {
                    state = BellkeeperState.PREPARE_SONAR
                    stateTimer = 0.64f
                }
                else -> {
                    state = BellkeeperState.DIVE_PREPARE
                    stateTimer = 0.68f
                }
            }
        } else {
            when (attackCounter % 4) {
                0 -> {
                    state = BellkeeperState.DIVE_PREPARE
                    stateTimer = 0.56f
                }
                1 -> {
                    state = BellkeeperState.PREPARE_SWEEP
                    stateTimer = 0.52f
                }
                2 -> {
                    state = BellkeeperState.PREPARE_SONAR
                    stateTimer = 0.54f
                }
                else -> {
                    state = BellkeeperState.PREPARE_SWEEP
                    stateTimer = 0.50f
                }
            }
        }
    }

    private fun enterRecovery(baseSec: Float) {
        state = BellkeeperState.RECOVERY
        stateTimer = if (phase == 2) baseSec * 0.78f else baseSec
    }

    private fun spawnSonarPair(originX: Float) {
        val speed = if (phase == 2) 410f else 335f
        sonarWaves.add(
            BellSonarWave(
                id = ++waveSeq,
                x = originX - 38f,
                groundY = groundY,
                dir = -1f,
                speed = speed,
                damage = if (phase == 2) 22 else 18,
            )
        )
        sonarWaves.add(
            BellSonarWave(
                id = ++waveSeq,
                x = originX + 38f,
                groundY = groundY,
                dir = 1f,
                speed = speed,
                damage = if (phase == 2) 22 else 18,
            )
        )
    }

    private fun fireSonarOrbs(
        playerX: Float,
        playerY: Float,
        onSpawnProjectile: (EnemyProjectile) -> Unit,
    ) {
        val originX = x + facing.sign * 20f
        val originY = y - 78f
        val baseAngle = kotlin.math.atan2(playerY - 36f - originY, playerX - originX)
        val count = if (phase == 2) 3 else 2
        val spread = 0.24f
        val speed = if (phase == 2) 355f else 300f
        for (i in 0 until count) {
            val offset = (i - (count - 1) * 0.5f) * spread
            val ang = baseAngle + offset
            onSpawnProjectile(
                EnemyProjectile(
                    id = "bell_orb_${animTime}_${i}_${++waveSeq}",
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

    fun activeAttackHitbox(): ActiveHitbox? = when (state) {
        BellkeeperState.ATTACK_SWEEP -> {
            val rx = x + facing.sign * 96f
            ActiveHitbox(
                ownerId = "${id}_sweep",
                team = CombatTeam.ENEMY,
                rect = RectF2D(rx - 98f, y - 96f, rx + 98f, y + 4f),
                damage = if (phase == 2) 25 else 20,
                knockbackDirX = facing.sign,
                knockbackX = 290f,
                knockbackY = -170f,
                hitstopSec = 0.065f,
                cameraTrauma = 0.28f,
                canBeParried = true,
            )
        }
        BellkeeperState.DIVE_SLAM -> {
            if (!slamImpactEmitted || stateTimer < 0.14f) return null
            ActiveHitbox(
                ownerId = "${id}_dive",
                team = CombatTeam.ENEMY,
                rect = RectF2D(x - 108f, groundY - 102f, x + 108f, groundY + 6f),
                damage = 26,
                knockbackDirX = 0f,
                knockbackX = 330f,
                knockbackY = -230f,
                hitstopSec = 0.085f,
                cameraTrauma = 0.40f,
                canBeParried = false,
            )
        }
        else -> null
    }

    fun applyHit(rawDamage: Int, isHeavy: Boolean, onEvent: (BossEvent) -> Unit): Boolean {
        if (state == BellkeeperState.DORMANT || state == BellkeeperState.DEAD) return false
        val dmgMult = if (state == BellkeeperState.STAGGERED) 1.45f else 1f
        val effective = (rawDamage * dmgMult).toInt().coerceAtLeast(1)
        if (!health.takeDamage(effective)) return false

        if (state != BellkeeperState.STAGGERED && state != BellkeeperState.PHASE_TRANSITION) {
            staggerValue = (staggerValue + if (isHeavy) 26f else 11f).coerceAtMost(STAGGER_MAX)
            if (staggerValue >= STAGGER_MAX) {
                state = BellkeeperState.STAGGERED
                stateTimer = 2.1f
                onEvent(BossEvent.Roar)
            }
        }

        if (!health.isAlive) {
            state = BellkeeperState.DEAD
            deathFade = 1f
            sonarWaves.clear()
            shockwaves.add(BossShockwave(x, y - 70f, maxRadius = 380f, life = 0.95f, maxLife = 0.95f, isGold = false))
            onEvent(BossEvent.Defeated)
        } else if (phase == 1 && health.fraction <= 0.50f && state != BellkeeperState.PHASE_TRANSITION) {
            state = BellkeeperState.PHASE_TRANSITION
            stateTimer = 1.2f
            staggerValue = 0f
            shockwaves.add(BossShockwave(x, y - 70f, maxRadius = 340f, life = 0.8f, maxLife = 0.8f, isGold = false))
            onEvent(BossEvent.PhaseChanged(2))
        }
        return true
    }

    fun staggerFromParry(onEvent: (BossEvent) -> Unit) {
        if (state == BellkeeperState.DEAD || state == BellkeeperState.DORMANT) return
        staggerValue = STAGGER_MAX
        state = BellkeeperState.STAGGERED
        stateTimer = 2.35f
        shockwaves.add(BossShockwave(x, y - 72f, maxRadius = 210f, life = 0.42f, maxLife = 0.42f, isGold = true))
        onEvent(BossEvent.Roar)
    }

    companion object {
        const val BOSS_ID = "boss_hollow_bellkeeper"
        const val MAX_HP = 420
        const val WIDTH = 92f
        const val HEIGHT = 154f
        const val HOVER_HEIGHT = 48f
        const val STAGGER_MAX = 100f
    }
}
