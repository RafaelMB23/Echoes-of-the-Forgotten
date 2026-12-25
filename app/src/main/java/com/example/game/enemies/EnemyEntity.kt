package com.example.game.enemies

import com.example.game.combat.ActiveHitbox
import com.example.game.combat.CombatTeam
import com.example.game.combat.HealthComponent
import com.example.game.core.Facing
import com.example.game.core.GameConfig
import com.example.game.core.RectF2D
import com.example.game.world.GameWorld
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

enum class EnemyKind(
    val maxHp: Int,
    val width: Float,
    val height: Float,
    val detectRange: Float,
    val attackRange: Float,
    val patrolSpeed: Float,
    val chaseSpeed: Float,
    val attackDamage: Int,
    val telegraphSec: Float,
    val attackSec: Float,
    val recoverySec: Float,
    val echoReward: Float,
    val isFlying: Boolean = false,
) {
    HOLLOW_CRAWLER(
        maxHp = 44,
        width = 48f,
        height = 36f,
        detectRange = 250f,
        attackRange = 128f,
        patrolSpeed = 58f,
        chaseSpeed = 112f,
        attackDamage = 14,
        telegraphSec = 0.44f,
        attackSec = 0.28f,
        recoverySec = 0.56f,
        echoReward = 14f,
    ),
    ASH_SENTINEL(
        maxHp = 88,
        width = 46f,
        height = 88f,
        detectRange = 300f,
        attackRange = 86f,
        patrolSpeed = 48f,
        chaseSpeed = 118f,
        attackDamage = 24,
        telegraphSec = 0.58f,
        attackSec = 0.24f,
        recoverySec = 0.72f,
        echoReward = 24f,
    ),
    WISP_REAVER(
        maxHp = 52,
        width = 40f,
        height = 54f,
        detectRange = 390f,
        attackRange = 320f,
        patrolSpeed = 54f,
        chaseSpeed = 90f,
        attackDamage = 16,
        telegraphSec = 0.62f,
        attackSec = 0.26f,
        recoverySec = 0.95f,
        echoReward = 18f,
        isFlying = true,
    ),
    BELL_ACOLYTE(
        maxHp = 68,
        width = 46f,
        height = 64f,
        detectRange = 430f,
        attackRange = 360f,
        patrolSpeed = 46f,
        chaseSpeed = 84f,
        attackDamage = 19,
        telegraphSec = 0.58f,
        attackSec = 0.30f,
        recoverySec = 1.05f,
        echoReward = 22f,
        isFlying = true,
    ),
}

enum class EnemyState {
    IDLE,
    PATROL,
    DETECT,
    CHASE,
    PREPARE_ATTACK,
    ATTACK,
    RECOVERY,
    HURT,
    STAGGERED,
    DEAD,
}

data class EnemyProjectile(
    val id: String,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var damage: Int,
    var fromPlayer: Boolean = false,
    var life: Float = 2.6f,
    val radius: Float = 10f,
) {
    val hitbox: RectF2D
        get() = RectF2D(x - radius, y - radius, x + radius, y + radius)
}

data class EnemySpawnDef(
    val id: String,
    val kind: EnemyKind,
    val x: Float,
    val y: Float,
    val patrolMinX: Float,
    val patrolMaxX: Float,
)

/**
 * Enemy entity with its own Finite State Machine, distinct attack patterns,
 * telegraphing, parry stagger state, knockback, and HealthComponent.
 */
