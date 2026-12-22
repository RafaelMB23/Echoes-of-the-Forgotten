class_name TouchControls
extends CanvasLayer
## Analogico virtual + botoes de acao multitouch (estilo referencia).

signal pause_pressed

var player: Warden = null
var _joy_base: Control
var _joy_knob: Control
var _joy_touch_id: int = -1
var _joy_center: Vector2 = Vector2(150, 560)

func _ready() -> void:
	layer = 10
	_joy_base = _circle(Color(0.05, 0.1, 0.22, 0.55), UiTheme.GOLD, 150.0)
	_joy_base.position = _joy_center - Vector2(75, 75)
	add_child(_joy_base)
	_joy_knob = _circle(Color(0.35, 0.85, 1.0, 0.65), UiTheme.CYAN, 64.0)
	_joy_knob.position = _joy_center - Vector2(32, 32)
	add_child(_joy_knob)
	_add_action_button("⚔", Vector2(1128, 520), 92.0, func() -> void: if player != null: player.press_attack())
	_add_action_button("⬆", Vector2(1018, 596), 82.0, func() -> void: if player != null: player.press_jump())
	_add_action_button("»", Vector2(1172, 404), 76.0, func() -> void: if player != null: player.press_dash())
	_add_action_button("✦", Vector2(1046, 452), 72.0, func() -> void: if player != null: player.press_ability())
	var pause_button: Button = UiTheme.make_button("❚❚", 24)
	pause_button.custom_minimum_size = Vector2(64, 56)
	pause_button.position = Vector2(1192, 18)
	pause_button.pressed.connect(func() -> void: pause_pressed.emit())
	add_child(pause_button)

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

func _add_action_button(text: String, pos: Vector2, diameter: float, action: Callable) -> void:
	var button: Button = UiTheme.make_button(text, 34)
	button.custom_minimum_size = Vector2(diameter, diameter)
	button.size = Vector2(diameter, diameter)
	button.position = pos
	for style_name: String in ["normal", "hover", "pressed"]:
		var style: StyleBoxFlat = button.get_theme_stylebox(style_name).duplicate() as StyleBoxFlat
		style.set_corner_radius_all(int(diameter / 2.0))
		style.bg_color.a = 0.72
		button.add_theme_stylebox_override(style_name, style)
	button.button_down.connect(action)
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
	_joy_knob.position = _joy_center + offset - Vector2(32, 32)
	if player != null:
		player.touch_axis = clampf(offset.x / 58.0, -1.0, 1.0) if absf(offset.x) > 10.0 else 0.0
