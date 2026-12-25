class_name TouchControls
extends CanvasLayer
## Multitouch virtual joystick + non-overlapping circular ornate buttons
## honoring Rafael's reference icon set and the touch_opacity setting.

signal pause_pressed

var player: Warden = null
var _joy_base: Control
var _joy_knob: Control
var _joy_touch_id: int = -1
var _joy_center: Vector2 = Vector2(118, 590)
var _buttons: Array[TextureButton] = []

func _ready() -> void:
	layer = 10
	_joy_base = _circle(Color(0.45, 0.48, 0.55, 0.14), Color(0.82, 0.85, 0.92, 0.26), 116.0)
	add_child(_joy_base)
	_joy_knob = _circle(Color(0.55, 0.62, 0.72, 0.36), Color(0.88, 0.92, 1.0, 0.42), 50.0)
	add_child(_joy_knob)
	_update_joy_layout()
	get_viewport().size_changed.connect(_update_joy_layout)

	# Action cluster (bottom-right, generous spacing, zero overlap)
	_add_icon_button("icon_atacar", Vector2(-218, -142), 92.0,
		func() -> void: if player != null: player.press_attack(),
		func() -> void: pass)
	_add_icon_button("icon_pular", Vector2(-112, -238), 86.0,
		func() -> void: if player != null: player.press_jump(),
		func() -> void: if player != null: player.release_jump())
	_add_icon_button("icon_esquivar", Vector2(-102, -126), 72.0,
		func() -> void: if player != null: player.press_dash(),
		func() -> void: pass)
	_add_icon_button("icon_parry", Vector2(-310, -118), 66.0,
		func() -> void: if player != null: player.press_parry(),
		func() -> void: pass)
	_add_icon_button("icon_cura", Vector2(-310, -198), 62.0,
		func() -> void: if player != null: player.press_heal(),
		func() -> void: pass)
	_add_icon_button("icon_habilidade", Vector2(-220, -242), 68.0,
		func() -> void: if player != null: player.press_pulse(),
		func() -> void: pass)
	_add_icon_button("icon_interagir", Vector2(-392, -114), 60.0,
		func() -> void: if player != null: player.interact_requested.emit(),
		func() -> void: pass)

	apply_opacity()

func apply_opacity() -> void:
	var op: float = float(SaveManager.settings.get("touch_opacity", 0.85))
	_joy_base.modulate.a = op
	_joy_knob.modulate.a = op
	for b: TextureButton in _buttons:
		b.modulate.a = op

func _update_joy_layout() -> void:
	var view: Vector2 = get_viewport().get_visible_rect().size
	_joy_center = Vector2(106, view.y - 106)
	_joy_base.position = _joy_center - Vector2(58, 58)
	_joy_knob.position = _joy_center - Vector2(25, 25)

func _circle(bg: Color, border_color: Color, diameter: float) -> Panel:
	var panel := Panel.new()
	var style := StyleBoxFlat.new()
	style.bg_color = bg
	style.border_color = border_color
	style.set_border_width_all(2)
	style.set_corner_radius_all(int(diameter * 0.5))
	panel.add_theme_stylebox_override("panel", style)
	panel.size = Vector2(diameter, diameter)
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return panel

func _add_icon_button(icon_name: String, corner_offset: Vector2, diameter: float, on_down: Callable, on_up: Callable) -> void:
	var button := TextureButton.new()
	var path: String = "res://assets/ui/icons/" + icon_name + ".png"
	if ResourceLoader.exists(path):
		var tex: Texture2D = load(path)
		button.texture_normal = tex
		button.texture_pressed = tex
		button.texture_hover = tex
	button.ignore_texture_size = true
	button.stretch_mode = TextureButton.STRETCH_KEEP_ASPECT_CENTERED
	button.custom_minimum_size = Vector2(diameter, diameter)
	button.size = Vector2(diameter, diameter)
	button.anchor_left = 1.0
	button.anchor_right = 1.0
	button.anchor_top = 1.0
	button.anchor_bottom = 1.0
	button.offset_left = corner_offset.x
	button.offset_top = corner_offset.y
	button.offset_right = corner_offset.x + diameter
	button.offset_bottom = corner_offset.y + diameter
	button.button_down.connect(func() -> void:
		button.modulate = Color(1.25, 1.25, 1.38, 1.0)
		on_down.call())
	button.button_up.connect(func() -> void:
		button.modulate = Color(1, 1, 1, float(SaveManager.settings.get("touch_opacity", 0.85)))
		on_up.call())
	add_child(button)
	_buttons.append(button)

func _input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		var touch: InputEventScreenTouch = event
		if touch.pressed and touch.position.distance_to(_joy_center) < 135.0 and _joy_touch_id == -1:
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
	if offset.length() > 48.0:
		offset = offset.normalized() * 48.0
	_joy_knob.position = _joy_center + offset - Vector2(25, 25)
	if player != null:
		player.touch_axis = clampf(offset.x / 48.0, -1.0, 1.0) if absf(offset.x) > 10.0 else 0.0
		player.touch_vertical = clampf(offset.y / 48.0, -1.0, 1.0) if absf(offset.y) > 18.0 else 0.0
