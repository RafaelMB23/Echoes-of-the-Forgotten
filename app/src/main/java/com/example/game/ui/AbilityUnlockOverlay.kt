package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.AppLanguage
import com.example.game.data.TraversalAbility
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.ParchmentGold
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ornate Metroidvania ability-acquisition showcase modal matching the unified
 * dark-fantasy bronze & cyan visual language. Displays the extracted ability
 * medallion, lore, and touch + keyboard controls without clipping on 16:9 screens.
 */
@Composable
fun AbilityUnlockOverlay(
    ability: TraversalAbility,
    language: AppLanguage = AppLanguage.PT_BR,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val eyebrow = if (language == AppLanguage.PT_BR) {
        "NOVA HABILIDADE DESBLOQUEADA"
    } else {
        "NEW ABILITY UNLOCKED"
    }
    val touchLabel = if (language == AppLanguage.PT_BR) "CONTROLES TOUCH" else "TOUCH CONTROLS"
    val keyLabel = if (language == AppLanguage.PT_BR) "TECLADO" else "KEYBOARD"
    val continueLabel = if (language == AppLanguage.PT_BR) "CONTINUAR" else "CONTINUE"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0.22f), AbyssBlack.copy(alpha = 0.88f)),
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("ability_unlock_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        OrnamentalPanel(
            borderColor = BronzeBorderBright,
            accentGlow = EchoCyan,
            gemColor = EchoCyan,
            backgroundAlpha = 0.96f,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.92f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.6.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = EchoCyan,
                    textAlign = TextAlign.Center,
                )

                // Extracted ability medallion with antique-bronze bezel & cyan diamond studs
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val glowR = size.minDimension * 0.50f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(EchoCyan.copy(alpha = 0.42f), Color.Transparent),
                                center = c,
                                radius = glowR,
                            ),
                            radius = glowR,
                            center = c,
                        )
                    }
                    Image(
                        painter = painterResource(id = ability.iconRes),
                        contentDescription = ability.title(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, BronzeBorderBright, CircleShape),
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val r = 40.dp.toPx()
                        drawCircle(
                            color = BronzeBorderBright,
                            radius = r,
                            center = c,
                            style = Stroke(width = 1.8.dp.toPx()),
                        )
                        for (i in 0..3) {
                            val rad = Math.toRadians(i * 90.0)
                            drawDiamondGem(
                                center = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat()),
                                radius = 3.4.dp.toPx(),
                                color = EchoCyan,
                            )
                        }
                    }
                }

                Text(
                    text = ability.title(language),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        letterSpacing = 2.8.sp,
                        fontSize = 20.sp,
                    ),
                    color = EmberGold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = ability.subtitle(language).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = ParchmentGold,
                    textAlign = TextAlign.Center,
                )

                RunicDivider(
                    color = BronzeBorderBright.copy(alpha = 0.8f),
                    centerColor = EchoCyan,
                    modifier = Modifier.padding(vertical = 2.dp),
                )

                Text(
                    text = ability.lore(language),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = MoonIvory,
                    textAlign = TextAlign.Center,
                )

                // Touch + Keyboard how-to-use plaques
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ControlInstructionCard(
                        header = touchLabel,
                        body = ability.howToTouch(language),
                        modifier = Modifier.weight(1f),
                    )
                    ControlInstructionCard(
                        header = keyLabel,
                        body = ability.howToKey(language),
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                OrnamentalButton(
                    text = continueLabel,
                    onClick = onDismiss,
                    variant = OrnamentalButtonVariant.GOLD,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ability_unlock_continue",
                )
            }
        }
    }
}

@Composable
private fun ControlInstructionCard(
    header: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xCC0A1320),
        border = BorderStroke(1.1.dp, BronzeBorder.copy(alpha = 0.82f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = header,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = EchoCyan,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = CrackedBone,
                textAlign = TextAlign.Center,
            )
        }
    }
}
