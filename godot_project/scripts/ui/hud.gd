class_name Hud
extends CanvasLayer
## HUD: retrato, vida (vermelho) e Echo Energy (ciano), estilo referencia.

var _health_bar: ProgressBar
var _energy_bar: ProgressBar
var _message: Label
var _fragments: Label

func _ready() -> void:
	layer = 9
	var portrait := TextureRect.new()
	portrait.texture = load("res://assets/characters/warden/idle.png")
	portrait.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	portrait.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	portrait.position = Vector2(18, 12)
	portrait.size = Vector2(72, 88)
	add_child(portrait)
	_health_bar = _bar(Vector2(98, 24), Vector2(340, 22), Color(0.85, 0.16, 0.22))
	_energy_bar = _bar(Vector2(98, 54), Vector2(280, 16), Color(0.2, 0.75, 1.0))
	_fragments = UiTheme.make_label("✦ Fragmentos: 0", 20, UiTheme.CYAN)
	_fragments.position = Vector2(98, 80)
	add_child(_fragments)
	_message = UiTheme.make_label("", 26, UiTheme.GOLD)
	_message.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_message.position = Vector2(-420, 96)
	_message.size = Vector2(840, 44)
	_message.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	add_child(_message)

func _bar(pos: Vector2, bar_size: Vector2, fill: Color) -> ProgressBar:
	var bar := ProgressBar.new()
	bar.position = pos
	bar.size = bar_size
	bar.min_value = 0.0
	bar.max_value = 100.0
	bar.value = 100.0
	bar.show_percentage = false
	var bg := StyleBoxFlat.new()
	bg.bg_color = Color(0.02, 0.04, 0.1, 0.85)
	bg.border_color = UiTheme.GOLD
	bg.set_border_width_all(2)
	bg.set_corner_radius_all(6)
	var fg := StyleBoxFlat.new()
	fg.bg_color = fill
	fg.set_corner_radius_all(6)
	bar.add_theme_stylebox_override("background", bg)
	bar.add_theme_stylebox_override("fill", fg)
	add_child(bar)
	return bar

func set_health(current: float, maximum: float) -> void:
	_health_bar.max_value = maximum
	_health_bar.value = current

func set_energy(current: float, maximum: float) -> void:
	_energy_bar.max_value = maximum
	_energy_bar.value = current

func set_fragments(count: int) -> void:
	_fragments.text = "✦ Fragmentos: " + str(count)

func show_message(text: String, seconds: float = 3.5) -> void:
	_message.text = text
	_message.modulate.a = 1.0
	var tween: Tween = create_tween()
	tween.tween_interval(seconds)
	tween.tween_property(_message, "modulate:a", 0.0, 0.8)
