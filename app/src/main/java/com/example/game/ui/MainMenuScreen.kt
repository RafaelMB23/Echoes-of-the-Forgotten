package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.core.AppLanguage
import com.example.game.core.CodexStrings
import com.example.game.core.GameStrings
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.ParchmentGold
import kotlin.math.cos
import kotlin.math.sin

private enum class MenuOptionIcon {
    NEW_GAME_CRYSTAL,
    CONTINUE_STAR,
    SETTINGS_GEAR,
    CREDITS_SCROLL,
    EXIT_POWER,
}

@Composable
fun MainMenuScreen(
    hasStartedSession: Boolean,
    onPlayClick: () -> Unit,
    onNewGameClick: (() -> Unit)? = null,
    onSettingsClick: () -> Unit,
    onFoundationClick: () -> Unit,
    onExitClick: () -> Unit = {},
    progressSummary: String? = null,
    language: AppLanguage = AppLanguage.PT_BR,
) {
    val strings = GameStrings.forLanguage(language)
    val infinite = rememberInfiniteTransition(label = "menu_atmosphere")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spore_drift",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040914)),
    ) {
        // Exact painted backdrop from reference art (Warden on left cliff, Moon & Gothic spires on right)
        Image(
            painter = painterResource(id = R.drawable.img_menu_backdrop_v2),
            contentDescription = stringResource(R.string.cd_menu_hero),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        // Subtle atmospheric moonlit veil + animated floating cyan embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft luminous mist behind top-center logo
            val glowPulse = 0.80f + 0.20f * sin(drift * 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EchoCyan.copy(alpha = 0.14f * glowPulse),
                        Color(0xFF1D4D80).copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.20f),
                    radius = h * 0.34f,
                ),
                radius = h * 0.34f,
                center = Offset(w * 0.5f, h * 0.20f),
            )

            // Subtle drifting cyan & moonlight spores
            for (i in 0..24) {
                val seed = i * 1.37f
                val px = ((i * 97f + drift * 22f + sin(drift + seed) * 26f) % w + w) % w
                val py = ((h * 0.94f) - ((i * 61f + drift * 28f) % (h * 0.86f)))
                val alpha = 0.20f + 0.38f * (0.5f + 0.5f * sin(drift * 2f + seed))
                drawCircle(EchoCyan.copy(alpha = alpha * 0.28f), radius = 4.5f + (i % 3) * 2f, center = Offset(px, py))
                drawCircle(Color(0xFFBDF2FF).copy(alpha = alpha), radius = 1.4f + (i % 2) * 0.8f, center = Offset(px, py))
            }
        }

        // Bottom darkness vignette for tagline clarity
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1.0f to Color(0xCC030710),
                    )
                ),
        )

        // Centered composition: Logo at top-center, 5 centered options in middle, Explore • Descubra • Evolua at bottom
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            val logoHeight = (maxHeight * 0.25f).coerceIn(68.dp, 152.dp)
            val buttonWidth = (maxWidth * 0.34f).coerceIn(228.dp, 276.dp)
            val buttonSpacing = if (maxHeight < 420.dp) 0.dp else 4.dp

            // Optional subtle ornate progress badge in top-left corner when continuing a journey
            if (hasStartedSession && !progressSummary.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = GlassPanel,
                    border = BorderStroke(1.2.dp, BronzeBorderBright.copy(alpha = 0.85f)),
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Canvas(modifier = Modifier.size(8.dp)) {
                            drawDiamondGem(Offset(size.width * 0.5f, size.height * 0.5f), 3.dp.toPx(), EchoCyan)
                        }
                        Text(
                            text = progressSummary,
                            style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.8.sp, fontSize = 10.sp),
                            color = ParchmentGold,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Exact Game Logo matching 03_logo reference
                Image(
                    painter = painterResource(id = R.drawable.img_game_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .height(logoHeight)
                        .aspectRatio(619f / 424f)
                        .testTag("game_logo_image"),
                    contentScale = ContentScale.Fit,
                )

                // Centered 5 Menu Options matching 01_menu_principal button design & order
                Column(
                    modifier = Modifier.width(buttonWidth),
                    verticalArrangement = Arrangement.spacedBy(buttonSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val primaryNewGame = !hasStartedSession
                    MenuHexButton(
                        label = strings.menuNewGame,
                        icon = MenuOptionIcon.NEW_GAME_CRYSTAL,
                        highlighted = primaryNewGame,
                        enabled = true,
                        testTag = if (hasStartedSession) "menu_new_game_button" else "play_button",
                        onClick = {
                            if (hasStartedSession && onNewGameClick != null) {
                                onNewGameClick()
                            } else {
                                onPlayClick()
                            }
                        },
                    )
                    MenuHexButton(
                        label = strings.menuContinue,
                        icon = MenuOptionIcon.CONTINUE_STAR,
                        highlighted = hasStartedSession,
                        enabled = hasStartedSession,
                        testTag = if (hasStartedSession) "play_button" else "menu_continue_disabled",
                        onClick = onPlayClick,
                    )
                    MenuHexButton(
                        label = strings.menuSettings,
                        icon = MenuOptionIcon.SETTINGS_GEAR,
                        highlighted = false,
                        enabled = true,
                        testTag = "menu_settings_button",
                        onClick = onSettingsClick,
                    )
                    MenuHexButton(
                        label = strings.menuCredits,
                        icon = MenuOptionIcon.CREDITS_SCROLL,
                        highlighted = false,
                        enabled = true,
                        testTag = "foundation_info_button",
                        onClick = onFoundationClick,
                    )
                    MenuHexButton(
                        label = strings.menuExit,
                        icon = MenuOptionIcon.EXIT_POWER,
                        highlighted = false,
                        enabled = true,
                        testTag = "menu_exit_button",
                        onClick = onExitClick,
                    )
                }

                // Bottom motto & luminous cyan spear-diamond divider matching 01_menu_principal
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(bottom = 2.dp),
                ) {
                    Text(
                        text = strings.menuMotto,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 11.sp,
                            letterSpacing = 2.8.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MoonIvory.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                    )
                    MenuFooterFlourish(modifier = Modifier.width(240.dp))
                }
            }
        }
    }
}

