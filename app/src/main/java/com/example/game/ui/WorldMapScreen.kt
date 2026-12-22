package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.boss.BellkeeperBoss
import com.example.game.boss.BossGuardian
import com.example.game.core.AppLanguage
import com.example.game.core.CodexStrings
import com.example.game.core.GameStrings
import com.example.game.core.ZoneId
import com.example.game.data.TraversalAbility
import com.example.game.save.SaveData
import com.example.game.world.GameWorld
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.VitalMint
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class FogPatch(
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float,
)

private data class MapRoomNode(
    val zoneId: ZoneId,
    val markerX: Float,
    val markerY: Float,
    val fogPatches: List<FogPatch>,
    val checkpointId: String? = null,
    val checkpointX: Float = 0f,
    val checkpointY: Float = 0f,
    val memoryId: String? = null,
    val memoryX: Float = 0f,
    val memoryY: Float = 0f,
    val bossId: String? = null,
    val lockBadgeX: Float? = null,
    val lockBadgeY: Float? = null,
    val requiredAbility: TraversalAbility? = null,
    val gateId: String? = null,
)

/**
 * Exact normalized room coordinates aligned to the 1344x756 (16:9) base artwork
 * (`drawable-nodpi/img_map_parchment.jpg`).
 */
private val MAP_ROOM_NODES: List<MapRoomNode> = listOf(
    MapRoomNode(
        zoneId = ZoneId.CRYPT,
        markerX = 0.244f,
        markerY = 0.503f,
        fogPatches = listOf(
            FogPatch(0.244f, 0.503f, 0.088f, 0.115f),
            FogPatch(0.252f, 0.305f, 0.068f, 0.095f),
        ),
        checkpointId = "shrine_crypt",
        checkpointX = 0.252f,
        checkpointY = 0.305f,
    ),
    MapRoomNode(
        zoneId = ZoneId.CRYPT_UNDERGROUND,
        markerX = 0.275f,
        markerY = 0.725f,
        fogPatches = listOf(
            FogPatch(0.275f, 0.725f, 0.118f, 0.160f),
        ),
        checkpointId = "shrine_crypt_depths",
        checkpointX = 0.215f,
        checkpointY = 0.745f,
        memoryId = "memory_crypt_depths",
        memoryX = 0.305f,
        memoryY = 0.700f,
        lockBadgeX = 0.275f,
        lockBadgeY = 0.725f,
        requiredAbility = TraversalAbility.DOWN_STRIKE,
        gateId = "breakable_crypt_floor",
    ),
    MapRoomNode(
        zoneId = ZoneId.GLADE,
        markerX = 0.452f,
        markerY = 0.453f,
        fogPatches = listOf(
            FogPatch(0.452f, 0.453f, 0.085f, 0.116f),
            FogPatch(0.352f, 0.468f, 0.072f, 0.088f),
        ),
        memoryId = "memory_balcony",
        memoryX = 0.452f,
        memoryY = 0.402f,
    ),
    MapRoomNode(
        zoneId = ZoneId.HIGH_CANOPY,
        markerX = 0.355f,
        markerY = 0.275f,
        fogPatches = listOf(
            FogPatch(0.345f, 0.275f, 0.095f, 0.100f),
        ),
        checkpointId = "shrine_canopy",
        checkpointX = 0.335f,
        checkpointY = 0.280f,
        memoryId = "memory_canopy",
        memoryX = 0.388f,
        memoryY = 0.268f,
        lockBadgeX = 0.355f,
        lockBadgeY = 0.275f,
        requiredAbility = TraversalAbility.WALL_CLIMB,
        gateId = "door_canopy_wall",
    ),
    MapRoomNode(
        zoneId = ZoneId.RUINS,
        markerX = 0.449f,
        markerY = 0.640f,
        fogPatches = listOf(
            FogPatch(0.455f, 0.645f, 0.108f, 0.092f),
        ),
        checkpointId = "shrine_ruins",
        checkpointX = 0.449f,
        checkpointY = 0.640f,
    ),
    MapRoomNode(
        zoneId = ZoneId.UNDERCRYPT,
        markerX = 0.505f,
        markerY = 0.805f,
        fogPatches = listOf(
            FogPatch(0.505f, 0.805f, 0.092f, 0.108f),
        ),
        memoryId = "memory_undercrypt",
        memoryX = 0.505f,
        memoryY = 0.822f,
    ),
    MapRoomNode(
        zoneId = ZoneId.BOSS_SANCTUM,
        markerX = 0.580f,
        markerY = 0.433f,
        fogPatches = listOf(
            FogPatch(0.580f, 0.433f, 0.082f, 0.112f),
        ),
        bossId = BossGuardian.BOSS_ID,
        lockBadgeX = 0.580f,
        lockBadgeY = 0.433f,
        requiredAbility = TraversalAbility.SPECTRAL_DASH,
        gateId = "door_ruins_dash",
    ),
    MapRoomNode(
        zoneId = ZoneId.SUNKEN_BELFRY,
        markerX = 0.524f,
        markerY = 0.250f,
        fogPatches = listOf(
            FogPatch(0.524f, 0.250f, 0.086f, 0.100f),
        ),
        checkpointId = "shrine_belfry",
        checkpointX = 0.524f,
        checkpointY = 0.250f,
        memoryId = "memory_belfry_bell",
        memoryX = 0.524f,
        memoryY = 0.214f,
        requiredAbility = TraversalAbility.WALL_CLIMB,
        gateId = "door_belfry_wall",
    ),
    MapRoomNode(
        zoneId = ZoneId.BELFRY_ARENA,
        markerX = 0.619f,
        markerY = 0.844f,
        fogPatches = listOf(
            FogPatch(0.620f, 0.815f, 0.084f, 0.115f),
        ),
        bossId = BellkeeperBoss.BOSS_ID,
        lockBadgeX = 0.619f,
        lockBadgeY = 0.844f,
    ),
)

