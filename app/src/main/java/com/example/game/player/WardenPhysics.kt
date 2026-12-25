package com.example.game.player

import com.example.game.combat.ActiveHitbox
import com.example.game.combat.AttackData
import com.example.game.combat.AttackLibrary
import com.example.game.combat.CombatTeam
import com.example.game.combat.HealthComponent
import com.example.game.core.Facing
import com.example.game.core.GameConfig
import com.example.game.core.InputState
import com.example.game.core.RectF2D
import com.example.game.data.EquipmentModifiers
import com.example.game.data.SkillModifiers
import com.example.game.data.TraversalAbility
import com.example.game.world.GameWorld
import kotlin.math.abs

/**
 * Deterministic physics controller, Combat FSM, and Health/Echo manager for The Warden.
 * Integrates equipped Weapon/Relic stat modifiers and Skill Tree perks seamlessly.
 */
class WardenPhysics(
    spawnX: Float = GameConfig.SPAWN_X,
    spawnY: Float = GameConfig.SPAWN_Y,
) {
    val health = HealthComponent(GameConfig.MAX_HP, defaultInvulnSec = GameConfig.PLAYER_HURT_INVULN)
    var modifiers: EquipmentModifiers = EquipmentModifiers()
        private set
    var skillModifiers: SkillModifiers = SkillModifiers()
        private set

    fun applyModifiers(mods: EquipmentModifiers, skills: SkillModifiers = skillModifiers) {
        modifiers = mods
        skillModifiers = skills
        health.setMaxHp(GameConfig.MAX_HP + mods.maxHpBonus + skills.maxHpBonus)
    }

    fun applyConsumableVial() {
        val healed = health.heal(40)
        gainEcho(50f)
        eventsBuffer.add(WardenEvent.Healed(x, y - 38f, healed))
    }

    var x: Float = spawnX
        private set
    var y: Float = spawnY
        private set
    var velX: Float = 0f
        private set
    var velY: Float = 0f
        private set

    var facing: Facing = Facing.RIGHT
        private set
    var state: WardenState = WardenState.IDLE
        private set

    var onGround: Boolean = false
        private set
    var canDoubleJump: Boolean = true
        private set
    var touchingWallDir: Int = 0
        private set
    var isWallSliding: Boolean = false
        private set
    var wallJumpLockTimer: Float = 0f
        private set
    var unlockedAbilities: Set<TraversalAbility> = TraversalAbility.entries.toSet()
    var openedRuneDoorIds: Set<String> = emptySet()

    fun hasAbility(ability: TraversalAbility): Boolean = ability in unlockedAbilities

    fun syncProgression(abilities: Set<TraversalAbility>, openedDoors: Set<String>) {
        val hadDoubleJump = hasAbility(TraversalAbility.DOUBLE_JUMP)
        unlockedAbilities = abilities
        openedRuneDoorIds = openedDoors
        val hasDoubleJumpNow = hasAbility(TraversalAbility.DOUBLE_JUMP)
        if (!hasDoubleJumpNow) {
            canDoubleJump = false
        } else if (!hadDoubleJump) {
            canDoubleJump = true
        }
    }

    val hp: Int get() = health.hp
    val isAlive: Boolean get() = health.isAlive
    var echoEnergy: Float = 65f
        private set

    // Movement timers
    var coyoteTimer: Float = 0f
        private set
    var jumpBufferTimer: Float = 0f
        private set
    var dashTimer: Float = 0f
        private set
    var dashCooldownTimer: Float = 0f
        private set
    var landingTimer: Float = 0f
        private set
    var dropThroughTimer: Float = 0f
        private set

    // Combat timers & state
    var attackTimer: Float = 0f
        private set
    var attackCooldownTimer: Float = 0f
        private set
    var activeAttack: AttackData? = null
        private set
    var attackSwingId: Int = 0
        private set
    var comboStep: Int = 0
        private set
    var comboWindowTimer: Float = 0f
        private set
    var heavyChargeTimer: Float = 0f
        private set
    var parryTimer: Float = 0f
        private set
    var parryCooldownTimer: Float = 0f
        private set
    var healTimer: Float = 0f
        private set
    var hurtTimer: Float = 0f
        private set
    var specialTimer: Float = 0f
        private set

    var checkpointX: Float = spawnX
        private set
    var checkpointY: Float = spawnY
        private set

    var lastAttackFacing: Facing = Facing.RIGHT
        private set
    var attackProgress: Float = 0f
        private set
    var specialProgress: Float = 0f
        private set

    val isParryActive: Boolean get() = parryTimer > 0f && isAlive
    val isChargingHeavy: Boolean get() = heavyChargeTimer >= 0.14f && attackTimer <= 0f && isAlive
    val isHurtFlash: Boolean get() = health.flashTimer > 0f

    private var wasOnGround: Boolean = false
    private var wasAttackHeld: Boolean = false
    private var heavyReleasedThisHold: Boolean = false
    private var dashDir: Float = 1f
    private var isDodgeStep: Boolean = false
    private val eventsBuffer: MutableList<WardenEvent> = mutableListOf()

    val hitbox: RectF2D
        get() = RectF2D(
            left = x - GameConfig.PLAYER_WIDTH * 0.5f,
            top = y - GameConfig.PLAYER_HEIGHT,
            right = x + GameConfig.PLAYER_WIDTH * 0.5f,
            bottom = y,
        )

    fun activeAttackHitbox(): ActiveHitbox? {
        if (!isAlive) return null
        if (specialTimer > 0f) {
            val elapsed = GameConfig.SPECIAL_PULSE_DURATION - specialTimer
            val data = AttackLibrary.ECHO_PULSE
            if (elapsed in data.activeStart..data.activeEnd) {
                return ActiveHitbox(
                    ownerId = "warden_pulse_$attackSwingId",
                    team = CombatTeam.PLAYER,
                    rect = RectF2D(x - data.rangeX, y + data.offsetY - data.height * 0.5f, x + data.rangeX, y + data.offsetY + data.height * 0.5f),
                    damage = data.damage,
                    knockbackDirX = 0f,
                    knockbackX = data.knockbackX,
                    knockbackY = data.knockbackY,
                    hitstopSec = data.hitstopSec,
                    cameraTrauma = data.cameraTrauma,
                    echoGain = 0f,
                    isHeavy = true,
                )
            }
            return null
        }

        val atk = activeAttack ?: return null
        if (attackTimer <= 0f) return null
        val elapsed = atk.duration - attackTimer
        if (elapsed < atk.activeStart || elapsed > atk.activeEnd) return null

        val rect = if (atk.isDownward) {
            RectF2D(
                left = x - atk.rangeX * 0.55f,
                top = y - 16f,
                right = x + atk.rangeX * 0.55f,
                bottom = y + atk.height - 8f,
            )
        } else {
            val dir = lastAttackFacing.sign
            val left = if (dir > 0f) x - 8f else x - atk.rangeX
            val right = if (dir > 0f) x + atk.rangeX else x + 8f
            RectF2D(
                left = left,
                top = y + atk.offsetY - atk.height * 0.5f,
                right = right,
                bottom = y + atk.offsetY + atk.height * 0.5f,
            )
        }

        val damageMult = modifiers.damageMultiplier *
            skillModifiers.meleeDamageMult *
            (if (atk.isHeavy) skillModifiers.heavyDamageMult else 1f)
        return ActiveHitbox(
            ownerId = "warden_atk_$attackSwingId",
            team = CombatTeam.PLAYER,
            rect = rect,
            damage = (atk.damage * damageMult).toInt().coerceAtLeast(1),
            knockbackDirX = lastAttackFacing.sign,
            knockbackX = atk.knockbackX,
            knockbackY = atk.knockbackY,
            hitstopSec = atk.hitstopSec,
            cameraTrauma = atk.cameraTrauma,
            echoGain = atk.echoGain,
            isHeavy = atk.isHeavy,
            isDownward = atk.isDownward,
        )
    }

    var difficultyDamageMult: Float = 1.0f
    var difficultyEchoMult: Float = 1.0f

    fun gainEcho(amount: Float) {
        if (amount <= 0f) return
        echoEnergy = (echoEnergy + amount * difficultyEchoMult).coerceAtMost(GameConfig.MAX_ECHO)
    }

    fun pogoBounce() {
        velY = GameConfig.POGO_BOUNCE_VELOCITY
        canDoubleJump = hasAbility(TraversalAbility.DOUBLE_JUMP)
        onGround = false
    }

    fun grantParryReward() {
        gainEcho(GameConfig.PARRY_ECHO_REWARD + modifiers.parryEchoBonus + skillModifiers.parryEchoBonus)
        parryTimer = 0f
        parryCooldownTimer = 0.14f * modifiers.parryCooldownMult
        health.grantInvulnerability(0.35f)
    }

    fun applyDamage(amount: Int, knockbackDirX: Float, knockbackX: Float, knockbackY: Float): Boolean {
        if (!isAlive || dashTimer > 0f) return false // Dash gives crisp i-frames!
        val mitigated = (amount * difficultyDamageMult * (1f - modifiers.damageReduction)).toInt().coerceAtLeast(1)
        if (!health.takeDamage(mitigated)) return false

        attackTimer = 0f
        activeAttack = null
        healTimer = 0f
        parryTimer = 0f
        specialTimer = 0f
        hurtTimer = GameConfig.PLAYER_HURT_DURATION
        velX = knockbackDirX * knockbackX
        velY = knockbackY

        if (!health.isAlive) {
            state = WardenState.DEATH
            eventsBuffer.add(WardenEvent.Died)
        } else {
            state = WardenState.HIT
            eventsBuffer.add(WardenEvent.Hurt(x, y - 34f, mitigated))
        }
        return true
    }

    fun setCheckpoint(cx: Float, cy: Float) {
        checkpointX = cx
        checkpointY = cy
    }

    fun restoreFullVitals() {
        health.resetFull()
        echoEnergy = GameConfig.MAX_ECHO
    }

    fun respawnAtCheckpoint() {
        x = checkpointX
        y = checkpointY - 4f
        velX = 0f
        velY = 0f
        onGround = false
        wasOnGround = false
        canDoubleJump = hasAbility(TraversalAbility.DOUBLE_JUMP)
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        dashTimer = 0f
        attackTimer = 0f
        activeAttack = null
        specialTimer = 0f
        parryTimer = 0f
        healTimer = 0f
        hurtTimer = 0f
        landingTimer = 0f
        dropThroughTimer = 0f
        touchingWallDir = 0
        isWallSliding = false
        wallJumpLockTimer = 0f
        comboStep = 0
        heavyChargeTimer = 0f
        health.resetFull()
        echoEnergy = 65f
        state = WardenState.IDLE
        eventsBuffer.add(WardenEvent.Respawned)
    }

    fun drainEvents(): List<WardenEvent> {
        if (eventsBuffer.isEmpty()) return emptyList()
        val copy = eventsBuffer.toList()
        eventsBuffer.clear()
        return copy
    }

    fun step(dt: Float, input: InputState, world: GameWorld, memoryShiftActive: Boolean = false) {
        wasOnGround = onGround
        health.tick(dt)

        if (!isAlive) {
            velX *= 0.88f
            velY = (velY + GameConfig.GRAVITY_FALL * dt).coerceAtMost(GameConfig.MAX_FALL_SPEED)
            resolveHorizontal(dt, world, memoryShiftActive)
            resolveVertical(dt, y, world, memoryShiftActive)
            state = WardenState.DEATH
            return
        }

        // Tick timers
        if (coyoteTimer > 0f) coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)
        if (jumpBufferTimer > 0f) jumpBufferTimer = (jumpBufferTimer - dt).coerceAtLeast(0f)
        if (dashCooldownTimer > 0f) dashCooldownTimer = (dashCooldownTimer - dt).coerceAtLeast(0f)
        if (attackCooldownTimer > 0f) attackCooldownTimer = (attackCooldownTimer - dt).coerceAtLeast(0f)
        if (comboWindowTimer > 0f) {
            comboWindowTimer = (comboWindowTimer - dt).coerceAtLeast(0f)
            if (comboWindowTimer <= 0f) comboStep = 0
        }
        if (parryTimer > 0f) parryTimer = (parryTimer - dt).coerceAtLeast(0f)
        if (parryCooldownTimer > 0f) parryCooldownTimer = (parryCooldownTimer - dt).coerceAtLeast(0f)
        if (healTimer > 0f) healTimer = (healTimer - dt).coerceAtLeast(0f)
        if (hurtTimer > 0f) hurtTimer = (hurtTimer - dt).coerceAtLeast(0f)
        if (landingTimer > 0f) landingTimer = (landingTimer - dt).coerceAtLeast(0f)
        if (dropThroughTimer > 0f) dropThroughTimer = (dropThroughTimer - dt).coerceAtLeast(0f)
        if (wallJumpLockTimer > 0f) wallJumpLockTimer = (wallJumpLockTimer - dt).coerceAtLeast(0f)

        // Gentle Echo regeneration (boosted by relics & Memory Keeper skills)
        echoEnergy = (echoEnergy + GameConfig.ECHO_REGEN_PER_SEC * modifiers.echoRegenMult * skillModifiers.echoRegenMult * dt).coerceAtMost(GameConfig.MAX_ECHO)

        if (input.jumpJustPressed) {
            jumpBufferTimer = GameConfig.JUMP_BUFFER_TIME
        }

        // Allow facing changes when free
        if (dashTimer <= 0f && attackTimer <= 0f && hurtTimer <= 0f) {
            facing = Facing.fromAxis(input.moveX, facing)
        }

        // Parry Ward
        if (input.parryJustPressed && parryCooldownTimer <= 0f && dashTimer <= 0f && hurtTimer <= 0f) {
            parryTimer = GameConfig.PARRY_DURATION + skillModifiers.parryWindowBonusSec
            parryCooldownTimer = GameConfig.PARRY_COOLDOWN * modifiers.parryCooldownMult
            attackTimer = 0f
            activeAttack = null
            healTimer = 0f
            velX *= 0.25f
            state = WardenState.PARRY
            eventsBuffer.add(WardenEvent.ParryRaised(x + facing.sign * 20f, y - 36f))
        }

        // Healing Focus
        if (input.healJustPressed && onGround && healTimer <= 0f && dashTimer <= 0f && hurtTimer <= 0f &&
            echoEnergy >= GameConfig.HEAL_ECHO_COST && health.hp < health.maxHp
        ) {
            echoEnergy -= GameConfig.HEAL_ECHO_COST
            val restored = health.heal(GameConfig.HEAL_HP_AMOUNT + skillModifiers.healBonusHp)
            healTimer = GameConfig.HEAL_DURATION
            velX = 0f
            attackTimer = 0f
            activeAttack = null
            eventsBuffer.add(WardenEvent.Healed(x, y - 38f, restored))
        }

        // Dash / Evasive Dodge (requires SPECTRAL_DASH ability)
        if (input.dashJustPressed && hasAbility(TraversalAbility.SPECTRAL_DASH) &&
            dashCooldownTimer <= 0f && dashTimer <= 0f && hurtTimer <= 0f
        ) {
            isDodgeStep = onGround && ((input.moveX * facing.sign < -0.1f) || input.moveY > 0.35f)
            dashTimer = GameConfig.DASH_DURATION + skillModifiers.dashInvulnBonusSec
            dashCooldownTimer = GameConfig.DASH_COOLDOWN * modifiers.dashCooldownMult * skillModifiers.dashCooldownMult
            dashDir = when {
                abs(input.moveX) > 0.1f -> if (input.moveX > 0f) 1f else -1f
                isDodgeStep -> -facing.sign
                else -> facing.sign
            }
            if (!isDodgeStep) {
                facing = if (dashDir > 0f) Facing.RIGHT else Facing.LEFT
            }
            velX = dashDir * (if (isDodgeStep) GameConfig.DASH_SPEED * 0.85f else GameConfig.DASH_SPEED)
            velY = 0f
            attackTimer = 0f
            activeAttack = null
            specialTimer = 0f
            parryTimer = 0f
            healTimer = 0f
            heavyChargeTimer = 0f
            state = if (isDodgeStep) WardenState.DODGE else WardenState.DASH
            eventsBuffer.add(WardenEvent.Dashed(x, y - 34f, dashDir))
        }

        // Special Echo Pulse AoE
        if (input.skillJustPressed && specialTimer <= 0f && dashTimer <= 0f && hurtTimer <= 0f && echoEnergy >= GameConfig.SPECIAL_ECHO_COST) {
            echoEnergy -= GameConfig.SPECIAL_ECHO_COST
            specialTimer = GameConfig.SPECIAL_PULSE_DURATION
            specialProgress = 0f
            attackTimer = 0f
            activeAttack = null
            attackSwingId++
            state = WardenState.SPECIAL_PULSE
            eventsBuffer.add(WardenEvent.EchoPulse(x, y - 38f))
        }

        // Heavy Attack Charge tracking
        if (input.attackHeld && dashTimer <= 0f && hurtTimer <= 0f) {
            if (!wasAttackHeld) heavyReleasedThisHold = false
            heavyChargeTimer += dt
        } else {
            if (wasAttackHeld && !heavyReleasedThisHold && heavyChargeTimer >= GameConfig.HEAVY_CHARGE_TIME &&
                attackTimer <= 0f && dashTimer <= 0f && hurtTimer <= 0f
            ) {
                triggerAttack(AttackLibrary.HEAVY_CLEAVE, isAir = !onGround)
                heavyReleasedThisHold = true
            }
            heavyChargeTimer = 0f
        }
        wasAttackHeld = input.attackHeld

        // Quick Attack tap (3-hit ground combo OR air slash OR downward pogo!)
        if (input.attackJustPressed && attackCooldownTimer <= 0f && attackTimer <= 0f &&
            dashTimer <= 0f && specialTimer <= 0f && parryTimer <= 0f && hurtTimer <= 0f
        ) {
            val attackData = when {
                !onGround && input.isPressingDown && hasAbility(TraversalAbility.DOWN_STRIKE) -> AttackLibrary.DOWN_POGO
                !onGround -> AttackLibrary.AIR_SLASH
                comboStep == 0 -> AttackLibrary.COMBO_1
                comboStep == 1 -> AttackLibrary.COMBO_2
                else -> AttackLibrary.COMBO_3
            }
            if (onGround) {
                comboStep = (comboStep + 1) % 3
                comboWindowTimer = GameConfig.COMBO_WINDOW_TIME
            }
            triggerAttack(attackData, isAir = !onGround)
        }

        // Drop through one-way platforms
        if (onGround && input.isPressingDown && input.jumpJustPressed && hurtTimer <= 0f) {
            dropThroughTimer = GameConfig.DROP_THROUGH_DURATION
            jumpBufferTimer = 0f
            onGround = false
            coyoteTimer = 0f
            velY = 120f
        }

        // Movement physics
        if (dashTimer > 0f) {
            dashTimer = (dashTimer - dt).coerceAtLeast(0f)
            velX = dashDir * (if (isDodgeStep) GameConfig.DASH_SPEED * 0.85f else GameConfig.DASH_SPEED)
            velY = 0f
            if (dashTimer <= 0f) {
                velX *= 0.45f
                isDodgeStep = false
            }
        } else if (hurtTimer > 0f) {
            velX *= 0.90f
            velY = (velY + GameConfig.GRAVITY_FALL * dt).coerceAtMost(GameConfig.MAX_FALL_SPEED)
        } else {
            val moveScale = (if (healTimer > 0f || parryTimer > 0f) 0.15f else 1f) * modifiers.moveSpeedMult * skillModifiers.moveSpeedMult
            val targetSpeed = when {
                abs(input.moveX) < 0.08f -> 0f
                abs(input.moveX) < 0.58f -> (input.moveX * GameConfig.MOVE_WALK_SPEED / 0.58f) * moveScale
                else -> (input.moveX.coerceIn(-1f, 1f) * GameConfig.MOVE_RUN_SPEED) * moveScale
            }
            val accelRate = when {
                onGround && abs(targetSpeed) > 1f -> GameConfig.GROUND_ACCEL
                onGround -> GameConfig.GROUND_DECEL
                abs(targetSpeed) > 1f -> GameConfig.AIR_ACCEL
                else -> GameConfig.AIR_DECEL
            }
            if (wallJumpLockTimer <= 0f) {
                velX = moveToward(velX, targetSpeed, accelRate * dt)
            }

            if (jumpBufferTimer > 0f && healTimer <= 0f) {
                if (onGround || coyoteTimer > 0f) {
                    velY = GameConfig.JUMP_VELOCITY
                    onGround = false
                    coyoteTimer = 0f
                    jumpBufferTimer = 0f
                    landingTimer = 0f
                    isWallSliding = false
                    state = WardenState.JUMP
                    eventsBuffer.add(WardenEvent.Jumped(x, y, isDoubleJump = false))
                } else if (hasAbility(TraversalAbility.WALL_CLIMB) && touchingWallDir != 0) {
                    // Wall kick away from sheer wall
                    velX = -touchingWallDir * GameConfig.WALL_JUMP_VELOCITY_X
                    velY = GameConfig.WALL_JUMP_VELOCITY_Y
                    facing = if (touchingWallDir > 0) Facing.LEFT else Facing.RIGHT
                    wallJumpLockTimer = GameConfig.WALL_JUMP_LOCK_TIME
                    canDoubleJump = hasAbility(TraversalAbility.DOUBLE_JUMP)
                    isWallSliding = false
                    jumpBufferTimer = 0f
                    state = WardenState.JUMP
                    eventsBuffer.add(WardenEvent.Jumped(x, y - 10f, isDoubleJump = false))
                } else if (canDoubleJump && hasAbility(TraversalAbility.DOUBLE_JUMP)) {
                    velY = GameConfig.DOUBLE_JUMP_VELOCITY
                    canDoubleJump = false
                    jumpBufferTimer = 0f
                    state = WardenState.DOUBLE_JUMP
                    eventsBuffer.add(WardenEvent.Jumped(x, y - 6f, isDoubleJump = true))
                }
            }

            if (!input.jumpHeld && velY < -140f) {
                velY *= (1f - (1f - GameConfig.JUMP_CUT_MULTIPLIER) * (dt * 12f).coerceAtMost(1f))
            }

            val pushingTowardWall = touchingWallDir != 0 && input.moveX * touchingWallDir > 0.1f
            isWallSliding = !onGround && hasAbility(TraversalAbility.WALL_CLIMB) &&
                touchingWallDir != 0 && velY >= 0f && pushingTowardWall

            val gravity = if (velY < 0f) GameConfig.GRAVITY_RISE else GameConfig.GRAVITY_FALL
            val maxFall = if (isWallSliding) GameConfig.WALL_SLIDE_MAX_SPEED else GameConfig.MAX_FALL_SPEED
            velY = (velY + gravity * dt).coerceAtMost(maxFall)
        }

        // Advance active attack & special timers
        if (attackTimer > 0f) {
            val total = activeAttack?.duration ?: GameConfig.ATTACK_DURATION
            attackTimer = (attackTimer - dt).coerceAtLeast(0f)
            attackProgress = (1f - attackTimer / total).coerceIn(0f, 1f)
            if (attackTimer <= 0f) activeAttack = null
        }
        if (specialTimer > 0f) {
            specialTimer = (specialTimer - dt).coerceAtLeast(0f)
            specialProgress = (1f - specialTimer / GameConfig.SPECIAL_PULSE_DURATION).coerceIn(0f, 1f)
        }

        // Move & resolve collisions
        val prevBottom = y
        val preImpactVelY = velY
        resolveHorizontal(dt, world, memoryShiftActive)
        resolveVertical(dt, prevBottom, world, memoryShiftActive)

        if (onGround) {
            coyoteTimer = GameConfig.COYOTE_TIME
            canDoubleJump = hasAbility(TraversalAbility.DOUBLE_JUMP)
            if (!wasOnGround) {
                val isHeavy = preImpactVelY >= GameConfig.HEAVY_LAND_VELOCITY
                if (isHeavy) landingTimer = GameConfig.LANDING_RECOVERY_TIME
                eventsBuffer.add(WardenEvent.Landed(x, y, heavy = isHeavy))
            }
        } else if (wasOnGround && velY >= 0f) {
            coyoteTimer = GameConfig.COYOTE_TIME
        }

        // Abyss safety damage & respawn
        if (y > world.height + 160f) {
            respawnAtCheckpoint()
            return
        }

        state = resolveState(input)
    }

    private fun triggerAttack(data: AttackData, isAir: Boolean) {
        activeAttack = data
        attackTimer = data.duration
        attackCooldownTimer = GameConfig.ATTACK_COOLDOWN
        lastAttackFacing = facing
        attackProgress = 0f
        attackSwingId++
        if (!isAir) {
            velX += facing.sign * (if (data.isHeavy) 125f else 68f)
        }
        state = when {
            data.isHeavy -> WardenState.HEAVY_ATTACK
            data.isDownward -> WardenState.DOWN_ATTACK
            isAir -> WardenState.AIR_ATTACK
            else -> WardenState.ATTACK
        }
        eventsBuffer.add(WardenEvent.Attacked(x + facing.sign * 34f, y - 36f, facing.sign, isAir, comboStep, data.isHeavy))
    }

    private fun resolveHorizontal(dt: Float, world: GameWorld, memoryShiftActive: Boolean) {
        x += velX * dt
        touchingWallDir = 0
        val box = hitbox
        val probePad = 2.5f
        for (platform in world.platforms) {
            if (platform.isOneWay) continue
            if (platform.isMemoryOnly && !memoryShiftActive) continue
            if (platform.id in openedRuneDoorIds) continue
            if (box.intersects(platform.rect)) {
                if (velX > 0f) {
                    x = platform.rect.left - GameConfig.PLAYER_WIDTH * 0.5f - 0.01f
                    velX = 0f
                    touchingWallDir = 1
                } else if (velX < 0f) {
                    x = platform.rect.right + GameConfig.PLAYER_WIDTH * 0.5f + 0.01f
                    velX = 0f
                    touchingWallDir = -1
                }
            } else if (!onGround && platform.rect.height >= 120f) {
                // Detect gentle wall proximity for smooth wall-slide / wall-jump even at 0 velX
                val vOverlap = box.bottom > platform.rect.top + 8f && box.top < platform.rect.bottom - 8f
                if (vOverlap) {
                    if (abs(box.right - platform.rect.left) <= probePad) touchingWallDir = 1
                    else if (abs(box.left - platform.rect.right) <= probePad) touchingWallDir = -1
                }
            }
        }
    }

    private fun resolveVertical(dt: Float, prevBottom: Float, world: GameWorld, memoryShiftActive: Boolean) {
        onGround = false
        y += velY * dt
        val box = hitbox

        for (platform in world.platforms) {
            if (platform.isMemoryOnly && !memoryShiftActive) continue
            if (platform.id in openedRuneDoorIds) continue
            if (platform.isOneWay) {
                if (dropThroughTimer > 0f || velY < 0f) continue
                val horizontalOverlap = box.right > platform.rect.left + 2f && box.left < platform.rect.right - 2f
                val crossedTop = prevBottom <= platform.rect.top + 8f && box.bottom >= platform.rect.top
                if (horizontalOverlap && crossedTop) {
                    y = platform.rect.top
                    velY = 0f
                    onGround = true
                }
                continue
            }

            if (box.intersects(platform.rect)) {
                if (velY >= 0f) {
                    y = platform.rect.top
                    velY = 0f
                    onGround = true
                } else if (velY < 0f) {
                    y = platform.rect.bottom + GameConfig.PLAYER_HEIGHT
                    velY = 0f
                }
            }
        }
    }

    private fun resolveState(input: InputState): WardenState = when {
        !isAlive -> WardenState.DEATH
        hurtTimer > 0f -> WardenState.HIT
        dashTimer > 0f -> if (isDodgeStep) WardenState.DODGE else WardenState.DASH
        parryTimer > 0f -> WardenState.PARRY
        healTimer > 0f -> WardenState.HEAL
        specialTimer > 0f -> WardenState.SPECIAL_PULSE
        attackTimer > 0f && activeAttack?.isHeavy == true -> WardenState.HEAVY_ATTACK
        attackTimer > 0f && activeAttack?.isDownward == true -> WardenState.DOWN_ATTACK
        attackTimer > 0f && !onGround -> WardenState.AIR_ATTACK
        attackTimer > 0f -> WardenState.ATTACK
        !onGround && velY < 0f && !canDoubleJump -> WardenState.DOUBLE_JUMP
        !onGround && velY < 0f -> WardenState.JUMP
        !onGround -> WardenState.FALL
        landingTimer > 0f -> WardenState.LAND
        abs(velX) > 215f -> WardenState.RUN
        abs(velX) > 18f || input.isMovingHorizontally -> WardenState.WALK
        else -> WardenState.IDLE
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            abs(target - current) <= maxDelta -> target
            current < target -> current + maxDelta
            else -> current - maxDelta
        }
    }
}
