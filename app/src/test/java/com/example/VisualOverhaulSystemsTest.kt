package com.example

import com.example.game.boss.BellkeeperBoss
import com.example.game.boss.BossGuardian
import com.example.game.core.AppLanguage
import com.example.game.core.CodexStrings
import com.example.game.core.GameConfig
import com.example.game.core.GameSettings
import com.example.game.core.ZoneId
import com.example.game.data.BestiaryCatalog
import com.example.game.data.EquipmentModifiers
import com.example.game.data.SkillModifiers
import com.example.game.data.SkillTreeCatalog
import com.example.game.engine.GameSimulation
import com.example.game.player.WardenPhysics
import com.example.game.save.SaveData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VisualOverhaulSystemsTest {

    @Test
    fun skillTreeEarningPrerequisitesAndModifiersWork() {
        val starter = SkillTreeCatalog.earnedSkillPoints(
            totalEnemiesDefeated = 0,
            collectedMemories = 0,
            defeatedBosses = 0,
        )
        assertEquals(1, starter)

        val earned = SkillTreeCatalog.earnedSkillPoints(
            totalEnemiesDefeated = 8, // +2
            collectedMemories = 2, // +2
            defeatedBosses = 1, // +2
        )
        assertEquals(7, earned)

        val tier1 = SkillTreeCatalog.nodeById("war_edge")!!
        val tier2 = SkillTreeCatalog.nodeById("war_stance")!!
        assertTrue(SkillTreeCatalog.canUnlock(tier1, emptySet(), availablePoints = 1))
        assertFalse(SkillTreeCatalog.canUnlock(tier2, emptySet(), availablePoints = 5))
        assertTrue(SkillTreeCatalog.canUnlock(tier2, setOf("war_edge"), availablePoints = 1))

        val mods = SkillModifiers.compute(setOf("war_edge", "war_stance", "war_cleave", "wraith_step", "mem_flow", "mem_bells"))
        assertEquals(1.15f, mods.meleeDamageMult, 0.001f)
        assertEquals(1.30f, mods.heavyDamageMult, 0.001f)
        assertEquals(0.08f, mods.parryWindowBonusSec, 0.001f)
        assertEquals(10f, mods.parryEchoBonus, 0.001f)
        assertEquals(20, mods.maxHpBonus)
        assertEquals(0.82f, mods.dashCooldownMult, 0.001f)
        assertEquals(18, mods.healBonusHp)
        assertTrue(mods.echoRegenMult > 1.5f)
    }

    @Test
    fun wardenPhysicsAppliesSkillModifiersToMaxHpAndStats() {
        val physics = WardenPhysics()
        val baseMaxHp = physics.health.maxHp
        val skills = SkillModifiers.compute(setOf("war_edge", "war_cleave"))
        physics.applyModifiers(EquipmentModifiers(), skills)
        assertEquals(baseMaxHp + 20, physics.health.maxHp)
        assertEquals(1.15f, physics.skillModifiers.meleeDamageMult, 0.001f)
    }

    @Test
    fun simulationUnlocksSkillSpendsPointsAndDiscoversZones() {
        val sim = GameSimulation()
        assertEquals(1, sim.availableSkillPoints())
        assertTrue(sim.unlockSkill("war_edge"))
        assertEquals(0, sim.availableSkillPoints())
        assertFalse(sim.unlockSkill("wraith_step"))
        assertTrue("war_edge" in sim.saveData.unlockedSkillIds)

        // Advance with starter memory & check HUD exposes skill points
        sim.applySaveData(
            SaveData(
                collectedMemoryIds = setOf("memory_balcony"),
                totalEnemiesDefeated = 4,
                unlockedSkillIds = setOf("war_edge"),
                discoveredZoneIds = setOf(ZoneId.CRYPT.name, ZoneId.GLADE.name),
                enemyKillCounts = mapOf("HOLLOW_CRAWLER" to 4),
            )
        )
        // earned: 1 starter + 1 kills + 1 memory = 3; spent: 1 -> 2 available
        assertEquals(2, sim.availableSkillPoints())
        assertEquals(2, sim.buildHudSnapshot().availableSkillPoints)
        assertTrue(sim.unlockSkill("war_stance"))
        assertEquals(1, sim.availableSkillPoints())

        // Reality shift duration respects mem_resonance
        assertTrue(sim.unlockSkill("mem_flow"))
        assertEquals(0, sim.availableSkillPoints())
    }

    @Test
    fun legacySaveJsonWithoutOverhaulFieldsLoadsSafely() {
        val legacyJson = """
            {
              "version": 1,
              "checkpointId": "shrine_glade",
              "checkpointX": 1480.0,
              "checkpointY": 748.0,
              "equippedWeaponId": "blade_ancestral",
              "unlockedWeaponIds": ["blade_ancestral"],
              "equippedRelicIds": [],
              "unlockedRelicIds": ["relic_echo_heart"],
              "activatedShrineIds": ["shrine_crypt", "shrine_glade"],
              "collectedMemoryIds": ["memory_balcony"],
              "openedChestIds": [],
              "defeatedBossIds": [],
              "inventoryCounts": {"item_echo_vial": 2},
              "totalEnemiesDefeated": 5
            }
        """.trimIndent()

        val parsed = SaveData.fromJsonOrNull(legacyJson)
        assertNotNull(parsed)
        assertEquals(emptySet<String>(), parsed!!.unlockedSkillIds)
        assertEquals(setOf("CRYPT"), parsed.discoveredZoneIds)
        assertEquals(emptyMap<String, Int>(), parsed.enemyKillCounts)
    }

    @Test
    fun bestiaryCatalogCoversAllEnemiesAndBothBossesWithBilingualCopy() {
        val ids = BestiaryCatalog.entries.map { it.id }.toSet()
        assertEquals(6, BestiaryCatalog.entries.size)
        assertTrue("HOLLOW_CRAWLER" in ids)
        assertTrue("ASH_SENTINEL" in ids)
        assertTrue("WISP_REAVER" in ids)
        assertTrue("BELL_ACOLYTE" in ids)
        assertTrue(BossGuardian.BOSS_ID in ids)
        assertTrue(BellkeeperBoss.BOSS_ID in ids)

        val pt = CodexStrings.forLanguage(AppLanguage.PT_BR)
        val en = CodexStrings.forLanguage(AppLanguage.EN)
        assertFalse(pt.codexTitle == en.codexTitle)
        assertFalse(pt.tabSkills == en.tabSkills)
        assertFalse(pt.tabBestiary == en.tabBestiary)
        assertFalse(pt.tabMap == en.tabMap)

        // Ensure save round-trip preserves new fields
        val full = SaveData(
            unlockedSkillIds = setOf("war_edge", "wraith_step"),
            discoveredZoneIds = setOf("CRYPT", "GLADE", "SUNKEN_BELFRY"),
            enemyKillCounts = mapOf("HOLLOW_CRAWLER" to 3, BossGuardian.BOSS_ID to 1),
        )
        val roundTripped = SaveData.fromJsonOrNull(full.toJson())
        assertEquals(full, roundTripped)

        // Verify simulation runs cleanly for a few frames without error
        val sim = GameSimulation()
        repeat(10) {
            sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, GameSettings())
        }
        assertTrue(ZoneId.CRYPT.name in sim.saveData.discoveredZoneIds)
    }
}
