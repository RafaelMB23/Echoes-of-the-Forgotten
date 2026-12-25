extends Node2D
## Complete 9-zone Metroidvania World Controller (replaces the old vertical slice).
## Orchestrates biome parallax, platforms, one-way ledges, climbable walls,
## breakable cracked floor, ability-sealed gates, shortcut levers, ethereal
## Memory-Shift bridges, Shrines/Benches, Ability Altars, Relic Chests,
## Memory Fragments, all 5 enemy types, both multi-phase Bosses,
## Hollow Knight Death Shade recovery, camera shake/lookahead, and overlays.

var player: Warden
var camera: Camera2D
var hud: Hud
var touch: TouchControls
var boss_guardian: RootboundGuardian
var boss_bellkeeper: HollowBellkeeper

var _modal_layer: CanvasLayer
var _pause_layer: CanvasLayer
var _options: OptionsPanel
var _ambient_tint: CanvasModulate
var _biome_bg: TextureRect
var _bg_layer: CanvasLayer
var _memory_bridges: Array[Node2D] = []
var _ability_doors: Array[Dictionary] = []
var _shortcut_doors: Dictionary = {}
var _breakable_floors: Dictionary = {}
var _interact_nodes: Array[Dictionary] = []
var _shade_node: Area2D = null
var _shake_intensity: float = 0.0
var _shake_timer: float = 0.0
var _current_biome_tex: String = ""
var _last_zone: String = ""

func _ready() -> void:
	AudioManager.start_ambient("ambient_woods")
	_build_biome_parallax()
	_build_world_geometry()
	_build_props_and_lights()
	_build_interactables()
	_build_atmosphere()
	_build_player_and_camera()
	_spawn_enemies()
	_build_bosses()
	_build_ui_layers()
	_refresh_world_gates()
	_refresh_memory_bridges(false)
	_refresh_shade()

	var start_zone: String = WorldData.zone_at(player.global_position)
	_last_zone = start_zone
	GameState.record_zone(start_zone)
	hud.show_zone(start_zone)
	_update_biome_backdrop(start_zone)

	if "--echoes-test" in OS.get_cmdline_user_args():
		_run_self_test()

func _process(delta: float) -> void:
	GameState.tick(delta)
	_refresh_memory_bridges(GameState.is_memory_shift_active())
	if player != null:
		var z: String = WorldData.zone_at(player.global_position)
		if z != _last_zone:
			_last_zone = z
			GameState.record_zone(z)
			hud.show_zone(z)
			_update_biome_backdrop(z)
		_check_boss_triggers()
		_update_interact_prompt()
		if camera != null:
			# Lookahead follows facing + velocity; vertical lead when falling fast.
			var look_x: float = float(player.facing) * 92.0 + clampf(player.velocity.x * 0.16, -58.0, 58.0)
			var look_y: float = -96.0 + clampf(player.velocity.y * 0.10, -34.0, 72.0)
			var target_pos: Vector2 = player.global_position + Vector2(look_x, look_y)
			var blend: float = 1.0 - exp(-6.0 * delta)
			camera.global_position = camera.global_position.lerp(target_pos, blend)
			if _shake_timer > 0.0:
				_shake_timer -= delta
				var decay: float = clampf(_shake_timer / 0.20, 0.0, 1.0)
				var amp: float = _shake_intensity * decay * decay
				camera.offset = Vector2(randf_range(-amp, amp), randf_range(-amp, amp))
				if _shake_timer <= 0.0:
					_shake_intensity = 0.0
			else:
				camera.offset = camera.offset.lerp(Vector2.ZERO, 1.0 - exp(-18.0 * delta))

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		var k: int = (event as InputEventKey).physical_keycode
		if k in [KEY_ESCAPE, KEY_P]:
			if _modal_layer.get_child_count() > 0:
				_close_modal()
			else:
				_toggle_pause()
		elif k == KEY_M:
			_open_map()
		elif k == KEY_I:
			_open_inventory()
		elif k == KEY_T:
			_open_skills()
		elif k == KEY_B:
			_open_codex()

func _trigger_shake(intensity: float, duration: float) -> void:
	if not bool(SaveManager.settings.get("screen_shake", true)):
		return
	_shake_intensity = maxf(_shake_intensity, intensity)
	_shake_timer = maxf(_shake_timer, duration)

# ---------- Parallax & Atmosphere ----------