private const val MAP_ART_ASPECT = 1344f / 756f
private const val BAKED_PLAYER_X = 0.244f
private const val BAKED_PLAYER_Y = 0.503f

/**
 * Full-screen parchment world map faithfully presenting the exact reference artwork
 * (`img_map_parchment.jpg`) with live fog-of-war veils, pulsing player beacon,
 * objective star, checkpoint diamonds, locked region padlocks, tap-to-inspect room
 * names, and an ornamental close button.
 */
@Composable
fun ParchmentWorldMapOverlay(
    world: GameWorld,
    saveData: SaveData,
    playerX: Float,
    playerY: Float,
    language: AppLanguage,
    fullScreen: Boolean = true,
    onOpenCodex: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val strings = GameStrings.forLanguage(language)
    val codex = CodexStrings.forLanguage(language)
    val playerZone = remember(playerX, playerY) { world.zoneAt(playerX, playerY) }
    var selectedZone by remember { mutableStateOf<ZoneId?>(null) }

    val guardianDefeated = BossGuardian.BOSS_ID in saveData.defeatedBossIds
    val bellkeeperDefeated = BellkeeperBoss.BOSS_ID in saveData.defeatedBossIds
    val objectiveZone: ZoneId? = when {
        !guardianDefeated -> ZoneId.BOSS_SANCTUM
        !bellkeeperDefeated -> ZoneId.BELFRY_ARENA
        else -> null
    }

    val infinite = rememberInfiniteTransition(label = "world_map_pulse")
    val pulsePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beacon_wave",
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "star_breathe",
    )

    val containerModifier = if (fullScreen) {
        Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E1621), Color(0xFF080D16), Color(0xFF05080F)),
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { selectedZone = null },
            )
    } else {
        Modifier
            .fillMaxSize()
            .aspectRatio(MAP_ART_ASPECT)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A121E))
    }

    BoxWithConstraints(
        modifier = containerModifier.testTag("ancient_map_canvas"),
    ) {
        val density = LocalDensity.current
        val availW = maxWidth
        val availH = maxHeight
        val isWider = (availW.value / availH.value.coerceAtLeast(1f)) > MAP_ART_ASPECT
        val renderW = if (isWider) availH * MAP_ART_ASPECT else availW
        val renderH = if (isWider) availH else availW / MAP_ART_ASPECT
        val renderWPx = with(density) { renderW.toPx() }
        val renderHPx = with(density) { renderH.toPx() }

        // Exact 16:9 reference map surface: every overlay shares this exact coordinate space
        Box(
            modifier = Modifier
                .size(renderW, renderH)
                .align(Alignment.Center),
        ) {
            // 1. Untouched reference parchment map image (byte-for-byte faithful)
            Image(
                painter = painterResource(id = R.drawable.img_map_parchment),
                contentDescription = "${codex.mapTitle} — ${codex.mapSubtitle}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )

            // 2. Dynamic atmospheric fog-of-war + live pulsing markers
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Dark veil over every undiscovered zone (visited zones stay crisp & bright!)
                for (node in MAP_ROOM_NODES) {
                    val discovered = node.zoneId.name in saveData.discoveredZoneIds || node.zoneId == playerZone
                    if (!discovered) {
                        for (patch in node.fogPatches) {
                            drawFogVeil(
                                center = Offset(patch.cx * w, patch.cy * h),
                                radiusX = patch.rx * w,
                                radiusY = patch.ry * h,
                            )
                        }
                    }
                }

                // Softly veil the baked static player icon in CRYPT when the player is in another room
                if (playerZone != ZoneId.CRYPT) {
                    val patchCenter = Offset(BAKED_PLAYER_X * w, BAKED_PLAYER_Y * h)
                    val patchR = h * 0.056f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xEC1B3C55),
                                Color(0xDA17374F),
                                Color(0x88163247),
                                Color.Transparent,
                            ),
                            center = patchCenter,
                            radius = patchR,
                        ),
                        radius = patchR,
                        center = patchCenter,
                    )
                }

                // Subtle glowing POI diamonds at checkpoints (shrines) & memory dots
                for (node in MAP_ROOM_NODES) {
                    val discovered = node.zoneId.name in saveData.discoveredZoneIds || node.zoneId == playerZone
                    val cpId = node.checkpointId
                    if (cpId != null && node.zoneId != playerZone) {
                        val lit = cpId in saveData.activatedShrineIds
                        if (discovered || lit) {
                            drawPoiDiamond(
                                center = Offset(node.checkpointX * w, node.checkpointY * h),
                                radius = h * 0.020f,
                                lit = lit,
                                pulse = breathe,
                            )
                        }
                    }
                    val memId = node.memoryId
                    if (memId != null && discovered && memId !in saveData.collectedMemoryIds && node.zoneId != playerZone) {
                        drawCircle(
                            color = EchoCyan.copy(alpha = 0.35f * breathe),
                            radius = h * 0.015f,
                            center = Offset(node.memoryX * w, node.memoryY * h),
                        )
                        drawCircle(
                            color = Color(0xFFBDF4FF),
                            radius = h * 0.006f,
                            center = Offset(node.memoryX * w, node.memoryY * h),
                        )
                    }
                }

                // Shortcut routes connecting distant zones (glow cyan once opened)
                val depthsDiscovered = ZoneId.CRYPT_UNDERGROUND.name in saveData.discoveredZoneIds || ZoneId.UNDERCRYPT.name in saveData.discoveredZoneIds
                val depthsShortcutOpen = "door_depths_shortcut" in saveData.openedRuneDoors
                if (depthsDiscovered || depthsShortcutOpen) {
                    drawShortcutRoute(
                        start = Offset(0.275f * w, 0.725f * h),
                        end = Offset(0.505f * w, 0.805f * h),
                        opened = depthsShortcutOpen,
                        pulse = breathe,
                    )
                }
                val canopyDiscovered = ZoneId.HIGH_CANOPY.name in saveData.discoveredZoneIds
                val canopyShortcutOpen = "door_canopy_shortcut" in saveData.openedRuneDoors
                if (canopyDiscovered || canopyShortcutOpen) {
                    drawShortcutRoute(
                        start = Offset(0.355f * w, 0.275f * h),
                        end = Offset(0.449f * w, 0.640f * h),
                        opened = canopyShortcutOpen,
                        pulse = breathe,
                    )
                }

                // Locked-region padlock badges matching LEGENDA -> "Região Bloqueada"
                for (node in MAP_ROOM_NODES) {
                    val lx = node.lockBadgeX ?: continue
                    val ly = node.lockBadgeY ?: continue
                    val discovered = node.zoneId.name in saveData.discoveredZoneIds || node.zoneId == playerZone
                    val reqMissing = node.requiredAbility != null && node.requiredAbility.id !in saveData.unlockedAbilities
                    val gateClosed = node.gateId != null && node.gateId !in saveData.openedRuneDoors
                    val isLocked = when (node.zoneId) {
                        ZoneId.CRYPT_UNDERGROUND -> !discovered && (reqMissing || gateClosed)
                        ZoneId.HIGH_CANOPY -> !discovered && (reqMissing || gateClosed)
                        ZoneId.BOSS_SANCTUM -> !discovered && !guardianDefeated && (reqMissing || gateClosed)
                        ZoneId.BELFRY_ARENA -> !guardianDefeated && !discovered
                        else -> false
                    }
                    if (isLocked) {
                        val badgeOffsetX = if (node.zoneId == objectiveZone) 0.036f else 0f
                        val badgeOffsetY = if (node.zoneId == objectiveZone) -0.028f else 0f
                        drawLockBadge(
                            center = Offset((lx + badgeOffsetX) * w, (ly + badgeOffsetY) * h),
                            badgeSize = h * 0.036f,
                        )
                    }
                }

                // Objective star beacon (glowing cyan 4-point compass matching LEGENDA -> "Objetivo")
                if (objectiveZone != null) {
                    val objNode = MAP_ROOM_NODES.firstOrNull { it.zoneId == objectiveZone }
                    if (objNode != null && objNode.zoneId != playerZone) {
                        drawObjectiveStar(
                            center = Offset(objNode.markerX * w, objNode.markerY * h),
                            outerR = h * 0.036f,
                            breathe = breathe,
                            pulsePhase = pulsePhase,
                        )
                    }
                } else {
                    // Both bosses defeated: subtle celebratory golden star halo over Bell Arena
                    val belfryNode = MAP_ROOM_NODES.firstOrNull { it.zoneId == ZoneId.BELFRY_ARENA }
                    if (belfryNode != null && belfryNode.zoneId != playerZone) {
                        drawCircle(
                            color = EmberGold.copy(alpha = 0.25f * breathe),
                            radius = h * 0.034f,
                            center = Offset(belfryNode.markerX * w, belfryNode.markerY * h),
                        )
                    }
                }

                // Selected room golden-cyan reticle
                val sel = selectedZone?.let { z -> MAP_ROOM_NODES.firstOrNull { it.zoneId == z } }
                if (sel != null) {
                    drawSelectionReticle(
                        center = Offset(sel.markerX * w, sel.markerY * h),
                        radius = h * 0.056f,
                        pulse = breathe,
                    )
                }

                // Live pulsing Jogador marker (always drawn on top in active room)
                val playerNode = MAP_ROOM_NODES.firstOrNull { it.zoneId == playerZone } ?: MAP_ROOM_NODES.first()
                drawPlayerBeacon(
                    center = Offset(playerNode.markerX * w, playerNode.markerY * h),
                    baseR = h * 0.034f,
                    pulsePhase = pulsePhase,
                    breathe = breathe,
                )
            }

            // 3. Invisible >= 48.dp interactive tap targets over every room for area names
            val touchSizeDp = 52.dp
            val touchSizePx = with(density) { touchSizeDp.toPx() }
            for (node in MAP_ROOM_NODES) {
                val tx = (node.markerX * renderWPx - touchSizePx * 0.5f).roundToInt()
                val ty = (node.markerY * renderHPx - touchSizePx * 0.5f).roundToInt()
                val discovered = node.zoneId.name in saveData.discoveredZoneIds || node.zoneId == playerZone
                val roomLabel = if (discovered) {
                    formatRoomTitle(node.zoneId, strings, codex)
                } else {
                    codex.mapRoomUnknown
                }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(tx, ty) }
                        .size(touchSizeDp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = EchoCyan),
                            role = Role.Button,
                            onClick = {
                                selectedZone = if (selectedZone == node.zoneId) null else node.zoneId
                            },
                        )
                        .semantics { contentDescription = roomLabel }
                        .testTag("map_room_${node.zoneId.name}"),
                )
            }
        }

        // 4. Safe-area HUD chrome anchored inside outer frame margins (never overlaps MAPA / LEGENDA)
        if (fullScreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                // Top-left: subtle antique-bronze Codex switch + saved discovery count
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onOpenCodex != null) {
                        MapOrnamentalPillButton(
                            label = codex.mapBackToCodex,
                            testTag = "map_open_codex_button",
                            onClick = onOpenCodex,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xCC070D17),
                        border = BorderStroke(1.dp, BronzeBorder.copy(alpha = 0.72f)),
                    ) {
                        Text(
                            text = "${saveData.discoveredZoneIds.size}/${ZoneId.entries.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = EmberGold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }

                // Top-right: ornamental gilded circular Close button matching Options reference photo
                if (onClose != null) {
                    MapOrnamentalCloseButton(
                        contentDescription = codex.mapCloseDesc,
                        onClick = onClose,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }

                // Bottom-left: selected area name plaque (sits cleanly over dark mist corner)
                val inspectedZone = selectedZone ?: playerZone
                val inspectedNode = MAP_ROOM_NODES.firstOrNull { it.zoneId == inspectedZone }
                val inspectedDiscovered = inspectedZone.name in saveData.discoveredZoneIds || inspectedZone == playerZone
                AnimatedVisibility(
                    visible = inspectedNode != null,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.align(Alignment.BottomStart),
                ) {
                    if (inspectedNode != null) {
                        val isCurrent = inspectedZone == playerZone
                        val isObjective = inspectedZone == objectiveZone
                        val bossCleared = when (inspectedZone) {
                            ZoneId.BOSS_SANCTUM -> guardianDefeated
                            ZoneId.BELFRY_ARENA -> bellkeeperDefeated
                            else -> false
                        }
                        val statusText = when {
                            isCurrent -> codex.mapStatusCurrent
                            !inspectedDiscovered -> codex.mapStatusLocked
                            bossCleared -> codex.mapStatusCleared
                            isObjective -> codex.mapStatusObjective
                            else -> codex.mapStatusDiscovered
                        }
                        val statusColor = when {
                            isCurrent -> EchoCyan
                            !inspectedDiscovered -> AshGrey
                            bossCleared -> VitalMint
                            isObjective -> EmberGold
                            else -> Color(0xFF9AD3EA)
                        }
                        val cpId = inspectedNode.checkpointId
                        val cpInfo = when {
                            !inspectedDiscovered || cpId == null -> null
                            cpId in saveData.activatedShrineIds -> codex.mapCheckpointLit
                            else -> codex.mapCheckpointUnlit
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xE608101C),
                            border = BorderStroke(1.3.dp, BronzeBorderBright.copy(alpha = 0.84f)),
                            modifier = Modifier
                                .widthIn(min = 190.dp, max = 300.dp)
                                .testTag("map_area_tooltip"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (inspectedDiscovered) {
                                        formatRoomTitle(inspectedZone, strings, codex)
                                    } else {
                                        codex.mapRoomUnknown
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 12.sp,
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (inspectedDiscovered) MoonIvory else CrackedBone.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = statusColor,
                                    )
                                    if (cpInfo != null) {
                                        Text(
                                            text = "· $cpInfo",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = if (cpId in saveData.activatedShrineIds) EchoCyan.copy(alpha = 0.9f) else AshGrey,
                                        )
                                    }
                                }
                                val reqAbility = inspectedNode.requiredAbility
                                val gateStillClosed = inspectedNode.gateId != null && inspectedNode.gateId !in saveData.openedRuneDoors
                                val shortcutOpened = when (inspectedZone) {
                                    ZoneId.CRYPT_UNDERGROUND -> "door_depths_shortcut" in saveData.openedRuneDoors
                                    ZoneId.HIGH_CANOPY -> "door_canopy_shortcut" in saveData.openedRuneDoors
                                    else -> false
                                }
                                if (reqAbility != null && (reqAbility.id !in saveData.unlockedAbilities || (!inspectedDiscovered && gateStillClosed))) {
                                    Text(
                                        text = "${codex.mapRequiresPrefix}: ${reqAbility.subtitle(language)} · ${reqAbility.unlockHint(language)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                        color = EmberGold.copy(alpha = 0.92f),
                                    )
                                } else if (shortcutOpened) {
                                    Text(
                                        text = "✦ ${codex.mapShortcutLabel}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.8.sp),
                                        color = VitalMint.copy(alpha = 0.90f),
                                    )
                                } else if (selectedZone == null) {
                                    Text(
                                        text = codex.mapTapHint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                        color = CrackedBone.copy(alpha = 0.56f),
                                    )
                                } else if (!inspectedDiscovered) {
                                    Text(
                                        text = codex.mapRoomUnknownHint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                        color = AshGrey.copy(alpha = 0.75f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatRoomTitle(
    zoneId: ZoneId,
    strings: com.example.game.core.LocalizedCopy,
    codex: com.example.game.core.CodexLocalizedCopy,
): String = when (zoneId) {
    ZoneId.CRYPT -> strings.zoneCrypt
    ZoneId.CRYPT_UNDERGROUND -> strings.zoneCryptUnderground
    ZoneId.GLADE -> "${codex.mapAliasGlade} · ${strings.zoneGlade}"
    ZoneId.HIGH_CANOPY -> strings.zoneHighCanopy
    ZoneId.RUINS -> "${codex.mapAliasRuins} · ${strings.zoneRuins}"
    ZoneId.UNDERCRYPT -> strings.zoneUndercrypt
    ZoneId.BOSS_SANCTUM -> "${codex.mapAliasSanctum} · ${strings.zoneBossSanctum}"
    ZoneId.SUNKEN_BELFRY -> strings.zoneSunkenBelfry
    ZoneId.BELFRY_ARENA -> strings.zoneBelfryArena
}

private fun DrawScope.drawShortcutRoute(
    start: Offset,
    end: Offset,
    opened: Boolean,
    pulse: Float,
) {
    val lineColor = if (opened) {
        EchoCyan.copy(alpha = 0.72f * pulse)
    } else {
        BronzeBorder.copy(alpha = 0.36f)
    }
    drawLine(
        color = lineColor,
        start = start,
        end = end,
        strokeWidth = if (opened) 2.4f else 1.5f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f),
    )
    if (opened) {
        val mid = Offset((start.x + end.x) * 0.5f, (start.y + end.y) * 0.5f)
        drawCircle(EchoCyan.copy(alpha = 0.4f), radius = 5.5f, center = mid)
        drawCircle(MoonIvory, radius = 2.4f, center = mid)
    }
}

private fun DrawScope.drawFogVeil(center: Offset, radiusX: Float, radiusY: Float) {
    val maxR = maxOf(radiusX, radiusY)
    val scaleX = radiusX / maxR
    val scaleY = radiusY / maxR
    withTransform({
        translate(left = center.x, top = center.y)
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xDC050A14),
                    0.56f to Color(0xC2070E1A),
                    0.82f to Color(0x7008111F),
                    1.0f to Color.Transparent,
                ),
                center = Offset.Zero,
                radius = maxR,
            ),
            radius = maxR,
            center = Offset.Zero,
        )
    }
}

private fun DrawScope.drawPlayerBeacon(
    center: Offset,
    baseR: Float,
    pulsePhase: Float,
    breathe: Float,
) {
    // Two staggered expanding sonar pulse rings
    for (waveOffset in listOf(0f, 0.5f)) {
        val t = (pulsePhase + waveOffset) % 1f
        val ringR = baseR * (1.0f + t * 1.45f)
        val ringAlpha = (1f - t) * 0.72f
        drawCircle(
            color = EchoCyan.copy(alpha = ringAlpha),
            radius = ringR,
            center = center,
            style = Stroke(width = 2.6f * (1f - t * 0.5f)),
        )
    }
    // Outer soft cyan bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(EchoCyan.copy(alpha = 0.45f * breathe), Color.Transparent),
            center = center,
            radius = baseR * 1.65f,
        ),
        radius = baseR * 1.65f,
        center = center,
    )
    // Medallion base matching LEGENDA -> Jogador
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xF0122A44), Color(0xF208121E)),
            center = center,
            radius = baseR,
        ),
        radius = baseR,
        center = center,
    )
    drawCircle(
        color = BronzeBorderBright,
        radius = baseR,
        center = center,
        style = Stroke(width = 2.2f),
    )
    drawCircle(
        color = EchoCyan.copy(alpha = 0.8f),
        radius = baseR * 0.80f,
        center = center,
        style = Stroke(width = 1.2f),
    )
    // Upward cyan teardrop/arrow pointer matching reference icon
    val tipR = baseR * 0.58f
    val drop = Path().apply {
        moveTo(center.x, center.y - tipR)
        cubicTo(
            center.x + tipR * 0.78f,
            center.y + tipR * 0.05f,
            center.x + tipR * 0.62f,
            center.y + tipR * 0.76f,
            center.x,
            center.y + tipR * 0.62f,
        )
        cubicTo(
            center.x - tipR * 0.62f,
            center.y + tipR * 0.76f,
            center.x - tipR * 0.78f,
            center.y + tipR * 0.05f,
            center.x,
            center.y - tipR,
        )
        close()
    }
    drawPath(drop, color = EchoCyan)
    drawPath(drop, color = MoonIvory, style = Stroke(width = 1.2f, join = StrokeJoin.Round))
    drawCircle(Color.White, radius = baseR * 0.14f, center = Offset(center.x, center.y + tipR * 0.16f))
}

