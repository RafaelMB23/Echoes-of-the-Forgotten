class_name WorldData
extends RefCounted
## Complete 9-zone interconnected Metroidvania layout ported from WorldBuilder.kt.
## Zones: Crypt, Lower Catacombs, Misty Glade, Forgotten Canopy, Subterranean Gallery,
## Ancient Ruins, Rootbound Sanctum (Boss I), Sunken Belfry, Bell Arena (Boss II).

const WORLD_WIDTH: float = 7200.0
const WORLD_HEIGHT: float = 1220.0
const SPAWN_POS: Vector2 = Vector2(240.0, 756.0)

static func get_platforms() -> Array[Dictionary]:
	return [
		# World walls
		{"id": "wall_left", "rect": Rect2(-80, 0, 80, 1240), "mat": "crypt", "moss": false},
		{"id": "wall_right", "rect": Rect2(WORLD_WIDTH - 40, 0, 120, 1240), "mat": "crypt", "moss": false},

		# --- ZONE 1: CRIPTA DOS ESQUECIDOS (0 .. 1140) ---
		{"id": "crypt_ceiling", "rect": Rect2(0, 0, 880, 220), "mat": "crypt", "moss": false},
		{"id": "crypt_floor_west", "rect": Rect2(0, 760, 615, 44), "mat": "crypt", "moss": true},
		{"id": "breakable_crypt_floor", "rect": Rect2(615, 760, 140, 44), "mat": "crypt", "moss": false, "breakable": true},
		{"id": "crypt_floor_east", "rect": Rect2(755, 760, 425, 44), "mat": "crypt", "moss": true},
		{"id": "crypt_step_1", "rect": Rect2(580, 675, 180, 34), "mat": "crypt", "one_way": true, "moss": true},
		{"id": "crypt_step_2", "rect": Rect2(760, 590, 180, 34), "mat": "bridge", "one_way": true, "moss": true},
		{"id": "crypt_upper_alcove", "rect": Rect2(210, 505, 290, 34), "mat": "crypt", "one_way": true, "moss": true},

		# --- ZONE 1B: CATACUMBAS INFERIORES ---
		{"id": "crypt_depths_wall_w", "rect": Rect2(0, 804, 110, 436), "mat": "crypt", "moss": false},
		{"id": "crypt_depths_floor", "rect": Rect2(100, 1075, 1390, 165), "mat": "crypt", "moss": true},
		{"id": "crypt_depths_escape_1", "rect": Rect2(535, 975, 135, 32), "mat": "moss", "one_way": true, "moss": true},
		{"id": "crypt_depths_escape_2", "rect": Rect2(695, 880, 135, 32), "mat": "bridge", "one_way": true, "moss": true},
		{"id": "crypt_depths_bridge", "rect": Rect2(1470, 1020, 120, 38), "mat": "bridge", "one_way": true, "moss": true},
		{"id": "door_depths_shortcut", "rect": Rect2(1450, 905, 38, 170), "mat": "crypt", "shortcut": true},

		# --- ZONE 2: CLAREIRA NEBULOSA (1140 .. 2480) ---
		{"id": "glade_floor_west", "rect": Rect2(1180, 795, 400, 110), "mat": "moss", "moss": true},
		{"id": "glade_root_bridge_1", "rect": Rect2(1685, 745, 205, 34), "mat": "root", "one_way": true, "moss": true},
		{"id": "glade_floor_east", "rect": Rect2(1960, 770, 520, 470), "mat": "moss", "moss": true},
		{"id": "glade_ledge_low", "rect": Rect2(1210, 620, 200, 34), "mat": "moss", "one_way": true, "moss": true},
		{"id": "glade_ledge_mid", "rect": Rect2(1465, 500, 265, 34), "mat": "bridge", "one_way": true, "moss": true},
		{"id": "glade_memory_balcony", "rect": Rect2(1795, 390, 335, 38), "mat": "crypt", "one_way": true, "moss": true},
		{"id": "glade_ledge_east", "rect": Rect2(2195, 575, 215, 34), "mat": "root", "one_way": true, "moss": true},

		# --- WALL CLIMB SHAFT -> COPA ESQUECIDA ---
		{"id": "canopy_wall_left", "rect": Rect2(2120, 170, 38, 295), "mat": "root", "moss": true, "climbable": true},
		{"id": "canopy_wall_right", "rect": Rect2(2305, 255, 38, 305), "mat": "root", "moss": true, "climbable": true},
		{"id": "door_canopy_wall", "rect": Rect2(2158, 390, 147, 38), "mat": "crypt", "req_ability": "wall_climb"},

		# --- ZONE 2B: COPA ESQUECIDA ---
		{"id": "canopy_floor_west", "rect": Rect2(2305, 255, 415, 40), "mat": "root", "moss": true},
		{"id": "canopy_bridge_mid", "rect": Rect2(2790, 235, 250, 32), "mat": "bridge", "one_way": true, "moss": true},
		{"id": "canopy_floor_east", "rect": Rect2(3095, 245, 265, 42), "mat": "crypt", "moss": true},
		{"id": "door_canopy_shortcut", "rect": Rect2(3280, 120, 38, 125), "mat": "crypt", "shortcut": true},

		# --- ZONE 3: RUÍNAS ANCESTRAIS (2480 .. 3840) ---
		{"id": "ruins_pillar_base", "rect": Rect2(2480, 725, 270, 515), "mat": "crypt", "moss": true},
		{"id": "ruins_mid_island", "rect": Rect2(2990, 685, 240, 555), "mat": "bridge", "moss": true},
		{"id": "ruins_high_arch", "rect": Rect2(2610, 520, 245, 34), "mat": "bridge", "one_way": true, "moss": true},
		{"id": "ruins_sanctum_floor", "rect": Rect2(3280, 655, 560, 585), "mat": "crypt", "moss": true},
		{"id": "ruins_sanctum_ledge", "rect": Rect2(3390, 515, 305, 34), "mat": "crypt", "one_way": true, "moss": true},
		{"id": "door_ruins_dash", "rect": Rect2(3318, 410, 38, 245), "mat": "crypt", "req_ability": "spectral_dash"},

		# --- ZONE 5: SANTUÁRIO DAS RAÍZES (BOSS I: 3840 .. 4960) ---
		{"id": "boss_arena_floor", "rect": Rect2(3840, 655, 1120, 585), "mat": "root", "moss": true},
		{"id": "boss_arena_ledge_left", "rect": Rect2(3985, 505, 170, 32), "mat": "root", "one_way": true, "moss": true},
		{"id": "boss_arena_ledge_right", "rect": Rect2(4585, 505, 170, 32), "mat": "root", "one_way": true, "moss": true},

		# --- ZONE 6: CAMPANÁRIO AFUNDADO (4960 .. 6080) ---
		{"id": "belfry_floor_west", "rect": Rect2(4960, 655, 440, 585), "mat": "belfry", "moss": false},
		{"id": "belfry_bridge_mid", "rect": Rect2(5485, 635, 300, 605), "mat": "bridge", "moss": false},
		{"id": "belfry_floor_east", "rect": Rect2(5845, 655, 235, 585), "mat": "belfry", "moss": false},
		{"id": "belfry_ledge_1", "rect": Rect2(5125, 515, 190, 32), "mat": "bridge", "one_way": true, "moss": false},
		{"id": "belfry_ledge_2", "rect": Rect2(5420, 420, 210, 32), "mat": "belfry", "one_way": true, "moss": false},
		{"id": "belfry_ledge_secret_high", "rect": Rect2(5780, 345, 230, 32), "mat": "belfry", "one_way": true, "moss": false},
		{"id": "belfry_ledge_east", "rect": Rect2(5840, 510, 185, 32), "mat": "bridge", "one_way": true, "moss": false},
		{"id": "door_belfry_wall", "rect": Rect2(5742, 210, 38, 168), "mat": "belfry", "req_ability": "wall_climb"},

		# --- ZONE 7: ARENA DO SINO (BOSS II: 6080 .. 7200) ---
		{"id": "belfry_arena_floor", "rect": Rect2(6080, 655, 1120, 585), "mat": "belfry", "moss": false},
		{"id": "belfry_arena_ledge_left", "rect": Rect2(6260, 505, 170, 32), "mat": "bridge", "one_way": true, "moss": false},
		{"id": "belfry_arena_ledge_right", "rect": Rect2(6840, 505, 170, 32), "mat": "bridge", "one_way": true, "moss": false},

		# --- ZONE 4: GALERIA SUBTERRÂNEA ---
		{"id": "undercrypt_floor", "rect": Rect2(1580, 985, 420, 255), "mat": "crypt", "moss": true},
		{"id": "undercrypt_step_left", "rect": Rect2(1615, 895, 125, 30), "mat": "moss", "one_way": true, "moss": true},
		{"id": "undercrypt_step_right", "rect": Rect2(1845, 880, 120, 30), "mat": "moss", "one_way": true, "moss": true},

		# --- ETHEREAL MEMORY-SHIFT BRIDGES ---
		{"id": "mem_bridge_glade_1", "rect": Rect2(2145, 365, 180, 26), "mat": "ethereal", "one_way": true, "memory_only": true},
		{"id": "mem_bridge_glade_secret", "rect": Rect2(2355, 325, 210, 28), "mat": "ethereal", "one_way": true, "memory_only": true},
		{"id": "mem_bridge_ruins_chasm", "rect": Rect2(2760, 690, 215, 28), "mat": "ethereal", "one_way": true, "memory_only": true},
		{"id": "mem_bridge_belfry_1", "rect": Rect2(5645, 385, 125, 26), "mat": "ethereal", "one_way": true, "memory_only": true},
		{"id": "mem_bridge_belfry_2", "rect": Rect2(5390, 625, 105, 26), "mat": "ethereal", "one_way": true, "memory_only": true},
	]