func _build_biome_parallax() -> void:
	_bg_layer = CanvasLayer.new()
	_bg_layer.layer = -10
	add_child(_bg_layer)
	_biome_bg = UiTheme.background("res://assets/environments/forest_far.jpg")
	_biome_bg.modulate = Color(0.55, 0.65, 0.82)
	_bg_layer.add_child(_biome_bg)

	var pbg := ParallaxBackground.new()
	add_child(pbg)
	for info: Array in [
		["res://assets/environments/forest_mid.jpg", Vector2(0.28, 0.12), Color(0.45, 0.56, 0.72, 0.35), 1400.0],
	]:
		var pl := ParallaxLayer.new()
		pl.motion_scale = info[1]
		pl.motion_mirroring = Vector2(info[3], 0)
		var sp := Sprite2D.new()
		if ResourceLoader.exists(str(info[0])):
			sp.texture = load(str(info[0]))
		sp.centered = false
		sp.modulate = info[2]
		sp.scale = Vector2(1.05, 1.05)
		sp.position = Vector2(-120, -60)
		pl.add_child(sp)
		pbg.add_child(pl)

	# Foreground silhouette layer: dark branches/rocks drifting faster than the
	# world sells depth (classic hand-painted metroidvania framing).
	var fg := ParallaxBackground.new()
	fg.layer = 6
	add_child(fg)
	var fg_layer := ParallaxLayer.new()
	fg_layer.motion_scale = Vector2(1.22, 0.0)  # y anchored: silhouettes frame top/bottom, never cover gameplay
	fg_layer.motion_mirroring = Vector2(1600, 0)
	fg.add_child(fg_layer)
	var rng := RandomNumberGenerator.new()
	rng.seed = 90210
	for i: int in range(14):
		var rock := Polygon2D.new()
		var bx: float = float(i) * 118.0 + rng.randf_range(-24.0, 24.0)
		var bh: float = rng.randf_range(34.0, 84.0)
		rock.polygon = PackedVector2Array([
			Vector2(bx - 70, 760), Vector2(bx - 26, 760 - bh),
			Vector2(bx + 8, 760 - bh * 0.72), Vector2(bx + 58, 760)])
		rock.color = Color(0.008, 0.014, 0.035, 0.72)
		fg_layer.add_child(rock)
	for i: int in range(9):
		var branch := Polygon2D.new()
		var bx2: float = float(i) * 185.0 + rng.randf_range(-30.0, 30.0)
		branch.polygon = PackedVector2Array([
			Vector2(bx2 - 90, -30), Vector2(bx2 + 120, -30),
			Vector2(bx2 + 30, rng.randf_range(38.0, 96.0)),
			Vector2(bx2 - 18, rng.randf_range(20.0, 54.0))])
		branch.color = Color(0.008, 0.014, 0.035, 0.80)
		fg_layer.add_child(branch)

func _update_biome_backdrop(zone_id: String) -> void:
	var path: String = "res://assets/environments/forest_far.jpg"
	match zone_id:
		"crypt", "crypt_underground", "undercrypt":
			path = "res://assets/environments/biome_crypt.jpg"
		"ruins", "boss_sanctum":
			path = "res://assets/environments/biome_ruins_sanctum.jpg"
		"sunken_belfry", "belfry_arena":
			path = "res://assets/environments/biome_sunken_belfry.jpg"
		"high_canopy":
			path = "res://assets/environments/stage_far_woods.jpg"
	if path != _current_biome_tex and ResourceLoader.exists(path):
		_current_biome_tex = path
		var new_tex: Texture2D = load(path)
		var tw: Tween = create_tween()
		tw.tween_property(_biome_bg, "modulate:a", 0.25, 0.45)
		tw.tween_callback(func() -> void: _biome_bg.texture = new_tex)
		tw.tween_property(_biome_bg, "modulate:a", 1.0, 0.65)

func _build_atmosphere() -> void:
	_ambient_tint = CanvasModulate.new()
	_ambient_tint.color = Color(0.84, 0.88, 0.96) if bool(SaveManager.settings.get("night_mode", true)) else Color.WHITE
	add_child(_ambient_tint)

	# Ambient floating spores across the world
	var spores := GPUParticles2D.new()
	var pm := ParticleProcessMaterial.new()
	pm.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	pm.emission_box_extents = Vector3(WorldData.WORLD_WIDTH * 0.5, 580, 0)
	pm.direction = Vector3(0.3, -1.0, 0)
	pm.spread = 40.0
	pm.initial_velocity_min = 10.0
	pm.initial_velocity_max = 32.0
	pm.gravity = Vector3(0, -4, 0)
	pm.scale_min = 2.0
	pm.scale_max = 4.5
	pm.color = Color(0.45, 0.90, 1.0, 0.42)
	spores.process_material = pm
	spores.amount = 140
	spores.lifetime = 8.0
	spores.position = Vector2(WorldData.WORLD_WIDTH * 0.5, 560)
	add_child(spores)

	# Drifting fog bands + vignette (screen-space, cheap gradient textures).
	var fog_layer := CanvasLayer.new()
	fog_layer.layer = 5
	add_child(fog_layer)
	for band: Array in [[0.62, 0.10], [0.82, 0.16]]:
		var grad := Gradient.new()
		grad.set_color(0, Color(0.55, 0.72, 0.95, 0.0))
		grad.set_color(1, Color(0.55, 0.72, 0.95, float(band[1])))
		var gtex := GradientTexture2D.new()
		gtex.gradient = grad
		gtex.fill = GradientTexture2D.FILL_LINEAR
		gtex.fill_from = Vector2(0.5, 0.0)
		gtex.fill_to = Vector2(0.5, 1.0)
		gtex.width = 64
		gtex.height = 256
		var fog := TextureRect.new()
		fog.texture = gtex
		fog.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		fog.stretch_mode = TextureRect.STRETCH_SCALE
		fog.set_anchors_preset(Control.PRESET_FULL_RECT)
		fog.anchor_top = float(band[0])
		fog.mouse_filter = Control.MOUSE_FILTER_IGNORE
		fog_layer.add_child(fog)
	var vgrad := Gradient.new()
	vgrad.set_color(0, Color(0, 0, 0, 0.0))
	vgrad.set_color(1, Color(0.004, 0.008, 0.025, 0.52))
	var vtex := GradientTexture2D.new()
	vtex.gradient = vgrad
	vtex.fill = GradientTexture2D.FILL_RADIAL
	vtex.fill_from = Vector2(0.5, 0.46)
	vtex.fill_to = Vector2(0.98, 0.46)
	vtex.width = 512
	vtex.height = 288
	var vignette := TextureRect.new()
	vignette.texture = vtex
	vignette.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	vignette.stretch_mode = TextureRect.STRETCH_SCALE
	vignette.set_anchors_preset(Control.PRESET_FULL_RECT)
	vignette.mouse_filter = Control.MOUSE_FILTER_IGNORE
	fog_layer.add_child(vignette)

