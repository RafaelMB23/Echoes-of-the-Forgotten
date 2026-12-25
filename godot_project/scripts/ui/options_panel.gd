class_name OptionsPanel
extends PanelContainer
## Professional dark-fantasy Options Panel with live tabs:
## Audio (Music/SFX/Ambient), Gameplay (Vibration/Shake/Night/Language/Touch Opacity), and Controls guide.

signal closed
signal settings_applied

var _tab_content: VBoxContainer
var _current_tab: String = "audio"

func _ready() -> void:
	custom_minimum_size = Vector2(760, 500)
	size = Vector2(760, 500)
	add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD, UiTheme.PANEL, 12, 22))
	var root := VBoxContainer.new()
	root.add_theme_constant_override("separation", 14)
	add_child(root)

	var header := HBoxContainer.new()
	var title := UiTheme.make_title("OPÇÕES" if GameState.language == "pt" else "OPTIONS", 28, UiTheme.GOLD)
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	header.add_child(title)
	var close_btn := UiTheme.make_button("✕", 18, Vector2(44, 40), false)
	close_btn.pressed.connect(func() -> void:
		AudioManager.play("ui")
		closed.emit())
	header.add_child(close_btn)
	root.add_child(header)

	var body := HBoxContainer.new()
	body.size_flags_vertical = Control.SIZE_EXPAND_FILL
	body.add_theme_constant_override("separation", 18)
	root.add_child(body)

	var nav := VBoxContainer.new()
	nav.custom_minimum_size = Vector2(180, 0)
	nav.add_theme_constant_override("separation", 10)
	body.add_child(nav)
	for pair: Array in [
		["audio", "ÁUDIO" if GameState.language == "pt" else "AUDIO"],
		["game", "JOGO" if GameState.language == "pt" else "GAMEPLAY"],
		["controls", "CONTROLES" if GameState.language == "pt" else "CONTROLS"],
	]:
		var tid: String = str(pair[0])
		var b := UiTheme.make_button(str(pair[1]), 16, Vector2(176, 46), true)
		b.pressed.connect(func() -> void:
			_current_tab = tid
			AudioManager.play("ui")
			_rebuild_tab())
		nav.add_child(b)

	var content_panel := PanelContainer.new()
	content_panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	content_panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	content_panel.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD_DIM, UiTheme.PANEL_INNER, 8, 16))
	body.add_child(content_panel)
	_tab_content = VBoxContainer.new()
	_tab_content.add_theme_constant_override("separation", 14)
	content_panel.add_child(_tab_content)

	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_END
	footer.add_theme_constant_override("separation", 12)
	var reset_btn := UiTheme.make_button("RESTAURAR" if GameState.language == "pt" else "RESET", 16, Vector2(160, 44), true)
	reset_btn.pressed.connect(_on_reset)
	var apply_btn := UiTheme.make_button("APLICAR" if GameState.language == "pt" else "APPLY", 16, Vector2(160, 44), true)
	apply_btn.pressed.connect(_on_apply)
	footer.add_child(reset_btn)
	footer.add_child(apply_btn)
	root.add_child(footer)
	_rebuild_tab()