private fun DrawScope.drawObjectiveStar(
    center: Offset,
    outerR: Float,
    breathe: Float,
    pulsePhase: Float,
) {
    val ringR = outerR * (0.95f + pulsePhase * 0.75f)
    drawCircle(
        color = EchoCyan.copy(alpha = (1f - pulsePhase) * 0.55f),
        radius = ringR,
        center = center,
        style = Stroke(width = 1.8f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(EchoCyan.copy(alpha = 0.42f * breathe), Color.Transparent),
            center = center,
            radius = outerR * 1.45f,
        ),
        radius = outerR * 1.45f,
        center = center,
    )
    val innerR = outerR * 0.30f
    val star = Path().apply {
        moveTo(center.x, center.y - outerR)
        lineTo(center.x + innerR, center.y - innerR)
        lineTo(center.x + outerR, center.y)
        lineTo(center.x + innerR, center.y + innerR)
        lineTo(center.x, center.y + outerR)
        lineTo(center.x - innerR, center.y + innerR)
        lineTo(center.x - outerR, center.y)
        lineTo(center.x - innerR, center.y - innerR)
        close()
    }
    drawPath(star, color = EchoCyan)
    drawPath(star, color = BronzeBorderBright, style = Stroke(width = 1.3f, join = StrokeJoin.Miter))
    drawCircle(Color.White, radius = outerR * 0.16f, center = center)
}

