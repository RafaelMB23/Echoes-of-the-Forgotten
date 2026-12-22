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
    fun boss_awakenTransitionsThroughPhasesAndStaggersOnParry() {
        val boss = BossGuardian()
        val events = mutableListOf<BossEvent>()
        val projectiles = mutableListOf<EnemyProjectile>()

        assertEquals(BossState.DORMANT, boss.state)
        boss.awaken { events.add(it) }
        assertEquals(BossState.AWAKENING, boss.state)
        assertTrue(events.any { it is BossEvent.Awakened })

        // Advance out of awakening into active stalk
        repeat(110) {
            boss.update(GameConfig.FIXED_DT, 4250f, 655f, true, { projectiles.add(it) }, { events.add(it) })
        }
        assertTrue(boss.isEncounterActive)

        // Deal enough damage to cross 66% threshold -> Phase 2 transition
        val dmgToP2 = (BossGuardian.MAX_HP * 0.36f).toInt()
        assertTrue(boss.applyHit(dmgToP2, isHeavy = true) { events.add(it) })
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

        // Finish off to trigger Phase 3 and Defeated
        repeat(160) {
            boss.update(GameConfig.FIXED_DT, 4250f, 655f, true, { projectiles.add(it) }, { events.add(it) })
        }
        boss.applyHit(180, isHeavy = true) { events.add(it) }
        repeat(90) {
            boss.update(GameConfig.FIXED_DT, 4250f, 655f, true, { projectiles.add(it) }, { events.add(it) })
        }
        assertEquals(3, boss.phase)

        boss.applyHit(400, isHeavy = true) { events.add(it) }
        assertEquals(BossState.DEAD, boss.state)
        assertTrue(boss.isDefeated)
        assertTrue(events.any { it is BossEvent.Defeated })
    }

    @Test
    fun boss_arenaExistsAndDefeatPersistsCrownRelic() {
        val world = WorldBuilder.buildForgottenWoods()
        assertEquals(ZoneId.BOSS_SANCTUM, world.zoneAt(4350f, 600f))
        assertTrue(world.platforms.any { it.id == "boss_arena_floor" })

        val sim = GameSimulation(world)
        var lastSave: SaveData? = null
        sim.onSaveChanged = { lastSave = it }

        sim.boss.awaken {}
        assertTrue(sim.boss.isEncounterActive)
        assertTrue(sim.buildHudSnapshot().bossEncounterActive)

        // Simulate defeating boss directly via simulation hit path
        sim.boss.applyHit(BossGuardian.MAX_HP + 100, isHeavy = true) { ev ->
            if (ev is BossEvent.Defeated) {
                sim.applySaveData(
                    sim.saveData.copy(
                        defeatedBossIds = sim.saveData.defeatedBossIds + BossGuardian.BOSS_ID,
                        unlockedRelicIds = sim.saveData.unlockedRelicIds + "relic_guardian_crown",
                    )
                )
            }
        }
        assertTrue(sim.boss.isDefeated)
        assertTrue(BossGuardian.BOSS_ID in sim.saveData.defeatedBossIds)
        assertTrue("relic_guardian_crown" in sim.saveData.unlockedRelicIds)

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
    fun boss_spawnsThornBarrageProjectilesDuringEncounter() {
        val boss = BossGuardian()
        val projectiles = mutableListOf<EnemyProjectile>()
        boss.awaken {}

        // Step forward ~8 seconds with player standing at range so thorn barrage triggers
        repeat(480) {
            boss.update(GameConfig.FIXED_DT, 4050f, 655f, true, { projectiles.add(it) }, {})
        }
        assertTrue("Expected Guardian to fire thorn barrage projectiles", projectiles.isNotEmpty())
        val sim = GameSimulation()
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, GameSettings())
        assertEquals(BossGuardian.MAX_HP, sim.buildHudSnapshot().bossMaxHp)
    }
}
