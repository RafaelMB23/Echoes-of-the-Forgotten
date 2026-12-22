package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.boss.BellkeeperBoss
import com.example.game.boss.BossGuardian
import com.example.game.core.AppLanguage
import com.example.game.core.CodexStrings
import com.example.game.core.GameConfig
import com.example.game.core.GameStrings
import com.example.game.core.ZoneId
import com.example.game.data.BestiaryCatalog
import com.example.game.data.BestiaryEntry
import com.example.game.data.SkillBranch
import com.example.game.data.SkillNodeDef
import com.example.game.data.SkillTreeCatalog
import com.example.game.enemies.EnemyKind
import com.example.game.save.SaveData
import com.example.game.world.GameWorld
import com.example.game.world.InteractableType
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BelfryViolet
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.CryptSlate
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EmberGold
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.VitalMint
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Reference Sheet 1 ÁRVORE DE HABILIDADES:
 * - 3-header bar: Guerreiro | Espectro | Guardião da Memória
 * - Luminous radial/diamond constellation with circular glowing node medallions & energy links
 * - Selected-node tooltip/unlock bar
 * - Bottom centered Pontos Disponíveis: X
 */
@Composable
fun SkillTreeTabContent(
    saveData: SaveData,
    availablePoints: Int,
    language: AppLanguage,
    onUnlockSkill: (String) -> Unit,
) {
    val codex = CodexStrings.forLanguage(language)
    val allNodes = SkillTreeCatalog.nodes
    var selectedId by remember {
        mutableStateOf(
            allNodes.firstOrNull { SkillTreeCatalog.canUnlock(it, saveData.unlockedSkillIds, availablePoints) }?.id
                ?: allNodes.first().id
        )
    }
    val selectedNode = allNodes.firstOrNull { it.id == selectedId } ?: allNodes.first()

    // 3-Header bar (Guerreiro | Espectro | Guardião da Memória) matching Sheet 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xCC0D1628))
            .border(1.2.dp, BronzeBorderBright.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SkillBranch.entries.forEach { branch ->
            val branchAccent = branchColor(branch)
            val isBranchSelected = selectedNode.branch == branch
            val iconKind = when (branch) {
                SkillBranch.WARRIOR -> EchoesIconKind.SKILL_WARRIOR
                SkillBranch.WRAITH -> EchoesIconKind.SKILL_WRAITH
                SkillBranch.MEMORY_KEEPER -> EchoesIconKind.SKILL_MEMORY
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isBranchSelected) branchAccent.copy(alpha = 0.22f) else Color.Transparent)
                    .border(
                        if (isBranchSelected) 1.dp else 0.dp,
                        if (isBranchSelected) branchAccent.copy(alpha = 0.85f) else Color.Transparent,
                        RoundedCornerShape(6.dp),
                    )
                    .clickable {
                        SkillTreeCatalog.nodesByBranch(branch).firstOrNull()?.let { selectedId = it.id }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EchoesIcon(kind = iconKind, modifier = Modifier.size(16.dp), tint = branchAccent)
                    Text(
                        text = SkillTreeCatalog.branchName(branch, language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isBranchSelected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                        ),
                        color = if (isBranchSelected) MoonIvory else CrackedBone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    // Constellation Canvas with circular glowing medallions & energy beams (Sheet 1)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF14223D), Color(0xFF0A111F), AbyssBlack),
                )
            )
            .border(1.2.dp, BronzeBorder.copy(alpha = 0.72f), RoundedCornerShape(10.dp)),
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()

        // Compute normalized positions forming 3 linked radial/diamond clusters (Warrior left, Wraith center, Memory right)
        val positions = remember(allNodes) {
            val map = mutableMapOf<String, Pair<Float, Float>>()
            SkillBranch.entries.forEachIndexed { bIdx, branch ->
                val bNodes = SkillTreeCatalog.nodesByBranch(branch)
                val cx = when (bIdx) {
                    0 -> 0.19f
                    1 -> 0.50f
                    else -> 0.81f
                }
                bNodes.forEachIndexed { idx, node ->
                    val (dx, dy) = when {
                        bNodes.size == 1 -> 0f to 0.50f
                        bNodes.size == 2 -> (if (idx == 0) 0f else 0f) to (if (idx == 0) 0.28f else 0.72f)
                        bNodes.size == 3 -> when (idx) {
                            0 -> 0f to 0.22f
                            1 -> (if (bIdx == 1) -0.09f else 0.06f * (if (bIdx == 0) -1 else 1)) to 0.52f
                            else -> 0f to 0.80f
                        }
                        else -> when (idx % 4) {
                            0 -> 0f to 0.22f
                            1 -> -0.08f to 0.50f
                            2 -> 0.08f to 0.50f
                            else -> 0f to 0.78f
                        }
                    }
                    map[node.id] = (cx + dx).coerceIn(0.08f, 0.92f) to dy.coerceIn(0.16f, 0.84f)
                }
            }
            map
        }

        // Draw luminous constellation lines & subtle starfield behind nodes
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle constellation background star dots
            for (i in 0..24) {
                val sx = ((i * 97) % 100) / 100f * size.width
                val sy = ((i * 53) % 100) / 100f * size.height
                drawCircle(MoonIvory.copy(alpha = 0.16f), radius = if (i % 4 == 0) 2f else 1.2f, center = Offset(sx, sy))
            }

            // Cross-branch spine links between cluster centers
            val ySpine = size.height * 0.50f
            drawLine(
                color = EchoCyan.copy(alpha = 0.26f),
                start = Offset(size.width * 0.19f, ySpine),
                end = Offset(size.width * 0.81f, ySpine),
                strokeWidth = 2.0f,
            )

            // Intra-branch prerequisite lines
            allNodes.forEach { node ->
                val toPos = positions[node.id] ?: return@forEach
                val reqId = node.requiresId ?: return@forEach
                val fromPos = positions[reqId] ?: return@forEach
                val unlocked = node.id in saveData.unlockedSkillIds
                val prereqMet = reqId in saveData.unlockedSkillIds
                val accent = branchColor(node.branch)
                val p1 = Offset(fromPos.first * size.width, fromPos.second * size.height)
                val p2 = Offset(toPos.first * size.width, toPos.second * size.height)
                if (unlocked || prereqMet) {
                    drawLine(accent.copy(alpha = 0.34f), p1, p2, strokeWidth = 7f, cap = StrokeCap.Round)
                }
                drawLine(
                    color = when {
                        unlocked -> accent
                        prereqMet -> accent.copy(alpha = 0.72f)
                        else -> AshGrey.copy(alpha = 0.28f)
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = if (unlocked) 3.0f else 1.8f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Render circular clickable glowing medallions matching Sheet 1
        allNodes.forEach { node ->
            val norm = positions[node.id] ?: return@forEach
            val unlocked = node.id in saveData.unlockedSkillIds
            val canUnlock = SkillTreeCatalog.canUnlock(node, saveData.unlockedSkillIds, availablePoints)
            val isSelected = selectedNode.id == node.id
            val accent = branchColor(node.branch)
            val iconKind = when (node.branch) {
                SkillBranch.WARRIOR -> EchoesIconKind.SKILL_WARRIOR
                SkillBranch.WRAITH -> EchoesIconKind.SKILL_WRAITH
                SkillBranch.MEMORY_KEEPER -> EchoesIconKind.SKILL_MEMORY
            }
            val nodeSizeDp = 50.dp
            val nodePx = with(androidx.compose.ui.platform.LocalDensity.current) { nodeSizeDp.toPx() }
            val offsetX = (norm.first * wPx - nodePx * 0.5f).roundToInt()
            val offsetY = (norm.second * hPx - nodePx * 0.5f).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .size(nodeSizeDp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (unlocked) accent.copy(alpha = 0.50f) else if (canUnlock) Color(0xFF1F3860) else Color(0xFF0C1422),
                                Color(0xFF070B14),
                            ),
                        )
                    )
                    .border(
                        width = if (isSelected) 2.6.dp else if (unlocked || canUnlock) 1.8.dp else 1.1.dp,
                        color = when {
                            isSelected -> MoonIvory
                            unlocked -> accent
                            canUnlock -> BronzeBorderBright
                            else -> AshGrey.copy(alpha = 0.35f)
                        },
                        shape = CircleShape,
                    )
                    .clickable { selectedId = node.id }
                    .testTag("skill_node_${node.id}"),
                contentAlignment = Alignment.Center,
            ) {
                EchoesIcon(
                    kind = iconKind,
                    modifier = Modifier.size(22.dp),
                    tint = when {
                        unlocked -> MoonIvory
                        canUnlock -> accent
                        else -> AshGrey.copy(alpha = 0.48f)
                    },
                )
            }
        }
    }

    // Selected Node Details & Unlock Footer
    val selUnlocked = selectedNode.id in saveData.unlockedSkillIds
    val selCanUnlock = SkillTreeCatalog.canUnlock(selectedNode, saveData.unlockedSkillIds, availablePoints)
    val selPrereqMet = selectedNode.requiresId == null || selectedNode.requiresId in saveData.unlockedSkillIds
    val selAccent = branchColor(selectedNode.branch)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xD90E1626),
        border = BorderStroke(1.2.dp, selAccent.copy(alpha = 0.78f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = selectedNode.name(language),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = MoonIvory,
                    )
                    Text(
                        text = "T${selectedNode.tier}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = selAccent,
                    )
                }
                Text(
                    text = selectedNode.description(language),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = CrackedBone,
                )
            }

            if (selUnlocked) {
                Text(
                    text = codex.skillUnlocked,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = VitalMint,
                )
            } else {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selCanUnlock) EchoCyanDeep else AbyssBlack.copy(alpha = 0.55f))
                        .border(1.dp, if (selCanUnlock) selAccent else AshGrey.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                        .clickable(enabled = selCanUnlock) { onUnlockSkill(selectedNode.id) }
                        .padding(horizontal = 14.dp)
                        .testTag("unlock_skill_${selectedNode.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (selPrereqMet) "${codex.skillUnlock} (${selectedNode.cost})" else codex.skillLockedReq,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = if (selCanUnlock) MoonIvory else AshGrey.copy(alpha = 0.55f),
                    )
                }
            }
        }
    }

    // Bottom centered Pontos Disponíveis: X matching Sheet 1
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = codex.skillsAvailable(availablePoints),
            style = MaterialTheme.typography.labelLarge.copy(
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = if (availablePoints > 0) EmberGold else CrackedBone,
        )
    }
}

