extends Node2D
## The Forgotten Woods (vertical slice): cripta -> floresta -> ponte ->
## fragmento de memoria que revela passagem. Parallax 4 planos + particulas.

const LEVEL_WIDTH: float = 4600.0
const GROUND_Y: float = 620.0

var player: Warden
var camera: Camera2D
var hud: Hud
var fragments: int = 0
var _revealed_platform: StaticBody2D
var _revealed_visual: Polygon2D
var _pause_layer: CanvasLayer
var _options: OptionsPanel
var _checkpoint_x: float = 220.0

func _ready() -> void:
	_build_parallax()
	_build_level_geometry()
	_build_atmosphere()
	player = Warden.new()
	player.collision_layer = 2
	player.collision_mask = 1
	var start_x: float = 220.0
	if SaveManager.has_save():
		start_x = float(SaveManager.progress.get("checkpoint_x", 220.0))
		fragments = int(SaveManager.progress.get("fragments", 0))
	player.position = Vector2(start_x, GROUND_Y - 4.0)
	add_child(player)
	player.spawn_point = player.position
	_checkpoint_x = start_x
	camera = Camera2D.new()
	camera.position = player.position + Vector2(0, -160)
	camera.limit_left = 0
	camera.limit_right = int(LEVEL_WIDTH)
	camera.limit_top = -260
	camera.limit_bottom = 760
	camera.position_smoothing_enabled = true
	camera.position_smoothing_speed = 5.0
	add_child(camera)
	camera.make_current()
	hud = Hud.new()
	add_child(hud)
	hud.set_fragments(fragments)
	player.health_changed.connect(hud.set_health)
	player.energy_changed.connect(hud.set_energy)
	hud.set_health(player.health.current_health, player.health.max_health)
	hud.set_energy(player.energy, Warden.MAX_ENERGY)
	var touch := TouchControls.new()
	touch.player = player
	touch.pause_pressed.connect(_toggle_pause)
	add_child(touch)
	_spawn_enemy(Vector2(1750, GROUND_Y - 4))
	_spawn_enemy(Vector2(3150, GROUND_Y - 4))
	_build_fragment(Vector2(3950, GROUND_Y - 190))
	_build_pause()
	hud.show_message("✦ A CRIPTA — The Forgotten Woods\nEncontre o Fragmento de Memória", 4.5)
	if "--echoes-test" in OS.get_cmdline_user_args():
		_run_self_test()
	if "--echoes-screenshot-game" in OS.get_cmdline_user_args():
		await get_tree().create_timer(1.0).timeout
		# Vida/energia parciais so para a captura mostrar as barras.
		hud.set_health(player.health.max_health * 0.62, player.health.max_health)
		player.energy = Warden.MAX_ENERGY * 0.41
		hud.set_energy(player.energy, Warden.MAX_ENERGY)
		await get_tree().create_timer(0.95).timeout
		get_viewport().get_texture().get_image().save_png("/tmp/echoes_game.png")
		print("SCREENSHOT_GAME_OK")
		get_tree().quit()

func _process(_delta: float) -> void:
	if player != null and camera != null:
		var lookahead: float = float(player.facing) * 110.0
		camera.position = Vector2(player.position.x + lookahead, player.position.y - 170.0)
	if Input.is_physical_key_pressed(KEY_ESCAPE) or Input.is_physical_key_pressed(KEY_P):
		pass

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		var key: InputEventKey = event
		if key.physical_keycode in [KEY_ESCAPE, KEY_P]:
			_toggle_pause()

# ---------- Construcao do cenario ----------

func _parallax_layer(path: String, motion: Vector2, offset_y: float, tint: Color, mirror_x: float = 1600.0) -> void:
	var layer := ParallaxLayer.new()
	layer.motion_scale = motion
	layer.motion_mirroring = Vector2(mirror_x, 0)
	var sprite := Sprite2D.new()
	sprite.texture = load(path)
	sprite.centered = false
	# Cover: escala para cobrir a tela inteira (sem tile vertical nem emenda);
	# a repeticao horizontal usa a largura ja escalada.
	sprite.scale = Vector2(1.05, 1.05)
	sprite.position = Vector2(-180, offset_y)
	sprite.modulate = tint
	layer.add_child(sprite)
	$Parallax.add_child(layer)

