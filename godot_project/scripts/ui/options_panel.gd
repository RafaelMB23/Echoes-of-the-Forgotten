class_name OptionsPanel
extends PanelContainer
## Tela de Opcoes no layout da referencia do Rafael.

signal closed

var _sliders: Dictionary = {}

func _ready() -> void:
	add_theme_stylebox_override("panel", UiTheme.panel_style())
	custom_minimum_size = Vector2(880, 560)
	var root := VBoxContainer.new()
	root.add_theme_constant_override("separation", 14)
	add_child(root)
	var title: Label = UiTheme.make_label("⚙  OPÇÕES", 34, UiTheme.GOLD)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	root.add_child(title)
	var body := HBoxContainer.new()
	body.add_theme_constant_override("separation", 22)
	root.add_child(body)
	# Coluna de categorias
	var cats := VBoxContainer.new()
	cats.add_theme_constant_override("separation", 8)
	body.add_child(cats)
	for cat: String in ["🔊 Áudio", "🖥 Vídeo", "🎮 Controles", "🌐 Idioma", "★ Jogo", "ⓘ Sobre"]:
		var b: Button = UiTheme.make_button(cat, 21)
		b.custom_minimum_size = Vector2(210, 48)
		b.alignment = HORIZONTAL_ALIGNMENT_LEFT
		cats.add_child(b)
	# Coluna de ajustes
	var opts := VBoxContainer.new()
	opts.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	opts.add_theme_constant_override("separation", 16)
	body.add_child(opts)
	_add_slider(opts, "music", "♪  Música")
	_add_slider(opts, "sfx", "🔊  Efeitos Sonoros")
	_add_slider(opts, "voices", "🎙  Vozes")
	_add_slider(opts, "ambient", "🌲  Ambiente")
	_add_toggle(opts, "night_mode", "☾  Modo Noturno")
	_add_toggle(opts, "vibration", "📳  Vibração")
	var note: Label = UiTheme.make_label("Vídeo/Controles/Idioma: ajustes completos nas próximas etapas. Áudio e toggles já funcionam e salvam.", 15, Color(0.7, 0.78, 0.92))
	note.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	opts.add_child(note)
	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_CENTER
	footer.add_theme_constant_override("separation", 18)
	root.add_child(footer)
	var reset: Button = UiTheme.make_button("↻  Restaurar Padrões", 20)
	reset.pressed.connect(_on_reset)
	footer.add_child(reset)
	var apply: Button = UiTheme.make_button("✔  Aplicar", 20)
	apply.pressed.connect(_on_apply)
	footer.add_child(apply)
	var close_button: Button = UiTheme.make_button("✕", 20)
	close_button.custom_minimum_size = Vector2(64, 54)
	close_button.pressed.connect(func() -> void: closed.emit())
	footer.add_child(close_button)

func _add_slider(parent: VBoxContainer, key: String, label_text: String) -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 14)
	var label: Label = UiTheme.make_label(label_text, 21)
	label.custom_minimum_size = Vector2(240, 0)
	row.add_child(label)
	var slider := HSlider.new()
	slider.min_value = 0.0
	slider.max_value = 1.0
	slider.step = 0.01
	slider.value = float(SaveManager.settings.get(key, 0.8))
	slider.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	slider.custom_minimum_size = Vector2(280, 36)
	row.add_child(slider)
	var value_label: Label = UiTheme.make_label(str(int(slider.value * 100.0)) + "%", 20, UiTheme.CYAN)
	value_label.custom_minimum_size = Vector2(64, 0)
	row.add_child(value_label)
	slider.value_changed.connect(func(v: float) -> void:
		value_label.text = str(int(v * 100.0)) + "%"
		SaveManager.settings[key] = v
		AudioManager.apply_settings())
	_sliders[key] = slider
	parent.add_child(row)

func _add_toggle(parent: VBoxContainer, key: String, label_text: String) -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 14)
	var label: Label = UiTheme.make_label(label_text, 21)
	label.custom_minimum_size = Vector2(240, 0)
	row.add_child(label)
	var toggle := CheckButton.new()
	toggle.button_pressed = bool(SaveManager.settings.get(key, true))
	toggle.text = "Ativado" if toggle.button_pressed else "Desativado"
	toggle.add_theme_font_size_override("font_size", 19)
	toggle.add_theme_color_override("font_color", UiTheme.CYAN)
	toggle.toggled.connect(func(on: bool) -> void:
		toggle.text = "Ativado" if on else "Desativado"
		SaveManager.settings[key] = on)
	row.add_child(toggle)
	parent.add_child(row)

func _on_reset() -> void:
	SaveManager.settings = {"music": 0.8, "sfx": 0.8, "voices": 0.8, "ambient": 0.7, "night_mode": true, "vibration": true, "touch_opacity": 0.85}
	SaveManager.save_settings()
	AudioManager.apply_settings()
	closed.emit()

func _on_apply() -> void:
	SaveManager.save_settings()
	AudioManager.apply_settings()
	AudioManager.play("ui")
	closed.emit()
