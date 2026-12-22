package com.example.game.boss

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
import com.example.game.rendering.GameSpriteAtlas
import kotlin.math.roundToInt
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.DeepMoss
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MossSage
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact reference-matched renderer for "The Rootbound Guardian" (Sheet 2):
 * - Massive hunched treant-golem carved from dark bark, intertwined roots & cracked moss boulders
 * - Towering branching dead-wood antler crown sparking with electric cyan wisps
 * - Deep hollow chest cavity housing a blazing diamond cyan core eye & radiating rune cracks
 * - Heavy knotted root fists & sweeping electric-blue energy arcs in Phase 2/3
 */
object BossRenderer {

    private val BarkDark = Color(0xFF171310)
    private val BarkMid = Color(0xFF2B241D)
    private val BarkLight = Color(0xFF473A2E)
    private val StoneMoss = Color(0xFF5A6557)
    private val StoneHighlight = Color(0xFF8C9482)

    fun drawBoss(scope: DrawScope, boss: BossGuardian, sprites: GameSpriteAtlas? = null) {
        if (boss.state == BossState.DEAD && boss.deathFade <= 0.01f) return

        // Ground shockwaves (electric cyan/gold energy rings matching Sheet 2 Fase 2)
        for (wave in boss.shockwaves) {
            val alpha = (wave.life / wave.maxLife).coerceIn(0f, 1f)
            val tint = if (wave.isGold) EmberGold else EchoCyan
            scope.drawCircle(
                color = tint.copy(alpha = 0.65f * alpha),
                radius = wave.radius,
                center = Offset(wave.x, wave.y),
                style = Stroke(width = 6f * alpha + 1.5f),
            )
            scope.drawCircle(
                color = Color.White.copy(alpha = 0.42f * alpha),
                radius = wave.radius * 0.94f,
                center = Offset(wave.x, wave.y),
                style = Stroke(width = 2f * alpha),
            )
        }

        // Erupting root spikes
        for (sp in boss.spikes) {
            scope.drawRootSpike(sp)
        }

        // Unparryable leap crush crimson landing ring
        if (boss.state == BossState.LEAP_PREPARE || boss.state == BossState.LEAP_AIR) {
            val pulse = 0.65f + 0.35f * sin(boss.animTime * 22f)
            val tx = boss.leapTargetX
            val ty = boss.groundY
            scope.drawOval(
                color = CrimsonVital.copy(alpha = 0.24f * pulse),
                topLeft = Offset(tx - 110f, ty - 14f),
                size = Size(220f, 28f),
            )
            scope.drawOval(
                color = CrimsonVital.copy(alpha = 0.90f * pulse),
                topLeft = Offset(tx - 110f, ty - 14f),
                size = Size(220f, 28f),
                style = Stroke(width = 3.4f),
            )
            scope.drawLine(
                color = CrimsonVital.copy(alpha = 0.60f * pulse),
                start = Offset(tx, ty - 8f),
                end = Offset(tx, ty - 76f * pulse),
                strokeWidth = 2.8f,
                cap = StrokeCap.Round,
            )
        }

        val alpha = if (boss.state == BossState.DEAD) boss.deathFade else 1f
        val hurtFlash = boss.health.flashTimer > 0f
        val isTelegraph = boss.state in listOf(
            BossState.PREPARE_SLAM,
            BossState.PREPARE_SWEEP,
            BossState.PREPARE_BARRAGE,
            BossState.LEAP_PREPARE,
        )
        val breathe = sin(boss.animTime * if (boss.phase >= 3) 5.5f else 2.6f) * (if (boss.phase >= 2) 7.5f else 5.5f)
        val stalkSwing = if (boss.state == BossState.IDLE_STALK) sin(boss.animTime * 4.2f) else 0f
        val crouch = when (boss.state) {
            BossState.STAGGERED -> 28f + sin(boss.animTime * 11f) * 3f
            BossState.LEAP_PREPARE, BossState.DORMANT -> 24f
            BossState.LEAP_LAND -> 18f
            BossState.IDLE_STALK -> kotlin.math.abs(stalkSwing) * -6f
            else -> 0f
        }
        val armRaise = when (boss.state) {
            BossState.PREPARE_SLAM -> -74f
            BossState.ATTACK_SLAM -> 48f
            BossState.PREPARE_SWEEP -> -34f
            BossState.ATTACK_SWEEP -> 18f
            BossState.PREPARE_BARRAGE, BossState.PHASE_TRANSITION, BossState.AWAKENING -> -58f
            BossState.STAGGERED -> 34f
            BossState.IDLE_STALK -> stalkSwing * 14f
            else -> sin(boss.animTime * 2.2f) * 10f
        }
        // Core always glows bright cyan in Phase 1/2, shifting intensely toward crimson-cyan in Phase 3
        val coreColor = when {
            hurtFlash -> Color.White
            boss.state == BossState.DORMANT -> Color(0xFF3E6166)
            boss.phase == 3 -> CrimsonVital
            boss.phase == 2 -> Color(0xFF38BDF8)
            else -> EchoCyan
        }

        scope.translate(left = boss.x, top = boss.y) {
            if (sprites != null) {
                drawBossFromSprites(
                    boss = boss,
                    sprites = sprites,
                    alpha = alpha,
                    hurtFlash = hurtFlash,
                    isTelegraph = isTelegraph,
                    coreColor = coreColor,
                    crouch = crouch,
                    breathe = breathe,
                )
                return@translate
            }
            scale(scaleX = boss.facing.sign, scaleY = 1f, pivot = Offset.Zero) {
                // Ground contact shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.62f * alpha),
                    topLeft = Offset(-82f, -14f),
                    size = Size(164f, 28f),
                )

                // Phase 2/3 swirling electric-cyan vortex aura (matches Sheet 2 Fase 2 art!)
                if (boss.phase >= 2 && boss.state != BossState.DORMANT) {
                    val auraPulse = 0.72f + 0.28f * sin(boss.animTime * 6.0f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(coreColor.copy(alpha = 0.36f * auraPulse * alpha), Color.Transparent),
                            center = Offset(0f, -104f + crouch),
                            radius = 148f,
                        ),
                        radius = 148f,
                        center = Offset(0f, -104f + crouch),
                    )
                    drawArc(
                        color = EchoCyan.copy(alpha = 0.62f * alpha),
                        startAngle = (boss.animTime * 110f) % 360f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(-118f, -206f + crouch),
                        size = Size(236f, 210f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round),
                    )
                }

                // Massive back & front gnarled tree-trunk legs with grounded stomp stride
                val legShift = stalkSwing * 10f
                val backLegLift = (-stalkSwing).coerceAtLeast(0f) * 7f
                val frontLegLift = stalkSwing.coerceAtLeast(0f) * 7f
                val backLeg = Path().apply {
                    moveTo(-28f, -56f + crouch)
                    quadraticTo(-56f - legShift * 0.5f, -26f, -52f - legShift, -backLegLift)
                    lineTo(-14f - legShift, -backLegLift)
                    quadraticTo(-8f, -28f, -6f, -54f + crouch)
                    close()
                }
                val frontLeg = Path().apply {
                    moveTo(14f, -60f + crouch)
                    quadraticTo(48f + legShift * 0.5f, -28f, 46f + legShift, -frontLegLift)
                    lineTo(8f + legShift, -frontLegLift)
                    quadraticTo(6f, -30f, -4f, -56f + crouch)
                    close()
                }
                drawPath(backLeg, color = BarkDark.copy(alpha = alpha))
                drawPath(frontLeg, color = BarkMid.copy(alpha = alpha))
                drawLine(MossSage.copy(alpha = 0.65f * alpha), Offset(28f, -42f + crouch), Offset(34f + legShift * 0.7f, -8f - frontLegLift), 3.4f, StrokeCap.Round)

                // Broad hunched root-woven torso
                val torsoY = crouch + breathe * 0.5f
                val torso = Path().apply {
                    moveTo(-50f, -54f + torsoY)
                    cubicTo(-76f, -110f + torsoY, -66f, -162f + torsoY, -22f, -172f + torsoY)
                    lineTo(28f, -168f + torsoY)
                    cubicTo(72f, -150f + torsoY, 72f, -98f + torsoY, 44f, -54f + torsoY)
                    close()
                }
                drawPath(
                    torso,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            (if (hurtFlash) Color.White else BarkLight).copy(alpha = alpha),
                            (if (hurtFlash) Color(0xFFEAEAEA) else BarkMid).copy(alpha = alpha),
                            BarkDark.copy(alpha = alpha),
                        ),
                        startY = -172f + torsoY,
                        endY = -50f + torsoY,
                    ),
                )
                drawPath(torso, color = BarkDark.copy(alpha = 0.85f * alpha), style = Stroke(width = 3.0f, join = StrokeJoin.Round))

                // Mossy boulder shoulder mounds
                drawOval(color = StoneMoss.copy(alpha = 0.88f * alpha), topLeft = Offset(-64f, -164f + torsoY), size = Size(60f, 34f))
                drawOval(color = StoneHighlight.copy(alpha = 0.55f * alpha), topLeft = Offset(-64f, -164f + torsoY), size = Size(60f, 34f), style = Stroke(width = 1.6f))
                drawOval(color = MossSage.copy(alpha = 0.90f * alpha), topLeft = Offset(-56f, -168f + torsoY), size = Size(48f, 18f))

                drawOval(color = StoneMoss.copy(alpha = 0.88f * alpha), topLeft = Offset(8f, -162f + torsoY), size = Size(58f, 32f))
                drawOval(color = DeepMoss.copy(alpha = 0.92f * alpha), topLeft = Offset(14f, -166f + torsoY), size = Size(46f, 18f))

                // Towering dead-wood antler crown sprouting cyan energy wisps (Sheet 2 signature!)
                val crownBase = Offset(6f, -164f + torsoY)
                val branchSpecs = listOf(
                    listOf(Offset(-20f, 0f), Offset(-48f, -44f), Offset(-68f, -62f)),
                    listOf(Offset(-12f, -6f), Offset(-28f, -54f), Offset(-36f, -84f)),
                    listOf(Offset(8f, -6f), Offset(22f, -56f), Offset(18f, -86f)),
                    listOf(Offset(20f, 0f), Offset(52f, -42f), Offset(72f, -58f)),
                )
                for (pts in branchSpecs) {
                    val p = Path().apply {
                        moveTo(crownBase.x + pts[0].x, crownBase.y + pts[0].y)
                        quadraticTo(
                            crownBase.x + pts[1].x,
                            crownBase.y + pts[1].y,
                            crownBase.x + pts[2].x,
                            crownBase.y + pts[2].y,
                        )
                    }
                    drawPath(p, color = BarkDark.copy(alpha = alpha), style = Stroke(width = 9.5f, cap = StrokeCap.Round))
                    drawPath(p, color = BarkLight.copy(alpha = alpha), style = Stroke(width = 5.0f, cap = StrokeCap.Round))
                    // Glowing cyan energy ember sparking at antler tips
                    val tip = Offset(crownBase.x + pts[2].x, crownBase.y + pts[2].y)
                    val spark = 0.72f + 0.28f * sin(boss.animTime * 6f + pts[2].x)
                    drawCircle(coreColor.copy(alpha = 0.50f * spark * alpha), radius = 10f, center = tip)
                    drawCircle(Color.White.copy(alpha = 0.85f * spark * alpha), radius = 2.6f, center = tip)
                }

                // Deep hollow chest cavity & blazing diamond cyan core eye (matches Sheet 2!)
                val coreCenter = Offset(8f, -112f + torsoY)
                val corePulse = 0.86f + 0.14f * sin(boss.animTime * 6.4f)
                val cavity = Path().apply {
                    moveTo(coreCenter.x, coreCenter.y - 34f)
                    lineTo(coreCenter.x + 26f, coreCenter.y - 6f)
                    lineTo(coreCenter.x + 16f, coreCenter.y + 30f)
                    lineTo(coreCenter.x - 16f, coreCenter.y + 30f)
                    lineTo(coreCenter.x - 26f, coreCenter.y - 6f)
                    close()
                }
                drawPath(cavity, color = Color(0xFF0A0F14).copy(alpha = 0.94f * alpha))

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(coreColor.copy(alpha = 0.95f * alpha), coreColor.copy(alpha = 0.22f * alpha), Color.Transparent),
                        center = coreCenter,
                        radius = 48f * corePulse,
                    ),
                    radius = 48f * corePulse,
                    center = coreCenter,
                )
                val diamond = Path().apply {
                    moveTo(coreCenter.x, coreCenter.y - 19f * corePulse)
                    lineTo(coreCenter.x + 12f * corePulse, coreCenter.y)
                    lineTo(coreCenter.x, coreCenter.y + 19f * corePulse)
                    lineTo(coreCenter.x - 12f * corePulse, coreCenter.y)
                    close()
                }
                drawPath(diamond, color = coreColor.copy(alpha = alpha))
                drawPath(diamond, color = Color.White.copy(alpha = 0.92f * alpha), style = Stroke(width = 2.0f))
                drawCircle(Color.White.copy(alpha = 0.95f * alpha), radius = 4.6f * corePulse, center = coreCenter)

                // Cracked bark fissure veins glowing outward from core
                for (i in 0..3) {
                    val ang = i * 1.57f + 0.6f
                    val ex = coreCenter.x + cos(ang) * 44f
                    val ey = coreCenter.y + sin(ang) * 34f
                    drawLine(coreColor.copy(alpha = 0.45f * alpha), coreCenter, Offset(ex, ey), 2.2f, StrokeCap.Round)
                }

                // Glowing recessed eye-slits beneath brow ridge
                drawOval(coreColor.copy(alpha = alpha), Offset(-4f, -152f + torsoY), Size(8f, 4.5f))
                drawOval(coreColor.copy(alpha = alpha), Offset(18f, -152f + torsoY), Size(8f, 4.5f))

                // Swaying antler moss vines
                val vSway = sin(boss.animTime * 1.8f) * 6f
                drawLine(MossSage.copy(alpha = 0.85f * alpha), Offset(crownBase.x - 42f, crownBase.y - 34f), Offset(crownBase.x - 46f + vSway, crownBase.y - 2f), 2.8f, StrokeCap.Round)
                drawLine(DeepMoss.copy(alpha = 0.88f * alpha), Offset(crownBase.x + 48f, crownBase.y - 32f), Offset(crownBase.x + 52f + vSway, crownBase.y + 4f), 2.8f, StrokeCap.Round)

                // Colossal foreground knotted root-arm & electric sweep VFX
                val shoulder = Offset(38f, -134f + torsoY)
                val elbow = Offset(
                    x = if (boss.state == BossState.ATTACK_SWEEP) 96f else 72f,
                    y = -98f + torsoY + armRaise * 0.7f,
                )
                val fist = Offset(
                    x = when (boss.state) {
                        BossState.ATTACK_SLAM -> 114f
                        BossState.ATTACK_SWEEP -> 154f
                        BossState.PREPARE_SLAM -> 62f
                        else -> 88f
                    },
                    y = when (boss.state) {
                        BossState.ATTACK_SLAM -> -10f
                        BossState.ATTACK_SWEEP -> -66f + torsoY
                        else -> -46f + torsoY + armRaise
                    },
                )
                drawLine(BarkDark.copy(alpha = alpha), shoulder, elbow, strokeWidth = 30f, cap = StrokeCap.Round)
                drawLine(BarkMid.copy(alpha = alpha), shoulder, elbow, strokeWidth = 20f, cap = StrokeCap.Round)
                drawLine(BarkDark.copy(alpha = alpha), elbow, fist, strokeWidth = 34f, cap = StrokeCap.Round)
                drawLine(BarkLight.copy(alpha = alpha), elbow, fist, strokeWidth = 22f, cap = StrokeCap.Round)
                drawCircle(coreColor.copy(alpha = 0.35f * alpha), radius = 16f, center = fist)

                // Sweeping electric cyan slash wave on active slam/sweep (Sheet 2 Fase 2!)
                if (boss.state == BossState.ATTACK_SWEEP || boss.state == BossState.ATTACK_SLAM) {
                    drawArc(
                        color = EchoCyan.copy(alpha = 0.88f),
                        startAngle = if (boss.state == BossState.ATTACK_SLAM) -12f else -68f,
                        sweepAngle = 128f,
                        useCenter = false,
                        topLeft = Offset(fist.x - 86f, fist.y - 78f),
                        size = Size(164f, 148f),
                        style = Stroke(width = 11f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.90f),
                        startAngle = if (boss.state == BossState.ATTACK_SLAM) -4f else -60f,
                        sweepAngle = 108f,
                        useCenter = false,
                        topLeft = Offset(fist.x - 78f, fist.y - 70f),
                        size = Size(148f, 132f),
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round),
                    )
                }

                // Clear telegraph halo around fist (gold = parryable, crimson = unparryable crush)
                if (isTelegraph) {
                    val flash = 0.65f + 0.35f * sin(boss.animTime * 28f)
                    val isUnparryable = boss.state == BossState.LEAP_PREPARE
                    val ringCol = if (isUnparryable) CrimsonVital else EmberGold
                    drawCircle(
                        color = ringCol.copy(alpha = 0.92f * flash),
                        radius = 34f + 10f * flash,
                        center = fist,
                        style = Stroke(width = if (isUnparryable) 5.2f else 4.4f),
                    )
                    drawCircle(
                        color = ringCol.copy(alpha = 0.28f * flash),
                        radius = 26f,
                        center = fist,
                    )
                }

                // Stagger stars
                if (boss.state == BossState.STAGGERED) {
                    for (i in 0..2) {
                        val ang = boss.animTime * 4.5f + i * 2.094f
                        val ox = crownBase.x + cos(ang) * 38f
                        val oy = crownBase.y - 42f + sin(ang * 2f) * 6f
                        drawCircle(color = EmberGold, radius = 5.5f, center = Offset(ox, oy))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawRootSpike(sp: BossRootSpike) {
        if (sp.age < sp.telegraphDuration) {
            val ratio = (sp.age / sp.telegraphDuration).coerceIn(0f, 1f)
            drawOval(
                color = CrimsonVital.copy(alpha = 0.25f + 0.45f * ratio),
                topLeft = Offset(sp.x - sp.width * 0.6f, sp.groundY - 7f),
                size = Size(sp.width * 1.2f, 14f),
            )
            drawLine(
                color = EchoCyan.copy(alpha = ratio),
                start = Offset(sp.x, sp.groundY),
                end = Offset(sp.x, sp.groundY - 28f * ratio),
                strokeWidth = 2.6f,
            )
            return
        }

        val h = sp.currentHeight
        if (h <= 2f) return
        val path = Path().apply {
            moveTo(sp.x - sp.width * 0.48f, sp.groundY)
            lineTo(sp.x - sp.width * 0.16f, sp.groundY - h * 0.7f)
            lineTo(sp.x, sp.groundY - h)
            lineTo(sp.x + sp.width * 0.2f, sp.groundY - h * 0.62f)
            lineTo(sp.x + sp.width * 0.48f, sp.groundY)
            close()
        }
        drawPath(path, color = BarkDark)
        drawPath(path, color = BarkLight, style = Stroke(width = 2.2f))
        drawLine(
            color = EchoCyan.copy(alpha = 0.85f),
            start = Offset(sp.x, sp.groundY - h + 6f),
            end = Offset(sp.x, sp.groundY - h * 0.35f),
            strokeWidth = 2.5f,
        )
    }

    private fun DrawScope.drawBossFromSprites(
        boss: BossGuardian,
        sprites: GameSpriteAtlas,
        alpha: Float,
        hurtFlash: Boolean,
        isTelegraph: Boolean,
        coreColor: Color,
        crouch: Float,
        breathe: Float,
    ) {
        val frame: ImageBitmap = when (boss.state) {
            BossState.DORMANT, BossState.AWAKENING, BossState.PHASE_TRANSITION -> sprites.bossIdle
            BossState.ATTACK_SWEEP -> sprites.bossF2Sweep
            BossState.ATTACK_SLAM, BossState.LEAP_AIR, BossState.LEAP_LAND ->
                if (boss.phase >= 2) sprites.bossF2Sweep else sprites.bossF1Slam
            BossState.PREPARE_SWEEP, BossState.PREPARE_BARRAGE, BossState.LEAP_PREPARE -> sprites.bossF2Charge
            BossState.IDLE_STALK, BossState.PREPARE_SLAM, BossState.STAGGERED ->
                if (boss.phase >= 2) sprites.bossF2Charge else sprites.bossF1Stalk
            else -> sprites.bossIdle
        }

        // Ground contact shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.62f * alpha),
            topLeft = Offset(-86f, -14f),
            size = Size(172f, 28f),
        )

        // Phase 2/3 radial aura + rotating energy vortex behind the Rootbound Guardian
        if (boss.phase >= 2 && boss.state != BossState.DORMANT) {
            val auraPulse = 0.72f + 0.28f * sin(boss.animTime * 6.0f)
            val center = Offset(0f, -110f + crouch)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(coreColor.copy(alpha = 0.42f * auraPulse * alpha), Color.Transparent),
                    center = center,
                    radius = 166f,
                ),
                radius = 166f,
                center = center,
            )
            rotate(degrees = boss.animTime * (if (boss.phase >= 3) 82f else 48f), pivot = center) {
                for (i in 0..2) {
                    drawArc(
                        color = coreColor.copy(alpha = 0.42f * auraPulse * alpha),
                        startAngle = i * 120f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(center.x - 108f, center.y - 108f),
                        size = Size(216f, 216f),
                        style = Stroke(width = 4.2f, cap = StrokeCap.Round),
                    )
                }
            }
        }

        val targetH = when (frame) {
            sprites.bossIdle -> 238f
            sprites.bossF1Slam -> 220f
            sprites.bossF2Sweep -> 236f
            else -> 196f
        }
        val aspect = frame.width.toFloat() / frame.height.toFloat().coerceAtLeast(1f)
        val targetW = targetH * aspect
        // bossF2Sweep projects its arc leftward on the sprite sheet; flip so it faces active attack direction
        val spriteFacesRight = frame != sprites.bossF2Sweep
        val scaleFlip = if (spriteFacesRight) boss.facing.sign else -boss.facing.sign
        val filter = when {
            hurtFlash -> ColorFilter.tint(Color.White.copy(alpha = 0.68f), BlendMode.SrcAtop)
            boss.phase == 3 -> ColorFilter.tint(CrimsonVital.copy(alpha = 0.22f), BlendMode.SrcAtop)
            else -> null
        }

        // Dynamic breathing swell, stomping roll tilt, coil squash, and impact crush
        val breathRate = 2.0f + boss.phase * 0.65f
        val breathWave = sin(boss.animTime * breathRate)
        var sqX = 1f - breathWave * 0.018f
        var sqY = 1f + breathWave * 0.032f
        var tiltDeg = 0f
        var stompBob = 0f
        var lungeX = 0f

        when (boss.state) {
            BossState.IDLE_STALK -> {
                val stride = sin(boss.animTime * (2.6f + boss.phase * 0.5f))
                tiltDeg = stride * 4.8f + 3.0f
                stompBob = -kotlin.math.abs(stride) * 7.5f
                sqX = 1f + (1f - kotlin.math.abs(stride)) * 0.035f
                sqY = 1f - (1f - kotlin.math.abs(stride)) * 0.035f
            }
            BossState.PREPARE_SLAM, BossState.PREPARE_SWEEP, BossState.PREPARE_BARRAGE -> {
                sqX = 1.07f
                sqY = 0.94f
                tiltDeg = -9.5f
                lungeX = -boss.facing.sign * 10f
            }
            BossState.LEAP_PREPARE -> {
                sqX = 1.18f
                sqY = 0.78f
                stompBob = 14f
            }
            BossState.ATTACK_SLAM, BossState.LEAP_LAND -> {
                sqX = 1.16f
                sqY = 0.84f
                tiltDeg = 12f
                lungeX = boss.facing.sign * 16f
            }
            BossState.ATTACK_SWEEP -> {
                sqX = 1.12f
                sqY = 0.92f
                tiltDeg = 10f
                lungeX = boss.facing.sign * 18f
            }
            BossState.LEAP_AIR -> {
                sqX = 0.86f
                sqY = 1.16f
                tiltDeg = 7f
            }
            BossState.STAGGERED -> {
                sqX = 1.08f
                sqY = 0.90f
                tiltDeg = sin(boss.animTime * 11f) * 5.5f - 6f
                stompBob = 8f
            }
            else -> {}
        }

        translate(left = lungeX, top = stompBob + crouch * 0.35f + breathe * 0.35f) {
            scale(scaleX = scaleFlip * sqX, scaleY = sqY, pivot = Offset.Zero) {
                val orientedTilt = if (spriteFacesRight) tiltDeg else -tiltDeg
                rotate(degrees = orientedTilt, pivot = Offset(0f, -targetH * 0.40f)) {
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

            // Sweeping glowing cyan/gold slash arcs during Boss SLAM / SWEEP attacks
            if (boss.state == BossState.ATTACK_SWEEP || boss.state == BossState.ATTACK_SLAM) {
                val sweepCol = if (boss.phase >= 3) CrimsonVital else if (boss.phase == 2) EmberGold else EchoCyan
                val pulse = 0.75f + 0.25f * sin(boss.animTime * 30f)
                scale(scaleX = boss.facing.sign, scaleY = 1f, pivot = Offset.Zero) {
                    if (boss.state == BossState.ATTACK_SWEEP) {
                        drawArc(
                            color = sweepCol.copy(alpha = 0.85f * pulse),
                            startAngle = -50f,
                            sweepAngle = 148f,
                            useCenter = false,
                            topLeft = Offset(-36f, -182f),
                            size = Size(220f, 162f),
                            style = Stroke(width = 16f, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.9f * pulse),
                            startAngle = -44f,
                            sweepAngle = 136f,
                            useCenter = false,
                            topLeft = Offset(-36f, -182f),
                            size = Size(220f, 162f),
                            style = Stroke(width = 5f, cap = StrokeCap.Round),
                        )
                    } else {
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(sweepCol.copy(alpha = 0.55f * pulse), Color.Transparent),
                                center = Offset(90f, -6f),
                                radius = 110f,
                            ),
                            topLeft = Offset(-20f, -34f),
                            size = Size(220f, 56f),
                        )
                    }
                }
            }
        }

        // Telegraph ring (gold = parryable, crimson = unparryable crush) & Stagger stars
        if (isTelegraph) {
            val flash = 0.65f + 0.35f * sin(boss.animTime * 28f)
            val isUnparryable = boss.state == BossState.LEAP_PREPARE
            val ringCol = if (isUnparryable) CrimsonVital else EmberGold
            val fistCenter = Offset(boss.facing.sign * 66f, -86f + crouch)
            drawCircle(
                color = ringCol.copy(alpha = 0.92f * flash),
                radius = 36f + 10f * flash,
                center = fistCenter,
                style = Stroke(width = if (isUnparryable) 5.2f else 4.4f),
            )
            drawCircle(
                color = ringCol.copy(alpha = 0.28f * flash),
                radius = 28f,
                center = fistCenter,
            )
        }
        if (boss.state == BossState.STAGGERED) {
            for (i in 0..2) {
                val ang = boss.animTime * 4.5f + i * 2.094f
                val ox = cos(ang) * 44f
                val oy = -196f + sin(ang * 2f) * 6f
                drawCircle(color = EmberGold, radius = 5.5f, center = Offset(ox, oy))
            }
        }
    }
}
