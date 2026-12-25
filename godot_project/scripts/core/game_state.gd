extends Node
## Centralized runtime progression state (Autoload: GameState).
## Holds unlocked Metroidvania abilities, equipment, relics, skill tree,
## collected memories, defeated bosses, shortcuts, breakable floors,
## Hollow Knight-style Death Shade recovery, and active Memory Reality Shift.

signal state_changed
signal ability_unlocked(ability_id: String)
signal zone_changed(zone_id: String)
signal memory_shift_changed(active: bool, remaining: float, duration: float)

const BASE_MAX_HP: float = 100.0
const BASE_MAX_ECHO: float = 100.0

var language: String = "pt"
var current_zone: String = "crypt"
var visited_zones: Array[String] = ["crypt"]

var checkpoint_id: String = "shrine_crypt"
var checkpoint_pos: Vector2 = Vector2(340, 756)
var activated_shrines: Array[String] = ["shrine_crypt"]

var unlocked_abilities: Array[String] = []
var owned_weapons: Array[String] = ["blade_ancestral"]
var equipped_weapon: String = "blade_ancestral"
var owned_relics: Array[String] = ["relic_echo_heart"]
var equipped_relics: Array[String] = ["relic_echo_heart"]
var echo_vials: int = 2

var collected_memories: Array[String] = []
var opened_chests: Array[String] = []
var unlocked_shortcuts: Array[String] = []
var broken_floors: Array[String] = []
var defeated_bosses: Array[String] = []
var seen_enemies: Array[String] = []
var total_kills: int = 0
var unlocked_skills: Array[String] = []
var skill_points_spent: int = 0

# Hollow Knight Shade / Echo Recovery on death
var shade_active: bool = false
var shade_pos: Vector2 = Vector2.ZERO
var shade_echo_held: float = 0.0

# Memory Reality Shift (temporarily reveals ethereal bridges)
var _mods_cache: Dictionary = {}
var _mods_dirty: bool = true
var memory_shift_timer: float = 0.0
var memory_shift_duration: float = GameCatalog.BASE_MEMORY_SHIFT_DURATION

func reset_new_game() -> void:
	current_zone = "crypt"
	visited_zones = ["crypt"]
	checkpoint_id = "shrine_crypt"
	checkpoint_pos = Vector2(340, 756)
	activated_shrines = ["shrine_crypt"]
	unlocked_abilities = []
	owned_weapons = ["blade_ancestral"]
	equipped_weapon = "blade_ancestral"
	owned_relics = ["relic_echo_heart"]
	equipped_relics = ["relic_echo_heart"]
	echo_vials = 2
	collected_memories = []
	opened_chests = []
	unlocked_shortcuts = []
	broken_floors = []
	defeated_bosses = []
	seen_enemies = []
	total_kills = 0
	unlocked_skills = []
	skill_points_spent = 0
	shade_active = false
	shade_pos = Vector2.ZERO
	shade_echo_held = 0.0
	memory_shift_timer = 0.0
	state_changed.emit()

func tick(delta: float) -> void:
	if memory_shift_timer > 0.0:
		memory_shift_timer = maxf(0.0, memory_shift_timer - delta)
		memory_shift_changed.emit(memory_shift_timer > 0.0, memory_shift_timer, memory_shift_duration)

func is_memory_shift_active() -> bool:
	return memory_shift_timer > 0.0

func trigger_memory_shift() -> void:
	var mods: Dictionary = get_modifiers()
	memory_shift_duration = GameCatalog.BASE_MEMORY_SHIFT_DURATION * float(mods["memory_duration_mult"])
	memory_shift_timer = memory_shift_duration
	memory_shift_changed.emit(true, memory_shift_timer, memory_shift_duration)

func _ready() -> void:
	state_changed.connect(func() -> void: _mods_dirty = true)

func get_modifiers() -> Dictionary:
	# Cached: called every physics frame by the player; recomputing allocates
	# a fresh Dictionary and walks relics/skills each time.
	if _mods_dirty or _mods_cache.is_empty():
		_mods_cache = GameCatalog.compute_modifiers(equipped_weapon, equipped_relics, unlocked_skills)
		_mods_dirty = false
	return _mods_cache

func get_max_hp() -> float:
	return BASE_MAX_HP + float(get_modifiers()["max_hp_bonus"])

func get_earned_skill_points() -> int:
	return GameCatalog.STARTER_SKILL_POINTS \
		+ int(total_kills / GameCatalog.KILLS_PER_SKILL_POINT) \
		+ collected_memories.size() * GameCatalog.POINTS_PER_MEMORY \
		+ defeated_bosses.size() * GameCatalog.POINTS_PER_BOSS

func get_available_skill_points() -> int:
	return maxi(0, get_earned_skill_points() - skill_points_spent)

func has_ability(ability_id: String) -> bool:
	return ability_id in unlocked_abilities

func unlock_ability(ability_id: String) -> bool:
	if ability_id in unlocked_abilities:
		return false
	unlocked_abilities.append(ability_id)
	ability_unlocked.emit(ability_id)
	state_changed.emit()
	return true

func equip_weapon(weapon_id: String) -> void:
	if weapon_id in owned_weapons:
		equipped_weapon = weapon_id
		state_changed.emit()

func toggle_equip_relic(relic_id: String) -> bool:
	if not (relic_id in owned_relics):
		return false
	if relic_id in equipped_relics:
		equipped_relics.erase(relic_id)
		state_changed.emit()
		return true
	if equipped_relics.size() >= GameCatalog.MAX_EQUIPPED_RELICS:
		equipped_relics.pop_front()
	equipped_relics.append(relic_id)
	state_changed.emit()
	return true

