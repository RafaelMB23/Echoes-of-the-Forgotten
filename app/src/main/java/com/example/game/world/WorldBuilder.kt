package com.example.game.world

import com.example.game.core.GameConfig
import com.example.game.core.RectF2D
import com.example.game.core.SurfaceMaterial
import com.example.game.core.ZoneId

/**
 * Constructs "The Forgotten Woods" — Stage A interconnected vertical slice.
 * Flow: Cripta dos Esquecidos -> Clareira Nebulosa -> Ruínas Ancestrais
 *       with an elevated Memory balcony and a lower Galeria Subterrânea shortcut.
 */
object WorldBuilder {

    fun buildForgottenWoods(): GameWorld {
        val platforms = listOf(
            // --- Outer boundary walls & ceiling ---
            WorldPlatform("wall_left", RectF2D(-80f, 0f, 40f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = false),
            WorldPlatform("wall_right", RectF2D(GameConfig.WORLD_WIDTH - 40f, 0f, GameConfig.WORLD_WIDTH + 80f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = false),

            // --- ZONE 1: CRIPTA DOS ESQUECIDOS (0 .. 1140) ---
            WorldPlatform("crypt_ceiling", RectF2D(0f, 0f, 880f, 220f), SurfaceMaterial.CRYPT_STONE, hasMoss = false, hasHangingVines = true),
            WorldPlatform("crypt_floor_west", RectF2D(0f, 760f, 615f, 804f), SurfaceMaterial.CRYPT_STONE, hasMoss = true),
            // Cracked stone floor shattered ONLY by DOWN_STRIKE (leads to Catacumbas Inferiores!)
            WorldPlatform("breakable_crypt_floor", RectF2D(615f, 760f, 755f, 804f), SurfaceMaterial.CRYPT_STONE, hasMoss = false, breakableByDownStrike = true),
            WorldPlatform("crypt_floor_east", RectF2D(755f, 760f, 1180f, 804f), SurfaceMaterial.CRYPT_STONE, hasMoss = true),
            WorldPlatform("crypt_step_1", RectF2D(580f, 675f, 760f, 712f), SurfaceMaterial.CRYPT_STONE, isOneWay = true, hasMoss = true),
            WorldPlatform("crypt_step_2", RectF2D(760f, 590f, 940f, 626f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = true),
            WorldPlatform("crypt_upper_alcove", RectF2D(210f, 505f, 500f, 540f), SurfaceMaterial.CRYPT_STONE, isOneWay = true, hasMoss = true, hasHangingVines = true),

            // --- ZONE 1B: CATACUMBAS INFERIORES (NEW — gated by cracked floor + DOWN_STRIKE) ---
            WorldPlatform("crypt_depths_wall_w", RectF2D(0f, 804f, 110f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = false),
            WorldPlatform("crypt_depths_floor", RectF2D(100f, 1075f, 1490f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = true),
            WorldPlatform("crypt_depths_escape_1", RectF2D(535f, 975f, 670f, 1008f), SurfaceMaterial.MOSSY_ROCK, isOneWay = true, hasMoss = true),
            WorldPlatform("crypt_depths_escape_2", RectF2D(695f, 880f, 830f, 912f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = true),
            WorldPlatform("crypt_depths_bridge", RectF2D(1470f, 1020f, 1590f, 1062f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = true),
            // Permanent shortcut gate linking Catacumbas Inferiores <-> Galeria Subterrânea
            WorldPlatform("door_depths_shortcut", RectF2D(1450f, 905f, 1488f, 1075f), SurfaceMaterial.CRYPT_STONE, hasMoss = false, isShortcutGate = true),

            // --- ZONE 2: CLAREIRA NEBULOSA (1140 .. 2480) ---
            // Floor stops at y=905 so Catacumbas <-> Undercrypt shortcut tunnel runs underneath!
            WorldPlatform("glade_floor_west", RectF2D(1180f, 795f, 1580f, 905f), SurfaceMaterial.MOSSY_ROCK, hasMoss = true),
            // Gap to encourage jumping down into undercrypt OR leaping across ancient roots
            WorldPlatform("glade_root_bridge_1", RectF2D(1685f, 745f, 1890f, 780f), SurfaceMaterial.ANCIENT_ROOT, isOneWay = true, hasMoss = true, hasHangingVines = true),
            WorldPlatform("glade_floor_east", RectF2D(1960f, 770f, 2480f, 1240f), SurfaceMaterial.MOSSY_ROCK, hasMoss = true),
            // Elevated double-jump vertical terrace sequence
            WorldPlatform("glade_ledge_low", RectF2D(1210f, 620f, 1410f, 654f), SurfaceMaterial.MOSSY_ROCK, isOneWay = true, hasMoss = true),
            WorldPlatform("glade_ledge_mid", RectF2D(1465f, 500f, 1730f, 534f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = true, hasHangingVines = true),
            WorldPlatform("glade_memory_balcony", RectF2D(1795f, 390f, 2130f, 430f), SurfaceMaterial.CRYPT_STONE, isOneWay = true, hasMoss = true, hasHangingVines = true),
            WorldPlatform("glade_ledge_east", RectF2D(2195f, 575f, 2410f, 610f), SurfaceMaterial.ANCIENT_ROOT, isOneWay = true, hasMoss = true),

            // --- SHEER WALL CLIMB SHAFT -> COPA ESQUECIDA (requires WALL_CLIMB) ---
            WorldPlatform("canopy_wall_left", RectF2D(2120f, 170f, 2158f, 465f), SurfaceMaterial.ANCIENT_ROOT, hasMoss = true, isClimbableWall = true),
            WorldPlatform("canopy_wall_right", RectF2D(2305f, 255f, 2343f, 560f), SurfaceMaterial.ANCIENT_ROOT, hasMoss = true, isClimbableWall = true),
            // Rune-sealed door guarding the vertical wall-climb entry
            WorldPlatform("door_canopy_wall", RectF2D(2158f, 390f, 2305f, 428f), SurfaceMaterial.CRYPT_STONE, hasMoss = false, requiredAbility = "wall_climb"),

            // --- ZONE 2B: COPA ESQUECIDA (NEW — gated by tall sheer wall + WALL_CLIMB) ---
            WorldPlatform("canopy_floor_west", RectF2D(2305f, 255f, 2720f, 296f), SurfaceMaterial.ANCIENT_ROOT, hasMoss = true, hasHangingVines = true),
            WorldPlatform("canopy_bridge_mid", RectF2D(2790f, 235f, 3040f, 268f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = true, hasHangingVines = true),
            WorldPlatform("canopy_floor_east", RectF2D(3095f, 245f, 3360f, 288f), SurfaceMaterial.CRYPT_STONE, hasMoss = true, hasHangingVines = true),
            // Permanent shortcut drop-down gate back to Ruínas Ancestrais
            WorldPlatform("door_canopy_shortcut", RectF2D(3280f, 120f, 3318f, 245f), SurfaceMaterial.CRYPT_STONE, hasMoss = false, isShortcutGate = true),

            // --- ZONE 3: RUÍNAS ANCESTRAIS (2480 .. 3840) ---
            WorldPlatform("ruins_pillar_base", RectF2D(2480f, 725f, 2750f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = true),
            // Wide chasm (240px) designed for DOUBLE_JUMP + SPECTRAL_DASH
            WorldPlatform("ruins_mid_island", RectF2D(2990f, 685f, 3230f, 1240f), SurfaceMaterial.RUIN_BRIDGE, hasMoss = true, hasHangingVines = true),
            WorldPlatform("ruins_high_arch", RectF2D(2610f, 520f, 2855f, 554f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = true),
            WorldPlatform("ruins_sanctum_floor", RectF2D(3280f, 655f, 3840f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = true),
            WorldPlatform("ruins_sanctum_ledge", RectF2D(3390f, 515f, 3695f, 550f), SurfaceMaterial.CRYPT_STONE, isOneWay = true, hasMoss = true, hasHangingVines = true),
            // Rune-sealed door guarding Sanctum approach (requires SPECTRAL_DASH)
            WorldPlatform("door_ruins_dash", RectF2D(3318f, 410f, 3356f, 655f), SurfaceMaterial.CRYPT_STONE, hasMoss = false, requiredAbility = "spectral_dash"),

            // --- ZONE 5: SANTUÁRIO DAS RAÍZES (BOSS ARENA: 3840 .. 4960) ---
            WorldPlatform("boss_arena_floor", RectF2D(3840f, 655f, 4960f, 1240f), SurfaceMaterial.ANCIENT_ROOT, hasMoss = true),
            WorldPlatform("boss_arena_ledge_left", RectF2D(3985f, 505f, 4155f, 538f), SurfaceMaterial.ANCIENT_ROOT, isOneWay = true, hasMoss = true, hasHangingVines = true),
            WorldPlatform("boss_arena_ledge_right", RectF2D(4585f, 505f, 4755f, 538f), SurfaceMaterial.ANCIENT_ROOT, isOneWay = true, hasMoss = true, hasHangingVines = true),

            // --- ZONE 6: CAMPANÁRIO AFUNDADO (4960 .. 6080) ---
            WorldPlatform("belfry_floor_west", RectF2D(4960f, 655f, 5400f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = false),
            WorldPlatform("belfry_bridge_mid", RectF2D(5485f, 635f, 5785f, 1240f), SurfaceMaterial.RUIN_BRIDGE, hasMoss = false, hasHangingVines = true),
            WorldPlatform("belfry_floor_east", RectF2D(5845f, 655f, 6080f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = false),
            WorldPlatform("belfry_ledge_1", RectF2D(5125f, 515f, 5315f, 548f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false),
            WorldPlatform("belfry_ledge_2", RectF2D(5420f, 420f, 5630f, 452f), SurfaceMaterial.CRYPT_STONE, isOneWay = true, hasMoss = false),
            WorldPlatform("belfry_ledge_secret_high", RectF2D(5780f, 345f, 6010f, 378f), SurfaceMaterial.CRYPT_STONE, isOneWay = true, hasMoss = false),
            WorldPlatform("belfry_ledge_east", RectF2D(5840f, 510f, 6025f, 542f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false),
            // Rune-sealed door guarding upper Belfry secret blade (requires WALL_CLIMB)
            WorldPlatform("door_belfry_wall", RectF2D(5742f, 210f, 5780f, 378f), SurfaceMaterial.CRYPT_STONE, hasMoss = false, requiredAbility = "wall_climb"),

            // --- ZONE 7: ARENA DO SINO (BOSS II: 6080 .. 7200) ---
            WorldPlatform("belfry_arena_floor", RectF2D(6080f, 655f, 7200f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = false),
            WorldPlatform("belfry_arena_ledge_left", RectF2D(6260f, 505f, 6430f, 538f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false),
            WorldPlatform("belfry_arena_ledge_right", RectF2D(6840f, 505f, 7010f, 538f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false),

            // --- ZONE 4: GALERIA SUBTERRÂNEA (Shortcut below Clareira) ---
            WorldPlatform("undercrypt_floor", RectF2D(1580f, 985f, 2000f, 1240f), SurfaceMaterial.CRYPT_STONE, hasMoss = true),
            WorldPlatform("undercrypt_step_left", RectF2D(1615f, 895f, 1740f, 926f), SurfaceMaterial.MOSSY_ROCK, isOneWay = true, hasMoss = true),
            WorldPlatform("undercrypt_step_right", RectF2D(1845f, 880f, 1965f, 912f), SurfaceMaterial.MOSSY_ROCK, isOneWay = true, hasMoss = true),

            // --- ETHEREAL MEMORY-SHIFT BRIDGES (revealed only during Reality Shift!) ---
            WorldPlatform("mem_bridge_glade_1", RectF2D(2145f, 365f, 2325f, 392f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false, isMemoryOnly = true),
            WorldPlatform("mem_bridge_glade_secret", RectF2D(2355f, 325f, 2565f, 355f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false, isMemoryOnly = true),
            WorldPlatform("mem_bridge_ruins_chasm", RectF2D(2760f, 690f, 2975f, 718f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false, isMemoryOnly = true),
            WorldPlatform("mem_bridge_belfry_1", RectF2D(5645f, 385f, 5770f, 412f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false, isMemoryOnly = true),
            WorldPlatform("mem_bridge_belfry_2", RectF2D(5390f, 625f, 5495f, 652f), SurfaceMaterial.RUIN_BRIDGE, isOneWay = true, hasMoss = false, isMemoryOnly = true),
        )

        val interactables = listOf(
            WorldInteractable(
                id = "shrine_crypt",
                type = InteractableType.SHRINE_CHECKPOINT,
                x = 340f,
                y = 760f,
                radius = 84f,
                activated = true,
            ),
            WorldInteractable(
                id = "memory_balcony",
                type = InteractableType.MEMORY_FRAGMENT,
                x = 1965f,
                y = 390f,
                radius = 82f,
            ),
            WorldInteractable(
                id = "shrine_ruins",
                type = InteractableType.SHRINE_CHECKPOINT,
                x = 3540f,
                y = 655f,
                radius = 86f,
            ),
            WorldInteractable(
                id = "memory_undercrypt",
                type = InteractableType.MEMORY_FRAGMENT,
                x = 1790f,
                y = 985f,
                radius = 82f,
            ),
            // Relic & Weapon chests rewarding exploration and Memory Reality Shift!
            WorldInteractable(
                id = "chest_iron_ward",
                type = InteractableType.RELIC_CHEST,
                x = 1650f,
                y = 985f,
                radius = 74f,
                rewardId = "relic_iron_ward",
            ),
            WorldInteractable(
                id = "chest_wind_cloak",
                type = InteractableType.RELIC_CHEST,
                x = 2725f,
                y = 520f,
                radius = 74f,
                rewardId = "relic_wind_cloak",
            ),
            WorldInteractable(
                id = "chest_blade_mossbound",
                type = InteractableType.RELIC_CHEST,
                x = 2465f,
                y = 325f,
                radius = 78f,
                rewardId = "blade_mossbound",
            ),
            WorldInteractable(
                id = "chest_memory_lens",
                type = InteractableType.RELIC_CHEST,
                x = 3545f,
                y = 515f,
                radius = 74f,
                rewardId = "relic_memory_lens",
            ),
            // Sunken Belfry checkpoint, memory fragment, and secret chests
            WorldInteractable(
                id = "shrine_belfry",
                type = InteractableType.SHRINE_CHECKPOINT,
                x = 5120f,
                y = 655f,
                radius = 86f,
            ),
            WorldInteractable(
                id = "memory_belfry_bell",
                type = InteractableType.MEMORY_FRAGMENT,
                x = 5525f,
                y = 420f,
                radius = 82f,
            ),
            WorldInteractable(
                id = "chest_blade_lunar",
                type = InteractableType.RELIC_CHEST,
                x = 5900f,
                y = 345f,
                radius = 78f,
                rewardId = "blade_lunar",
            ),
            WorldInteractable(
                id = "chest_warden_bell",
                type = InteractableType.RELIC_CHEST,
                x = 5955f,
                y = 655f,
                radius = 76f,
                rewardId = "relic_warden_bell",
            ),
            // --- METROIDVANIA ABILITY ALTARS ---
            // 1. Pulo Duplo (reachable with single jump only in Clareira Nebulosa)
            WorldInteractable(
                id = "altar_double_jump",
                type = InteractableType.ABILITY_ALTAR,
                x = 1495f,
                y = 795f,
                radius = 84f,
                rewardId = "double_jump",
            ),
            // 2. Dash Espectral (requires Pulo Duplo to reach Ruins High Arch)
            WorldInteractable(
                id = "altar_spectral_dash",
                type = InteractableType.ABILITY_ALTAR,
                x = 2795f,
                y = 520f,
                radius = 84f,
                rewardId = "spectral_dash",
            ),
            // 4. Golpe Descendente / Pogo (inside new HIGH_CANOPY zone, requires WALL_CLIMB)
            WorldInteractable(
                id = "altar_down_strike",
                type = InteractableType.ABILITY_ALTAR,
                x = 3210f,
                y = 245f,
                radius = 84f,
                rewardId = "down_strike",
            ),
            // --- CATACUMBAS INFERIORES (NEW ZONE) CHECKPOINT, MEMORY & RELIC ---
            WorldInteractable(
                id = "shrine_crypt_depths",
                type = InteractableType.SHRINE_CHECKPOINT,
                x = 340f,
                y = 1075f,
                radius = 84f,
            ),
            WorldInteractable(
                id = "memory_crypt_depths",
                type = InteractableType.MEMORY_FRAGMENT,
                x = 205f,
                y = 1075f,
                radius = 82f,
            ),
            WorldInteractable(
                id = "chest_depths_prism",
                type = InteractableType.RELIC_CHEST,
                x = 1235f,
                y = 1075f,
                radius = 78f,
                rewardId = "relic_depths_prism",
            ),
            // --- COPA ESQUECIDA (NEW ZONE) CHECKPOINT, MEMORY & RELIC ---
            WorldInteractable(
                id = "shrine_canopy",
                type = InteractableType.SHRINE_CHECKPOINT,
                x = 2445f,
                y = 255f,
                radius = 84f,
            ),
            WorldInteractable(
                id = "memory_canopy",
                type = InteractableType.MEMORY_FRAGMENT,
                x = 2635f,
                y = 255f,
                radius = 82f,
            ),
            WorldInteractable(
                id = "chest_canopy_feather",
                type = InteractableType.RELIC_CHEST,
                x = 2915f,
                y = 235f,
                radius = 78f,
                rewardId = "relic_canopy_feather",
            ),
        )

        val backgroundProps = listOf(
            // Deep parallax gothic monoliths & gnarled trees (0.45x layer)
            WorldProp(PropType.GOTHIC_ARCH, 220f, 760f, scale = 1.15f, parallaxDepth = 0.45f),
            WorldProp(PropType.TWISTED_TREE, 620f, 780f, scale = 1.25f, parallaxDepth = 0.45f),
            WorldProp(PropType.GOTHIC_ARCH, 960f, 770f, scale = 1.05f, parallaxDepth = 0.45f, flipX = true),
            WorldProp(PropType.TWISTED_TREE, 1340f, 795f, scale = 1.4f, parallaxDepth = 0.45f),
            WorldProp(PropType.BROKEN_PILLAR, 1650f, 790f, scale = 1.2f, parallaxDepth = 0.45f),
            WorldProp(PropType.GOTHIC_ARCH, 2040f, 765f, scale = 1.3f, parallaxDepth = 0.45f),
            WorldProp(PropType.TWISTED_TREE, 2400f, 780f, scale = 1.1f, parallaxDepth = 0.45f, flipX = true),
            WorldProp(PropType.BROKEN_PILLAR, 2790f, 760f, scale = 1.35f, parallaxDepth = 0.45f),
            WorldProp(PropType.GOTHIC_ARCH, 4120f, 665f, scale = 1.45f, parallaxDepth = 0.45f),
            WorldProp(PropType.TWISTED_TREE, 4440f, 675f, scale = 1.65f, parallaxDepth = 0.45f),
            WorldProp(PropType.GOTHIC_ARCH, 4720f, 665f, scale = 1.38f, parallaxDepth = 0.45f, flipX = true),
            // Sunken Belfry & Bell Arena deep parallax arches & towers
            WorldProp(PropType.GOTHIC_ARCH, 5200f, 665f, scale = 1.4f, parallaxDepth = 0.45f),
            WorldProp(PropType.BROKEN_PILLAR, 5620f, 660f, scale = 1.55f, parallaxDepth = 0.45f),
            WorldProp(PropType.GOTHIC_ARCH, 6360f, 665f, scale = 1.52f, parallaxDepth = 0.45f),
            WorldProp(PropType.GOTHIC_ARCH, 6920f, 665f, scale = 1.52f, parallaxDepth = 0.45f, flipX = true),
        )

        val gameplayProps = listOf(
            // Crypt — vaulted chains, hanging lanterns, ancient gate, runestone
            WorldProp(PropType.CRYPT_GATE, 160f, 760f, scale = 1.1f),
            WorldProp(PropType.IRON_CHAIN, 280f, 220f, scale = 1.4f),
            WorldProp(PropType.HANGING_LANTERN, 410f, 220f, scale = 1.15f),
            WorldProp(PropType.BRAZIER, 445f, 760f, scale = 1.0f),
            WorldProp(PropType.CARVED_RUNESTONE, 540f, 760f, scale = 0.9f),
            WorldProp(PropType.IRON_CHAIN, 690f, 220f, scale = 1.6f),
            WorldProp(PropType.HANGING_LANTERN, 795f, 220f, scale = 1.0f),
            WorldProp(PropType.ANCIENT_STATUE, 835f, 760f, scale = 1.05f),
            WorldProp(PropType.GRASS_TUFT, 625f, 675f, scale = 0.9f),
            WorldProp(PropType.GRASS_TUFT, 980f, 760f, scale = 1.05f),
            WorldProp(PropType.MOSS_LANTERN, 1085f, 760f, scale = 0.95f),

            // Glade — reactive swaying grass, roots, bioluminescent mushrooms, ancient runestones
            WorldProp(PropType.ROOT_CLUSTER, 1280f, 795f, scale = 1.1f),
            WorldProp(PropType.GRASS_TUFT, 1230f, 795f, scale = 1.1f),
            WorldProp(PropType.GRASS_TUFT, 1345f, 795f, scale = 1.0f),
            WorldProp(PropType.GRASS_TUFT, 1445f, 795f, scale = 1.15f),
            WorldProp(PropType.GLOW_MUSHROOM, 1265f, 620f, scale = 0.9f),
            WorldProp(PropType.BRAZIER, 1495f, 795f, scale = 0.95f),
            WorldProp(PropType.CARVED_RUNESTONE, 1555f, 500f, scale = 0.85f),
            WorldProp(PropType.MOSS_LANTERN, 1600f, 500f, scale = 0.85f),
            WorldProp(PropType.GRASS_TUFT, 1885f, 390f, scale = 0.95f),
            WorldProp(PropType.CRYSTAL_CLUSTER, 2060f, 390f, scale = 0.88f),
            WorldProp(PropType.GRASS_TUFT, 2025f, 770f, scale = 1.1f),
            WorldProp(PropType.ANCIENT_STATUE, 2095f, 770f, scale = 1.0f, flipX = true),
            WorldProp(PropType.GRASS_TUFT, 2245f, 770f, scale = 1.05f),
            WorldProp(PropType.GLOW_MUSHROOM, 2285f, 575f, scale = 0.85f),
            WorldProp(PropType.BRAZIER, 2325f, 770f, scale = 1.0f),

            // Ruins — shattered pillars, windswept grass, and sealed Rootbound Sanctum Boss Gate!
            WorldProp(PropType.BROKEN_PILLAR, 2555f, 725f, scale = 1.05f),
            WorldProp(PropType.GRASS_TUFT, 2610f, 725f, scale = 0.95f),
            WorldProp(PropType.CARVED_RUNESTONE, 2705f, 520f, scale = 0.88f),
            WorldProp(PropType.MOSS_LANTERN, 3015f, 685f, scale = 0.95f),
            WorldProp(PropType.GRASS_TUFT, 2945f, 685f, scale = 1.0f),
            WorldProp(PropType.GOTHIC_ARCH, 3540f, 655f, scale = 1.18f),
            WorldProp(PropType.BRAZIER, 3365f, 655f, scale = 1.05f),
            WorldProp(PropType.BRAZIER, 3715f, 655f, scale = 1.05f),
            WorldProp(PropType.BOSS_GATE_SEALED, 3735f, 655f, scale = 0.92f),
            WorldProp(PropType.GRASS_TUFT, 3465f, 655f, scale = 1.0f),

            // Undercrypt — glowing crystals, fungi, damp hanging roots & lantern
            WorldProp(PropType.CRYSTAL_CLUSTER, 1635f, 985f, scale = 1.05f),
            WorldProp(PropType.GLOW_MUSHROOM, 1715f, 985f, scale = 1.15f),
            WorldProp(PropType.ROOT_CLUSTER, 1660f, 985f, scale = 0.9f),
            WorldProp(PropType.CRYSTAL_CLUSTER, 1955f, 985f, scale = 0.95f),
            WorldProp(PropType.GLOW_MUSHROOM, 1885f, 985f, scale = 0.95f),
            WorldProp(PropType.MOSS_LANTERN, 1920f, 985f, scale = 0.85f),

            // Boss Sanctum — colossal framing roots, ritual braziers, glowing runestones
            WorldProp(PropType.ROOT_CLUSTER, 3960f, 655f, scale = 1.35f),
            WorldProp(PropType.BRAZIER, 4040f, 655f, scale = 1.15f),
            WorldProp(PropType.CARVED_RUNESTONE, 4215f, 655f, scale = 1.05f),
            WorldProp(PropType.ANCIENT_STATUE, 4390f, 655f, scale = 1.2f),
            WorldProp(PropType.CARVED_RUNESTONE, 4565f, 655f, scale = 1.05f),
            WorldProp(PropType.BRAZIER, 4735f, 655f, scale = 1.15f),
            WorldProp(PropType.ROOT_CLUSTER, 4830f, 655f, scale = 1.4f, flipX = true),
            WorldProp(PropType.GRASS_TUFT, 4120f, 655f, scale = 1.15f),
            WorldProp(PropType.GRASS_TUFT, 4310f, 655f, scale = 1.2f),
            WorldProp(PropType.GRASS_TUFT, 4640f, 655f, scale = 1.15f),

            // Sunken Belfry — hanging bronze bells, iron chains, moonlight lamps, Belfry gate
            WorldProp(PropType.BELFRY_GATE, 4950f, 655f, scale = 0.96f),
            WorldProp(PropType.BRAZIER, 5040f, 655f, scale = 1.05f),
            WorldProp(PropType.HANGING_BELL, 5220f, 160f, scale = 1.05f),
            WorldProp(PropType.IRON_CHAIN, 5355f, 120f, scale = 1.7f),
            WorldProp(PropType.CARVED_RUNESTONE, 5580f, 635f, scale = 0.95f),
            WorldProp(PropType.HANGING_BELL, 5675f, 145f, scale = 1.2f),
            WorldProp(PropType.MOSS_LANTERN, 5740f, 635f, scale = 0.92f),
            WorldProp(PropType.BELFRY_GATE, 6035f, 655f, scale = 1.02f),
            WorldProp(PropType.BRAZIER, 6010f, 655f, scale = 1.0f),

            // Bell Arena — colossal swaying belfry bells, ritual braziers, statues
            WorldProp(PropType.HANGING_BELL, 6345f, 145f, scale = 1.35f),
            WorldProp(PropType.HANGING_BELL, 6640f, 120f, scale = 1.75f),
            WorldProp(PropType.HANGING_BELL, 6930f, 145f, scale = 1.35f),
            WorldProp(PropType.BRAZIER, 6215f, 655f, scale = 1.18f),
            WorldProp(PropType.BRAZIER, 7055f, 655f, scale = 1.18f),
            WorldProp(PropType.ANCIENT_STATUE, 6640f, 655f, scale = 1.25f),
            WorldProp(PropType.CARVED_RUNESTONE, 6485f, 655f, scale = 1.05f),
            WorldProp(PropType.CARVED_RUNESTONE, 6795f, 655f, scale = 1.05f),
        )

        val lights = listOf(
            LightSource(340f, 695f, 220f, isCyan = true, intensity = 1.0f, flickerSeed = 0.3f),
            LightSource(445f, 700f, 175f, isCyan = false, intensity = 0.9f, flickerSeed = 1.1f),
            LightSource(1085f, 695f, 165f, isCyan = true, intensity = 0.7f, flickerSeed = 2.4f),
            LightSource(1495f, 735f, 190f, isCyan = false, intensity = 0.95f, flickerSeed = 3.2f),
            LightSource(1600f, 440f, 155f, isCyan = true, intensity = 0.8f, flickerSeed = 4.0f),
            LightSource(1965f, 335f, 230f, isCyan = true, intensity = 1.1f, flickerSeed = 5.1f),
            LightSource(2325f, 710f, 180f, isCyan = false, intensity = 0.85f, flickerSeed = 6.2f),
            LightSource(3015f, 625f, 175f, isCyan = true, intensity = 0.85f, flickerSeed = 7.4f),
            LightSource(3365f, 595f, 195f, isCyan = false, intensity = 0.95f, flickerSeed = 8.1f),
            LightSource(3540f, 590f, 250f, isCyan = true, intensity = 1.1f, flickerSeed = 9.3f),
            LightSource(3715f, 595f, 195f, isCyan = false, intensity = 0.95f, flickerSeed = 10.5f),
            LightSource(1790f, 925f, 210f, isCyan = true, intensity = 1.0f, flickerSeed = 11.7f),
            LightSource(4040f, 595f, 230f, isCyan = false, intensity = 1.1f, flickerSeed = 12.1f),
            LightSource(4390f, 560f, 340f, isCyan = true, intensity = 1.15f, flickerSeed = 13.4f),
            LightSource(4735f, 595f, 230f, isCyan = false, intensity = 1.1f, flickerSeed = 14.2f),
            // Sunken Belfry & Bell Arena twilight illumination
            LightSource(5120f, 590f, 240f, isCyan = true, intensity = 1.1f, flickerSeed = 15.1f),
            LightSource(5525f, 360f, 230f, isCyan = true, intensity = 1.05f, flickerSeed = 16.3f),
            LightSource(5740f, 575f, 195f, isCyan = true, intensity = 0.9f, flickerSeed = 17.0f),
            LightSource(6010f, 595f, 220f, isCyan = false, intensity = 1.05f, flickerSeed = 18.2f),
            LightSource(6215f, 595f, 250f, isCyan = false, intensity = 1.1f, flickerSeed = 19.1f),
            LightSource(6640f, 510f, 380f, isCyan = true, intensity = 1.2f, flickerSeed = 20.4f),
            LightSource(7055f, 595f, 250f, isCyan = false, intensity = 1.1f, flickerSeed = 21.3f),
            // New zones: Catacumbas Inferiores & Copa Esquecida
            LightSource(340f, 1015f, 230f, isCyan = true, intensity = 1.05f, flickerSeed = 22.1f),
            LightSource(685f, 775f, 145f, isCyan = true, intensity = 0.85f, flickerSeed = 22.9f),
            LightSource(1235f, 1015f, 190f, isCyan = false, intensity = 0.95f, flickerSeed = 23.4f),
            LightSource(2445f, 195f, 240f, isCyan = true, intensity = 1.1f, flickerSeed = 24.1f),
            LightSource(2915f, 175f, 200f, isCyan = false, intensity = 0.9f, flickerSeed = 25.0f),
            LightSource(3210f, 185f, 240f, isCyan = true, intensity = 1.15f, flickerSeed = 25.7f),
            LightSource(1495f, 735f, 190f, isCyan = true, intensity = 1.05f, flickerSeed = 26.2f),
            LightSource(2795f, 460f, 200f, isCyan = true, intensity = 1.05f, flickerSeed = 26.9f),
        )

        val zones = listOf(
            ZoneVolume(ZoneId.CRYPT_UNDERGROUND, RectF2D(0f, 804f, 1500f, 1240f)),
            ZoneVolume(ZoneId.CRYPT, RectF2D(0f, 0f, 1140f, 804f)),
            ZoneVolume(ZoneId.HIGH_CANOPY, RectF2D(2120f, 0f, 3380f, 310f)),
            ZoneVolume(ZoneId.UNDERCRYPT, RectF2D(1500f, 820f, 2060f, 1240f)),
            ZoneVolume(ZoneId.GLADE, RectF2D(1140f, 0f, 2480f, 1240f)),
            ZoneVolume(ZoneId.RUINS, RectF2D(2480f, 0f, 3840f, 1240f)),
            ZoneVolume(ZoneId.BOSS_SANCTUM, RectF2D(3840f, 0f, 4960f, 1240f)),
            ZoneVolume(ZoneId.SUNKEN_BELFRY, RectF2D(4960f, 0f, 6080f, 1240f)),
            ZoneVolume(ZoneId.BELFRY_ARENA, RectF2D(6080f, 0f, GameConfig.WORLD_WIDTH, 1240f)),
        )

        val enemySpawns = listOf(
            // Crypt outer approach (safe sanctuary near spawn shrine!)
            com.example.game.enemies.EnemySpawnDef("crawler_crypt", com.example.game.enemies.EnemyKind.HOLLOW_CRAWLER, 905f, 760f, 650f, 1110f),
            // Catacumbas Inferiores (new zone)
            com.example.game.enemies.EnemySpawnDef("crawler_depths_1", com.example.game.enemies.EnemyKind.HOLLOW_CRAWLER, 825f, 1075f, 520f, 1020f),
            com.example.game.enemies.EnemySpawnDef("sentinel_depths_1", com.example.game.enemies.EnemyKind.ASH_SENTINEL, 1125f, 1075f, 940f, 1380f),
            // Clareira Nebulosa
            com.example.game.enemies.EnemySpawnDef("sentinel_glade_w", com.example.game.enemies.EnemyKind.ASH_SENTINEL, 1380f, 795f, 1220f, 1555f),
            com.example.game.enemies.EnemySpawnDef("wisp_glade_air", com.example.game.enemies.EnemyKind.WISP_REAVER, 1740f, 520f, 1520f, 1980f),
            com.example.game.enemies.EnemySpawnDef("crawler_glade_e", com.example.game.enemies.EnemyKind.HOLLOW_CRAWLER, 2210f, 770f, 2000f, 2430f),
            // Copa Esquecida (new zone)
            com.example.game.enemies.EnemySpawnDef("wisp_canopy_1", com.example.game.enemies.EnemyKind.WISP_REAVER, 2890f, 155f, 2650f, 3080f),
            com.example.game.enemies.EnemySpawnDef("sentinel_canopy_1", com.example.game.enemies.EnemyKind.ASH_SENTINEL, 3165f, 245f, 3110f, 3260f),
            // Galeria Subterrânea guardian
            com.example.game.enemies.EnemySpawnDef("sentinel_under", com.example.game.enemies.EnemyKind.ASH_SENTINEL, 1850f, 985f, 1630f, 1950f),
            // Ruínas Ancestrais
            com.example.game.enemies.EnemySpawnDef("wisp_ruins_air", com.example.game.enemies.EnemyKind.WISP_REAVER, 2760f, 480f, 2560f, 3060f),
            com.example.game.enemies.EnemySpawnDef("sentinel_ruins_end", com.example.game.enemies.EnemyKind.ASH_SENTINEL, 3465f, 655f, 3375f, 3720f),
            // Campanário Afundado
            com.example.game.enemies.EnemySpawnDef("acolyte_belfry_w", com.example.game.enemies.EnemyKind.BELL_ACOLYTE, 5360f, 470f, 5140f, 5600f),
            com.example.game.enemies.EnemySpawnDef("sentinel_belfry_mid", com.example.game.enemies.EnemyKind.ASH_SENTINEL, 5640f, 635f, 5505f, 5765f),
            com.example.game.enemies.EnemySpawnDef("acolyte_belfry_e", com.example.game.enemies.EnemyKind.BELL_ACOLYTE, 5880f, 470f, 5680f, 6010f),
        )

        return GameWorld(
            width = GameConfig.WORLD_WIDTH,
            height = GameConfig.WORLD_HEIGHT,
            platforms = platforms,
            interactables = interactables,
            backgroundProps = backgroundProps,
            gameplayProps = gameplayProps,
            lights = lights,
            zones = zones,
            enemySpawns = enemySpawns,
        )
    }
}