private fun DrawScope.drawPoiDiamond(
    center: Offset,
    radius: Float,
    lit: Boolean,
    pulse: Float,
) {
    val glowCol = if (lit) EchoCyan else EmberGold
    drawCircle(
        color = glowCol.copy(alpha = (if (lit) 0.36f else 0.22f) * pulse),
        radius = radius * 1.7f,
        center = center,
    )
    val rx = radius * 0.72f
    val ry = radius * 1.15f
    val diamond = Path().apply {
        moveTo(center.x, center.y - ry)
        lineTo(center.x + rx, center.y)
        lineTo(center.x, center.y + ry)
        lineTo(center.x - rx, center.y)
        close()
    }
    drawPath(diamond, color = if (lit) EchoCyan else Color(0xFFBFA069))
    drawPath(
        diamond,
        color = if (lit) Color.White.copy(alpha = 0.9f) else AbyssBlack,
        style = Stroke(width = 1.2f, join = StrokeJoin.Miter),
    )
}

private fun DrawScope.drawLockBadge(center: Offset, badgeSize: Float) {
    val half = badgeSize * 0.5f
    drawRoundRect(
        color = Color(0xEC0C121D),
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(badgeSize, badgeSize),
        cornerRadius = CornerRadius(badgeSize * 0.16f, badgeSize * 0.16f),
    )
    drawRoundRect(
        color = BronzeBorderBright.copy(alpha = 0.9f),
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(badgeSize, badgeSize),
        cornerRadius = CornerRadius(badgeSize * 0.16f, badgeSize * 0.16f),
        style = Stroke(width = 1.6f),
    )
    // Padlock shackle
    val shackleW = badgeSize * 0.36f
    val shackleH = badgeSize * 0.26f
    drawArc(
        color = CrackedBone.copy(alpha = 0.9f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - shackleW * 0.5f, center.y - badgeSize * 0.31f),
        size = Size(shackleW, shackleH * 1.4f),
        style = Stroke(width = 1.7f, cap = StrokeCap.Round),
    )
    // Padlock body
    val bodyW = badgeSize * 0.50f
    val bodyH = badgeSize * 0.34f
    drawRoundRect(
        color = Color(0xFFB69D70),
        topLeft = Offset(center.x - bodyW * 0.5f, center.y - badgeSize * 0.06f),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(2f, 2f),
    )
    drawCircle(AbyssBlack, radius = badgeSize * 0.06f, center = Offset(center.x, center.y + badgeSize * 0.10f))
}

