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
import com.example.game.core.Facing
import com.example.game.player.WardenAnimationState
import com.example.game.player.WardenPhysics
import com.example.game.player.WardenState
import kotlin.math.roundToInt
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AncientBronze
import com.example.ui.theme.BelfryViolet
import com.example.ui.theme.BronzeDeep
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EchoCyanGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.MossSage
import com.example.ui.theme.VitalMint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact reference-matched multi-layer renderer for The Warden:
 * - Two tall swept-back sharp ivory horns on an angular cracked ivory hollow mask
 * - Bright glowing ice-blue slanted eyes inside deep black sockets
 * - Thick dark cowl/scarf streaming behind into tattered jagged cloak tails
 * - Dark armored tunic with glowing 4-point cyan star rune on chest
 * - Leather belt with square antique-gold buckle & side strap
 * - Winged antique-bronze crossguard broadsword & electric cyan slash VFX
 */
object WardenRenderer {

    private val CloakDark = Color(0xFF0E141D)
    private val CloakMid = Color(0xFF1A2432)
    private val CloakLight = Color(0xFF2B3A4D)
    private val CloakEdge = Color(0xFF475C75)
    private val LeatherColor = Color(0xFF3E2D22)
    private val BootColor = Color(0xFF12151C)
    private val BladeSteel = Color(0xFF8AA0B8)
    private val BladeEdge = Color(0xFFE0F2FE)
    private val MaskShade = Color(0xFFB5B0A3)
    private val MaskCrack = Color(0xFF3B362E)

