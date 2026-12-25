package com.example

import com.example.game.core.GameConfig
import com.example.game.core.InputState
import com.example.game.core.RectF2D
import com.example.game.core.ZoneId
import com.example.game.player.WardenPhysics
import com.example.game.player.WardenState
import com.example.game.world.CameraController
import com.example.game.world.GameWorld
import com.example.game.world.WorldBuilder
import com.example.game.world.WorldPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WardenPhysicsTest {

    private fun flatWorld(): GameWorld = GameWorld(
        width = 1600f,
        height = 900f,
        platforms = listOf(
            WorldPlatform("floor", RectF2D(0f, 500f, 1600f, 900f)),
        ),
        interactables = emptyList(),
        backgroundProps = emptyList(),
        gameplayProps = emptyList(),
        lights = emptyList(),
        zones = emptyList(),
    )

    private fun stepFrames(physics: WardenPhysics, world: GameWorld, frames: Int, input: InputState) {
        repeat(frames) {
            physics.step(GameConfig.FIXED_DT, input, world)
        }
    }

    @Test
    fun `player lands on floor and settles into IDLE`() {
        val world = flatWorld()
        val p = WardenPhysics(spawnX = 200f, spawnY = 460f)
        stepFrames(p, world, 45, InputState())
        assertTrue("Expected player on ground", p.onGround)
        assertEquals(500f, p.y, 0.1f)
        assertEquals(WardenState.IDLE, p.state)
    }

    @Test
    fun `horizontal movement accelerates to run speed and decelerates cleanly`() {
        val world = flatWorld()
        val p = WardenPhysics(spawnX = 200f, spawnY = 500f)
        stepFrames(p, world, 5, InputState())

        stepFrames(p, world, 25, InputState(moveX = 1f))
        assertTrue("Expected running state", p.state == WardenState.RUN)
        assertTrue("Expected positive velocity near run speed", p.velX > 280f)

        stepFrames(p, world, 25, InputState(moveX = 0f))
        assertEquals(0f, p.velX, 1.5f)
        assertEquals(WardenState.IDLE, p.state)
    }

    @Test
    fun `jump and double jump work and double jump resets on landing`() {
        val world = flatWorld()
        val p = WardenPhysics(spawnX = 200f, spawnY = 500f)
        stepFrames(p, world, 3, InputState())

        // First jump
        p.step(GameConfig.FIXED_DT, InputState(jumpHeld = true, jumpJustPressed = true), world)
        assertFalse(p.onGround)
        assertTrue(p.velY < -500f)
        assertTrue(p.canDoubleJump)

        // Advance slightly into air then trigger double jump
        stepFrames(p, world, 8, InputState(jumpHeld = true))
        p.step(GameConfig.FIXED_DT, InputState(jumpHeld = true, jumpJustPressed = true), world)
        assertFalse(p.canDoubleJump)
        assertEquals(WardenState.DOUBLE_JUMP, p.state)

        // Land back down
        stepFrames(p, world, 95, InputState())
        assertTrue(p.onGround)
        assertTrue(p.canDoubleJump)
    }

    @Test
    fun `coyote time allows jump shortly after walking off a ledge`() {
        val world = GameWorld(
            width = 1600f,
            height = 900f,
            platforms = listOf(WorldPlatform("ledge", RectF2D(0f, 500f, 300f, 900f))),
            interactables = emptyList(),
            backgroundProps = emptyList(),
            gameplayProps = emptyList(),
            lights = emptyList(),
            zones = emptyList(),
        )
        val p = WardenPhysics(spawnX = 290f, spawnY = 500f)
        stepFrames(p, world, 2, InputState())

        // Walk right off the ledge for 4 frames (~0.066s < 0.12s coyote window)
        stepFrames(p, world, 10, InputState(moveX = 1f))
        assertFalse(p.onGround)
        assertTrue("Expected active coyote timer", p.coyoteTimer > 0f)

        p.step(GameConfig.FIXED_DT, InputState(moveX = 1f, jumpHeld = true, jumpJustPressed = true), world)
        assertTrue("Expected upward velocity from coyote jump", p.velY < -500f)
        assertTrue("Coyote jump should preserve double jump", p.canDoubleJump)
    }

    @Test
    fun `dash locks vertical velocity and enforces cooldown`() {
        val world = flatWorld()
        val p = WardenPhysics(spawnX = 200f, spawnY = 500f)
        stepFrames(p, world, 3, InputState())

        p.step(GameConfig.FIXED_DT, InputState(moveX = 1f, dashJustPressed = true), world)
        assertEquals(WardenState.DASH, p.state)
        assertEquals(GameConfig.DASH_SPEED, p.velX, 0.1f)
        assertTrue(p.dashCooldownTimer > 0.4f)

        // Immediately pressing dash again should not restart dash
        val remainingBefore = p.dashTimer
        stepFrames(p, world, 3, InputState(dashJustPressed = true))
        assertTrue(p.dashTimer < remainingBefore)
    }

    @Test
    fun `grounded crouch dash triggers DODGE quick step`() {
        val world = flatWorld()
        val p = WardenPhysics(spawnX = 200f, spawnY = 500f)
        stepFrames(p, world, 3, InputState())

        p.step(GameConfig.FIXED_DT, InputState(moveY = 1f, dashJustPressed = true), world)
        assertEquals(WardenState.DODGE, p.state)
        assertTrue(p.velX < 0f)
    }

    @Test
    fun `camera clamps cleanly within world bounds`() {
        val cam = CameraController(worldWidth = 2000f, worldHeight = 1000f)
        cam.snapTo(targetX = 50f, targetY = 50f, viewWidth = 1000f, viewHeight = 600f)
        assertEquals(500f, cam.x, 0.1f)
        assertEquals(300f, cam.y, 0.1f)

        cam.snapTo(targetX = 1990f, targetY = 990f, viewWidth = 1000f, viewHeight = 600f)
        assertEquals(1500f, cam.x, 0.1f)
        assertEquals(700f, cam.y, 0.1f)
    }

    @Test
    fun `forgotten woods world spans interconnected zones`() {
        val world = WorldBuilder.buildForgottenWoods()
        assertEquals(ZoneId.CRYPT, world.zoneAt(240f, 700f))
        assertEquals(ZoneId.GLADE, world.zoneAt(1400f, 650f))
        assertEquals(ZoneId.UNDERCRYPT, world.zoneAt(1790f, 940f))
        assertEquals(ZoneId.RUINS, world.zoneAt(3400f, 600f))
        assertTrue(world.platforms.size >= 18)
        assertTrue(world.interactables.size >= 4)
    }
}