@Composable
private fun MenuHexButton(
    label: String,
    icon: MenuOptionIcon,
    highlighted: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 620f),
        label = "menu_hex_scale",
    )
    val rimColor by animateColorAsState(
        targetValue = when {
            !enabled -> BronzeBorder.copy(alpha = 0.38f)
            pressed -> Color(0xFF7CE8FF)
            highlighted -> BronzeBorderBright
            else -> BronzeBorderBright.copy(alpha = 0.72f)
        },
        animationSpec = tween(150),
        label = "menu_hex_rim",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .scale(scaleAnim)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = EchoCyan),
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        // Unified gothic pointed plaque matching 01_menu_principal & 02_configuracoes antique-bronze language
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val tip = h * 0.38f
                    val inset = 3.dp.toPx()
                    val strokeMain = (if (highlighted) 1.7.dp else 1.25.dp).toPx()
                    val strokeInner = 0.85.dp.toPx()

                    val path = Path().apply {
                        moveTo(0f, h * 0.5f)
                        lineTo(tip, 0f)
                        lineTo(w - tip, 0f)
                        lineTo(w, h * 0.5f)
                        lineTo(w - tip, h)
                        lineTo(tip, h)
                        close()
                    }
                    if (highlighted) {
                        // Subtle deep sapphire-lit obsidian banner matching the bronze menu family
                        drawPath(
                            path = path,
                            color = EchoCyan.copy(alpha = 0.22f),
                            style = Stroke(width = 5.dp.toPx(), join = StrokeJoin.Miter),
                        )
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0xE80A192D),
                                    Color(0xF0103252),
                                    Color(0xF2153F66),
                                    Color(0xF0103252),
                                    Color(0xE80A192D),
                                )
                            ),
                        )
                        drawPath(
                            path = path,
                            brush = Brush.verticalGradient(
                                listOf(
                                    EchoCyan.copy(alpha = 0.20f),
                                    Color.Transparent,
                                    Color(0x6602060D),
                                )
                            ),
                        )
                    } else {
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0xDC060B14),
                                    Color(0xE80D1524),
                                    Color(0xDC060B14),
                                )
                            ),
                        )
                    }
                    // Inner filigree hairline
                    val inner = Path().apply {
                        moveTo(inset * 1.4f, h * 0.5f)
                        lineTo(tip + inset * 0.5f, inset)
                        lineTo(w - tip - inset * 0.5f, inset)
                        lineTo(w - inset * 1.4f, h * 0.5f)
                        lineTo(w - tip - inset * 0.5f, h - inset)
                        lineTo(tip + inset * 0.5f, h - inset)
                        close()
                    }
                    drawPath(
                        inner,
                        color = if (highlighted) EchoCyan.copy(alpha = 0.52f) else BronzeBorder.copy(alpha = 0.26f),
                        style = Stroke(width = strokeInner),
                    )
                    // Outer antique-bronze rim on ALL buttons for unified visual grammar
                    drawPath(
                        path = path,
                        color = rimColor,
                        style = Stroke(width = strokeMain, join = StrokeJoin.Miter),
                    )
                    // Crisp pointed end diamond studs (matching 02_configuracoes filigree)
                    val studR = (if (highlighted) 3.0.dp else 2.2.dp).toPx()
                    val studColor = if (highlighted) Color(0xFF7BE8FF) else rimColor
                    for (sx in listOf(0f, w)) {
                        val stud = Path().apply {
                            moveTo(sx, h * 0.5f - studR)
                            lineTo(sx + studR, h * 0.5f)
                            lineTo(sx, h * 0.5f + studR)
                            lineTo(sx - studR, h * 0.5f)
                            close()
                        }
                        drawPath(stud, color = studColor)
                    }
                }
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MenuOptionIconGlyph(
                    icon = icon,
                    highlighted = highlighted,
                    enabled = enabled,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 13.sp,
                        letterSpacing = 1.9.sp,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = when {
                        highlighted -> Color.White
                        enabled -> MoonIvory.copy(alpha = 0.90f)
                        else -> CrackedBone.copy(alpha = 0.44f)
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(20.dp))
            }
        }
    }
}

