package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.boss.BellkeeperBoss
import com.example.game.boss.BossGuardian
import com.example.game.core.AppLanguage
import com.example.game.core.CodexStrings
import com.example.game.core.GameConfig
import com.example.game.core.GameStrings
import com.example.game.data.EquipmentModifiers
import com.example.game.data.GameCatalog
import com.example.game.data.SkillModifiers
import com.example.game.rendering.WardenRenderer
import com.example.game.rendering.rememberGameSpriteAtlas
import com.example.game.save.SaveData
import com.example.game.world.GameWorld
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
import kotlin.math.sin

enum class CodexTab {
    EQUIPMENT,
    SKILLS,
    MAP,
    BESTIARY,
    MEMORIES,
    INVENTORY,
}

@Composable
fun CodexOverlay(
    saveData: SaveData,
    world: GameWorld,
    selectedTab: CodexTab,
    availableSkillPoints: Int,
    memoryShiftActive: Boolean,
    playerX: Float,
    playerY: Float,
    language: AppLanguage = AppLanguage.PT_BR,
    onSelectTab: (CodexTab) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onToggleRelic: (String) -> Unit,
    onUseItem: (String) -> Unit,
    onUnlockSkill: (String) -> Unit,
    onTriggerRealityShift: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val strings = GameStrings.forLanguage(language)
    val codex = CodexStrings.forLanguage(language)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(selectedTab) {
        if (selectedTab == CodexTab.MAP) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    if (selectedTab == CodexTab.MAP) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        (keyEvent.key == Key.M || keyEvent.key == Key.Escape)
                    ) {
                        onClose()
                        true
                    } else {
                        false
                    }
                },
        ) {
            AncientMapTabContent(
                world = world,
                saveData = saveData,
                playerX = playerX,
                playerY = playerY,
                language = language,
                fullScreen = true,
                onOpenCodex = { onSelectTab(CodexTab.EQUIPMENT) },
                onClose = onClose,
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.86f))
            .clickable(enabled = true, onClick = {})
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        OrnamentalPanel(
            borderColor = BronzeBorderBright,
            accentGlow = EchoCyan,
            backgroundAlpha = 0.96f,
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFF17263A), AbyssBlack),
                                    )
                                )
                                .border(1.8.dp, BronzeBorderBright, CircleShape)
                                .padding(2.dp)
                                .border(0.8.dp, EchoCyan.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.hud_warden_portrait),
                                contentDescription = codex.codexTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        }
                        Column {
                            Text(
                                text = codex.codexTitle,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 18.sp,
                                    letterSpacing = 2.6.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ParchmentGold,
                            )
                            Text(
                                text = "${saveData.collectedMemoryIds.size}/${GameCatalog.memories.size} ${codex.tabMemories} · ${codex.skillsAvailable(availableSkillPoints)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.sp),
                                color = if (availableSkillPoints > 0) EmberGold else AshGrey,
                            )
                        }
                    }

                    OrnamentalButton(
                        text = strings.settingsClose,
                        onClick = onClose,
                        variant = OrnamentalButtonVariant.PRIMARY,
                        height = 48.dp,
                        testTag = "close_inventory_button",
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 6-Tab Navigation Strip (antique-bronze gothic bevels + serif labels)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        CodexTabDef(CodexTab.EQUIPMENT, codex.tabEquipment, EchoesIconKind.STATUS_WARDEN, 0, "inv_tab_0"),
                        CodexTabDef(CodexTab.SKILLS, codex.tabSkills, EchoesIconKind.SKILL_WARRIOR, availableSkillPoints, "codex_tab_skills"),
                        CodexTabDef(CodexTab.MAP, codex.tabMap, EchoesIconKind.MAP_COMPASS, 0, "codex_tab_map"),
                        CodexTabDef(CodexTab.BESTIARY, codex.tabBestiary, EchoesIconKind.BESTIARY_SKULL, 0, "codex_tab_bestiary"),
                        CodexTabDef(CodexTab.MEMORIES, codex.tabMemories, EchoesIconKind.MEMORY, 0, "inv_tab_1"),
                        CodexTabDef(CodexTab.INVENTORY, codex.tabInventory, EchoesIconKind.ITEM_VIAL, 0, "inv_tab_2"),
                    ).forEach { tabDef ->
                        val isSelected = selectedTab == tabDef.tab
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (isSelected) {
                                        Brush.verticalGradient(listOf(Color(0xE6184C6E), Color(0xE60B2638)))
                                    } else {
                                        Brush.verticalGradient(listOf(Color(0xCC121B28), Color(0xCC080D15)))
                                    }
                                )
                                .border(
                                    if (isSelected) 1.5.dp else 1.0.dp,
                                    if (isSelected) EchoCyan else if (tabDef.badge > 0) EmberGold else BronzeBorderBright.copy(alpha = 0.62f),
                                    RoundedCornerShape(7.dp),
                                )
                                .clickable { onSelectTab(tabDef.tab) }
                                .padding(horizontal = 12.dp)
                                .testTag(tabDef.tag),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                EchoesIcon(
                                    kind = tabDef.icon,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) EchoCyan else if (tabDef.badge > 0) EmberGold else CrackedBone,
                                )
                                Text(
                                    text = tabDef.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = 0.9.sp,
                                    ),
                                    color = if (isSelected) MoonIvory else CrackedBone,
                                    maxLines = 1,
                                )
                                if (tabDef.badge > 0) {
                                    Text(
                                        text = "+${tabDef.badge}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = EmberGold,
                                    )
                                }
                            }
                        }
                    }
                }

                RunicDivider(
                    color = BronzeBorderBright,
                    centerColor = EchoCyan,
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        CodexTab.EQUIPMENT -> EquipmentAndStatusTab(
                            saveData = saveData,
                            language = language,
                            onEquipWeapon = onEquipWeapon,
                            onToggleRelic = onToggleRelic,
                            onUseItem = onUseItem,
                        )
                        CodexTab.SKILLS -> SkillTreeTabContent(saveData, availableSkillPoints, language, onUnlockSkill)
                        CodexTab.MAP -> AncientMapTabContent(world, saveData, playerX, playerY, language)
                        CodexTab.BESTIARY -> BestiaryTabContent(saveData, language)
                        CodexTab.MEMORIES -> CodexMemoriesTab(saveData, memoryShiftActive, language, onTriggerRealityShift)
                        CodexTab.INVENTORY -> CodexInventoryTab(saveData, language, onUseItem)
                    }
                }
            }
        }
    }
}