class EnemyEntity(
    val spawn: EnemySpawnDef,
) {
    val id: String = spawn.id
    val kind: EnemyKind = spawn.kind
    val health = HealthComponent(kind.maxHp, defaultInvulnSec = 0.04f)

    var x: Float = spawn.x
        private set
    var y: Float = spawn.y
        private set
    var velX: Float = 0f
        private set
    var velY: Float = 0f
        private set
    var facing: Facing = Facing.LEFT
        private set
    var state: EnemyState = EnemyState.PATROL
        private set

    var animTime: Float = (spawn.x * 0.013f) % 6.28f
        private set
    var stateTimer: Float = 0f
        private set
    var attackCooldown: Float = 0.4f
        private set
    var hitByCurrentPlayerSwing: Boolean = false
    var deathFadeAlpha: Float = 1f
        private set

    private var hasFiredThisAttack: Boolean = false
    private val baseY: Float = spawn.y

    val hurtbox: RectF2D
        get() = RectF2D(
            left = x - kind.width * 0.5f,
            top = y - kind.height,
            right = x + kind.width * 0.5f,
            bottom = y,
        )

    val isDeadAndGone: Boolean get() = state == EnemyState.DEAD && deathFadeAlpha <= 0.01f

    val telegraphProgress: Float
        get() = if (state == EnemyState.PREPARE_ATTACK) {
            (1f - stateTimer / kind.telegraphSec).coerceIn(0f, 1f)
        } else 0f

    val attackProgress: Float
        get() = if (state == EnemyState.ATTACK) {
            (1f - stateTimer / kind.attackSec).coerceIn(0f, 1f)
        } else 0f

    fun respawn() {
        x = spawn.x
        y = spawn.y
        velX = 0f
        velY = 0f
        facing = Facing.LEFT
        state = EnemyState.PATROL
        stateTimer = 0f
        attackCooldown = 0.4f
        hitByCurrentPlayerSwing = false
        deathFadeAlpha = 1f
        hasFiredThisAttack = false
        health.resetFull()
    }

    fun activeAttackHitbox(): ActiveHitbox? {
        if (state != EnemyState.ATTACK || !health.isAlive) return null
        return when (kind) {
            EnemyKind.HOLLOW_CRAWLER -> {
                ActiveHitbox(
                    ownerId = id,
                    team = CombatTeam.ENEMY,
                    rect = RectF2D(
                        left = x - kind.width * 0.56f,
                        top = y - kind.height * 0.92f,
                        right = x + kind.width * 0.56f,
                        bottom = y - 2f,
                    ),
                    damage = kind.attackDamage,
                    knockbackDirX = facing.sign,
                    knockbackX = 240f,
                    knockbackY = -170f,
                    hitstopSec = 0.06f,
                    cameraTrauma = 0.24f,
                )
            }
            EnemyKind.ASH_SENTINEL -> {
                val p = attackProgress
                if (p < 0.15f || p > 0.85f) return null
                val reachLeft = if (facing == Facing.RIGHT) x - 8f else x - 92f
                val reachRight = if (facing == Facing.RIGHT) x + 92f else x + 8f
                ActiveHitbox(
                    ownerId = id,
                    team = CombatTeam.ENEMY,
                    rect = RectF2D(
                        left = reachLeft,
                        top = y - 76f,
                        right = reachRight,
                        bottom = y,
                    ),
                    damage = kind.attackDamage,
                    knockbackDirX = facing.sign,
                    knockbackX = 330f,
                    knockbackY = -220f,
                    hitstopSec = 0.085f,
                    cameraTrauma = 0.34f,
                    isHeavy = true,
                )
            }
            EnemyKind.WISP_REAVER, EnemyKind.BELL_ACOLYTE -> null // Uses projectiles
        }
    }

    fun applyHit(
        damage: Int,
        knockbackDirX: Float,
        knockbackX: Float,
        knockbackY: Float,
    ): Boolean {
        if (!health.takeDamage(damage)) return false
        velX = knockbackDirX * knockbackX * if (kind == EnemyKind.ASH_SENTINEL) 0.58f else 0.95f
        if (kind.isFlying) {
            velY = knockbackY * 0.35f
        } else if (knockbackY < -20f) {
            velY = knockbackY * 0.45f
        }
        if (!health.isAlive) {
            state = EnemyState.DEAD
            stateTimer = 0.6f
            velY = if (kind.isFlying) -40f else -140f
        } else if (state != EnemyState.STAGGERED && (kind != EnemyKind.ASH_SENTINEL || damage >= 26)) {
            state = EnemyState.HURT
            stateTimer = 0.22f
        }
        return true
    }

    fun staggerFromParry() {
        if (!health.isAlive) return
        state = EnemyState.STAGGERED
        stateTimer = 1.25f
        velX = -facing.sign * 190f
        health.tick(0f)
    }

    fun update(
        dt: Float,
        playerX: Float,
        playerY: Float,
        playerAlive: Boolean,
        world: GameWorld,
        onSpawnProjectile: (EnemyProjectile) -> Unit,
    ) {
        animTime += dt
        health.tick(dt)
        if (attackCooldown > 0f) attackCooldown = (attackCooldown - dt).coerceAtLeast(0f)

        if (state == EnemyState.DEAD) {
            deathFadeAlpha = (deathFadeAlpha - dt * 1.9f).coerceAtLeast(0f)
            velX *= 0.90f
            x += velX * dt
            return
        }

        val dx = playerX - x
        val dy = (playerY - 34f) - (y - kind.height * 0.5f)
        val dist = hypot(dx, dy)
        val playerInVerticalBand = if (kind.isFlying) abs(dy) < 260f else abs(dy) < 135f
        val canSeePlayer = playerAlive && dist <= kind.detectRange && playerInVerticalBand

        if (stateTimer > 0f) stateTimer = (stateTimer - dt).coerceAtLeast(0f)

        when (state) {
            EnemyState.IDLE -> {
                velX = moveToward(velX, 0f, 600f * dt)
                if (canSeePlayer) {
                    state = EnemyState.DETECT
                    stateTimer = 0.22f
                    facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                } else if (stateTimer <= 0f) {
                    state = EnemyState.PATROL
                }
            }

            EnemyState.PATROL -> {
                velX = facing.sign * kind.patrolSpeed
                if (x <= spawn.patrolMinX) {
                    facing = Facing.RIGHT
                } else if (x >= spawn.patrolMaxX) {
                    facing = Facing.LEFT
                }
                if (canSeePlayer) {
                    state = EnemyState.DETECT
                    stateTimer = 0.20f
                    facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                }
            }

            EnemyState.DETECT -> {
                velX = moveToward(velX, 0f, 650f * dt)
                if (stateTimer <= 0f) {
                    state = EnemyState.CHASE
                }
            }

            EnemyState.CHASE -> {
                if (!playerAlive || dist > kind.detectRange * 1.45f) {
                    state = EnemyState.PATROL
                } else {
                    facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                    val inRange = if (kind.isFlying) {
                        dist <= kind.attackRange
                    } else {
                        abs(dx) <= kind.attackRange && abs(dy) < 95f
                    }
                    if (inRange && attackCooldown <= 0f) {
                        state = EnemyState.PREPARE_ATTACK
                        stateTimer = kind.telegraphSec
                        hasFiredThisAttack = false
                        velX = 0f
                    } else if (kind.isFlying && dist < 170f) {
                        // Wisp keeps atmospheric spacing
                        velX = -facing.sign * kind.chaseSpeed * 0.7f
                    } else {
                        velX = facing.sign * kind.chaseSpeed
                    }
                }
            }

            EnemyState.PREPARE_ATTACK -> {
                velX = moveToward(velX, 0f, 700f * dt)
                facing = if (dx >= 0f) Facing.RIGHT else Facing.LEFT
                if (stateTimer <= 0f) {
                    state = EnemyState.ATTACK
                    stateTimer = kind.attackSec
                    if (kind == EnemyKind.HOLLOW_CRAWLER) {
                        velX = facing.sign * 340f
                    } else if (kind == EnemyKind.ASH_SENTINEL) {
                        velX = facing.sign * 95f
                    }
                }
            }

            EnemyState.ATTACK -> {
                if ((kind == EnemyKind.WISP_REAVER || kind == EnemyKind.BELL_ACOLYTE) && !hasFiredThisAttack) {
                    hasFiredThisAttack = true
                    val len = dist.coerceAtLeast(1f)
                    if (kind == EnemyKind.BELL_ACOLYTE) {
                        val baseSpeed = 300f
                        val baseAngle = kotlin.math.atan2(dy, dx)
                        for (offset in listOf(-0.18f, 0.18f)) {
                            val ang = baseAngle + offset
                            onSpawnProjectile(
                                EnemyProjectile(
                                    id = "${id}_sonar_${animTime.toInt()}_${offset}",
                                    x = x + facing.sign * 18f,
                                    y = y - kind.height * 0.48f,
                                    vx = kotlin.math.cos(ang) * baseSpeed,
                                    vy = kotlin.math.sin(ang) * baseSpeed,
                                    damage = kind.attackDamage,
                                    radius = 12f,
                                )
                            )
                        }
                    } else {
                        val speed = 340f
                        onSpawnProjectile(
                            EnemyProjectile(
                                id = "${id}_bolt_${animTime.toInt()}",
                                x = x + facing.sign * 18f,
                                y = y - kind.height * 0.52f,
                                vx = (dx / len) * speed,
                                vy = (dy / len) * speed,
                                damage = kind.attackDamage,
                            )
                        )
                    }
                }
                if (kind == EnemyKind.ASH_SENTINEL) {
                    velX = moveToward(velX, 0f, 450f * dt)
                }
                if (stateTimer <= 0f) {
                    state = EnemyState.RECOVERY
                    stateTimer = kind.recoverySec
                    attackCooldown = if (kind == EnemyKind.WISP_REAVER || kind == EnemyKind.BELL_ACOLYTE) 1.65f else 0.85f
                    velX = 0f
                }
            }

            EnemyState.RECOVERY -> {
                velX = moveToward(velX, 0f, 700f * dt)
                if (stateTimer <= 0f) {
                    state = if (canSeePlayer) EnemyState.CHASE else EnemyState.PATROL
                }
            }

            EnemyState.HURT -> {
                velX = moveToward(velX, 0f, 720f * dt)
                if (stateTimer <= 0f) {
                    state = if (canSeePlayer) EnemyState.CHASE else EnemyState.PATROL
                }
            }

            EnemyState.STAGGERED -> {
                velX = moveToward(velX, 0f, 680f * dt)
                if (stateTimer <= 0f) {
                    attackCooldown = 0.55f
                    state = if (canSeePlayer) EnemyState.CHASE else EnemyState.PATROL
                }
            }

            EnemyState.DEAD -> Unit
        }

        // Integrate position
        if (kind.isFlying) {
            val targetHoverY = baseY + sin(animTime * 2.4f) * 20f
            velY += (targetHoverY - y) * 6.5f * dt
            velY *= 0.90f
            x = (x + velX * dt).coerceIn(spawn.patrolMinX - 80f, spawn.patrolMaxX + 80f)
            y = (y + velY * dt).coerceIn(220f, world.height - 120f)
        } else {
            x += velX * dt
            // Keep ground enemies inside their patrol shelf so they don't walk off cliffs blindly
            if (state == EnemyState.PATROL || state == EnemyState.CHASE || state == EnemyState.ATTACK) {
                x = x.coerceIn(spawn.patrolMinX - 36f, spawn.patrolMaxX + 36f)
            }
            velY = (velY + GameConfig.GRAVITY_FALL * dt).coerceAtMost(GameConfig.MAX_FALL_SPEED)
            y += velY * dt
            if (y > baseY) {
                y = baseY
                velY = 0f
            }
        }
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            abs(target - current) <= maxDelta -> target
            current < target -> current + maxDelta
            else -> current - maxDelta
        }
    }
}
