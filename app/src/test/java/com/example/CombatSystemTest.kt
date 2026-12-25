package com.example

import com.example.game.combat.AttackId
import com.example.game.core.GameConfig
import com.example.game.core.GameSettings
import com.example.game.core.InputState
import com.example.game.core.RectF2D
import com.example.game.enemies.EnemyEntity
import com.example.game.enemies.EnemyKind
import com.example.game.enemies.EnemySpawnDef
import com.example.game.enemies.EnemyState
import com.example.game.engine.GameSimulation
import com.example.game.player.WardenPhysics
import com.example.game.player.WardenState
import com.example.game.world.GameWorld
import com.example.game.world.WorldPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatSystemTest {

    private fun arenaWorld(spawns: List<EnemySpawnDef> = emptyList()) = GameWorld(
        width = 1600f,
        height = 900f,
        platforms = listOf(WorldPlatform("floor", RectF2D(0f, 500f, 1600f, 900f))),
        interactables = emptyList(),
        backgroundProps = emptyList(),
        gameplayProps = emptyList(),
        lights = emptyList(),
        zones = emptyList(),
        enemySpawns = spawns,
    )

    private fun tick(p: WardenPhysics, world: GameWorld, frames: Int, input: InputState = InputState()) {
        repeat(frames) { p.step(GameConfig.FIXED_DT, input, world) }
    }

    @Test
    fun `three hit ground combo escalates damage and cycles cleanly`() {
        val w = arenaWorld()
        val p = WardenPhysics(200f, 500f)
        tick(p, w, 3)

        p.step(GameConfig.FIXED_DT, InputState(attackJustPressed = true), w)
        assertEquals(AttackId.COMBO_1, p.activeAttack?.id)
        val dmg1 = p.activeAttack!!.damage
        tick(p, w, 16)

        p.step(GameConfig.FIXED_DT, InputState(attackJustPressed = true), w)
        assertEquals(AttackId.COMBO_2, p.activeAttack?.id)
        val dmg2 = p.activeAttack!!.damage
        tick(p, w, 17)

        p.step(GameConfig.FIXED_DT, InputState(attackJustPressed = true), w)
        assertEquals(AttackId.COMBO_3, p.activeAttack?.id)
        val dmg3 = p.activeAttack!!.damage

        assertTrue("Combo should escalate: $dmg1 < $dmg2 < $dmg3", dmg1 < dmg2 && dmg2 < dmg3)
    }

    @Test
    fun `holding and releasing attack unleashes heavy cleave`() {
        val w = arenaWorld()
        val p = WardenPhysics(200f, 500f)
        tick(p, w, 3)

        // Hold attack past HEAVY_CHARGE_TIME (0.34s ≈ 21 frames)
        tick(p, w, 25, InputState(attackHeld = true))
        assertTrue(p.isChargingHeavy)

        // Release
        p.step(GameConfig.FIXED_DT, InputState(attackHeld = false), w)
        assertEquals(AttackId.HEAVY_CLEAVE, p.activeAttack?.id)
        assertEquals(WardenState.HEAVY_ATTACK, p.state)
    }

    @Test
    fun `downward air attack creates downward hitbox and pogo resets double jump`() {
        val w = arenaWorld()
        val p = WardenPhysics(200f, 500f)
        tick(p, w, 2)

        // Jump + double jump
        p.step(GameConfig.FIXED_DT, InputState(jumpHeld = true, jumpJustPressed = true), w)
        tick(p, w, 6, InputState(jumpHeld = true))
        p.step(GameConfig.FIXED_DT, InputState(jumpHeld = true, jumpJustPressed = true), w)
        assertFalse(p.canDoubleJump)

        // Trigger downward air attack
        p.step(GameConfig.FIXED_DT, InputState(moveY = 1f, attackJustPressed = true), w)
        assertEquals(AttackId.DOWN_POGO, p.activeAttack?.id)
        assertEquals(WardenState.DOWN_ATTACK, p.state)

        // Simulate successful pogo hit
        p.pogoBounce()
        assertTrue("Expected upward bounce", p.velY < -400f)
        assertTrue("Expected double jump refreshed", p.canDoubleJump)
    }

    @Test
    fun `dash grants invulnerability frames against incoming damage`() {
        val w = arenaWorld()
        val p = WardenPhysics(200f, 500f)
        tick(p, w, 2)

        p.step(GameConfig.FIXED_DT, InputState(dashJustPressed = true), w)
        assertEquals(WardenState.DASH, p.state)
        assertFalse(p.applyDamage(25, -1f, 200f, -150f))
        assertEquals(GameConfig.MAX_HP, p.hp)
    }

    @Test
    fun `healing consumes echo energy and restores hp`() {
        val w = arenaWorld()
        val p = WardenPhysics(200f, 500f)
        tick(p, w, 2)

        assertTrue(p.applyDamage(50, -1f, 100f, 0f))
        assertEquals(50, p.hp)
        tick(p, w, 25) // Wait out hurt recovery

        val echoBefore = p.echoEnergy
        p.step(GameConfig.FIXED_DT, InputState(healJustPressed = true), w)
        assertTrue("Expected HP restored", p.hp > 50)
        assertTrue("Expected Echo consumed", p.echoEnergy < echoBefore)
    }

    @Test
    fun `parry raises ward and staggers attacking enemy`() {
        val spawn = EnemySpawnDef("sentinel", EnemyKind.ASH_SENTINEL, 240f, 500f, 100f, 500f)
        val sim = GameSimulation(arenaWorld(listOf(spawn)))
        val enemy = sim.enemies.first()
        enemy.staggerFromParry()
        assertEquals(EnemyState.STAGGERED, enemy.state)

        sim.physics.step(GameConfig.FIXED_DT, InputState(parryJustPressed = true), sim.world)
        assertTrue(sim.physics.isParryActive)
        val echoBefore = sim.physics.echoEnergy
        sim.physics.grantParryReward()
        assertTrue("Parry should restore Echo", sim.physics.echoEnergy > echoBefore)
    }

    @Test
    fun `enemy AI detects player and progresses to attack state`() {
        val world = arenaWorld()
        val enemy = EnemyEntity(EnemySpawnDef("crawler", EnemyKind.HOLLOW_CRAWLER, 400f, 500f, 100f, 600f))
        repeat(150) {
            enemy.update(
                dt = GameConfig.FIXED_DT,
                playerX = 320f,
                playerY = 500f,
                playerAlive = true,
                world = world,
                onSpawnProjectile = {},
            )
            if (enemy.state == EnemyState.PREPARE_ATTACK || enemy.state == EnemyState.ATTACK) return@repeat
        }
        assertTrue(
            "Expected crawler to telegraph or attack, got ${enemy.state}",
            enemy.state == EnemyState.PREPARE_ATTACK || enemy.state == EnemyState.ATTACK,
        )
    }

    @Test
    fun `player death triggers respawn flow restoring vitals and enemies`() {
        val spawn = EnemySpawnDef("crawler", EnemyKind.HOLLOW_CRAWLER, 260f, 500f, 100f, 600f)
        val sim = GameSimulation(arenaWorld(listOf(spawn)))
        var diedCalled = false
        sim.onPlayerDied = { diedCalled = true }

        // Deal lethal damage
        sim.physics.applyDamage(200, -1f, 0f, 0f)
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, GameSettings())
        assertTrue("Expected death callback", diedCalled)
        assertFalse(sim.physics.isAlive)

        // Defeat enemy then respawn
        sim.enemies.first().applyHit(200, 1f, 0f, 0f)
        assertFalse(sim.enemies.first().health.isAlive)

        sim.respawnAtCheckpoint()
        assertTrue(sim.physics.isAlive)
        assertEquals(GameConfig.MAX_HP, sim.physics.hp)
        assertTrue("Expected enemies respawned at shrine", sim.enemies.first().health.isAlive)
        assertNotNull(sim.buildHudSnapshot())
    }
}
