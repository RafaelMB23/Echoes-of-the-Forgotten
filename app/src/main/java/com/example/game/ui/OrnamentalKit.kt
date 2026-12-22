package com.example.game.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AncientBronze
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BelfryViolet
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.BronzeDeep
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.CryptSlate
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EmberGold
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GlassPanelElevated
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.VitalMint

enum class OrnamentalButtonVariant {
    PRIMARY,
    SECONDARY,
    GOLD,
    DANGER,
    GHOST,
}

/**
 * Handcrafted dark fantasy panel with slate gradient depth, thin inner bronze frame,
 * and engraved corner filigree diamonds.
 */
@Composable
fun OrnamentalPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = BronzeBorder,
    accentGlow: Color? = null,
    backgroundAlpha: Float = 0.92f,
    cornerLength: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        GlassPanelElevated.copy(alpha = backgroundAlpha),
                        GlassPanel.copy(alpha = backgroundAlpha),
                        AbyssBlack.copy(alpha = backgroundAlpha.coerceAtMost(0.95f)),
                    )
                )
            )
            .drawBehind {
                val strokePx = 1.4f
                val inset = 5f
                val corner = cornerLength.toPx()

                if (accentGlow != null) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(accentGlow.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 0.65f,
                        )
                    )
                }

                // Subtle outer & inner border
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(1f, 1f),
                    size = Size(size.width - 2f, size.height - 2f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = strokePx),
                )
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.25f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(7f, 7f),
                    style = Stroke(width = 1f),
                )

                // Engraved corner filigree ticks
                val fCol = borderColor.copy(alpha = 0.85f)
                val sw = 2.0f
                val w = size.width
                val h = size.height
                // Top-left
                drawLine(fCol, Offset(2f, 2f + corner), Offset(2f, 2f), sw)
                drawLine(fCol, Offset(2f, 2f), Offset(2f + corner, 2f), sw)
                // Top-right
                drawLine(fCol, Offset(w - 2f - corner, 2f), Offset(w - 2f, 2f), sw)
                drawLine(fCol, Offset(w - 2f, 2f), Offset(w - 2f, 2f + corner), sw)
                // Bottom-left
                drawLine(fCol, Offset(2f, h - 2f - corner), Offset(2f, h - 2f), sw)
                drawLine(fCol, Offset(2f, h - 2f), Offset(2f + corner, h - 2f), sw)
                // Bottom-right
                drawLine(fCol, Offset(w - 2f - corner, h - 2f), Offset(w - 2f, h - 2f), sw)
                drawLine(fCol, Offset(w - 2f, h - 2f), Offset(w - 2f, h - 2f - corner), sw)
            },
        content = content,
    )
}

/**
 * Centered ornamental divider with tapering metallic lines and a luminous diamond sigil.
 */
@Composable
fun RunicDivider(
    modifier: Modifier = Modifier,
    color: Color = BronzeBorderBright,
    centerColor: Color = EchoCyan,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp),
    ) {
        val midY = size.height * 0.5f
        val cx = size.width * 0.5f
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, color.copy(alpha = 0.78f)),
                startX = 0f,
                endX = cx - 16f,
            ),
            start = Offset(0f, midY),
            end = Offset(cx - 16f, midY),
            strokeWidth = 1.4f,
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(color.copy(alpha = 0.78f), Color.Transparent),
                startX = cx + 16f,
                endX = size.width,
            ),
            start = Offset(cx + 16f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.4f,
        )
        val diamond = Path().apply {
            moveTo(cx, midY - 5f)
            lineTo(cx + 6f, midY)
            lineTo(cx, midY + 5f)
            lineTo(cx - 6f, midY)
            close()
        }
        drawPath(diamond, color = centerColor.copy(alpha = 0.25f))
        drawPath(diamond, color = centerColor, style = Stroke(width = 1.4f))
        drawCircle(color = MoonIvory, radius = 1.6f, center = Offset(cx, midY))
    }
}

/**
 * Stateful dark fantasy button with press scale, edge sheen, diamond caps, and >= 48.dp touch target.
 */