private fun DrawScope.drawSelectionReticle(center: Offset, radius: Float, pulse: Float) {
    val col = EmberGold.copy(alpha = 0.85f * pulse)
    val arcSpan = 28f
    for (start in listOf(30f, 120f, 210f, 300f)) {
        drawArc(
            color = col,
            startAngle = start,
            sweepAngle = arcSpan,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun MapOrnamentalCloseButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = EchoCyan),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription }
            .testTag("close_inventory_button"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.45f
            // Subtle outer glow
            drawCircle(
                color = EchoCyan.copy(alpha = 0.18f),
                radius = r * 1.18f,
                center = c,
            )
            // Deep obsidian medallion interior
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xF0152234), Color(0xF5070C14)),
                    center = c,
                    radius = r,
                ),
                radius = r,
                center = c,
            )
            // Double gilded antique-bronze ring
            drawCircle(
                color = BronzeBorderBright,
                radius = r,
                center = c,
                style = Stroke(width = 2.2.dp.toPx()),
            )
            drawCircle(
                color = EchoCyan.copy(alpha = 0.42f),
                radius = r * 0.80f,
                center = c,
                style = Stroke(width = 0.9.dp.toPx()),
            )
            // Cardinal diamond studs
            val studR = 2.4.dp.toPx()
            for (i in 0..3) {
                val ang = Math.toRadians(i * 90.0)
                val sx = c.x + (cos(ang) * r).toFloat()
                val sy = c.y + (sin(ang) * r).toFloat()
                val d = Path().apply {
                    moveTo(sx, sy - studR)
                    lineTo(sx + studR, sy)
                    lineTo(sx, sy + studR)
                    lineTo(sx - studR, sy)
                    close()
                }
                drawPath(d, color = if (i % 2 == 0) EmberGold else EchoCyan)
            }
            // Crisp ivory X glyph
            val arm = r * 0.36f
            drawLine(
                color = MoonIvory,
                start = Offset(c.x - arm, c.y - arm),
                end = Offset(c.x + arm, c.y + arm),
                strokeWidth = 2.3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = MoonIvory,
                start = Offset(c.x + arm, c.y - arm),
                end = Offset(c.x - arm, c.y + arm),
                strokeWidth = 2.3.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun MapOrnamentalPillButton(
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = EchoCyan),
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xDD070E18), Color(0xE8101C2E), Color(0xDD070E18)),
                    )
                )
                .border(1.2.dp, BronzeBorderBright.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EchoesIcon(
                kind = EchoesIconKind.STATUS_WARDEN,
                modifier = Modifier.size(14.dp),
                tint = EmberGold,
            )
            Spacer(modifier = Modifier.size(1.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MoonIvory,
            )
        }
    }
}
