package com.example

import com.example.game.boss.BossEvent
import com.example.game.core.AppLanguage
import com.example.game.core.GameConfig
import com.example.game.core.GameSettings
import com.example.game.core.InputState
import com.example.game.core.InteractPrompt
import com.example.game.core.ZoneId
import com.example.game.data.TraversalAbility
import com.example.game.engine.GameSimulation
import com.example.game.save.SaveData
import com.example.game.world.InteractableType
import com.example.game.world.WorldBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MetroidvaniaProgressionTest {

    @Test
    fun newGameStartsWithNoTraversalAbilitiesUnlocked() {
        val sim = GameSimulation()
        assertTrue(sim.saveData.unlockedAbilities.isEmpty())
        for (ability in TraversalAbility.entries) {
            assertFalse(sim.physics.hasAbility(ability))
        }
        assertFalse(sim.physics.canDoubleJump)
    }

    @Test
    fun abilitiesAreBlockedUntilUnlockedInOrder() {
        val sim = GameSimulation()
        val settings = GameSettings()

        // Move off ground by jumping once
        sim.updateKeyboardInput(InputState(jumpHeld = true, jumpJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertFalse(sim.physics.onGround)

        // Second jump & dash & down-strike are all blocked while locked
        val velYBeforeDouble = sim.physics.velY
        sim.updateKeyboardInput(InputState(jumpHeld = true, jumpJustPressed = true, dashJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertEquals(0f, sim.physics.dashTimer, 0.0001f)
        assertTrue(sim.physics.velY >= velYBeforeDouble) // did not get negative jump impulse

        // Downward attack is blocked without DOWN_STRIKE
        sim.updateKeyboardInput(InputState(moveY = 1f, attackJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertNull(sim.physics.activeAttack?.takeIf { it.isDownward })

        // Now unlock DOUBLE_JUMP -> second mid-air jump works and triggers callback
        var captured: TraversalAbility? = null
        sim.onAbilityUnlocked = { captured = it }
        assertTrue(sim.unlockAbility(TraversalAbility.DOUBLE_JUMP))
        assertEquals(TraversalAbility.DOUBLE_JUMP, captured)
        assertTrue(sim.physics.hasAbility(TraversalAbility.DOUBLE_JUMP))
        sim.updateKeyboardInput(InputState(jumpHeld = true, jumpJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertTrue(sim.physics.velY < -350f)

        // Unlock SPECTRAL_DASH -> dash works
        assertTrue(sim.unlockAbility(TraversalAbility.SPECTRAL_DASH))
        sim.updateKeyboardInput(InputState(moveX = 1f, dashJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertTrue(sim.physics.dashTimer > 0f)
    }

    @Test
    fun abilityAltarPromptAndInteractionUnlockAndPersist() {
        val sim = GameSimulation()
        val settings = GameSettings()
        val altar = sim.world.interactables.first {
            it.type == InteractableType.ABILITY_ALTAR && it.rewardId == TraversalAbility.DOUBLE_JUMP.id
        }
        // Position player directly at altar
        sim.applySaveData(SaveData(checkpointId = "test", checkpointX = altar.x, checkpointY = altar.y))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)

        assertEquals(InteractPrompt.ABILITY, sim.buildHudSnapshot().nearbyInteractPrompt)
        sim.updateTouchInput(InputState(interactJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)

        assertTrue(TraversalAbility.DOUBLE_JUMP.id in sim.saveData.unlockedAbilities)
        assertTrue(TraversalAbility.DOUBLE_JUMP.id in sim.buildHudSnapshot().unlockedAbilities)
    }

    @Test
    fun runeSealedDoorsRequireMatchingAbilityAndOpenPersistently() {
        val sim = GameSimulation()
        val settings = GameSettings()
        val dashDoor = sim.world.platforms.first { it.id == "door_ruins_dash" }

        // Place player next to door_ruins_dash without SPECTRAL_DASH
        sim.applySaveData(
            SaveData(
                checkpointId = "shrine_ruins",
                checkpointX = dashDoor.rect.left - 18f,
                checkpointY = dashDoor.rect.bottom,
                unlockedAbilities = setOf(TraversalAbility.DOUBLE_JUMP.id),
            )
        )
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertFalse("door_ruins_dash" in sim.saveData.openedRuneDoors)

        // Unlock SPECTRAL_DASH and step near door -> door opens and persists
        assertTrue(sim.unlockAbility(TraversalAbility.SPECTRAL_DASH))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertTrue("door_ruins_dash" in sim.saveData.openedRuneDoors)
        assertTrue("door_ruins_dash" in sim.physics.openedRuneDoorIds)
    }

    @Test
    fun crackedFloorBreaksOnlyWithDownStrikeAndRevealsCatacombs() {
        val sim = GameSimulation()
        val settings = GameSettings()
        val crackedFloor = sim.world.platforms.first { it.id == "breakable_crypt_floor" }

        // Start slightly above cracked floor with DOWN_STRIKE unlocked
        sim.applySaveData(
            SaveData(
                checkpointId = "shrine_crypt",
                checkpointX = crackedFloor.rect.centerX,
                checkpointY = crackedFloor.rect.top - 22f,
                unlockedAbilities = setOf(
                    TraversalAbility.DOUBLE_JUMP.id,
                    TraversalAbility.SPECTRAL_DASH.id,
                    TraversalAbility.WALL_CLIMB.id,
                    TraversalAbility.DOWN_STRIKE.id,
                ),
            )
        )
        // Trigger downward attack while airborne
        sim.updateKeyboardInput(InputState(moveY = 1f, attackJustPressed = true))
        repeat(8) {
            sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
            sim.updateKeyboardInput(InputState(moveY = 1f))
        }
        assertTrue("breakable_crypt_floor" in sim.saveData.openedRuneDoors)
    }

    @Test
    fun wallClimbEnablesWallSlideAndWallJumpBetweenCanopyWalls() {
        val sim = GameSimulation()
        val settings = GameSettings()
        val leftWall = sim.world.platforms.first { it.id == "canopy_wall_left" }

        sim.applySaveData(
            SaveData(
                checkpointId = "glade_climb",
                checkpointX = leftWall.rect.right + GameConfig.PLAYER_WIDTH * 0.5f + 1f,
                checkpointY = leftWall.rect.top + 140f,
                unlockedAbilities = setOf(
                    TraversalAbility.DOUBLE_JUMP.id,
                    TraversalAbility.SPECTRAL_DASH.id,
                    TraversalAbility.WALL_CLIMB.id,
                ),
                openedRuneDoors = setOf("door_canopy_wall"),
            )
        )

        // Hold left against climbable wall for several frames -> wall slide triggers & caps descent
        repeat(12) {
            sim.updateKeyboardInput(InputState(moveX = -1f))
            sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        }
        assertTrue(sim.physics.isWallSliding)
        assertTrue(sim.physics.velY <= GameConfig.WALL_SLIDE_MAX_SPEED + 5f)

        // Press Jump while sliding -> wall jump launches upward and rightward away from wall
        sim.updateKeyboardInput(InputState(moveX = -1f, jumpHeld = true, jumpJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, settings)
        assertTrue(sim.physics.velY < -350f)
        assertTrue(sim.physics.velX > 150f)
    }

    @Test
    fun guardianVictoryGrantsWallClimbAndQueuesOverlayBanner() {
        val sim = GameSimulation()
        sim.boss.resetToDormant()
        val method = sim.javaClass.getDeclaredMethod("handleBossEvent", BossEvent::class.java)
        method.isAccessible = true
        method.invoke(sim, BossEvent.Defeated)

        assertTrue(TraversalAbility.WALL_CLIMB.id in sim.saveData.unlockedAbilities)
        assertTrue(sim.physics.hasAbility(TraversalAbility.WALL_CLIMB))
        assertEquals(TraversalAbility.WALL_CLIMB, sim.consumePendingWallClimbAbility())
        assertNull(sim.consumePendingWallClimbAbility())
    }

    @Test
    fun worldHasTwoNewAbilityGatedAreasWithEnemiesShrinesShortcutsAndRewards() {
        val world = WorldBuilder.buildForgottenWoods()

        // Zone volumes for Catacumbas Inferiores & Copa Esquecida
        assertEquals(ZoneId.CRYPT_UNDERGROUND, world.zoneAt(650f, 1020f))
        assertEquals(ZoneId.HIGH_CANOPY, world.zoneAt(2700f, 220f))

        // Each new zone has shrine, memory, relic/ability reward, and shortcut gate
        val ids = world.interactables.map { it.id }.toSet()
        assertTrue("shrine_crypt_depths" in ids)
        assertTrue("memory_crypt_depths" in ids)
        assertTrue("chest_depths_prism" in ids)
        assertTrue("shrine_canopy" in ids)
        assertTrue("memory_canopy" in ids)
        assertTrue("chest_canopy_feather" in ids)
        assertTrue("altar_down_strike" in ids)

        val platformIds = world.platforms.map { it.id }.toSet()
        assertTrue("breakable_crypt_floor" in platformIds)
        assertTrue("door_canopy_wall" in platformIds)
        assertTrue("door_ruins_dash" in platformIds)
        assertTrue("door_depths_shortcut" in platformIds)
        assertTrue("door_canopy_shortcut" in platformIds)

        // At least 2 enemies placed in each new zone
        val depthsEnemies = world.enemySpawns.filter { world.zoneAt(it.x, it.y) == ZoneId.CRYPT_UNDERGROUND }
        val canopyEnemies = world.enemySpawns.filter { world.zoneAt(it.x, it.y) == ZoneId.HIGH_CANOPY }
        assertTrue(depthsEnemies.size >= 2)
        assertTrue(canopyEnemies.size >= 2)

        // Verify ability bilingual metadata & icons are valid
        for (ability in TraversalAbility.entries) {
            assertFalse(ability.title(AppLanguage.PT_BR).isBlank())
            assertFalse(ability.title(AppLanguage.EN).isBlank())
            assertFalse(ability.howToTouch(AppLanguage.PT_BR).isBlank())
            assertFalse(ability.howToKey(AppLanguage.EN).isBlank())
            assertTrue(ability.iconRes != 0)
        }
    }

    @Test
    fun saveDataPersistsAbilitiesOpenedDoorsAndNewZones() {
        val original = SaveData(
            discoveredZoneIds = setOf("CRYPT", "GLADE", "CRYPT_UNDERGROUND", "HIGH_CANOPY"),
            unlockedAbilities = setOf("double_jump", "spectral_dash", "wall_climb", "down_strike"),
            openedRuneDoors = setOf("door_ruins_dash", "door_canopy_wall", "breakable_crypt_floor", "door_depths_shortcut"),
        )
        val roundTripped = SaveData.fromJsonOrNull(original.toJson())
        assertNotNull(roundTripped)
        assertEquals(original.unlockedAbilities, roundTripped!!.unlockedAbilities)
        assertEquals(original.openedRuneDoors, roundTripped.openedRuneDoors)
        assertEquals(original.discoveredZoneIds, roundTripped.discoveredZoneIds)
    }
}
