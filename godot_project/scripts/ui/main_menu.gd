extends Control
## Main Menu — dark-fantasy title screen with Cinzel typography, floating embers,
## New Game / Continue / Options / Credits, and ambient audio drone.

var _options: OptionsPanel
var _credits: PanelContainer
var _items: Array[Button] = []
var _selected: int = 0
var _particles: GPUParticles2D

func _ready() -> void:
	AudioManager.start_ambient("ambient_woods")
	add_child(UiTheme.background("res://assets/environments/menu_bg.jpg"))

	# Subtle vignette gradient overlay for readability
	var shade := ColorRect.new()
	shade.color = Color(0.01, 0.02, 0.06, 0.28)
	shade.set_anchors_preset(Control.PRESET_FULL_RECT)
	shade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(shade)

	# Atmospheric floating cyan spores
	_particles = GPUParticles2D.new()
	var pm := ParticleProcessMaterial.new()
	pm.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	pm.emission_box_extents = Vector3(640, 360, 0)
	pm.direction = Vector3(0.2, -1.0, 0)
	pm.spread = 35.0
	pm.initial_velocity_min = 12.0
	pm.initial_velocity_max = 36.0
	pm.gravity = Vector3(0, -6, 0)
	pm.scale_min = 2.0
	pm.scale_max = 5.0
	pm.color = Color(0.45, 0.90, 1.0, 0.55)
	_particles.process_material = pm
	_particles.amount = 36
	_particles.lifetime = 6.0
	_particles.position = Vector2(640, 360)
	add_child(_particles)

	# Official logo (top-left)
	var logo := TextureRect.new()
	if ResourceLoader.exists("res://assets/ui/logo_alpha.png"):
		logo.texture = load("res://assets/ui/logo_alpha.png")
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.position = Vector2(40, 26)
	logo.size = Vector2(440, 300)
	add_child(logo)

	# Menu entries (right side)
	var menu := VBoxContainer.new()
	menu.set_anchors_preset(Control.PRESET_CENTER_RIGHT)
	menu.offset_left = -430
	menu.offset_top = 18
	menu.offset_right = -54
	menu.offset_bottom = 310
	menu.add_theme_constant_override("separation", 12)
	add_child(menu)

	_add_item(menu, "Novo Jogo" if GameState.language == "pt" else "New Game", _on_new_game)
	var cont: Button = _add_item(menu, "Continuar" if GameState.language == "pt" else "Continue", _on_continue)
	cont.disabled = not SaveManager.has_save()
	_add_item(menu, "Configurações" if GameState.language == "pt" else "Options", _show_options)
	_add_item(menu, "Créditos" if GameState.language == "pt" else "Credits", _show_credits)
	_refresh_selection()

	var version := UiTheme.make_label("Godot 4.3  •  9 Zonas  •  2 Chefes  •  v1.0.0", 14, Color(0.76, 0.84, 0.98, 0.78), true)
	version.set_anchors_preset(Control.PRESET_BOTTOM_LEFT)
	version.offset_left = 24
	version.offset_top = -38
	version.offset_right = 520
	version.offset_bottom = -12
	add_child(version)

	_options = OptionsPanel.new()
	_options.set_anchors_preset(Control.PRESET_CENTER)
	_options.offset_left = -380
	_options.offset_top = -250
	_options.offset_right = 380
	_options.offset_bottom = 250
	_options.visible = false
	_options.closed.connect(func() -> void: _options.visible = false)
	add_child(_options)

	_credits = PanelContainer.new()
	_credits.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD, UiTheme.PANEL, 12, 26))
	_credits.set_anchors_preset(Control.PRESET_CENTER)
	_credits.offset_left = -320
	_credits.offset_top = -180
	_credits.offset_right = 320
	_credits.offset_bottom = 180
	_credits.visible = false
	var cvbox := VBoxContainer.new()
	cvbox.add_theme_constant_override("separation", 14)
	cvbox.alignment = BoxContainer.ALIGNMENT_CENTER
	var ctitle := UiTheme.make_title("ECHOES OF THE FORGOTTEN", 26, UiTheme.GOLD)
	ctitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	cvbox.add_child(ctitle)
	var cbody := UiTheme.make_label("Metroidvania 2.5D de fantasia sombria inspirado em Hollow Knight.\n\nDireção & Conceito: Rafael\nEngine: Godot 4.3 (GDScript 2.0)\nTipografia: Cinzel & Inter\n\nO Vigia desperta na Cripta dos Esquecidos...", 17, UiTheme.TEXT)
	cbody.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	cvbox.add_child(cbody)
	var cclose := UiTheme.make_button("FECHAR", 16, Vector2(180, 42), true)
	cclose.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	cclose.pressed.connect(func() -> void: _credits.visible = false)
	cvbox.add_child(cclose)
	_credits.add_child(cvbox)
	add_child(_credits)