# ---------- World Geometry ----------

func _build_world_geometry() -> void:
	for p: Dictionary in WorldData.get_platforms():
		var pid: String = str(p["id"])
		var rect: Rect2 = p["rect"]
		var mat: String = str(p.get("mat", "crypt"))
		var one_way: bool = bool(p.get("one_way", false))
		var memory_only: bool = bool(p.get("memory_only", false))
		var breakable: bool = bool(p.get("breakable", false))
		var req_ab: String = str(p.get("req_ability", ""))
		var is_shortcut: bool = bool(p.get("shortcut", false))

		var body := StaticBody2D.new()
		body.name = pid
		body.collision_layer = 64 if breakable else 1
		body.collision_mask = 0
		if breakable:
			body.add_to_group("breakable_floor")
		var col := CollisionShape2D.new()
		var shape := RectangleShape2D.new()
		shape.size = rect.size
		col.shape = shape
		col.position = rect.position + rect.size * 0.5
		col.one_way_collision = one_way
		col.one_way_collision_margin = 10.0
		body.add_child(col)

		var visual := Polygon2D.new()
		visual.polygon = PackedVector2Array([
			rect.position,
			Vector2(rect.end.x, rect.position.y),
			rect.end,
			Vector2(rect.position.x, rect.end.y),
		])
		visual.color = _material_color(mat, breakable, req_ab != "" or is_shortcut)
		body.add_child(visual)

		# Top highlight ledge trim (clear Hollow Knight visual readability!)
		if not is_shortcut and req_ab == "":
			var trim := Polygon2D.new()
			trim.polygon = PackedVector2Array([
				rect.position,
				Vector2(rect.end.x, rect.position.y),
				Vector2(rect.end.x, rect.position.y + 6.0),
				Vector2(rect.position.x, rect.position.y + 6.0),
			])
			trim.color = Color(0.45, 0.92, 1.0, 0.78) if memory_only else (
				Color(0.32, 0.62, 0.42, 0.92) if bool(p.get("moss", false)) else Color(0.46, 0.52, 0.66, 0.75)
			)
			body.add_child(trim)

		if bool(p.get("climbable", false)):
			var mark := Line2D.new()
			mark.add_point(Vector2(rect.position.x + rect.size.x * 0.5, rect.position.y + 12))
			mark.add_point(Vector2(rect.position.x + rect.size.x * 0.5, rect.end.y - 12))
			mark.width = 4.0
			mark.default_color = Color(0.55, 0.95, 0.72, 0.65)
			body.add_child(mark)

		if breakable:
			var crack := Line2D.new()
			crack.add_point(rect.position + Vector2(20, 4))
			crack.add_point(rect.position + Vector2(58, 22))
			crack.add_point(rect.position + Vector2(96, 8))
			crack.add_point(rect.position + Vector2(124, 34))
			crack.width = 3.0
			crack.default_color = Color(1.0, 0.78, 0.35, 0.92)
			body.add_child(crack)
			var bscript := GDScript.new()
			bscript.source_code = "extends StaticBody2D\nvar floor_id: String = \"\"\nfunc shatter() -> void:\n\tif not (floor_id in GameState.broken_floors):\n\t\tGameState.broken_floors.append(floor_id)\n\tAudioManager.play(\"break_floor\", 3.0)\n\tqueue_free()\n"
			bscript.reload()
			body.set_script(bscript)
			body.set("floor_id", pid)
			_breakable_floors[pid] = body

		add_child(body)
		if memory_only:
			_memory_bridges.append(body)
		if req_ab != "":
			_ability_doors.append({"node": body, "req": req_ab})
		if is_shortcut:
			_shortcut_doors[pid] = body

func _material_color(mat: String, breakable: bool, is_gate: bool) -> Color:
	if breakable:
		return Color(0.32, 0.24, 0.18, 0.96)
	if is_gate:
		return Color(0.18, 0.22, 0.34, 0.95)
	match mat:
		"moss":
			return Color(0.12, 0.18, 0.15, 0.96)
		"root":
			return Color(0.20, 0.14, 0.10, 0.96)
		"bridge":
			return Color(0.22, 0.20, 0.24, 0.94)
		"belfry":
			return Color(0.14, 0.13, 0.22, 0.96)
		"ethereal":
			return Color(0.25, 0.78, 0.95, 0.48)
		_:
			return Color(0.11, 0.13, 0.20, 0.96)

