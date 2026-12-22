package com.example.game.player

import com.example.game.core.Facing
import com.example.game.core.Vec2
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

data class AfterImage(
    val x: Float,
    val y: Float,
    val facing: Facing,
    val alpha: Float,
    val state: WardenState,
)

/**
 * Holds secondary animation motion for The Warden:
 * cloak trailing nodes, squash & stretch springs, stride phase, glow pulse, and dash echoes.
 */
class WardenAnimationState {
    var time: Float = 0f
        private set
    var walkCycle: Float = 0f
        private set
    var scaleX: Float = 1f
        private set
    var scaleY: Float = 1f
        private set
    var currentLeanDeg: Float = 0f
        private set
    var currentBobY: Float = 0f
        private set
    var actionSpinDeg: Float = 0f
        private set
    var lastFootstepStep: Int = -1
        private set
    private var prevState: WardenState = WardenState.IDLE

    // Flowing cloak ribbon (world-space trailing points behind shoulder)
    val cloakNodes: MutableList<Vec2> = MutableList(7) { Vec2(0f, 0f) }
    val afterImages: MutableList<AfterImage> = mutableListOf()
    private var afterImageTimer: Float = 0f
    private var cloakInitialized: Boolean = false

    fun reset(anchorX: Float, anchorY: Float) {
        cloakInitialized = false
        afterImages.clear()
        afterImageTimer = 0f
        scaleX = 1f
        scaleY = 1f
        currentLeanDeg = 0f
        currentBobY = 0f
        actionSpinDeg = 0f
        prevState = WardenState.IDLE
        initCloak(anchorX, anchorY)
    }

    private fun initCloak(anchorX: Float, anchorY: Float) {
        for (i in cloakNodes.indices) {
            cloakNodes[i] = Vec2(anchorX - i * 8f, anchorY + i * 4f)
        }
        cloakInitialized = true
    }

    fun triggerSquash(sx: Float, sy: Float) {
        scaleX = sx
        scaleY = sy
    }