func _build_parallax() -> void:
	var parallax := ParallaxBackground.new()
	parallax.name = "Parallax"
	add_child(parallax)
	# Fundo igual ao painel de gameplay da referencia (lua, ponte, ruinas,
	# lanterna), recriado em alta resolucao a partir do recorte da foto.
	_parallax_layer("res://assets/environments/forest_ref.jpg", Vector2(0.15, 0.0), -190.0, Color(0.88, 0.92, 1.0), 2016.0)
	# Plano proximo: silhuetas de galhos/raizes desenhadas
	var near := ParallaxLayer.new()
	near.motion_scale = Vector2(1.25, 0.4)
	near.motion_mirroring = Vector2(1400, 0)
	# plano proximo fica a cargo das particulas/nevoa (sem silhuetas chapadas)
	parallax.add_child(near)

func _platform(rect: Rect2, moss: bool = true) -> StaticBody2D:
	var body := StaticBody2D.new()
	body.collision_layer = 1
	body.collision_mask = 0
	var shape := CollisionShape2D.new()
	var box := RectangleShape2D.new()
	box.size = rect.size
	shape.shape = box
	shape.position = rect.position + rect.size / 2.0
	body.add_child(shape)
	var tex: Texture2D = load("res://assets/environments/forest_ref.jpg")
	var is_ground: bool = rect.size.y > 60.0
	var pts := PackedVector2Array()
	var uvs := PackedVector2Array()
	if is_ground:
		# Chao: face do penhasco da arte (musgo no topo, pedra/rocha abaixo),
		# UV continuo para nao virar faixa repetida sobre o cenario.
		pts = PackedVector2Array([rect.position, rect.position + Vector2(rect.size.x, 0),
			rect.position + rect.size, rect.position + Vector2(0, rect.size.y)])
		var u0: float = fmod(absf(rect.position.x) * 0.33, 820.0)
		uvs = PackedVector2Array([Vector2(u0, 598), Vector2(u0 + rect.size.x * 0.33, 598),
			Vector2(u0 + rect.size.x * 0.33, 880), Vector2(u0, 880)])
	else:
		# Plataforma flutuante: ilha de pedra afunilada, recorte do penhasco
		# direito da arte (topo com musgo, pedra antiga, raizes pendentes).
		var x: float = rect.position.x
		var y: float = rect.position.y
		var w: float = rect.size.x
		var h: float = rect.size.y
		pts = PackedVector2Array([
			Vector2(x, y), Vector2(x + w, y), Vector2(x + w - 14, y + h + 22),
			Vector2(x + w * 0.62, y + h + 46), Vector2(x + w * 0.34, y + h + 34),
			Vector2(x + 16, y + h + 18)])
		uvs = PackedVector2Array([
			Vector2(1310, 478), Vector2(1905, 478), Vector2(1870, 585),
			Vector2(1660, 700), Vector2(1490, 650), Vector2(1345, 575)])
		# Sombra suave sob a ilha
		var shadow := Polygon2D.new()
		var spts := PackedVector2Array()
		for p in pts:
			spts.append(p + Vector2(4, 10))
		shadow.polygon = spts
		shadow.color = Color(0, 0, 0.05, 0.18)
		body.add_child(shadow)
	var stone := Polygon2D.new()
	stone.polygon = pts
	stone.uv = uvs
	stone.texture = tex
	stone.texture_repeat = CanvasItem.TEXTURE_REPEAT_MIRROR
	stone.color = Color(1.02, 1.04, 1.08)
	if is_ground:
		# Escurece para baixo: a face do penhasco some na sombra, sem emenda dura.
		stone.vertex_colors = PackedColorArray([Color(1, 1, 1), Color(1, 1, 1),
			Color(0.40, 0.46, 0.68), Color(0.40, 0.46, 0.68)])
	body.add_child(stone)
	# Borda superior clara de musgo/pedra iluminada
	if is_ground:
		add_child(body)
		return body
	var edge := Line2D.new()
	edge.points = PackedVector2Array([rect.position + Vector2(2, 2), rect.position + Vector2(rect.size.x - 2, 2)])
	edge.width = 4.0
	edge.default_color = Color(0.30, 0.62, 0.34, 0.75) if moss else Color(0.62, 0.54, 0.36, 0.75)
	edge.begin_cap_mode = Line2D.LINE_CAP_ROUND
	edge.end_cap_mode = Line2D.LINE_CAP_ROUND
	body.add_child(edge)
	var rim := Line2D.new()
	rim.points = PackedVector2Array([rect.position + Vector2(2, 7), rect.position + Vector2(rect.size.x - 2, 7)])
	rim.width = 2.5
	rim.default_color = Color(0.85, 1.0, 0.80, 0.22)
	body.add_child(rim)
	add_child(body)
	return body