func _build_props_and_lights() -> void:
	for pr: Dictionary in WorldData.get_props():
		var path: String = "res://assets/props/" + str(pr["tex"]) + ".png"
		if not ResourceLoader.exists(path):
			continue
		var sp := Sprite2D.new()
		sp.texture = load(path)
		var sc: float = float(pr.get("scale", 1.0))
		sp.scale = Vector2(sc, sc)
		var p: Vector2 = pr["pos"]
		sp.position = Vector2(p.x, p.y - sp.texture.get_height() * sc * 0.48)
		sp.z_index = -1
		add_child(sp)

	for linfo: Dictionary in WorldData.get_lights():
		var light := PointLight2D.new()
		var grad := Gradient.new()
		var col: Color = linfo["color"]
		grad.set_color(0, col)
		grad.set_color(1, Color(col.r, col.g, col.b, 0.0))
		var tex := GradientTexture2D.new()
		tex.gradient = grad
		tex.fill = GradientTexture2D.FILL_RADIAL
		tex.fill_from = Vector2(0.5, 0.5)
		tex.fill_to = Vector2(1.0, 0.5)
		var r: float = float(linfo["radius"])
		tex.width = int(r)
		tex.height = int(r)
		light.texture = tex
		light.position = linfo["pos"]
		light.energy = 0.85
		add_child(light)

# ---------- Interactables (Shrines, Altars, Memories, Chests, Levers) ----------

func _build_interactables() -> void:
	for item: Dictionary in WorldData.get_interactables():
		var id: String = str(item["id"])
		var itype: String = str(item["type"])
		var pos: Vector2 = item["pos"]
		var node := Node2D.new()
		node.position = pos

		var visual: Node2D
		match itype:
			"shrine":
				var sp := Polygon2D.new()
				sp.polygon = PackedVector2Array([Vector2(-24, 0), Vector2(-14, -54), Vector2(0, -76), Vector2(14, -54), Vector2(24, 0)])
				sp.color = UiTheme.CYAN if id in GameState.activated_shrines else Color(0.45, 0.52, 0.65)
				visual = sp
			"altar":
				var sp := Sprite2D.new()
				var ab: String = str(item["reward"])
				var ipath: String = str(GameCatalog.ABILITIES.get(ab, {}).get("icon", ""))
				if ResourceLoader.exists(ipath):
					sp.texture = load(ipath)
				sp.scale = Vector2(0.65, 0.65)
				sp.position = Vector2(0, -48)
				sp.visible = not GameState.has_ability(ab)
				var tw: Tween = sp.create_tween().set_loops()
				tw.tween_property(sp, "position:y", -58.0, 1.0).set_trans(Tween.TRANS_SINE)
				tw.tween_property(sp, "position:y", -40.0, 1.0).set_trans(Tween.TRANS_SINE)
				visual = sp
			"memory":
				var sp := Sprite2D.new()
				if ResourceLoader.exists("res://assets/props/collection_crystal.png"):
					sp.texture = load("res://assets/props/collection_crystal.png")
				sp.scale = Vector2(0.75, 0.75)
				sp.position = Vector2(0, -48)
				sp.visible = not (id in GameState.collected_memories)
				var tw: Tween = sp.create_tween().set_loops()
				tw.tween_property(sp, "position:y", -58.0, 1.1).set_trans(Tween.TRANS_SINE)
				tw.tween_property(sp, "position:y", -38.0, 1.1).set_trans(Tween.TRANS_SINE)
				visual = sp
			"chest":
				var sp := Sprite2D.new()
				if ResourceLoader.exists("res://assets/props/chest.png"):
					sp.texture = load("res://assets/props/chest.png")
				sp.scale = Vector2(0.78, 0.78)
				sp.position = Vector2(0, -24)
				sp.modulate = Color(0.5, 0.5, 0.55) if id in GameState.opened_chests else Color.WHITE
				visual = sp
			_:
				var sp := Polygon2D.new()
				sp.polygon = PackedVector2Array([Vector2(-8, 0), Vector2(-6, -42), Vector2(6, -42), Vector2(8, 0)])
				sp.color = UiTheme.EMERALD if id in GameState.unlocked_shortcuts else UiTheme.GOLD
				visual = sp

		node.add_child(visual)
		add_child(node)
		var rec: Dictionary = item.duplicate(true)
		rec["node"] = node
		rec["visual"] = visual
		_interact_nodes.append(rec)

func _update_interact_prompt() -> void:
	var nearest: Dictionary = _find_nearest_interactable()
	if nearest.is_empty():
		hud.set_interact_prompt("")
		return
	var itype: String = str(nearest["type"])
	var pt: bool = GameState.language == "pt"
	match itype:
		"shrine":
			hud.set_interact_prompt("[F] Descansar no Santuário" if pt else "[F] Rest at Shrine")
		"altar":
			hud.set_interact_prompt("[F] Absorver Habilidade" if pt else "[F] Absorb Ability")
		"memory":
			hud.set_interact_prompt("[F] Coletar Memória" if pt else "[F] Claim Memory")
		"chest":
			hud.set_interact_prompt("[F] Abrir Baú" if pt else "[F] Open Chest")
		"lever":
			hud.set_interact_prompt("[F] Ativar Atalho" if pt else "[F] Unlock Shortcut")

