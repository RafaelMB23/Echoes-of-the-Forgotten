package com.example.game.rendering

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.core.GraphicsQuality
import com.example.game.core.ZoneId
import com.example.game.world.GameWorld
import com.example.game.world.PropType
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.MoonIvory
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

data class ZoneBackdropSet(
    val crypt: ImageBitmap,
    val glade: ImageBitmap,
    val ruinsSanctum: ImageBitmap,
    val sunkenBelfry: ImageBitmap,
) {
    fun forZone(zone: ZoneId): ImageBitmap = when (zone) {
        ZoneId.CRYPT, ZoneId.CRYPT_UNDERGROUND, ZoneId.UNDERCRYPT -> crypt
        ZoneId.GLADE, ZoneId.HIGH_CANOPY -> glade
        ZoneId.RUINS, ZoneId.BOSS_SANCTUM -> ruinsSanctum
        ZoneId.SUNKEN_BELFRY, ZoneId.BELFRY_ARENA -> sunkenBelfry
    }
}

/**
 * Hybrid 5-layer 2.5D parallax background & atmospheric foreground renderer.
 * Crossfades bespoke hand-painted dark fantasy biome panoramas with live Gothic silhouettes,
 * volumetric god-rays, drifting mist bands, wind-borne leaves/motes, and foreground framing.
 */
object ParallaxRenderer {

    private val DistantPillar = Color(0xFF0C141F)
    private val MidSilhouette = Color(0xFF0E1722)
    private val MidHighlight = Color(0xFF284357)
    private val ForegroundDark = Color(0xFF05080D)

