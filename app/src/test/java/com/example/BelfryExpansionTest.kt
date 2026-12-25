package com.example

import com.example.game.boss.BellkeeperBoss
import com.example.game.boss.BellkeeperState
import com.example.game.boss.BossGuardian
import com.example.game.core.AppLanguage
import com.example.game.core.GameConfig
import com.example.game.core.GameStrings
import com.example.game.core.ZoneId
import com.example.game.data.GameCatalog
import com.example.game.engine.GameSimulation
import com.example.game.enemies.EnemyProjectile
import com.example.game.save.SaveData
import com.example.game.world.WorldBuilder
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
class BelfryExpansionTest {

    @Test
    fun worldContainsSunkenBelfryAndBellArenaZones() {
        val world = WorldBuilder.buildForgottenWoods()
        val zoneIds = world.zones.map { it.zoneId }.toSet()
        assertTrue(ZoneId.SUNKEN_BELFRY in zoneIds)
        assertTrue(ZoneId.BELFRY_ARENA in zoneIds)
        assertEquals(ZoneId.SUNKEN_BELFRY, world.zoneAt(5500f, 520f))
        assertEquals(ZoneId.BELFRY_ARENA, world.zoneAt(6700f, 520f))
    }

    @Test
    fun guardianExposesLeapTargetAndPhaseTwoBelowFiftyPercent() {
        val guardian = BossGuardian()
        val projectiles = mutableListOf<EnemyProjectile>()
        guardian.awaken {}
        assertEquals(1, guardian.phase)
        assertTrue(guardian.leapTargetX >= guardian.arenaMinX && guardian.leapTargetX <= guardian.arenaMaxX)

        repeat(110) {
            guardian.update(GameConfig.FIXED_DT, 4200f, 655f, true, { projectiles.add(it) }, {})
        }

        // Above 50% remains Phase 1
        guardian.applyHit((BossGuardian.MAX_HP * 0.40f).toInt(), isHeavy = true) {}
        repeat(10) {
            guardian.update(GameConfig.FIXED_DT, 4200f, 655f, true, { projectiles.add(it) }, {})
        }
        assertEquals(1, guardian.phase)

        // Below 50% transitions into enraged Phase 2
        guardian.applyHit((BossGuardian.MAX_HP * 0.16f).toInt(), isHeavy = true) {}
        repeat(90) {
            guardian.update(GameConfig.FIXED_DT, 4200f, 655f, true, { projectiles.add(it) }, {})
        }
        assertEquals(2, guardian.phase)
    }

    @Test
    fun bellkeeperWakesTransitionsToPhaseTwoAndDies() {
        val bell = BellkeeperBoss()
        val projectiles = mutableListOf<EnemyProjectile>()
        assertEquals(BellkeeperState.DORMANT, bell.state)
        bell.awaken {}
        assertTrue(bell.isEncounterActive)
        assertEquals(1, bell.phase)

        repeat(110) {
            bell.update(GameConfig.FIXED_DT, 6400f, 655f, true, { projectiles.add(it) }, {})
        }
        assertFalse(bell.state == BellkeeperState.DORMANT)

        bell.applyHit((BellkeeperBoss.MAX_HP * 0.56f).toInt(), isHeavy = true) {}
        repeat(90) {
            bell.update(GameConfig.FIXED_DT, 6400f, 655f, true, { projectiles.add(it) }, {})
        }
        assertEquals(2, bell.phase)

        bell.applyHit(BellkeeperBoss.MAX_HP, isHeavy = true) {}
        repeat(10) {
            bell.update(GameConfig.FIXED_DT, 6400f, 655f, true, { projectiles.add(it) }, {})
        }
        assertTrue(bell.isDefeated)
        assertEquals(BellkeeperState.DEAD, bell.state)
    }

    @Test
    fun localizationSwitchesCleanlyBetweenPtBrAndEn() {
        val pt = GameStrings.forLanguage(AppLanguage.PT_BR)
        val en = GameStrings.forLanguage(AppLanguage.EN)
        assertTrue(pt.zoneSunkenBelfry.isNotBlank())
        assertTrue(en.zoneSunkenBelfry.isNotBlank())
        assertFalse(pt.zoneSunkenBelfry == en.zoneSunkenBelfry)
        assertFalse(pt.bossBellkeeperName == en.bossBellkeeperName)
        assertEquals("Warden's Bell", GameCatalog.relicName("relic_warden_bell", AppLanguage.EN))
        assertEquals("Sino do Vigia", GameCatalog.relicName("relic_warden_bell", AppLanguage.PT_BR))
    }

    @Test
    fun wardenBellRelicAndBelfrySaveRoundTrip() {
        val sim = GameSimulation()
        val data = SaveData(
            unlockedRelicIds = setOf("relic_echo_heart", "relic_warden_bell", "relic_belfry_heart"),
            equippedRelicIds = listOf("relic_warden_bell"),
            unlockedWeaponIds = setOf("blade_ancestral", "blade_lunar"),
            equippedWeaponId = "blade_lunar",
            defeatedBossIds = setOf(BossGuardian.BOSS_ID, BellkeeperBoss.BOSS_ID),
            collectedMemoryIds = setOf("memory_balcony", "memory_undercrypt", "memory_belfry_bell"),
        )
        val parsed = SaveData.fromJsonOrNull(data.toJson())
        assertNotNull(parsed)
        assertEquals(data, parsed)

        sim.applySaveData(data)
        assertTrue(sim.boss.isDefeated)
        assertTrue(sim.bellkeeper.isDefeated)
        assertEquals(1.45f, sim.physics.modifiers.damageMultiplier, 0.001f)
        assertEquals(0.70f, sim.physics.modifiers.parryCooldownMult, 0.001f)
        assertEquals(15f, sim.physics.modifiers.parryEchoBonus, 0.001f)
    }
}
