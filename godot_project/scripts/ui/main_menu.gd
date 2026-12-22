extends Control
## Menu principal igual a referencia do Rafael: arte do Warden sob a lua,
## logo no canto superior esquerdo e itens a direita, selecionado com
## brilho azul e seta (como no painel "MENUS PRINCIPAIS E INTERFACE").

var _options: OptionsPanel
var _credits: PanelContainer
var _items: Array[Button] = []
var _selected: int = 0

func _ready() -> void:
	# Arte de fundo recriada em alta resolucao a partir do recorte do menu
	# do painel de referencias (mesma composicao: Warden, lua, castelo).
	add_child(UiTheme.background("res://assets/environments/menu_bg.jpg"))
	# Logo oficial do Rafael (fundo escuro removido) no topo esquerdo.
	var logo := TextureRect.new()
	logo.texture = load("res://assets/ui/logo_alpha.png")
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.position = Vector2(36, 22)
	logo.size = Vector2(430, 294)
	add_child(logo)
	# Itens do menu a direita, como na foto.
	var menu := VBoxContainer.new()
	menu.set_anchors_preset(Control.PRESET_CENTER_RIGHT)
	menu.position = Vector2(-430, 40)
	menu.size = Vector2(360, 300)
	menu.add_theme_constant_override("separation", 10)
	add_child(menu)
	_add_item(menu, "Novo Jogo", _on_new_game)
	var continue_game: Button = _add_item(menu, "Continuar", _on_continue)
	continue_game.disabled = not SaveManager.has_save()
	_add_item(menu, "Configurações", _show_options)
	_add_item(menu, "Créditos", _show_credits)
	_refresh_selection()
	var version: Label = UiTheme.make_label("Vertical Slice — Etapa A/B  •  v0.1.0", 15, Color(0.75, 0.82, 0.98, 0.8))
	version.set_anchors_preset(Control.PRESET_BOTTOM_LEFT)
	version.position = Vector2(24, -40)
	add_child(version)
	_options = OptionsPanel.new()
	_options.set_anchors_preset(Control.PRESET_CENTER)
	_options.position = Vector2(-470, -348)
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
	if "--echoes-screenshot-options" in OS.get_cmdline_user_args():
		_show_options()
		await get_tree().create_timer(0.6).timeout
		get_viewport().get_texture().get_image().save_png("/tmp/echoes_options.png")
		print("SCREENSHOT_OPTIONS_OK")
		get_tree().quit()

func _add_item(menu: VBoxContainer, text: String, action: Callable) -> Button:
	var button := Button.new()
	button.text = text
	button.alignment = HORIZONTAL_ALIGNMENT_LEFT
	button.custom_minimum_size = Vector2(360, 58)
	button.add_theme_font_size_override("font_size", 30)
	button.add_theme_color_override("font_color", Color(0.92, 0.94, 1.0))
	button.add_theme_color_override("font_hover_color", Color.WHITE)
	button.add_theme_color_override("font_disabled_color", Color(0.55, 0.6, 0.75, 0.7))
	button.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.95))
	button.add_theme_constant_override("shadow_offset_x", 2)
	button.add_theme_constant_override("shadow_offset_y", 2)
	var index: int = _items.size()
	button.mouse_entered.connect(func() -> void:
		_selected = index
		_refresh_selection())
	button.focus_entered.connect(func() -> void:
		_selected = index
		_refresh_selection())
	button.pressed.connect(action)
	menu.add_child(button)
	_items.append(button)
	return button

## Item selecionado: faixa azul brilhante + seta, igual a foto.
func _refresh_selection() -> void:
	for i: int in _items.size():
		var button: Button = _items[i]
		var label: String = button.text.trim_prefix("✦  ").strip_edges()
		if i == _selected and not button.disabled:
			button.text = "✦  " + label
			var style := StyleBoxFlat.new()
			style.bg_color = Color(0.04, 0.28, 0.55, 0.55)
			style.border_color = UiTheme.CYAN
			style.set_border_width_all(1)
			style.set_corner_radius_all(4)
			style.set_content_margin_all(14)
			style.shadow_color = Color(0.2, 0.7, 1.0, 0.8)
			style.shadow_size = 12
			button.add_theme_stylebox_override("normal", style)
			button.add_theme_stylebox_override("hover", style)
			button.add_theme_stylebox_override("pressed", style)
			button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
		else:
			button.text = "     " + label
			var empty := StyleBoxEmpty.new()
			empty.set_content_margin_all(14)
			button.add_theme_stylebox_override("normal", empty)
			button.add_theme_stylebox_override("hover", empty)
			button.add_theme_stylebox_override("pressed", empty)
			button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
			button.add_theme_stylebox_override("disabled", empty)

func _unhandled_input(event: InputEvent) -> void:
	if _options.visible or _credits.visible:
		return
	if event.is_action_pressed("ui_down"):
		_selected = mini(_selected + 1, _items.size() - 1)
		_refresh_selection()
	elif event.is_action_pressed("ui_up"):
		_selected = maxi(_selected - 1, 0)
		_refresh_selection()
	elif event.is_action_pressed("ui_accept"):
		_items[_selected].pressed.emit()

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
