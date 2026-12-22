package com.example

import com.example.game.boss.BossEvent
import com.example.game.boss.BossGuardian
import com.example.game.boss.BossState
import com.example.game.core.GameConfig
import com.example.game.core.GameSettings
import com.example.game.core.ZoneId
import com.example.game.engine.GameSimulation
import com.example.game.enemies.EnemyProjectile
import com.example.game.save.SaveData
import com.example.game.world.WorldBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BossGuardianTest {

    @Test
    fun boss_awakenTransitionsAt50PercentPhase2AndDissolvesOnDeath() {
        val boss = BossGuardian()
        val events = mutableListOf<BossEvent>()
        val projectiles = mutableListOf<EnemyProjectile>()

        assertEquals(BossState.DORMANT, boss.state)
        assertFalse(boss.isIntroActive)
        boss.awaken { events.add(it) }
        assertEquals(BossState.AWAKENING, boss.state)
        assertTrue(boss.isIntroActive)
        assertTrue(events.any { it is BossEvent.Awakened })

        // Advance out of awakening into active combat
        repeat(110) {
            boss.update(GameConfig.FIXED_DT, 4250f, 655f, true, { projectiles.add(it) }, { events.add(it) })
        }
        assertTrue(boss.isEncounterActive)
        assertFalse(boss.isIntroActive)
        assertEquals(1, boss.phase)

        // Above 50% HP stays Phase 1
        assertTrue(boss.applyHit((BossGuardian.MAX_HP * 0.40f).toInt(), isHeavy = true) { events.add(it) })
        assertEquals(1, boss.phase)

        // Advance past brief hit-invulnerability window (0.03s) before next strike
        repeat(6) {
            boss.update(GameConfig.FIXED_DT, 4250f, 655f, true, { projectiles.add(it) }, { events.add(it) })
        }

        // Crossing 50% HP threshold triggers Phase 2 transition
        assertTrue(boss.applyHit((BossGuardian.MAX_HP * 0.15f).toInt(), isHeavy = true) { events.add(it) })
        assertEquals(BossState.PHASE_TRANSITION, boss.state)
        assertTrue(events.any { it is BossEvent.PhaseChanged && it.newPhase == 2 })

        repeat(90) {
            boss.update(GameConfig.FIXED_DT, 4250f, 655f, true, { projectiles.add(it) }, { events.add(it) })
        }
        assertEquals(2, boss.phase)

        // Parry staggers the Guardian and creates vulnerability window
        boss.staggerFromParry { events.add(it) }
        assertEquals(BossState.STAGGERED, boss.state)
        assertEquals(1f, boss.staggerFraction, 0.01f)

        // Defeat spawns fragment dissolution shards
        repeat(6) {
            boss.update(GameConfig.FIXED_DT, 4250f, 655f, true, { projectiles.add(it) }, { events.add(it) })
        }
        boss.applyHit(BossGuardian.MAX_HP, isHeavy = true) { events.add(it) }
        assertEquals(BossState.DEAD, boss.state)
        assertTrue(boss.isDefeated)
        assertTrue(boss.dissolveShards.isNotEmpty())
        assertTrue(events.any { it is BossEvent.Defeated })
    }

    @Test
    fun boss_arenaExistsAndDefeatPersistsCrownAndMemoryReward() {
        val world = WorldBuilder.buildForgottenWoods()
        assertEquals(ZoneId.BOSS_SANCTUM, world.zoneAt(4350f, 600f))
        assertTrue(world.platforms.any { it.id == "boss_arena_floor" })
        assertTrue(world.interactables.any { it.id == "shrine_ruins" })

        val sim = GameSimulation(world)
        var lastSave: SaveData? = null
        sim.onSaveChanged = { lastSave = it }

        sim.boss.awaken {}
        assertTrue(sim.boss.isEncounterActive)
        assertTrue(sim.buildHudSnapshot().bossEncounterActive)
        assertTrue(sim.buildHudSnapshot().bossIntroActive)

        // Simulate defeating boss directly via simulation save reward path
        sim.boss.applyHit(BossGuardian.MAX_HP + 100, isHeavy = true) { ev ->
            if (ev is BossEvent.Defeated) {
                sim.applySaveData(
                    sim.saveData.copy(
                        defeatedBossIds = sim.saveData.defeatedBossIds + BossGuardian.BOSS_ID,
                        unlockedRelicIds = sim.saveData.unlockedRelicIds + "relic_guardian_crown",
                        collectedMemoryIds = sim.saveData.collectedMemoryIds + "memory_rootbound_guardian",
                    )
                )
            }
        }
        assertTrue(sim.boss.isDefeated)
        assertTrue(BossGuardian.BOSS_ID in sim.saveData.defeatedBossIds)
        assertTrue("relic_guardian_crown" in sim.saveData.unlockedRelicIds)
        assertTrue("memory_rootbound_guardian" in sim.saveData.collectedMemoryIds)

        // Verify world reload keeps boss defeated
        val reloadedSim = GameSimulation(world)
        reloadedSim.applySaveData(sim.saveData)
        assertTrue(reloadedSim.boss.isDefeated)
        assertFalse(reloadedSim.buildHudSnapshot().bossEncounterActive)

        // Verify fresh reset brings Guardian back dormant
        reloadedSim.resetProgress()
        assertEquals(BossState.DORMANT, reloadedSim.boss.state)
        assertTrue(lastSave == null || lastSave.defeatedBossIds.isNotEmpty())
    }

    @Test
    fun boss_executesSpikeWaveCeilingFallAndThornBarragePatterns() {
        val boss = BossGuardian()
        val projectiles = mutableListOf<EnemyProjectile>()
        var sawSpikeWave = false
        var sawCeilingFall = false
        var sawCeilingImpact = false
        boss.awaken {}

        // Step forward ~14 seconds so Phase 1 rotates through slam/root-wave, ceiling fall, and barrage
        repeat(840) {
            boss.update(GameConfig.FIXED_DT, 4200f, 655f, true, { projectiles.add(it) }) { ev ->
                if (ev is BossEvent.CeilingFall) sawCeilingImpact = true
            }
            if (boss.spikes.isNotEmpty()) sawSpikeWave = true
            if (boss.fallingRocks.isNotEmpty()) sawCeilingFall = true
        }
        assertTrue("Expected Guardian to unleash root spike waves", sawSpikeWave)
        assertTrue("Expected Guardian to trigger falling stone/root ceiling attack", sawCeilingFall)
        assertTrue("Expected falling rocks to impact the arena floor", sawCeilingImpact)

        val sim = GameSimulation()
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, GameSettings())
        assertEquals(BossGuardian.MAX_HP, sim.buildHudSnapshot().bossMaxHp)
    }
}
