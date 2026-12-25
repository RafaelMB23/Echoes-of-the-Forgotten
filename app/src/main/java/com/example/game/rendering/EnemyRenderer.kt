package com.example.game.rendering

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import com.example.game.enemies.EnemyEntity
import com.example.game.enemies.EnemyKind
import com.example.game.enemies.EnemyProjectile
import com.example.game.enemies.EnemyState
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AncientBronze
import com.example.ui.theme.BelfryViolet
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MoonIvory
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact reference-matched dark fantasy enemy renderer (Sheet 2):
 * - HOLLOW_CRAWLER -> "Aranha das Ruínas" (obsidian 8-legged spider with crimson-red glowing orb nodes)
 * - ASH_SENTINEL   -> "Soldado Esquecido" (horned-mask knight in tattered cloak with blade & buckler)
 * - WISP_REAVER    -> "Espírito Corrompido" (floating cyan soul-flame wraith with wispy smoke tail)
 * - BELL_ACOLYTE   -> Spectral violet-blue belfry wraith swinging a bronze hand-bell
 */
object EnemyRenderer {

    private val SpiderBody = Color(0xFF141820)
    private val SpiderRim = Color(0xFF3E4B5C)
    private val SpiderOrb = Color(0xFFE5484D)
    private val SpiderOrbBright = Color(0xFFFF8A8A)
    private val SoldierCloak = Color(0xFF18202B)
    private val SoldierArmor = Color(0xFF2B384A)
    private val SoldierRim = Color(0xFF566B85)

    fun drawEnemy(scope: DrawScope, enemy: EnemyEntity, sprites: GameSpriteAtlas? = null) {
        if (enemy.isDeadAndGone) return
        val alpha = enemy.deathFadeAlpha.coerceIn(0f, 1f)
        val hurtFlash = enemy.health.flashTimer > 0f
        val facingSign = enemy.facing.sign

        scope.translate(left = enemy.x, top = enemy.y) {
            if (!enemy.kind.isFlying) {
                drawOval(
                    color = AbyssBlack.copy(alpha = 0.56f * alpha),
                    topLeft = Offset(-enemy.kind.width * 0.6f, -5f),
                    size = Size(enemy.kind.width * 1.2f, 9f),
                )
            }

            if (sprites != null && enemy.kind != EnemyKind.BELL_ACOLYTE) {
                drawEnemyFromSprite(enemy, sprites, facingSign, alpha, hurtFlash)
            } else {
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero) {
                    when (enemy.kind) {
                        EnemyKind.HOLLOW_CRAWLER -> drawRuinSpider(enemy, alpha, hurtFlash)
                        EnemyKind.ASH_SENTINEL -> drawForgottenSoldier(enemy, alpha, hurtFlash)
                        EnemyKind.WISP_REAVER -> drawCorruptedSpirit(enemy, alpha, hurtFlash)
                        EnemyKind.BELL_ACOLYTE -> drawBellAcolyte(enemy, alpha, hurtFlash)
                    }
                }
            }

            // Telegraph warning glint right before attack launches
            if (enemy.state == EnemyState.PREPARE_ATTACK) {
                val p = enemy.telegraphProgress
                val glintCenter = Offset(facingSign * 14f, -enemy.kind.height - 10f)
                val r = 6f + p * 16f
                drawCircle(
                    color = EmberGold.copy(alpha = 0.62f * (1f - p * 0.35f)),
                    radius = r,
                    center = glintCenter,
                    style = Stroke(width = 2.2f),
                )
                drawLine(Color.White.copy(alpha = 0.92f), Offset(glintCenter.x - 11f, glintCenter.y), Offset(glintCenter.x + 11f, glintCenter.y), 2.2f)
                drawLine(Color.White.copy(alpha = 0.92f), Offset(glintCenter.x, glintCenter.y - 11f), Offset(glintCenter.x, glintCenter.y + 11f), 2.2f)
            }

            // Parry stagger halo
            if (enemy.state == EnemyState.STAGGERED) {
                val wobble = sin(enemy.animTime * 14f) * 4f
                drawOval(
                    color = EchoCyan.copy(alpha = 0.88f),
                    topLeft = Offset(-20f, -enemy.kind.height - 14f + wobble * 0.3f),
                    size = Size(40f, 10f),
                    style = Stroke(width = 2.4f),
                )
            }

            // Compact diegetic HP bar (shown when damaged & alive)
            if (enemy.health.isAlive && enemy.health.fraction < 0.999f) {
                val barW = enemy.kind.width.coerceAtLeast(44f)
                val barY = -enemy.kind.height - 20f
                drawRoundRect(
                    color = AbyssBlack.copy(alpha = 0.88f),
                    topLeft = Offset(-barW * 0.5f, barY),
                    size = Size(barW, 6f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                drawRoundRect(
                    color = CrimsonVital,
                    topLeft = Offset(-barW * 0.5f + 1f, barY + 1f),
                    size = Size((barW - 2f) * enemy.health.fraction, 4f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
        }
    }

    fun drawProjectile(scope: DrawScope, proj: EnemyProjectile, time: Float) {
        val color = if (proj.fromPlayer) EchoCyan else Color(0xFFB6F0FF)
        val glow = if (proj.fromPlayer) EmberGold else EchoCyanGlow
        val pulse = 0.88f + 0.12f * sin(time * 18f)
        scope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.58f * pulse), Color.Transparent),
                center = Offset(proj.x, proj.y),
                radius = proj.radius * 3.0f,
            ),
            radius = proj.radius * 3.0f,
            center = Offset(proj.x, proj.y),
        )
        scope.drawCircle(color = color, radius = proj.radius, center = Offset(proj.x, proj.y))
        scope.drawCircle(color = Color.White, radius = proj.radius * 0.48f, center = Offset(proj.x, proj.y))
    }