func _find_nearest_interactable() -> Dictionary:
	if player == null:
		return {}
	for rec: Dictionary in _interact_nodes:
		var id: String = str(rec["id"])
		var itype: String = str(rec["type"])
		if itype == "altar" and GameState.has_ability(str(rec["reward"])):
			continue
		if itype == "memory" and id in GameState.collected_memories:
			continue
		if itype == "chest" and id in GameState.opened_chests:
			continue
		if itype == "lever" and id in GameState.unlocked_shortcuts:
			continue
		var pos: Vector2 = rec["pos"]
		if player.global_position.distance_to(pos) < 88.0:
			return rec
	return {}

func _on_interact_requested() -> void:
	var rec: Dictionary = _find_nearest_interactable()
	if rec.is_empty():
		return
	var id: String = str(rec["id"])
	var itype: String = str(rec["type"])
	var vis: Node2D = rec["visual"]
	var pt: bool = GameState.language == "pt"
	match itype:
		"shrine":
			if not (id in GameState.activated_shrines):
				GameState.activated_shrines.append(id)
			GameState.checkpoint_id = id
			GameState.checkpoint_pos = (rec["pos"] as Vector2) + Vector2(0, -4)
			player.spawn_point = GameState.checkpoint_pos
			player.health.reset_health()
			player.energy = Warden.MAX_ENERGY
			player.energy_changed.emit(player.energy, Warden.MAX_ENERGY)
			GameState.echo_vials = maxi(GameState.echo_vials, 2)
			if vis is Polygon2D:
				(vis as Polygon2D).color = UiTheme.CYAN
			SaveManager.save_game_state()
			AudioManager.play("shrine")
			hud.show_message("✦ Santuário ativado — Vida, Eco e Progresso salvos!" if pt else "✦ Shrine rested — Health, Echo & Progress saved!", 3.2)
		"altar":
			var ab: String = str(rec["reward"])
			if GameState.unlock_ability(ab):
				vis.visible = false
				AudioManager.play("unlock", 2.0)
				_refresh_world_gates()
				SaveManager.save_game_state()
				_show_modal(GameOverlays.build_ability_unlock(ab, _close_modal))
		"memory":
			if not (id in GameState.collected_memories):
				GameState.collected_memories.append(id)
			vis.visible = false
			GameState.trigger_memory_shift()
			AudioManager.play("pickup", 2.0)
			SaveManager.save_game_state()
			var mem: Dictionary = GameCatalog.memory_by_id(id)
			var mname: String = GameCatalog.localized(mem, "title", GameState.language)
			hud.show_message(("✦ %s — Pontes de Eco reveladas! (+1 PT)" if pt else "✦ %s — Echo Bridges revealed! (+1 SP)") % mname, 4.2)
		"chest":
			if not (id in GameState.opened_chests):
				GameState.opened_chests.append(id)
			var rname: String = GameState.grant_reward(str(rec["reward"]))
			vis.modulate = Color(0.5, 0.5, 0.55)
			AudioManager.play("unlock")
			SaveManager.save_game_state()
			hud.show_message(("✦ Obtido: %s" if pt else "✦ Obtained: %s") % rname, 3.6)
		"lever":
			if not (id in GameState.unlocked_shortcuts):
				GameState.unlocked_shortcuts.append(id)
			if vis is Polygon2D:
				(vis as Polygon2D).color = UiTheme.EMERALD
			var target_door: String = str(rec.get("target", ""))
			if _shortcut_doors.has(target_door):
				_shortcut_doors[target_door].queue_free()
				_shortcut_doors.erase(target_door)
			AudioManager.play("break_floor", -2.0)
			SaveManager.save_game_state()
			hud.show_message("✦ Atalho permanente destrancado!" if pt else "✦ Permanent shortcut unlocked!", 3.2)

func _refresh_world_gates() -> void:
	for rec: Dictionary in _ability_doors:
		var node: StaticBody2D = rec["node"]
		var req: String = str(rec["req"])
		if is_instance_valid(node):
			var open: bool = GameState.has_ability(req)
			node.visible = not open
			node.set_deferred("collision_layer", 0 if open else 1)
	for pid: String in GameState.broken_floors:
		if _breakable_floors.has(pid) and is_instance_valid(_breakable_floors[pid]):
			_breakable_floors[pid].queue_free()
	for rec: Dictionary in _interact_nodes:
		if str(rec["type"]) == "lever" and str(rec["id"]) in GameState.unlocked_shortcuts:
			var tdoor: String = str(rec.get("target", ""))
			if _shortcut_doors.has(tdoor) and is_instance_valid(_shortcut_doors[tdoor]):
				_shortcut_doors[tdoor].queue_free()

func _refresh_memory_bridges(active: bool) -> void:
	for b: Node2D in _memory_bridges:
		if is_instance_valid(b):
			b.visible = active
			b.set_deferred("collision_layer", 1 if active else 0)

# ---------- Death Shade (Hollow Knight Soul Recovery) ----------