@Composable
fun OrnamentalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: OrnamentalButtonVariant = OrnamentalButtonVariant.SECONDARY,
    enabled: Boolean = true,
    selected: Boolean = false,
    height: Dp = 48.dp,
    testTag: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "ornamental_btn_scale",
    )

    val (bgStart, bgEnd, borderBase, textCol) = when (variant) {
        OrnamentalButtonVariant.PRIMARY -> listOf(
            Color(0xFF194B5F),
            Color(0xFF0E2C3B),
            EchoCyan.copy(alpha = 0.88f),
            MoonIvory,
        )
        OrnamentalButtonVariant.GOLD -> listOf(
            Color(0xFF5D4424),
            Color(0xFF332413),
            EmberGold.copy(alpha = 0.90f),
            MoonIvory,
        )
        OrnamentalButtonVariant.DANGER -> listOf(
            CrimsonDark,
            Color(0xFF300F17),
            CrimsonVital.copy(alpha = 0.85f),
            MoonIvory,
        )
        OrnamentalButtonVariant.GHOST -> listOf(
            Color.Transparent,
            Color.Transparent,
            BronzeBorder.copy(alpha = 0.55f),
            CrackedBone,
        )
        OrnamentalButtonVariant.SECONDARY -> listOf(
            Color(0xFF1A2534),
            Color(0xFF0E1520),
            if (selected) EchoCyan.copy(alpha = 0.82f) else BronzeBorder,
            if (selected) EchoCyan else MoonIvory,
        )
    }

    val animatedBorder by animateColorAsState(
        targetValue = when {
            !enabled -> AshGrey.copy(alpha = 0.25f)
            pressed -> MoonIvory.copy(alpha = 0.92f)
            selected -> EchoCyan
            else -> borderBase
        },
        animationSpec = tween(140),
        label = "btn_border",
    )

    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .scale(scaleAnim)
            .height(height.coerceAtLeast(48.dp))
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.verticalGradient(listOf(bgStart, bgEnd))
                } else {
                    Brush.verticalGradient(listOf(CryptSlate.copy(alpha = 0.45f), AbyssBlack.copy(alpha = 0.45f)))
                }
            )
            .border(if (pressed || selected) 1.5.dp else 1.1.dp, animatedBorder, shape)
            .drawBehind {
                if (enabled && variant != OrnamentalButtonVariant.GHOST) {
                    // Subtle top specular bevel
                    drawLine(
                        color = MoonIvory.copy(alpha = if (pressed) 0.28f else 0.14f),
                        start = Offset(10f, 2f),
                        end = Offset(size.width - 10f, 2f),
                        strokeWidth = 1.2f,
                    )
                    // Left & right micro diamond studs
                    val cy = size.height * 0.5f
                    val stud = animatedBorder.copy(alpha = 0.72f)
                    drawCircle(stud, radius = 2.0f, center = Offset(8f, cy))
                    drawCircle(stud, radius = 2.0f, center = Offset(size.width - 8f, cy))
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = EchoCyan),
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (variant == OrnamentalButtonVariant.PRIMARY || variant == OrnamentalButtonVariant.GOLD) {
                        FontWeight.Bold
                    } else {
                        FontWeight.SemiBold
                    },
                    letterSpacing = 1.5.sp,
                ),
                color = if (enabled) textCol else AshGrey.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

enum class EchoesIconKind {
    SWORD_ANCESTRAL,
    SWORD_MOSS,
    SWORD_LUNAR,
    RELIC,
    MEMORY,
    SKILL_WARRIOR,
    SKILL_WRAITH,
    SKILL_MEMORY,
    MAP_COMPASS,
    BESTIARY_SKULL,
    ITEM_VIAL,
    ITEM_EMBER,
    STATUS_WARDEN,
    SHRINE,
    CHEST,
    BOSS_CROWN,
}

/**
 * Exclusive handcrafted Canvas icons so every item, weapon, relic, skill branch,
 * map landmark, and Codex tab belongs unmistakably to Echoes of the Forgotten.
 */