    fun update(
        dt: Float,
        centerX: Float,
        feetY: Float,
        velX: Float,
        velY: Float,
        facing: Facing,
        state: WardenState,
        onFootstep: () -> Unit,
    ) {
        time += dt

        // Recover squash & stretch smoothly with slightly livelier spring feel
        val recover = 1f - exp(-15f * dt)
        scaleX += (1f - scaleX) * recover
        scaleY += (1f - scaleY) * recover

        // Smooth impulse squash/stretch on key state transitions
        if (state != prevState) {
            when (state) {
                WardenState.JUMP -> triggerSquash(0.84f, 1.20f)
                WardenState.DOUBLE_JUMP -> {
                    triggerSquash(0.88f, 1.16f)
                    actionSpinDeg = -340f
                }
                WardenState.LAND -> triggerSquash(1.20f, 0.80f)
                WardenState.DASH -> triggerSquash(1.24f, 0.84f)
                WardenState.DODGE -> {
                    triggerSquash(1.16f, 0.82f)
                    actionSpinDeg = -280f
                }
                WardenState.HIT -> triggerSquash(0.86f, 1.14f)
                else -> {}
            }
            prevState = state
        }

        // Smoothly unwind double-jump / dodge acrobatic spin
        val spinLerp = 1f - exp(-13f * dt)
        actionSpinDeg += (0f - actionSpinDeg) * spinLerp
        if (abs(actionSpinDeg) < 0.8f) actionSpinDeg = 0f

        // Advance walk/run cycle smoothly and emit footsteps at stride peaks
        if (state == WardenState.WALK || state == WardenState.RUN) {
            val speedRatio = (abs(velX) / 310f).coerceIn(0.38f, 1.38f)
            walkCycle += dt * (8.2f + speedRatio * 5.8f)
            val currentStep = (walkCycle / Math.PI.toFloat()).toInt()
            if (currentStep != lastFootstepStep) {
                lastFootstepStep = currentStep
                onFootstep()
            }
        } else {
            lastFootstepStep = -1
        }

        // Smooth interpolated torso lean & vertical bob (eliminates stiff snaps!)
        val targetLean = when (state) {
            WardenState.RUN -> 15f + (abs(velX) / 420f).coerceAtMost(1f) * 5f
            WardenState.WALK -> 6.5f + sin(walkCycle * 2f) * 1.6f
            WardenState.DASH -> 28f
            WardenState.DODGE -> -18f
            WardenState.ATTACK -> 13f
            WardenState.AIR_ATTACK -> 17f
            WardenState.HEAVY_ATTACK -> 20f
            WardenState.DOWN_ATTACK -> 5f
            WardenState.HIT -> -16f
            WardenState.DEATH -> 84f
            WardenState.PARRY -> -7f
            WardenState.JUMP, WardenState.DOUBLE_JUMP -> (velY / 650f).coerceIn(-0.4f, 0.4f) * 18f - 4f
            WardenState.FALL -> (velY / 700f).coerceIn(0.1f, 0.7f) * 16f
            WardenState.HEAL -> -3f
            else -> sin(time * 2.2f) * 1.2f
        }
        val leanRate = if (state == WardenState.DASH || state == WardenState.ATTACK || state == WardenState.HIT) 22f else 13f
        currentLeanDeg += (targetLean - currentLeanDeg) * (1f - exp(-leanRate * dt))

        val targetBob = when (state) {
            WardenState.IDLE -> sin(time * 2.8f) * 2.0f
            WardenState.WALK -> -abs(sin(walkCycle)) * 3.8f
            WardenState.RUN -> -abs(sin(walkCycle)) * 6.2f
            WardenState.LAND -> 6.5f
            WardenState.HEAL -> 8.5f + sin(time * 4.5f) * 1.4f
            WardenState.DEATH -> 24.0f
            else -> 0f
        }
        val bobRate = if (state == WardenState.WALK || state == WardenState.RUN) 24f else 14f
        currentBobY += (targetBob - currentBobY) * (1f - exp(-bobRate * dt))

        // Flowing cloak ribbon secondary physics (wind + inertia + jump/fall drag)
        val shoulderX = centerX - facing.sign * 5f
        val shoulderY = feetY - 46f + currentBobY * 0.65f
        if (!cloakInitialized) {
            initCloak(shoulderX, shoulderY)
        }

        cloakNodes[0] = Vec2(shoulderX, shoulderY)
        val speedFactor = (abs(velX) / 360f).coerceIn(0f, 1.3f)
        val windBias = -facing.sign * (22f + abs(velX) * 0.095f) + sin(time * 3.1f) * (12f + speedFactor * 6f)
        val gravityDrag = when (state) {
            WardenState.DASH, WardenState.DODGE -> 2f
            WardenState.FALL -> -22f
            WardenState.JUMP, WardenState.DOUBLE_JUMP -> 34f
            else -> 24f
        }
        for (i in 1 until cloakNodes.size) {
            val prev = cloakNodes[i - 1]
            val cur = cloakNodes[i]
            val wave = sin(time * (5.6f + speedFactor * 3.5f) - i * 0.85f) * (3.2f + i * 0.7f)
            val targetX = prev.x + windBias * (0.40f + i * 0.02f)
            val targetY = prev.y + gravityDrag * 0.30f - velY * 0.015f + wave
            val lerp = (1f - exp(-(19f - i * 1.35f) * dt)).coerceIn(0.08f, 0.95f)
            var nx = cur.x + (targetX - cur.x) * lerp
            var ny = cur.y + (targetY - cur.y) * lerp
            val dx = nx - prev.x
            val dy = ny - prev.y
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            val maxSeg = 9.0f
            if (dist > maxSeg && dist > 0.001f) {
                nx = prev.x + (dx / dist) * maxSeg
                ny = prev.y + (dy / dist) * maxSeg
            }
            cloakNodes[i] = Vec2(nx, ny)
        }

        // Dash, dodge & double-jump afterimages
        if (state == WardenState.DASH || state == WardenState.DODGE || state == WardenState.DOUBLE_JUMP) {
            afterImageTimer -= dt
            if (afterImageTimer <= 0f) {
                afterImages.add(AfterImage(centerX, feetY, facing, alpha = if (state == WardenState.DASH || state == WardenState.DODGE) 0.56f else 0.34f, state = state))
                afterImageTimer = if (state == WardenState.DASH || state == WardenState.DODGE) 0.026f else 0.050f
            }
        }
        for (i in afterImages.indices.reversed()) {
            val nextAlpha = afterImages[i].alpha - dt * 2.9f
            if (nextAlpha <= 0.01f) {
                afterImages.removeAt(i)
            } else {
                afterImages[i] = afterImages[i].copy(alpha = nextAlpha)
            }
        }
    }
}
