class_name Hud
extends CanvasLayer
## HUD igual ao painel de gameplay da referencia: retrato circular do
## Warden recortado da foto + barra de vida vermelha e barra de energia
## azul com moldura dourada, no canto superior esquerdo.

var _health_bar: ProgressBar
var _energy_bar: ProgressBar
var _message: Label
var _fragments: Label

func _ready() -> void:
	layer = 9
	var portrait := TextureRect.new()
	portrait.texture = load("res://assets/ui/hud_portrait.png")
	portrait.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	portrait.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	portrait.position = Vector2(22, 16)
	portrait.size = Vector2(104, 104)
	add_child(portrait)
	_health_bar = _bar(Vector2(140, 36), Vector2(340, 17), Color(0.88, 0.14, 0.20))
	_energy_bar = _bar(Vector2(140, 60), Vector2(285, 13), Color(0.16, 0.62, 1.0))
	_fragments = UiTheme.make_label("✦ Fragmentos: 0", 20, UiTheme.CYAN)
	_fragments.position = Vector2(142, 84)
	add_child(_fragments)
	_message = UiTheme.make_label("", 26, UiTheme.GOLD)
	_message.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_message.position = Vector2(-420, 126)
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
	bg.bg_color = Color(0.02, 0.03, 0.08, 0.9)
	bg.border_color = UiTheme.GOLD
	bg.set_border_width_all(2)
	bg.set_corner_radius_all(3)
	var fg := StyleBoxFlat.new()
	fg.bg_color = fill
	fg.set_corner_radius_all(2)
	fg.shadow_color = Color(fill.r, fill.g, fill.b, 0.7)
	fg.shadow_size = 6
	bar.add_theme_stylebox_override("background", bg)
	bar.add_theme_stylebox_override("fill", fg)
	add_child(bar)
	# Losango dourado na ponta da barra, como na foto.
	var diamond := Panel.new()
	var dstyle := StyleBoxFlat.new()
	dstyle.bg_color = Color(0.10, 0.16, 0.34, 0.95)
	dstyle.border_color = UiTheme.GOLD
	dstyle.set_border_width_all(2)
	dstyle.set_corner_radius_all(3)
	diamond.add_theme_stylebox_override("panel", dstyle)
	diamond.size = Vector2(20, 20)
	diamond.position = pos + Vector2(bar_size.x - 4, bar_size.y / 2.0 - 10)
	diamond.rotation = deg_to_rad(45.0)
	diamond.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(diamond)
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