private fun branchColor(branch: SkillBranch): Color = when (branch) {
    SkillBranch.WARRIOR -> EmberGold
    SkillBranch.WRAITH -> EchoCyan
    SkillBranch.MEMORY_KEEPER -> BelfryViolet
}

/**
 * Reference Sheet 1 MAPA:
 * - Warm antique parchment/sepia-bronze dungeon map framed in heavy bronze border
 * - Connected chambers (blue/cyan discovered, dark crimson-brown locked/undiscovered)
 * - Right-side Legenda panel listing Jogador, Objetivo, Ponto de Interesse, Região Descoberta, Região Bloqueada
 */
@Composable
fun AncientMapTabContent(
    world: GameWorld,
    saveData: SaveData,
    playerX: Float,
    playerY: Float,
    language: AppLanguage,
) {
    val codex = CodexStrings.forLanguage(language)
    val strings = GameStrings.forLanguage(language)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = codex.mapTitle,
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                    color = EmberGold,
                )
                Text(
                    text = codex.mapSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AshGrey,
                )
            }
            Text(
                text = "${saveData.discoveredZoneIds.size}/${ZoneId.entries.size}",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                color = EchoCyan,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Warm antique parchment cartographic map (Sheet 1)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF9F845D), Color(0xFF7B603F), Color(0xFF4D3922)),
                        )
                    )
                    .border(2.dp, BronzeBorderBright, RoundedCornerShape(8.dp))
                    .testTag("ancient_map_canvas"),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val worldW = GameConfig.WORLD_WIDTH
                    val worldH = GameConfig.WORLD_HEIGHT

                    // Aged ink grid lines
                    val gridCol = Color(0x30362412)
                    for (gx in 1..7) {
                        val x = w * (gx / 8f)
                        drawLine(gridCol, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    }
                    for (gy in 1..3) {
                        val y = h * (gy / 4f)
                        drawLine(gridCol, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    // Ornate compass rose top-left
                    val crCenter = Offset(20f, 20f)
                    drawCircle(Color(0x99352412), radius = 14f, center = crCenter, style = Stroke(width = 1.2f))
                    for (i in 0..3) {
                        val ang = i * (Math.PI / 2.0)
                        val tip = Offset(
                            crCenter.x + cos(ang).toFloat() * 14f,
                            crCenter.y + sin(ang).toFloat() * 14f,
                        )
                        drawLine(Color(0xCC2C1D0E), crCenter, tip, strokeWidth = 1.4f)
                    }

                    // Horizontal parchment dungeon corridor spine
                    drawLine(
                        color = Color(0xFF3E2B17),
                        start = Offset(w * 0.03f, h * 0.56f),
                        end = Offset(w * 0.97f, h * 0.56f),
                        strokeWidth = 6f,
                    )
                    drawLine(
                        color = Color(0x88E5CA94),
                        start = Offset(w * 0.03f, h * 0.56f),
                        end = Offset(w * 0.97f, h * 0.56f),
                        strokeWidth = 1.6f,
                    )

                    // Draw each zone chamber from GameWorld (blue-slate discovered, crimson-brown locked)
                    world.zones.forEach { z ->
                        val discovered = z.zoneId.name in saveData.discoveredZoneIds
                        val left = (z.rect.left / worldW).coerceIn(0f, 1f) * w
                        val right = (z.rect.right / worldW).coerceIn(0f, 1f) * w
                        val top = (z.rect.top / worldH).coerceIn(0.08f, 0.85f) * h
                        val bottom = (z.rect.bottom / worldH).coerceIn(0.24f, 0.94f) * h
                        val boxW = (right - left).coerceAtLeast(18f)
                        val boxH = (bottom - top).coerceAtLeast(28f)

                        val fillColor = if (!discovered) {
                            Color(0xCC6B3025)
                        } else when (z.zoneId) {
                            ZoneId.BOSS_SANCTUM -> if (BossGuardian.BOSS_ID in saveData.defeatedBossIds) Color(0xCC3C6E63) else Color(0xCC7B2B2E)
                            ZoneId.BELFRY_ARENA -> if (BellkeeperBoss.BOSS_ID in saveData.defeatedBossIds) Color(0xCC3C6E63) else Color(0xCC5A3C72)
                            else -> Color(0xCC4B6D88)
                        }
                        val borderCol = if (!discovered) Color(0xFF3E1C14) else Color(0xFF213447)

                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(left + 1.5f, top),
                            size = Size((boxW - 3f).coerceAtLeast(12f), boxH),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        drawRoundRect(
                            color = borderCol,
                            topLeft = Offset(left + 1.5f, top),
                            size = Size((boxW - 3f).coerceAtLeast(12f), boxH),
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(width = 1.8f),
                        )
                        // Subtle inner bevel highlight
                        drawRoundRect(
                            color = if (discovered) Color(0x55A7D8F5) else Color(0x33D97762),
                            topLeft = Offset(left + 3.5f, top + 2f),
                            size = Size((boxW - 7f).coerceAtLeast(8f), boxH - 4f),
                            cornerRadius = CornerRadius(2.5f, 2.5f),
                            style = Stroke(width = 0.8f),
                        )
                    }

                    // Interactables (Ponto de Interesse)
                    world.interactables.forEach { item ->
                        val z = world.zoneAt(item.x, item.y)
                        val discovered = z.name in saveData.discoveredZoneIds
                        if (!discovered && item.type != InteractableType.SHRINE_CHECKPOINT) return@forEach
                        val ix = (item.x / worldW).coerceIn(0f, 1f) * w
                        val iy = (item.y / worldH).coerceIn(0.14f, 0.88f) * h
                        when (item.type) {
                            InteractableType.SHRINE_CHECKPOINT -> {
                                val activated = item.id in saveData.activatedShrineIds
                                val p = Path().apply {
                                    moveTo(ix, iy - 5f)
                                    lineTo(ix + 4f, iy)
                                    lineTo(ix, iy + 5f)
                                    lineTo(ix - 4f, iy)
                                    close()
                                }
                                drawPath(p, color = if (activated) EchoCyan else Color(0xFFB39B76))
                                drawPath(p, color = AbyssBlack, style = Stroke(width = 0.8f))
                            }
                            InteractableType.MEMORY_FRAGMENT -> {
                                val done = item.rewardId in saveData.collectedMemoryIds
                                drawCircle(if (done) VitalMint else EchoCyan, radius = 4f, center = Offset(ix, iy))
                                drawCircle(AbyssBlack, radius = 4f, center = Offset(ix, iy), style = Stroke(width = 0.8f))
                            }
                            InteractableType.RELIC_CHEST -> {
                                val done = item.id in saveData.openedChestIds
                                drawRect(if (done) AshGrey else EmberGold, Offset(ix - 3.4f, iy - 3.4f), Size(6.8f, 6.8f))
                                drawRect(AbyssBlack, Offset(ix - 3.4f, iy - 3.4f), Size(6.8f, 6.8f), style = Stroke(width = 0.8f))
                            }
                        }
                    }

                    // Boss / Objetivo beacons (golden crown diamonds)
                    val gX = (4520f / worldW) * w
                    val gY = h * 0.54f
                    drawCircle(if (BossGuardian.BOSS_ID in saveData.defeatedBossIds) VitalMint else EmberGold, radius = 6f, center = Offset(gX, gY))
                    drawCircle(AbyssBlack, radius = 6f, center = Offset(gX, gY), style = Stroke(width = 1.2f))

                    val bX = (6760f / worldW) * w
                    val bY = h * 0.54f
                    drawCircle(if (BellkeeperBoss.BOSS_ID in saveData.defeatedBossIds) VitalMint else EmberGold, radius = 6f, center = Offset(bX, bY))
                    drawCircle(AbyssBlack, radius = 6f, center = Offset(bX, bY), style = Stroke(width = 1.2f))

                    // Real-time Jogador marker (bright cyan glowing triangle/beacon)
                    val px = (playerX / worldW).coerceIn(0f, 1f) * w
                    val py = (playerY / worldH).coerceIn(0.14f, 0.88f) * h
                    drawCircle(EchoCyan.copy(alpha = 0.42f), radius = 11f, center = Offset(px, py))
                    val tri = Path().apply {
                        moveTo(px, py - 6.5f)
                        lineTo(px + 5.5f, py + 4.5f)
                        lineTo(px - 5.5f, py + 4.5f)
                        close()
                    }
                    drawPath(tri, color = EchoCyan)
                    drawPath(tri, color = MoonIvory, style = Stroke(width = 1.1f, join = StrokeJoin.Round))
                }
            }

            // Right-side Legenda panel matching Sheet 1
            Column(
                modifier = Modifier
                    .width(166.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xE00C121D))
                    .border(1.4.dp, BronzeBorderBright.copy(alpha = 0.80f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (language == AppLanguage.PT_BR) "LEGENDA" else "LEGEND",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold),
                    color = EmberGold,
                )
                MapLegendItem(
                    color = EchoCyan,
                    label = if (language == AppLanguage.PT_BR) "Jogador" else "Player",
                    square = false,
                )
                MapLegendItem(
                    color = EmberGold,
                    label = if (language == AppLanguage.PT_BR) "Objetivo" else "Objective",
                    square = false,
                )
                MapLegendItem(
                    color = Color(0xFF7BE9FF),
                    label = if (language == AppLanguage.PT_BR) "Ponto de Interesse" else "Point of Interest",
                    square = false,
                )
                MapLegendItem(
                    color = Color(0xFF4B6D88),
                    label = if (language == AppLanguage.PT_BR) "Região Descoberta" else "Discovered Region",
                    square = true,
                )
                MapLegendItem(
                    color = Color(0xFF6B3025),
                    label = if (language == AppLanguage.PT_BR) "Região Bloqueada" else "Locked Region",
                    square = true,
                )
            }
        }

        // Discovered zone badges row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                ZoneId.CRYPT to strings.zoneCrypt,
                ZoneId.GLADE to strings.zoneGlade,
                ZoneId.RUINS to strings.zoneRuins,
                ZoneId.BOSS_SANCTUM to strings.zoneBossSanctum,
                ZoneId.SUNKEN_BELFRY to strings.zoneSunkenBelfry,
                ZoneId.BELFRY_ARENA to strings.zoneBelfryArena,
            ).forEach { (id, label) ->
                val found = id.name in saveData.discoveredZoneIds
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (found) CryptSlate else AbyssBlack.copy(alpha = 0.55f))
                        .border(0.9.dp, if (found) BronzeBorder else AshGrey.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (found) label else "???",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = if (found) CrackedBone else AshGrey.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun MapLegendItem(color: Color, label: String, square: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (square) 13.dp else 10.dp)
                .clip(if (square) RoundedCornerShape(2.dp) else CircleShape)
                .background(color)
                .border(0.8.dp, MoonIvory.copy(alpha = 0.5f), if (square) RoundedCornerShape(2.dp) else CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = CrackedBone,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BestiaryTabContent(
    saveData: SaveData,
    language: AppLanguage,
) {
    val codex = CodexStrings.forLanguage(language)
    Text(
        text = codex.bestiaryTitle,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
        color = EmberGold,
    )

    BestiaryCatalog.entries.forEach { entry ->
        val kills = saveData.enemyKillCounts[entry.id] ?: 0
        val revealed = kills > 0 || (entry.isBoss && entry.id in saveData.defeatedBossIds)
        BestiaryCard(entry = entry, kills = kills, revealed = revealed, language = language)
    }
}

@Composable
private fun BestiaryCard(
    entry: BestiaryEntry,
    kills: Int,
    revealed: Boolean,
    language: AppLanguage,
) {
    val codex = CodexStrings.forLanguage(language)
    val accent = when {
        entry.id == BellkeeperBoss.BOSS_ID -> BelfryViolet
        entry.id == BossGuardian.BOSS_ID -> EchoCyan
        entry.id == EnemyKind.BELL_ACOLYTE.name -> BelfryViolet
        entry.id == EnemyKind.WISP_REAVER.name -> EchoCyan
        entry.id == EnemyKind.HOLLOW_CRAWLER.name -> CrimsonVital
        else -> BronzeBorderBright
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (revealed) GlassPanel else AbyssBlack.copy(alpha = 0.62f),
        border = BorderStroke(
            if (entry.isBoss && revealed) 1.3.dp else 1.dp,
            if (revealed) accent.copy(alpha = 0.72f) else AshGrey.copy(alpha = 0.25f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bestiary_entry_${entry.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (revealed) accent.copy(alpha = 0.22f) else CryptSlate,
                                AbyssBlack,
                            )
                        )
                    )
                    .border(1.dp, if (revealed) accent.copy(alpha = 0.55f) else AshGrey.copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val portraitRes = when (entry.id) {
                    EnemyKind.HOLLOW_CRAWLER.name -> R.drawable.spr_enemy_spider_idle
                    EnemyKind.ASH_SENTINEL.name -> R.drawable.spr_enemy_soldier_idle
                    EnemyKind.WISP_REAVER.name -> R.drawable.spr_enemy_wisp_idle
                    BossGuardian.BOSS_ID -> R.drawable.spr_boss_guardian_idle
                    else -> null
                }
                if (portraitRes != null) {
                    Image(
                        painter = painterResource(portraitRes),
                        contentDescription = if (revealed) entry.name(language) else codex.bestiaryUnseen,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (!revealed) ColorFilter.tint(Color(0xFF0A0F18), BlendMode.SrcAtop) else null,
                        modifier = Modifier
                            .size(50.dp)
                            .alpha(if (revealed) 1f else 0.50f),
                    )
                } else {
                    Canvas(modifier = Modifier.size(46.dp)) {
                        drawBestiaryPortrait(entry.id, revealed, accent)
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (revealed) entry.name(language) else codex.bestiaryUnseen,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = if (revealed) MoonIvory else AshGrey,
                    )
                    Text(
                        text = if (revealed) entry.threat(language) else "???",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = if (revealed) accent else AshGrey.copy(alpha = 0.6f),
                    )
                }
                Text(
                    text = if (revealed) entry.lore(language) else codex.bestiaryUnseenHint,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = if (revealed) CrackedBone else AshGrey.copy(alpha = 0.72f),
                )
                if (revealed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${codex.bestiaryWeakness}: ${entry.weakness(language)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = EchoCyan.copy(alpha = 0.9f),
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${codex.bestiaryKills(kills)} · ${entry.maxHp} HP",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = EmberGold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sheet 2 matched Bestiary silhouettes:
 * - Aranha das Ruínas (obsidian 8-legged spider with crimson abdomen orbs)
 * - Soldado Esquecido (horned ivory mask knight with broadsword & round buckler)
 * - Espírito Corrompido (floating wraith with blazing cyan flame crown)
 * - The Rootbound Guardian (branching antlered treant-golem with diamond cyan chest core)
 */
private fun DrawScope.drawBestiaryPortrait(id: String, revealed: Boolean, accent: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val silhouette = if (revealed) Color(0xFF1A222E) else Color(0xFF0E131B)
    val rim = if (revealed) accent else AshGrey.copy(alpha = 0.25f)

    when (id) {
        EnemyKind.HOLLOW_CRAWLER.name -> {
            // Obsidian jointed spider legs
            val legCol = if (revealed) Color(0xFF28323F) else silhouette
            for (side in listOf(-1f, 1f)) {
                for (row in 0..3) {
                    val spread = 0.24f + row * 0.14f
                    drawLine(
                        legCol,
                        Offset(cx + side * w * 0.10f, h * (0.42f + row * 0.06f)),
                        Offset(cx + side * w * (0.34f + row * 0.04f), h * (0.30f + spread * 0.55f)),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        legCol,
                        Offset(cx + side * w * (0.34f + row * 0.04f), h * (0.30f + spread * 0.55f)),
                        Offset(cx + side * w * (0.42f + row * 0.02f), h * (0.64f + row * 0.06f)),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            // Bulbous abdomen
            drawOval(silhouette, Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.42f))
            drawOval(rim.copy(alpha = 0.7f), Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.42f), style = Stroke(width = 1.2f))
            if (revealed) {
                // Glowing crimson orb cluster on back (Sheet 2 "Aranha das Ruínas")
                drawCircle(CrimsonVital, radius = 3.2f, center = Offset(cx, h * 0.44f))
                drawCircle(CrimsonVital, radius = 2.3f, center = Offset(cx - 6f, h * 0.54f))
                drawCircle(CrimsonVital, radius = 2.3f, center = Offset(cx + 6f, h * 0.54f))
                drawCircle(Color(0xFFFFB4B4), radius = 1.2f, center = Offset(cx, h * 0.44f))
            }
        }
        EnemyKind.ASH_SENTINEL.name -> {
            // Tattered cloak & broad shoulders
            val body = Path().apply {
                moveTo(cx, h * 0.28f)
                lineTo(w * 0.74f, h * 0.86f)
                lineTo(w * 0.26f, h * 0.86f)
                close()
            }
            drawPath(body, color = silhouette)
            drawPath(body, color = rim, style = Stroke(width = 1.3f))
            // Horned ivory mask (Sheet 2 "Soldado Esquecido")
            val mask = Path().apply {
                moveTo(cx - 7f, h * 0.26f)
                lineTo(cx - 9f, h * 0.08f)
                lineTo(cx - 3f, h * 0.20f)
                lineTo(cx + 3f, h * 0.20f)
                lineTo(cx + 9f, h * 0.08f)
                lineTo(cx + 7f, h * 0.26f)
                lineTo(cx, h * 0.38f)
                close()
            }
            drawPath(mask, color = if (revealed) CrackedBone else silhouette)
            // Broadsword & round iron buckler
            drawLine(if (revealed) MoonIvory else rim, Offset(w * 0.78f, h * 0.16f), Offset(w * 0.72f, h * 0.84f), 2.1f, StrokeCap.Round)
            drawCircle(silhouette, radius = 7f, center = Offset(w * 0.26f, h * 0.58f))
            drawCircle(rim, radius = 7f, center = Offset(w * 0.26f, h * 0.58f), style = Stroke(width = 1.4f))
            if (revealed) {
                drawCircle(AbyssBlack, radius = 1.8f, center = Offset(cx - 2.6f, h * 0.27f))
                drawCircle(AbyssBlack, radius = 1.8f, center = Offset(cx + 2.6f, h * 0.27f))
            }
        }
        EnemyKind.WISP_REAVER.name -> {
            // Blazing cyan soul-flame crown (Sheet 2 "Espírito Corrompido")
            if (revealed) {
                drawCircle(EchoCyan.copy(alpha = 0.28f), radius = w * 0.44f, center = Offset(cx, h * 0.38f))
            }
            val flame = Path().apply {
                moveTo(cx, h * 0.06f)
                lineTo(w * 0.74f, h * 0.38f)
                lineTo(w * 0.64f, h * 0.86f)
                lineTo(cx, h * 0.72f)
                lineTo(w * 0.34f, h * 0.86f)
                lineTo(w * 0.26f, h * 0.38f)
                close()
            }
            drawPath(flame, color = if (revealed) Color(0xFF123F66) else silhouette)
            drawPath(flame, color = rim, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
            // Inner bright flame cowl core
            drawCircle(if (revealed) EchoCyan else silhouette, radius = w * 0.16f, center = Offset(cx, h * 0.36f))
            if (revealed) {
                drawCircle(Color.White, radius = 2.1f, center = Offset(cx - 3.5f, h * 0.38f))
                drawCircle(Color.White, radius = 2.1f, center = Offset(cx + 3.5f, h * 0.38f))
            }
        }
        EnemyKind.BELL_ACOLYTE.name -> {
            val robe = Path().apply {
                moveTo(cx, h * 0.16f)
                lineTo(w * 0.72f, h * 0.82f)
                lineTo(w * 0.28f, h * 0.82f)
                close()
            }
            drawPath(robe, color = silhouette)
            drawPath(robe, color = rim, style = Stroke(width = 1.5f))
            if (revealed) {
                drawCircle(BelfryViolet, radius = 4.2f, center = Offset(cx, h * 0.54f))
                drawCircle(EmberGold, radius = 2f, center = Offset(cx, h * 0.54f))
            }
        }
        BossGuardian.BOSS_ID -> {
            // Branching dead-wood antler crown with cyan sparks (Sheet 2 "The Rootbound Guardian")
            val bark = if (revealed) Color(0xFF4A3D31) else silhouette
            drawLine(bark, Offset(cx - 6f, h * 0.34f), Offset(w * 0.12f, h * 0.10f), 3.0f, StrokeCap.Round)
            drawLine(bark, Offset(w * 0.24f, h * 0.22f), Offset(w * 0.22f, h * 0.08f), 2.0f, StrokeCap.Round)
            drawLine(bark, Offset(cx + 6f, h * 0.34f), Offset(w * 0.88f, h * 0.10f), 3.0f, StrokeCap.Round)
            drawLine(bark, Offset(w * 0.76f, h * 0.22f), Offset(w * 0.78f, h * 0.08f), 2.0f, StrokeCap.Round)
            val hull = Path().apply {
                moveTo(w * 0.16f, h * 0.88f)
                lineTo(w * 0.20f, h * 0.38f)
                lineTo(cx, h * 0.26f)
                lineTo(w * 0.80f, h * 0.38f)
                lineTo(w * 0.84f, h * 0.88f)
                close()
            }
            drawPath(hull, color = bark)
            drawPath(hull, color = rim, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
            if (revealed) {
                // Blazing diamond cyan chest core
                val core = Path().apply {
                    moveTo(cx, h * 0.42f)
                    lineTo(cx + 6.5f, h * 0.56f)
                    lineTo(cx, h * 0.70f)
                    lineTo(cx - 6.5f, h * 0.56f)
                    close()
                }
                drawCircle(EchoCyan.copy(alpha = 0.40f), radius = 10f, center = Offset(cx, h * 0.56f))
                drawPath(core, color = EchoCyan)
                drawPath(core, color = Color.White, style = Stroke(width = 0.9f))
            }
        }
        else -> {
            // Hollow Bellkeeper rose halo + bell
            drawCircle(rim.copy(alpha = 0.55f), radius = w * 0.38f, center = Offset(cx, h * 0.42f), style = Stroke(width = 1.2f))
            val bell = Path().apply {
                moveTo(w * 0.32f, h * 0.34f)
                lineTo(w * 0.68f, h * 0.34f)
                lineTo(w * 0.78f, h * 0.78f)
                lineTo(w * 0.22f, h * 0.78f)
                close()
            }
            drawPath(bell, color = silhouette)
            drawPath(bell, color = rim, style = Stroke(width = 1.8f))
            if (revealed) {
                drawCircle(EmberGold, radius = 3.2f, center = Offset(cx, h * 0.80f))
                drawCircle(BelfryViolet, radius = 2.6f, center = Offset(cx, h * 0.54f))
            }
        }
    }
}