static func get_zones() -> Array[Dictionary]:
	return [
		{"id": "crypt_underground", "rect": Rect2(0, 804, 1500, 436)},
		{"id": "crypt", "rect": Rect2(0, 0, 1140, 804)},
		{"id": "high_canopy", "rect": Rect2(2120, 0, 1260, 310)},
		{"id": "undercrypt", "rect": Rect2(1500, 820, 560, 420)},
		{"id": "glade", "rect": Rect2(1140, 0, 1340, 1240)},
		{"id": "ruins", "rect": Rect2(2480, 0, 1360, 1240)},
		{"id": "boss_sanctum", "rect": Rect2(3840, 0, 1120, 1240)},
		{"id": "sunken_belfry", "rect": Rect2(4960, 0, 1120, 1240)},
		{"id": "belfry_arena", "rect": Rect2(6080, 0, 1120, 1240)},
	]

static func get_interactables() -> Array[Dictionary]:
	return [
		# Shrines (Hollow Knight Benches: save, full heal, open skill tree/loadout)
		{"id": "shrine_crypt", "type": "shrine", "pos": Vector2(340, 760)},
		{"id": "shrine_crypt_depths", "type": "shrine", "pos": Vector2(340, 1075)},
		{"id": "shrine_canopy", "type": "shrine", "pos": Vector2(2445, 255)},
		{"id": "shrine_ruins", "type": "shrine", "pos": Vector2(3540, 655)},
		{"id": "shrine_belfry", "type": "shrine", "pos": Vector2(5120, 655)},

		# Memory Fragments (trigger Reality Shift + lore + skill point)
		{"id": "memory_balcony", "type": "memory", "pos": Vector2(1965, 390)},
		{"id": "memory_undercrypt", "type": "memory", "pos": Vector2(1790, 985)},
		{"id": "memory_belfry_bell", "type": "memory", "pos": Vector2(5525, 420)},
		{"id": "memory_crypt_depths", "type": "memory", "pos": Vector2(205, 1075)},
		{"id": "memory_canopy", "type": "memory", "pos": Vector2(2635, 255)},

		# Ability Altars (Metroidvania progression)
		{"id": "altar_double_jump", "type": "altar", "pos": Vector2(1495, 795), "reward": "double_jump"},
		{"id": "altar_spectral_dash", "type": "altar", "pos": Vector2(2795, 520), "reward": "spectral_dash"},
		{"id": "altar_down_strike", "type": "altar", "pos": Vector2(3210, 245), "reward": "down_strike"},

		# Relic & Weapon Chests
		{"id": "chest_iron_ward", "type": "chest", "pos": Vector2(1650, 985), "reward": "relic_iron_ward"},
		{"id": "chest_wind_cloak", "type": "chest", "pos": Vector2(2725, 520), "reward": "relic_wind_cloak"},
		{"id": "chest_blade_mossbound", "type": "chest", "pos": Vector2(2465, 325), "reward": "blade_mossbound"},
		{"id": "chest_blade_lunar", "type": "chest", "pos": Vector2(5900, 345), "reward": "blade_lunar"},
		{"id": "chest_warden_bell", "type": "chest", "pos": Vector2(5955, 655), "reward": "relic_warden_bell"},
		{"id": "chest_depths_prism", "type": "chest", "pos": Vector2(1235, 1075), "reward": "relic_depths_prism"},
		{"id": "chest_canopy_feather", "type": "chest", "pos": Vector2(2915, 235), "reward": "relic_canopy_feather"},

		# Shortcut Levers
		{"id": "lever_depths", "type": "lever", "pos": Vector2(1405, 1075), "target": "door_depths_shortcut"},
		{"id": "lever_canopy", "type": "lever", "pos": Vector2(3240, 245), "target": "door_canopy_shortcut"},
	]