@Composable
fun EchoesIcon(
    kind: EchoesIconKind,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = EchoCyan,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sw = (w * 0.08f).coerceAtLeast(1.4f)

        when (kind) {
            EchoesIconKind.SWORD_ANCESTRAL, EchoesIconKind.SWORD_MOSS, EchoesIconKind.SWORD_LUNAR -> {
                val bladeTint = when (kind) {
                    EchoesIconKind.SWORD_MOSS -> VitalMint
                    EchoesIconKind.SWORD_LUNAR -> BelfryViolet
                    else -> tint
                }
                val blade = Path().apply {
                    moveTo(w * 0.80f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.24f)
                    lineTo(w * 0.36f, h * 0.72f)
                    lineTo(w * 0.28f, h * 0.64f)
                    close()
                }
                drawPath(blade, color = bladeTint.copy(alpha = 0.88f))
                drawLine(MoonIvory, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.34f, h * 0.66f), sw * 0.8f, StrokeCap.Round)
                drawLine(EmberGold, Offset(w * 0.20f, h * 0.56f), Offset(w * 0.44f, h * 0.80f), sw * 1.3f, StrokeCap.Round)
                drawLine(BronzeDeep, Offset(w * 0.31f, h * 0.69f), Offset(w * 0.16f, h * 0.84f), sw * 1.4f, StrokeCap.Round)
                drawCircle(EmberGold, radius = w * 0.06f, center = Offset(w * 0.15f, h * 0.85f))
            }

            EchoesIconKind.RELIC -> {
                drawCircle(tint.copy(alpha = 0.22f), radius = w * 0.36f, center = Offset(cx, cy))
                drawCircle(tint, radius = w * 0.32f, center = Offset(cx, cy), style = Stroke(width = sw))
                val core = Path().apply {
                    moveTo(cx, h * 0.18f)
                    lineTo(w * 0.74f, cy)
                    lineTo(cx, h * 0.82f)
                    lineTo(w * 0.26f, cy)
                    close()
                }
                drawPath(core, color = EmberGold.copy(alpha = 0.32f))
                drawPath(core, color = EmberGold, style = Stroke(width = sw * 0.9f, join = StrokeJoin.Round))
                drawCircle(MoonIvory, radius = w * 0.08f, center = Offset(cx, cy))
            }

            EchoesIconKind.MEMORY -> {
                drawCircle(tint.copy(alpha = 0.22f), radius = w * 0.40f, center = Offset(cx, cy))
                val shard = Path().apply {
                    moveTo(cx, h * 0.10f)
                    lineTo(w * 0.78f, cy)
                    lineTo(cx, h * 0.90f)
                    lineTo(w * 0.22f, cy)
                    close()
                }
                drawPath(shard, color = tint.copy(alpha = 0.82f))
                val inner = Path().apply {
                    moveTo(cx, h * 0.26f)
                    lineTo(w * 0.62f, cy)
                    lineTo(cx, h * 0.74f)
                    lineTo(w * 0.38f, cy)
                    close()
                }
                drawPath(inner, color = MoonIvory.copy(alpha = 0.92f))
            }

            EchoesIconKind.SKILL_WARRIOR -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.80f, h * 0.20f), sw * 1.4f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), sw * 1.4f, StrokeCap.Round)
                drawCircle(EmberGold, radius = w * 0.13f, center = Offset(cx, cy))
                drawCircle(AbyssBlack, radius = w * 0.05f, center = Offset(cx, cy))
            }

            EchoesIconKind.SKILL_WRAITH -> {
                val wing = Path().apply {
                    moveTo(w * 0.14f, h * 0.66f)
                    cubicTo(w * 0.32f, h * 0.22f, w * 0.64f, h * 0.20f, w * 0.88f, h * 0.34f)
                    cubicTo(w * 0.68f, h * 0.44f, w * 0.56f, h * 0.58f, w * 0.42f, h * 0.78f)
                    lineTo(w * 0.32f, h * 0.60f)
                    close()
                }
                drawPath(wing, color = tint.copy(alpha = 0.32f))
                drawPath(wing, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
                drawLine(MoonIvory, Offset(w * 0.14f, h * 0.48f), Offset(w * 0.52f, h * 0.44f), sw * 0.8f, StrokeCap.Round)
            }

            EchoesIconKind.SKILL_MEMORY -> {
                drawCircle(tint.copy(alpha = 0.20f), radius = w * 0.38f, center = Offset(cx, cy))
                drawCircle(tint, radius = w * 0.34f, center = Offset(cx, cy), style = Stroke(width = sw))
                drawCircle(MoonIvory, radius = w * 0.11f, center = Offset(cx, cy))
                drawLine(tint, Offset(cx, h * 0.08f), Offset(cx, h * 0.22f), sw, StrokeCap.Round)
                drawLine(tint, Offset(cx, h * 0.78f), Offset(cx, h * 0.92f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.08f, cy), Offset(w * 0.22f, cy), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.78f, cy), Offset(w * 0.92f, cy), sw, StrokeCap.Round)
            }

            EchoesIconKind.MAP_COMPASS -> {
                drawCircle(tint.copy(alpha = 0.85f), radius = w * 0.40f, center = Offset(cx, cy), style = Stroke(width = sw))
                val north = Path().apply {
                    moveTo(cx, h * 0.16f)
                    lineTo(w * 0.62f, cy)
                    lineTo(w * 0.38f, cy)
                    close()
                }
                val south = Path().apply {
                    moveTo(cx, h * 0.84f)
                    lineTo(w * 0.62f, cy)
                    lineTo(w * 0.38f, cy)
                    close()
                }
                drawPath(north, color = EmberGold)
                drawPath(south, color = tint.copy(alpha = 0.6f))
            }

            EchoesIconKind.BESTIARY_SKULL -> {
                val skull = Path().apply {
                    moveTo(w * 0.26f, h * 0.56f)
                    cubicTo(w * 0.18f, h * 0.22f, w * 0.82f, h * 0.22f, w * 0.74f, h * 0.56f)
                    lineTo(w * 0.68f, h * 0.78f)
                    lineTo(w * 0.32f, h * 0.78f)
                    close()
                }
                drawPath(skull, color = tint.copy(alpha = 0.24f))
                drawPath(skull, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
                drawCircle(AbyssBlack, radius = w * 0.09f, center = Offset(w * 0.38f, h * 0.48f))
                drawCircle(AbyssBlack, radius = w * 0.09f, center = Offset(w * 0.62f, h * 0.48f))
                drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.38f, h * 0.48f))
                drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.62f, h * 0.48f))
            }

            EchoesIconKind.ITEM_VIAL -> {
                drawLine(AncientBronze, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), sw * 1.3f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.20f), Offset(w * 0.42f, h * 0.36f), sw)
                drawLine(tint, Offset(w * 0.58f, h * 0.20f), Offset(w * 0.58f, h * 0.36f), sw)
                drawCircle(VitalMint.copy(alpha = 0.45f), radius = w * 0.26f, center = Offset(cx, h * 0.62f))
                drawCircle(tint, radius = w * 0.26f, center = Offset(cx, h * 0.62f), style = Stroke(width = sw))
                drawCircle(MoonIvory.copy(alpha = 0.8f), radius = w * 0.07f, center = Offset(w * 0.42f, h * 0.56f))
            }

            EchoesIconKind.ITEM_EMBER -> {
                val flame = Path().apply {
                    moveTo(cx, h * 0.12f)
                    cubicTo(w * 0.80f, h * 0.40f, w * 0.82f, h * 0.82f, cx, h * 0.88f)
                    cubicTo(w * 0.18f, h * 0.82f, w * 0.20f, h * 0.40f, cx, h * 0.12f)
                    close()
                }
                drawPath(flame, color = EmberGold.copy(alpha = 0.9f))
                drawCircle(MoonIvory.copy(alpha = 0.85f), radius = w * 0.12f, center = Offset(cx, h * 0.62f))
            }

            EchoesIconKind.STATUS_WARDEN -> {
                val mask = Path().apply {
                    moveTo(w * 0.28f, h * 0.24f)
                    lineTo(w * 0.72f, h * 0.24f)
                    lineTo(w * 0.76f, h * 0.64f)
                    lineTo(cx, h * 0.86f)
                    lineTo(w * 0.24f, h * 0.64f)
                    close()
                }
                drawPath(mask, color = MoonIvory.copy(alpha = 0.88f))
                drawPath(mask, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
                drawCircle(AbyssBlack, radius = w * 0.08f, center = Offset(w * 0.39f, h * 0.50f))
                drawCircle(AbyssBlack, radius = w * 0.08f, center = Offset(w * 0.61f, h * 0.50f))
                drawCircle(EchoCyan, radius = w * 0.045f, center = Offset(w * 0.39f, h * 0.50f))
                drawCircle(EchoCyan, radius = w * 0.045f, center = Offset(w * 0.61f, h * 0.50f))
            }

            EchoesIconKind.SHRINE -> {
                val ob = Path().apply {
                    moveTo(cx, h * 0.12f)
                    lineTo(w * 0.72f, h * 0.36f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.28f, h * 0.36f)
                    close()
                }
                drawPath(ob, color = tint.copy(alpha = 0.25f))
                drawPath(ob, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
                drawCircle(EchoCyan, radius = w * 0.10f, center = Offset(cx, h * 0.52f))
            }

            EchoesIconKind.CHEST -> {
                drawRoundRect(tint.copy(alpha = 0.25f), Offset(w * 0.16f, h * 0.32f), Size(w * 0.68f, h * 0.48f), CornerRadius(4f, 4f))
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.32f), Size(w * 0.68f, h * 0.48f), CornerRadius(4f, 4f), style = Stroke(width = sw))
                drawLine(tint, Offset(w * 0.16f, h * 0.52f), Offset(w * 0.84f, h * 0.52f), sw)
                drawCircle(EmberGold, radius = w * 0.08f, center = Offset(cx, h * 0.52f))
            }

            EchoesIconKind.BOSS_CROWN -> {
                val crown = Path().apply {
                    moveTo(w * 0.16f, h * 0.76f)
                    lineTo(w * 0.20f, h * 0.28f)
                    lineTo(w * 0.38f, h * 0.50f)
                    lineTo(cx, h * 0.20f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.80f, h * 0.28f)
                    lineTo(w * 0.84f, h * 0.76f)
                    close()
                }
                drawPath(crown, color = tint.copy(alpha = 0.30f))
                drawPath(crown, color = tint, style = Stroke(width = sw, join = StrokeJoin.Round))
            }
        }
    }
}