    fun drawWarden(
        scope: DrawScope,
        physics: WardenPhysics,
        anim: WardenAnimationState,
        isMossBlade: Boolean = false,
        weaponId: String = if (isMossBlade) "blade_mossbound" else "blade_ancestral",
        sprites: GameSpriteAtlas? = null,
    ) {
        if (sprites != null) {
            scope.drawWardenFromSprites(physics, anim, weaponId, sprites)
            return
        }
        for (ghost in anim.afterImages) {
            scope.drawAfterImage(ghost.x, ghost.y, ghost.facing, ghost.alpha)
        }

        // Special swirling electric-cyan vortex ring (matches Sheet 2 "Special")
        if (physics.state == WardenState.SPECIAL_PULSE) {
            val p = physics.specialProgress
            val ringR = 26f + p * 190f
            val alpha = (1f - p).coerceIn(0f, 1f)
            val c = Offset(physics.x, physics.y - 40f)
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0f), EchoCyan.copy(alpha = 0.36f * alpha), Color.Transparent),
                    center = c,
                    radius = ringR,
                ),
                radius = ringR,
                center = c,
            )
            // Swirling crescent trails
            for (i in 0..2) {
                val startAng = (p * 420f) + i * 120f
                scope.drawArc(
                    color = EchoCyan.copy(alpha = 0.92f * alpha),
                    startAngle = startAng,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = Offset(c.x - ringR * 0.88f, c.y - ringR * 0.88f),
                    size = Size(ringR * 1.76f, ringR * 1.76f),
                    style = Stroke(width = 6.5f * alpha + 1.5f, cap = StrokeCap.Round),
                )
            }
            scope.drawArc(
                color = Color.White.copy(alpha = 0.85f * alpha),
                startAngle = p * 500f,
                sweepAngle = 60f,
                useCenter = false,
                topLeft = Offset(c.x - ringR * 0.65f, c.y - ringR * 0.65f),
                size = Size(ringR * 1.30f, ringR * 1.30f),
                style = Stroke(width = 2.6f * alpha + 1f, cap = StrokeCap.Round),
            )
        }

        // Heal rising cyan-blue soul flame (matches Sheet 2 "Heal")
        if (physics.state == WardenState.HEAL) {
            val pulse = 0.72f + 0.28f * sin(anim.time * 16f)
            val c = Offset(physics.x, physics.y - 36f)
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0.42f * pulse), VitalMint.copy(alpha = 0.16f), Color.Transparent),
                    center = c,
                    radius = 78f,
                ),
                radius = 78f,
                center = c,
            )
            for (i in 0..3) {
                val ang = anim.time * 5.2f + i * 1.57f
                val px = c.x + cos(ang) * 28f
                val py = c.y + 18f - ((anim.time * 46f + i * 24f) % 62f)
                scope.drawCircle(color = EchoCyan.copy(alpha = 0.85f), radius = 3.2f, center = Offset(px, py))
                scope.drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 1.4f, center = Offset(px, py))
            }
        }

        // Dash speed streak lines
        if (physics.state == WardenState.DASH) {
            val dir = -physics.facing.sign
            for (i in 0..3) {
                val ly = physics.y - 16f - i * 14f
                val len = 38f + (i % 2) * 24f
                scope.drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(EchoCyan.copy(alpha = 0.78f), Color.Transparent),
                        startX = physics.x,
                        endX = physics.x + dir * len,
                    ),
                    start = Offset(physics.x + dir * 8f, ly),
                    end = Offset(physics.x + dir * (8f + len), ly),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Soft ambient rim pool beneath feet
        val groundGlowAlpha = if (physics.onGround) 0.24f else 0.08f
        scope.drawOval(
            brush = Brush.radialGradient(
                colors = listOf(EchoCyan.copy(alpha = groundGlowAlpha), Color.Transparent),
                center = Offset(physics.x, physics.y - 2f),
                radius = 40f,
            ),
            topLeft = Offset(physics.x - 36f, physics.y - 10f),
            size = Size(72f, 16f),
        )
        if (physics.onGround) {
            scope.drawOval(
                color = AbyssBlack.copy(alpha = 0.62f),
                topLeft = Offset(physics.x - 22f, physics.y - 5f),
                size = Size(44f, 9f),
            )
        }

        // Trailing physics-driven tattered cloak scarf ribbon
        scope.drawCloakRibbon(anim)

        val facingSign = physics.facing.sign
        val bobY = anim.currentBobY
        val leanDeg = anim.currentLeanDeg + anim.actionSpinDeg
        val bodyAlpha = when {
            physics.health.isInvulnerable && physics.state != WardenState.DEATH && physics.hurtTimer <= 0f && ((anim.time * 24f).toInt() % 2 == 0) -> 0.48f
            physics.state == WardenState.DASH -> 0.82f
            physics.state == WardenState.DODGE -> 0.78f
            else -> 1f
        }

        scope.translate(left = physics.x, top = physics.y + bobY) {
            scale(scaleX = facingSign * anim.scaleX, scaleY = anim.scaleY, pivot = Offset.Zero) {
                rotate(degrees = leanDeg, pivot = Offset(0f, -34f)) {
                    drawWardenBody(
                        state = physics.state,
                        walkCycle = anim.walkCycle,
                        time = anim.time,
                        attackProgress = physics.attackProgress,
                        comboStep = physics.comboStep,
                        weaponId = weaponId,
                        bodyAlpha = bodyAlpha,
                        hurtFlash = physics.isHurtFlash,
                        isDead = physics.state == WardenState.DEATH,
                    )
                }
            }
        }
    }

    /**
     * Full-detail reference portrait renderer used on Main Menu hero ridge and Codex Inventory preview.
     */
    fun drawWardenPreview(
        scope: DrawScope,
        centerX: Float,
        feetY: Float,
        previewScale: Float,
        time: Float,
        weaponId: String,
        facingRight: Boolean = true,
        showMoonlitRim: Boolean = false,
        sprites: GameSpriteAtlas? = null,
    ) {
        if (sprites != null) {
            val bmp = sprites.wardenShowcaseFront
            val targetH = (92f * previewScale).roundToInt().coerceAtLeast(48)
            val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
            val targetW = (targetH * aspect).roundToInt().coerceAtLeast(24)
            val bob = sin(time * 2.1f) * 2.2f * previewScale
            scope.translate(left = centerX, top = feetY) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(EchoCyan.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(0f, -2f),
                        radius = 58f * previewScale,
                    ),
                    topLeft = Offset(-52f * previewScale, -12f * previewScale),
                    size = Size(104f * previewScale, 22f * previewScale),
                )
                scale(
                    scaleX = if (facingRight) 1f else -1f,
                    scaleY = 1f,
                    pivot = Offset.Zero,
                ) {
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((-targetW / 2f).roundToInt(), (-targetH + bob).roundToInt()),
                        dstSize = IntSize(targetW, targetH),
                        filterQuality = FilterQuality.High,
                    )
                }
            }
            return
        }
        scope.translate(left = centerX, top = feetY) {
            // Ground contact shadow + cyan aura pool
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(0f, -2f),
                    radius = 56f * previewScale,
                ),
                topLeft = Offset(-52f * previewScale, -12f * previewScale),
                size = Size(104f * previewScale, 22f * previewScale),
            )
            scale(
                scaleX = if (facingRight) previewScale else -previewScale,
                scaleY = previewScale,
                pivot = Offset.Zero,
            ) {
                val bob = sin(time * 2.1f) * 1.8f
                translate(left = 0f, top = bob) {
                    if (showMoonlitRim) {
                        // Billowing hero cape silhouette matching Sheet 1 & 2 left key art
                        val wind = sin(time * 2.2f) * 6f
                        val heroCape = Path().apply {
                            moveTo(-4f, -46f)
                            quadraticTo(-28f, -42f, -54f + wind * 0.6f, -20f)
                            lineTo(-68f + wind, -4f)
                            lineTo(-48f + wind * 0.5f, -10f)
                            lineTo(-38f + wind * 0.3f, -2f)
                            lineTo(-22f, -12f)
                            lineTo(-10f, -18f)
                            close()
                        }
                        drawPath(
                            heroCape,
                            brush = Brush.linearGradient(
                                colors = listOf(CloakMid, CloakDark, AbyssBlack),
                                start = Offset(-4f, -46f),
                                end = Offset(-64f, -4f),
                            ),
                        )
                        drawPath(
                            heroCape,
                            color = EchoCyan.copy(alpha = 0.28f),
                            style = Stroke(width = 1.4f, join = StrokeJoin.Round),
                        )
                    }
                    drawWardenBody(
                        state = WardenState.IDLE,
                        walkCycle = 0f,
                        time = time,
                        attackProgress = 0f,
                        comboStep = 0,
                        weaponId = weaponId,
                        bodyAlpha = 1f,
                        hurtFlash = false,
                        isDead = false,
                    )
                }
            }
        }
    }

    /**
     * Draw a standalone horned Warden mask portrait facing right — used in the HUD bronze medallion
     * and the Codex header crest, matching Sheet 1's top-left portrait exactly.
     */
    fun drawMaskMedallion(
        scope: DrawScope,
        centerX: Float,
        centerY: Float,
        radius: Float,
        tint: Color = EchoCyan,
        time: Float = 0f,
    ) {
        scope.translate(left = centerX, top = centerY) {
            val s = radius / 22f
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                // Thick scarf collar base
                val collar = Path().apply {
                    moveTo(-14f, 6f)
                    quadraticTo(0f, 18f, 14f, 12f)
                    lineTo(11f, 20f)
                    lineTo(-12f, 20f)
                    close()
                }
                drawPath(collar, color = CloakMid)
                drawPath(collar, color = CloakEdge.copy(alpha = 0.7f), style = Stroke(width = 1.1f))

                // Back horn (left)
                val backHorn = Path().apply {
                    moveTo(-6f, -3f)
                    quadraticTo(-13f, -15f, -9f, -22f)
                    quadraticTo(-4f, -14f, -1f, -6f)
                    close()
                }
                drawPath(backHorn, color = MaskShade)
                drawPath(backHorn, color = MaskCrack, style = Stroke(width = 0.9f))

                // Main angular horned ivory mask facing right (3/4 profile)
                val mask = Path().apply {
                    moveTo(-7f, -4f)
                    lineTo(-4f, -10f)
                    // Front tall sharp horn sweeping up
                    quadraticTo(2f, -20f, 8f, -23f)
                    quadraticTo(6f, -12f, 9f, -5f)
                    // Angular cheek & pointed jaw
                    lineTo(12.5f, 2f)
                    lineTo(6.5f, 11.5f)
                    lineTo(-2.5f, 8.5f)
                    lineTo(-8.5f, 2f)
                    close()
                }
                drawPath(
                    mask,
                    brush = Brush.verticalGradient(
                        colors = listOf(MoonIvory, CrackedBone, MaskShade),
                        startY = -20f,
                        endY = 12f,
                    ),
                )
                drawPath(mask, color = MaskCrack, style = Stroke(width = 1.0f, join = StrokeJoin.Round))

                // Crack line on brow
                drawLine(MaskCrack, Offset(1f, -8f), Offset(2.5f, -2f), strokeWidth = 0.9f)

                // Dark hollow slanted eye socket & bright cyan iris
                val eyeSocket = Path().apply {
                    moveTo(0f, -1.5f)
                    lineTo(8.5f, -2.5f)
                    lineTo(7.5f, 3.8f)
                    lineTo(1f, 3.2f)
                    close()
                }
                drawPath(eyeSocket, color = AbyssBlack)
                val glowPulse = 0.85f + 0.15f * sin(time * 3.8f)
                drawCircle(tint.copy(alpha = 0.45f * glowPulse), radius = 4.2f, center = Offset(4.8f, 0.8f))
                drawOval(tint, Offset(2.8f, -0.8f), Size(4.0f, 3.2f))
                drawCircle(Color.White, radius = 1.0f, center = Offset(5.1f, 0.5f))
            }
        }
    }

    private fun DrawScope.drawWardenBody(
        state: WardenState,
        walkCycle: Float,
        time: Float,
        attackProgress: Float,
        comboStep: Int,
        weaponId: String,
        bodyAlpha: Float,
        hurtFlash: Boolean,
        isDead: Boolean,
    ) {
        val pulse = 0.86f + 0.14f * sin(time * 3.4f)
        val cloakBase = (if (hurtFlash) CrimsonVital else CloakMid).copy(alpha = bodyAlpha)
        val cloakDeep = (if (hurtFlash) Color(0xFF8A2230) else CloakDark).copy(alpha = bodyAlpha)
        val sway = sin(time * 3.0f) * 2.5f
        val isMoving = state == WardenState.WALK || state == WardenState.RUN
        val strideAmp = when (state) {
            WardenState.RUN -> 16.5f
            WardenState.WALK -> 10.5f
            else -> 0f
        }
        val backPhase = walkCycle + Math.PI.toFloat()
        val frontPhase = walkCycle

        // Trailing jagged cloak tails flowing dynamically with motion & breathing
        val capeLift = when (state) {
            WardenState.RUN, WardenState.DASH -> -15f
            WardenState.DODGE -> -10f
            WardenState.FALL -> -22f
            WardenState.JUMP, WardenState.DOUBLE_JUMP -> 10f
            else -> sin(time * 2.6f) * 2.5f
        }
        val cape = Path().apply {
            moveTo(-10f, -45f)
            quadraticTo(-26f, -38f + capeLift * 0.4f, -36f + sway, -20f + capeLift)
            lineTo(-24f + sway * 0.5f, -24f + capeLift * 0.5f)
            lineTo(-22f + sway * 1.1f, -9f + capeLift * 0.4f)
            lineTo(-10f, -18f)
            lineTo(-2f + sway * 0.35f, -9f + capeLift * 0.2f)
            lineTo(6f, -17f)
            lineTo(10f, -44f)
            close()
        }
        drawPath(
            cape,
            brush = Brush.verticalGradient(
                colors = listOf(cloakBase, cloakDeep, AbyssBlack.copy(alpha = bodyAlpha)),
                startY = -46f,
                endY = -9f,
            ),
        )
        drawPath(cape, color = CloakEdge.copy(alpha = 0.72f * bodyAlpha), style = Stroke(width = 1.3f, join = StrokeJoin.Round))

        // Articulated back & front legs with true knee bend and vertical foot lift
        val backFootX: Float
        val backFootY: Float
        val backKneeX: Float
        val backKneeY: Float
        val frontFootX: Float
        val frontFootY: Float
        val frontKneeX: Float
        val frontKneeY: Float

        when {
            isMoving -> {
                val bSin = sin(backPhase)
                val bLift = (-cos(backPhase)).coerceAtLeast(0f) * (if (state == WardenState.RUN) 9.5f else 5.5f)
                backFootX = -4f + bSin * strideAmp
                backFootY = -2f - bLift
                backKneeX = -3f + bSin * strideAmp * 0.65f + (if (bLift > 1f) 5f else 1f)
                backKneeY = -13f - bLift * 0.55f

                val fSin = sin(frontPhase)
                val fLift = (-cos(frontPhase)).coerceAtLeast(0f) * (if (state == WardenState.RUN) 9.5f else 5.5f)
                frontFootX = 4f + fSin * strideAmp
                frontFootY = -2f - fLift
                frontKneeX = 4f + fSin * strideAmp * 0.65f + (if (fLift > 1f) 5.5f else 1.5f)
                frontKneeY = -13f - fLift * 0.55f
            }
            state == WardenState.JUMP || state == WardenState.DOUBLE_JUMP -> {
                backFootX = -11f; backFootY = -6f; backKneeX = -6f; backKneeY = -16f
                frontFootX = 8f; frontFootY = -11f; frontKneeX = 11f; frontKneeY = -21f
            }
            state == WardenState.FALL -> {
                backFootX = -9f; backFootY = -2f; backKneeX = -5f; backKneeY = -12f
                frontFootX = 6f; frontFootY = -4f; frontKneeX = 8f; frontKneeY = -14f
            }
            state == WardenState.ATTACK || state == WardenState.HEAVY_ATTACK -> {
                // Wide heroic combat lunge stance
                backFootX = -13f; backFootY = -2f; backKneeX = -8f; backKneeY = -12f
                frontFootX = 14f; frontFootY = -2f; frontKneeX = 10f; frontKneeY = -14f
            }
            state == WardenState.DASH || state == WardenState.DODGE -> {
                backFootX = -15f; backFootY = -6f; backKneeX = -7f; backKneeY = -15f
                frontFootX = 12f; frontFootY = -4f; frontKneeX = 10f; frontKneeY = -16f
            }
            else -> {
                backFootX = -6f; backFootY = -2f; backKneeX = -4.5f; backKneeY = -12.5f
                frontFootX = 6f; frontFootY = -2f; frontKneeX = 5.5f; frontKneeY = -12.5f
            }
        }

        // Back armored leg & boot
        drawLine(cloakDeep, Offset(-3.5f, -24f), Offset(backKneeX, backKneeY), 7.2f, StrokeCap.Round)
        drawLine(BootColor.copy(alpha = bodyAlpha), Offset(backKneeX, backKneeY), Offset(backFootX, backFootY), 6.8f, StrokeCap.Round)

        // Front armored leg & bronze-trimmed greave boot
        drawLine(CloakLight.copy(alpha = bodyAlpha), Offset(3.5f, -24f), Offset(frontKneeX, frontKneeY), 7.6f, StrokeCap.Round)
        drawLine(BootColor.copy(alpha = bodyAlpha), Offset(frontKneeX, frontKneeY), Offset(frontFootX, frontFootY), 7.0f, StrokeCap.Round)
        drawLine(AncientBronze.copy(alpha = 0.86f * bodyAlpha), Offset(frontKneeX - 3f, frontKneeY), Offset(frontKneeX + 3.5f, frontKneeY), 1.7f)

        // Dark armored tunic torso with layered jagged hem
        val tunic = Path().apply {
            moveTo(-11f, -45f)
            lineTo(11f, -45f)
            lineTo(13f, -20f)
            lineTo(7f, -24f)
            lineTo(1f, -15f)
            lineTo(-6f, -23f)
            lineTo(-12f, -17f)
            close()
        }
        drawPath(
            tunic,
            brush = Brush.verticalGradient(
                colors = listOf(cloakBase, cloakDeep),
                startY = -45f,
                endY = -16f,
            ),
        )
        drawPath(tunic, color = CloakEdge.copy(alpha = 0.78f * bodyAlpha), style = Stroke(width = 1.4f, join = StrokeJoin.Round))

        // Worn leather belt & antique-gold square buckle
        drawLine(LeatherColor.copy(alpha = bodyAlpha), Offset(-10.5f, -27f), Offset(11.5f, -27f), 3.4f, StrokeCap.Round)
        drawRoundRect(
            color = EmberGold.copy(alpha = bodyAlpha),
            topLeft = Offset(0f, -29.5f),
            size = Size(5.6f, 5.2f),
            cornerRadius = CornerRadius(1f, 1f),
            style = Stroke(width = 1.4f),
        )

        // Thick sculpted charcoal cowl / scarf wrapped around neck
        val cowl = Path().apply {
            moveTo(-16f, -43f)
            quadraticTo(-2f, -52f, 14f, -44f)
            lineTo(14f, -37f)
            lineTo(4f, -34f)
            lineTo(-6f, -38f)
            lineTo(-17f, -36f)
            close()
        }
        drawPath(cowl, color = cloakBase)
        drawPath(cowl, color = CloakEdge.copy(alpha = 0.85f * bodyAlpha), style = Stroke(width = 1.3f, join = StrokeJoin.Round))
        drawLine(AbyssBlack.copy(alpha = 0.55f * bodyAlpha), Offset(-11f, -41f), Offset(10f, -39f), 1.3f)

        // Ornate broadsword & multi-layer electric cyan slash arcs
        drawWeapon(state, attackProgress, comboStep, time, weaponId)

        // Iconic 4-point glowing cyan star/diamond sigil on chest (matches Sheet 2)
        val sigilC = Offset(3.5f, -35f)
        val sigilCol = if (state == WardenState.HEAL) VitalMint else EchoCyan
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(sigilCol.copy(alpha = 0.72f * pulse), Color.Transparent),
                center = sigilC,
                radius = 16f,
            ),
            radius = 16f,
            center = sigilC,
        )
        val star = Path().apply {
            moveTo(sigilC.x, sigilC.y - 7.8f)
            lineTo(sigilC.x + 2.0f, sigilC.y - 2.0f)
            lineTo(sigilC.x + 6.2f, sigilC.y)
            lineTo(sigilC.x + 2.0f, sigilC.y + 2.0f)
            lineTo(sigilC.x, sigilC.y + 7.8f)
            lineTo(sigilC.x - 2.0f, sigilC.y + 2.0f)
            lineTo(sigilC.x - 6.2f, sigilC.y)
            lineTo(sigilC.x - 2.0f, sigilC.y - 2.0f)
            close()
        }
        drawPath(star, color = sigilCol.copy(alpha = bodyAlpha))
        drawCircle(Color.White.copy(alpha = 0.94f * bodyAlpha), radius = 1.7f, center = sigilC)

        // Iconic horned angular ivory mask (TWO tall swept-back sharp horns!)
        val backHorn = Path().apply {
            moveTo(-4f, -58f)
            quadraticTo(-14f, -72f, -12f, -84f)
            quadraticTo(-3f, -75f, 1f, -63f)
            close()
        }
        drawPath(
            backHorn,
            brush = Brush.verticalGradient(
                colors = listOf(MoonIvory.copy(alpha = bodyAlpha), MaskShade.copy(alpha = bodyAlpha)),
                startY = -84f,
                endY = -58f,
            ),
        )
        drawPath(backHorn, color = MaskCrack.copy(alpha = 0.85f * bodyAlpha), style = Stroke(width = 1.0f, join = StrokeJoin.Round))

        val headRecess = Path().apply {
            moveTo(-10f, -45f)
            quadraticTo(-12f, -60f, 0f, -63f)
            lineTo(13f, -60f)
            lineTo(13f, -45f)
            close()
        }
        drawPath(headRecess, color = AbyssBlack.copy(alpha = bodyAlpha))

        val mask = Path().apply {
            moveTo(-4f, -52f)
            lineTo(-3f, -62f)
            // Front sharp horn rising high with slight backward sweep
            quadraticTo(2f, -74f, 6.5f, -86f)
            quadraticTo(9.5f, -72f, 11.5f, -61f)
            // Fierce angular brow & pointed chin facing right
            lineTo(15.5f, -54.5f)
            lineTo(10.5f, -43.5f)
            lineTo(0.5f, -46.5f)
            close()
        }
        drawPath(
            mask,
            brush = Brush.verticalGradient(
                colors = listOf(MoonIvory.copy(alpha = bodyAlpha), CrackedBone.copy(alpha = bodyAlpha), MaskShade.copy(alpha = bodyAlpha)),
                startY = -86f,
                endY = -43f,
            ),
        )
        drawPath(mask, color = MaskCrack.copy(alpha = 0.90f * bodyAlpha), style = Stroke(width = 1.1f, join = StrokeJoin.Round))

        // Forehead notch / crack lines matching Sheet 2
        drawLine(MaskCrack.copy(alpha = 0.82f * bodyAlpha), Offset(4.5f, -63f), Offset(6f, -57.5f), 1.2f)
        drawLine(MaskCrack.copy(alpha = 0.60f * bodyAlpha), Offset(-1f, -57f), Offset(2.5f, -55f), 0.9f)

        // Hollow angular eye socket & electric cyan glowing eye
        val socket = Path().apply {
            moveTo(2.5f, -55.8f)
            lineTo(11.6f, -57.2f)
            lineTo(10.6f, -50.8f)
            lineTo(3.5f, -51.4f)
            close()
        }
        drawPath(socket, color = AbyssBlack.copy(alpha = bodyAlpha))
        if (!isDead) {
            val eyeGlow = 0.88f + 0.12f * sin(time * 4.5f)
            drawCircle(EchoCyanGlow.copy(alpha = 0.56f * eyeGlow * bodyAlpha), radius = 6.2f, center = Offset(7.4f, -54.0f))
            drawOval(EchoCyan.copy(alpha = bodyAlpha), Offset(5.0f, -55.8f), Size(4.6f, 3.6f))
            drawCircle(Color.White.copy(alpha = 0.95f * bodyAlpha), radius = 1.2f, center = Offset(7.8f, -54.3f))
        }

        // Parry radiant cyan-white crescent shield (matches Sheet 2 "Parry")
        if (state == WardenState.PARRY) {
            drawArc(
                color = EchoCyan.copy(alpha = 0.92f),
                startAngle = -72f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = Offset(8f, -68f),
                size = Size(34f, 64f),
                style = Stroke(width = 7.5f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.95f),
                startAngle = -60f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(11f, -65f),
                size = Size(28f, 58f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round),
            )
            drawCircle(EmberGold, radius = 3.8f, center = Offset(34f, -36f))
        }
    }

    private fun DrawScope.drawWeapon(
        state: WardenState,
        attackProgress: Float,
        comboStep: Int,
        time: Float,
        weaponId: String,
    ) {
        val swinging = state == WardenState.ATTACK || state == WardenState.AIR_ATTACK ||
            state == WardenState.DOWN_ATTACK || state == WardenState.HEAVY_ATTACK
        val isMossBlade = weaponId == "blade_mossbound"
        val isLunarBlade = weaponId == "blade_lunar"
        val accentBlade = when {
            isLunarBlade -> BelfryViolet
            isMossBlade -> VitalMint
            else -> EchoCyan
        }

        val easedProg = when {
            attackProgress < 0.16f -> (attackProgress / 0.16f) * -0.10f
            else -> ((attackProgress - 0.16f) / 0.84f).coerceIn(0f, 1f)
        }

        val angle = when {
            state == WardenState.DOWN_ATTACK -> 38f + easedProg * 120f
            state == WardenState.HEAVY_ATTACK -> -150f + easedProg * 240f
            swinging && comboStep == 2 -> 96f - easedProg * 206f
            swinging -> -118f + easedProg * 204f
            state == WardenState.PARRY -> -58f
            else -> 36f + sin(time * 2.5f) * 2.2f
        }

        rotate(degrees = angle, pivot = Offset(7f, -29f)) {
            // Wrapped grip & jewel pommel
            drawLine(BronzeDeep, Offset(5f, -29f), Offset(14.5f, -29f), 4.0f, StrokeCap.Round)
            drawCircle(EmberGold, radius = 2.2f, center = Offset(4.5f, -29f))

            val guardCol = when {
                isLunarBlade -> Color(0xFFA78BFA)
                isMossBlade -> MossSage
                else -> EmberGold
            }
            // Winged antique-gold crossguard matching Sheet 2 broadsword
            val guard = Path().apply {
                moveTo(14.5f, -37f)
                lineTo(17f, -31.5f)
                lineTo(17f, -26.5f)
                lineTo(14.5f, -21f)
                lineTo(12.5f, -27f)
                lineTo(12.5f, -31f)
                close()
            }
            drawPath(guard, color = guardCol)
            drawCircle(accentBlade.copy(alpha = 0.9f), radius = 1.6f, center = Offset(14.8f, -29f))

            val blade = Path().apply {
                moveTo(15f, -32.6f)
                lineTo(44f, -30.2f)
                lineTo(51f, -29f)
                lineTo(44f, -27.2f)
                lineTo(15f, -25.4f)
                close()
            }
            drawPath(
                blade,
                color = when {
                    state == WardenState.HEAVY_ATTACK -> accentBlade
                    isLunarBlade -> Color(0xFF8B7CB8)
                    isMossBlade -> Color(0xFF3E7A68)
                    else -> BladeSteel
                },
            )
            // Central fuller & luminous edge highlight
            drawLine(AbyssBlack.copy(alpha = 0.45f), Offset(18f, -29f), Offset(40f, -29f), 1.1f)
            drawLine(
                color = if (isMossBlade || isLunarBlade) accentBlade else BladeEdge,
                start = Offset(16f, -31.2f),
                end = Offset(48f, -29f),
                strokeWidth = 1.4f,
            )
        }

        // Electric cyan double-crescent slash arcs matching Sheet 2 "Attack 1 / Attack 2 / Air Attack"
        if (swinging && easedProg > 0f) {
            val arcAlpha = (1f - easedProg * 0.78f).coerceIn(0f, 1f)
            when (state) {
                WardenState.DOWN_ATTACK -> {
                    drawArc(
                        color = accentBlade.copy(alpha = 0.92f * arcAlpha),
                        startAngle = 22f,
                        sweepAngle = 136f,
                        useCenter = false,
                        topLeft = Offset(-38f, -22f),
                        size = Size(78f, 74f),
                        style = Stroke(width = 12f * arcAlpha + 2f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.94f * arcAlpha),
                        startAngle = 32f,
                        sweepAngle = 112f,
                        useCenter = false,
                        topLeft = Offset(-32f, -16f),
                        size = Size(66f, 62f),
                        style = Stroke(width = 3.5f * arcAlpha + 1f, cap = StrokeCap.Round),
                    )
                }
                WardenState.HEAVY_ATTACK -> {
                    drawArc(
                        color = accentBlade.copy(alpha = 0.95f * arcAlpha),
                        startAngle = -96f,
                        sweepAngle = 178f * (0.4f + easedProg * 0.6f),
                        useCenter = false,
                        topLeft = Offset(-30f, -88f),
                        size = Size(138f, 120f),
                        style = Stroke(width = 17f * arcAlpha + 3f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = EmberGold.copy(alpha = 0.55f * arcAlpha),
                        startAngle = -86f,
                        sweepAngle = 158f * (0.4f + easedProg * 0.6f),
                        useCenter = false,
                        topLeft = Offset(-24f, -82f),
                        size = Size(124f, 108f),
                        style = Stroke(width = 8f * arcAlpha + 2f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.98f * arcAlpha),
                        startAngle = -80f,
                        sweepAngle = 150f * (0.4f + easedProg * 0.6f),
                        useCenter = false,
                        topLeft = Offset(-20f, -78f),
                        size = Size(116f, 100f),
                        style = Stroke(width = 4.2f * arcAlpha + 1f, cap = StrokeCap.Round),
                    )
                }
                else -> {
                    val isComboFinisher = comboStep == 0 && state == WardenState.ATTACK
                    val arcColor = if (isComboFinisher) EchoCyan else accentBlade
                    drawArc(
                        color = arcColor.copy(alpha = 0.92f * arcAlpha),
                        startAngle = if (comboStep == 2) -10f else -76f,
                        sweepAngle = if (comboStep == 2) -132f else 132f * (0.4f + easedProg * 0.6f),
                        useCenter = false,
                        topLeft = Offset(-22f, -76f),
                        size = Size(if (isComboFinisher) 114f else 96f, 86f),
                        style = Stroke(width = (if (isComboFinisher) 15f else 12f) * arcAlpha + 2f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.95f * arcAlpha),
                        startAngle = if (comboStep == 2) -16f else -68f,
                        sweepAngle = if (comboStep == 2) -112f else 112f * (0.4f + easedProg * 0.6f),
                        useCenter = false,
                        topLeft = Offset(-16f, -70f),
                        size = Size(if (isComboFinisher) 102f else 84f, 76f),
                        style = Stroke(width = 3.8f * arcAlpha + 1f, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }

    private fun DrawScope.drawCloakRibbon(anim: WardenAnimationState) {
        if (anim.cloakNodes.size < 3) return
        val topPath = Path()
        val bottomPoints = mutableListOf<Offset>()
        val first = anim.cloakNodes.first()
        topPath.moveTo(first.x, first.y)

        for (i in anim.cloakNodes.indices) {
            val p = anim.cloakNodes[i]
            val t = i.toFloat() / (anim.cloakNodes.size - 1)
            val thickness = 6.5f + t * 14f
            if (i > 0) {
                topPath.lineTo(p.x, p.y - thickness * 0.20f)
            }
            bottomPoints.add(Offset(p.x, p.y + thickness))
        }
        for (i in bottomPoints.indices.reversed()) {
            topPath.lineTo(bottomPoints[i].x, bottomPoints[i].y)
        }
        topPath.close()

        drawPath(topPath, color = CloakDark.copy(alpha = 0.94f))
        drawPath(topPath, color = CloakEdge.copy(alpha = 0.56f), style = Stroke(width = 1.2f, join = StrokeJoin.Round))
    }

    private fun DrawScope.drawAfterImage(x: Float, y: Float, facing: Facing, alpha: Float) {
        translate(left = x, top = y) {
            scale(scaleX = facing.sign, scaleY = 1f, pivot = Offset.Zero) {
                val silhouette = Path().apply {
                    moveTo(-12f, -44f)
                    lineTo(-10f, -80f)
                    lineTo(6f, -82f)
                    lineTo(14f, -44f)
                    lineTo(12f, -14f)
                    lineTo(-26f, -18f)
                    close()
                }
                drawPath(silhouette, color = EchoCyan.copy(alpha = alpha * 0.45f))
                drawPath(silhouette, color = Color.White.copy(alpha = alpha * 0.22f), style = Stroke(width = 1.1f))
                drawCircle(color = EchoCyan.copy(alpha = alpha * 0.90f), radius = 2.6f, center = Offset(7f, -54f))
            }
        }
    }

    private fun DrawScope.drawWardenFromSprites(
        physics: WardenPhysics,
        anim: WardenAnimationState,
        weaponId: String,
        sprites: GameSpriteAtlas,
    ) {
        val accentTint = when (weaponId) {
            "blade_mossbound" -> VitalMint
            "blade_lunar" -> BelfryViolet
            else -> EchoCyan
        }

        // Sprite-based ghost afterimages during Dash, Dodge & Double Jump
        for (ghost in anim.afterImages) {
            val ghostBmp = when (ghost.state) {
                WardenState.DODGE -> sprites.wardenDodge
                WardenState.DOUBLE_JUMP -> sprites.wardenJump
                else -> sprites.wardenDash
            }
            val ghostH = 96f
            val ghostW = ghostH * (ghostBmp.width.toFloat() / ghostBmp.height.toFloat().coerceAtLeast(1f))
            translate(left = ghost.x, top = ghost.y) {
                scale(scaleX = ghost.facing.sign, scaleY = 1f, pivot = Offset.Zero) {
                    drawImage(
                        image = ghostBmp,
                        dstOffset = IntOffset((-ghostW / 2f).roundToInt(), (-ghostH).roundToInt()),
                        dstSize = IntSize(ghostW.roundToInt(), ghostH.roundToInt()),
                        alpha = ghost.alpha * 0.72f,
                        colorFilter = ColorFilter.tint(EchoCyan, BlendMode.SrcAtop),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
        }

        // Special swirling electric-cyan vortex ring + extracted cyan slash VFX
        if (physics.state == WardenState.SPECIAL_PULSE) {
            val p = physics.specialProgress
            val ringR = 26f + p * 185f
            val alpha = (1f - p).coerceIn(0f, 1f)
            val c = Offset(physics.x, physics.y - 40f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0f), EchoCyan.copy(alpha = 0.36f * alpha), Color.Transparent),
                    center = c,
                    radius = ringR,
                ),
                radius = ringR,
                center = c,
            )
            val slashSize = (ringR * 1.4f).roundToInt().coerceAtLeast(64)
            rotate(degrees = p * 300f, pivot = c) {
                drawImage(
                    image = sprites.vfxCyanSlash,
                    dstOffset = IntOffset((c.x - slashSize / 2f).roundToInt(), (c.y - slashSize / 2f).roundToInt()),
                    dstSize = IntSize(slashSize, slashSize),
                    alpha = 0.88f * alpha,
                    filterQuality = FilterQuality.High,
                )
            }
        }

        // Heal rising cyan-blue soul flame sprite
        if (physics.state == WardenState.HEAL) {
            val pulse = 0.78f + 0.22f * sin(anim.time * 14f)
            val flameH = (92f * pulse).roundToInt()
            val flameW = (flameH * (sprites.vfxSoulFlame.width.toFloat() / sprites.vfxSoulFlame.height.toFloat().coerceAtLeast(1f))).roundToInt()
            drawImage(
                image = sprites.vfxSoulFlame,
                dstOffset = IntOffset((physics.x - flameW / 2f).roundToInt(), (physics.y - flameH + 8f).roundToInt()),
                dstSize = IntSize(flameW, flameH),
                alpha = 0.72f * pulse,
                filterQuality = FilterQuality.High,
            )
        }

        // Dash / Dodge speed streaks
        if (physics.state == WardenState.DASH || physics.state == WardenState.DODGE) {
            val dir = -physics.facing.sign
            for (i in 0..3) {
                val ly = physics.y - 16f - i * 14f
                val len = 38f + (i % 2) * 24f
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(EchoCyan.copy(alpha = 0.78f), Color.Transparent),
                        startX = physics.x,
                        endX = physics.x + dir * len,
                    ),
                    start = Offset(physics.x + dir * 8f, ly),
                    end = Offset(physics.x + dir * (8f + len), ly),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Soft ground shadow + cyan rim pool
        val groundGlowAlpha = if (physics.onGround) 0.24f else 0.08f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(EchoCyan.copy(alpha = groundGlowAlpha), Color.Transparent),
                center = Offset(physics.x, physics.y - 2f),
                radius = 40f,
            ),
            topLeft = Offset(physics.x - 36f, physics.y - 10f),
            size = Size(72f, 16f),
        )
        if (physics.onGround) {
            drawOval(
                color = AbyssBlack.copy(alpha = 0.62f),
                topLeft = Offset(physics.x - 22f, physics.y - 5f),
                size = Size(44f, 9f),
            )
        }

        // Pick exact Sheet 2 frame synced to FSM state & stride cycle
        val cycleIndex = ((anim.walkCycle / (Math.PI.toFloat() * 0.55f)).toInt() % 4 + 4) % 4
        val frame: ImageBitmap = when (physics.state) {
            WardenState.IDLE -> sprites.wardenIdle
            WardenState.WALK -> when (cycleIndex) {
                0 -> sprites.wardenWalk
                1 -> sprites.wardenStrides.getOrElse(0) { sprites.wardenWalk }
                2 -> sprites.wardenStrides.getOrElse(1) { sprites.wardenWalk }
                else -> sprites.wardenStrides.getOrElse(3) { sprites.wardenWalk }
            }
            WardenState.RUN -> when (cycleIndex) {
                0 -> sprites.wardenRun
                1 -> sprites.wardenStrides.getOrElse(1) { sprites.wardenRun }
                2 -> sprites.wardenStrides.getOrElse(2) { sprites.wardenRun }
                else -> sprites.wardenStrides.getOrElse(3) { sprites.wardenRun }
            }
            WardenState.JUMP, WardenState.DOUBLE_JUMP -> sprites.wardenJump
            WardenState.FALL -> sprites.wardenFall
            WardenState.LAND -> sprites.wardenLand
            WardenState.DASH -> sprites.wardenDash
            WardenState.DODGE -> sprites.wardenDodge
            WardenState.ATTACK -> if (physics.comboStep == 2) sprites.wardenAttack2 else sprites.wardenAttack1
            WardenState.HEAVY_ATTACK -> sprites.wardenAttack2
            WardenState.AIR_ATTACK, WardenState.DOWN_ATTACK -> sprites.wardenAirAttack
            WardenState.PARRY -> sprites.wardenParry
            WardenState.HIT -> sprites.wardenHurt
            WardenState.HEAL -> sprites.wardenHeal
            WardenState.SPECIAL_PULSE -> sprites.wardenSpecial
            WardenState.DEATH -> if ((anim.time * 2f).toInt() % 2 == 0 && !physics.onGround) sprites.wardenDeath1 else sprites.wardenDeath2
        }

        // Consistent visual height (lying death frame is naturally shorter & wider)
        val targetH = when (physics.state) {
            WardenState.DEATH -> if (frame == sprites.wardenDeath2) 48f else 78f
            WardenState.DODGE -> 90f
            WardenState.JUMP, WardenState.DOUBLE_JUMP -> 102f
            WardenState.PARRY, WardenState.SPECIAL_PULSE -> 102f
            else -> 96f
        }
        val aspect = frame.width.toFloat() / frame.height.toFloat().coerceAtLeast(1f)
        val targetW = targetH * aspect

        // Organic breathing scale swell on Idle + smooth interpolated velocity bob/lean/spin
        val idleBreath = if (physics.state == WardenState.IDLE) sin(anim.time * 3.0f) * 0.025f else 0f
        val dynScaleX = anim.scaleX - idleBreath * 0.45f
        val dynScaleY = anim.scaleY + idleBreath
        val bobY = anim.currentBobY

        // Subtle forward attack lunge offset for extra punch without shifting physics hitbox
        val lungeX = when (physics.state) {
            WardenState.ATTACK -> physics.facing.sign * sin(physics.attackProgress.coerceIn(0f, 1f) * Math.PI.toFloat()) * 11f
            WardenState.HEAVY_ATTACK -> physics.facing.sign * sin(physics.attackProgress.coerceIn(0f, 1f) * Math.PI.toFloat()) * 16f
            WardenState.AIR_ATTACK -> physics.facing.sign * sin(physics.attackProgress.coerceIn(0f, 1f) * Math.PI.toFloat()) * 9f
            else -> 0f
        }

        val bodyAlpha = when {
            physics.health.isInvulnerable && physics.state != WardenState.DEATH && physics.hurtTimer <= 0f && ((anim.time * 24f).toInt() % 2 == 0) -> 0.50f
            physics.state == WardenState.DASH -> 0.86f
            else -> 1f
        }
        val colorFilter = when {
            physics.isHurtFlash -> ColorFilter.tint(CrimsonVital.copy(alpha = 0.58f), BlendMode.SrcAtop)
            physics.isChargingHeavy -> ColorFilter.tint(accentTint.copy(alpha = (0.28f + 0.14f * sin(anim.time * 24f))), BlendMode.SrcAtop)
            else -> null
        }

        // Flowing dynamic tattered cloak ribbon behind the extracted hero sprite
        if (physics.state != WardenState.DEATH) {
            drawCloakRibbon(anim)
        }

        translate(left = physics.x + lungeX, top = physics.y + bobY) {
            scale(scaleX = physics.facing.sign * dynScaleX, scaleY = dynScaleY, pivot = Offset.Zero) {
                rotate(degrees = anim.currentLeanDeg + anim.actionSpinDeg, pivot = Offset(0f, -38f)) {
                    drawImage(
                        image = frame,
                        dstOffset = IntOffset((-targetW * 0.48f).roundToInt(), (-targetH).roundToInt()),
                        dstSize = IntSize(targetW.roundToInt().coerceAtLeast(1), targetH.roundToInt().coerceAtLeast(1)),
                        alpha = bodyAlpha,
                        colorFilter = colorFilter,
                        filterQuality = FilterQuality.High,
                    )
                }

                // Dynamic luminous cyan crescent slash arcs on ALL attacks (combo 1/2/3, air, heavy, down)
                if (
                    physics.state == WardenState.ATTACK ||
                    physics.state == WardenState.AIR_ATTACK ||
                    physics.state == WardenState.HEAVY_ATTACK ||
                    physics.state == WardenState.DOWN_ATTACK
                ) {
                    val prog = physics.attackProgress.coerceIn(0f, 1f)
                    val eased = 1f - (1f - prog) * (1f - prog)
                    val arcAlpha = (1f - prog * 0.78f).coerceIn(0f, 1f)
                    val isHeavy = physics.state == WardenState.HEAVY_ATTACK
                    val isDown = physics.state == WardenState.DOWN_ATTACK
                    val slashW = when {
                        isHeavy -> 142
                        isDown -> 104
                        physics.comboStep == 3 -> 124
                        else -> 108
                    }
                    val slashH = if (isHeavy) 96 else if (isDown) 78 else 76
                    val offsetX = if (isDown) -slashW / 2 else -14
                    val offsetY = if (isDown) -28 else -94

                    drawImage(
                        image = sprites.vfxCyanSlash,
                        dstOffset = IntOffset(offsetX, offsetY),
                        dstSize = IntSize(slashW, slashH),
                        alpha = (if (isHeavy) 0.94f else 0.78f) * arcAlpha,
                        colorFilter = if (isHeavy || physics.comboStep == 3) {
                            ColorFilter.tint(accentTint.copy(alpha = 0.36f), BlendMode.SrcAtop)
                        } else null,
                        filterQuality = FilterQuality.High,
                    )

                    // Crisp glowing vector crescent edge for razor-sharp 60 FPS motion blur feel
                    val arcTop = if (isDown) Offset(-44f, -20f) else Offset(-16f, -74f)
                    val arcSize = if (isDown) Size(88f, 64f) else Size(if (isHeavy) 118f else 94f, 76f)
                    val startAng = when {
                        isDown -> 15f
                        physics.comboStep == 2 -> -18f
                        else -> -76f
                    }
                    val sweepAng = when {
                        isDown -> 150f * (0.45f + eased * 0.55f)
                        physics.comboStep == 2 -> -118f * (0.45f + eased * 0.55f)
                        else -> 124f * (0.45f + eased * 0.55f)
                    }
                    drawArc(
                        color = accentTint.copy(alpha = 0.85f * arcAlpha),
                        startAngle = startAng,
                        sweepAngle = sweepAng,
                        useCenter = false,
                        topLeft = arcTop,
                        size = arcSize,
                        style = Stroke(width = (if (isHeavy) 10f else 6.5f) * arcAlpha + 1.5f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.90f * arcAlpha),
                        startAngle = startAng,
                        sweepAngle = sweepAng,
                        useCenter = false,
                        topLeft = arcTop,
                        size = arcSize,
                        style = Stroke(width = 2.8f * arcAlpha + 0.6f, cap = StrokeCap.Round),
                    )
                }

                // Dynamic shimmering parry ward shield arc
                if (physics.state == WardenState.PARRY) {
                    val pulse = 0.72f + 0.28f * sin(anim.time * 24f)
                    drawArc(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.9f), EchoCyan.copy(alpha = 0.8f * pulse), EchoCyan.copy(alpha = 0.35f)),
                        ),
                        startAngle = -68f,
                        sweepAngle = 136f,
                        useCenter = false,
                        topLeft = Offset(-20f, -84f),
                        size = Size(64f, 78f),
                        style = Stroke(width = 4.6f * pulse, cap = StrokeCap.Round),
                    )
                    drawCircle(
                        color = EchoCyan.copy(alpha = 0.28f * pulse),
                        radius = 28f,
                        center = Offset(30f, -45f),
                    )
                }
            }
        }
    }
}