static func get_enemy_spawns() -> Array[Dictionary]:
	return [
		{"id": "crawler_crypt", "kind": "hollow_crawler", "pos": Vector2(905, 756), "min_x": 650.0, "max_x": 1110.0},
		{"id": "crawler_depths_1", "kind": "hollow_crawler", "pos": Vector2(825, 1071), "min_x": 520.0, "max_x": 1020.0},
		{"id": "sentinel_depths_1", "kind": "ash_sentinel", "pos": Vector2(1125, 1071), "min_x": 940.0, "max_x": 1380.0},
		{"id": "sentinel_glade_w", "kind": "ash_sentinel", "pos": Vector2(1380, 791), "min_x": 1220.0, "max_x": 1555.0},
		{"id": "wisp_glade_air", "kind": "wisp_reaver", "pos": Vector2(1740, 520), "min_x": 1520.0, "max_x": 1980.0},
		{"id": "crawler_glade_e", "kind": "hollow_crawler", "pos": Vector2(2210, 766), "min_x": 2000.0, "max_x": 2430.0},
		{"id": "wraith_glade", "kind": "root_wraith", "pos": Vector2(2360, 766), "min_x": 2050.0, "max_x": 2440.0},
		{"id": "wisp_canopy_1", "kind": "wisp_reaver", "pos": Vector2(2890, 155), "min_x": 2650.0, "max_x": 3080.0},
		{"id": "sentinel_canopy_1", "kind": "ash_sentinel", "pos": Vector2(3165, 241), "min_x": 3110.0, "max_x": 3260.0},
		{"id": "sentinel_under", "kind": "ash_sentinel", "pos": Vector2(1850, 981), "min_x": 1630.0, "max_x": 1950.0},
		{"id": "wisp_ruins_air", "kind": "wisp_reaver", "pos": Vector2(2760, 480), "min_x": 2560.0, "max_x": 3060.0},
		{"id": "sentinel_ruins_end", "kind": "ash_sentinel", "pos": Vector2(3465, 651), "min_x": 3375.0, "max_x": 3720.0},
		{"id": "wraith_ruins", "kind": "root_wraith", "pos": Vector2(3680, 651), "min_x": 3380.0, "max_x": 3790.0},
		{"id": "acolyte_belfry_w", "kind": "bell_acolyte", "pos": Vector2(5360, 470), "min_x": 5140.0, "max_x": 5600.0},
		{"id": "sentinel_belfry_mid", "kind": "ash_sentinel", "pos": Vector2(5640, 631), "min_x": 5505.0, "max_x": 5765.0},
		{"id": "acolyte_belfry_e", "kind": "bell_acolyte", "pos": Vector2(5880, 470), "min_x": 5680.0, "max_x": 6010.0},
	]