func grant_reward(reward_id: String) -> String:
	var w: Dictionary = GameCatalog.weapon_by_id(reward_id)
	if str(w.get("id", "")) == reward_id:
		if not (reward_id in owned_weapons):
			owned_weapons.append(reward_id)
			equipped_weapon = reward_id
			state_changed.emit()
		return GameCatalog.localized(w, "name", language)
	var r: Dictionary = GameCatalog.relic_by_id(reward_id)
	if not r.is_empty():
		if not (reward_id in owned_relics):
			owned_relics.append(reward_id)
			if equipped_relics.size() < GameCatalog.MAX_EQUIPPED_RELICS:
				equipped_relics.append(reward_id)
			state_changed.emit()
		return GameCatalog.localized(r, "name", language)
	return reward_id

func unlock_skill(node_id: String) -> bool:
	var avail: int = get_available_skill_points()
	if not GameCatalog.can_unlock_skill(node_id, unlocked_skills, avail):
		return false
	var node: Dictionary = GameCatalog.skill_by_id(node_id)
	unlocked_skills.append(node_id)
	skill_points_spent += int(node.get("cost", 1))
	state_changed.emit()
	return true

func record_kill(enemy_kind: String) -> void:
	total_kills += 1
	if not (enemy_kind in seen_enemies):
		seen_enemies.append(enemy_kind)
	state_changed.emit()

func record_zone(zone_id: String) -> void:
	if zone_id == current_zone:
		return
	current_zone = zone_id
	if not (zone_id in visited_zones):
		visited_zones.append(zone_id)
	zone_changed.emit(zone_id)

func get_player_level() -> int:
	return 1 + int(total_kills / 3) + defeated_bosses.size() * 2 + int(collected_memories.size() / 2)

func to_save_dict() -> Dictionary:
	return {
		"version": 2,
		"current_zone": current_zone,
		"visited_zones": visited_zones.duplicate(),
		"checkpoint_id": checkpoint_id,
		"checkpoint_x": checkpoint_pos.x,
		"checkpoint_y": checkpoint_pos.y,
		"activated_shrines": activated_shrines.duplicate(),
		"unlocked_abilities": unlocked_abilities.duplicate(),
		"owned_weapons": owned_weapons.duplicate(),
		"equipped_weapon": equipped_weapon,
		"owned_relics": owned_relics.duplicate(),
		"equipped_relics": equipped_relics.duplicate(),
		"echo_vials": echo_vials,
		"collected_memories": collected_memories.duplicate(),
		"opened_chests": opened_chests.duplicate(),
		"unlocked_shortcuts": unlocked_shortcuts.duplicate(),
		"broken_floors": broken_floors.duplicate(),
		"defeated_bosses": defeated_bosses.duplicate(),
		"seen_enemies": seen_enemies.duplicate(),
		"total_kills": total_kills,
		"unlocked_skills": unlocked_skills.duplicate(),
		"skill_points_spent": skill_points_spent,
		"shade_active": shade_active,
		"shade_x": shade_pos.x,
		"shade_y": shade_pos.y,
		"shade_echo_held": shade_echo_held,
		"fragments": collected_memories.size(),
	}

func load_from_dict(data: Dictionary) -> void:
	if data.is_empty():
		return
	current_zone = str(data.get("current_zone", "crypt"))
	visited_zones = _to_str_array(data.get("visited_zones", ["crypt"]))
	if visited_zones.is_empty():
		visited_zones = ["crypt"]
	checkpoint_id = str(data.get("checkpoint_id", "shrine_crypt"))
	checkpoint_pos = Vector2(float(data.get("checkpoint_x", 340.0)), float(data.get("checkpoint_y", 756.0)))
	activated_shrines = _to_str_array(data.get("activated_shrines", ["shrine_crypt"]))
	unlocked_abilities = _to_str_array(data.get("unlocked_abilities", []))
	owned_weapons = _to_str_array(data.get("owned_weapons", ["blade_ancestral"]))
	if owned_weapons.is_empty():
		owned_weapons = ["blade_ancestral"]
	equipped_weapon = str(data.get("equipped_weapon", "blade_ancestral"))
	owned_relics = _to_str_array(data.get("owned_relics", ["relic_echo_heart"]))
	equipped_relics = _to_str_array(data.get("equipped_relics", ["relic_echo_heart"]))
	echo_vials = int(data.get("echo_vials", 2))
	collected_memories = _to_str_array(data.get("collected_memories", []))
	opened_chests = _to_str_array(data.get("opened_chests", []))
	unlocked_shortcuts = _to_str_array(data.get("unlocked_shortcuts", []))
	broken_floors = _to_str_array(data.get("broken_floors", []))
	defeated_bosses = _to_str_array(data.get("defeated_bosses", []))
	seen_enemies = _to_str_array(data.get("seen_enemies", []))
	total_kills = int(data.get("total_kills", 0))
	unlocked_skills = _to_str_array(data.get("unlocked_skills", []))
	skill_points_spent = int(data.get("skill_points_spent", 0))
	shade_active = bool(data.get("shade_active", false))
	shade_pos = Vector2(float(data.get("shade_x", 0.0)), float(data.get("shade_y", 0.0)))
	shade_echo_held = float(data.get("shade_echo_held", 0.0))
	memory_shift_timer = 0.0
	state_changed.emit()

func _to_str_array(raw: Variant) -> Array[String]:
	var out: Array[String] = []
	if raw is Array:
		for item: Variant in raw:
			out.append(str(item))
	return out
