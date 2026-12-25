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
import com.example.ui.theme.ParchmentGold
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
            .background(
                Brush.verticalGradient(listOf(Color(0xE614233C), Color(0xE60A111F)))
            )
            .border(1.3.dp, BronzeBorderBright.copy(alpha = 0.88f), RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SkillBranch.entries.forEachIndexed { idx, branch ->
            val branchAccent = branchColor(branch)
            val isBranchSelected = selectedNode.branch == branch
            val iconKind = when (branch) {
                SkillBranch.WARRIOR -> EchoesIconKind.SKILL_WARRIOR
                SkillBranch.WRAITH -> EchoesIconKind.SKILL_WRAITH
                SkillBranch.MEMORY_KEEPER -> EchoesIconKind.SKILL_MEMORY
            }
            if (idx > 0) {
                Canvas(
                    modifier = Modifier
                        .width(6.dp)
                        .height(32.dp)
                        .align(Alignment.CenterVertically),
                ) {
                    drawDiamondGem(Offset(size.width * 0.5f, size.height * 0.5f), 2.0.dp.toPx(), BronzeBorderBright)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isBranchSelected) {
                            Brush.verticalGradient(listOf(branchAccent.copy(alpha = 0.28f), branchAccent.copy(alpha = 0.12f)))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .border(
                        if (isBranchSelected) 1.2.dp else 0.dp,
                        if (isBranchSelected) branchAccent.copy(alpha = 0.90f) else Color.Transparent,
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
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isBranchSelected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                        ),
                        color = if (isBranchSelected) ParchmentGold else CrackedBone,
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

        // Draw luminous constellation nebula haze, corner filigree & dp-scaled energy links
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle colored branch nebula washes
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EmberGold.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.19f, size.height * 0.5f),
                    radius = size.height * 0.55f,
                ),
                radius = size.height * 0.55f,
                center = Offset(size.width * 0.19f, size.height * 0.5f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.5f),
                    radius = size.height * 0.58f,
                ),
                radius = size.height * 0.58f,
                center = Offset(size.width * 0.50f, size.height * 0.5f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BelfryViolet.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.81f, size.height * 0.5f),
                    radius = size.height * 0.55f,
                ),
                radius = size.height * 0.55f,
                center = Offset(size.width * 0.81f, size.height * 0.5f),
            )

            // Subtle constellation background star dots
            for (i in 0..28) {
                val sx = ((i * 97) % 100) / 100f * size.width
                val sy = ((i * 53) % 100) / 100f * size.height
                drawCircle(MoonIvory.copy(alpha = 0.18f), radius = (if (i % 4 == 0) 1.6f else 0.9f).dp.toPx(), center = Offset(sx, sy))
            }

            // Corner cyan diamond studs
            val off = 9.dp.toPx()
            drawDiamondGem(Offset(off, off), 2.4.dp.toPx(), EchoCyan)
            drawDiamondGem(Offset(size.width - off, off), 2.4.dp.toPx(), EchoCyan)
            drawDiamondGem(Offset(off, size.height - off), 2.4.dp.toPx(), EchoCyan)
            drawDiamondGem(Offset(size.width - off, size.height - off), 2.4.dp.toPx(), EchoCyan)

            // Cross-branch spine links between cluster centers
            val ySpine = size.height * 0.50f
            drawLine(
                color = EchoCyan.copy(alpha = 0.28f),
                start = Offset(size.width * 0.19f, ySpine),
                end = Offset(size.width * 0.81f, ySpine),
                strokeWidth = 1.4.dp.toPx(),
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
                    drawLine(accent.copy(alpha = 0.34f), p1, p2, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                }
                drawLine(
                    color = when {
                        unlocked -> accent
                        prereqMet -> accent.copy(alpha = 0.78f)
                        else -> AshGrey.copy(alpha = 0.28f)
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = (if (unlocked) 2.2f else 1.2f).dp.toPx(),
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

    OrnamentalPanel(
        borderColor = selAccent.copy(alpha = 0.82f),
        accentGlow = selAccent,
        gemColor = selAccent,
        cornerLength = 10.dp,
        showCornerGems = false,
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
                        color = ParchmentGold,
                    )
                    Text(
                        text = "T${selectedNode.tier}",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 10.sp),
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
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = VitalMint,
                )
            } else {
                OrnamentalButton(
                    text = if (selPrereqMet) "${codex.skillUnlock} (${selectedNode.cost})" else codex.skillLockedReq,
                    onClick = { onUnlockSkill(selectedNode.id) },
                    enabled = selCanUnlock,
                    variant = if (selCanUnlock) OrnamentalButtonVariant.PRIMARY else OrnamentalButtonVariant.SECONDARY,
                    height = 48.dp,
                    testTag = "unlock_skill_${selectedNode.id}",
                )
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
            style = MaterialTheme.typography.titleSmall.copy(
                letterSpacing = 1.6.sp,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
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
 * Reference Parchment Map screen:
 * Delegates to [ParchmentWorldMapOverlay] using the exact reference artwork
 * (`img_map_parchment.jpg`) with live fog-of-war, pulsing markers, and room inspection.
 */
@Composable
fun AncientMapTabContent(
    world: GameWorld,
    saveData: SaveData,
    playerX: Float,
    playerY: Float,
    language: AppLanguage,
    fullScreen: Boolean = false,
    onOpenCodex: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    ParchmentWorldMapOverlay(
        world = world,
        saveData = saveData,
        playerX = playerX,
        playerY = playerY,
        language = language,
        fullScreen = fullScreen,
        onOpenCodex = onOpenCodex,
        onClose = onClose,
    )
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

    OrnamentalPanel(
        borderColor = if (revealed) accent.copy(alpha = 0.82f) else BronzeBorder.copy(alpha = 0.32f),
        accentGlow = if (revealed) accent else null,
        gemColor = accent,
        cornerLength = 10.dp,
        showCornerGems = entry.isBoss && revealed,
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
                        color = if (revealed) ParchmentGold else AshGrey,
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