static func get_lights() -> Array[Dictionary]:
	return [
		{"pos": Vector2(340, 695), "radius": 240.0, "color": Color(0.35, 0.88, 1.0, 0.85)},
		{"pos": Vector2(445, 700), "radius": 185.0, "color": Color(1.0, 0.72, 0.35, 0.8)},
		{"pos": Vector2(1085, 695), "radius": 175.0, "color": Color(0.35, 0.88, 1.0, 0.7)},
		{"pos": Vector2(1495, 735), "radius": 220.0, "color": Color(0.4, 0.95, 1.0, 0.95)},
		{"pos": Vector2(1965, 335), "radius": 250.0, "color": Color(0.4, 0.92, 1.0, 0.95)},
		{"pos": Vector2(2795, 460), "radius": 220.0, "color": Color(0.4, 0.92, 1.0, 0.95)},
		{"pos": Vector2(3210, 185), "radius": 240.0, "color": Color(0.55, 1.0, 0.82, 0.95)},
		{"pos": Vector2(3540, 590), "radius": 260.0, "color": Color(0.35, 0.88, 1.0, 0.95)},
		{"pos": Vector2(1790, 925), "radius": 220.0, "color": Color(0.35, 0.88, 1.0, 0.85)},
		{"pos": Vector2(340, 1015), "radius": 240.0, "color": Color(0.35, 0.88, 1.0, 0.9)},
		{"pos": Vector2(4390, 560), "radius": 340.0, "color": Color(0.95, 0.62, 0.35, 0.9)},
		{"pos": Vector2(5120, 590), "radius": 250.0, "color": Color(0.68, 0.72, 1.0, 0.9)},
		{"pos": Vector2(5525, 360), "radius": 240.0, "color": Color(0.75, 0.62, 1.0, 0.9)},
		{"pos": Vector2(6640, 510), "radius": 390.0, "color": Color(0.84, 0.66, 1.0, 0.95)},
	]