private data class CodexTabDef(
    val tab: CodexTab,
    val label: String,
    val icon: EchoesIconKind,
    val badge: Int,
    val tag: String,
)

private enum class GridEntryKind { WEAPON, RELIC, ITEM }

private data class GridEntry(
    val id: String,
    val kind: GridEntryKind,
    @DrawableRes val iconRes: Int,
    val accent: Color,
    val unlocked: Boolean,
    val equipped: Boolean,
    val qty: Int = 0,
)

/**
 * Reference Sheet 1 INVENTÁRIO layout:
 * - Left: tall ornate horned Warden live preview + quick stats + bottom selected item detail panel
 * - Right: 5-column x 3-row (15 slots) square bronze-framed painted icon grid
 */
@Composable
private fun EquipmentAndStatusTab(
    saveData: SaveData,
    language: AppLanguage,
    onEquipWeapon: (String) -> Unit,
    onToggleRelic: (String) -> Unit,
    onUseItem: (String) -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    val codex = CodexStrings.forLanguage(language)
    val eqMods = EquipmentModifiers.compute(saveData.equippedWeaponId, saveData.equippedRelicIds)
    val skMods = SkillModifiers.compute(saveData.unlockedSkillIds)
    val spriteAtlas = rememberGameSpriteAtlas()

    val maxHp = GameConfig.MAX_HP + eqMods.maxHpBonus + skMods.maxHpBonus
    val damagePct = ((eqMods.damageMultiplier * skMods.meleeDamageMult) * 100f).toInt()
    val defensePct = (eqMods.damageReduction * 100f).toInt()
    val bossesDefeated = listOf(BossGuardian.BOSS_ID, BellkeeperBoss.BOSS_ID).count { it in saveData.defeatedBossIds }

    val gridEntries = remember(saveData) {
        buildList {
            GameCatalog.weapons.forEach { w ->
                val accent = when (w.id) {
                    "blade_mossbound" -> VitalMint
                    "blade_lunar" -> BelfryViolet
                    else -> EchoCyan
                }
                add(
                    GridEntry(
                        id = w.id,
                        kind = GridEntryKind.WEAPON,
                        iconRes = when (w.id) {
                            "blade_mossbound" -> R.drawable.ic_inv_slot_13
                            "blade_lunar" -> R.drawable.ic_inv_slot_02
                            else -> R.drawable.ic_inv_slot_00
                        },
                        accent = accent,
                        unlocked = w.id in saveData.unlockedWeaponIds,
                        equipped = saveData.equippedWeaponId == w.id,
                    )
                )
            }
            GameCatalog.relics.forEachIndexed { idx, r ->
                val accent = when (idx % 4) {
                    0 -> EmberGold
                    1 -> BelfryViolet
                    2 -> EchoCyan
                    else -> CrimsonVital
                }
                val relicIcon = when (r.id) {
                    "relic_echo_heart" -> R.drawable.ic_inv_slot_01
                    "relic_iron_ward" -> R.drawable.ic_inv_slot_06
                    "relic_wind_cloak" -> R.drawable.ic_inv_slot_08
                    "relic_memory_lens" -> R.drawable.ic_inv_slot_09
                    "relic_guardian_crown" -> R.drawable.ic_inv_slot_07
                    "relic_warden_bell" -> R.drawable.ic_inv_slot_12
                    else -> R.drawable.ic_inv_slot_10
                }
                add(
                    GridEntry(
                        id = r.id,
                        kind = GridEntryKind.RELIC,
                        iconRes = relicIcon,
                        accent = accent,
                        unlocked = r.id in saveData.unlockedRelicIds,
                        equipped = r.id in saveData.equippedRelicIds,
                    )
                )
            }
            GameCatalog.items.forEach { item ->
                val qty = saveData.inventoryCounts[item.id] ?: 0
                add(
                    GridEntry(
                        id = item.id,
                        kind = GridEntryKind.ITEM,
                        iconRes = if (item.id == "item_echo_vial") R.drawable.ic_inv_slot_05 else R.drawable.ic_inv_slot_04,
                        accent = if (item.id == "item_echo_vial") EchoCyan else EmberGold,
                        unlocked = qty > 0,
                        equipped = false,
                        qty = qty,
                    )
                )
            }
        }
    }

    var selectedId by remember { mutableStateOf(saveData.equippedWeaponId) }
    val selected = gridEntries.firstOrNull { it.id == selectedId } ?: gridEntries.first()

    val infinite = rememberInfiniteTransition(label = "warden_codex_preview")
    val previewTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 62831, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "preview_time",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // LEFT COLUMN: Horned Warden Showcase + Selected Item Detail Bar (Sheet 1)
        Column(
            modifier = Modifier.weight(0.45f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF142136), CryptSlate, AbyssBlack),
                        )
                    )
                    .border(1.4.dp, BronzeBorderBright, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    WardenRenderer.drawWardenPreview(
                        scope = this,
                        centerX = size.width * 0.5f,
                        feetY = size.height * 0.89f,
                        previewScale = 1.62f,
                        time = previewTime,
                        weaponId = saveData.equippedWeaponId,
                        facingRight = true,
                        showMoonlitRim = true,
                        sprites = spriteAtlas,
                    )
                }
                // Compact stat corner chips inside showcase
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${codex.statHp} $maxHp",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = VitalMint,
                    )
                    Text(
                        text = "${codex.statDamage} $damagePct%",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = EmberGold,
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${codex.statDefense} $defensePct%",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = EchoCyan,
                    )
                    Text(
                        text = "$bossesDefeated/2",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = ParchmentGold,
                    )
                }
            }

            // Bottom-left selected item detail card (matches Sheet 1's bottom-left weapon box)
            val titleText = when (selected.kind) {
                GridEntryKind.WEAPON -> if (selected.unlocked) GameCatalog.weaponName(selected.id, language) else strings.invSecretWeapon
                GridEntryKind.RELIC -> if (selected.unlocked) GameCatalog.relicName(selected.id, language) else strings.invSecretRelic
                GridEntryKind.ITEM -> GameCatalog.itemName(selected.id, language)
            }
            val descText = when (selected.kind) {
                GridEntryKind.WEAPON -> if (selected.unlocked) GameCatalog.weaponDesc(selected.id, language) else strings.invSecretWeaponHint
                GridEntryKind.RELIC -> if (selected.unlocked) GameCatalog.relicDesc(selected.id, language) else strings.invSecretRelicHint
                GridEntryKind.ITEM -> GameCatalog.itemDesc(selected.id, language)
            }
            val actionLabel = when (selected.kind) {
                GridEntryKind.WEAPON -> when {
                    selected.equipped -> strings.invEquipped
                    selected.unlocked -> strings.invEquip
                    else -> strings.invLocked
                }
                GridEntryKind.RELIC -> when {
                    selected.equipped -> strings.invActive
                    selected.unlocked -> strings.invEquip
                    else -> strings.invLocked
                }
                GridEntryKind.ITEM -> if (selected.qty > 0) "${strings.invUse} (×${selected.qty})" else "×0"
            }

            OrnamentalPanel(
                borderColor = if (selected.unlocked) selected.accent.copy(alpha = 0.85f) else BronzeBorder.copy(alpha = 0.5f),
                accentGlow = if (selected.unlocked) selected.accent else null,
                gemColor = if (selected.unlocked) selected.accent else BronzeBorder,
                cornerLength = 10.dp,
                showCornerGems = false,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(AbyssBlack.copy(alpha = 0.88f))
                                .border(1.2.dp, if (selected.unlocked) selected.accent.copy(alpha = 0.85f) else BronzeBorder.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(selected.iconRes),
                                contentDescription = titleText,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (selected.unlocked) 1f else 0.30f),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = if (selected.unlocked) ParchmentGold else AshGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = descText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
                                color = if (selected.unlocked) CrackedBone else AshGrey,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val canAct = when (selected.kind) {
                        GridEntryKind.WEAPON -> selected.unlocked && !selected.equipped
                        GridEntryKind.RELIC -> selected.unlocked
                        GridEntryKind.ITEM -> selected.qty > 0
                    }
                    OrnamentalButton(
                        text = actionLabel,
                        onClick = {
                            when (selected.kind) {
                                GridEntryKind.WEAPON -> onEquipWeapon(selected.id)
                                GridEntryKind.RELIC -> onToggleRelic(selected.id)
                                GridEntryKind.ITEM -> onUseItem(selected.id)
                            }
                        },
                        enabled = canAct,
                        variant = when {
                            selected.equipped -> OrnamentalButtonVariant.GOLD
                            canAct -> OrnamentalButtonVariant.PRIMARY
                            else -> OrnamentalButtonVariant.SECONDARY
                        },
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // RIGHT COLUMN: 5-Column x 3-Row Antique-Bronze Framed Icon Grid (Sheet 1 INVENTÁRIO)
        OrnamentalPanel(
            borderColor = BronzeBorderBright.copy(alpha = 0.82f),
            accentGlow = EchoCyan,
            cornerLength = 12.dp,
            showCornerGems = true,
            modifier = Modifier.weight(0.55f),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.invWeapons} · ${strings.invRelics}",
                        style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.4.sp, fontSize = 10.5.sp),
                        color = ParchmentGold,
                    )
                    Text(
                        text = "${saveData.equippedRelicIds.size}/${GameCatalog.MAX_EQUIPPED_RELICS}",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 10.5.sp),
                        color = EchoCyan,
                    )
                }

                // 5 columns x 3 rows (15 slots) matching Sheet 1 INVENTÁRIO grid
                val cols = 5
                val totalSlots = maxOf(15, ((gridEntries.size + cols - 1) / cols) * cols)
                val rows = totalSlots / cols
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        val entry = gridEntries.getOrNull(idx)
                        if (entry != null) {
                            val isSelected = entry.id == selected.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                if (entry.unlocked) entry.accent.copy(alpha = 0.24f) else Color(0xFF0E141E),
                                                Color(0xFF080D15),
                                            ),
                                        )
                                    )
                                    .border(
                                        width = if (isSelected) 2.2.dp else if (entry.equipped) 1.6.dp else 1.1.dp,
                                        color = when {
                                            isSelected -> MoonIvory
                                            entry.equipped -> EmberGold
                                            entry.unlocked -> entry.accent.copy(alpha = 0.72f)
                                            else -> BronzeBorder.copy(alpha = 0.34f)
                                        },
                                        shape = RoundedCornerShape(7.dp),
                                    )
                                    .clickable { selectedId = entry.id }
                                    .padding(5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(entry.iconRes),
                                    contentDescription = entry.id,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(if (entry.unlocked) 1f else 0.26f),
                                )
                                if (entry.equipped) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(EmberGold),
                                    )
                                } else if (entry.kind == GridEntryKind.ITEM && entry.qty > 0) {
                                    Text(
                                        text = "${entry.qty}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MoonIvory,
                                        modifier = Modifier.align(Alignment.BottomEnd),
                                    )
                                }
                            }
                        } else {
                            // Empty ornamental bronze inventory slot
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFF070B12))
                                    .border(0.9.dp, BronzeBorder.copy(alpha = 0.28f), RoundedCornerShape(7.dp)),
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * Reference Sheet 1 COLEÇÃO layout:
 * Centered luminous sapphire Memory Crystal showcase with Fragmentos: X / Y
 * plus Reality Shift activation and memory lore cards.
 */