func _arch(x: float, label_text: String) -> void:
	var label := Label.new()
	label.text = label_text
	label.add_theme_font_size_override("font_size", 24)
	label.add_theme_color_override("font_color", UiTheme.GOLD)
	label.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.9))
	label.add_theme_constant_override("shadow_offset_x", 2)
	label.add_theme_constant_override("shadow_offset_y", 2)
	label.position = Vector2(x - 110, GROUND_Y - 430)
	add_child(label)

func _lantern(x: float, y: float) -> void:
	var light := PointLight2D.new()
	var gradient := Gradient.new()
	gradient.set_color(0, Color(1, 0.75, 0.4, 0.85))
	gradient.set_color(1, Color(1, 0.6, 0.25, 0))
	var tex := GradientTexture2D.new()
	tex.gradient = gradient
	tex.fill = GradientTexture2D.FILL_RADIAL
	tex.fill_from = Vector2(0.5, 0.5)
	tex.fill_to = Vector2(1.0, 0.5)
	tex.width = 256
	tex.height = 256
	light.texture = tex
	light.position = Vector2(x, y)
	light.energy = 0.9
	add_child(light)
	var post := Polygon2D.new()
	post.polygon = PackedVector2Array([Vector2(x - 3, y), Vector2(x + 3, y), Vector2(x + 3, GROUND_Y), Vector2(x - 3, GROUND_Y)])
	post.color = Color(0.08, 0.09, 0.14, 0.55)
	add_child(post)

func _build_level_geometry() -> void:
	# Chao principal com um vao (ponte) entre 2300 e 2620
	_platform(Rect2(-200, GROUND_Y, 2500, 220))
	_platform(Rect2(2620, GROUND_Y, 2200, 220))
	# Ponte de pedra sobre o vao
	_platform(Rect2(2280, GROUND_Y - 26, 380, 26), false)
	# Plataformas de exploracao
	_platform(Rect2(620, GROUND_Y - 150, 260, 28))
	_platform(Rect2(1020, GROUND_Y - 270, 240, 28))
	_platform(Rect2(1420, GROUND_Y - 150, 260, 28))
	_platform(Rect2(2860, GROUND_Y - 160, 260, 28))
	_platform(Rect2(3300, GROUND_Y - 290, 240, 28))
	_platform(Rect2(3720, GROUND_Y - 160, 300, 28))
	# Paredes das pontas
	_platform(Rect2(-260, -300, 60, 1140), false)
	_platform(Rect2(LEVEL_WIDTH, -300, 60, 1140), false)
	_arch(2450.0, "✦ PONTE DOS ECOS")
	_arch(4320.0, "✦ ARENA SELADA")
	for lx: float in [520.0, 1320.0, 2450.0, 3520.0, 4320.0]:
		_lantern(lx, GROUND_Y - 150.0)
	# Passagem revelada pelo fragmento (comeca invisivel/sem colisao)
	_revealed_platform = _platform(Rect2(4050, GROUND_Y - 300, 340, 28), false)
	_revealed_platform.visible = false
	_revealed_platform.set_deferred("collision_layer", 0)

