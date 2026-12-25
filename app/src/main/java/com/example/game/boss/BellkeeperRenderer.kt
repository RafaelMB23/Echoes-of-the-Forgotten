package com.example.game.boss

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EmberGold
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hand-painted dark fantasy renderer for The Hollow Bellkeeper, its colossal bronze censer-bell,
 * expanding jumpable sonar waves, dive landing indicator, and parry/unparryable telegraph cues.
 */
object BellkeeperRenderer {

    private val RobeDark = Color(0xFF141122)
    private val RobeMid = Color(0xFF231C3A)
    private val SilverViolet = Color(0xFFC4B5FD)
    private val BronzeDark = Color(0xFF3E2E1E)
    private val BronzeLight = Color(0xFFA07C4A)

    fun drawBellkeeper(scope: DrawScope, boss: BellkeeperBoss) {
        if (boss.state == BellkeeperState.DEAD && boss.deathFade <= 0.01f) return

        // Shockwaves
        for (wave in boss.shockwaves) {
            val alpha = (wave.life / wave.maxLife).coerceIn(0f, 1f)
            val tint = if (wave.isGold) EmberGold else SilverViolet
            scope.drawCircle(
                color = tint.copy(alpha = 0.56f * alpha),
                radius = wave.radius,
                center = Offset(wave.x, wave.y),
                style = Stroke(width = 5f * alpha + 1.5f),
            )
            scope.drawCircle(
                color = tint.copy(alpha = 0.16f * alpha),
                radius = wave.radius * 0.85f,
                center = Offset(wave.x, wave.y),
            )
        }

        // Low-altitude expanding jumpable sonar wave rings
        for (sw in boss.sonarWaves) {
            val alpha = (sw.life / sw.maxLife).coerceIn(0.35f, 1f)
            val left = sw.x - sw.width * 0.5f
            val top = sw.groundY - sw.height
            scope.drawArc(
                color = SilverViolet.copy(alpha = 0.92f * alpha),
                startAngle = if (sw.dir > 0f) -75f else 105f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = Size(sw.width, sw.height * 1.15f),
                style = Stroke(width = 5.5f, cap = StrokeCap.Round),
            )
            scope.drawArc(
                color = Color.White.copy(alpha = 0.78f * alpha),
                startAngle = if (sw.dir > 0f) -65f else 115f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(left + 4f, top + 4f),
                size = Size(sw.width - 8f, sw.height),
                style = Stroke(width = 2.0f, cap = StrokeCap.Round),
            )
        }

        // Dive slam unparryable landing target ring
        if (boss.state == BellkeeperState.DIVE_PREPARE) {
            val pulse = 0.65f + 0.35f * sin(boss.animTime * 22f)
            scope.drawOval(
                color = CrimsonVital.copy(alpha = 0.24f * pulse),
                topLeft = Offset(boss.diveTargetX - 102f, boss.groundY - 14f),
                size = Size(204f, 28f),
            )
            scope.drawOval(
                color = CrimsonVital.copy(alpha = 0.88f * pulse),
                topLeft = Offset(boss.diveTargetX - 102f, boss.groundY - 14f),
                size = Size(204f, 28f),
                style = Stroke(width = 3.2f),
            )
        }

        val alpha = if (boss.state == BellkeeperState.DEAD) boss.deathFade else 1f
        val hurtFlash = boss.health.flashTimer > 0f
        val eyeTint = when {
            hurtFlash -> Color.White
            boss.state == BellkeeperState.DORMANT -> Color(0xFF6B6588)
            boss.phase == 2 -> CrimsonVital
            else -> SilverViolet
        }

        scope.translate(left = boss.x, top = boss.y) {
            // Soft floating shadow on floor
            drawOval(
                color = Color.Black.copy(alpha = 0.38f * alpha),
                topLeft = Offset(-52f, (boss.groundY - boss.y) - 10f),
                size = Size(104f, 18f),
            )

            scale(scaleX = boss.facing.sign, scaleY = 1f, pivot = Offset.Zero) {
                // Phase II spectral halo
                if (boss.phase == 2 && boss.state != BellkeeperState.DORMANT) {
                    val pulse = 0.7f + 0.3f * sin(boss.animTime * 5.8f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(SilverViolet.copy(alpha = 0.32f * pulse * alpha), Color.Transparent),
                            center = Offset(0f, -84f),
                            radius = 118f,
                        ),
                        radius = 118f,
                        center = Offset(0f, -84f),
                    )
                }

                // Tattered indigo-obsidian robes
                val sway = sin(boss.animTime * 3.1f) * 8f
                val robe = Path().apply {
                    moveTo(-32f, -118f)
                    lineTo(28f, -118f)
                    cubicTo(48f, -68f, 44f, -22f, 26f + sway, 0f)
                    lineTo(8f, -18f)
                    lineTo(-6f + sway * 0.6f, 2f)
                    lineTo(-22f, -16f)
                    lineTo(-38f + sway, -2f)
                    cubicTo(-48f, -34f, -46f, -76f, -32f, -118f)
                    close()
                }
                drawPath(
                    robe,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            (if (hurtFlash) Color.White else RobeMid).copy(alpha = alpha),
                            (if (hurtFlash) Color(0xFFEAEAEA) else RobeDark).copy(alpha = alpha),
                        ),
                        startY = -120f,
                        endY = 0f,
                    ),
                )
                drawPath(robe, color = SilverViolet.copy(alpha = 0.44f * alpha), style = Stroke(width = 2.2f))

