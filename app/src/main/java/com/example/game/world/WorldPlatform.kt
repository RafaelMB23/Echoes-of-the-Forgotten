package com.example.game.world

import com.example.game.core.RectF2D
import com.example.game.core.SurfaceMaterial
import com.example.game.core.ZoneId
import com.example.game.enemies.EnemySpawnDef

data class WorldPlatform(
    val id: String,
    val rect: RectF2D,
    val material: SurfaceMaterial = SurfaceMaterial.CRYPT_STONE,
    val isOneWay: Boolean = false,
    val hasMoss: Boolean = true,
    val hasHangingVines: Boolean = false,
    val isMemoryOnly: Boolean = false,
    val breakableByDownStrike: Boolean = false,
    val requiredAbility: String? = null,
    val isShortcutGate: Boolean = false,
    val isClimbableWall: Boolean = false,
)

enum class InteractableType {
    SHRINE_CHECKPOINT,
    MEMORY_FRAGMENT,
    RELIC_CHEST,
    ABILITY_ALTAR,
}

data class WorldInteractable(
    val id: String,
    val type: InteractableType,
    val x: Float,
    val y: Float,
    val radius: Float = 72f,
    val activated: Boolean = false,
    val rewardId: String? = null,
)

enum class PropType {
    BRAZIER,
    GOTHIC_ARCH,
    BROKEN_PILLAR,
    ANCIENT_STATUE,
    TWISTED_TREE,
    MOSS_LANTERN,
    ROOT_CLUSTER,
    CRYPT_GATE,
    IRON_CHAIN,
    GLOW_MUSHROOM,
    CRYSTAL_CLUSTER,
    GRASS_TUFT,
    CARVED_RUNESTONE,
    HANGING_LANTERN,
    BOSS_GATE_SEALED,
    HANGING_BELL,
    BELFRY_GATE,
}

data class WorldProp(
    val type: PropType,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val parallaxDepth: Float = 1f,
    val flipX: Boolean = false,
)

data class ZoneVolume(
    val zoneId: ZoneId,
    val rect: RectF2D,
)

data class LightSource(
    val x: Float,
    val y: Float,
    val radius: Float,
    val isCyan: Boolean,
    val intensity: Float = 1f,
    val flickerSeed: Float = 0f,
)

data class GameWorld(
    val width: Float,
    val height: Float,
    val platforms: List<WorldPlatform>,
    val interactables: List<WorldInteractable>,
    val backgroundProps: List<WorldProp>,
    val gameplayProps: List<WorldProp>,
    val lights: List<LightSource>,
    val zones: List<ZoneVolume>,
    val enemySpawns: List<EnemySpawnDef> = emptyList(),
) {
    fun zoneAt(x: Float, y: Float): ZoneId {
        return zones.firstOrNull {
            x >= it.rect.left && x <= it.rect.right && y >= it.rect.top && y <= it.rect.bottom
        }?.zoneId ?: ZoneId.GLADE
    }
}