func _build_atmosphere() -> void:
	var canvas_mod := CanvasModulate.new()
	canvas_mod.color = Color(0.82, 0.88, 1.05)
	add_child(canvas_mod)
	# Vagalumes / esporos ciano
	var fireflies := CPUParticles2D.new()
	fireflies.amount = 90
	fireflies.lifetime = 6.0
	fireflies.emission_shape = CPUParticles2D.EMISSION_SHAPE_RECTANGLE
	fireflies.emission_rect_extents = Vector2(2400, 320)
	fireflies.position = Vector2(2300, 380)
	fireflies.direction = Vector2(0, -1)
	fireflies.spread = 180.0
	fireflies.initial_velocity_min = 8.0
	fireflies.initial_velocity_max = 30.0
	fireflies.scale_amount_min = 2.0
	fireflies.scale_amount_max = 4.5
	fireflies.color = Color(0.45, 0.9, 1.0, 0.8)
	add_child(fireflies)
	# Nevoa baixa
	var fog := CPUParticles2D.new()
	fog.amount = 40
	fog.lifetime = 9.0
	fog.emission_shape = CPUParticles2D.EMISSION_SHAPE_RECTANGLE
	fog.emission_rect_extents = Vector2(2400, 60)
	fog.position = Vector2(2300, GROUND_Y - 30)
	fog.direction = Vector2(1, 0)
	fog.spread = 25.0
	fog.initial_velocity_min = 14.0
	fog.initial_velocity_max = 38.0
	fog.scale_amount_min = 26.0
	fog.scale_amount_max = 54.0
	fog.color = Color(0.65, 0.78, 1.0, 0.10)
	add_child(fog)

func _spawn_enemy(pos: Vector2) -> void:
	var enemy := RootWraith.new()
	enemy.collision_layer = 4
	enemy.collision_mask = 1
	enemy.position = pos
	add_child(enemy)
	enemy.target = player
	enemy.died.connect(func(_e: RootWraith) -> void:
		hud.show_message("Eco dissipado  +energia", 2.2))

func _build_fragment(pos: Vector2) -> void:
	var area := Area2D.new()
	area.collision_layer = 0
	area.collision_mask = 2
	area.position = pos
	var shape := CollisionShape2D.new()
	var circle := CircleShape2D.new()
	circle.radius = 58.0
	shape.shape = circle
	area.add_child(shape)
	var crystal := Polygon2D.new()
	crystal.polygon = PackedVector2Array([Vector2(0, -46), Vector2(24, 0), Vector2(0, 46), Vector2(-24, 0)])
	crystal.color = Color(0.4, 0.9, 1.0, 0.95)
	area.add_child(crystal)
	var glow := PointLight2D.new()
	var gradient := Gradient.new()
	gradient.set_color(0, Color(0.4, 0.9, 1.0, 0.9))
	gradient.set_color(1, Color(0.2, 0.6, 1.0, 0))
	var tex := GradientTexture2D.new()
	tex.gradient = gradient
	tex.fill = GradientTexture2D.FILL_RADIAL
	tex.fill_from = Vector2(0.5, 0.5)
	tex.fill_to = Vector2(1.0, 0.5)
	tex.width = 256
	tex.height = 256
	glow.texture = tex
	area.add_child(glow)
	add_child(area)
	var tween: Tween = crystal.create_tween().set_loops()
	tween.tween_property(crystal, "position:y", -14.0, 1.1).set_trans(Tween.TRANS_SINE)
	tween.tween_property(crystal, "position:y", 14.0, 1.1).set_trans(Tween.TRANS_SINE)
	area.body_entered.connect(func(body: Node2D) -> void:
		if body == player:
			_collect_fragment(area))

func _collect_fragment(area: Area2D) -> void:
	fragments += 1
	hud.set_fragments(fragments)
	AudioManager.play("pickup")
	# A memoria altera a realidade: passagem aparece + checkpoint salvo
	_revealed_platform.visible = true
	_revealed_platform.set_deferred("collision_layer", 1)
	_checkpoint_x = 3950.0
	player.spawn_point = Vector2(3950, GROUND_Y - 4)
	SaveManager.save_progress({
		"checkpoint_x": _checkpoint_x, "fragments": fragments,
		"region": "forgotten_woods", "boss_defeated": false})
	hud.show_message("✦ Fragmento de Memória — uma passagem esquecida se revela!", 4.5)
	area.queue_free()

