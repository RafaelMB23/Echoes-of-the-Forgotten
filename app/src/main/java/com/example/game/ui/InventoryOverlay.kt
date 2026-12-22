package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.AppLanguage
import com.example.game.core.GameStrings
import com.example.game.data.GameCatalog
import com.example.game.save.SaveData
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.AshGrey
import com.example.ui.theme.CrackedBone
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoCyanDeep
import com.example.ui.theme.EmberGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderMuted
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.WeatheredStone

@Composable
fun InventoryOverlay(
    saveData: SaveData,
    memoryShiftActive: Boolean,
    language: AppLanguage = AppLanguage.PT_BR,
    onEquipWeapon: (String) -> Unit,
    onToggleRelic: (String) -> Unit,
    onUseItem: (String) -> Unit,
    onTriggerRealityShift: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var tab by remember { mutableIntStateOf(0) }
    val strings = GameStrings.forLanguage(language)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.80f))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassPanel,
            border = BorderStroke(1.2.dp, GlassBorder),
            modifier = Modifier
                .widthIn(min = 420.dp, max = 660.dp)
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.84f),
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.invTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 18.sp),
                        color = MoonIvory,
                    )
                    Surface(
                        onClick = onClose,
                        shape = RoundedCornerShape(8.dp),
                        color = EchoCyanDeep,
                        border = BorderStroke(1.dp, EchoCyan),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("close_inventory_button"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(strings.settingsClose, style = MaterialTheme.typography.labelLarge, color = MoonIvory)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tabs
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(strings.invTabEquipment, strings.invTabMemories, strings.invTabInventory).forEachIndexed { idx, label ->
                        Surface(
                            onClick = { tab = idx },
                            shape = RoundedCornerShape(8.dp),
                            color = if (tab == idx) EchoCyanDeep else AbyssBlack.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (tab == idx) EchoCyan else GlassBorderMuted),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("inv_tab_$idx"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (tab == idx) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = if (tab == idx) MoonIvory else AshGrey,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = WeatheredStone,
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (tab) {
                        0 -> EquipmentTabContent(saveData, language, onEquipWeapon, onToggleRelic)
                        1 -> MemoriesTabContent(saveData, memoryShiftActive, language, onTriggerRealityShift)
                        2 -> InventoryTabContent(saveData, language, onUseItem)
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipmentTabContent(
    saveData: SaveData,
    language: AppLanguage,
    onEquipWeapon: (String) -> Unit,
    onToggleRelic: (String) -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    Text(strings.invWeapons, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp), color = EchoCyan)
    GameCatalog.weapons.forEach { weapon ->
        val unlocked = weapon.id in saveData.unlockedWeaponIds
        val equipped = saveData.equippedWeaponId == weapon.id
        Surface(
            onClick = { if (unlocked) onEquipWeapon(weapon.id) },
            shape = RoundedCornerShape(10.dp),
            color = if (equipped) EchoCyanDeep.copy(alpha = 0.6f) else AbyssBlack.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, if (equipped) EchoCyan else GlassBorderMuted),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (unlocked) GameCatalog.weaponName(weapon.id, language) else strings.invSecretWeapon,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (unlocked) MoonIvory else AshGrey,
                    )
                    Text(
                        text = if (unlocked) GameCatalog.weaponDesc(weapon.id, language) else strings.invSecretWeaponHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AshGrey,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when {
                        equipped -> strings.invEquipped
                        unlocked -> strings.invEquip
                        else -> strings.invLocked
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (equipped) EmberGold else if (unlocked) EchoCyan else AshGrey,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
        "${strings.invRelics} (${saveData.equippedRelicIds.size}/${GameCatalog.MAX_EQUIPPED_RELICS})",
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
        color = EmberGold,
    )
    GameCatalog.relics.forEach { relic ->
        val unlocked = relic.id in saveData.unlockedRelicIds
        val equipped = relic.id in saveData.equippedRelicIds
        Surface(
            onClick = { if (unlocked) onToggleRelic(relic.id) },
            shape = RoundedCornerShape(10.dp),
            color = if (equipped) Color(0xFF282012) else AbyssBlack.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, if (equipped) EmberGold else GlassBorderMuted),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (unlocked) GameCatalog.relicName(relic.id, language) else strings.invSecretRelic,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (unlocked) MoonIvory else AshGrey,
                    )
                    Text(
                        text = if (unlocked) GameCatalog.relicDesc(relic.id, language) else strings.invSecretRelicHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AshGrey,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = when {
                        equipped -> strings.invActive
                        unlocked -> strings.invEquip
                        else -> strings.invLocked
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (equipped) EmberGold else if (unlocked) EchoCyan else AshGrey,
                )
            }
        }
    }
}

@Composable
private fun MemoriesTabContent(
    saveData: SaveData,
    memoryShiftActive: Boolean,
    language: AppLanguage,
    onTriggerRealityShift: () -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    val hasMemory = saveData.collectedMemoryIds.isNotEmpty()
    Surface(
        onClick = { if (hasMemory && !memoryShiftActive) onTriggerRealityShift() },
        shape = RoundedCornerShape(10.dp),
        color = if (memoryShiftActive) EchoCyanDeep else AbyssBlack.copy(alpha = 0.6f),
        border = BorderStroke(1.2.dp, if (hasMemory) EchoCyan else GlassBorderMuted),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trigger_reality_shift_button"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (memoryShiftActive) strings.invShiftActive else strings.invShiftReady,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasMemory) EchoCyan else AshGrey,
                )
                Text(
                    text = if (hasMemory) strings.invShiftActiveDesc else strings.invShiftLockedDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrackedBone,
                )
            }
            Text(
                text = when {
                    memoryShiftActive -> strings.invActive
                    hasMemory -> strings.invActivate
                    else -> "0/${GameCatalog.memories.size}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (memoryShiftActive) EmberGold else EchoCyan,
            )
        }
    }

    GameCatalog.memories.forEach { mem ->
        val found = mem.id in saveData.collectedMemoryIds
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AbyssBlack.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, if (found) EchoCyan.copy(alpha = 0.65f) else GlassBorderMuted),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (found) GameCatalog.memoryTitle(mem.id, language) else strings.invMemoryUnknown,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (found) MoonIvory else AshGrey,
                    )
                    Text(
                        text = GameCatalog.memoryZone(mem.id, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (found) EchoCyan else AshGrey,
                    )
                }
                Text(
                    text = if (found) GameCatalog.memoryQuote(mem.id, language) else strings.invMemoryUnknownHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (found) CrackedBone else AshGrey,
                )
            }
        }
    }
}

@Composable
private fun InventoryTabContent(
    saveData: SaveData,
    language: AppLanguage,
    onUseItem: (String) -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    GameCatalog.items.forEach { item ->
        val qty = saveData.inventoryCounts[item.id] ?: 0
        Surface(
            onClick = { if (item.consumable && qty > 0) onUseItem(item.id) },
            shape = RoundedCornerShape(10.dp),
            color = AbyssBlack.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, if (qty > 0 && item.consumable) Color(0xFF6EE7B7) else GlassBorderMuted),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${GameCatalog.itemName(item.id, language)}  ×$qty",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (qty > 0) MoonIvory else AshGrey,
                    )
                    Text(
                        text = GameCatalog.itemDesc(item.id, language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AshGrey,
                    )
                }
                if (item.consumable && qty > 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.invUse,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF6EE7B7),
                    )
                }
            }
        }
    }
}