@Composable
private fun MenuOptionIconGlyph(
    icon: MenuOptionIcon,
    highlighted: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val tint = when {
        highlighted -> Color(0xFF8BEFFF)
        enabled -> CrackedBone.copy(alpha = 0.78f)
        else -> CrackedBone.copy(alpha = 0.35f)
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        if (highlighted) {
            drawCircle(EchoCyan.copy(alpha = 0.32f), radius = w * 0.62f, center = Offset(cx, cy))
        }
        when (icon) {
            MenuOptionIcon.NEW_GAME_CRYSTAL -> {
                // Triple faceted radiant crystal matching 01_menu_principal "NOVO JOGO"
                val centerShard = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.72f, cy)
                    lineTo(cx, h * 0.92f)
                    lineTo(w * 0.28f, cy)
                    close()
                }
                val leftShard = Path().apply {
                    moveTo(w * 0.20f, h * 0.26f)
                    lineTo(w * 0.32f, cy)
                    lineTo(w * 0.20f, h * 0.74f)
                    lineTo(w * 0.08f, cy)
                    close()
                }
                val rightShard = Path().apply {
                    moveTo(w * 0.80f, h * 0.26f)
                    lineTo(w * 0.92f, cy)
                    lineTo(w * 0.80f, h * 0.74f)
                    lineTo(w * 0.68f, cy)
                    close()
                }
                drawPath(leftShard, color = tint.copy(alpha = 0.75f))
                drawPath(rightShard, color = tint.copy(alpha = 0.75f))
                drawPath(centerShard, color = tint)
                drawCircle(Color.White, radius = w * 0.10f, center = Offset(cx, cy))
            }

            MenuOptionIcon.CONTINUE_STAR -> {
                // Crisp gothic diamond-framed play arrow clearly signaling "Continuar"
                val diamond = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.92f, cy)
                    lineTo(cx, h * 0.92f)
                    lineTo(w * 0.08f, cy)
                    close()
                }
                drawPath(diamond, color = tint, style = Stroke(width = w * 0.09f, join = StrokeJoin.Miter))
                val arrow = Path().apply {
                    moveTo(w * 0.40f, h * 0.30f)
                    lineTo(w * 0.72f, cy)
                    lineTo(w * 0.40f, h * 0.70f)
                    close()
                }
                drawPath(arrow, color = tint)
            }

            MenuOptionIcon.SETTINGS_GEAR -> {
                val rOuter = w * 0.34f
                for (i in 0 until 8) {
                    val ang = i * (Math.PI / 4.0)
                    val x1 = cx + (rOuter * 0.82f * cos(ang)).toFloat()
                    val y1 = cy + (rOuter * 0.82f * sin(ang)).toFloat()
                    val x2 = cx + (rOuter * 1.24f * cos(ang)).toFloat()
                    val y2 = cy + (rOuter * 1.24f * sin(ang)).toFloat()
                    drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = w * 0.14f, cap = StrokeCap.Butt)
                }
                drawCircle(tint, radius = rOuter * 0.88f, center = Offset(cx, cy), style = Stroke(width = w * 0.14f))
                drawCircle(tint, radius = w * 0.12f, center = Offset(cx, cy))
            }

            MenuOptionIcon.CREDITS_SCROLL -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.24f, h * 0.16f),
                    size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.68f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
                    style = Stroke(width = w * 0.09f),
                )
                drawLine(tint, Offset(w * 0.36f, h * 0.38f), Offset(w * 0.64f, h * 0.38f), w * 0.08f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.64f, h * 0.54f), w * 0.08f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.70f), Offset(w * 0.56f, h * 0.70f), w * 0.08f, StrokeCap.Round)
            }

            MenuOptionIcon.EXIT_POWER -> {
                drawArc(
                    color = tint,
                    startAngle = -52f,
                    sweepAngle = 284f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.20f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.64f),
                    style = Stroke(width = w * 0.11f, cap = StrokeCap.Round),
                )
                drawLine(tint, Offset(cx, h * 0.12f), Offset(cx, h * 0.48f), w * 0.11f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun MenuFooterFlourish(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.height(14.dp),
    ) {
        val midY = size.height * 0.5f
        val cx = size.width * 0.5f
        val gap = 10.dp.toPx()
        val r = 4.5.dp.toPx()
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, BronzeBorderBright.copy(alpha = 0.75f), EchoCyan.copy(alpha = 0.85f)),
                startX = 0f,
                endX = cx - gap,
            ),
            start = Offset(0f, midY),
            end = Offset(cx - gap, midY),
            strokeWidth = 1.1.dp.toPx(),
        )
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(EchoCyan.copy(alpha = 0.85f), BronzeBorderBright.copy(alpha = 0.75f), Color.Transparent),
                startX = cx + gap,
                endX = size.width,
            ),
            start = Offset(cx + gap, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.1.dp.toPx(),
        )
        val spear = Path().apply {
            moveTo(cx, midY - r)
            lineTo(cx + r * 1.15f, midY)
            lineTo(cx, midY + r)
            lineTo(cx - r * 1.15f, midY)
            close()
        }
        drawCircle(EchoCyan.copy(alpha = 0.32f), radius = r * 2.1f, center = Offset(cx, midY))
        drawPath(spear, color = EchoCyan)
        drawCircle(Color.White, radius = r * 0.35f, center = Offset(cx, midY))
    }
}

@Composable
fun FoundationInfoModal(
    language: AppLanguage = AppLanguage.PT_BR,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val strings = GameStrings.forLanguage(language)
    val codexStrings = CodexStrings.forLanguage(language)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        OrnamentalPanel(
            borderColor = BronzeBorderBright,
            accentGlow = EchoCyan,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.92f)
                .clickable(enabled = false, onClick = {}),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = codexStrings.creditsTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 2.8.sp),
                    color = EmberGold,
                )
                Text(
                    text = codexStrings.creditsSubtitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp, letterSpacing = 1.6.sp),
                    color = EchoCyan,
                )
                RunicDivider(color = BronzeBorderBright, centerColor = EmberGold)
                Text(
                    text = codexStrings.creditsBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoonIvory,
                )
                Text(
                    text = codexStrings.creditsTech,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrackedBone,
                )
                Text(
                    text = strings.modalControls,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentGold.copy(alpha = 0.94f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OrnamentalButton(
                        text = codexStrings.creditsClose,
                        onClick = onDismiss,
                        variant = OrnamentalButtonVariant.PRIMARY,
                        testTag = "close_foundation_modal",
                    )
                }
            }
        }
    }
}