# ---------- Pausa ----------

func _build_pause() -> void:
	_pause_layer = CanvasLayer.new()
	_pause_layer.layer = 20
	_pause_layer.visible = false
	_pause_layer.process_mode = Node.PROCESS_MODE_ALWAYS
	add_child(_pause_layer)
	var shade := ColorRect.new()
	shade.color = Color(0.01, 0.02, 0.07, 0.72)
	shade.set_anchors_preset(Control.PRESET_FULL_RECT)
	_pause_layer.add_child(shade)
	var panel := PanelContainer.new()
	panel.add_theme_stylebox_override("panel", UiTheme.panel_style())
	panel.set_anchors_preset(Control.PRESET_CENTER)
	panel.position = Vector2(-190, -230)
	panel.size = Vector2(380, 460)
	_pause_layer.add_child(panel)
	var box := VBoxContainer.new()
	box.add_theme_constant_override("separation", 12)
	panel.add_child(box)
	var title: Label = UiTheme.make_label("❚❚  PAUSA", 32, UiTheme.GOLD)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	box.add_child(title)
	var resume: Button = UiTheme.make_button("Continuar", 24)
	resume.pressed.connect(_toggle_pause)
	box.add_child(resume)
	var save_button: Button = UiTheme.make_button("Salvar progresso", 24)
	save_button.pressed.connect(func() -> void:
		SaveManager.save_progress({"checkpoint_x": player.position.x, "fragments": fragments, "region": "forgotten_woods", "boss_defeated": false})
		hud.show_message("Progresso salvo ✦", 2.5))
	box.add_child(save_button)
	var options_button: Button = UiTheme.make_button("Configurações", 24)
	options_button.pressed.connect(func() -> void: _options.visible = true)
	box.add_child(options_button)
	var menu_button: Button = UiTheme.make_button("Menu Principal", 24)
	menu_button.pressed.connect(func() -> void:
		get_tree().paused = false
		get_tree().change_scene_to_file("res://scenes/main/main_menu.tscn"))
	box.add_child(menu_button)
	_options = OptionsPanel.new()
	_options.set_anchors_preset(Control.PRESET_CENTER)
	_options.position = Vector2(-470, -348)
	_options.visible = false
	_options.closed.connect(func() -> void: _options.visible = false)
	_pause_layer.add_child(_options)

func _toggle_pause() -> void:
	var paused: bool = not get_tree().paused
	get_tree().paused = paused
	_pause_layer.visible = paused
	if not paused:
		_options.visible = false

# ---------- Teste automatizado (headless/CI local) ----------

func _run_self_test() -> void:
	player.test_mode = true
	player.position = Vector2(220, GROUND_Y - 4)
	player.velocity = Vector2.ZERO
	await get_tree().create_timer(0.5).timeout
	var start_x: float = player.position.x
	player._test_axis = 1.0
	await get_tree().create_timer(0.75).timeout
	var moved: float = player.position.x - start_x
	player._test_axis = 0.0
	var ground_y: float = player.position.y
	player.press_jump()
	await get_tree().create_timer(0.35).timeout
	var jump_rise: float = ground_y - player.position.y
	await get_tree().create_timer(0.9).timeout
	player.press_attack()
	await get_tree().create_timer(0.15).timeout
	var attacking: bool = player._attack_timer > 0.0
	player.press_dash()
	await get_tree().create_timer(0.1).timeout
	SaveManager.save_progress({"checkpoint_x": 999.0, "fragments": 1, "region": "test"})
	SaveManager.load_progress()
	var save_ok: bool = int(SaveManager.progress.get("fragments", 0)) == 1
	print("TEST moved=", moved, " jump_rise=", jump_rise, " attacking=", attacking, " save_ok=", save_ok)
	SaveManager.clear_progress()
	if moved > 150.0 and jump_rise > 60.0 and attacking and save_ok:
		print("ECHOES_SELF_TEST_PASS")
	else:
		print("ECHOES_SELF_TEST_FAIL")
	get_tree().quit()
