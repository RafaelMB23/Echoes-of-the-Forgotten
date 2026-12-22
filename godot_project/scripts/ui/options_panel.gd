class_name OptionsPanel
extends Control
## Tela de Opcoes igual a foto do Rafael: a propria imagem dele e o
## fundo/moldura (moldura dourada, titulo OPCOES, categorias, rotulos)
## e os controles funcionais ficam por cima, alinhados aos da foto.

signal closed

const PANEL_SIZE: Vector2 = Vector2(940, 695)
const S: float = 940.0 / 711.0 ## escala foto -> painel

var _sliders: Dictionary = {}
var _note: Label

func _ready() -> void:
	custom_minimum_size = PANEL_SIZE
	size = PANEL_SIZE
	var frame := TextureRect.new()
	frame.texture = load("res://assets/ui/options_frame.jpg")
	frame.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	frame.stretch_mode = TextureRect.STRETCH_SCALE
	frame.size = PANEL_SIZE
	add_child(frame)
	# Sliders sobre os da foto (Musica/Efeitos/Vozes/Ambiente)
	_add_slider("music", 135.0)
	_add_slider("sfx", 185.0)
	_add_slider("voices", 235.0)
	_add_slider("ambient", 285.0)
	# Toggles Modo Noturno / Vibracao
	_add_toggle("night_mode", 347.0)
	_add_toggle("vibration", 397.0)
	# Botoes transparentes sobre Restaurar Padroes / Aplicar / X
	_add_hotspot(Rect2(168, 442, 200, 50), _on_reset)
	_add_hotspot(Rect2(392, 442, 156, 50), _on_apply)
	_add_hotspot(Rect2(642, 52, 48, 48), func() -> void: closed.emit())
	# Categorias: Audio ja vem destacado na foto; as demais avisam.
	var cats: Array[String] = ["Vídeo", "Controles", "Idioma", "Jogo", "Sobre"]
	for i: int in cats.size():
		var cat: String = cats[i]
		_add_hotspot(Rect2(32, 168 + i * 56, 150, 50), func() -> void:
			_note.text = cat + ": ajustes completos nas próximas etapas. Áudio e toggles já funcionam e salvam.")
	_note = UiTheme.make_label("", 16, Color(0.75, 0.85, 1.0))
	_note.position = Vector2(250 * S, 505 * S)
	_note.size = Vector2(430 * S, 24)
	_note.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	add_child(_note)

func _cover(rect: Rect2) -> void:
	## Retangulo escuro para cobrir o controle desenhado na foto.
	var cover := ColorRect.new()
	cover.color = Color(0.016, 0.043, 0.075, 1.0)
	cover.position = rect.position * S
	cover.size = rect.size * S
	add_child(cover)

func _add_slider(key: String, center_y: float) -> void:
	var slider := HSlider.new()
	slider.min_value = 0.0
	slider.max_value = 1.0
	slider.step = 0.01
	slider.value = float(SaveManager.settings.get(key, 0.8))
	slider.position = Vector2(400 * S, (center_y - 14) * S)
	slider.size = Vector2(178 * S, 28 * S)
	var track := StyleBoxFlat.new()
	track.bg_color = Color(0.02, 0.05, 0.12, 1.0)
	track.border_color = Color(0.1, 0.35, 0.6, 0.9)
	track.set_border_width_all(1)
	track.set_corner_radius_all(5)
	track.content_margin_top = 5
	track.content_margin_bottom = 5
	var fill := StyleBoxFlat.new()
	fill.bg_color = Color(0.15, 0.75, 1.0, 1.0)
	fill.set_corner_radius_all(5)
	fill.content_margin_top = 5
	fill.content_margin_bottom = 5
	fill.shadow_color = Color(0.2, 0.8, 1.0, 0.9)
	fill.shadow_size = 8
	slider.add_theme_stylebox_override("slider", track)
	slider.add_theme_stylebox_override("grabber_area", fill)
	slider.add_theme_stylebox_override("grabber_area_highlight", fill)
	add_child(slider)
	var value_label: Label = UiTheme.make_label(str(int(slider.value * 100.0)) + "%", 24, Color(0.92, 0.95, 1.0))
	value_label.position = Vector2(588 * S, (center_y - 15) * S)
	value_label.size = Vector2(58 * S, 30 * S)
	add_child(value_label)
	slider.value_changed.connect(func(v: float) -> void:
		value_label.text = str(int(v * 100.0)) + "%"
		SaveManager.settings[key] = v
		AudioManager.apply_settings())
	_sliders[key] = slider

func _add_toggle(key: String, center_y: float) -> void:
	var toggle := Button.new()
	toggle.toggle_mode = true
	toggle.button_pressed = bool(SaveManager.settings.get(key, true))
	toggle.alignment = HORIZONTAL_ALIGNMENT_LEFT
	toggle.position = Vector2(522 * S, (center_y - 16) * S)
	toggle.size = Vector2(126 * S, 32 * S)
	toggle.add_theme_font_size_override("font_size", 21)
	toggle.add_theme_color_override("font_color", Color(0.92, 0.95, 1.0))
	toggle.add_theme_color_override("font_hover_color", Color.WHITE)
	toggle.add_theme_stylebox_override("normal", StyleBoxEmpty.new())
	toggle.add_theme_stylebox_override("hover", StyleBoxEmpty.new())
	toggle.add_theme_stylebox_override("pressed", StyleBoxEmpty.new())
	toggle.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	_refresh_toggle(toggle)
	toggle.toggled.connect(func(on: bool) -> void:
		SaveManager.settings[key] = on
		_refresh_toggle(toggle))
	add_child(toggle)

func _refresh_toggle(toggle: Button) -> void:
	toggle.text = "●  Ativado" if toggle.button_pressed else "○  Desativado"
	toggle.add_theme_color_override("font_color", UiTheme.CYAN if toggle.button_pressed else Color(0.6, 0.65, 0.78))

func _add_hotspot(rect: Rect2, action: Callable) -> void:
	var button := Button.new()
	button.position = rect.position * S
	button.size = rect.size * S
	button.add_theme_stylebox_override("normal", StyleBoxEmpty.new())
	button.add_theme_stylebox_override("hover", StyleBoxEmpty.new())
	button.add_theme_stylebox_override("pressed", StyleBoxEmpty.new())
	button.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	button.pressed.connect(action)
	add_child(button)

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