@Composable
private fun CodexMemoriesTab(
    saveData: SaveData,
    memoryShiftActive: Boolean,
    language: AppLanguage,
    onTriggerRealityShift: () -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    val hasMemory = saveData.collectedMemoryIds.isNotEmpty()
    val foundCount = saveData.collectedMemoryIds.size
    val totalCount = GameCatalog.memories.size

    val infinite = rememberInfiniteTransition(label = "memory_crystal_showcase")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "crystal_pulse",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Featured floating sapphire crystal panel (Sheet 1 "COLEÇÃO")
        OrnamentalPanel(
            borderColor = if (hasMemory) EchoCyan else BronzeBorderBright,
            accentGlow = if (hasMemory) EchoCyan else null,
            gemColor = if (hasMemory) EchoCyan else EmberGold,
            cornerLength = 12.dp,
            modifier = Modifier.width(184.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val glowAlpha = 0.28f + 0.16f * sin(pulse * 1.4f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(EchoCyan.copy(alpha = glowAlpha), Color(0x221E6BFF), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = size.minDimension * 0.50f,
                            ),
                            radius = size.minDimension * 0.50f,
                            center = Offset(cx, cy),
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.spr_collection_crystal),
                        contentDescription = strings.invShiftReady,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(86.dp)
                            .alpha(if (hasMemory) 1f else 0.45f),
                    )
                }
                Text(
                    text = if (language == AppLanguage.PT_BR) "Fragmentos: $foundCount / $totalCount" else "Shards: $foundCount / $totalCount",
                    style = MaterialTheme.typography.titleSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                    color = if (hasMemory) ParchmentGold else AshGrey,
                )
            }
        }

        // Reality Shift activation card
        OrnamentalPanel(
            borderColor = if (memoryShiftActive) EmberGold else if (hasMemory) EchoCyan else BronzeBorder.copy(alpha = 0.5f),
            accentGlow = if (hasMemory) EchoCyan else null,
            gemColor = if (memoryShiftActive) EmberGold else EchoCyan,
            cornerLength = 12.dp,
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = hasMemory && !memoryShiftActive) { onTriggerRealityShift() }
                .testTag("trigger_reality_shift_button"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (memoryShiftActive) strings.invShiftActive else strings.invShiftReady,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (hasMemory) ParchmentGold else AshGrey,
                )
                Text(
                    text = if (hasMemory) strings.invShiftActiveDesc else strings.invShiftLockedDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrackedBone,
                )
                Text(
                    text = when {
                        memoryShiftActive -> strings.invActive
                        hasMemory -> strings.invActivate
                        else -> "0/$totalCount"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = if (memoryShiftActive) EmberGold else EchoCyan,
                )
            }
        }
    }

    GameCatalog.memories.forEach { mem ->
        val found = mem.id in saveData.collectedMemoryIds
        OrnamentalPanel(
            borderColor = if (found) BronzeBorderBright else BronzeBorder.copy(alpha = 0.35f),
            accentGlow = if (found) EchoCyan else null,
            gemColor = if (found) EchoCyan else BronzeBorder,
            cornerLength = 10.dp,
            showCornerGems = false,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                EchoesIcon(
                    kind = EchoesIconKind.MEMORY,
                    modifier = Modifier.size(26.dp),
                    tint = if (found) EchoCyan else AshGrey.copy(alpha = 0.35f),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (found) GameCatalog.memoryTitle(mem.id, language) else strings.invMemoryUnknown,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = if (found) ParchmentGold else AshGrey,
                        )
                        Text(
                            text = GameCatalog.memoryZone(mem.id, language),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 10.sp),
                            color = if (found) EchoCyan else AshGrey,
                        )
                    }
                    Text(
                        text = if (found) GameCatalog.memoryQuote(mem.id, language) else strings.invMemoryUnknownHint,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = if (found) CrackedBone else AshGrey,
                    )
                }
            }
        }
    }
}

