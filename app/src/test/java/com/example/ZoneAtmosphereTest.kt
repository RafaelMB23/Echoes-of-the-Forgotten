package com.example

import com.example.game.core.ZoneId
import com.example.game.rendering.AtmosphereBlender
import com.example.game.world.PropType
import com.example.game.world.WorldBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneAtmosphereTest {

    @Test
    fun `atmosphere blender smoothly transitions from crypt to glade and ruins`() {
        val blender = AtmosphereBlender()
        blender.snapTo(ZoneId.CRYPT)
        assertEquals(0f, blender.moonVisibility, 0.001f)
        assertEquals(0f, blender.rainIntensity, 0.001f)

        // Blend toward Glade (moon visible, no rain)
        repeat(60) { blender.update(1f / 60f, ZoneId.GLADE) }
        assertTrue("Expected moon fading in", blender.moonVisibility > 0.7f)
        assertEquals(0f, blender.rainIntensity, 0.05f)

        // Blend toward Ruins (moon + rainfall)
        repeat(60) { blender.update(1f / 60f, ZoneId.RUINS) }
        assertTrue("Expected rain intensity rising in Ruins", blender.rainIntensity > 0.55f)
    }

    @Test
    fun `forgotten woods includes Etapa C storytelling props across biomes`() {
        val world = WorldBuilder.buildForgottenWoods()
        val types = world.gameplayProps.map { it.type }.toSet()
        assertTrue(PropType.IRON_CHAIN in types)
        assertTrue(PropType.HANGING_LANTERN in types)
        assertTrue(PropType.GLOW_MUSHROOM in types)
        assertTrue(PropType.CRYSTAL_CLUSTER in types)
        assertTrue(PropType.GRASS_TUFT in types)
        assertTrue(PropType.CARVED_RUNESTONE in types)
        assertTrue(PropType.BOSS_GATE_SEALED in types)
        assertTrue("Expected rich prop count", world.gameplayProps.size >= 35)
    }
}
