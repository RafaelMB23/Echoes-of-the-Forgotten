package com.example.game.world

import com.example.game.core.Facing
import com.example.game.core.GameConfig
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Smooth 2.5D camera controller with directional look-ahead, vertical dead-zone,
 * world-bounds clamping, and subtle trauma-based shake.
 */
class CameraController(
    private val worldWidth: Float,
    private val worldHeight: Float,
) {
    var x: Float = GameConfig.SPAWN_X
        private set
    var y: Float = GameConfig.SPAWN_Y + GameConfig.CAMERA_TARGET_OFFSET_Y
        private set

    var shakeOffsetX: Float = 0f
        private set
    var shakeOffsetY: Float = 0f
        private set

    private var lookAheadX: Float = GameConfig.CAMERA_LOOK_AHEAD_X * 0.5f
    private var trauma: Float = 0f
    private var shakeTime: Float = 0f

    fun snapTo(targetX: Float, targetY: Float, viewWidth: Float, viewHeight: Float) {
        x = clampX(targetX, viewWidth)
        y = clampY(targetY + GameConfig.CAMERA_TARGET_OFFSET_Y, viewHeight)
        lookAheadX = 0f
        trauma = 0f
        shakeOffsetX = 0f
        shakeOffsetY = 0f
    }

    var shakeEnabled: Boolean = true

    fun addTrauma(amount: Float) {
        if (!shakeEnabled) return
        trauma = (trauma + amount).coerceIn(0f, 1f)
    }

    fun update(
        dt: Float,
        targetX: Float,
        targetY: Float,
        facing: Facing,
        velX: Float,
        viewWidth: Float,
        viewHeight: Float,
    ) {
        // Directional look-ahead reacts to velocity first, then facing
        val desiredLookAhead = when {
            abs(velX) > 45f -> if (velX > 0f) GameConfig.CAMERA_LOOK_AHEAD_X else -GameConfig.CAMERA_LOOK_AHEAD_X
            else -> facing.sign * GameConfig.CAMERA_LOOK_AHEAD_X * 0.65f
        }
        val laFactor = 1f - exp(-GameConfig.CAMERA_LOOK_AHEAD_SPEED * dt)
        lookAheadX += (desiredLookAhead - lookAheadX) * laFactor

        val desiredX = targetX + lookAheadX
        val smoothX = 1f - exp(-GameConfig.CAMERA_SMOOTH_X * dt)
        x += (desiredX - x) * smoothX

        // Vertical dead-zone keeps camera steady on micro hops & flat running
        val desiredY = targetY + GameConfig.CAMERA_TARGET_OFFSET_Y
        val deltaY = desiredY - y
        if (abs(deltaY) > GameConfig.CAMERA_VERTICAL_DEADZONE) {
            val correctedTargetY = if (deltaY > 0f) {
                desiredY - GameConfig.CAMERA_VERTICAL_DEADZONE
            } else {
                desiredY + GameConfig.CAMERA_VERTICAL_DEADZONE
            }
            val smoothY = 1f - exp(-GameConfig.CAMERA_SMOOTH_Y * dt)
            y += (correctedTargetY - y) * smoothY
        }

        x = clampX(x, viewWidth)
        y = clampY(y, viewHeight)

        // Subtle decaying shake
        if (shakeEnabled && trauma > 0.001f) {
            shakeTime += dt * 42f
            val magnitude = trauma * trauma * 10f
            shakeOffsetX = sin(shakeTime * 1.7f) * magnitude
            shakeOffsetY = sin(shakeTime * 2.3f + 1.1f) * magnitude * 0.7f
            trauma = (trauma - dt * 2.8f).coerceAtLeast(0f)
        } else {
            trauma = 0f
            shakeOffsetX = 0f
            shakeOffsetY = 0f
        }
    }

    private fun clampX(rawX: Float, viewWidth: Float): Float {
        val halfW = viewWidth * 0.5f
        return if (worldWidth <= viewWidth) worldWidth * 0.5f else rawX.coerceIn(halfW, worldWidth - halfW)
    }

    private fun clampY(rawY: Float, viewHeight: Float): Float {
        val halfH = viewHeight * 0.5f
        return if (worldHeight <= viewHeight) worldHeight * 0.5f else rawY.coerceIn(halfH, worldHeight - halfH)
    }
}