func _add_item(menu: VBoxContainer, text: String, action: Callable) -> Button:
	var button := Button.new()
	button.text = text
	button.alignment = HORIZONTAL_ALIGNMENT_LEFT
	button.custom_minimum_size = Vector2(360, 56)
	var f: Font = UiTheme.display_font()
	if f != null:
		button.add_theme_font_override("font", f)
	button.add_theme_font_size_override("font_size", 26)
	button.add_theme_color_override("font_color", UiTheme.TEXT)
	button.add_theme_color_override("font_hover_color", Color.WHITE)
	button.add_theme_color_override("font_disabled_color", Color(0.45, 0.50, 0.62, 0.65))
	button.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.95))
	button.add_theme_constant_override("shadow_offset_x", 2)
	button.add_theme_constant_override("shadow_offset_y", 2)
	var idx: int = _items.size()
	button.mouse_entered.connect(func() -> void:
		_selected = idx
		_refresh_selection())
	button.focus_entered.connect(func() -> void:
		_selected = idx
		_refresh_selection())
	button.pressed.connect(action)
	menu.add_child(button)
	_items.append(button)
	return button

func _refresh_selection() -> void:
	for i: int in range(_items.size()):
		var button: Button = _items[i]
		var label: String = button.text.trim_prefix("✦  ").strip_edges()
		if i == _selected and not button.disabled:
			button.text = "✦  " + label
			var style := StyleBoxFlat.new()
			style.bg_color = Color(0.05, 0.25, 0.50, 0.62)
			style.border_color = UiTheme.CYAN
			style.set_border_width_all(2)
			style.set_corner_radius_all(6)
			style.set_content_margin_all(12)
			style.shadow_color = Color(0.2, 0.72, 1.0, 0.65)
			style.shadow_size = 12
			button.add_theme_stylebox_override("normal", style)
			button.add_theme_stylebox_override("hover", style)
			button.add_theme_stylebox_override("pressed", style)
			button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
		else:
			button.text = "     " + label
			var empty := StyleBoxEmpty.new()
			empty.set_content_margin_all(12)
			button.add_theme_stylebox_override("normal", empty)
			button.add_theme_stylebox_override("hover", empty)
			button.add_theme_stylebox_override("pressed", empty)
			button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
			button.add_theme_stylebox_override("disabled", empty)

func _unhandled_input(event: InputEvent) -> void:
	if _options.visible or _credits.visible:
		if event.is_action_pressed("ui_cancel"):
			_options.visible = false
			_credits.visible = false
		return
	if event.is_action_pressed("ui_down"):
		_selected = (_selected + 1) % _items.size()
		AudioManager.play("ui", -6.0)
		_refresh_selection()
	elif event.is_action_pressed("ui_up"):
		_selected = (_selected - 1 + _items.size()) % _items.size()
		AudioManager.play("ui", -6.0)
		_refresh_selection()
	elif event.is_action_pressed("ui_accept"):
		if not _items[_selected].disabled:
			_items[_selected].pressed.emit()

func _on_new_game() -> void:
	AudioManager.play("ui")
	SaveManager.clear_progress()
	get_tree().change_scene_to_file("res://scenes/world/forest.tscn")

func _on_continue() -> void:
	AudioManager.play("ui")
	SaveManager.load_progress()
	get_tree().change_scene_to_file("res://scenes/world/forest.tscn")

func _show_options() -> void:
	AudioManager.play("ui")
	_credits.visible = false
	_options.visible = true

func _show_credits() -> void:
	AudioManager.play("ui")
	_options.visible = false
	_credits.visible = not _credits.visible
