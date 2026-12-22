package com.example.game.rendering

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.core.GraphicsQuality
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind {
    SPORE,
    DUST,
    EMBER,
    ECHO_WISP,
    RING,
}

data class Particle(
    val kind: ParticleKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val phase: Float = 0f,
)

/**
 * Lightweight, allocation-conscious particle system capped by GraphicsQuality.
 */
class ParticleSystem(
    private val worldWidth: Float,
    private val worldHeight: Float,
) {
    private val rng = Random(42)
    private val ambient = mutableListOf<Particle>()
    private val effects = mutableListOf<Particle>()

    val activeCount: Int get() = ambient.size + effects.size

    init {
        repeat(42) {
            ambient.add(createAmbientSpore(randomX = true))
        }
    }

    private fun createAmbientSpore(randomX: Boolean): Particle {
        return Particle(
            kind = if (rng.nextFloat() < 0.72f) ParticleKind.SPORE else ParticleKind.DUST,
            x = if (randomX) rng.nextFloat() * worldWidth else rng.nextFloat() * worldWidth,
            y = 140f + rng.nextFloat() * (worldHeight - 160f),
            vx = (rng.nextFloat() - 0.5f) * 18f,
            vy = -6f - rng.nextFloat() * 14f,
            life = 4f + rng.nextFloat() * 8f,
            maxLife = 12f,
            size = 1.6f + rng.nextFloat() * 2.8f,
            phase = rng.nextFloat() * 6.28f,
        )
    }

    fun emitFootstepDust(x: Float, y: Float, running: Boolean) {
        val count = if (running) 5 else 3
        repeat(count) {
            effects.add(
                Particle(
                    kind = ParticleKind.DUST,
                    x = x + (rng.nextFloat() - 0.5f) * 14f,
                    y = y - 2f,
                    vx = (rng.nextFloat() - 0.5f) * (if (running) 68f else 36f),
                    vy = -14f - rng.nextFloat() * 28f,
                    life = 0.36f + rng.nextFloat() * 0.22f,
                    maxLife = 0.58f,
                    size = 2.6f + rng.nextFloat() * 2.6f,
                )
            )
        }
    }

    fun emitLandingBurst(x: Float, y: Float, heavy: Boolean) {
        val count = if (heavy) 14 else 7
        repeat(count) {
            val side = if (it % 2 == 0) 1f else -1f
            effects.add(
                Particle(
                    kind = ParticleKind.DUST,
                    x = x + side * rng.nextFloat() * 12f,
                    y = y - 2f,
                    vx = side * (35f + rng.nextFloat() * (if (heavy) 115f else 55f)),
                    vy = -18f - rng.nextFloat() * (if (heavy) 65f else 32f),
                    life = 0.42f + rng.nextFloat() * 0.28f,
                    maxLife = 0.70f,
                    size = (if (heavy) 3.8f else 2.6f) + rng.nextFloat() * 2.4f,
                )
            )
        }
    }

    fun emitJumpBurst(x: Float, y: Float, isDoubleJump: Boolean) {
        if (isDoubleJump) {
            effects.add(
                Particle(
                    kind = ParticleKind.RING,
                    x = x,
                    y = y,
                    vx = 0f,
                    vy = 10f,
                    life = 0.38f,
                    maxLife = 0.38f,
                    size = 18f,
                )
            )
        }
        val count = if (isDoubleJump) 10 else 6
        repeat(count) {
            effects.add(
                Particle(
                    kind = if (isDoubleJump) ParticleKind.ECHO_WISP else ParticleKind.DUST,
                    x = x + (rng.nextFloat() - 0.5f) * 20f,
                    y = y - 2f,
                    vx = (rng.nextFloat() - 0.5f) * 82f,
                    vy = 10f + rng.nextFloat() * 44f,
                    life = 0.34f + rng.nextFloat() * 0.22f,
                    maxLife = 0.56f,
                    size = 2.4f + rng.nextFloat() * 2.4f,
                )
            )
        }
    }

    fun emitDashTrail(x: Float, y: Float, dir: Float) {
        repeat(12) {
            effects.add(
                Particle(
                    kind = ParticleKind.ECHO_WISP,
                    x = x + (rng.nextFloat() - 0.5f) * 16f,
                    y = y + (rng.nextFloat() - 0.5f) * 34f,
                    vx = -dir * (55f + rng.nextFloat() * 140f),
                    vy = (rng.nextFloat() - 0.5f) * 44f,
                    life = 0.28f + rng.nextFloat() * 0.26f,
                    maxLife = 0.54f,
                    size = 2.4f + rng.nextFloat() * 2.8f,
                )
            )
        }
    }

    fun emitEchoBurst(x: Float, y: Float) {
        repeat(18) { i ->
            val angle = (i / 18f) * 6.283f
            val speed = 85f + rng.nextFloat() * 90f
            effects.add(
                Particle(
                    kind = ParticleKind.ECHO_WISP,
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    life = 0.52f + rng.nextFloat() * 0.30f,
                    maxLife = 0.82f,
                    size = 3.0f + rng.nextFloat() * 2.5f,
                )
            )
        }
    }

    fun emitEmber(x: Float, y: Float) {
        if (effects.size > 75) return
        effects.add(
            Particle(
                kind = ParticleKind.EMBER,
                x = x + (rng.nextFloat() - 0.5f) * 16f,
                y = y,
                vx = (rng.nextFloat() - 0.5f) * 20f,
                vy = -26f - rng.nextFloat() * 34f,
                life = 0.9f + rng.nextFloat() * 0.7f,
                maxLife = 1.6f,
                size = 1.8f + rng.nextFloat() * 1.8f,
            )
        )
    }

    fun emitImpactSparks(x: Float, y: Float, heavy: Boolean) {
        val count = if (heavy) 16 else 9
        repeat(count) {
            val angle = rng.nextFloat() * 6.283f
            val speed = (if (heavy) 140f else 90f) + rng.nextFloat() * (if (heavy) 190f else 120f)
            effects.add(
                Particle(
                    kind = if (heavy && it % 2 == 0) ParticleKind.EMBER else ParticleKind.ECHO_WISP,
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    life = 0.24f + rng.nextFloat() * 0.18f,
                    maxLife = 0.42f,
                    size = (if (heavy) 3.4f else 2.4f) + rng.nextFloat() * 1.8f,
                )
            )
        }
    }

    fun emitRootboundHitBurst(x: Float, y: Float, heavy: Boolean) {
        val count = if (heavy) 20 else 12
        repeat(count) { i ->
            val angle = rng.nextFloat() * 6.283f
            val speed = (if (heavy) 115f else 75f) + rng.nextFloat() * (if (heavy) 175f else 110f)
            val kind = when (i % 3) {
                0 -> ParticleKind.ECHO_WISP
                1 -> ParticleKind.DUST
                else -> ParticleKind.EMBER
            }
            effects.add(
                Particle(
                    kind = kind,
                    x = x + (rng.nextFloat() - 0.5f) * 32f,
                    y = y + (rng.nextFloat() - 0.5f) * 44f,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 35f,
                    life = 0.34f + rng.nextFloat() * 0.28f,
                    maxLife = 0.62f,
                    size = (if (heavy) 4.2f else 2.8f) + rng.nextFloat() * 2.2f,
                )
            )
        }
    }

    fun emitParryBurst(x: Float, y: Float) {
        effects.add(
            Particle(
                kind = ParticleKind.RING,
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                life = 0.42f,
                maxLife = 0.42f,
                size = 24f,
            )
        )
        emitImpactSparks(x, y, heavy = true)
    }

    fun emitHealBurst(x: Float, y: Float) {
        repeat(16) {
            effects.add(
                Particle(
                    kind = ParticleKind.ECHO_WISP,
                    x = x + (rng.nextFloat() - 0.5f) * 34f,
                    y = y + (rng.nextFloat() - 0.5f) * 28f,
                    vx = (rng.nextFloat() - 0.5f) * 32f,
                    vy = -48f - rng.nextFloat() * 65f,
                    life = 0.55f + rng.nextFloat() * 0.35f,
                    maxLife = 0.90f,
                    size = 2.6f + rng.nextFloat() * 2.2f,
                )
            )
        }
    }

    fun update(dt: Float, quality: GraphicsQuality) {
        val targetAmbient = (quality.maxParticles * 0.55f).toInt().coerceAtLeast(10)
        while (ambient.size < targetAmbient) {
            ambient.add(createAmbientSpore(randomX = true))
        }
        while (ambient.size > targetAmbient) {
            ambient.removeAt(ambient.lastIndex)
        }

        for (i in ambient.indices) {
            val p = ambient[i]
            p.x += (p.vx + sin(p.life * 1.4f + p.phase) * 12f) * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f || p.y < 80f) {
                ambient[i] = createAmbientSpore(randomX = true)
            }
        }

        val maxEffects = (quality.maxParticles - ambient.size).coerceAtLeast(12)
        while (effects.size > maxEffects) {
            effects.removeAt(0)
        }

        for (i in effects.indices.reversed()) {
            val p = effects[i]
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.kind == ParticleKind.DUST) {
                p.vx *= 0.94f
                p.vy -= 12f * dt
            }
            p.life -= dt
            if (p.life <= 0f) {
                effects.removeAt(i)
            }
        }
    }

    fun draw(scope: DrawScope, camLeft: Float, camRight: Float, sporeTint: Color = EchoCyan) {
        for (p in ambient) {
            if (p.x < camLeft - 40f || p.x > camRight + 40f) continue
            val lifeRatio = (p.life / p.maxLife).coerceIn(0f, 1f)
            val twinkle = 0.55f + 0.45f * sin(p.life * 3.5f + p.phase)
            val alpha = (lifeRatio * 1.8f).coerceAtMost(1f) * twinkle * 0.65f
            if (p.kind == ParticleKind.SPORE) {
                scope.drawCircle(
                    color = sporeTint.copy(alpha = alpha * 0.35f),
                    radius = p.size * 2.5f,
                    center = Offset(p.x, p.y),
                )
                scope.drawCircle(
                    color = sporeTint.copy(alpha = alpha),
                    radius = p.size,
                    center = Offset(p.x, p.y),
                )
            } else {
                scope.drawCircle(
                    color = CrackedBone.copy(alpha = alpha * 0.45f),
                    radius = p.size * 0.85f,
                    center = Offset(p.x, p.y),
                )
            }
        }

        for (p in effects) {
            if (p.x < camLeft - 60f || p.x > camRight + 60f) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            when (p.kind) {
                ParticleKind.DUST -> {
                    scope.drawCircle(
                        color = CrackedBone.copy(alpha = t * 0.42f),
                        radius = p.size * (1.2f - t * 0.4f),
                        center = Offset(p.x, p.y),
                    )
                }
                ParticleKind.ECHO_WISP -> {
                    scope.drawCircle(
                        color = EchoCyan.copy(alpha = t * 0.4f),
                        radius = p.size * 2.2f,
                        center = Offset(p.x, p.y),
                    )
                    scope.drawCircle(
                        color = Color.White.copy(alpha = t * 0.85f),
                        radius = p.size * 0.7f,
                        center = Offset(p.x, p.y),
                    )
                }
                ParticleKind.EMBER -> {
                    scope.drawCircle(
                        color = EmberGold.copy(alpha = t * 0.88f),
                        radius = p.size * t.coerceAtLeast(0.4f),
                        center = Offset(p.x, p.y),
                    )
                }
                ParticleKind.RING -> {
                    val progress = 1f - t
                    val rx = p.size + progress * 34f
                    scope.drawOval(
                        color = EchoCyan.copy(alpha = t * 0.85f),
                        topLeft = Offset(p.x - rx, p.y - 7f - progress * 4f),
                        size = androidx.compose.ui.geometry.Size(rx * 2f, 14f + progress * 8f),
                        style = Stroke(width = 2.6f * t + 0.6f),
                    )
                }
                ParticleKind.SPORE -> Unit
            }
        }
    }
}