static func get_props() -> Array[Dictionary]:
	return [
		{"tex": "lantern", "pos": Vector2(445, 760), "scale": 0.95},
		{"tex": "lantern", "pos": Vector2(1085, 760), "scale": 0.85},
		{"tex": "mushrooms", "pos": Vector2(1265, 620), "scale": 0.72},
		{"tex": "crystal", "pos": Vector2(2060, 390), "scale": 0.72},
		{"tex": "mushrooms", "pos": Vector2(2285, 575), "scale": 0.72},
		{"tex": "lantern", "pos": Vector2(2325, 770), "scale": 0.9},
		{"tex": "lantern", "pos": Vector2(3365, 655), "scale": 0.95},
		{"tex": "lantern", "pos": Vector2(3715, 655), "scale": 0.95},
		{"tex": "crystal", "pos": Vector2(1235, 1075), "scale": 0.72},
		{"tex": "lantern", "pos": Vector2(4040, 655), "scale": 1.05},
		{"tex": "lantern", "pos": Vector2(4735, 655), "scale": 1.05},
		{"tex": "lantern", "pos": Vector2(5740, 635), "scale": 0.9},
		{"tex": "crystal", "pos": Vector2(5900, 345), "scale": 0.72},
		{"tex": "lantern", "pos": Vector2(6215, 655), "scale": 1.05},
		{"tex": "lantern", "pos": Vector2(7055, 655), "scale": 1.05},
	]

static func zone_at(pos: Vector2) -> String:
	for z: Dictionary in get_zones():
		if (z["rect"] as Rect2).has_point(pos):
			return str(z["id"])
	return "crypt"
