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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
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
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EmberGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderMuted
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MoonIvory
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
        ZoneId.GLADE -> strings.zoneGlade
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
        // TOP-LEFT: Extracted Warden portrait medallion + gothic beveled HP bar, Echo bar & diamond runes
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val hpFraction = (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val isLowHp = hpFraction <= 0.30f && hpFraction > 0f
            val portraitRingColor = when {
                isLowHp -> CrimsonVital.copy(alpha = 0.65f + 0.35f * hudPulse)
                hud.memoryShiftRemaining > 0f -> EmberGold
                else -> BronzeBorderBright
            }

            // Extracted horned Warden mask portrait inside ONE crisp antique-bronze bezel
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .semantics { contentDescription = codexStrings.tabEquipment },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF17263A), Color(0xFF0A101B), AbyssBlack),
                            )
                        ),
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
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    val r = size.minDimension * 0.44f
                    if (isLowHp || hud.memoryShiftRemaining > 0f) {
                        drawCircle(
                            color = portraitRingColor.copy(alpha = 0.30f),
                            radius = r + 3.2f,
                            center = c,
                            style = Stroke(width = 3.2f),
                        )
                    }
                    drawCircle(
                        color = portraitRingColor,
                        radius = r,
                        center = c,
                        style = Stroke(width = 2.6f),
                    )
                    val rivetR = 3.2f
                    for (i in 0..3) {
                        val rad = Math.toRadians(i * 90.0)
                        val rx = c.x + (cos(rad) * r).toFloat()
                        val ry = c.y + (sin(rad) * r).toFloat()
                        val d = Path().apply {
                            moveTo(rx, ry - rivetR)
                            lineTo(rx + rivetR, ry)
                            lineTo(rx, ry + rivetR)
                            lineTo(rx - rivetR, ry)
                            close()
                        }
                        drawPath(d, color = portraitRingColor)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Gothic beveled 5-segment ruby/crimson Health Bar with spear/diamond right finial
                val segments = 5
                val echoFraction = (hud.echoEnergy / hud.maxEcho.coerceAtLeast(1f)).coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .width(206.dp)
                        .height(21.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val bodyRight = w - 12f
                    val midY = h * 0.5f
                    val topY = 2.5f
                    val botY = h - 2.5f

                    val framePath = Path().apply {
                        moveTo(0f, topY)
                        lineTo(bodyRight - 6f, topY)
                        lineTo(bodyRight + 10f, midY)
                        lineTo(bodyRight - 6f, botY)
                        lineTo(0f, botY)
                        close()
                    }
                    if (isLowHp) {
                        drawPath(
                            framePath,
                            color = CrimsonVital.copy(alpha = 0.25f + 0.28f * hudPulse),
                            style = Stroke(width = 5.5f),
                        )
                    }
                    // Dark obsidian inner chamber
                    drawPath(
                        framePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xF00B111C), Color(0xF5190A10), Color(0xF006080F)),
                        ),
                        style = Fill,
                    )

                    // 5 faceted ruby-crimson segments clipped neatly inside the gothic bevel
                    val padLeft = 4f
                    val padRight = bodyRight - 8f
                    val segGap = 3.2f
                    val usableW = (padRight - padLeft - segGap * (segments - 1)).coerceAtLeast(20f)
                    val segW = usableW / segments
                    val segTop = topY + 2.8f
                    val segBot = botY - 2.8f
                    val segH = (segBot - segTop).coerceAtLeast(4f)
                    val skew = 3.2f

                    for (i in 0 until segments) {
                        val sx = padLeft + i * (segW + segGap)
                        val segStart = i.toFloat() / segments
                        val segEnd = (i + 1).toFloat() / segments
                        val segFill = ((hpFraction - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)

                        val bgSeg = Path().apply {
                            moveTo(sx + skew, segTop)
                            lineTo(sx + segW + skew * 0.4f, segTop)
                            lineTo(sx + segW - skew * 0.4f, segBot)
                            lineTo(sx, segBot)
                            close()
                        }
                        drawPath(bgSeg, color = Color(0xFF210E14))

                        if (segFill > 0f) {
                            val fw = segW * segFill
                            val fillSeg = Path().apply {
                                moveTo(sx + skew, segTop)
                                lineTo(sx + fw + skew * 0.4f, segTop)
                                lineTo(sx + fw - skew * 0.4f, segBot)
                                lineTo(sx, segBot)
                                close()
                            }
                            drawPath(
                                fillSeg,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFFF8894), CrimsonVital, Color(0xFF8E1422), CrimsonDark),
                                    startY = segTop,
                                    endY = segBot,
                                ),
                            )
                            // Crisp glass specular strip across top edge of ruby crystal
                            drawLine(
                                color = Color.White.copy(alpha = 0.45f),
                                start = Offset(sx + skew + 1.5f, segTop + 1.6f),
                                end = Offset(sx + fw + skew * 0.2f - 1f, segTop + 1.6f),
                                strokeWidth = 1.4f,
                            )
                        }
                        // Facet divider shadow
                        if (i < segments - 1) {
                            val dx = sx + segW + segGap * 0.5f
                            drawLine(
                                color = BronzeBorder.copy(alpha = 0.65f),
                                start = Offset(dx + skew * 0.35f, topY + 1.2f),
                                end = Offset(dx - skew * 0.35f, botY - 1.2f),
                                strokeWidth = 1.2f,
                            )
                        }
                    }

                    // Antique bronze outer gothic bezel & spear-tip diamond cap
                    drawPath(
                        framePath,
                        color = if (isLowHp) CrimsonVital.copy(alpha = 0.65f + 0.35f * hudPulse) else BronzeBorderBright,
                        style = Stroke(width = 2.0f),
                    )
                    drawLine(
                        color = Color(0xFFF6DEB0).copy(alpha = 0.5f),
                        start = Offset(2f, topY + 1f),
                        end = Offset(bodyRight - 8f, topY + 1f),
                        strokeWidth = 0.9f,
                    )
                    // Glowing ruby jewel inside spear finial
                    val gemC = Offset(bodyRight - 1.5f, midY)
                    val gemR = 3.2f
                    val gemPath = Path().apply {
                        moveTo(gemC.x, gemC.y - gemR)
                        lineTo(gemC.x + gemR, gemC.y)
                        lineTo(gemC.x, gemC.y + gemR)
                        lineTo(gemC.x - gemR, gemC.y)
                        close()
                    }
                    drawPath(gemPath, color = if (hpFraction >= 0.99f) Color(0xFFFFA3AD) else BronzeBorder)
                    // Inner bottom subtle highlight
                    if (segH > 0f) {
                        drawLine(
                            color = BronzeBorder.copy(alpha = 0.45f),
                            start = Offset(0f, botY + 0.5f),
                            end = Offset(bodyRight - 8f, botY + 0.5f),
                            strokeWidth = 0.8f,
                        )
                    }
                }

                // Tapered gothic Echo Energy bar with electric-cyan glow & spear tip
                Canvas(
                    modifier = Modifier
                        .width(172.dp)
                        .height(12.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val bodyRight = w - 10f
                    val midY = h * 0.5f
                    val topY = 1.5f
                    val botY = h - 1.5f

                    val frame = Path().apply {
                        moveTo(0f, topY)
                        lineTo(bodyRight - 5f, topY)
                        lineTo(bodyRight + 8f, midY)
                        lineTo(bodyRight - 5f, botY)
                        lineTo(0f, botY)
                        close()
                    }
                    drawPath(frame, color = Color(0xF007111F))

                    val fillLeft = 2.5f
                    val fillMaxW = (bodyRight - 6f - fillLeft).coerceAtLeast(10f)
                    val fillW = fillMaxW * echoFraction
                    if (fillW > 1.5f) {
                        val fillRect = Path().apply {
                            moveTo(fillLeft, topY + 2f)
                            lineTo(fillLeft + fillW, topY + 2f)
                            lineTo(fillLeft + fillW - 1.6f, botY - 2f)
                            lineTo(fillLeft, botY - 2f)
                            close()
                        }
                        drawPath(
                            fillRect,
                            brush = Brush.horizontalGradient(
                                colors = listOf(EchoCyanDeep, EchoCyan, Color(0xFFD6F9FF)),
                                startX = fillLeft,
                                endX = fillLeft + fillW,
                            ),
                        )
                        // Leading edge diamond spark
                        val sx = fillLeft + fillW
                        drawCircle(
                            color = EchoCyan.copy(alpha = 0.65f),
                            radius = 5.5f,
                            center = Offset(sx, midY),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 1.9f,
                            center = Offset(sx, midY),
                        )
                    }

                    drawPath(frame, color = BronzeBorderBright.copy(alpha = 0.9f), style = Stroke(width = 1.5f))
                }

                // 3 faceted diamond rune pips beneath Echo bar
                Row(
                    modifier = Modifier.padding(start = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val litCount = when {
                        hud.memoryShiftRemaining > 0f -> 3
                        else -> hud.memoriesFound.coerceIn(0, 3)
                    }
                    for (i in 0 until 3) {
                        val lit = i < litCount
                        val pipColor = if (hud.memoryShiftRemaining > 0f) EmberGold else EchoCyan
                        Canvas(modifier = Modifier.size(11.dp)) {
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            val r = size.minDimension * 0.44f
                            val diamond = Path().apply {
                                moveTo(c.x, c.y - r)
                                lineTo(c.x + r, c.y)
                                lineTo(c.x, c.y + r)
                                lineTo(c.x - r, c.y)
                                close()
                            }
                            if (lit) {
                                drawCircle(pipColor.copy(alpha = 0.35f + 0.15f * hudPulse), radius = r * 1.45f, center = c)
                                drawPath(diamond, color = pipColor)
                                drawPath(diamond, color = Color.White.copy(alpha = 0.8f), style = Stroke(width = 0.9f))
                            } else {
                                drawPath(diamond, color = AbyssBlack.copy(alpha = 0.88f))
                                drawPath(diamond, color = BronzeBorder.copy(alpha = 0.88f), style = Stroke(width = 1.2f))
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
                        shape = RoundedCornerShape(10.dp),
                        color = EchoCyanDeep.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, EchoCyan),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "${strings.realityTimerPrefix} ${kotlin.math.ceil(hud.memoryShiftRemaining).toInt()}s",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.2.sp,
                                    fontSize = 10.sp,
                                ),
                                color = MoonIvory,
                            )
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AbyssBlack.copy(alpha = 0.65f)),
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

        // TOP-CENTER: Atmospheric Zone Banner fade-in/out
        AnimatedVisibility(
            visible = showZoneBanner,
            enter = fadeIn(tween(550)),
            exit = fadeOut(tween(750)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = zoneTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 3.2.sp,
                        fontSize = 14.sp,
                    ),
                    color = MoonIvory,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(140.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, EchoCyan.copy(alpha = 0.8f), Color.Transparent),
                            )
                        ),
                )
            }
        }

        // TOP-RIGHT: Enemies defeated, Memory counter & Pause button
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (hud.totalEnemies > 0) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassPanel,
                    border = BorderStroke(1.dp, GlassBorderMuted),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CrimsonVital),
                        )
                        Text(
                            text = "${hud.enemiesDefeated}/${hud.totalEnemies}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MoonIvory,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = GlassPanel,
                border = BorderStroke(1.dp, GlassBorderMuted),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = EchoCyan,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${hud.memoriesFound}/${hud.totalMemories}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MoonIvory,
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
                        val r = size.minDimension * 0.46f
                        drawCircle(BronzeBorderBright, radius = r, center = c, style = Stroke(width = 2.0f))
                        val rivetR = 2.4f
                        for (i in 0..3) {
                            val rad = Math.toRadians(i * 90.0)
                            val rx = c.x + (cos(rad) * r).toFloat()
                            val ry = c.y + (sin(rad) * r).toFloat()
                            val d = Path().apply {
                                moveTo(rx, ry - rivetR)
                                lineTo(rx + rivetR, ry)
                                lineTo(rx, ry + rivetR)
                                lineTo(rx - rivetR, ry)
                                close()
                            }
                            drawPath(d, color = BronzeBorderBright)
                        }
                    }
                }
            }

            Box {
                IconButton(
                    onClick = onInventoryClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xCC162942), Color(0xE60B121D)),
                            )
                        )
                        .border(
                            1.5.dp,
                            when {
                                hud.memoryShiftRemaining > 0f -> EchoCyan
                                hud.availableSkillPoints > 0 -> EmberGold
                                else -> BronzeBorderBright
                            },
                            CircleShape,
                        )
                        .padding(2.5.dp)
                        .border(0.8.dp, EchoCyan.copy(alpha = 0.45f), CircleShape)
                        .testTag("inventory_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = codexStrings.hudCodexBtn,
                        tint = if (hud.memoryShiftRemaining > 0f) EchoCyan else EmberGold,
                        modifier = Modifier.size(21.dp),
                    )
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
                        val r = size.minDimension * 0.46f
                        drawCircle(BronzeBorderBright, radius = r, center = c, style = Stroke(width = 2.0f))
                        val rivetR = 2.4f
                        for (i in 0..3) {
                            val rad = Math.toRadians(i * 90.0)
                            val rx = c.x + (cos(rad) * r).toFloat()
                            val ry = c.y + (sin(rad) * r).toFloat()
                            val d = Path().apply {
                                moveTo(rx, ry - rivetR)
                                lineTo(rx + rivetR, ry)
                                lineTo(rx, ry + rivetR)
                                lineTo(rx - rivetR, ry)
                                close()
                            }
                            drawPath(d, color = BronzeBorderBright)
                        }
                    }
                }
            }
        }

        // Compact Metroidvania Zone Strip Minimap beneath top-right controls
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = AbyssBlack.copy(alpha = 0.66f),
            border = BorderStroke(1.dp, GlassBorderMuted),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 56.dp)
                .testTag("world_minimap"),
        ) {
            val worldW = com.example.game.core.GameConfig.WORLD_WIDTH
            val pxNorm = (hud.posX / worldW).coerceIn(0f, 1f)
            Canvas(
                modifier = Modifier
                    .width(136.dp)
                    .height(14.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                val w = size.width
                val midY = size.height * 0.5f
                // Six biome segments covering 0 .. 7200f
                val segs = listOf(
                    Triple(0f, 1140f / worldW, Color(0xFF33475C)),
                    Triple(1140f / worldW, 2480f / worldW, Color(0xFF2D6257)),
                    Triple(2480f / worldW, 3840f / worldW, Color(0xFF4B5568)),
                    Triple(3840f / worldW, 4960f / worldW, if (hud.bossDefeated) Color(0xFF6EE7B7) else Color(0xFF7A2D36)),
                    Triple(4960f / worldW, 6080f / worldW, Color(0xFF4A3D73)),
                    Triple(6080f / worldW, 1f, if (hud.bellkeeperDefeated) Color(0xFF6EE7B7) else Color(0xFF6B3C7A)),
                )
                for ((start, end, col) in segs) {
                    drawLine(col, Offset(w * start, midY), Offset(w * end, midY), strokeWidth = 4f)
                }
                // Live player dot
                drawCircle(color = EchoCyan, radius = 3.6f, center = Offset(w * pxNorm, midY))
                // Rootbound Guardian beacon
                drawCircle(
                    color = if (hud.bossDefeated) Color(0xFF6EE7B7) else EmberGold,
                    radius = 2.6f,
                    center = Offset(w * (4520f / worldW), midY),
                )
                // Hollow Bellkeeper beacon
                drawCircle(
                    color = if (hud.bellkeeperDefeated) Color(0xFF6EE7B7) else Color(0xFFC4B5FD),
                    radius = 2.6f,
                    center = Offset(w * (6760f / worldW), midY),
                )
            }
        }

        // Dramatic Boss Health Bar (anchored cleanly near top-center below safe area)
        AnimatedVisibility(
            visible = hud.bossEncounterActive,
            enter = fadeIn(tween(450)),
            exit = fadeOut(tween(600)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 34.dp)
                .testTag("boss_health_bar"),
        ) {
            val hpFrac = (hud.bossHp.toFloat() / hud.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
            val isBellkeeper = hud.activeBossId == BellkeeperBoss.BOSS_ID
            val silverViolet = Color(0xFFC4B5FD)
            val bossNameText = if (isBellkeeper) strings.bossBellkeeperName else strings.bossGuardianName
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = bossNameText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 2.6.sp,
                            fontSize = 13.sp,
                        ),
                        color = when {
                            isBellkeeper && hud.bossPhase >= 2 -> CrimsonVital
                            isBellkeeper -> silverViolet
                            hud.bossPhase >= 3 -> CrimsonVital
                            else -> EmberGold
                        },
                    )
                    Text(
                        text = "${strings.bossPhasePrefix} ${GameStrings.roman(hud.bossPhase)}",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontSize = 10.sp),
                        color = if (hud.bossStaggered) EchoCyan else MoonIvory.copy(alpha = 0.85f),
                    )
                }
                // Ornate gothic Boss Health Bar with spear/diamond finials & diamond phase dividers
                val frameColor = if (isBellkeeper) silverViolet else BronzeBorderBright
                val fillColors = if (isBellkeeper) {
                    if (hud.bossPhase >= 2) {
                        listOf(Color(0xFF421C52), CrimsonVital, silverViolet)
                    } else {
                        listOf(Color(0xFF28204A), Color(0xFF7B6DA8), silverViolet)
                    }
                } else {
                    when (hud.bossPhase) {
                        3 -> listOf(Color(0xFF6B0F1D), CrimsonVital, EmberGold)
                        2 -> listOf(CrimsonDark, Color(0xFFD97C3A), EmberGold)
                        else -> listOf(Color(0xFF1A4A3E), Color(0xFF3E9C81), EchoCyan)
                    }
                }
                Canvas(
                    modifier = Modifier
                        .width(368.dp)
                        .height(22.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.5f
                    val inset = 14f
                    val topY = 3.5f
                    val botY = h - 3.5f

                    val barPath = Path().apply {
                        moveTo(inset, topY)
                        lineTo(w - inset, topY)
                        lineTo(w - 2f, midY)
                        lineTo(w - inset, botY)
                        lineTo(inset, botY)
                        lineTo(2f, midY)
                        close()
                    }
                    // Inner obsidian trough
                    drawPath(
                        barPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xF2080D16), Color(0xF215121B), Color(0xF205080E)),
                        ),
                    )

                    val fillLeft = inset + 2f
                    val fillRightMax = w - inset - 2f
                    val fillW = (fillRightMax - fillLeft) * hpFrac
                    if (fillW > 2f) {
                        val fPath = Path().apply {
                            moveTo(fillLeft, topY + 2.4f)
                            lineTo(fillLeft + fillW, topY + 2.4f)
                            lineTo(fillLeft + fillW, botY - 2.4f)
                            lineTo(fillLeft, botY - 2.4f)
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
                        // Specular glass highlight strip
                        drawLine(
                            color = Color.White.copy(alpha = 0.40f),
                            start = Offset(fillLeft + 2f, topY + 4f),
                            end = Offset(fillLeft + fillW - 2f, topY + 4f),
                            strokeWidth = 1.6f,
                        )
                    }

                    // Antique bronze gothic outer bezel
                    drawPath(barPath, color = frameColor, style = Stroke(width = 2.0f))

                    // Phase diamond dividers (50% for Bellkeeper, 33%/66% for Guardian)
                    val notches = if (isBellkeeper) listOf(0.50f) else listOf(0.33f, 0.66f)
                    for (nf in notches) {
                        val nx = fillLeft + (fillRightMax - fillLeft) * nf
                        drawLine(
                            color = AbyssBlack.copy(alpha = 0.85f),
                            start = Offset(nx, topY + 1f),
                            end = Offset(nx, botY - 1f),
                            strokeWidth = 2.2f,
                        )
                        val d = Path().apply {
                            moveTo(nx, midY - 4.2f)
                            lineTo(nx + 4.2f, midY)
                            lineTo(nx, midY + 4.2f)
                            lineTo(nx - 4.2f, midY)
                            close()
                        }
                        drawPath(d, color = frameColor)
                    }

                    // Glowing diamond finials on left & right tips
                    for (fx in listOf(8f, w - 8f)) {
                        val fin = Path().apply {
                            moveTo(fx, midY - 4.6f)
                            lineTo(fx + 4.6f, midY)
                            lineTo(fx, midY + 4.6f)
                            lineTo(fx - 4.6f, midY)
                            close()
                        }
                        drawPath(fin, color = frameColor)
                        drawCircle(Color.White.copy(alpha = 0.8f), radius = 1.4f, center = Offset(fx, midY))
                    }
                }
                // Compact gothic stagger meter beneath boss HP
                Canvas(
                    modifier = Modifier
                        .width(232.dp)
                        .height(7.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.5f
                    val stFrac = if (hud.bossStaggered) 1f else hud.bossStagger.coerceIn(0f, 1f)
                    val stPath = Path().apply {
                        moveTo(6f, 1f)
                        lineTo(w - 6f, 1f)
                        lineTo(w, midY)
                        lineTo(w - 6f, h - 1f)
                        lineTo(6f, h - 1f)
                        lineTo(0f, midY)
                        close()
                    }
                    drawPath(stPath, color = AbyssBlack.copy(alpha = 0.78f))
                    val fw = (w - 14f) * stFrac
                    if (fw > 1f) {
                        drawRect(
                            color = if (hud.bossStaggered) EchoCyan else frameColor.copy(alpha = 0.9f),
                            topLeft = Offset(7f, 2f),
                            size = androidx.compose.ui.geometry.Size(fw, h - 4f),
                        )
                    }
                    drawPath(stPath, color = BronzeBorder.copy(alpha = 0.65f), style = Stroke(width = 1.0f))
                }
            }
        }

        // Toast Notification (Shrine linked / Memory Fragment lore line)
        AnimatedVisibility(
            visible = hud.toastMessageKey != null,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(500)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp),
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
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GlassPanel,
                border = BorderStroke(1.dp, if (toastTint == EchoCyan) EchoCyan.copy(alpha = 0.7f) else GlassBorder),
            ) {
                Text(
                    text = messageText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = toastTint,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }

        // Optional Technical Debug Telemetry Overlay
        if (showDebugHud) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AbyssBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, EchoCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 56.dp),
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
