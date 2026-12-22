package com.example.game.rendering

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import com.example.game.core.RectF2D
import com.example.game.core.SurfaceMaterial
import com.example.game.world.GameWorld
import com.example.game.world.InteractableType
import com.example.game.world.PropType
import com.example.game.world.WorldInteractable
import com.example.game.world.WorldPlatform
import com.example.game.world.WorldProp
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.DeepMoss
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EchoCyanGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MossSage
import kotlin.math.abs
import kotlin.math.sin

/**
 * Renders handcrafted gameplay-plane architecture, moss ledges, hanging vines,
 * glowing braziers, checkpoints, memory fragments, dynamic light pools, and optional debug hitboxes.
 */
object WorldRenderer {

    private val StoneTop = Color(0xFF2D3E52)
    private val StoneBody = Color(0xFF16212E)
    private val StoneDeep = Color(0xFF0C131C)
    private val MortarLine = Color(0xFF0A0F16)
    private val RootDark = Color(0xFF241E19)
    private val RootMid = Color(0xFF3E3328)
    private val RootLight = Color(0xFF5A4A3A)

    fun drawWorld(
        scope: DrawScope,
        world: GameWorld,
        camLeft: Float,
        camRight: Float,
        time: Float,
        showDebugHitboxes: Boolean,
        playerHitbox: RectF2D,
        memoryShiftActive: Boolean = false,
        bossGateOpen: Boolean = false,
        sprites: GameSpriteAtlas? = null,
        openedRuneDoorIds: Set<String> = emptySet(),
    ) {
        val playerX = playerHitbox.centerX
        val playerY = playerHitbox.bottom

        // Gameplay background props (statues, crypt gate, chains, crystals, braziers, reactive grass, sealed boss gate)
        for (prop in world.gameplayProps) {
            if (prop.x < camLeft - 240f || prop.x > camRight + 240f) continue
            scope.drawProp(prop, time, playerX, playerY, bossGateOpen, sprites)
        }

        // Animated dark subterranean mist/water pools in chasm depths
        scope.drawWaterPools(camLeft, camRight, time)

        // Solid, one-way, Memory-Shift, rune-sealed doors, cracked slabs & shortcuts
        for (platform in world.platforms) {
            if (platform.id in openedRuneDoorIds) continue
            if (platform.rect.right < camLeft - 80f || platform.rect.left > camRight + 80f) continue
            scope.drawPlatform(platform, time, memoryShiftActive)
        }

        // Interactables (Checkpoint shrines & Memory Fragments)
        for (item in world.interactables) {
            if (item.x < camLeft - 140f || item.x > camRight + 140f) continue
            scope.drawInteractable(item, time, sprites)
        }

        // Dynamic radial lighting pools around braziers, lanterns & shrines
        for (light in world.lights) {
            if (light.x + light.radius < camLeft || light.x - light.radius > camRight) continue
            val flicker = 0.88f + 0.12f * sin(time * (if (light.isCyan) 2.4f else 6.8f) + light.flickerSeed)
            val tint = if (light.isCyan) EchoCyanGlow else EmberGold
            val alpha = (if (light.isCyan) 0.22f else 0.24f) * light.intensity * flicker
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = alpha), Color.Transparent),
                    center = Offset(light.x, light.y),
                    radius = light.radius * flicker,
                ),
                radius = light.radius * flicker,
                center = Offset(light.x, light.y),
            )
        }

        // Optional debug collision overlay toggled from Settings
        if (showDebugHitboxes) {
            for (platform in world.platforms) {
                val r = platform.rect
                if (r.right < camLeft || r.left > camRight) continue
                scope.drawRect(
                    color = if (platform.isOneWay) EmberGold.copy(alpha = 0.7f) else Color(0xFF4ADE80).copy(alpha = 0.6f),
                    topLeft = Offset(r.left, r.top),
                    size = Size(r.width, r.height),
                    style = Stroke(width = 1.6f),
                )
            }
            scope.drawRect(
                color = EchoCyan,
                topLeft = Offset(playerHitbox.left, playerHitbox.top),
                size = Size(playerHitbox.width, playerHitbox.height),
                style = Stroke(width = 2.0f),
            )
        }
    }

    private fun platformHash(a: Int, b: Int): Float {
        var h = a * 374761393 + b * 668265263
        h = (h xor (h ushr 13)) * 1274126177
        return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
    }

    private fun DrawScope.drawPlatform(platform: WorldPlatform, time: Float, memoryShiftActive: Boolean) {
        val r = platform.rect

        if (platform.isMemoryOnly) {
            drawMemoryPlatform(r, time, memoryShiftActive)
            return
        }

        if (platform.breakableByDownStrike) {
            drawCrackedStoneSlab(r, time)
            return
        }

        if (platform.requiredAbility != null) {
            drawRuneSealedDoor(r, time)
            return
        }

        if (platform.isShortcutGate) {
            drawShortcutGate(r, time)
            return
        }

        val seedBase = (r.left.toInt() * 31 + r.top.toInt() * 17)
        when (platform.material) {
            SurfaceMaterial.ANCIENT_ROOT -> drawRootPlatform(r, platform.isOneWay, seedBase, time)
            SurfaceMaterial.CRYPT_STONE, SurfaceMaterial.MOSSY_ROCK, SurfaceMaterial.RUIN_BRIDGE ->
                drawGothicStonePlatform(r, platform.material, platform.isOneWay, seedBase, time)
        }

        if (platform.isClimbableWall) {
            drawClimbableWallGrooves(r, time)
        }

        // Lush layered moss cushions + glowing pale-cyan moonlit wildflowers (matching menu backdrop!)
        if (platform.hasMoss && r.width >= 56f) {
            var mx = r.left + 8f
            var idx = 0
            while (mx < r.right - 18f) {
                val h = platformHash(seedBase, idx * 7 + 3)
                val seg = 22f + h * 26f
                val endX = (mx + seg).coerceAtMost(r.right - 4f)
                val midX = (mx + endX) * 0.5f
                val drape = 6f + h * 11f
                // Deep shadow base beneath moss lip
                val mossShadow = Path().apply {
                    moveTo(mx - 1f, r.top + 1f)
                    lineTo(endX + 1f, r.top + 1f)
                    quadraticTo(midX + 3f, r.top + drape + 7f, mx - 1f, r.top + 5f)
                    close()
                }
                drawPath(mossShadow, color = Color(0xFF06110E).copy(alpha = 0.72f))
                // Mid deep emerald cushion
                val moss = Path().apply {
                    moveTo(mx, r.top - 1.5f)
                    quadraticTo(midX, r.top - 4.5f, endX, r.top - 1.0f)
                    quadraticTo(endX - seg * 0.25f, r.top + drape + 2f, midX, r.top + drape)
                    quadraticTo(mx + seg * 0.28f, r.top + drape * 0.78f, mx, r.top + 2f)
                    close()
                }
                drawPath(moss, color = if (idx % 2 == 0) DeepMoss else Color(0xFF1D4339))
                // Top pale moonlit moss rim highlight
                drawLine(
                    color = MossSage.copy(alpha = 0.85f),
                    start = Offset(mx + 3f, r.top - 0.5f),
                    end = Offset(endX - 3f, r.top - 0.5f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round,
                )
                // Occasional tiny glowing bioluminescent cyan wildflowers matching menu key art
                if (h > 0.66f && r.width >= 90f) {
                    val fx = midX + (h - 0.8f) * 14f
                    val glowPulse = 0.72f + 0.28f * sin(time * 2.8f + idx * 1.9f)
                    drawLine(
                        color = MossSage,
                        start = Offset(fx, r.top - 1f),
                        end = Offset(fx + (if (idx % 2 == 0) 2f else -2f), r.top - 9f),
                        strokeWidth = 1.4f,
                    )
                    drawCircle(
                        color = EchoCyan.copy(alpha = 0.36f * glowPulse),
                        radius = 7f,
                        center = Offset(fx + (if (idx % 2 == 0) 2f else -2f), r.top - 10f),
                    )
                    drawCircle(
                        color = Color(0xFF9DF2FF),
                        radius = 2.4f,
                        center = Offset(fx + (if (idx % 2 == 0) 2f else -2f), r.top - 10f),
                    )
                }
                mx += seg + 12f + platformHash(seedBase, idx * 13 + 5) * 28f
                idx++
            }
        }

        // Gently swaying hanging vines with tiny leaf pairs & glowing dew tips
        if (platform.hasHangingVines) {
            var vx = r.left + 32f
            var idx = 0
            while (vx < r.right - 26f) {
                val h = platformHash(seedBase + 99, idx)
                val vineLen = 38f + h * 64f
                val sway = sin(time * 1.45f + idx * 1.2f) * (6f + (idx % 3) * 3.5f)
                val ctrlX = vx + sway * 0.55f
                val ctrlY = r.bottom + vineLen * 0.52f
                val endX = vx + sway
                val endY = r.bottom + vineLen
                val vinePath = Path().apply {
                    moveTo(vx, r.bottom - 2f)
                    quadraticTo(ctrlX, ctrlY, endX, endY)
                }
                drawPath(
                    vinePath,
                    color = if (idx % 2 == 0) Color(0xFF17362D).copy(alpha = 0.92f) else DeepMoss.copy(alpha = 0.85f),
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round),
                )
                // Delicate leaf buds along the vine
                for (step in 1..2) {
                    val t = step * 0.36f
                    val lx = (1 - t) * (1 - t) * vx + 2 * (1 - t) * t * ctrlX + t * t * endX
                    val ly = (1 - t) * (1 - t) * (r.bottom - 2f) + 2 * (1 - t) * t * ctrlY + t * t * endY
                    val dir = if ((step + idx) % 2 == 0) 1f else -1f
                    drawOval(
                        color = MossSage.copy(alpha = 0.82f),
                        topLeft = Offset(lx + (if (dir > 0) 0f else -7f), ly - 2.5f),
                        size = Size(7f, 4.5f),
                    )
                }
                drawCircle(
                    color = if (h > 0.58f) EchoCyan.copy(alpha = 0.65f) else MossSage.copy(alpha = 0.85f),
                    radius = if (h > 0.58f) 3.0f else 2.6f,
                    center = Offset(endX, endY),
                )
                vx += 70f + platformHash(seedBase + 17, idx) * 58f
                idx++
            }
        }
    }

    private fun DrawScope.drawMemoryPlatform(r: RectF2D, time: Float, memoryShiftActive: Boolean) {
        val pulse = 0.78f + 0.22f * sin(time * 4.2f)
        val midY = (r.top + r.bottom) * 0.5f
        val tip = (r.height * 0.45f).coerceIn(8f, 16f)
        val bridgePath = Path().apply {
            moveTo(r.left - tip * 0.4f, midY)
            lineTo(r.left + tip * 0.5f, r.top)
            lineTo(r.right - tip * 0.5f, r.top)
            lineTo(r.right + tip * 0.4f, midY)
            lineTo(r.right - tip * 0.5f, r.bottom)
            lineTo(r.left + tip * 0.5f, r.bottom)
            close()
        }
        if (!memoryShiftActive) {
            // Ghostly dormant ethereal rune bridge
            drawPath(bridgePath, color = EchoCyan.copy(alpha = 0.08f * pulse))
            drawPath(bridgePath, color = EchoCyan.copy(alpha = 0.34f * pulse), style = Stroke(width = 1.5f))
            var rx = r.left + 26f
            while (rx < r.right - 20f) {
                val d = Path().apply {
                    moveTo(rx, midY - 4f)
                    lineTo(rx + 4f, midY)
                    lineTo(rx, midY + 4f)
                    lineTo(rx - 4f, midY)
                    close()
                }
                drawPath(d, color = EchoCyan.copy(alpha = 0.32f * pulse), style = Stroke(width = 1.1f))
                rx += 34f
            }
        } else {
            // Solidified gothic crystalline sapphire bridge framed in antique bronze
            drawPath(
                bridgePath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xD827A8D8), EchoCyanDeep.copy(alpha = 0.92f), Color(0xF0081B2F)),
                    startY = r.top,
                    endY = r.bottom,
                ),
            )
            // Specular crystal rim along walkable top
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(r.left + tip * 0.6f, r.top + 1.8f),
                end = Offset(r.right - tip * 0.6f, r.top + 1.8f),
                strokeWidth = 2.8f,
            )
            // Repeating glowing diamond runes etched inside bridge
            var rx = r.left + 28f
            while (rx < r.right - 20f) {
                val d = Path().apply {
                    moveTo(rx, midY - 5f)
                    lineTo(rx + 5f, midY)
                    lineTo(rx, midY + 5f)
                    lineTo(rx - 5f, midY)
                    close()
                }
                drawPath(d, color = Color(0xFFBDF4FF).copy(alpha = 0.55f * pulse))
                rx += 38f
            }
            // Ornate antique-bronze gothic frame + pointed diamond end caps
            drawPath(bridgePath, color = BronzeBorderBright, style = Stroke(width = 2.0f))
            for (fx in listOf(r.left + 2f, r.right - 2f)) {
                val fin = Path().apply {
                    moveTo(fx, midY - 6f)
                    lineTo(fx + 6f, midY)
                    lineTo(fx, midY + 6f)
                    lineTo(fx - 6f, midY)
                    close()
                }
                drawPath(fin, color = EmberGold)
                drawCircle(Color.White, radius = 1.6f, center = Offset(fx, midY))
            }
        }
    }

    private fun DrawScope.drawRootPlatform(r: RectF2D, isOneWay: Boolean, seedBase: Int, time: Float) {
        val w = r.width
        val h = r.height

        if (isOneWay) {
            // Gnarled overhanging ancient root bridge with carved jagged bark bottom silhouette
            val body = Path().apply {
                moveTo(r.left, r.top + 4f)
                quadraticTo(r.left + w * 0.25f, r.top - 2f, r.left + w * 0.5f, r.top + 1f)
                quadraticTo(r.left + w * 0.78f, r.top - 2f, r.right, r.top + 5f)
                lineTo(r.right - 6f, r.bottom - 5f)
                val segs = (w / 36f).toInt().coerceIn(3, 12)
                for (i in segs downTo 1) {
                    val t = i.toFloat() / segs
                    val x = r.left + t * w
                    val jag = if (i % 2 == 0) 6f else -5f * platformHash(seedBase, i)
                    quadraticTo(x - w / (segs * 2f), r.bottom + jag + 4f, x - w / segs, r.bottom - (if (i % 2 == 0) 4f else 0f))
                }
                close()
            }
            drawPath(
                body,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF5D4B38), RootMid, RootDark, Color(0xFF120E0B)),
                    startY = r.top,
                    endY = r.bottom + 8f,
                ),
            )
            // Braided twisted bark strand curves & shadow crevices
            for (s in 0..2) {
                val yBase = r.top + 8f + s * (h * 0.28f)
                val strand = Path().apply {
                    moveTo(r.left + 4f, yBase)
                    var px = r.left + 4f
                    var k = 0
                    while (px < r.right - 16f) {
                        val next = (px + 42f).coerceAtMost(r.right - 4f)
                        val wave = sin(k * 1.4f + s * 2.1f) * 4.5f
                        quadraticTo((px + next) * 0.5f, yBase + wave, next, yBase - wave * 0.35f)
                        px = next
                        k++
                    }
                }
                drawPath(
                    strand,
                    color = when (s) {
                        0 -> Color(0xFF8A755B).copy(alpha = 0.65f)
                        1 -> Color(0xFF15100C).copy(alpha = 0.72f)
                        else -> RootLight.copy(alpha = 0.55f)
                    },
                    style = Stroke(width = if (s == 1) 2.6f else 1.8f, cap = StrokeCap.Round),
                )
            }
            // Faint bioluminescent cyan sap vein threading through the gnarled root
            val sapPulse = 0.45f + 0.35f * sin(time * 2.2f + seedBase * 0.01f)
            val vein = Path().apply {
                moveTo(r.left + w * 0.14f, r.top + h * 0.46f)
                quadraticTo(r.left + w * 0.5f, r.top + h * 0.26f, r.left + w * 0.84f, r.top + h * 0.52f)
            }
            drawPath(vein, color = EchoCyan.copy(alpha = 0.36f * sapPulse), style = Stroke(width = 2.0f, cap = StrokeCap.Round))
            // Moonlit walkable top bark ridge
            drawLine(
                color = Color(0xFFB5A48A).copy(alpha = 0.68f),
                start = Offset(r.left + 4f, r.top + 1.5f),
                end = Offset(r.right - 4f, r.top + 1.5f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round,
            )
            // Fibrous drooping root tendrils under thin root bridges
            val rootDrops = (w / 62f).toInt().coerceIn(2, 6)
            for (i in 0 until rootDrops) {
                val dx = r.left + 26f + i * ((w - 52f) / (rootDrops - 1).coerceAtLeast(1))
                val dropLen = 10f + platformHash(seedBase + 5, i) * 16f
                drawLine(
                    color = RootDark,
                    start = Offset(dx, r.bottom - 3f),
                    end = Offset(dx + (if (i % 2 == 0) 5f else -5f), r.bottom + dropLen),
                    strokeWidth = 2.8f,
                    cap = StrokeCap.Round,
                )
            }
        } else {
            // Solid massive Ancient Root floor (boss arena floor & deep ground!)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF47392B), RootDark, Color(0xFF0E0B09), AbyssBlack),
                    startY = r.top,
                    endY = (r.top + 260f).coerceAtMost(r.bottom),
                ),
                topLeft = Offset(r.left, r.top),
                size = Size(w, h),
            )
            // Massive interwoven horizontal root logs + bark ridges across the floor
            var rx = r.left - 10f
            var idx = 0
            while (rx < r.right + 10f) {
                val span = 88f + platformHash(seedBase, idx) * 68f
                val archH = 14f + platformHash(seedBase + 2, idx) * 14f
                val ry = r.top + 24f + (idx % 3) * 18f
                val rootCurve = Path().apply {
                    moveTo(rx, ry + archH)
                    quadraticTo(rx + span * 0.5f, ry - archH * 0.6f, rx + span, ry + archH * 0.8f)
                }
                drawPath(rootCurve, color = Color(0xFF140F0B), style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawPath(rootCurve, color = RootMid.copy(alpha = 0.82f), style = Stroke(width = 10f, cap = StrokeCap.Round))
                drawPath(rootCurve, color = Color(0xFF75614B).copy(alpha = 0.45f), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
                rx += span * 0.78f
                idx++
            }
            // Subtle glowing cyan sap fissures along floor edge
            val sapPulse = 0.45f + 0.35f * sin(time * 1.8f)
            var vx = r.left + 80f
            while (vx < r.right - 80f) {
                drawLine(
                    color = EchoCyan.copy(alpha = 0.25f * sapPulse),
                    start = Offset(vx, r.top + 6f),
                    end = Offset(vx + 22f, r.top + 26f),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round,
                )
                vx += 190f
            }
            // Crisp walkable moonlit root ledge edge
            drawLine(
                color = Color(0xFFACA08A).copy(alpha = 0.65f),
                start = Offset(r.left, r.top + 1.5f),
                end = Offset(r.right, r.top + 1.5f),
                strokeWidth = 3.0f,
            )
            drawLine(
                color = AbyssBlack.copy(alpha = 0.65f),
                start = Offset(r.left, r.top + 5f),
                end = Offset(r.right, r.top + 5f),
                strokeWidth = 3.5f,
            )
        }
    }

    private fun DrawScope.drawGothicStonePlatform(
        r: RectF2D,
        material: SurfaceMaterial,
        isOneWay: Boolean,
        seedBase: Int,
        time: Float,
    ) {
        val w = r.width
        val h = r.height
        val baseTop = when (material) {
            SurfaceMaterial.RUIN_BRIDGE -> Color(0xFF394F66)
            SurfaceMaterial.MOSSY_ROCK -> Color(0xFF283E44)
            else -> StoneTop
        }
        val baseMid = when (material) {
            SurfaceMaterial.RUIN_BRIDGE -> Color(0xFF1E2B3B)
            SurfaceMaterial.MOSSY_ROCK -> Color(0xFF15242A)
            else -> StoneBody
        }
        val rimTint = when (material) {
            SurfaceMaterial.RUIN_BRIDGE -> Color(0xFFB3D5EE)
            SurfaceMaterial.MOSSY_ROCK -> Color(0xFF8EC5C0)
            else -> Color(0xFF9AC2E2)
        }

        if (isOneWay) {
            // Chiseled gothic floating ledge with tapered stone underside & carved corbel brackets
            val corbelDrop = (h * 0.42f).coerceIn(8f, 18f)
            val bodyPath = Path().apply {
                moveTo(r.left - 3f, r.top)
                lineTo(r.right + 3f, r.top)
                lineTo(r.right + 3f, r.top + 12f)
                lineTo(r.right - 2f, r.top + 16f)
                lineTo(r.right - 10f, r.bottom - 2f)
                // Tapered gothic rock teeth along underside
                val teeth = (w / 46f).toInt().coerceIn(2, 9)
                for (i in teeth downTo 1) {
                    val xRight = r.left + 10f + (w - 20f) * (i.toFloat() / teeth)
                    val xLeft = r.left + 10f + (w - 20f) * ((i - 1).toFloat() / teeth)
                    val midX = (xLeft + xRight) * 0.5f
                    val drop = corbelDrop * (0.45f + platformHash(seedBase, i) * 0.65f)
                    lineTo(midX, r.bottom + drop)
                    lineTo(xLeft, r.bottom - 2f)
                }
                lineTo(r.left + 2f, r.top + 16f)
                lineTo(r.left - 3f, r.top + 12f)
                close()
            }
            // Drop shadow under overhanging ledge
            drawPath(
                bodyPath,
                color = AbyssBlack.copy(alpha = 0.55f),
                style = Stroke(width = 6f),
            )
            drawPath(
                bodyPath,
                brush = Brush.verticalGradient(
                    colors = listOf(baseTop, baseMid, StoneDeep, AbyssBlack),
                    startY = r.top,
                    endY = r.bottom + corbelDrop,
                ),
            )
            // Carved stone corbel brackets under left & right edges for structural gothic weight
            val brackets = listOf(r.left + 18f, r.right - 18f)
            for (bx in brackets) {
                val corbel = Path().apply {
                    moveTo(bx - 10f, r.top + 13f)
                    lineTo(bx + 10f, r.top + 13f)
                    lineTo(bx + 6f, r.bottom + 4f)
                    lineTo(bx, r.bottom + 11f)
                    lineTo(bx - 6f, r.bottom + 4f)
                    close()
                }
                drawPath(corbel, color = baseTop.copy(alpha = 0.90f))
                drawPath(corbel, color = MortarLine, style = Stroke(width = 1.6f))
            }
            // Antique-bronze rivet studs on ruin bridges & crypt ledges
            if (material == SurfaceMaterial.RUIN_BRIDGE || material == SurfaceMaterial.CRYPT_STONE) {
                var sx = r.left + 32f
                while (sx < r.right - 24f) {
                    val ry = r.top + 18f
                    val d = Path().apply {
                        moveTo(sx, ry - 3f)
                        lineTo(sx + 3f, ry)
                        lineTo(sx, ry + 3f)
                        lineTo(sx - 3f, ry)
                        close()
                    }
                    drawPath(d, color = BronzeBorderBright.copy(alpha = 0.72f))
                    sx += 62f
                }
            }
        } else {
            // Solid ground chunk / tower pier with deep gothic masonry & architectural arches
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(baseTop, baseMid, StoneDeep, AbyssBlack),
                    startY = r.top,
                    endY = (r.top + 260f).coerceAtMost(r.bottom),
                ),
                topLeft = Offset(r.left, r.top),
                size = Size(w, h),
            )

            // Beveled individual ashlar stone courses with deterministic per-block shading
            val rowH = 30f
            val blockW = 58f
            val maxY = (r.top + 220f).coerceAtMost(r.bottom)
            var row = 0
            var my = r.top + 14f
            while (my < maxY) {
                val xOffset = if (row % 2 == 0) 0f else blockW * 0.5f
                var mx = r.left - xOffset
                var col = 0
                while (mx < r.right) {
                    val bxL = mx.coerceAtLeast(r.left)
                    val bxR = (mx + blockW).coerceAtMost(r.right)
                    val byB = (my + rowH).coerceAtMost(maxY)
                    val bw = bxR - bxL
                    val bh = byB - my
                    if (bw > 6f && bh > 6f) {
                        val shade = (platformHash(seedBase + col * 11, row * 23) - 0.5f) * 0.16f
                        val blockColor = Color(
                            red = (baseMid.red + shade * 0.45f).coerceIn(0f, 1f),
                            green = (baseMid.green + shade * 0.55f).coerceIn(0f, 1f),
                            blue = (baseMid.blue + shade * 0.75f).coerceIn(0f, 1f),
                            alpha = 0.96f,
                        )
                        drawRect(
                            color = blockColor,
                            topLeft = Offset(bxL + 1.5f, my + 1.5f),
                            size = Size(bw - 3f, bh - 3f),
                        )
                        // Subtle top-edge specular stone bevel inside each block
                        drawLine(
                            color = rimTint.copy(alpha = 0.14f + (shade + 0.08f) * 0.5f),
                            start = Offset(bxL + 3f, my + 2.5f),
                            end = Offset(bxR - 3f, my + 2.5f),
                            strokeWidth = 1.4f,
                        )
                        // Mortar recess
                        drawRect(
                            color = MortarLine.copy(alpha = 0.78f),
                            topLeft = Offset(bxL, my),
                            size = Size(bw, bh),
                            style = Stroke(width = 2.0f),
                        )
                        // Occasional glowing pale-cyan hairline rune crack inside stone
                        if (platformHash(seedBase + col * 5, row * 19) > 0.86f && row < 4) {
                            val cx = bxL + bw * 0.5f
                            val runePulse = 0.35f + 0.35f * sin(time * 2.1f + col + row)
                            drawLine(
                                color = EchoCyan.copy(alpha = 0.45f * runePulse),
                                start = Offset(cx, my + 6f),
                                end = Offset(cx + 4f, my + bh - 6f),
                                strokeWidth = 1.5f,
                            )
                        }
                    }
                    mx += blockW
                    col++
                }
                my += rowH
                row++
            }

            // Recessed gothic blind arches under wide stone ground & ruin bridges
            if (w >= 220f && h >= 140f) {
                val archSpacing = 128f
                var ax = r.left + 64f
                while (ax < r.right - 64f) {
                    val archTop = r.top + 56f
                    val archW = 46f
                    val archH = (h - 76f).coerceIn(60f, 118f)
                    val archPath = Path().apply {
                        moveTo(ax - archW * 0.5f, archTop + archH)
                        lineTo(ax - archW * 0.5f, archTop + archH * 0.45f)
                        quadraticTo(ax, archTop - 12f, ax + archW * 0.5f, archTop + archH * 0.45f)
                        lineTo(ax + archW * 0.5f, archTop + archH)
                        close()
                    }
                    drawPath(archPath, color = AbyssBlack.copy(alpha = 0.54f))
                    drawPath(archPath, color = BronzeBorder.copy(alpha = 0.32f), style = Stroke(width = 1.8f))
                    drawPath(
                        Path().apply {
                            moveTo(ax - archW * 0.5f - 4f, archTop + archH)
                            lineTo(ax - archW * 0.5f - 4f, archTop + archH * 0.42f)
                            quadraticTo(ax, archTop - 18f, ax + archW * 0.5f + 4f, archTop + archH * 0.42f)
                            lineTo(ax + archW * 0.5f + 4f, archTop + archH)
                        },
                        color = rimTint.copy(alpha = 0.22f),
                        style = Stroke(width = 2.0f),
                    )
                    ax += archSpacing
                }
            }
        }

        // Overhanging carved top flagstone cornice (gives EVERY platform unmistakable silhouette & grounding!)
        val corniceH = 13f
        drawRect(
            color = AbyssBlack.copy(alpha = 0.62f),
            topLeft = Offset(r.left - 2f, r.top + corniceH),
            size = Size(w + 4f, 5f),
        )
        var sx = r.left - 2f
        var sIdx = 0
        while (sx < r.right + 2f) {
            val slabW = (34f + platformHash(seedBase + 3, sIdx) * 28f).coerceAtMost(r.right + 2f - sx)
            val shade = (platformHash(seedBase + 7, sIdx) - 0.5f) * 0.14f
            val slabCol = Color(
                red = (baseTop.red + shade * 0.4f).coerceIn(0f, 1f),
                green = (baseTop.green + shade * 0.5f).coerceIn(0f, 1f),
                blue = (baseTop.blue + shade * 0.7f).coerceIn(0f, 1f),
                alpha = 1f,
            )
            drawRoundRect(
                color = slabCol,
                topLeft = Offset(sx + 1f, r.top),
                size = Size((slabW - 2f).coerceAtLeast(4f), corniceH),
                cornerRadius = CornerRadius(2.5f, 2.5f),
            )
            drawRoundRect(
                color = MortarLine.copy(alpha = 0.72f),
                topLeft = Offset(sx + 1f, r.top),
                size = Size((slabW - 2f).coerceAtLeast(4f), corniceH),
                cornerRadius = CornerRadius(2.5f, 2.5f),
                style = Stroke(width = 1.2f),
            )
            // Crisp moonlight rim highlight across top of each stone slab
            drawLine(
                color = rimTint.copy(alpha = if (isOneWay) 0.85f else 0.65f),
                start = Offset(sx + 3f, r.top + 1.6f),
                end = Offset(sx + slabW - 3f, r.top + 1.6f),
                strokeWidth = if (isOneWay) 2.8f else 2.4f,
                cap = StrokeCap.Round,
            )
            sx += slabW
            sIdx++
        }
        // Subtle antique-bronze trim line under cornice on Ruin Bridges
        if (material == SurfaceMaterial.RUIN_BRIDGE) {
            drawLine(
                color = BronzeBorderBright.copy(alpha = 0.55f),
                start = Offset(r.left, r.top + corniceH - 1f),
                end = Offset(r.right, r.top + corniceH - 1f),
                strokeWidth = 1.4f,
            )
        }
        // Soft moonlit cyan top atmosphere bloom for instant platform legibility
        drawLine(
            color = EchoCyan.copy(alpha = if (isOneWay) 0.24f else 0.14f),
            start = Offset(r.left + 4f, r.top + 3.8f),
            end = Offset(r.right - 4f, r.top + 3.8f),
            strokeWidth = 1.8f,
        )
    }

    private fun DrawScope.drawInteractable(item: WorldInteractable, time: Float, sprites: GameSpriteAtlas?) {
        val pulse = 0.84f + 0.16f * sin(time * 3.4f)
        when (item.type) {
            InteractableType.SHRINE_CHECKPOINT -> {
                val base = Offset(item.x, item.y)
                if (sprites != null) {
                    val bmp = sprites.propCrystal
                    val h = 110f
                    val w = h * (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                    if (item.activated) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(EchoCyan.copy(alpha = 0.45f * pulse), Color.Transparent),
                                center = Offset(base.x, base.y - 60f),
                                radius = 56f * pulse,
                            ),
                            radius = 56f * pulse,
                            center = Offset(base.x, base.y - 60f),
                        )
                    }
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((base.x - w / 2f).roundToInt(), (base.y - h).roundToInt()),
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                        alpha = if (item.activated) 1f else 0.72f,
                        colorFilter = if (!item.activated) ColorFilter.tint(Color(0x88384A5E), BlendMode.SrcAtop) else null,
                        filterQuality = FilterQuality.High,
                    )
                    return
                }
                // Stepped stone pedestal
                drawRoundRect(
                    color = Color(0xFF1F2D3D),
                    topLeft = Offset(base.x - 28f, base.y - 12f),
                    size = Size(56f, 12f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                // Runic monolith
                val obelisk = Path().apply {
                    moveTo(base.x - 16f, base.y - 12f)
                    lineTo(base.x - 11f, base.y - 82f)
                    lineTo(base.x, base.y - 102f)
                    lineTo(base.x + 11f, base.y - 82f)
                    lineTo(base.x + 16f, base.y - 12f)
                    close()
                }
                drawPath(obelisk, color = Color(0xFF283A4E))
                drawPath(obelisk, color = Color(0xFF476078), style = Stroke(width = 1.6f))
                // Glowing Echo rune diamond
                val runeColor = if (item.activated) EchoCyan else Color(0xFF56748A)
                val rune = Path().apply {
                    moveTo(base.x, base.y - 78f)
                    lineTo(base.x + 7f, base.y - 62f)
                    lineTo(base.x, base.y - 46f)
                    lineTo(base.x - 7f, base.y - 62f)
                    close()
                }
                if (item.activated) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(EchoCyan.copy(alpha = 0.45f * pulse), Color.Transparent),
                            center = Offset(base.x, base.y - 62f),
                            radius = 38f * pulse,
                        ),
                        radius = 38f * pulse,
                        center = Offset(base.x, base.y - 62f),
                    )
                }
                drawPath(rune, color = if (item.activated) EchoCyanDeep else AbyssBlack)
                drawPath(rune, color = runeColor, style = Stroke(width = 2.0f))
            }

            InteractableType.MEMORY_FRAGMENT -> {
                if (item.activated) return
                val bob = sin(time * 2.8f) * 8f
                val center = Offset(item.x, item.y - 48f + bob)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EchoCyan.copy(alpha = 0.55f * pulse), Color.Transparent),
                        center = center,
                        radius = 44f * pulse,
                    ),
                    radius = 44f * pulse,
                    center = center,
                )
                if (sprites != null) {
                    val bmp = sprites.vfxSoulFlame
                    val h = 52f * (0.94f + 0.08f * pulse)
                    val w = h * (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((center.x - w / 2f).roundToInt(), (center.y - h / 2f).roundToInt()),
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                        filterQuality = FilterQuality.High,
                    )
                    return
                }
                drawCircle(
                    color = EchoCyan.copy(alpha = 0.45f),
                    radius = 22f + sin(time * 4f) * 3f,
                    center = center,
                    style = Stroke(width = 1.4f),
                )
                val shard = Path().apply {
                    moveTo(center.x, center.y - 18f)
                    lineTo(center.x + 11f, center.y)
                    lineTo(center.x, center.y + 18f)
                    lineTo(center.x - 11f, center.y)
                    close()
                }
                drawPath(shard, color = EchoCyan.copy(alpha = 0.92f))
                drawPath(
                    Path().apply {
                        moveTo(center.x, center.y - 12f)
                        lineTo(center.x + 5f, center.y)
                        lineTo(center.x, center.y + 12f)
                        lineTo(center.x - 5f, center.y)
                        close()
                    },
                    color = Color.White.copy(alpha = 0.9f),
                )
            }

            InteractableType.RELIC_CHEST -> {
                val baseX = item.x
                val baseY = item.y
                if (!item.activated) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(EmberGold.copy(alpha = 0.34f * pulse), Color.Transparent),
                            center = Offset(baseX, baseY - 22f),
                            radius = 46f * pulse,
                        ),
                        radius = 46f * pulse,
                        center = Offset(baseX, baseY - 22f),
                    )
                }
                if (sprites != null) {
                    val bmp = sprites.propChest
                    val h = 46f
                    val w = h * (bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset((baseX - w / 2f).roundToInt(), (baseY - h).roundToInt()),
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                        alpha = if (item.activated) 0.58f else 1f,
                        filterQuality = FilterQuality.High,
                    )
                    return
                }
                // Chest base
                drawRoundRect(
                    color = Color(0xFF282018),
                    topLeft = Offset(baseX - 22f, baseY - 22f),
                    size = Size(44f, 22f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawRoundRect(
                    color = Color(0xFF8F6C3E),
                    topLeft = Offset(baseX - 22f, baseY - 22f),
                    size = Size(44f, 22f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.0f),
                )
                // Lid (closed vs tilted open)
                if (!item.activated) {
                    drawRoundRect(
                        color = Color(0xFF3A2D20),
                        topLeft = Offset(baseX - 24f, baseY - 32f),
                        size = Size(48f, 12f),
                        cornerRadius = CornerRadius(5f, 5f),
                    )
                    drawRoundRect(
                        color = EmberGold,
                        topLeft = Offset(baseX - 5f, baseY - 26f),
                        size = Size(10f, 9f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                } else {
                    drawLine(
                        color = Color(0xFF5D462F),
                        start = Offset(baseX - 22f, baseY - 22f),
                        end = Offset(baseX - 30f, baseY - 38f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            InteractableType.ABILITY_ALTAR -> {
                val baseX = item.x
                val baseY = item.y
                drawRoundRect(
                    color = Color(0xFF182433),
                    topLeft = Offset(baseX - 28f, baseY - 20f),
                    size = Size(56f, 20f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawRoundRect(
                    color = EmberGold.copy(alpha = if (item.activated) 0.42f else 0.92f),
                    topLeft = Offset(baseX - 28f, baseY - 20f),
                    size = Size(56f, 20f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.0f),
                )
                drawRoundRect(
                    color = Color(0xFF223346),
                    topLeft = Offset(baseX - 18f, baseY - 38f),
                    size = Size(36f, 18f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                if (!item.activated) {
                    val bob = sin(time * 2.9f) * 7f
                    val orb = Offset(baseX, baseY - 72f + bob)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(EchoCyan.copy(alpha = 0.56f * pulse), EchoCyanDeep.copy(alpha = 0.24f), Color.Transparent),
                            center = orb,
                            radius = 56f * pulse,
                        ),
                        radius = 56f * pulse,
                        center = orb,
                    )
                    // Ornate golden circular medallion matching reference icons
                    drawCircle(color = Color(0xFF0A1624), radius = 21f, center = orb)
                    drawCircle(color = EmberGold, radius = 21f, center = orb, style = Stroke(width = 3.0f))
                    drawCircle(color = EchoCyanGlow.copy(alpha = 0.85f), radius = 16f, center = orb, style = Stroke(width = 1.6f))
                    // Glowing cyan corner diamonds
                    val off = 21f
                    listOf(
                        Offset(orb.x, orb.y - off),
                        Offset(orb.x, orb.y + off),
                        Offset(orb.x - off, orb.y),
                        Offset(orb.x + off, orb.y),
                    ).forEach { pt ->
                        val cd = Path().apply {
                            moveTo(pt.x, pt.y - 4.5f)
                            lineTo(pt.x + 4.5f, pt.y)
                            lineTo(pt.x, pt.y + 4.5f)
                            lineTo(pt.x - 4.5f, pt.y)
                            close()
                        }
                        drawPath(cd, color = EchoCyan)
                    }
                    // Inner radiant cyan star glyph
                    val star = Path().apply {
                        moveTo(orb.x, orb.y - 10f)
                        lineTo(orb.x + 3.5f, orb.y - 3.5f)
                        lineTo(orb.x + 10f, orb.y)
                        lineTo(orb.x + 3.5f, orb.y + 3.5f)
                        lineTo(orb.x, orb.y + 10f)
                        lineTo(orb.x - 3.5f, orb.y + 3.5f)
                        lineTo(orb.x - 10f, orb.y)
                        lineTo(orb.x - 3.5f, orb.y - 3.5f)
                        close()
                    }
                    drawPath(star, color = Color(0xFFD6FAFF))
                }
            }
        }
    }

    private fun DrawScope.drawWaterPools(camLeft: Float, camRight: Float, time: Float) {
        // Shimmering subterranean pool inside Galeria Subterrânea and deep chasms
        val poolTop = 1004f
        if (camRight >= 1520f && camLeft <= 2080f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E3342).copy(alpha = 0.65f), AbyssBlack.copy(alpha = 0.92f)),
                    startY = poolTop,
                    endY = poolTop + 80f,
                ),
                topLeft = Offset(1540f, poolTop),
                size = Size(520f, 80f),
            )
            for (i in 0..5) {
                val wx = 1580f + i * 82f + sin(time * 1.4f + i) * 14f
                drawLine(
                    color = EchoCyan.copy(alpha = 0.34f),
                    start = Offset(wx, poolTop + 6f + (i % 2) * 5f),
                    end = Offset(wx + 34f, poolTop + 6f + (i % 2) * 5f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round,
                )
            }
        }
        // Sunken mist-water shimmering beneath Ruínas bridge chasm
        if (camRight >= 2700f && camLeft <= 3320f) {
            val chasmY = 985f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF102A3A).copy(alpha = 0.48f), AbyssBlack.copy(alpha = 0.9f)),
                    startY = chasmY,
                    endY = chasmY + 120f,
                ),
                topLeft = Offset(2700f, chasmY),
                size = Size(640f, 120f),
            )
        }
    }

    private fun DrawScope.drawProp(prop: WorldProp, time: Float, playerX: Float, playerY: Float, bossGateOpen: Boolean, sprites: GameSpriteAtlas?) {
        translate(left = prop.x, top = prop.y) {
            val s = prop.scale
            when (prop.type) {
                PropType.CRYPT_GATE -> {
                    val archW = 140f * s
                    val archH = 220f * s
                    val frame = Path().apply {
                        moveTo(-archW * 0.5f, 0f)
                        lineTo(-archW * 0.5f, -archH * 0.62f)
                        quadraticTo(0f, -archH * 1.12f, archW * 0.5f, -archH * 0.62f)
                        lineTo(archW * 0.5f, 0f)
                        close()
                    }
                    drawPath(frame, color = Color(0xFF0A0F16))
                    drawPath(frame, color = Color(0xFF283A4C), style = Stroke(width = 14f * s))
                    drawCircle(color = EchoCyan.copy(alpha = 0.5f), radius = 3.5f * s, center = Offset(0f, -archH * 0.85f))
                }

                PropType.BOSS_GATE_SEALED -> {
                    // Monumental Sanctum archway: sealed with roots before victory, parted & purified afterward!
                    val w = 210f * s
                    val h = 290f * s
                    val arch = Path().apply {
                        moveTo(-w * 0.5f, 0f)
                        lineTo(-w * 0.5f, -h * 0.68f)
                        quadraticTo(0f, -h * 1.15f, w * 0.5f, -h * 0.68f)
                        lineTo(w * 0.5f, 0f)
                        close()
                    }
                    drawPath(arch, color = if (bossGateOpen) Color(0xFF0A1D20) else Color(0xFF070C12))
                    drawPath(arch, color = if (bossGateOpen) Color(0xFF3E6663) else Color(0xFF2E4054), style = Stroke(width = 20f * s))
                    val sealPulse = 0.65f + 0.35f * sin(time * 2.2f)
                    if (!bossGateOpen) {
                        val rootCol = Color(0xFF2C231B)
                        drawLine(rootCol, Offset(-w * 0.52f, -40f * s), Offset(w * 0.45f, -195f * s), strokeWidth = 14f * s, cap = StrokeCap.Round)
                        drawLine(rootCol, Offset(w * 0.52f, -55f * s), Offset(-w * 0.44f, -210f * s), strokeWidth = 12f * s, cap = StrokeCap.Round)
                        drawLine(Color(0xFF423528), Offset(-w * 0.46f, -120f * s), Offset(w * 0.48f, -105f * s), strokeWidth = 9f * s, cap = StrokeCap.Round)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(EchoCyan.copy(alpha = 0.42f * sealPulse), Color.Transparent),
                                center = Offset(0f, -128f * s),
                                radius = 52f * s,
                            ),
                            radius = 52f * s,
                            center = Offset(0f, -128f * s),
                        )
                        drawCircle(EchoCyan.copy(alpha = 0.72f * sealPulse), radius = 18f * s, center = Offset(0f, -128f * s), style = Stroke(width = 2.4f))
                        drawCircle(EmberGold.copy(alpha = 0.85f * sealPulse), radius = 5.5f * s, center = Offset(0f, -128f * s))
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF6EE7B7).copy(alpha = 0.28f * sealPulse), Color.Transparent),
                                center = Offset(0f, -165f * s),
                                radius = 64f * s,
                            ),
                            radius = 64f * s,
                            center = Offset(0f, -165f * s),
                        )
                        drawCircle(Color(0xFF6EE7B7).copy(alpha = 0.72f * sealPulse), radius = 12f * s, center = Offset(0f, -225f * s), style = Stroke(width = 2f))
                    }
                }

                PropType.IRON_CHAIN -> {
                    val links = (6 * s).toInt().coerceIn(4, 14)
                    val sway = sin(time * 1.15f + prop.x * 0.04f) * 8f
                    for (i in 0 until links) {
                        val t = i.toFloat() / links
                        val cx = sway * t * t
                        val cy = i * 18f
                        drawOval(
                            color = Color(0xFF394452),
                            topLeft = Offset(cx - 4.5f, cy),
                            size = Size(9f, 16f),
                            style = Stroke(width = 2.6f),
                        )
                    }
                }

                PropType.HANGING_LANTERN -> {
                    val len = 58f * s
                    val sway = sin(time * 1.6f + prop.x * 0.05f) * 7f
                    val glow = 0.8f + 0.2f * sin(time * 5.2f + prop.x * 0.1f)
                    if (sprites != null) {
                        drawLine(Color(0xFF2B3540), Offset.Zero, Offset(sway, len * 0.45f), strokeWidth = 2.2f)
                        val lh = 56f * s
                        val lw = lh * (sprites.propLantern.width.toFloat() / sprites.propLantern.height.toFloat().coerceAtLeast(1f))
                        drawCircle(EmberGold.copy(alpha = 0.26f * glow), radius = 34f * s, center = Offset(sway, len * 0.45f + lh * 0.58f))
                        drawImage(
                            image = sprites.propLantern,
                            dstOffset = IntOffset((sway - lw / 2f).roundToInt(), (len * 0.35f).roundToInt()),
                            dstSize = IntSize(lw.roundToInt(), lh.roundToInt()),
                            filterQuality = FilterQuality.High,
                        )
                        return@translate
                    }
                    drawLine(Color(0xFF2B3540), Offset.Zero, Offset(sway, len), strokeWidth = 2.2f)
                    val lx = sway
                    val ly = len + 8f
                    drawRoundRect(
                        color = Color(0xFF1F2730),
                        topLeft = Offset(lx - 7f, ly - 9f),
                        size = Size(14f, 18f),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                    drawCircle(EmberGold.copy(alpha = 0.9f * glow), radius = 4.6f, center = Offset(lx, ly))
                    drawCircle(EmberGold.copy(alpha = 0.22f * glow), radius = 28f, center = Offset(lx, ly))
                }

                PropType.GLOW_MUSHROOM -> {
                    val pulse = 0.78f + 0.22f * sin(time * 2.6f + prop.x * 0.09f)
                    if (sprites != null) {
                        val mh = 44f * s
                        val mw = mh * (sprites.propMushrooms.width.toFloat() / sprites.propMushrooms.height.toFloat().coerceAtLeast(1f))
                        drawCircle(EchoCyan.copy(alpha = 0.20f * pulse), radius = 34f * s, center = Offset(0f, -mh * 0.5f))
                        drawImage(
                            image = sprites.propMushrooms,
                            dstOffset = IntOffset((-mw / 2f).roundToInt(), (-mh).roundToInt()),
                            dstSize = IntSize(mw.roundToInt(), mh.roundToInt()),
                            filterQuality = FilterQuality.High,
                        )
                        return@translate
                    }
                    val glowCol = Color(0xFF6EE7B7)
                    for ((ox, h, capW) in listOf(Triple(-10f * s, 18f * s, 13f * s), Triple(2f * s, 28f * s, 18f * s), Triple(13f * s, 14f * s, 10f * s))) {
                        drawLine(Color(0xFF2B413A), Offset(ox, 0f), Offset(ox, -h), strokeWidth = 3.2f * s, cap = StrokeCap.Round)
                        drawOval(glowCol.copy(alpha = 0.22f * pulse), topLeft = Offset(ox - capW * 0.9f, -h - capW * 0.7f), size = Size(capW * 1.8f, capW * 1.1f))
                        drawOval(glowCol.copy(alpha = 0.88f * pulse), topLeft = Offset(ox - capW * 0.5f, -h - capW * 0.35f), size = Size(capW, capW * 0.58f))
                    }
                }

                PropType.CRYSTAL_CLUSTER -> {
                    val pulse = 0.75f + 0.25f * sin(time * 2.1f + prop.x * 0.07f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(EchoCyan.copy(alpha = 0.26f * pulse), Color.Transparent),
                            center = Offset(0f, -22f * s),
                            radius = 58f * s,
                        ),
                        radius = 58f * s,
                        center = Offset(0f, -22f * s),
                    )
                    if (sprites != null) {
                        val ch = 64f * s
                        val cw = ch * (sprites.propCrystal.width.toFloat() / sprites.propCrystal.height.toFloat().coerceAtLeast(1f))
                        drawImage(
                            image = sprites.propCrystal,
                            dstOffset = IntOffset((-cw / 2f).roundToInt(), (-ch).roundToInt()),
                            dstSize = IntSize(cw.roundToInt(), ch.roundToInt()),
                            filterQuality = FilterQuality.High,
                        )
                        return@translate
                    }
                    val shards = listOf(
                        Triple(-14f * s, 26f * s, -0.35f),
                        Triple(0f, 44f * s, 0.05f),
                        Triple(14f * s, 30f * s, 0.38f),
                    )
                    for ((ox, h, tilt) in shards) {
                        val path = Path().apply {
                            moveTo(ox - 6f * s, 0f)
                            lineTo(ox + tilt * 24f * s, -h)
                            lineTo(ox + 6f * s, 0f)
                            close()
                        }
                        drawPath(path, color = EchoCyanDeep.copy(alpha = 0.9f))
                        drawPath(path, color = EchoCyan.copy(alpha = 0.85f * pulse), style = Stroke(width = 1.6f))
                    }
                }

                PropType.GRASS_TUFT -> {
                    // Reactive wind-swept grass that bends gently when The Warden walks through!
                    val dx = playerX - prop.x
                    val dy = abs((playerY - 12f) - prop.y)
                    val push = if (abs(dx) < 38f && dy < 44f) {
                        (if (dx >= 0f) -14f else 14f) * (1f - abs(dx) / 38f)
                    } else 0f
                    val wind = sin(time * 2.6f + prop.x * 0.06f) * 5f + push
                    for (i in -2..2) {
                        val bx = i * 5.5f * s
                        val bh = (18f + ((abs(i) + 1) % 3) * 7f) * s
                        val blade = Path().apply {
                            moveTo(bx, 0f)
                            quadraticTo(bx + wind * 0.55f, -bh * 0.6f, bx + wind + i * 2.2f, -bh)
                        }
                        drawPath(
                            blade,
                            color = if (i % 2 == 0) MossSage else DeepMoss,
                            style = Stroke(width = 2.6f, cap = StrokeCap.Round),
                        )
                    }
                }

                PropType.CARVED_RUNESTONE -> {
                    val stone = Path().apply {
                        moveTo(-16f * s, 0f)
                        lineTo(-14f * s, -54f * s)
                        lineTo(0f, -68f * s)
                        lineTo(14f * s, -52f * s)
                        lineTo(16f * s, 0f)
                        close()
                    }
                    drawPath(stone, color = Color(0xFF1F2E3D))
                    drawPath(stone, color = Color(0xFF3E556B), style = Stroke(width = 1.6f))
                    val glow = 0.55f + 0.45f * sin(time * 1.9f + prop.x * 0.03f)
                    drawLine(EchoCyan.copy(alpha = 0.72f * glow), Offset(0f, -50f * s), Offset(0f, -20f * s), strokeWidth = 2.0f)
                    drawLine(EchoCyan.copy(alpha = 0.65f * glow), Offset(-6f * s, -38f * s), Offset(6f * s, -32f * s), strokeWidth = 1.6f)
                }

                PropType.BRAZIER -> {
                    drawLine(color = Color(0xFF1F2730), start = Offset(-12f * s, 0f), end = Offset(-6f * s, -48f * s), strokeWidth = 4f * s)
                    drawLine(color = Color(0xFF1F2730), start = Offset(12f * s, 0f), end = Offset(6f * s, -48f * s), strokeWidth = 4f * s)
                    drawRoundRect(
                        color = Color(0xFF2B3540),
                        topLeft = Offset(-18f * s, -60f * s),
                        size = Size(36f * s, 14f * s),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    val flick = sin(time * 9.5f + prop.x * 0.05f) * 3.5f * s
                    val flame = Path().apply {
                        moveTo(-11f * s, -59f * s)
                        quadraticTo(-4f * s, -82f * s + flick, flick * 0.4f, -92f * s + abs(flick) * 0.6f)
                        quadraticTo(10f * s, -78f * s - flick * 0.4f, 11f * s, -59f * s)
                        close()
                    }
                    drawPath(flame, color = Color(0xFFD97C3A))
                    drawCircle(color = EmberGold, radius = 6.5f * s, center = Offset(0f, -66f * s))
                }

                PropType.MOSS_LANTERN -> {
                    drawLine(color = Color(0xFF23303D), start = Offset(0f, 0f), end = Offset(0f, -72f * s), strokeWidth = 4f * s)
                    drawLine(color = Color(0xFF23303D), start = Offset(0f, -72f * s), end = Offset(14f * s, -64f * s), strokeWidth = 3f * s)
                    val sway = sin(time * 2.2f + prop.x * 0.03f) * 2.5f
                    drawCircle(color = EchoCyanGlow.copy(alpha = 0.85f), radius = 5.5f * s, center = Offset(14f * s + sway, -54f * s))
                    drawCircle(color = EchoCyan.copy(alpha = 0.25f), radius = 16f * s, center = Offset(14f * s + sway, -54f * s))
                }

                PropType.ANCIENT_STATUE -> {
                    val body = Path().apply {
                        moveTo(-26f * s, 0f)
                        lineTo(-22f * s, -12f * s)
                        lineTo(-18f * s, -95f * s)
                        lineTo(-12f * s, -122f * s)
                        lineTo(12f * s, -122f * s)
                        lineTo(18f * s, -95f * s)
                        lineTo(22f * s, -12f * s)
                        lineTo(26f * s, 0f)
                        close()
                    }
                    drawPath(body, color = Color(0xFF1D2936))
                    drawPath(body, color = Color(0xFF33475C).copy(alpha = 0.65f), style = Stroke(width = 1.6f))
                    drawOval(color = MossSage.copy(alpha = 0.72f), topLeft = Offset(-18f * s, -104f * s), size = Size(20f * s, 10f * s))
                }

                PropType.BROKEN_PILLAR -> {
                    val p = Path().apply {
                        moveTo(-22f * s, 0f)
                        lineTo(-18f * s, -135f * s)
                        lineTo(2f * s, -120f * s)
                        lineTo(18f * s, -148f * s)
                        lineTo(22f * s, 0f)
                        close()
                    }
                    drawPath(p, color = Color(0xFF192431))
                    drawPath(p, color = Color(0xFF304457).copy(alpha = 0.6f), style = Stroke(width = 1.6f))
                }

                PropType.GOTHIC_ARCH -> {
                    val w = 135f * s
                    val h = 235f * s
                    drawRect(color = Color(0xFF182433), topLeft = Offset(-w * 0.5f, -h), size = Size(20f * s, h))
                    drawRect(color = Color(0xFF182433), topLeft = Offset(w * 0.5f - 20f * s, -h), size = Size(20f * s, h))
                    val arch = Path().apply {
                        moveTo(-w * 0.5f, -h + 10f)
                        quadraticTo(0f, -h - 55f * s, w * 0.5f, -h + 10f)
                    }
                    drawPath(arch, color = Color(0xFF283A4E), style = Stroke(width = 18f * s))
                }

                PropType.ROOT_CLUSTER -> {
                    val r1 = Path().apply {
                        moveTo(-55f * s, 0f)
                        quadraticTo(-15f * s, -48f * s, 18f * s, 0f)
                    }
                    val r2 = Path().apply {
                        moveTo(-18f * s, 0f)
                        quadraticTo(24f * s, -62f * s, 68f * s, 0f)
                    }
                    drawPath(r1, color = RootDark, style = Stroke(width = 14f * s, cap = StrokeCap.Round))
                    drawPath(r2, color = RootMid, style = Stroke(width = 10f * s, cap = StrokeCap.Round))
                }

                PropType.HANGING_BELL -> {
                    val sway = sin(time * 0.95f + prop.x * 0.01f) * 10f
                    val chainLen = 84f * s
                    val bx = sway
                    val by = chainLen
                    drawLine(Color(0xFF33313D), Offset.Zero, Offset(bx, by), strokeWidth = 4.5f * s)
                    val bellBody = Path().apply {
                        moveTo(bx - 16f * s, by)
                        cubicTo(bx - 28f * s, by + 38f * s, bx - 38f * s, by + 64f * s, bx - 44f * s, by + 76f * s)
                        lineTo(bx + 44f * s, by + 76f * s)
                        cubicTo(bx + 38f * s, by + 64f * s, bx + 28f * s, by + 38f * s, bx + 16f * s, by)
                        close()
                    }
                    drawPath(
                        bellBody,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF8C6B3D), Color(0xFF4A3724), Color(0xFF2B2016)),
                            startY = by,
                            endY = by + 76f * s,
                        ),
                    )
                    drawPath(bellBody, color = Color(0xFFB38E55).copy(alpha = 0.65f), style = Stroke(width = 2.0f * s))
                    drawCircle(color = Color(0xFFC4B5FD).copy(alpha = 0.55f), radius = 6f * s, center = Offset(bx + sway * 0.25f, by + 80f * s))
                }

                PropType.BELFRY_GATE -> {
                    val w = 185f * s
                    val h = 275f * s
                    val arch = Path().apply {
                        moveTo(-w * 0.5f, 0f)
                        lineTo(-w * 0.5f, -h * 0.65f)
                        quadraticTo(0f, -h * 1.14f, w * 0.5f, -h * 0.65f)
                        lineTo(w * 0.5f, 0f)
                        close()
                    }
                    val silverViolet = Color(0xFFC4B5FD)
                    val pulse = 0.68f + 0.32f * sin(time * 2.5f)
                    drawPath(arch, color = Color(0xFF0E0D1B))
                    drawPath(arch, color = if (bossGateOpen) silverViolet.copy(alpha = 0.65f) else Color(0xFF4A3E5F), style = Stroke(width = 16f * s))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(silverViolet.copy(alpha = (if (bossGateOpen) 0.34f else 0.16f) * pulse), Color.Transparent),
                            center = Offset(0f, -h * 0.52f),
                            radius = 66f * s,
                        ),
                        radius = 66f * s,
                        center = Offset(0f, -h * 0.52f),
                    )
                    drawCircle(silverViolet.copy(alpha = 0.72f * pulse), radius = 14f * s, center = Offset(0f, -h * 0.76f), style = Stroke(width = 2.2f))
                }

                PropType.TWISTED_TREE -> Unit
            }
        }
    }

    private fun DrawScope.drawCrackedStoneSlab(r: RectF2D, time: Float) {
        val pulse = 0.65f + 0.35f * sin(time * 3.4f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF33475C), Color(0xFF1A2838), Color(0xFF0E1722)),
                startY = r.top,
                endY = r.bottom,
            ),
            topLeft = Offset(r.left, r.top),
            size = Size(r.width, r.height),
        )
        // Outer etched border
        drawRect(
            color = EchoCyanGlow.copy(alpha = 0.55f * pulse),
            topLeft = Offset(r.left + 1f, r.top + 1f),
            size = Size(r.width - 2f, r.height - 2f),
            style = Stroke(width = 2.0f),
        )
        // Glowing cyan fracture seams hinting Down Strike!
        val midX = r.centerX
        val crack = Path().apply {
            moveTo(r.left + r.width * 0.22f, r.top)
            lineTo(r.left + r.width * 0.35f, r.top + r.height * 0.45f)
            lineTo(midX, r.top + r.height * 0.25f)
            lineTo(r.left + r.width * 0.66f, r.top + r.height * 0.68f)
            lineTo(r.left + r.width * 0.80f, r.bottom)
            moveTo(midX, r.top + r.height * 0.25f)
            lineTo(midX - 8f, r.bottom)
            moveTo(r.left + r.width * 0.35f, r.top + r.height * 0.45f)
            lineTo(r.left + r.width * 0.16f, r.bottom)
        }
        drawPath(crack, color = EchoCyan.copy(alpha = 0.38f * pulse), style = Stroke(width = 6.0f, cap = StrokeCap.Round))
        drawPath(crack, color = Color(0xFFBDF4FF).copy(alpha = 0.92f * pulse), style = Stroke(width = 2.1f, cap = StrokeCap.Round))
        // Subtle downward chevron indicator on top edge
        val arrowY = r.top + 10f
        val chev = Path().apply {
            moveTo(midX - 9f, arrowY - 4f)
            lineTo(midX, arrowY + 4f)
            lineTo(midX + 9f, arrowY - 4f)
        }
        drawPath(chev, color = EchoCyan.copy(alpha = 0.85f * pulse), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }

    private fun DrawScope.drawRuneSealedDoor(r: RectF2D, time: Float) {
        val pulse = 0.70f + 0.30f * sin(time * 3.0f)
        val cx = r.centerX
        val cy = r.centerY
        // Soft luminous cyan veil matching reference photo's sealed rune doors
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(EchoCyanDeep.copy(alpha = 0.35f * pulse), EchoCyan.copy(alpha = 0.22f * pulse), EchoCyanDeep.copy(alpha = 0.35f * pulse)),
                startY = r.top,
                endY = r.bottom,
            ),
            topLeft = Offset(r.left - 12f, r.top - 4f),
            size = Size(r.width + 24f, r.height + 8f),
        )
        // Heavy carved stone gate body
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF0E1B28), Color(0xFF1F384D), Color(0xFF0E1B28)),
                startX = r.left,
                endX = r.right,
            ),
            topLeft = Offset(r.left, r.top),
            size = Size(r.width, r.height),
            cornerRadius = CornerRadius(6f, 6f),
        )
        // Antique gold ornate border
        drawRoundRect(
            color = EmberGold.copy(alpha = 0.88f),
            topLeft = Offset(r.left + 1.5f, r.top + 1.5f),
            size = Size(r.width - 3f, r.height - 3f),
            cornerRadius = CornerRadius(5f, 5f),
            style = Stroke(width = 2.6f),
        )
        // Vertical glowing cyan rune line
        drawLine(
            color = EchoCyan.copy(alpha = 0.40f * pulse),
            start = Offset(cx, r.top + 14f),
            end = Offset(cx, r.bottom - 14f),
            strokeWidth = 6.5f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0xFFD0FAFF).copy(alpha = 0.92f * pulse),
            start = Offset(cx, r.top + 14f),
            end = Offset(cx, r.bottom - 14f),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round,
        )
        // Central rune seal medallion
        drawCircle(color = Color(0xFF091A28), radius = 14f, center = Offset(cx, cy))
        drawCircle(color = EchoCyan.copy(alpha = 0.95f * pulse), radius = 14f, center = Offset(cx, cy), style = Stroke(width = 2.2f))
        val d = Path().apply {
            moveTo(cx, cy - 8f)
            lineTo(cx + 6.5f, cy)
            lineTo(cx, cy + 8f)
            lineTo(cx - 6.5f, cy)
            close()
        }
        drawPath(d, color = Color(0xFFD0FAFF).copy(alpha = pulse))
    }

    private fun DrawScope.drawShortcutGate(r: RectF2D, time: Float) {
        val pulse = 0.72f + 0.28f * sin(time * 2.2f)
        drawRect(
            color = Color(0xFF171E28),
            topLeft = Offset(r.left, r.top),
            size = Size(r.width, r.height),
        )
        var y = r.top + 18f
        while (y < r.bottom - 10f) {
            drawLine(
                color = EmberGold.copy(alpha = 0.65f),
                start = Offset(r.left + 2f, y),
                end = Offset(r.right - 2f, y),
                strokeWidth = 3.0f,
            )
            y += 28f
        }
        drawRect(
            color = EmberGold.copy(alpha = 0.85f),
            topLeft = Offset(r.left + 1f, r.top + 1f),
            size = Size(r.width - 2f, r.height - 2f),
            style = Stroke(width = 2.4f),
        )
        drawCircle(
            color = EchoCyan.copy(alpha = 0.78f * pulse),
            radius = 7f,
            center = Offset(r.centerX, r.centerY),
        )
    }

    private fun DrawScope.drawClimbableWallGrooves(r: RectF2D, time: Float) {
        val pulse = 0.55f + 0.45f * sin(time * 2.0f)
        var y = r.top + 26f
        while (y < r.bottom - 22f) {
            drawLine(
                color = EchoCyanGlow.copy(alpha = 0.48f * pulse),
                start = Offset(r.left + 4f, y),
                end = Offset(r.left + 14f, y + 8f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = EchoCyanGlow.copy(alpha = 0.48f * pulse),
                start = Offset(r.right - 4f, y),
                end = Offset(r.right - 14f, y + 8f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round,
            )
            y += 38f
        }
    }
}