    /**
     * Sheet 2: "Aranha das Ruínas" — obsidian 8-legged jointed spider with glowing crimson orb abdomen.
     */
    private fun DrawScope.drawRuinSpider(enemy: EnemyEntity, alpha: Float, hurtFlash: Boolean) {
        val speedRatio = (abs(enemy.velX) / 140f).coerceIn(0f, 1.3f)
        val moving = speedRatio > 0.08f
        val crouch = when (enemy.state) {
            EnemyState.PREPARE_ATTACK -> 7.5f + enemy.telegraphProgress * 3f
            EnemyState.ATTACK -> -5f
            else -> if (moving) abs(sin(enemy.animTime * 13f)) * -2.8f else sin(enemy.animTime * 3.0f) * 1.4f
        }
        val pitchDeg = when (enemy.state) {
            EnemyState.PREPARE_ATTACK -> -10f
            EnemyState.ATTACK -> 14f
            EnemyState.STAGGERED -> -12f
            else -> if (moving) sin(enemy.animTime * 13f) * 4f else 0f
        }
        val phase = enemy.animTime * if (moving) 14f else 3f
        val bodyTint = (if (hurtFlash) MoonIvory else SpiderBody).copy(alpha = alpha)

        // 4 pairs of articulated chitin legs with real alternating lift off the ground
        val backAnchors = listOf(-14f, -6f, 4f, 12f)
        backAnchors.forEachIndexed { idx, ax ->
            val legPhase = phase + (if (idx % 2 == 0) 0f else Math.PI.toFloat()) + idx * 0.5f
            val swing = sin(legPhase) * (if (moving) 7.5f else 1.4f)
            val lift = (-cos(legPhase)).coerceAtLeast(0f) * (if (moving) 8.5f else 0f)
            val kneeX = ax + (if (idx < 2) -15f else 15f) + swing * 0.45f
            val kneeY = -31f + crouch - lift * 0.45f + (if (idx == 0 || idx == 3) -4f else 2f)
            val footX = ax + (if (idx < 2) -25f else 25f) + swing
            val footY = (-1f - lift).coerceAtMost(-1f)
            drawLine(AbyssBlack.copy(alpha = 0.9f * alpha), Offset(ax, -16f + crouch), Offset(kneeX, kneeY), 3.6f, StrokeCap.Round)
            drawLine(SpiderRim.copy(alpha = 0.68f * alpha), Offset(ax, -16f + crouch), Offset(kneeX, kneeY), 1.3f, StrokeCap.Round)
            drawLine(AbyssBlack.copy(alpha = alpha), Offset(kneeX, kneeY), Offset(footX, footY), 3.0f, StrokeCap.Round)
            drawLine(SpiderRim.copy(alpha = 0.58f * alpha), Offset(kneeX, kneeY), Offset(footX, footY), 1.1f, StrokeCap.Round)
        }

        rotate(degrees = pitchDeg, pivot = Offset(0f, -20f + crouch)) {
            // Bulbous rear abdomen
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (hurtFlash) MoonIvory else Color(0xFF283242)).copy(alpha = alpha),
                        bodyTint,
                    ),
                    center = Offset(-12f, -24f + crouch),
                    radius = 22f,
                ),
                topLeft = Offset(-28f, -38f + crouch),
                size = Size(34f, 26f),
            )
            drawOval(
                color = SpiderRim.copy(alpha = 0.72f * alpha),
                topLeft = Offset(-28f, -38f + crouch),
                size = Size(34f, 26f),
                style = Stroke(width = 1.6f),
            )

            // Glowing crimson orb nodes on the spider's abdomen
            val orbPulse = 0.85f + 0.15f * sin(enemy.animTime * 5.2f)
            val orbs = listOf(
                Triple(-19f, -27f + crouch, 3.6f),
                Triple(-10f, -31f + crouch, 4.0f),
                Triple(-2f, -25f + crouch, 3.2f),
                Triple(-12f, -20f + crouch, 2.8f),
            )
            for ((ox, oy, r) in orbs) {
                drawCircle(SpiderOrb.copy(alpha = 0.35f * orbPulse * alpha), radius = r * 2.1f, center = Offset(ox, oy))
                drawCircle(SpiderOrb.copy(alpha = alpha), radius = r, center = Offset(ox, oy))
                drawCircle(SpiderOrbBright.copy(alpha = 0.92f * alpha), radius = r * 0.42f, center = Offset(ox - 0.8f, oy - 0.8f))
            }

            // Cephalothorax head & snapping curved fangs
            drawOval(color = bodyTint, topLeft = Offset(3f, -26f + crouch), size = Size(20f, 16f))
            drawOval(color = SpiderRim.copy(alpha = 0.8f * alpha), topLeft = Offset(3f, -26f + crouch), size = Size(20f, 16f), style = Stroke(width = 1.4f))
            val snap = if (enemy.state == EnemyState.ATTACK) 5f else sin(enemy.animTime * 6f) * 1.4f
            drawLine(CrackedBone.copy(alpha = alpha), Offset(20f, -15f + crouch), Offset(26f + snap * 0.4f, -9f + crouch - snap * 0.3f), 2.5f, StrokeCap.Round)
            drawLine(CrackedBone.copy(alpha = alpha), Offset(18f, -14f + crouch), Offset(23f + snap * 0.4f, -7f + crouch + snap * 0.2f), 2.1f, StrokeCap.Round)
            val eyeCol = if (enemy.state == EnemyState.PREPARE_ATTACK) Color(0xFFFFE08A) else SpiderOrbBright
            drawCircle(eyeCol.copy(alpha = alpha), radius = 2.6f, center = Offset(17f, -20f + crouch))
            drawCircle(eyeCol.copy(alpha = alpha), radius = 1.8f, center = Offset(12f, -22f + crouch))
        }
    }

    /**
     * Sheet 2: "Soldado Esquecido" — horned-mask knight in tattered cloak with sword & buckler.
     */
    private fun DrawScope.drawForgottenSoldier(enemy: EnemyEntity, alpha: Float, hurtFlash: Boolean) {
        val moving = abs(enemy.velX) > 10f
        val stridePhase = enemy.animTime * 7.8f
        val walk = if (moving) sin(stridePhase) * 11f else 0f
        val backLift = if (moving) (-cos(stridePhase + Math.PI.toFloat())).coerceAtLeast(0f) * 6f else 0f
        val frontLift = if (moving) (-cos(stridePhase)).coerceAtLeast(0f) * 6f else 0f
        val bobY = when {
            moving -> -abs(sin(stridePhase)) * 3.8f
            enemy.state == EnemyState.STAGGERED -> sin(enemy.animTime * 18f) * 2f
            else -> sin(enemy.animTime * 2.6f) * 1.4f
        }
        val leanDeg = when (enemy.state) {
            EnemyState.PREPARE_ATTACK -> -11f * enemy.telegraphProgress
            EnemyState.ATTACK -> 16f
            EnemyState.STAGGERED -> -14f
            EnemyState.CHASE -> 9f
            EnemyState.PATROL -> 4f
            else -> 0f
        }
        val cloakCol = (if (hurtFlash) MoonIvory else SoldierCloak).copy(alpha = alpha)
        val armorCol = (if (hurtFlash) MoonIvory else SoldierArmor).copy(alpha = alpha)
        val trimCol = (if (hurtFlash) MoonIvory else SoldierRim).copy(alpha = alpha)
        val capeWave = sin(enemy.animTime * (if (moving) 8f else 3f)) * (if (moving) 7f else 3f)

        rotate(degrees = leanDeg, pivot = Offset(0f, -22f)) {
            translate(left = 0f, top = bobY) {
                // Articulated greaves with knee lift
                drawLine(cloakCol, Offset(-5f, -28f), Offset(-7f - walk * 0.55f, -14f - backLift * 0.4f), strokeWidth = 8.4f, cap = StrokeCap.Round)
                drawLine(cloakCol, Offset(-7f - walk * 0.55f, -14f - backLift * 0.4f), Offset(-8f - walk, -2f - backLift), strokeWidth = 8.0f, cap = StrokeCap.Round)
                drawLine(armorCol, Offset(5f, -28f), Offset(7f + walk * 0.55f, -14f - frontLift * 0.4f), strokeWidth = 8.8f, cap = StrokeCap.Round)
                drawLine(armorCol, Offset(7f + walk * 0.55f, -14f - frontLift * 0.4f), Offset(8f + walk, -2f - frontLift), strokeWidth = 8.2f, cap = StrokeCap.Round)

                // Tattered soldier cape billowing dynamically behind
                val cape = Path().apply {
                    moveTo(-12f, -66f)
                    quadraticTo(-26f, -38f, -34f + capeWave, -12f)
                    lineTo(-18f + capeWave * 0.5f, -19f)
                    lineTo(-8f + capeWave * 0.7f, -9f)
                    lineTo(4f, -20f)
                    lineTo(12f, -66f)
                    close()
                }
                drawPath(cape, color = cloakCol)
                drawPath(cape, color = trimCol.copy(alpha = 0.55f), style = Stroke(width = 1.4f, join = StrokeJoin.Round))

        // Armored torso & steel shoulder pauldron
        drawRoundRect(color = armorCol, topLeft = Offset(-15f, -66f), size = Size(30f, 40f), cornerRadius = CornerRadius(6f, 6f))
        drawRoundRect(color = trimCol, topLeft = Offset(-15f, -66f), size = Size(30f, 40f), cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.7f))
        // Belt & bronze buckle
        drawLine(Color(0xFF3A2C22).copy(alpha = alpha), Offset(-14f, -34f), Offset(14f, -34f), 3.4f)
        drawRect(EmberGold.copy(alpha = alpha), Offset(-2f, -37f), Size(6f, 6f), style = Stroke(width = 1.4f))
        // Curved shoulder pauldron
        drawOval(color = armorCol, topLeft = Offset(-19f, -70f), size = Size(22f, 12f))
        drawOval(color = trimCol, topLeft = Offset(-19f, -70f), size = Size(22f, 12f), style = Stroke(width = 1.4f))

        // Horned cracked ivory knight mask (matching Sheet 2 Soldado Esquecido!)
        val hornBack = Path().apply {
            moveTo(-5f, -84f)
            quadraticTo(-14f, -98f, -10f, -108f)
            quadraticTo(-2f, -98f, 1f, -86f)
            close()
        }
        val hornFront = Path().apply {
            moveTo(2f, -86f)
            quadraticTo(10f, -100f, 14f, -108f)
            quadraticTo(12f, -95f, 10f, -82f)
            close()
        }
        drawPath(hornBack, color = CrackedBone.copy(alpha = 0.88f * alpha))
        drawPath(hornFront, color = MoonIvory.copy(alpha = alpha))

        val helm = Path().apply {
            moveTo(-10f, -66f)
            lineTo(-11f, -84f)
            lineTo(0f, -91f)
            lineTo(12f, -84f)
            lineTo(10f, -66f)
            close()
        }
        drawPath(helm, color = (if (hurtFlash) Color.White else MoonIvory).copy(alpha = alpha))
        drawPath(helm, color = Color(0xFF4A443A).copy(alpha = alpha), style = Stroke(width = 1.3f, join = StrokeJoin.Round))
        drawLine(AbyssBlack.copy(alpha = alpha), Offset(-1f, -79f), Offset(10f, -79f), strokeWidth = 4.0f)
        drawCircle(
            color = (if (enemy.state == EnemyState.PREPARE_ATTACK) Color(0xFFFFE599) else EchoCyan).copy(alpha = alpha),
            radius = 2.8f,
            center = Offset(5.5f, -79f),
        )

        // Small round iron buckler shield on off-hand
        drawCircle(armorCol, radius = 11f, center = Offset(-14f, -44f))
        drawCircle(AncientBronze.copy(alpha = alpha), radius = 11f, center = Offset(-14f, -44f), style = Stroke(width = 2.0f))
        drawCircle(trimCol, radius = 3.2f, center = Offset(-14f, -44f))

        // Long forgotten broadsword / halberd swinging cleanly
        val weaponAngle = when (enemy.state) {
            EnemyState.PREPARE_ATTACK -> -76f - enemy.telegraphProgress * 36f
            EnemyState.ATTACK -> -112f + enemy.attackProgress * 145f
            EnemyState.STAGGERED -> 45f
            else -> -18f + sin(enemy.animTime * 2.5f) * 3f
        }
        rotate(degrees = weaponAngle, pivot = Offset(10f, -52f)) {
            drawLine(AncientBronze.copy(alpha = alpha), Offset(6f, -52f), Offset(16f, -52f), 4.2f, StrokeCap.Round)
            drawLine(trimCol, Offset(15f, -60f), Offset(15f, -44f), 2.8f, StrokeCap.Round)
            val blade = Path().apply {
                moveTo(15f, -55f)
                lineTo(64f, -53f)
                lineTo(72f, -52f)
                lineTo(64f, -50f)
                lineTo(15f, -49f)
                close()
            }
            drawPath(blade, color = Color(0xFF91A6BA).copy(alpha = alpha))
            if (enemy.state == EnemyState.ATTACK) {
                drawArc(
                    color = EchoCyan.copy(alpha = 0.78f * (1f - enemy.attackProgress * 0.65f)),
                    startAngle = -65f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(-36f, -110f),
                    size = Size(106f, 96f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round),
                )
            }
        }
            }
        }
    }

    /**
     * Sheet 2: "Espírito Corrompido" — blazing cyan-blue soul-flame wraith with wispy trailing smoke.
     */
    private fun DrawScope.drawCorruptedSpirit(enemy: EnemyEntity, alpha: Float, hurtFlash: Boolean) {
        val pulse = 0.85f + 0.15f * sin(enemy.animTime * 5.2f)
        val sway = sin(enemy.animTime * 5.6f) * 5.5f
        val floatY = sin(enemy.animTime * 3.8f) * 7.5f
        val floatX = cos(enemy.animTime * 1.9f) * 3.5f
        val bankDeg = (enemy.velX / 220f).coerceIn(-0.45f, 0.45f) * 28f
        val bodyCenter = Offset(floatX, -enemy.kind.height * 0.54f + floatY)

        translate(left = floatX, top = floatY) {
            rotate(degrees = bankDeg, pivot = Offset(0f, -enemy.kind.height * 0.5f)) {
                // Radiant cyan aura halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EchoCyan.copy(alpha = 0.42f * pulse * alpha), EchoCyanGlow.copy(alpha = 0.14f * alpha), Color.Transparent),
                        center = Offset(0f, -enemy.kind.height * 0.54f),
                        radius = 54f,
                    ),
                    radius = 54f,
                    center = Offset(0f, -enemy.kind.height * 0.54f),
                )

        // Blazing cyan soul-flame crown licking upward
        val flame = Path().apply {
            moveTo(-14f, -34f)
            quadraticTo(-20f, -58f, -6f + sway * 0.5f, -72f)
            quadraticTo(0f, -60f, 4f + sway * 0.3f, -78f)
            quadraticTo(14f, -62f, 18f, -44f)
            quadraticTo(22f, -26f, 12f + sway * 0.4f, -4f)
            lineTo(4f, -16f)
            lineTo(-2f + sway * 0.6f, -2f)
            lineTo(-10f, -18f)
            lineTo(-16f + sway * 0.4f, -8f)
            close()
        }
        drawPath(
            flame,
            brush = Brush.verticalGradient(
                colors = listOf(
                    (if (hurtFlash) Color.White else EchoCyan).copy(alpha = 0.94f * alpha),
                    (if (hurtFlash) MoonIvory else EchoCyanGlow).copy(alpha = 0.82f * alpha),
                    Color(0xFF0E2942).copy(alpha = 0.55f * alpha),
                ),
                startY = -78f,
                endY = -4f,
            ),
        )

        // Dark ghostly cowl core
        val cowl = Path().apply {
            moveTo(0f, -54f)
            cubicTo(-16f, -50f, -18f, -26f, -10f, -14f)
            lineTo(0f, -22f)
            lineTo(10f, -14f)
            cubicTo(16f, -28f, 16f, -48f, 0f, -54f)
            close()
        }
        drawPath(cowl, color = Color(0xFF0F1B2B).copy(alpha = 0.92f * alpha))

        // Bright hollow spectral eyes
        val eyeCol = if (enemy.state == EnemyState.PREPARE_ATTACK) EmberGold else Color.White
        drawOval(eyeCol.copy(alpha = alpha), Offset(-4f, -42f), Size(4.2f, 5.2f))
        drawOval(eyeCol.copy(alpha = alpha), Offset(5f, -42f), Size(4.2f, 5.2f))

        // Orbiting soul wisps
        for (i in 0..1) {
            val ox = (if (i == 0) -18f else 20f) + sin(enemy.animTime * 4f + i * 3.1f) * 5f
            val oy = -28f - i * 16f + cos(enemy.animTime * 4.5f + i * 2f) * 4f
            drawCircle(EchoCyan.copy(alpha = 0.85f * alpha), radius = 3.2f, center = Offset(ox, oy))
        }
            }
        }
    }

    private fun DrawScope.drawBellAcolyte(enemy: EnemyEntity, alpha: Float, hurtFlash: Boolean) {
        val pulse = 0.84f + 0.16f * sin(enemy.animTime * 4.8f)
        val hoverY = sin(enemy.animTime * 3.1f) * 6.5f
        val bankDeg = (enemy.velX / 200f).coerceIn(-0.4f, 0.4f) * 20f
        val silverViolet = BelfryViolet
        val bronzeDark = Color(0xFF4A3724)
        val bronzeRim = Color(0xFF9C7A49)
        val robeColor = (if (hurtFlash) MoonIvory else Color(0xFF1D1B32)).copy(alpha = 0.95f * alpha)
        val bodyCenter = Offset(0f, -32f)

        translate(left = 0f, top = hoverY) {
            rotate(degrees = bankDeg, pivot = Offset(0f, -38f)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(silverViolet.copy(alpha = 0.34f * pulse * alpha), Color.Transparent),
                        center = bodyCenter,
                        radius = 54f,
                    ),
                    radius = 54f,
                    center = bodyCenter,
                )

                val robe = Path().apply {
                    moveTo(0f, -66f)
                    lineTo(-14f, -54f)
                    cubicTo(-22f, -38f, -20f, -14f, -14f, 0f)
                    lineTo(-6f, -10f)
                    lineTo(0f, -1f)
                    lineTo(8f, -12f)
                    lineTo(15f, -3f)
                    cubicTo(20f, -18f, 20f, -42f, 12f, -56f)
                    close()
                }
                drawPath(robe, color = robeColor)
                drawPath(robe, color = silverViolet.copy(alpha = 0.56f * alpha), style = Stroke(width = 1.6f))

                val mitre = Path().apply {
                    moveTo(-9f, -54f)
                    lineTo(0f, -74f)
                    lineTo(9f, -54f)
                    close()
                }
                drawPath(mitre, color = (if (hurtFlash) MoonIvory else bronzeDark).copy(alpha = alpha))
                drawPath(mitre, color = bronzeRim.copy(alpha = alpha), style = Stroke(width = 1.5f))

                val eyeColor = if (enemy.state == EnemyState.PREPARE_ATTACK) EmberGold else silverViolet
                drawCircle(eyeColor.copy(alpha = alpha), radius = 2.8f, center = Offset(4f, -48f))

                val bellSwing = sin(enemy.animTime * 6.5f) * if (enemy.state == EnemyState.PREPARE_ATTACK) 10f else 3f
                val bellCenter = Offset(18f + bellSwing * 0.4f, -26f)
                val bell = Path().apply {
                    moveTo(bellCenter.x - 5f, bellCenter.y - 8f)
                    lineTo(bellCenter.x + 5f, bellCenter.y - 8f)
                    lineTo(bellCenter.x + 9f, bellCenter.y + 6f)
                    lineTo(bellCenter.x - 9f, bellCenter.y + 6f)
                    close()
                }
                drawPath(bell, color = bronzeRim.copy(alpha = alpha))
                drawCircle(
                    color = eyeColor.copy(alpha = 0.9f * alpha),
                    radius = 5f + (if (enemy.state == EnemyState.PREPARE_ATTACK) enemy.telegraphProgress * 5f else 0f),
                    center = Offset(bellCenter.x, bellCenter.y + 7f),
                )
            }
        }
    }

    private fun DrawScope.drawEnemyFromSprite(
        enemy: EnemyEntity,
        sprites: GameSpriteAtlas,
        facingSign: Float,
        alpha: Float,
        hurtFlash: Boolean,
    ) {
        val frame: ImageBitmap
        val targetH: Float
        val spriteFacesRight: Boolean
        var offsetX = 0f
        var bobY = 0f
        var tiltDeg = 0f
        var sqX = 1f
        var sqY = 1f

        when (enemy.kind) {
            EnemyKind.ASH_SENTINEL -> {
                spriteFacesRight = true
                targetH = (enemy.kind.height * 1.18f).coerceAtLeast(86f)
                val step = ((enemy.animTime * 6.0f).toInt() % 2) == 0
                frame = when (enemy.state) {
                    EnemyState.ATTACK -> sprites.soldierAttack
                    EnemyState.PREPARE_ATTACK, EnemyState.RECOVERY, EnemyState.STAGGERED -> sprites.soldierGuard
                    EnemyState.PATROL, EnemyState.CHASE -> if (step) sprites.soldierWalk1 else sprites.soldierWalk2
                    else -> sprites.soldierIdle
                }
                val breath = sin(enemy.animTime * 2.8f)
                when (enemy.state) {
                    EnemyState.PATROL, EnemyState.CHASE -> {
                        val speedRatio = (abs(enemy.velX) / 160f).coerceIn(0.4f, 1.3f)
                        bobY = -abs(sin(enemy.animTime * 8.2f)) * (3.8f + speedRatio * 1.8f)
                        tiltDeg = 6.5f * speedRatio + sin(enemy.animTime * 8.2f) * 3.8f
                        sqX = 1f + sin(enemy.animTime * 16.4f) * 0.03f
                        sqY = 1f - sin(enemy.animTime * 16.4f) * 0.03f
                    }
                    EnemyState.PREPARE_ATTACK -> {
                        val tp = enemy.telegraphProgress.coerceIn(0f, 1f)
                        tiltDeg = -10f * tp
                        offsetX = -6f * tp
                        sqX = 1f + 0.08f * tp
                        sqY = 1f - 0.08f * tp
                    }
                    EnemyState.ATTACK -> {
                        val ap = enemy.attackProgress.coerceIn(0f, 1f)
                        tiltDeg = 16f * sin(ap * Math.PI.toFloat())
                        offsetX = 12f * sin(ap * Math.PI.toFloat())
                        sqX = 1.09f
                        sqY = 0.93f
                    }
                    EnemyState.STAGGERED -> {
                        tiltDeg = sin(enemy.animTime * 18f) * 7f - 8f
                        bobY = 3f
                    }
                    else -> {
                        sqY = 1f + breath * 0.025f
                        sqX = 1f - breath * 0.015f
                        bobY = breath * 1.2f
                    }
                }
            }
            EnemyKind.WISP_REAVER -> {
                spriteFacesRight = true
                targetH = (enemy.kind.height * 1.24f).coerceAtLeast(78f)
                frame = when (enemy.state) {
                    EnemyState.ATTACK -> sprites.wispAttack
                    EnemyState.PREPARE_ATTACK, EnemyState.CHASE, EnemyState.RECOVERY -> sprites.wispHover
                    else -> sprites.wispIdle
                }
                // Silky figure-8 float + velocity-coupled banking tilt
                offsetX = sin(enemy.animTime * 2.2f) * 5.5f
                bobY = sin(enemy.animTime * 4.4f) * 6.5f - 8f
                tiltDeg = (enemy.velX / 200f).coerceIn(-0.6f, 0.6f) * 20f + sin(enemy.animTime * 2.2f) * 4.5f
                when (enemy.state) {
                    EnemyState.PREPARE_ATTACK -> {
                        val swell = 1f + enemy.telegraphProgress * 0.14f
                        sqX = swell
                        sqY = swell
                        bobY -= 5f * enemy.telegraphProgress
                    }
                    EnemyState.ATTACK -> {
                        val ap = enemy.attackProgress.coerceIn(0f, 1f)
                        tiltDeg += 18f * sin(ap * Math.PI.toFloat())
                        offsetX += 10f * sin(ap * Math.PI.toFloat())
                        sqX = 1.12f
                        sqY = 0.92f
                    }
                    else -> {
                        val pulse = sin(enemy.animTime * 4.4f) * 0.04f
                        sqX = 1f - pulse
                        sqY = 1f + pulse
                    }
                }
            }
            EnemyKind.HOLLOW_CRAWLER -> {
                // Sheet 2 spider sprites naturally face LEFT
                spriteFacesRight = false
                targetH = (enemy.kind.height * 1.48f).coerceAtLeast(62f)
                frame = when (enemy.state) {
                    EnemyState.ATTACK, EnemyState.PREPARE_ATTACK -> sprites.spiderAttack
                    EnemyState.PATROL, EnemyState.CHASE -> sprites.spiderWalk
                    else -> sprites.spiderIdle
                }
                when (enemy.state) {
                    EnemyState.PATROL, EnemyState.CHASE -> {
                        val s = abs(sin(enemy.animTime * 13.5f))
                        bobY = -s * 4.0f
                        tiltDeg = sin(enemy.animTime * 13.5f) * 6.5f
                        sqX = 1f + (1f - s) * 0.06f
                        sqY = 1f - (1f - s) * 0.06f
                    }
                    EnemyState.PREPARE_ATTACK -> {
                        val tp = enemy.telegraphProgress.coerceIn(0f, 1f)
                        sqX = 1f + 0.16f * tp
                        sqY = 1f - 0.18f * tp
                        bobY = 5f * tp
                        tiltDeg = -6f * tp
                    }
                    EnemyState.ATTACK -> {
                        val ap = enemy.attackProgress.coerceIn(0f, 1f)
                        val lunge = sin(ap * Math.PI.toFloat())
                        offsetX = 14f * lunge
                        bobY = -10f * lunge
                        sqX = 1f + 0.14f * lunge
                        sqY = 1f - 0.10f * lunge
                        tiltDeg = 12f * lunge
                    }
                    else -> {
                        val breath = sin(enemy.animTime * 3.4f) * 0.03f
                        sqX = 1f - breath
                        sqY = 1f + breath
                    }
                }
            }
            EnemyKind.BELL_ACOLYTE -> return
        }

        val aspect = frame.width.toFloat() / frame.height.toFloat().coerceAtLeast(1f)
        val targetW = targetH * aspect
        val scaleFlip = if (spriteFacesRight) facingSign else -facingSign
        val filter = if (hurtFlash) ColorFilter.tint(MoonIvory.copy(alpha = 0.72f), BlendMode.SrcAtop) else null

        if (enemy.kind == EnemyKind.WISP_REAVER) {
            val pulse = 0.82f + 0.18f * sin(enemy.animTime * 4.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0.36f * pulse * alpha), Color.Transparent),
                    center = Offset(facingSign * offsetX, -targetH * 0.5f + bobY),
                    radius = 56f,
                ),
                radius = 56f,
                center = Offset(facingSign * offsetX, -targetH * 0.5f + bobY),
            )
        }

        translate(left = facingSign * offsetX, top = bobY) {
            scale(scaleX = scaleFlip * sqX, scaleY = sqY, pivot = Offset.Zero) {
                val orientedTilt = if (spriteFacesRight) tiltDeg else -tiltDeg
                rotate(degrees = orientedTilt, pivot = Offset(0f, -targetH * 0.45f)) {
                    drawImage(
                        image = frame,
                        dstOffset = IntOffset((-targetW / 2f).roundToInt(), (-targetH).roundToInt()),
                        dstSize = IntSize(targetW.roundToInt().coerceAtLeast(1), targetH.roundToInt().coerceAtLeast(1)),
                        alpha = alpha,
                        colorFilter = filter,
                        filterQuality = FilterQuality.High,
                    )
                }
            }
            // Crisp cyan/amber slash arc overlay during Ash Sentinel attack
            if (enemy.kind == EnemyKind.ASH_SENTINEL && enemy.state == EnemyState.ATTACK) {
                val ap = enemy.attackProgress.coerceIn(0f, 1f)
                val arcA = (1f - ap * 0.75f).coerceIn(0f, 1f)
                scale(scaleX = facingSign, scaleY = 1f, pivot = Offset.Zero) {
                    drawArc(
                        color = EchoCyan.copy(alpha = 0.82f * arcA),
                        startAngle = -72f,
                        sweepAngle = 128f * (0.4f + ap * 0.6f),
                        useCenter = false,
                        topLeft = Offset(-12f, -targetH * 0.90f),
                        size = Size(78f, 68f),
                        style = Stroke(width = 6f * arcA + 1f, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}
