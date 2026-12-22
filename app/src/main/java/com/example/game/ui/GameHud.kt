package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.boss.BellkeeperBoss
import com.example.game.core.AppLanguage
import com.example.game.core.CodexStrings
import com.example.game.core.GameStrings
import com.example.game.core.PlayerHudSnapshot
import com.example.game.core.ToastMessage
import com.example.game.core.ZoneId
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EmberGold
import com.example.ui.theme.FlameCrimson
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.ParchmentGold
import com.example.ui.theme.SteelBevel
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun GameHud(
    hud: PlayerHudSnapshot,
    showDebugHud: Boolean,
    language: AppLanguage = AppLanguage.PT_BR,
    onInventoryClick: () -> Unit,
    onMapClick: () -> Unit = onInventoryClick,
    onPauseClick: () -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    val codexStrings = CodexStrings.forLanguage(language)
    var showZoneBanner by remember { mutableStateOf(false) }

    LaunchedEffect(hud.zoneBannerPulseId) {
        showZoneBanner = true
        delay(2900L)
        showZoneBanner = false
    }

    val zoneTitle = when (hud.currentZone) {
        ZoneId.CRYPT -> strings.zoneCrypt
        ZoneId.CRYPT_UNDERGROUND -> strings.zoneCryptUnderground
        ZoneId.GLADE -> strings.zoneGlade
        ZoneId.HIGH_CANOPY -> strings.zoneHighCanopy
        ZoneId.RUINS -> strings.zoneRuins
        ZoneId.UNDERCRYPT -> strings.zoneUndercrypt
        ZoneId.BOSS_SANCTUM -> strings.zoneBossSanctum
        ZoneId.SUNKEN_BELFRY -> strings.zoneSunkenBelfry
        ZoneId.BELFRY_ARENA -> strings.zoneBelfryArena
    }

    val pulseTransition = rememberInfiniteTransition(label = "hud_pulse")
    val hudPulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "low_hp_pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        // TOP-LEFT: Warden portrait medallion matching reference spec (rune ring, horn crest, HP flame bar, STAMINA cyan bar, 3 socketed gems)
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val hpFraction = (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val echoFraction = (hud.echoEnergy / hud.maxEcho.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val isLowHp = hpFraction <= 0.30f && hpFraction > 0f
            val displayLevel = 1 + hud.memoriesFound + (if (hud.bossDefeated) 1 else 0) + (if (hud.bellkeeperDefeated) 1 else 0)
            val portraitRingColor = when {
                isLowHp -> CrimsonVital.copy(alpha = 0.65f + 0.35f * hudPulse)
                hud.memoryShiftRemaining > 0f -> EmberGold
                else -> BronzeBorderBright
            }

            // Ornate circular rune medallion with extracted Warden portrait & 4 cardinal cyan diamond gems
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .semantics { contentDescription = codexStrings.tabEquipment },
                contentAlignment = Alignment.Center,
            ) {
                // Dark engraved bronze ring backing + horns/crest silhouette
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val outerR = size.minDimension * 0.44f
                    val innerR = size.minDimension * 0.36f

                    // Subtle atmospheric halo behind medallion
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isLowHp) CrimsonVital.copy(alpha = 0.30f) else EchoCyan.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                            center = c,
                            radius = size.minDimension * 0.56f,
                        ),
                        radius = size.minDimension * 0.56f,
                        center = c,
                    )

                    // Stylized gothic horn crest top-left & bottom-left filigree
                    val hornColor = Color(0xFF8C7352)
                    val topHorn = Path().apply {
                        moveTo(c.x - outerR * 0.78f, c.y - outerR * 0.36f)
                        quadraticTo(c.x - outerR * 1.05f, c.y - outerR * 0.78f, c.x - outerR * 0.54f, c.y - outerR * 0.94f)
                        quadraticTo(c.x - outerR * 0.72f, c.y - outerR * 0.62f, c.x - outerR * 0.56f, c.y - outerR * 0.44f)
                        close()
                    }
                    val botHorn = Path().apply {
                        moveTo(c.x - outerR * 0.76f, c.y + outerR * 0.34f)
                        quadraticTo(c.x - outerR * 1.02f, c.y + outerR * 0.76f, c.x - outerR * 0.50f, c.y + outerR * 0.92f)
                        quadraticTo(c.x - outerR * 0.68f, c.y + outerR * 0.60f, c.x - outerR * 0.54f, c.y + outerR * 0.42f)
                        close()
                    }
                    drawPath(topHorn, color = hornColor.copy(alpha = 0.85f))
                    drawPath(topHorn, color = BronzeBorderBright, style = Stroke(width = 0.9.dp.toPx()))
                    drawPath(botHorn, color = hornColor.copy(alpha = 0.72f))
                    drawPath(botHorn, color = BronzeBorderBright.copy(alpha = 0.85f), style = Stroke(width = 0.9.dp.toPx()))

                    // Dark iron/obsidian bezel annulus
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF283444), Color(0xFF0C141F), AbyssBlack),
                            center = c,
                            radius = outerR,
                        ),
                        radius = outerR,
                        center = c,
                    )
                    // Subtle engraved cyan rune ticks around annulus
                    val tickR1 = innerR + 1.4.dp.toPx()
                    val tickR2 = outerR - 1.6.dp.toPx()
                    for (deg in 15 until 360 step 30) {
                        val rad = Math.toRadians(deg.toDouble())
                        val sx = c.x + (cos(rad) * tickR1).toFloat()
                        val sy = c.y + (sin(rad) * tickR1).toFloat()
                        val ex = c.x + (cos(rad) * tickR2).toFloat()
                        val ey = c.y + (sin(rad) * tickR2).toFloat()
                        drawLine(
                            color = EchoCyan.copy(alpha = if (deg % 60 == 15) 0.65f else 0.35f),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = 1.1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                // Extracted horned Warden mask portrait
                Box(
                    modifier = Modifier
                        .size(51.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF17263A), Color(0xFF0A101B), AbyssBlack),
                            )
                        )
                        .border(1.2.dp, portraitRingColor.copy(alpha = 0.92f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.hud_warden_portrait),
                        contentDescription = codexStrings.tabEquipment,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }

                // Outer antique-bronze rim + 4 cardinal luminous cyan diamond gems
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val r = size.minDimension * 0.44f
                    if (isLowHp || hud.memoryShiftRemaining > 0f) {
                        drawCircle(
                            color = portraitRingColor.copy(alpha = 0.32f),
                            radius = r + 2.5.dp.toPx(),
                            center = c,
                            style = Stroke(width = 2.4.dp.toPx()),
                        )
                    }
                    drawCircle(
                        color = portraitRingColor,
                        radius = r,
                        center = c,
                        style = Stroke(width = 1.7.dp.toPx()),
                    )
                    drawCircle(
                        color = ParchmentGold.copy(alpha = 0.35f),
                        radius = r - 1.4.dp.toPx(),
                        center = c,
                        style = Stroke(width = 0.7.dp.toPx()),
                    )
                    for (i in 0..3) {
                        val rad = Math.toRadians(i * 90.0)
                        val rx = c.x + (cos(rad) * r).toFloat()
                        val ry = c.y + (sin(rad) * r).toFloat()
                        val gemR = if (i == 0) 4.4.dp.toPx() else 3.2.dp.toPx()
                        drawDiamondGem(Offset(rx, ry), gemR, if (isLowHp) CrimsonVital else EchoCyan)
                    }
                }
            }

            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                // Header: THE WARDEN ❖ LV. X
                Row(
                    modifier = Modifier.padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "THE WARDEN",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        ),
                        color = ParchmentGold,
                        maxLines = 1,
                    )
                    Canvas(modifier = Modifier.size(9.dp)) {
                        drawDiamondGem(
                            Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = 3.6.dp.toPx(),
                            color = EchoCyan,
                        )
                    }
                    Text(
                        text = "LV. $displayLevel",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.0.sp,
                        ),
                        color = MoonIvory.copy(alpha = 0.90f),
                        maxLines = 1,
                    )
                }

                // Ornate beveled fiery crimson HP bar with heart icon, readout, and spear finial
                Box(
                    modifier = Modifier
                        .width(214.dp)
                        .height(22.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val tipW = 10.dp.toPx()
                        val bodyRight = w - tipW
                        val midY = h * 0.5f
                        val topY = 1.5.dp.toPx()
                        val botY = h - 1.5.dp.toPx()

                        val frame = Path().apply {
                            moveTo(0f, topY)
                            lineTo(bodyRight - 3.dp.toPx(), topY)
                            lineTo(w - 1.dp.toPx(), midY)
                            lineTo(bodyRight - 3.dp.toPx(), botY)
                            lineTo(0f, botY)
                            close()
                        }
                        if (isLowHp) {
                            drawPath(
                                frame,
                                color = CrimsonVital.copy(alpha = 0.25f + 0.28f * hudPulse),
                                style = Stroke(width = 4.dp.toPx()),
                            )
                        }
                        // Dark obsidian trough
                        drawPath(
                            frame,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xF51A090B), Color(0xF52A0F12), Color(0xF50A0608)),
                            ),
                            style = Fill,
                        )

                        // Fiery crimson-orange fill
                        val padL = 2.dp.toPx()
                        val padR = bodyRight - 4.5.dp.toPx()
                        val fillW = (padR - padL) * hpFraction
                        if (fillW > 2.dp.toPx()) {
                            val fillPath = Path().apply {
                                moveTo(padL, topY + 2.dp.toPx())
                                lineTo(padL + fillW, topY + 2.dp.toPx())
                                lineTo(padL + fillW, botY - 2.dp.toPx())
                                lineTo(padL, botY - 2.dp.toPx())
                                close()
                            }
                            drawPath(
                                fillPath,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF7D1114), FlameCrimson, Color(0xFFD63E26), FlameOrange),
                                    startX = padL,
                                    endX = padL + (padR - padL),
                                ),
                            )
                            // Specular flame sheen strip
                            drawLine(
                                color = Color(0xFFFFCFB3).copy(alpha = 0.42f),
                                start = Offset(padL + 1.dp.toPx(), topY + 3.2.dp.toPx()),
                                end = Offset(padL + fillW - 1.dp.toPx(), topY + 3.2.dp.toPx()),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                            // Subtle ember flecks inside HP bar
                            val e1 = padL + fillW * 0.68f
                            val e2 = padL + fillW * 0.84f
                            if (fillW > 36.dp.toPx()) {
                                drawCircle(Color(0xFFFFD8A6).copy(alpha = 0.6f), 1.3.dp.toPx(), Offset(e1, midY + 2.5.dp.toPx()))
                                drawCircle(Color(0xFFFFAA66).copy(alpha = 0.5f), 1.1.dp.toPx(), Offset(e2, midY - 2.dp.toPx()))
                            }
                        }

                        // Antique gold outer bevel & spear diamond finial
                        val frameColor = if (isLowHp) CrimsonVital.copy(alpha = 0.7f + 0.3f * hudPulse) else BronzeBorderBright
                        drawPath(frame, color = frameColor, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Miter))
                        drawLine(
                            color = ParchmentGold.copy(alpha = 0.48f),
                            start = Offset(1.dp.toPx(), topY + 0.7.dp.toPx()),
                            end = Offset(bodyRight - 4.dp.toPx(), topY + 0.7.dp.toPx()),
                            strokeWidth = 0.7.dp.toPx(),
                        )
                        drawDiamondGem(
                            center = Offset(bodyRight + 1.dp.toPx(), midY),
                            radius = 3.0.dp.toPx(),
                            color = if (isLowHp) CrimsonVital else EchoCyan,
                        )
                    }

                    Row(
                        modifier = Modifier.padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        // Stylized crimson heart icon
                        Canvas(modifier = Modifier.size(12.dp)) {
                            val w = size.width
                            val h = size.height
                            val heart = Path().apply {
                                moveTo(w * 0.5f, h * 0.90f)
                                cubicTo(w * 0.08f, h * 0.62f, w * 0.04f, h * 0.24f, w * 0.29f, h * 0.16f)
                                cubicTo(w * 0.42f, h * 0.12f, w * 0.50f, h * 0.26f, w * 0.50f, h * 0.32f)
                                cubicTo(w * 0.50f, h * 0.26f, w * 0.58f, h * 0.12f, w * 0.71f, h * 0.16f)
                                cubicTo(w * 0.96f, h * 0.24f, w * 0.92f, h * 0.62f, w * 0.5f, h * 0.90f)
                                close()
                            }
                            drawPath(heart, color = Color(0xFFFF6D72))
                            drawPath(heart, color = Color(0xFF45070B), style = Stroke(width = 0.9.dp.toPx()))
                            drawCircle(Color.White.copy(alpha = 0.72f), radius = w * 0.10f, center = Offset(w * 0.33f, h * 0.33f))
                        }
                        Text(
                            text = "HP ${hud.hp} / ${hud.maxHp}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = MoonIvory,
                            maxLines = 1,
                        )
                    }
                }

                // Ornate beveled swirling cyan STAMINA (Echo) bar with wing glyph, readout, and spear finial
                Box(
                    modifier = Modifier
                        .width(188.dp)
                        .height(17.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val tipW = 9.dp.toPx()
                        val bodyRight = w - tipW
                        val midY = h * 0.5f
                        val topY = 1.2.dp.toPx()
                        val botY = h - 1.2.dp.toPx()

                        val frame = Path().apply {
                            moveTo(0f, topY)
                            lineTo(bodyRight - 3.dp.toPx(), topY)
                            lineTo(w - 1.dp.toPx(), midY)
                            lineTo(bodyRight - 3.dp.toPx(), botY)
                            lineTo(0f, botY)
                            close()
                        }
                        drawPath(frame, color = Color(0xF507121E))

                        val padL = 2.dp.toPx()
                        val padR = bodyRight - 4.dp.toPx()
                        val fillW = (padR - padL) * echoFraction
                        if (fillW > 2.dp.toPx()) {
                            val fillPath = Path().apply {
                                moveTo(padL, topY + 1.8.dp.toPx())
                                lineTo(padL + fillW, topY + 1.8.dp.toPx())
                                lineTo(padL + fillW, botY - 1.8.dp.toPx())
                                lineTo(padL, botY - 1.8.dp.toPx())
                                close()
                            }
                            drawPath(
                                fillPath,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF0E4D66), EchoCyanDeep, EchoCyan, Color(0xFFD6F9FF)),
                                    startX = padL,
                                    endX = padL + (padR - padL),
                                ),
                            )
                            // Swirling luminous highlight arc
                            val swirl = Path().apply {
                                moveTo(padL + fillW * 0.25f, midY + 2.dp.toPx())
                                quadraticTo(padL + fillW * 0.58f, midY - 3.dp.toPx(), padL + fillW - 1.dp.toPx(), midY + 0.5.dp.toPx())
                            }
                            drawPath(swirl, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
                            // Tip spark
                            drawCircle(EchoCyan.copy(alpha = 0.55f), radius = 4.dp.toPx(), center = Offset(padL + fillW, midY))
                            drawCircle(Color.White.copy(alpha = 0.9f), radius = 1.5.dp.toPx(), center = Offset(padL + fillW, midY))
                        }

                        drawPath(frame, color = SteelBevel.copy(alpha = 0.95f), style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Miter))
                        drawLine(
                            color = EchoCyan.copy(alpha = 0.42f),
                            start = Offset(1.dp.toPx(), topY + 0.6.dp.toPx()),
                            end = Offset(bodyRight - 4.dp.toPx(), topY + 0.6.dp.toPx()),
                            strokeWidth = 0.6.dp.toPx(),
                        )
                        drawDiamondGem(
                            center = Offset(bodyRight + 0.8.dp.toPx(), midY),
                            radius = 2.6.dp.toPx(),
                            color = EchoCyan,
                        )
                    }

                    Row(
                        modifier = Modifier.padding(start = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Stylized wing glyph matching reference stamina bar
                        Canvas(modifier = Modifier.size(11.dp)) {
                            val w = size.width
                            val h = size.height
                            val feather = Path().apply {
                                moveTo(w * 0.10f, h * 0.82f)
                                quadraticTo(w * 0.32f, h * 0.25f, w * 0.92f, h * 0.18f)
                                quadraticTo(w * 0.64f, h * 0.46f, w * 0.52f, h * 0.66f)
                                lineTo(w * 0.10f, h * 0.82f)
                                close()
                            }
                            drawPath(feather, color = Color(0xFFD6F9FF))
                            drawLine(EchoCyanDeep, Offset(w * 0.20f, h * 0.66f), Offset(w * 0.72f, h * 0.34f), 0.9.dp.toPx(), StrokeCap.Round)
                        }
                        Text(
                            text = "STAMINA ${hud.echoEnergy.toInt()} / ${hud.maxEcho.toInt()}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = MoonIvory,
                            maxLines = 1,
                        )
                    }
                }

                // 3 faceted cyan diamond gems seated inside antique-bronze beveled sockets
                Row(
                    modifier = Modifier.padding(start = 6.dp, top = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val litCount = when {
                        hud.memoryShiftRemaining > 0f -> 3
                        else -> hud.memoriesFound.coerceIn(0, 3)
                    }
                    for (i in 0 until 3) {
                        val lit = i < litCount
                        val pipColor = if (hud.memoryShiftRemaining > 0f) EmberGold else EchoCyan
                        Canvas(modifier = Modifier.size(16.dp)) {
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            val sockR = 6.2.dp.toPx()
                            val socket = Path().apply {
                                moveTo(c.x, c.y - sockR)
                                lineTo(c.x + sockR * 0.82f, c.y)
                                lineTo(c.x, c.y + sockR)
                                lineTo(c.x - sockR * 0.82f, c.y)
                                close()
                            }
                            drawPath(socket, color = Color(0xFF0A121D))
                            drawPath(socket, color = BronzeBorderBright, style = Stroke(width = 1.2.dp.toPx()))
                            if (lit) {
                                drawCircle(pipColor.copy(alpha = 0.32f + 0.16f * hudPulse), radius = sockR * 1.2f, center = c)
                                drawDiamondGem(c, radius = 4.2.dp.toPx(), color = pipColor)
                            } else {
                                drawDiamondGem(c, radius = 3.0.dp.toPx(), color = Color(0xFF1F3448), coreColor = SteelBevel.copy(alpha = 0.45f))
                            }
                        }
                    }
                    if (hud.unlockedAbilities.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        for (ability in com.example.game.data.TraversalAbility.entries) {
                            if (ability.id in hud.unlockedAbilities) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0A1422))
                                        .border(1.dp, BronzeBorderBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        painter = painterResource(ability.iconRes),
                                        contentDescription = ability.title(language),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                    )
                                }
                            }
                        }
                    }
                }

                // Reality Shift active timer pill
                AnimatedVisibility(
                    visible = hud.memoryShiftRemaining > 0f,
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(400)),
                ) {
                    val shiftFrac = (hud.memoryShiftRemaining / hud.memoryShiftTotal.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EchoCyanDeep.copy(alpha = 0.84f),
                        border = BorderStroke(1.2.dp, BronzeBorderBright),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "${strings.realityTimerPrefix} ${kotlin.math.ceil(hud.memoryShiftRemaining).toInt()}s",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    letterSpacing = 1.1.sp,
                                    fontSize = 9.5.sp,
                                ),
                                color = ParchmentGold,
                            )
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AbyssBlack.copy(alpha = 0.72f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(shiftFrac)
                                        .height(4.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(EchoCyan, EmberGold),
                                            )
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // TOP-CENTER: Atmospheric Zone Banner fade-in/out (suppressed during boss fights to prevent overlap)
        AnimatedVisibility(
            visible = showZoneBanner && !hud.bossEncounterActive,
            enter = fadeIn(tween(550)),
            exit = fadeOut(tween(750)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = zoneTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 3.0.sp,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = ParchmentGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                RunicDivider(modifier = Modifier.width(164.dp), color = BronzeBorderBright, centerColor = EchoCyan)
            }
        }

        // TOP-RIGHT: Ornate counters, Map medallion, Codex medallion, Pause medallion
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (hud.totalEnemies > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GlassPanel,
                    border = BorderStroke(1.2.dp, BronzeBorderBright.copy(alpha = 0.85f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Canvas(modifier = Modifier.size(9.dp)) {
                            drawDiamondGem(Offset(size.width * 0.5f, size.height * 0.5f), 3.4.dp.toPx(), CrimsonVital)
                        }
                        Text(
                            text = "${hud.enemiesDefeated}/${hud.totalEnemies}",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 10.5.sp, letterSpacing = 0.8.sp),
                            color = MoonIvory,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = GlassPanel,
                border = BorderStroke(1.2.dp, BronzeBorderBright.copy(alpha = 0.85f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = EchoCyan,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "${hud.memoriesFound}/${hud.totalMemories}",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 10.5.sp, letterSpacing = 0.8.sp),
                        color = ParchmentGold,
                    )
                }
            }

            IconButton(
                onClick = onMapClick,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = codexStrings.tabMap }
                    .testTag("map_button"),
            ) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.btn_action_map),
                        contentDescription = codexStrings.tabMap,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val r = size.minDimension * 0.45f
                        drawCircle(BronzeBorderBright, radius = r, center = c, style = Stroke(width = 1.6.dp.toPx()))
                        for (i in 0..3) {
                            val rad = Math.toRadians(i * 90.0)
                            drawDiamondGem(
                                Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat()),
                                radius = 2.0.dp.toPx(),
                                color = if (i == 0) EchoCyan else BronzeBorderBright,
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(
                    onClick = onInventoryClick,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = codexStrings.hudCodexBtn }
                        .testTag("inventory_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xE0162B47), Color(0xF009111C)),
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = codexStrings.hudCodexBtn,
                            tint = if (hud.memoryShiftRemaining > 0f) EchoCyan else EmberGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            val r = size.minDimension * 0.47f
                            val ringCol = when {
                                hud.memoryShiftRemaining > 0f -> EchoCyan
                                hud.availableSkillPoints > 0 -> EmberGold
                                else -> BronzeBorderBright
                            }
                            drawCircle(ringCol, radius = r, center = c, style = Stroke(width = 1.6.dp.toPx()))
                            drawCircle(EchoCyan.copy(alpha = 0.35f), radius = r - 2.dp.toPx(), center = c, style = Stroke(width = 0.7.dp.toPx()))
                            for (i in 0..3) {
                                val rad = Math.toRadians(i * 90.0)
                                drawDiamondGem(
                                    Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat()),
                                    radius = 1.8.dp.toPx(),
                                    color = if (hud.availableSkillPoints > 0) EmberGold else EchoCyan,
                                )
                            }
                        }
                    }
                }
                if (hud.availableSkillPoints > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 5.dp, end = 5.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(EmberGold)
                            .border(1.dp, AbyssBlack, CircleShape),
                    )
                }
            }

            IconButton(
                onClick = onPauseClick,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = strings.controlPause }
                    .testTag("pause_button"),
            ) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.btn_action_pause),
                        contentDescription = strings.controlPause,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val r = size.minDimension * 0.45f
                        drawCircle(BronzeBorderBright, radius = r, center = c, style = Stroke(width = 1.6.dp.toPx()))
                        for (i in 0..3) {
                            val rad = Math.toRadians(i * 90.0)
                            drawDiamondGem(
                                Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat()),
                                radius = 2.0.dp.toPx(),
                                color = if (i == 0) EchoCyan else BronzeBorderBright,
                            )
                        }
                    }
                }
            }
        }

        // Compact Metroidvania Multi-Tier Zone Minimap beneath top-right controls
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = AbyssBlack.copy(alpha = 0.76f),
            border = BorderStroke(1.dp, BronzeBorderBright.copy(alpha = 0.75f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 56.dp)
                .testTag("world_minimap"),
        ) {
            val worldW = com.example.game.core.GameConfig.WORLD_WIDTH
            val pxNorm = (hud.posX / worldW).coerceIn(0f, 1f)
            Canvas(
                modifier = Modifier
                    .width(142.dp)
                    .height(20.dp)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                val w = size.width
                val h = size.height
                val topY = h * 0.20f
                val midY = h * 0.52f
                val botY = h * 0.84f
                val segs = listOf(
                    Triple(0f, 1140f / worldW, Color(0xFF3A526B)),
                    Triple(1140f / worldW, 2480f / worldW, Color(0xFF2D7062)),
                    Triple(2480f / worldW, 3840f / worldW, Color(0xFF56647B)),
                    Triple(3840f / worldW, 4960f / worldW, if (hud.bossDefeated) Color(0xFF6EE7B7) else Color(0xFF94333E)),
                    Triple(4960f / worldW, 6080f / worldW, Color(0xFF59488B)),
                    Triple(6080f / worldW, 1f, if (hud.bellkeeperDefeated) Color(0xFF6EE7B7) else Color(0xFF814794)),
                )
                val sw = 2.6.dp.toPx()
                val subSw = 1.9.dp.toPx()
                // Upper High Canopy tier
                drawLine(Color(0xFF367887), Offset(w * (2120f / worldW), topY), Offset(w * (3380f / worldW), topY), strokeWidth = subSw)
                // Main horizon tier
                for ((start, end, col) in segs) {
                    drawLine(col, Offset(w * start, midY), Offset(w * end, midY), strokeWidth = sw)
                }
                // Lower Crypt Underground & Undercrypt tier
                drawLine(Color(0xFF2B606E), Offset(0f, botY), Offset(w * (2060f / worldW), botY), strokeWidth = subSw)

                val playerTierY = when (hud.currentZone) {
                    ZoneId.HIGH_CANOPY -> topY
                    ZoneId.CRYPT_UNDERGROUND, ZoneId.UNDERCRYPT -> botY
                    else -> midY
                }
                drawDiamondGem(Offset(w * pxNorm, playerTierY), 2.8.dp.toPx(), EchoCyan)
                drawDiamondGem(
                    center = Offset(w * (4520f / worldW), midY),
                    radius = 2.1.dp.toPx(),
                    color = if (hud.bossDefeated) Color(0xFF6EE7B7) else EmberGold,
                )
                drawDiamondGem(
                    center = Offset(w * (6760f / worldW), midY),
                    radius = 2.1.dp.toPx(),
                    color = if (hud.bellkeeperDefeated) Color(0xFF6EE7B7) else Color(0xFFC4B5FD),
                )
            }
        }

        // Short cinematic boss introduction banner on arena entry (clear of portrait & touch buttons)
        AnimatedVisibility(
            visible = hud.bossIntroActive && hud.activeBossId != BellkeeperBoss.BOSS_ID,
            enter = fadeIn(tween(380)),
            exit = fadeOut(tween(520)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 82.dp)
                .testTag("boss_intro_banner"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0xD8060C16), Color(0xD8060C16), Color.Transparent),
                        )
                    )
                    .padding(horizontal = 36.dp, vertical = 10.dp),
            ) {
                Text(
                    text = strings.zoneBossSanctum,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.6.sp, fontSize = 9.5.sp),
                    color = EchoCyan,
                )
                Text(
                    text = strings.bossGuardianName,
                    style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 3.2.sp, fontSize = 18.sp),
                    color = ParchmentGold,
                )
                RunicDivider(
                    color = BronzeBorderBright,
                    centerColor = EchoCyan,
                    modifier = Modifier.width(220.dp),
                )
            }
        }

        // Reference-matched Ornate Boss Health Bar anchored cleanly at bottom-center (between joystick & buttons)
        AnimatedVisibility(
            visible = hud.bossEncounterActive,
            enter = fadeIn(tween(450)),
            exit = fadeOut(tween(600)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .testTag("boss_health_bar"),
        ) {
            val hpFrac = (hud.bossHp.toFloat() / hud.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
            val isBellkeeper = hud.activeBossId == BellkeeperBoss.BOSS_ID
            val silverViolet = Color(0xFFC4B5FD)
            val bossNameText = if (isBellkeeper) strings.bossBellkeeperName else strings.bossGuardianName
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = bossNameText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 1.9.sp,
                            fontSize = 12.5.sp,
                        ),
                        color = when {
                            isBellkeeper && hud.bossPhase >= 2 -> CrimsonVital
                            isBellkeeper -> silverViolet
                            hud.bossPhase >= 2 -> EmberGold
                            else -> ParchmentGold
                        },
                        maxLines = 1,
                    )
                    if (hud.bossPhase >= 2 || hud.bossStaggered) {
                        Text(
                            text = if (hud.bossStaggered) "✦" else "${strings.bossPhasePrefix} ${GameStrings.roman(hud.bossPhase)}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp, fontSize = 9.sp),
                            color = EchoCyan,
                            maxLines = 1,
                        )
                    }
                }
                // Elongated antique-bronze pointed frame with red-crimson flame fill & cyan rune filigree
                val frameColor = if (isBellkeeper) silverViolet else BronzeBorderBright
                val fillColors = if (isBellkeeper) {
                    if (hud.bossPhase >= 2) {
                        listOf(Color(0xFF421C52), CrimsonVital, silverViolet)
                    } else {
                        listOf(Color(0xFF28204A), Color(0xFF7B6DA8), silverViolet)
                    }
                } else {
                    if (hud.bossPhase >= 2) {
                        listOf(Color(0xFF6B0F18), FlameCrimson, FlameOrange, EmberGold)
                    } else {
                        listOf(Color(0xFF5A0D14), FlameCrimson, Color(0xFFD63B28))
                    }
                }
                Canvas(
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 336.dp)
                        .fillMaxWidth(0.40f)
                        .height(26.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val barMidY = 11.dp.toPx()
                    val inset = 13.dp.toPx()
                    val topY = 3.5.dp.toPx()
                    val botY = 18.5.dp.toPx()

                    // Subtle cyan rune filigree under left, right, and center of the gilded bar
                    val filigreeColor = if (hud.bossPhase >= 2) Color(0xFF42F2FF) else EchoCyan
                    for (fx in listOf(w * 0.22f, w * 0.78f)) {
                        drawLine(
                            color = filigreeColor.copy(alpha = 0.72f),
                            start = Offset(fx - 18.dp.toPx(), botY + 2.dp.toPx()),
                            end = Offset(fx + 18.dp.toPx(), botY + 2.dp.toPx()),
                            strokeWidth = 1.1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawDiamondGem(Offset(fx, botY + 2.dp.toPx()), radius = 2.4.dp.toPx(), color = filigreeColor)
                    }

                    val barPath = Path().apply {
                        moveTo(inset, topY)
                        lineTo(w - inset, topY)
                        lineTo(w - 1.dp.toPx(), barMidY)
                        lineTo(w - inset, botY)
                        lineTo(inset, botY)
                        lineTo(1.dp.toPx(), barMidY)
                        close()
                    }
                    // Outer dark shadow halo
                    drawPath(
                        barPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xF8070B12), Color(0xF8151218), Color(0xF804060B)),
                        ),
                    )

                    val fillLeft = inset + 2.dp.toPx()
                    val fillRightMax = w - inset - 2.dp.toPx()
                    val fillW = (fillRightMax - fillLeft) * hpFrac
                    if (fillW > 1.5.dp.toPx()) {
                        val fPath = Path().apply {
                            moveTo(fillLeft, topY + 2.dp.toPx())
                            lineTo(fillLeft + fillW, topY + 2.dp.toPx())
                            lineTo(fillLeft + fillW, botY - 2.dp.toPx())
                            lineTo(fillLeft, botY - 2.dp.toPx())
                            close()
                        }
                        drawPath(
                            fPath,
                            brush = Brush.horizontalGradient(
                                colors = fillColors,
                                startX = fillLeft,
                                endX = fillLeft + fillW,
                            ),
                        )
                        // Specular top bevel sheen
                        drawLine(
                            color = Color.White.copy(alpha = 0.42f),
                            start = Offset(fillLeft + 2.dp.toPx(), topY + 3.2.dp.toPx()),
                            end = Offset(fillLeft + fillW - 2.dp.toPx(), topY + 3.2.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx(),
                        )
                    }

                    // Double antique-bronze gilded bevel
                    drawPath(barPath, color = BronzeBorder.copy(alpha = 0.9f), style = Stroke(width = 3.0.dp.toPx()))
                    drawPath(barPath, color = frameColor, style = Stroke(width = 1.4.dp.toPx()))

                    // Phase 2 threshold notch at 50% HP (matching 2-phase Rootbound Guardian & Bellkeeper)
                    val notchX = fillLeft + (fillRightMax - fillLeft) * 0.50f
                    drawLine(
                        color = AbyssBlack.copy(alpha = 0.85f),
                        start = Offset(notchX, topY + 1.dp.toPx()),
                        end = Offset(notchX, botY - 1.dp.toPx()),
                        strokeWidth = 1.6.dp.toPx(),
                    )
                    // Central bottom gothic diamond finial with cyan core
                    drawDiamondGem(Offset(w * 0.5f, botY + 2.2.dp.toPx()), radius = 4.2.dp.toPx(), color = frameColor)
                    drawDiamondGem(Offset(w * 0.5f, botY + 2.2.dp.toPx()), radius = 2.0.dp.toPx(), color = filigreeColor)

                    // Pointed end-cap cyan/gold diamond finials
                    for (fx in listOf(7.dp.toPx(), w - 7.dp.toPx())) {
                        drawDiamondGem(Offset(fx, barMidY), radius = 3.4.dp.toPx(), color = frameColor)
                        drawDiamondGem(Offset(fx, barMidY), radius = 1.6.dp.toPx(), color = filigreeColor)
                    }
                }
                // Compact stagger bar tucked directly underneath the bottom boss bar
                Canvas(
                    modifier = Modifier
                        .width(160.dp)
                        .height(5.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.5f
                    val stFrac = if (hud.bossStaggered) 1f else hud.bossStagger.coerceIn(0f, 1f)
                    val tip = 3.dp.toPx()
                    val stPath = Path().apply {
                        moveTo(tip, 0.5.dp.toPx())
                        lineTo(w - tip, 0.5.dp.toPx())
                        lineTo(w, midY)
                        lineTo(w - tip, h - 0.5.dp.toPx())
                        lineTo(tip, h - 0.5.dp.toPx())
                        lineTo(0f, midY)
                        close()
                    }
                    drawPath(stPath, color = AbyssBlack.copy(alpha = 0.80f))
                    val fw = (w - tip * 2.2f) * stFrac
                    if (fw > 1.dp.toPx()) {
                        drawRect(
                            color = if (hud.bossStaggered) EchoCyan else frameColor.copy(alpha = 0.88f),
                            topLeft = Offset(tip * 1.1f, 1.dp.toPx()),
                            size = Size(fw, h - 2.dp.toPx()),
                        )
                    }
                    drawPath(stPath, color = BronzeBorderBright.copy(alpha = 0.65f), style = Stroke(width = 0.8.dp.toPx()))
                }
            }
        }

        // Toast Notification (lifted cleanly above bottom boss health bar during encounters)
        AnimatedVisibility(
            visible = hud.toastMessageKey != null,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(500)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (hud.bossEncounterActive) 76.dp else 26.dp),
        ) {
            val messageText = when (hud.toastMessageKey) {
                ToastMessage.CHECKPOINT_SAVED -> strings.toastCheckpoint
                ToastMessage.MEMORY_ECHO -> strings.toastMemoryEcho
                ToastMessage.REALITY_SHIFTED -> hud.customToastText ?: strings.toastRealityShifted
                ToastMessage.REWARD_UNLOCKED -> hud.customToastText ?: strings.toastCheckpoint
                null -> ""
            }
            val toastTint = when (hud.toastMessageKey) {
                ToastMessage.MEMORY_ECHO, ToastMessage.REALITY_SHIFTED -> EchoCyan
                ToastMessage.CHECKPOINT_SAVED, ToastMessage.REWARD_UNLOCKED -> EmberGold
                null -> MoonIvory
            }
            OrnamentalPanel(
                borderColor = if (toastTint == EchoCyan) EchoCyan.copy(alpha = 0.85f) else BronzeBorderBright,
                accentGlow = toastTint,
                gemColor = toastTint,
                cornerLength = 9.dp,
                showCornerGems = false,
            ) {
                Text(
                    text = messageText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 12.sp,
                        letterSpacing = 0.8.sp,
                    ),
                    color = toastTint,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                )
            }
        }

        // Optional Technical Debug Telemetry Overlay (shifted safely below taller ornate Warden cluster)
        if (showDebugHud) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AbyssBlack.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, EchoCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 104.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = "FPS ${hud.fps} | PART ${hud.activeParticles} | ${hud.wardenState.name}",
                        color = EchoCyan,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = "POS (${hud.posX.toInt()}, ${hud.posY.toInt()}) VEL (${hud.velX.toInt()}, ${hud.velY.toInt()})",
                        color = AshGrey,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = "GND ${hud.onGround} | COY ${"%.2f".format(hud.coyoteRemaining)} | BUF ${"%.2f".format(hud.jumpBufferRemaining)} | 2J ${hud.canDoubleJump}",
                        color = AshGrey,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}