    fun drawBackgroundLayers(
        scope: DrawScope,
        farBackdrop: ImageBitmap,
        cameraX: Float,
        cameraY: Float,
        viewWidth: Float,
        viewHeight: Float,
        world: GameWorld,
        time: Float,
        quality: GraphicsQuality,
        atmosphere: AtmosphereBlender,
        backdrops: ZoneBackdropSet? = null,
    ) {
        // Base midnight sky tinted smoothly by active zone atmosphere
        scope.drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(AbyssBlack, atmosphere.skyTint, atmosphere.fogColor.copy(alpha = 0.72f)),
                startY = 0f,
                endY = viewHeight,
            ),
            size = Size(viewWidth, viewHeight),
        )

        // Celestial crescent moon visible in Clareira & Ruínas
        if (atmosphere.moonVisibility > 0.02f) {
            val mAlpha = atmosphere.moonVisibility
            val moonX = viewWidth * 0.72f - (cameraX / world.width) * 90f
            val moonY = viewHeight * 0.18f
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        atmosphere.godRayColor.copy(alpha = 0.28f * mAlpha),
                        atmosphere.godRayColor.copy(alpha = 0.08f * mAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(moonX, moonY),
                    radius = 195f,
                ),
                radius = 195f,
                center = Offset(moonX, moonY),
            )
            scope.drawCircle(
                color = MoonIvory.copy(alpha = 0.76f * mAlpha),
                radius = 42f,
                center = Offset(moonX, moonY),
            )
            scope.drawCircle(
                color = atmosphere.skyTint.copy(alpha = 0.94f * mAlpha),
                radius = 38f,
                center = Offset(moonX + 15f, moonY - 6f),
            )
        }

        // LAYER 1 — Hand-painted biome panorama with smooth crossfade transitions across world X
        if (backdrops != null) {
            val weights = computeBiomeWeights(cameraX)
            for ((img, weight) in listOf(
                backdrops.crypt to weights.crypt,
                backdrops.glade to weights.glade,
                backdrops.ruinsSanctum to weights.ruins,
                backdrops.sunkenBelfry to weights.belfry,
            )) {
                if (weight <= 0.01f) continue
                scope.drawPanorama(img, cameraX, cameraY, viewWidth, viewHeight, world.width, alpha = weight * 0.90f)
            }
        } else {
            scope.drawPanorama(farBackdrop, cameraX, cameraY, viewWidth, viewHeight, world.width, alpha = 0.86f)
        }

        // Atmospheric veil preserving crisp figure-ground contrast for gameplay layer
        scope.drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    atmosphere.skyTint.copy(alpha = 0.34f),
                    atmosphere.fogColor.copy(alpha = atmosphere.fogAlpha * 0.48f),
                    AbyssBlack.copy(alpha = 0.56f),
                ),
                startY = 0f,
                endY = viewHeight,
            ),
            size = Size(viewWidth, viewHeight),
        )

        // Drifting moonlit cloud wisps (0.09x)
        if (atmosphere.moonVisibility > 0.05f) {
            val cloudOffset = -(cameraX * 0.09f) + time * 9f
            for (i in 0..4) {
                val cx = ((i * 390f + cloudOffset) % (viewWidth + 560f) + (viewWidth + 560f)) % (viewWidth + 560f) - 240f
                val cy = 68f + (i % 3) * 34f
                scope.drawOval(
                    color = atmosphere.fogColor.copy(alpha = 0.20f * atmosphere.moonVisibility),
                    topLeft = Offset(cx, cy),
                    size = Size(310f + (i % 3) * 48f, 34f),
                )
            }
        }

        // LAYER 2 — Subtle distant ruined spires & belfry silhouettes for parallax depth (0.18x)
        val farOffset = -(cameraX * 0.18f)
        val ridgeSpan = 420f
        val firstRidge = floor((-farOffset) / ridgeSpan).toInt() - 1
        for (i in firstRidge..(firstRidge + 5)) {
            val rx = i * ridgeSpan + farOffset
            val heightVar = ((i * 73) and 0xFF) / 255f
            val towerW = 66f + heightVar * 44f
            val towerH = viewHeight * (0.36f + heightVar * 0.24f)
            val baseY = viewHeight
            scope.drawRect(
                color = DistantPillar.copy(alpha = 0.44f),
                topLeft = Offset(rx, baseY - towerH),
                size = Size(towerW, towerH),
            )
            val spire = Path().apply {
                moveTo(rx - 4f, baseY - towerH)
                lineTo(rx + towerW * 0.5f, baseY - towerH - 54f)
                lineTo(rx + towerW + 4f, baseY - towerH)
                close()
            }
            scope.drawPath(spire, color = DistantPillar.copy(alpha = 0.46f))
            if (i % 2 == 0) {
                scope.drawOval(
                    color = atmosphere.godRayColor.copy(alpha = 0.16f),
                    topLeft = Offset(rx + towerW * 0.34f, baseY - towerH + 28f),
                    size = Size(towerW * 0.32f, 36f),
                )
            }
        }

        // Mid atmospheric mist band separating painted vista from gameplay plane
        val mistDrift = sin(time * 0.35f) * 26f
        scope.drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, atmosphere.fogColor.copy(alpha = atmosphere.fogAlpha * 0.85f), AbyssBlack.copy(alpha = 0.46f)),
                startY = viewHeight * 0.48f + mistDrift * 0.2f,
                endY = viewHeight,
            ),
            topLeft = Offset(0f, viewHeight * 0.48f),
            size = Size(viewWidth, viewHeight * 0.52f),
        )

        // Volumetric moonlight shafts tinted smoothly by active zone (0.32x)
        if (quality.drawGodRays) {
            val rayOffset = -(cameraX * 0.32f)
            for (i in 0..4) {
                val base = ((i * 460f + rayOffset) % (viewWidth + 520f) + (viewWidth + 520f)) % (viewWidth + 520f) - 220f
                val pulse = 0.72f + 0.28f * sin(time * 0.55f + i * 1.4f)
                val rayPath = Path().apply {
                    moveTo(base, 0f)
                    lineTo(base + 132f, 0f)
                    lineTo(base - 92f, viewHeight)
                    lineTo(base - 268f, viewHeight)
                    close()
                }
                scope.drawPath(
                    rayPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            atmosphere.godRayColor.copy(alpha = atmosphere.godRayAlpha * 1.15f * pulse),
                            atmosphere.godRayColor.copy(alpha = atmosphere.godRayAlpha * 0.36f * pulse),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = viewHeight,
                    ),
                )
            }
        }

        // LAYER 3 — Midground gothic arches with rib tracery, gnarled branching trees & broken pillars (0.45x)
        val midOffsetX = -(cameraX * 0.45f) + viewWidth * 0.3f
        val midOffsetY = -(cameraY * 0.18f) + viewHeight * 0.12f
        for (prop in world.backgroundProps) {
            val px = prop.x * 0.65f + midOffsetX
            val py = prop.y + midOffsetY
            if (px < -360f || px > viewWidth + 360f) continue
            scope.translate(left = px, top = py) {
                when (prop.type) {
                    PropType.GOTHIC_ARCH -> drawMidGothicArch(prop.scale, atmosphere.fogColor)
                    PropType.TWISTED_TREE -> drawMidTwistedTree(prop.scale, time)
                    PropType.BROKEN_PILLAR -> drawMidPillar(prop.scale, atmosphere.fogColor)
                    else -> Unit
                }
            }
        }
    }

    fun drawForegroundLayers(
        scope: DrawScope,
        cameraX: Float,
        viewWidth: Float,
        viewHeight: Float,
        time: Float,
        quality: GraphicsQuality,
        atmosphere: AtmosphereBlender,
    ) {
        // Fine slanted moonlight rain in Ruínas / Belfry mist drips
        if (atmosphere.rainIntensity > 0.08f && quality != GraphicsQuality.LOW) {
            val dropCount = if (quality == GraphicsQuality.HIGH) 38 else 18
            val alpha = (atmosphere.rainIntensity * 0.32f).coerceIn(0f, 0.36f)
            for (i in 0 until dropCount) {
                val seed = i * 97.3f
                val rx = ((seed * 13f - cameraX * 0.85f + time * 190f) % (viewWidth + 120f) + (viewWidth + 120f)) % (viewWidth + 120f) - 60f
                val ry = ((seed * 29f + time * 760f) % (viewHeight + 80f)) - 40f
                scope.drawLine(
                    color = atmosphere.godRayColor.copy(alpha = alpha),
                    start = Offset(rx, ry),
                    end = Offset(rx - 7f, ry + 26f),
                    strokeWidth = 1.2f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Wind-carried drifting leaves / ambient spirit dust motes
        if (quality != GraphicsQuality.LOW) {
            val moteCount = if (quality == GraphicsQuality.HIGH) 18 else 10
            for (i in 0 until moteCount) {
                val seed = i * 53.7f
                val mx = ((seed * 27f - cameraX * 0.92f + time * (32f + (i % 4) * 11f)) % (viewWidth + 140f) + (viewWidth + 140f)) % (viewWidth + 140f) - 70f
                val my = ((seed * 19f + sin(time * 1.1f + i) * 34f + time * (16f + (i % 3) * 8f)) % (viewHeight + 60f)) - 30f
                val alpha = 0.24f + 0.22f * sin(time * 2.2f + i * 1.5f)
                scope.drawOval(
                    color = atmosphere.sporeColor.copy(alpha = alpha),
                    topLeft = Offset(mx, my),
                    size = Size(5f + (i % 3) * 2f, 2.8f + (i % 2)),
                )
            }
        }

        // Animated low ground mist bands
        val fogWave = sin(time * 0.55f) * 18f
        scope.drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, atmosphere.fogColor.copy(alpha = 0.30f), AbyssBlack.copy(alpha = 0.46f)),
                startY = viewHeight * 0.74f + fogWave * 0.3f,
                endY = viewHeight,
            ),
            topLeft = Offset(0f, viewHeight * 0.72f),
            size = Size(viewWidth, viewHeight * 0.28f),
        )

        // LAYER 5 — Fast foreground silhouettes framing viewport corners (1.28x)
        if (quality.drawForegroundFoliage) {
            val fgSpan = 720f
            val fgOffset = -(cameraX * 1.28f)
            val startIdx = floor((-fgOffset) / fgSpan).toInt() - 1
            for (i in startIdx..(startIdx + 3)) {
                val fx = i * fgSpan + fgOffset
                if (fx < -260f || fx > viewWidth + 260f) continue
                val sway = sin(time * 0.85f + i * 2.1f) * 8f
                val branch = Path().apply {
                    moveTo(fx, 0f)
                    lineTo(fx + 66f, 0f)
                    quadraticTo(fx + 32f + sway, 98f, fx + 10f + sway, 192f)
                    quadraticTo(fx - 16f + sway, 85f, fx, 0f)
                    close()
                }
                scope.drawPath(branch, color = ForegroundDark.copy(alpha = 0.66f))
                if (i % 2 == 0) {
                    val fgRoot = Path().apply {
                        moveTo(fx - 44f, viewHeight)
                        quadraticTo(fx + 46f, viewHeight - 86f, fx + 148f, viewHeight)
                        close()
                    }
                    scope.drawPath(fgRoot, color = ForegroundDark.copy(alpha = 0.70f))
                }
            }
        }

        // Cinematic vignette shaped by zone mood
        scope.drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, AbyssBlack.copy(alpha = atmosphere.vignetteAlpha)),
                center = Offset(viewWidth * 0.5f, viewHeight * 0.48f),
                radius = viewWidth * 0.68f,
            ),
            size = Size(viewWidth, viewHeight),
        )
    }

    private fun DrawScope.drawPanorama(
        image: ImageBitmap,
        cameraX: Float,
        cameraY: Float,
        viewWidth: Float,
        viewHeight: Float,
        worldWidth: Float,
        alpha: Float,
    ) {
        val imgAspect = image.width.toFloat() / image.height.toFloat().coerceAtLeast(1f)
        val drawH = viewHeight * 1.12f
        val drawW = (drawH * imgAspect).coerceAtLeast(viewWidth * 1.25f)
        val maxPanX = (drawW - viewWidth).coerceAtLeast(0f)
        val worldNormX = (cameraX / worldWidth).coerceIn(0f, 1f)
        val bgX = -maxPanX * worldNormX * 0.85f
        val bgY = -((cameraY - 520f) * 0.05f).coerceIn(-22f, 22f) - 18f

        drawImage(
            image = image,
            dstOffset = IntOffset(bgX.roundToInt(), bgY.roundToInt()),
            dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
            alpha = alpha.coerceIn(0f, 1f),
        )
    }

    private data class BiomeWeights(
        val crypt: Float,
        val glade: Float,
        val ruins: Float,
        val belfry: Float,
    )

    private fun computeBiomeWeights(cameraX: Float): BiomeWeights {
        fun smooth(a: Float, b: Float, x: Float): Float {
            val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
        val gladeIn = smooth(980f, 1340f, cameraX)
        val undercryptIn = smooth(1780f, 2060f, cameraX)
        val ruinsIn = smooth(2580f, 2940f, cameraX)
        val belfryIn = smooth(4780f, 5140f, cameraX)

        val cryptW = ((1f - gladeIn) + undercryptIn * (1f - ruinsIn)).coerceIn(0f, 1f)
        val gladeW = (gladeIn * (1f - undercryptIn)).coerceIn(0f, 1f)
        val ruinsW = (ruinsIn * (1f - belfryIn)).coerceIn(0f, 1f)
        val belfryW = belfryIn.coerceIn(0f, 1f)
        val sum = (cryptW + gladeW + ruinsW + belfryW).coerceAtLeast(0.001f)
        return BiomeWeights(
            crypt = cryptW / sum,
            glade = gladeW / sum,
            ruins = ruinsW / sum,
            belfry = belfryW / sum,
        )
    }

    private fun DrawScope.drawMidGothicArch(scale: Float, fogColor: Color) {
        val w = 165f * scale
        val h = 340f * scale
        drawRect(color = MidSilhouette.copy(alpha = 0.85f), topLeft = Offset(-w * 0.5f, -h), size = Size(28f * scale, h))
        drawRect(color = MidSilhouette.copy(alpha = 0.85f), topLeft = Offset(w * 0.5f - 28f * scale, -h), size = Size(28f * scale, h))
        val arch = Path().apply {
            moveTo(-w * 0.5f, -h + 15f)
            quadraticTo(0f, -h - 76f * scale, w * 0.5f, -h + 15f)
            lineTo(w * 0.5f, -h + 62f * scale)
            quadraticTo(0f, -h - 14f * scale, -w * 0.5f, -h + 62f * scale)
            close()
        }
        drawPath(arch, color = MidSilhouette.copy(alpha = 0.85f))
        drawPath(arch, color = fogColor.copy(alpha = 0.48f), style = Stroke(width = 2.0f))
        drawPath(arch, color = MidHighlight.copy(alpha = 0.34f), style = Stroke(width = 1.2f))
        // Subtle keystone diamond
        val ky = -h - 18f * scale
        drawCircle(color = MidHighlight.copy(alpha = 0.45f), radius = 5f * scale, center = Offset(0f, ky))
    }

    private fun DrawScope.drawMidTwistedTree(scale: Float, time: Float) {
        val trunk = Path().apply {
            moveTo(-28f * scale, 12f)
            cubicTo(-18f * scale, -120f * scale, -36f * scale, -220f * scale, -10f * scale, -320f * scale)
            lineTo(24f * scale, -320f * scale)
            cubicTo(4f * scale, -210f * scale, 32f * scale, -115f * scale, 36f * scale, 12f)
            close()
        }
        drawPath(trunk, color = MidSilhouette.copy(alpha = 0.86f))
        // Secondary gnarled branches
        drawLine(MidSilhouette.copy(alpha = 0.84f), Offset(-12f * scale, -240f * scale), Offset(-74f * scale, -280f * scale), 10f * scale, StrokeCap.Round)
        drawLine(MidSilhouette.copy(alpha = 0.84f), Offset(14f * scale, -225f * scale), Offset(72f * scale, -268f * scale), 9f * scale, StrokeCap.Round)
        val sway = sin(time * 0.65f + scale * 3f) * 6f
        drawCircle(color = MidSilhouette.copy(alpha = 0.80f), radius = 94f * scale, center = Offset(-15f * scale + sway, -310f * scale))
        drawCircle(color = MidSilhouette.copy(alpha = 0.78f), radius = 78f * scale, center = Offset(52f * scale + sway * 0.8f, -280f * scale))
        drawCircle(color = MidSilhouette.copy(alpha = 0.74f), radius = 66f * scale, center = Offset(-66f * scale + sway * 0.6f, -265f * scale))
    }

    private fun DrawScope.drawMidPillar(scale: Float, fogColor: Color) {
        val w = 48f * scale
        val h = 230f * scale
        val pillar = Path().apply {
            moveTo(-w * 0.5f, 10f)
            lineTo(-w * 0.44f, -h)
            lineTo(-w * 0.12f, -h + 18f * scale)
            lineTo(w * 0.18f, -h - 10f * scale)
            lineTo(w * 0.46f, -h + 14f * scale)
            lineTo(w * 0.52f, 10f)
            close()
        }
        drawPath(pillar, color = MidSilhouette.copy(alpha = 0.84f))
        drawLine(fogColor.copy(alpha = 0.30f), Offset(-w * 0.38f, -h + 10f), Offset(-w * 0.38f, 0f), 1.6f)
    }
}
