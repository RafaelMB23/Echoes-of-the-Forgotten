class_name TouchControls
extends CanvasLayer
## Analogico virtual + botoes circulares com os icones recortados do
## painel de referencias do Rafael (moldura dourada, icone azul),
## nas posicoes do painel de gameplay: habilidade/atacar/esquivar
## embaixo a direita, pular acima, pausa no topo direito.

signal pause_pressed

var player: Warden = null
var _joy_base: Control
var _joy_knob: Control
var _joy_touch_id: int = -1
var _joy_center: Vector2 = Vector2(150, 560)

func _ready() -> void:
	layer = 10
	# Analogico cinza translucido, como na foto.
	_joy_base = _circle(Color(0.45, 0.48, 0.55, 0.20), Color(0.8, 0.82, 0.88, 0.28), 124.0)
	_joy_base.position = _joy_center - Vector2(62, 62)
	add_child(_joy_base)
	_joy_knob = _circle(Color(0.55, 0.57, 0.62, 0.45), Color(0.85, 0.87, 0.92, 0.4), 56.0)
	_joy_knob.position = _joy_center - Vector2(28, 28)
	add_child(_joy_knob)
	_add_icon_button("icon_habilidade", Vector2(952, 548), 96.0, func() -> void: if player != null: player.press_ability())
	_add_icon_button("icon_atacar", Vector2(1072, 548), 104.0, func() -> void: if player != null: player.press_attack())
	_add_icon_button("icon_esquivar", Vector2(1196, 566), 76.0, func() -> void: if player != null: player.press_dash())
	_add_icon_button("icon_pular", Vector2(1168, 436), 88.0, func() -> void: if player != null: player.press_jump())
	_add_icon_button("icon_pausa", Vector2(1196, 20), 64.0, func() -> void: pause_pressed.emit())

func _circle(bg: Color, border_color: Color, diameter: float) -> Panel:
	var panel := Panel.new()
	var style := StyleBoxFlat.new()
	style.bg_color = bg
	style.border_color = border_color
	style.set_border_width_all(2)
	style.set_corner_radius_all(int(diameter / 2.0))
	panel.add_theme_stylebox_override("panel", style)
	panel.size = Vector2(diameter, diameter)
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return panel

func _add_icon_button(icon_name: String, pos: Vector2, diameter: float, action: Callable) -> void:
	var button := TextureButton.new()
	var tex: Texture2D = load("res://assets/ui/icons/" + icon_name + ".png")
	button.texture_normal = tex
	button.texture_pressed = tex
	button.texture_hover = tex
	button.ignore_texture_size = true
	button.stretch_mode = TextureButton.STRETCH_KEEP_ASPECT_CENTERED
	button.custom_minimum_size = Vector2(diameter, diameter)
	button.size = Vector2(diameter, diameter)
	button.position = pos
	button.modulate = Color(1, 1, 1, 0.92)
	button.button_down.connect(func() -> void:
		button.modulate = Color(1.25, 1.25, 1.35, 1.0)
		action.call())
	button.button_up.connect(func() -> void: button.modulate = Color(1, 1, 1, 0.92))
	add_child(button)

func _input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		var touch: InputEventScreenTouch = event
		if touch.pressed and touch.position.distance_to(_joy_center) < 130.0 and _joy_touch_id == -1:
			_joy_touch_id = touch.index
			_update_joy(touch.position)
		elif not touch.pressed and touch.index == _joy_touch_id:
			_joy_touch_id = -1
			_update_joy(_joy_center)
	elif event is InputEventScreenDrag:
		var drag: InputEventScreenDrag = event
		if drag.index == _joy_touch_id:
			_update_joy(drag.position)

func _update_joy(pos: Vector2) -> void:
	var offset: Vector2 = pos - _joy_center
	if offset.length() > 58.0:
		offset = offset.normalized() * 58.0
	_joy_knob.position = _joy_center + offset - Vector2(28, 28)
	if player != null:
		player.touch_axis = clampf(offset.x / 58.0, -1.0, 1.0) if absf(offset.x) > 10.0 else 0.0