func _refresh_shade() -> void:
	if _shade_node != null and is_instance_valid(_shade_node):
		_shade_node.queue_free()
		_shade_node = null
	if not GameState.shade_active:
		return
	var area := Area2D.new()
	area.collision_layer = 0
	area.collision_mask = 2
	area.global_position = GameState.shade_pos + Vector2(0, -48)
	var sp := Sprite2D.new()
	if ResourceLoader.exists("res://assets/effects/soul_flame.png"):
		sp.texture = load("res://assets/effects/soul_flame.png")
	sp.modulate = Color(0.25, 0.92, 1.0, 0.92)
	area.add_child(sp)
	var col := CollisionShape2D.new()
	var c := CircleShape2D.new()
	c.radius = 48.0
	col.shape = c
	area.add_child(col)
	area.body_entered.connect(func(body: Node) -> void:
		if body == player:
			player.gain_echo(GameState.shade_echo_held)
			GameState.shade_active = false
			GameState.shade_echo_held = 0.0
			AudioManager.play("heal")
			SaveManager.save_game_state()
			FloatingText.spawn(self, player.global_position + Vector2(0, -110), "ECO RECUPERADO!" if GameState.language == "pt" else "ECHO RECLAIMED!", UiTheme.CYAN, 22)
			area.queue_free()
			_shade_node = null)
	var tw: Tween = sp.create_tween().set_loops()
	tw.tween_property(sp, "position:y", -12.0, 0.9).set_trans(Tween.TRANS_SINE)
	tw.tween_property(sp, "position:y", 12.0, 0.9).set_trans(Tween.TRANS_SINE)
	add_child(area)
	_shade_node = area

# ---------- Player, Camera, Enemies, Bosses ----------

func _build_player_and_camera() -> void:
	player = Warden.new()
	player.global_position = GameState.checkpoint_pos if SaveManager.has_save() else WorldData.SPAWN_POS
	player.spawn_point = player.global_position
	player.camera_shake.connect(_trigger_shake)
	player.interact_requested.connect(_on_interact_requested)
	player.died_at.connect(_on_player_died)
	add_child(player)

	camera = Camera2D.new()
	camera.global_position = player.global_position + Vector2(0, -96)
	camera.limit_left = 0
	camera.limit_right = int(WorldData.WORLD_WIDTH)
	camera.limit_top = 0
	camera.limit_bottom = int(WorldData.WORLD_HEIGHT)
	camera.position_smoothing_enabled = true
	camera.position_smoothing_speed = 6.0
	add_child(camera)
	camera.make_current()

func _spawn_enemies() -> void:
	for s: Dictionary in WorldData.get_enemy_spawns():
		var e := EnemyBase.new()
		e.configure(str(s["kind"]), float(s["min_x"]), float(s["max_x"]))
		e.global_position = s["pos"]
		e.target = player
		add_child(e)

func _build_bosses() -> void:
	boss_guardian = RootboundGuardian.new()
	boss_guardian.global_position = Vector2(4520, 655)
	boss_guardian.target = player
	boss_guardian.awakened.connect(hud_boss_show)
	boss_guardian.hp_changed.connect(hud_boss_update)
	boss_guardian.defeated.connect(_on_boss_defeated)
	boss_guardian.camera_shake.connect(_trigger_shake)
	add_child(boss_guardian)

	boss_bellkeeper = HollowBellkeeper.new()
	boss_bellkeeper.global_position = Vector2(6760, 500)
	boss_bellkeeper.target = player
	boss_bellkeeper.awakened.connect(hud_boss_show)
	boss_bellkeeper.hp_changed.connect(hud_boss_update)
	boss_bellkeeper.defeated.connect(_on_boss_defeated)
	boss_bellkeeper.camera_shake.connect(_trigger_shake)
	add_child(boss_bellkeeper)

func hud_boss_show(bname: String, max_hp: float) -> void:
	if hud != null:
		hud.show_boss_bar(bname, max_hp)

func hud_boss_update(cur: float, max_hp: float, phase: int) -> void:
	if hud != null:
		hud.update_boss_bar(cur, max_hp, phase)

func _check_boss_triggers() -> void:
	if boss_guardian != null and boss_guardian.state == RootboundGuardian.State.DORMANT:
		if player.global_position.x > 4060.0 and player.global_position.x < 4880.0:
			boss_guardian.awaken()
	if boss_bellkeeper != null and boss_bellkeeper.state == HollowBellkeeper.State.DORMANT:
		if player.global_position.x > 6220.0 and player.global_position.x < 7100.0:
			boss_bellkeeper.awaken()

func _on_boss_defeated(boss_id: String) -> void:
	hud.hide_boss_bar()
	var pt: bool = GameState.language == "pt"
	var btitle: String = ""
	var reward_desc: String = ""
	if boss_id == RootboundGuardian.BOSS_ID:
		btitle = "O Guardião das Raízes" if pt else "The Rootbound Guardian"
		GameState.unlock_ability("wall_climb")
		GameState.grant_reward("relic_guardian_crown")
		if not ("memory_rootbound_guardian" in GameState.collected_memories):
			GameState.collected_memories.append("memory_rootbound_guardian")
		_refresh_world_gates()
		reward_desc = "Desbloqueado: Garras de Raiz (Escalada), Coroa das Raízes e +2 PT!" if pt else "Unlocked: Rootbound Claws (Wall Climb), Rootbound Crown & +2 SP!"
	else:
		btitle = "O Sineiro Oco" if pt else "The Hollow Bellkeeper"
		GameState.grant_reward("relic_belfry_heart")
		reward_desc = "Desbloqueado: Coração do Campanário e +2 PT!" if pt else "Unlocked: Belfry Heart & +2 SP!"
	SaveManager.save_game_state()
	_show_modal(GameOverlays.build_boss_victory(btitle, reward_desc, _close_modal))