@Composable
private fun CodexInventoryTab(
    saveData: SaveData,
    language: AppLanguage,
    onUseItem: (String) -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    GameCatalog.items.forEach { item ->
        val qty = saveData.inventoryCounts[item.id] ?: 0
        val iconRes = if (item.id == "item_echo_vial") R.drawable.ic_inv_slot_05 else R.drawable.ic_inv_slot_04
        OrnamentalPanel(
            borderColor = if (qty > 0 && item.consumable) BronzeBorderBright else BronzeBorder.copy(alpha = 0.45f),
            accentGlow = if (qty > 0 && item.consumable) VitalMint else null,
            gemColor = if (qty > 0) VitalMint else BronzeBorder,
            cornerLength = 10.dp,
            showCornerGems = false,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = item.consumable && qty > 0) { onUseItem(item.id) },
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(AbyssBlack.copy(alpha = 0.8f))
                        .border(1.dp, if (qty > 0) BronzeBorderBright else BronzeBorder.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(iconRes),
                        contentDescription = GameCatalog.itemName(item.id, language),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(34.dp)
                            .alpha(if (qty > 0) 1f else 0.35f),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${GameCatalog.itemName(item.id, language)}  ×$qty",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = if (qty > 0) ParchmentGold else AshGrey,
                    )
                    Text(
                        text = GameCatalog.itemDesc(item.id, language),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = CrackedBone,
                    )
                }
                if (item.consumable && qty > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.invUse,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = VitalMint,
                    )
                }
            }
        }
    }
}