func _rebuild_tab() -> void:
	for c: Node in _tab_content.get_children():
		c.queue_free()
	match _current_tab:
		"audio":
			_add_slider("music", "Música" if GameState.language == "pt" else "Music")
			_add_slider("sfx", "Efeitos (SFX)" if GameState.language == "pt" else "Sound Effects")
			_add_slider("ambient", "Ambiente" if GameState.language == "pt" else "Ambience")
			_add_slider("voices", "Vozes / Ecos" if GameState.language == "pt" else "Voices / Echoes")
		"game":
			_add_toggle("vibration", "Vibração (Haptics)" if GameState.language == "pt" else "Vibration (Haptics)")
			_add_toggle("screen_shake", "Tremor de Câmera" if GameState.language == "pt" else "Screen Shake")
			_add_toggle("night_mode", "Atmosfera Noturna" if GameState.language == "pt" else "Night Atmosphere")
			_add_slider("touch_opacity", "Opacidade Touch" if GameState.language == "pt" else "Touch Opacity")
			var lang_row := HBoxContainer.new()
			var lbl := UiTheme.make_label("Idioma / Language", 18, UiTheme.TEXT)
			lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			lang_row.add_child(lbl)
			var lbtn := UiTheme.make_button("Português (BR)" if GameState.language == "pt" else "English (US)", 15, Vector2(180, 38), false)
			lbtn.pressed.connect(func() -> void:
				GameState.language = "en" if GameState.language == "pt" else "pt"
				SaveManager.settings["language"] = GameState.language
				lbtn.text = "Português (BR)" if GameState.language == "pt" else "English (US)"
				AudioManager.play("ui"))
			lang_row.add_child(lbtn)
			_tab_content.add_child(lang_row)
		"controls":
			var lines: Array[String] = [
				"A / D  ou  ← / →   —   Mover" if GameState.language == "pt" else "A / D  or  ← / →   —   Move",
				"Espaço / W / ↑   —   Pular (2× Pulo Duplo / Parede)" if GameState.language == "pt" else "Space / W / ↑   —   Jump (2× Double / Wall Jump)",
				"S / ↓ + Espaço   —   Descer plataforma fina" if GameState.language == "pt" else "S / ↓ + Space   —   Drop through platform",
				"J / X   —   Atacar (↑ cima, ↓ pogo no ar, segure = pesado)" if GameState.language == "pt" else "J / X   —   Slash (↑ up, ↓ pogo air, hold = heavy)",
				"Shift / K / L   —   Dash Espectral (i-frames)" if GameState.language == "pt" else "Shift / K / L   —   Spectral Dash (i-frames)",
				"Q / Z   —   Aparar (Parry & refletir orbes)" if GameState.language == "pt" else "Q / Z   —   Parry (Deflect strikes & orbs)",
				"H / R   —   Curar com Eco (35 Eco)" if GameState.language == "pt" else "H / R   —   Focus Heal (35 Echo)",
				"E   —   Pulso de Eco (25 Eco)" if GameState.language == "pt" else "E   —   Echo Pulse (25 Echo)",
				"F / Enter   —   Interagir (Santuário / Altar / Baú)" if GameState.language == "pt" else "F / Enter   —   Interact (Shrine / Altar / Chest)",
				"M / I / T / B   —   Mapa / Itens / Árvore / Códice" if GameState.language == "pt" else "M / I / T / B   —   Map / Inv / Skills / Codex",
			]
			for line: String in lines:
				_tab_content.add_child(UiTheme.make_label(line, 15, UiTheme.TEXT_MUTED))

func _add_slider(key: String, label_text: String) -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	var lbl := UiTheme.make_label(label_text, 17, UiTheme.TEXT)
	lbl.custom_minimum_size = Vector2(200, 0)
	row.add_child(lbl)
	var slider := HSlider.new()
	slider.min_value = 0.0
	slider.max_value = 1.0
	slider.step = 0.02
	slider.value = float(SaveManager.settings.get(key, 0.8))
	slider.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(slider)
	var val := UiTheme.make_label("%d%%" % int(round(slider.value * 100.0)), 16, UiTheme.CYAN)
	val.custom_minimum_size = Vector2(54, 0)
	row.add_child(val)
	slider.value_changed.connect(func(v: float) -> void:
		SaveManager.settings[key] = v
		val.text = "%d%%" % int(round(v * 100.0))
		AudioManager.apply_settings())
	_tab_content.add_child(row)

func _add_toggle(key: String, label_text: String) -> void:
	var row := HBoxContainer.new()
	var lbl := UiTheme.make_label(label_text, 17, UiTheme.TEXT)
	lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(lbl)
	var toggle := UiTheme.make_button("", 14, Vector2(140, 38), false)
	toggle.toggle_mode = true
	toggle.button_pressed = bool(SaveManager.settings.get(key, true))
	var sync := func() -> void:
		var on: bool = toggle.button_pressed
		toggle.text = ("● ATIVADO" if on else "○ DESATIVADO") if GameState.language == "pt" else ("● ON" if on else "○ OFF")
		toggle.add_theme_color_override("font_color", UiTheme.CYAN if on else UiTheme.TEXT_MUTED)
	sync.call()
	toggle.toggled.connect(func(on: bool) -> void:
		SaveManager.settings[key] = on
		sync.call()
		AudioManager.play("ui"))
	row.add_child(toggle)
	_tab_content.add_child(row)

func _on_reset() -> void:
	SaveManager.settings = {
		"music": 0.8, "sfx": 0.85, "voices": 0.8, "ambient": 0.65,
		"night_mode": true, "vibration": true, "screen_shake": true,
		"touch_opacity": 0.85, "language": GameState.language,
	}
	SaveManager.save_settings()
	AudioManager.apply_settings()
	AudioManager.play("ui")
	_rebuild_tab()
	settings_applied.emit()

func _on_apply() -> void:
	SaveManager.save_settings()
	AudioManager.apply_settings()
	AudioManager.play("ui")
	settings_applied.emit()
	closed.emit()
