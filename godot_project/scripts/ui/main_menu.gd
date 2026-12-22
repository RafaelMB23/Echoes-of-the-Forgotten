extends Control
## Menu principal com arte da Floresta Esquecida e logo oficial.

var _options: OptionsPanel
var _credits: PanelContainer

func _ready() -> void:
	add_child(UiTheme.background("res://assets/environments/forest_far.jpg"))
	var shade := ColorRect.new()
	shade.color = Color(0.01, 0.02, 0.07, 0.35)
	shade.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(shade)
	var logo := TextureRect.new()
	logo.texture = load("res://assets/ui/logo.jpg")
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.set_anchors_preset(Control.PRESET_CENTER_TOP)
	logo.position = Vector2(-330, 18)
	logo.size = Vector2(660, 300)
	logo.modulate = Color(1, 1, 1, 0.96)
	add_child(logo)
	var menu := VBoxContainer.new()
	menu.set_anchors_preset(Control.PRESET_CENTER)
	menu.position = Vector2(-170, 60)
	menu.size = Vector2(340, 320)
	menu.add_theme_constant_override("separation", 12)
	add_child(menu)
	var new_game: Button = UiTheme.make_button("▶  Novo Jogo", 27)
	new_game.pressed.connect(_on_new_game)
	menu.add_child(new_game)
	var continue_game: Button = UiTheme.make_button("↻  Continuar", 27)
	continue_game.disabled = not SaveManager.has_save()
	continue_game.pressed.connect(_on_continue)
	menu.add_child(continue_game)
	var options_button: Button = UiTheme.make_button("⚙  Configurações", 27)
	options_button.pressed.connect(_show_options)
	menu.add_child(options_button)
	var credits_button: Button = UiTheme.make_button("✦  Créditos", 27)
	credits_button.pressed.connect(_show_credits)
	menu.add_child(credits_button)
	var version: Label = UiTheme.make_label("Vertical Slice — Etapa A/B  •  v0.1.0", 16, Color(0.75, 0.82, 0.98))
	version.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	version.position = Vector2(-190, -44)
	add_child(version)
	# Painel de opcoes (oculto)
	_options = OptionsPanel.new()
	_options.set_anchors_preset(Control.PRESET_CENTER)
	_options.position = Vector2(-440, -280)
	_options.visible = false
	_options.closed.connect(func() -> void: _options.visible = false)
	add_child(_options)
	_credits = PanelContainer.new()
	_credits.add_theme_stylebox_override("panel", UiTheme.panel_style())
	_credits.set_anchors_preset(Control.PRESET_CENTER)
	_credits.position = Vector2(-330, -190)
	_credits.size = Vector2(660, 380)
	_credits.visible = false
	var credits_label: Label = UiTheme.make_label("ECHOES OF THE FORGOTTEN\n\nUm metroidvania 2.5D de fantasia sombria.\n\nDireção e conceito: Rafael\nDesenvolvimento: Muse + Rafael\nEngine: Godot 4.3\n\nThe Warden desperta na Floresta Esquecida...", 22)
	credits_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_credits.add_child(credits_label)
	add_child(_credits)
	if "--echoes-screenshot-menu" in OS.get_cmdline_user_args():
		await get_tree().create_timer(0.6).timeout
		get_viewport().get_texture().get_image().save_png("/tmp/echoes_menu.png")
		print("SCREENSHOT_MENU_OK")
		get_tree().quit()

func _on_new_game() -> void:
	AudioManager.play("ui")
	SaveManager.clear_progress()
	get_tree().change_scene_to_file("res://scenes/world/forest.tscn")

func _on_continue() -> void:
	AudioManager.play("ui")
	get_tree().change_scene_to_file("res://scenes/world/forest.tscn")

func _show_options() -> void:
	AudioManager.play("ui")
	_credits.visible = false
	_options.visible = true

func _show_credits() -> void:
	AudioManager.play("ui")
	_options.visible = false
	_credits.visible = not _credits.visible
