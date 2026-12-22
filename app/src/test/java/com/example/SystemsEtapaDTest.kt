package com.example

import com.example.game.core.GameConfig
import com.example.game.core.InputState
import com.example.game.core.RectF2D
import com.example.game.core.SurfaceMaterial
import com.example.game.core.ZoneId
import com.example.game.data.EquipmentModifiers
import com.example.game.data.GameCatalog
import com.example.game.engine.GameSimulation
import com.example.game.player.WardenPhysics
import com.example.game.save.SaveData
import com.example.game.save.SaveRepository
import com.example.game.world.GameWorld
import com.example.game.world.InteractableType
import com.example.game.world.WorldInteractable
import com.example.game.world.WorldPlatform
import com.example.game.world.ZoneVolume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemsEtapaDTest {

    @Test
    fun saveData_roundTripJsonPreservesProgressAndEquipment() {
        val original = SaveData(
            checkpointId = "shrine_glade",
            checkpointX = 1480f,
            checkpointY = 748f,
            equippedWeaponId = "blade_mossbound",
            unlockedWeaponIds = setOf("blade_ancestral", "blade_mossbound"),
            equippedRelicIds = listOf("relic_iron_ward", "relic_memory_lens"),
            unlockedRelicIds = setOf("relic_echo_heart", "relic_iron_ward", "relic_memory_lens"),
            activatedShrineIds = setOf("shrine_crypt", "shrine_glade"),
            collectedMemoryIds = setOf("memory_balcony"),
            openedChestIds = setOf("chest_iron_ward", "chest_blade_mossbound"),
            defeatedBossIds = setOf("boss_rootbound_guardian"),
            inventoryCounts = mapOf("item_echo_vial" to 1, "item_ancient_ember" to 3),
            totalEnemiesDefeated = 7,
        )

        val json = original.toJson()
        val parsed = SaveData.fromJsonOrNull(json)
        assertNotNull(parsed)
        assertEquals(original, parsed)
    }

    @Test
    fun saveRepository_recoversGracefullyFromCorruptedJson() {
        val tempFile = File.createTempFile("echoes_corrupt_", ".json")
        try {
            tempFile.writeText("{ invalid json !!!")
            val repo = SaveRepository(tempFile)
            val loaded = repo.load()
            assertTrue(repo.lastLoadRecoveredFromCorruption)
            assertEquals("blade_ancestral", loaded.equippedWeaponId)
            assertEquals("shrine_crypt", loaded.checkpointId)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun equipmentModifiers_scaleStatsCorrectly() {
        val mods = EquipmentModifiers.compute(
            equippedWeaponId = "blade_mossbound",
            equippedRelicIds = listOf("relic_iron_ward", "relic_memory_lens"),
        )
        assertEquals(1.30f, mods.damageMultiplier, 0.001f)
        assertEquals(25, mods.maxHpBonus)
        assertEquals(0.15f, mods.damageReduction, 0.001f)
        assertEquals(1.50f, mods.memoryDurationMult, 0.001f)

        val windMods = EquipmentModifiers.compute(
            equippedWeaponId = "blade_ancestral",
            equippedRelicIds = listOf("relic_wind_cloak", "relic_echo_heart"),
        )
        assertEquals(0.75f, windMods.dashCooldownMult, 0.001f)
        assertEquals(1.12f, windMods.moveSpeedMult, 0.001f)
        assertEquals(1.45f, windMods.echoRegenMult, 0.001f)
    }

    @Test
    fun memoryOnlyPlatform_blocksOnlyWhenRealityShiftActive() {
        val world = GameWorld(
            width = 1000f,
            height = 900f,
            platforms = listOf(
                WorldPlatform(
                    id = "mem_bridge",
                    rect = RectF2D(0f, 500f, 800f, 540f),
                    material = SurfaceMaterial.CRYPT_STONE,
                    isOneWay = true,
                    isMemoryOnly = true,
                ),
            ),
            interactables = emptyList(),
            backgroundProps = emptyList(),
            gameplayProps = emptyList(),
            lights = emptyList(),
            zones = listOf(ZoneVolume(ZoneId.GLADE, RectF2D(0f, 0f, 1000f, 900f))),
        )

        val withoutShift = WardenPhysics(spawnX = 200f, spawnY = 498f)
        repeat(20) {
            withoutShift.step(GameConfig.FIXED_DT, InputState(), world, memoryShiftActive = false)
        }
        assertFalse("Player should fall through inactive memory platform", withoutShift.onGround)
        assertTrue("Player should descend past y=500", withoutShift.y > 515f)

        val withShift = WardenPhysics(spawnX = 200f, spawnY = 498f)
        repeat(20) {
            withShift.step(GameConfig.FIXED_DT, InputState(), world, memoryShiftActive = true)
        }
        assertTrue("Player should stand on active memory platform", withShift.onGround)
        assertEquals(500f, withShift.y, 1.5f)
    }

    @Test
    fun simulation_relicChestUnlock_andConsumableVialUse() {
        val world = GameWorld(
            width = 1000f,
            height = 900f,
            platforms = listOf(
                WorldPlatform("floor", RectF2D(0f, 600f, 1000f, 700f), SurfaceMaterial.CRYPT_STONE),
            ),
            interactables = listOf(
                WorldInteractable(
                    id = "chest_test_blade",
                    type = InteractableType.RELIC_CHEST,
                    x = 340f,
                    y = 600f,
                    radius = 90f,
                    rewardId = "blade_mossbound",
                ),
                WorldInteractable(
                    id = "memory_test",
                    type = InteractableType.MEMORY_FRAGMENT,
                    x = 350f,
                    y = 600f,
                    radius = 90f,
                ),
            ),
            backgroundProps = emptyList(),
            gameplayProps = emptyList(),
            lights = emptyList(),
            zones = listOf(ZoneVolume(ZoneId.CRYPT, RectF2D(0f, 0f, 1000f, 900f))),
        )

        val sim = GameSimulation(world)
        var lastSaved: SaveData? = null
        sim.onSaveChanged = { lastSaved = it }

        sim.physics.setCheckpoint(340f, 600f)
        sim.respawnAtCheckpoint()

        // Cannot trigger manual reality shift before collecting any memory
        assertFalse(sim.activateRealityShift(freeTrigger = false))

        // Interact with chest to unlock blade_mossbound
        sim.updateTouchInput(InputState(interactJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, com.example.game.core.GameSettings())
        assertTrue("blade_mossbound" in sim.saveData.unlockedWeaponIds)
        assertTrue("chest_test_blade" in sim.saveData.openedChestIds)
        assertNotNull(lastSaved)

        // Equip unlocked weapon and verify damage modifier applies
        assertTrue(sim.equipWeapon("blade_mossbound"))
        assertEquals(1.30f, sim.physics.modifiers.damageMultiplier, 0.001f)

        // Damage player, then consume Echo Vial
        sim.physics.applyDamage(50, -1f, 0f, 0f)
        val hpAfterDamage = sim.physics.hp
        assertTrue(sim.useItem("item_echo_vial"))
        assertEquals(1, sim.saveData.inventoryCounts["item_echo_vial"])
        assertTrue(sim.physics.hp > hpAfterDamage)

        // Collect memory fragment -> activates Reality Shift
        sim.updateTouchInput(InputState(interactJustPressed = true))
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, com.example.game.core.GameSettings())
        assertTrue("memory_test" in sim.saveData.collectedMemoryIds)
        assertTrue(sim.isMemoryShiftActive)
        assertEquals(GameCatalog.BASE_MEMORY_SHIFT_DURATION, sim.memoryShiftTotal, 0.5f)

        // Reset progress clears unlocks & memory shift
        sim.resetProgress()
        assertFalse(sim.isMemoryShiftActive)
        assertEquals("blade_ancestral", sim.saveData.equippedWeaponId)
        assertTrue(sim.saveData.collectedMemoryIds.isEmpty())
    }
}