func _on_player_died(_pos: Vector2) -> void:
	hud.hide_boss_bar()
	_refresh_shade()
	SaveManager.save_game_state()
	_show_modal(GameOverlays.build_death(
		func() -> void:
			_close_modal()
			player.respawn_at_checkpoint(),
		func() -> void:
			get_tree().paused = false
			get_tree().change_scene_to_file("res://scenes/main/main_menu.tscn")
	))

# ---------- UI & Overlays ----------

func _build_ui_layers() -> void:
	hud = Hud.new()
	hud.open_map_requested.connect(_open_map)
	hud.open_inventory_requested.connect(_open_inventory)
	hud.open_skills_requested.connect(_open_skills)
	hud.open_codex_requested.connect(_open_codex)
	hud.pause_requested.connect(_toggle_pause)
	add_child(hud)
	player.health_changed.connect(hud.set_health)
	player.energy_changed.connect(hud.set_energy)
	hud.set_health(player.health.current_health, player.health.max_health)
	hud.set_energy(player.energy, Warden.MAX_ENERGY)

	touch = TouchControls.new()
	touch.player = player
	add_child(touch)

	_modal_layer = CanvasLayer.new()
	_modal_layer.layer = 18
	_modal_layer.process_mode = Node.PROCESS_MODE_ALWAYS
	add_child(_modal_layer)

	_build_pause()

func _show_modal(control: Control) -> void:
	_close_modal()
	get_tree().paused = true
	_modal_layer.add_child(control)

func _close_modal() -> void:
	for c: Node in _modal_layer.get_children():
		c.queue_free()
	if not _pause_layer.visible:
		get_tree().paused = false

func _open_map() -> void:
	AudioManager.play("ui")
	_show_modal(GameOverlays.build_world_map(player.global_position, _close_modal))

func _open_inventory() -> void:
	AudioManager.play("ui")
	_show_modal(GameOverlays.build_inventory(_close_modal, _use_echo_vial))

func _open_skills() -> void:
	AudioManager.play("ui")
	_show_modal(GameOverlays.build_skill_tree(_close_modal))

func _open_codex() -> void:
	AudioManager.play("ui")
	_show_modal(GameOverlays.build_codex(_close_modal))

func _use_echo_vial() -> void:
	if GameState.echo_vials <= 0:
		return
	GameState.echo_vials -= 1
	player.health.heal(40.0)
	player.gain_echo(50.0)
	AudioManager.play("heal")
	FloatingText.spawn(self, player.global_position + Vector2(0, -110), "+40 HP / +50 ECO", UiTheme.EMERALD, 20)

func _build_pause() -> void:
	_pause_layer = CanvasLayer.new()
	_pause_layer.layer = 20
	_pause_layer.visible = false
	_pause_layer.process_mode = Node.PROCESS_MODE_ALWAYS
	add_child(_pause_layer)
	_pause_layer.add_child(GameOverlays.make_backdrop())
	var panel := PanelContainer.new()
	panel.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD, UiTheme.PANEL, 12, 24))
	panel.set_anchors_preset(Control.PRESET_CENTER)
	panel.offset_left = -180
	panel.offset_top = -220
	panel.offset_right = 180
	panel.offset_bottom = 220
	_pause_layer.add_child(panel)
	var box := VBoxContainer.new()
	box.add_theme_constant_override("separation", 12)
	panel.add_child(box)
	var title := UiTheme.make_title("❚❚  PAUSA", 28, UiTheme.GOLD)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	box.add_child(title)
	var resume := UiTheme.make_button("Continuar", 20, Vector2(300, 48))
	resume.pressed.connect(_toggle_pause)
	box.add_child(resume)
	var save_btn := UiTheme.make_button("Salvar Progresso", 20, Vector2(300, 48))
	save_btn.pressed.connect(func() -> void:
		SaveManager.save_game_state()
		hud.show_message("✦ Progresso salvo!", 2.5))
	box.add_child(save_btn)
	var opt_btn := UiTheme.make_button("Configurações", 20, Vector2(300, 48))
	opt_btn.pressed.connect(func() -> void: _options.visible = true)
	box.add_child(opt_btn)
	var menu_btn := UiTheme.make_button("Menu Principal", 20, Vector2(300, 48))
	menu_btn.pressed.connect(func() -> void:
		get_tree().paused = false
		get_tree().change_scene_to_file("res://scenes/main/main_menu.tscn"))
	box.add_child(menu_btn)

	_options = OptionsPanel.new()
	_options.set_anchors_preset(Control.PRESET_CENTER)
	_options.offset_left = -380
	_options.offset_top = -250
	_options.offset_right = 380
	_options.offset_bottom = 250
	_options.visible = false
	_options.settings_applied.connect(func() -> void:
		if touch != null:
			touch.apply_opacity()
		_ambient_tint.color = Color(0.84, 0.88, 0.96) if bool(SaveManager.settings.get("night_mode", true)) else Color.WHITE)
	_options.closed.connect(func() -> void: _options.visible = false)
	_pause_layer.add_child(_options)

