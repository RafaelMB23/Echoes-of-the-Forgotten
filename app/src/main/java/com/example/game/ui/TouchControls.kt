package com.example.game.ui

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.roundToInt
import com.example.game.core.GameSettings
import com.example.game.core.GameStrings
import com.example.game.core.InputState
import com.example.game.core.InteractPrompt
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MoonIvory
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Multi-touch mobile controls using the user's exact extracted painted medallions
 * cleaned and re-centered inside ONE crisp antique-bronze ring with cardinal rivets —
 * zero double borders, zero overlap across landscape aspect ratios.
 */
@Composable
fun TouchControlsOverlay(
    settings: GameSettings,
    nearbyInteractPrompt: InteractPrompt?,
    dashReady: Boolean,
    parryReady: Boolean,
    echoReady: Boolean,
    canHeal: Boolean,
    onInputChanged: (InputState) -> Unit,
) {
    val view = LocalView.current
    val strings = GameStrings.forLanguage(settings.language)
    val bottomPad = settings.controlBottomOffsetDp.dp

    var stickX by remember { mutableFloatStateOf(0f) }
    var stickY by remember { mutableFloatStateOf(0f) }
    var jumpHeld by remember { mutableStateOf(false) }
    var jumpEdge by remember { mutableStateOf(false) }
    var attackHeld by remember { mutableStateOf(false) }
    var dashEdge by remember { mutableStateOf(false) }
    var attackEdge by remember { mutableStateOf(false) }
    var skillEdge by remember { mutableStateOf(false) }
    var parryEdge by remember { mutableStateOf(false) }
    var healEdge by remember { mutableStateOf(false) }
    var interactEdge by remember { mutableStateOf(false) }

    fun pushState() {
        onInputChanged(
            InputState(
                moveX = stickX,
                moveY = stickY,
                jumpHeld = jumpHeld,
                jumpJustPressed = jumpEdge,
                dashJustPressed = dashEdge,
                attackHeld = attackHeld,
                attackJustPressed = attackEdge,
                skillJustPressed = skillEdge,
                parryJustPressed = parryEdge,
                healJustPressed = healEdge,
                interactJustPressed = interactEdge,
            )
        )
        jumpEdge = false
        dashEdge = false
        attackEdge = false
        skillEdge = false
        parryEdge = false
        healEdge = false
        interactEdge = false
    }

    fun haptic() {
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    LaunchedEffect(Unit) {
        onInputChanged(InputState())
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp)
            .padding(bottom = bottomPad)
            .alpha(settings.controlOpacity),
    ) {
        // Ensure left and right clusters always maintain comfortable open space even on compact widths
        val maxFitScale = (maxWidth.value / 720f).coerceIn(0.76f, 1.15f)
        val effectiveScale = settings.controlScale.coerceIn(0.72f, maxFitScale)
        val stickSize = (118f * effectiveScale).dp
        val healSize = (50f * effectiveScale).dp
        val gap = (12f * effectiveScale).dp.coerceAtLeast(10.dp)

        // LEFT: Obsidian/bronze well + extracted brushed-steel movable knob + heal medallion
        Box(modifier = Modifier.align(Alignment.BottomStart)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                VirtualJoystick(
                    size = stickSize,
                    onAxisChange = { x, y ->
                        stickX = x
                        stickY = y
                        pushState()
                    },
                    modifier = Modifier.testTag("virtual_joystick"),
                )
                ActionMedallion(
                    size = healSize,
                    iconRes = R.drawable.btn_action_heal,
                    label = strings.controlHeal,
                    ready = canHeal,
                    testTag = "heal_button",
                    onPressStart = {
                        haptic()
                        healEdge = true
                        pushState()
                    },
                    onPressEnd = { pushState() },
                    modifier = Modifier.padding(bottom = (8f * effectiveScale).dp),
                )
            }
        }

        // RIGHT: Non-overlapping multi-touch action cluster + contextual interact prompt
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            if (nearbyInteractPrompt != null) {
                val label = when (nearbyInteractPrompt) {
                    InteractPrompt.SHRINE -> strings.interactShrine
                    InteractPrompt.MEMORY -> strings.interactMemory
                    InteractPrompt.CHEST -> strings.interactChest
                    InteractPrompt.ABILITY -> strings.interactAbility
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xEE0B1422), Color(0xEE16304E)),
                            )
                        )
                        .border(1.5.dp, BronzeBorderBright, RoundedCornerShape(24.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                haptic()
                                interactEdge = true
                                pushState()
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("interact_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0E1D33))
                            .border(1.3.dp, EchoCyan.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.btn_action_interact),
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(11.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                            letterSpacing = androidx.compose.ui.unit.TextUnit(1.0f, androidx.compose.ui.unit.TextUnitType.Sp),
                        ),
                        color = com.example.ui.theme.ParchmentGold,
                    )
                }
            }

            // Secondary row: Parry (Shield), Skill (Cyan Vortex), Dash (Leaping Silhouette)
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionMedallion(
                    size = (52f * effectiveScale).dp,
                    iconRes = R.drawable.btn_action_parry,
                    label = strings.controlParry,
                    ready = parryReady,
                    testTag = "parry_button",
                    onPressStart = {
                        haptic()
                        parryEdge = true
                        pushState()
                    },
                    onPressEnd = { pushState() },
                )
                ActionMedallion(
                    size = (54f * effectiveScale).dp,
                    iconRes = R.drawable.btn_action_skill,
                    label = strings.controlSkill,
                    ready = echoReady,
                    testTag = "skill_button",
                    onPressStart = {
                        haptic()
                        skillEdge = true
                        pushState()
                    },
                    onPressEnd = { pushState() },
                )
                ActionMedallion(
                    size = (54f * effectiveScale).dp,
                    iconRes = R.drawable.btn_action_dodge,
                    label = strings.controlDash,
                    ready = dashReady,
                    testTag = "dash_button",
                    onPressStart = {
                        haptic()
                        dashEdge = true
                        pushState()
                    },
                    onPressEnd = { pushState() },
                )
            }

            // Primary row: Attack (charged burst while held) & Jump (double chevron while held)
            Row(
                horizontalArrangement = Arrangement.spacedBy((16f * effectiveScale).dp.coerceAtLeast(12.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionMedallion(
                    size = (64f * effectiveScale).dp,
                    iconRes = if (attackHeld) R.drawable.btn_action_attack_charged else R.drawable.btn_action_attack,
                    label = strings.controlAttack,
                    ready = true,
                    prominent = true,
                    testTag = "attack_button",
                    onPressStart = {
                        haptic()
                        attackHeld = true
                        attackEdge = true
                        pushState()
                    },
                    onPressEnd = {
                        attackHeld = false
                        pushState()
                    },
                )
                ActionMedallion(
                    size = (70f * effectiveScale).dp,
                    iconRes = if (jumpHeld) R.drawable.btn_action_double_jump else R.drawable.btn_action_jump,
                    label = strings.controlJump,
                    ready = true,
                    prominent = true,
                    testTag = "jump_button",
                    onPressStart = {
                        haptic()
                        jumpHeld = true
                        jumpEdge = true
                        pushState()
                    },
                    onPressEnd = {
                        jumpHeld = false
                        pushState()
                    },
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    size: Dp,
    onAxisChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val radiusPx = with(density) { (size * 0.34f).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    val joystickDesc = stringResource(R.string.cd_joystick)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = joystickDesc }
            .pointerInput(radiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    active = true
                    val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)

                    fun update(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clampedDist = dist.coerceAtMost(radiusPx)
                        val nx = if (dist > 0.01f) (delta.x / dist) * (clampedDist / radiusPx) else 0f
                        val ny = if (dist > 0.01f) (delta.y / dist) * (clampedDist / radiusPx) else 0f
                        knobOffset = Offset(nx * radiusPx, ny * radiusPx)
                        val outX = if (kotlin.math.abs(nx) < 0.14f) 0f else nx
                        val outY = if (kotlin.math.abs(ny) < 0.14f) 0f else ny
                        onAxisChange(outX, outY)
                    }

                    update(down.position)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        update(change.position)
                    } while (true)

                    active = false
                    knobOffset = Offset.Zero
                    onAxisChange(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val outerR = this.size.minDimension * 0.46f

            // Outer obsidian radial well
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xD8111D2D), Color(0xD80A111D), Color(0xB8050910)),
                    center = c,
                    radius = outerR,
                ),
                radius = outerR,
                center = c,
            )
            // Single refined antique-bronze bezel ring + cardinal diamond studs
            drawCircle(
                color = if (active) EchoCyan.copy(alpha = 0.90f) else BronzeBorderBright.copy(alpha = 0.85f),
                radius = outerR,
                center = c,
                style = Stroke(width = 1.9.dp.toPx()),
            )
            drawCircle(
                color = BronzeBorder.copy(alpha = 0.42f),
                radius = outerR * 0.88f,
                center = c,
                style = Stroke(width = 0.9.dp.toPx()),
            )
            for (i in 0..3) {
                val rad = Math.toRadians(i * 90.0)
                drawDiamondGem(
                    center = Offset(c.x + (cos(rad) * outerR).toFloat(), c.y + (sin(rad) * outerR).toFloat()),
                    radius = 2.6.dp.toPx(),
                    color = if (active) EchoCyan else BronzeBorderBright,
                )
            }

            // 4 subtle cardinal directional chevrons
            val chevR = outerR * 0.72f
            val chevW = 4.2.dp.toPx()
            val chevH = 3.2.dp.toPx()
            for (i in 0..3) {
                val deg = i * 90f
                rotate(degrees = deg, pivot = c) {
                    val path = Path().apply {
                        moveTo(c.x - chevW, c.y - chevR + chevH)
                        lineTo(c.x, c.y - chevR - chevH * 0.4f)
                        lineTo(c.x + chevW, c.y - chevR + chevH)
                    }
                    drawPath(
                        path,
                        color = if (active) EchoCyan.copy(alpha = 0.85f) else Color(0xFF8AA8C7).copy(alpha = 0.65f),
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }

            // Drop shadow under movable extracted steel joystick thumb pad
            val knobCenter = c + knobOffset
            val knobR = outerR * 0.42f
            drawCircle(
                color = AbyssBlack.copy(alpha = 0.65f),
                radius = knobR + 2.5.dp.toPx(),
                center = Offset(knobCenter.x, knobCenter.y + 2.dp.toPx()),
            )
            if (active) {
                drawCircle(
                    color = EchoCyan.copy(alpha = 0.48f),
                    radius = knobR + 3.5.dp.toPx(),
                    center = knobCenter,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        // Movable extracted brushed-steel joystick thumb pad
        val knobSize = size * 0.39f
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(knobSize)
                .clip(CircleShape)
                .border(
                    width = if (active) 2.0.dp else 1.5.dp,
                    color = if (active) EchoCyan else BronzeBorderBright.copy(alpha = 0.88f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.hud_joystick_pad),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun ActionMedallion(
    size: Dp,
    @DrawableRes iconRes: Int,
    label: String,
    ready: Boolean,
    testTag: String,
    prominent: Boolean = false,
    modifier: Modifier = Modifier,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val safeSize = size.coerceAtLeast(48.dp)

    Box(
        modifier = modifier
            .size(safeSize)
            .scale(if (pressed) 0.92f else 1f)
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    pressed = true
                    onPressStart()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                    } while (true)
                    pressed = false
                    onPressEnd()
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        val rimColor = when {
            pressed -> MoonIvory
            ready -> BronzeBorderBright
            else -> BronzeBorder.copy(alpha = 0.45f)
        }

        // Exact extracted painted inner sapphire disc (trimmed of baked outer rings)
        Box(
            modifier = Modifier
                .fillMaxSize(0.88f)
                .clip(CircleShape)
                .background(Color(0xFF081424)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .alpha(if (ready || pressed) 1f else 0.42f),
            )
        }

        // Single crisp dp-scaled antique-bronze outer bezel + cyan ready aura + cardinal diamond gems
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val r = this.size.minDimension * 0.45f

            if (pressed) {
                drawCircle(
                    color = EchoCyan.copy(alpha = 0.52f),
                    radius = r + 3.dp.toPx(),
                    center = c,
                    style = Stroke(width = 2.6.dp.toPx()),
                )
            } else if (prominent && ready) {
                drawCircle(
                    color = EchoCyan.copy(alpha = 0.22f),
                    radius = r + 2.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.8.dp.toPx()),
                )
            }
            drawCircle(
                color = rimColor,
                radius = r,
                center = c,
                style = Stroke(width = (if (pressed) 2.2f else if (prominent) 1.9f else 1.5f).dp.toPx()),
            )
            // Small cardinal antique-bronze / cyan diamond gems matching reference medallions
            val rivetR = (if (prominent) 2.6f else 2.0f).dp.toPx()
            for (i in 0..3) {
                val rad = Math.toRadians(i * 90.0)
                val rx = c.x + (cos(rad) * r).toFloat()
                val ry = c.y + (sin(rad) * r).toFloat()
                drawDiamondGem(
                    center = Offset(rx, ry),
                    radius = rivetR,
                    color = when {
                        pressed -> EchoCyan
                        i == 0 && prominent && ready -> EchoCyan
                        else -> rimColor
                    },
                )
            }
        }
    }
}
