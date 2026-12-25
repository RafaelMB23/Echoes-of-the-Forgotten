package com.example.game.core

import kotlin.math.sqrt

data class Vec2(val x: Float = 0f, val y: Float = 0f) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)

    fun length(): Float = sqrt(x * x + y * y)
}

data class RectF2D(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun intersects(other: RectF2D): Boolean {
        return left < other.right && right > other.left && top < other.bottom && bottom > other.top
    }

    fun expand(pad: Float): RectF2D = RectF2D(left - pad, top - pad, right + pad, bottom + pad)
}

enum class Facing(val sign: Float) {
    RIGHT(1f),
    LEFT(-1f);

    companion object {
        fun fromAxis(axis: Float, fallback: Facing): Facing = when {
            axis > 0.08f -> RIGHT
            axis < -0.08f -> LEFT
            else -> fallback
        }
    }
}

enum class SurfaceMaterial {
    CRYPT_STONE,
    MOSSY_ROCK,
    ANCIENT_ROOT,
    RUIN_BRIDGE,
}

enum class GraphicsQuality(val maxParticles: Int, val drawGodRays: Boolean, val drawForegroundFoliage: Boolean) {
    LOW(maxParticles = 28, drawGodRays = false, drawForegroundFoliage = false),
    MEDIUM(maxParticles = 62, drawGodRays = true, drawForegroundFoliage = true),
    HIGH(maxParticles = 110, drawGodRays = true, drawForegroundFoliage = true),
}

enum class ZoneId {
    CRYPT,
    CRYPT_UNDERGROUND,
    GLADE,
    HIGH_CANOPY,
    RUINS,
    UNDERCRYPT,
    BOSS_SANCTUM,
    SUNKEN_BELFRY,
    BELFRY_ARENA,
}