                // Ornate gothic rose-window halo hovering behind the mitre crown
                val haloCenter = Offset(0f, -138f)
                val haloPulse = 0.72f + 0.28f * sin(boss.animTime * 3.2f)
                drawCircle(
                    color = SilverViolet.copy(alpha = 0.26f * haloPulse * alpha),
                    radius = 48f,
                    center = haloCenter,
                    style = Stroke(width = 2.0f),
                )
                for (i in 0 until 8) {
                    val ang = i * 0.785398f + boss.animTime * 0.25f
                    drawLine(
                        color = BronzeLight.copy(alpha = 0.38f * haloPulse * alpha),
                        start = Offset(haloCenter.x + cos(ang) * 24f, haloCenter.y + sin(ang) * 24f),
                        end = Offset(haloCenter.x + cos(ang) * 48f, haloCenter.y + sin(ang) * 48f),
                        strokeWidth = 1.4f,
                    )
                }

                // Ornate cracked bronze mitre crown/hood & gilded stole collar
                val mitre = Path().apply {
                    moveTo(-22f, -116f)
                    lineTo(0f, -168f)
                    lineTo(22f, -116f)
                    close()
                }
                drawPath(mitre, color = (if (hurtFlash) Color.White else BronzeDark).copy(alpha = alpha))
                drawPath(mitre, color = BronzeLight.copy(alpha = alpha), style = Stroke(width = 2.4f))
                drawLine(BronzeLight.copy(alpha = 0.85f * alpha), Offset(-28f, -114f), Offset(28f, -114f), 4.0f, StrokeCap.Round)
                drawLine(BronzeLight.copy(alpha = 0.58f * alpha), Offset(-14f, -108f), Offset(-18f, -24f), 2.2f, StrokeCap.Round)
                drawLine(BronzeLight.copy(alpha = 0.58f * alpha), Offset(14f, -108f), Offset(18f, -24f), 2.2f, StrokeCap.Round)

                // Glowing face void & eyes
                drawOval(color = Color.Black.copy(alpha = 0.92f * alpha), topLeft = Offset(-12f, -138f), size = Size(28f, 24f))
                drawCircle(eyeTint.copy(alpha = alpha), radius = 4.2f, center = Offset(-2f, -126f))
                drawCircle(eyeTint.copy(alpha = alpha), radius = 4.2f, center = Offset(10f, -126f))

                // Colossal swinging bronze censer-bell
                val bellAngle = when (boss.state) {
                    BellkeeperState.PREPARE_SWEEP -> -52f
                    BellkeeperState.ATTACK_SWEEP -> 48f
                    BellkeeperState.PREPARE_SONAR -> -24f + sin(boss.animTime * 24f) * 10f
                    BellkeeperState.DIVE_PREPARE -> -18f
                    BellkeeperState.STAGGERED -> 58f
                    else -> sin(boss.animTime * 3.0f) * 12f
                }
                rotate(degrees = bellAngle, pivot = Offset(26f, -92f)) {
                    drawLine(BronzeLight.copy(alpha = alpha), Offset(26f, -92f), Offset(56f, -54f), strokeWidth = 5f, cap = StrokeCap.Round)
                    val bell = Path().apply {
                        moveTo(42f, -54f)
                        lineTo(70f, -54f)
                        lineTo(84f, -16f)
                        lineTo(28f, -16f)
                        close()
                    }
                    drawPath(
                        bell,
                        brush = Brush.verticalGradient(
                            colors = listOf(BronzeLight.copy(alpha = alpha), BronzeDark.copy(alpha = alpha)),
                            startY = -54f,
                            endY = -16f,
                        ),
                    )
                    drawPath(bell, color = SilverViolet.copy(alpha = 0.65f * alpha), style = Stroke(width = 2.0f))
                    drawCircle(eyeTint.copy(alpha = 0.9f * alpha), radius = 7.5f, center = Offset(56f, -14f))

                    // Telegraph halo: Gold = parryable sweep, Crimson = unparryable dive slam, Silver-Violet = sonar cast
                    when (boss.state) {
                        BellkeeperState.PREPARE_SWEEP -> {
                            val flash = 0.65f + 0.35f * sin(boss.animTime * 28f)
                            drawCircle(EmberGold.copy(alpha = 0.92f * flash), radius = 32f + 8f * flash, center = Offset(56f, -32f), style = Stroke(width = 4.4f))
                        }
                        BellkeeperState.DIVE_PREPARE -> {
                            val flash = 0.65f + 0.35f * sin(boss.animTime * 28f)
                            drawCircle(CrimsonVital.copy(alpha = 0.92f * flash), radius = 34f + 8f * flash, center = Offset(56f, -32f), style = Stroke(width = 4.8f))
                        }
                        BellkeeperState.PREPARE_SONAR -> {
                            val flash = 0.65f + 0.35f * sin(boss.animTime * 26f)
                            drawCircle(SilverViolet.copy(alpha = 0.90f * flash), radius = 28f + 12f * flash, center = Offset(56f, -32f), style = Stroke(width = 3.8f))
                        }
                        else -> Unit
                    }
                }

                // Stagger glint halo
                if (boss.state == BellkeeperState.STAGGERED) {
                    for (i in 0..2) {
                        val ang = boss.animTime * 4.5f + i * 2.094f
                        val ox = cos(ang) * 32f
                        val oy = -172f + sin(ang * 2f) * 6f
                        drawCircle(color = EmberGold, radius = 5f, center = Offset(ox, oy))
                    }
                }
            }
        }
    }
}