func _toggle_pause() -> void:
	var paused: bool = not get_tree().paused
	get_tree().paused = paused
	_pause_layer.visible = paused
	if not paused:
		_options.visible = false

# ---------- Automated Headless Self-Test (CI + Local Verification) ----------

func _run_self_test() -> void:
	player.test_mode = true
	player.global_position = Vector2(220, 756)
	player.velocity = Vector2.ZERO
	await get_tree().create_timer(0.4).timeout

	# 1. Horizontal movement
	var start_x: float = player.global_position.x
	player._test_axis = 1.0
	await get_tree().create_timer(0.55).timeout
	var moved: float = player.global_position.x - start_x
	player._test_axis = 0.0

	# 2. Jump + Double Jump
	var ground_y: float = player.global_position.y
	GameState.unlock_ability("double_jump")
	player.press_jump()
	await get_tree().create_timer(0.28).timeout
	var jump_rise: float = ground_y - player.global_position.y
	player.press_jump()
	await get_tree().create_timer(0.18).timeout
	var dbl_ok: bool = player.global_position.y < ground_y - 40.0
	player.release_jump()
	await get_tree().create_timer(0.7).timeout

	# 3. Spectral Dash
	GameState.unlock_ability("spectral_dash")
	var pre_dash_x: float = player.global_position.x
	player.press_dash()
	await get_tree().create_timer(0.16).timeout
	var dashed: float = absf(player.global_position.x - pre_dash_x)
	await get_tree().create_timer(0.2).timeout

	# 4. Combat (attack, parry, pulse, heal, down-strike pogo unlock)
	GameState.unlock_ability("wall_climb")
	GameState.unlock_ability("down_strike")
	player.press_attack()
	var attacking: bool = player._attack_timer > 0.0
	await get_tree().create_timer(0.3).timeout
	player.press_parry()
	var parry_ok: bool = player._parry_timer > 0.0
	player.press_pulse()
	var pulse_ok: bool = player.energy < Warden.MAX_ENERGY
	player.health.take_damage(40.0)
	var hp_before_heal: float = player.health.current_health
	player.press_heal()
	var heal_ok: bool = player.health.current_health > hp_before_heal

	# 5. Memory Reality Shift
	GameState.trigger_memory_shift()
	_refresh_memory_bridges(true)
	var shift_ok: bool = GameState.is_memory_shift_active() and _memory_bridges.size() >= 5 and _memory_bridges[0].visible

	# 6. Skill tree + Equipment modifiers
	var sp_ok: bool = GameState.unlock_skill("war_edge")
	var mods: Dictionary = GameState.get_modifiers()
	var mod_ok: bool = float(mods["damage_mult"]) > 1.1

	# 7. Bosses initialized
	var bosses_ok: bool = boss_guardian != null and boss_bellkeeper != null

	# 8. Overlays instantiate cleanly without errors
	var inv_ui: Control = GameOverlays.build_inventory(func() -> void: pass, func() -> void: pass)
	var sk_ui: Control = GameOverlays.build_skill_tree(func() -> void: pass)
	var mp_ui: Control = GameOverlays.build_world_map(player.global_position, func() -> void: pass)
	var cx_ui: Control = GameOverlays.build_codex(func() -> void: pass)
	var ui_ok: bool = inv_ui != null and sk_ui != null and mp_ui != null and cx_ui != null
	inv_ui.queue_free(); sk_ui.queue_free(); mp_ui.queue_free(); cx_ui.queue_free()

	# 9. Save/Load round-trip
	GameState.collected_memories.append("memory_balcony")
	SaveManager.save_game_state()
	GameState.reset_new_game()
	SaveManager.load_progress()
	var save_ok: bool = "memory_balcony" in GameState.collected_memories and "double_jump" in GameState.unlocked_abilities
	SaveManager.clear_progress()

	# 10. Deflectable projectile test
	var proj := EnemyProjectile.new()
	proj.setup(player.global_position + Vector2(80, -50), Vector2(-200, 0), 10.0)
	add_child(proj)
	proj.deflect(Vector2(1, 0))
	var deflect_ok: bool = proj.from_player and proj.velocity.x > 0.0
	proj.queue_free()

	await get_tree().process_frame

	print("TEST moved=", moved, " jump_rise=", jump_rise, " dbl=", dbl_ok,
		" dashed=", dashed, " atk=", attacking, " parry=", parry_ok,
		" pulse=", pulse_ok, " heal=", heal_ok, " shift=", shift_ok,
		" skill=", sp_ok, " mod=", mod_ok, " bosses=", bosses_ok,
		" ui=", ui_ok, " save=", save_ok, " deflect=", deflect_ok)

	if moved > 100.0 and jump_rise > 40.0 and dbl_ok and dashed > 40.0 \
		and attacking and parry_ok and pulse_ok and heal_ok and shift_ok \
		and sp_ok and mod_ok and bosses_ok and ui_ok and save_ok and deflect_ok:
		print("ECHOES_SELF_TEST_PASS")
	else:
		print("ECHOES_SELF_TEST_FAIL")
	get_tree().quit()
