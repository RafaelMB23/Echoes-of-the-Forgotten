class_name TouchControls
extends CanvasLayer
## Analogico virtual + botoes circulares com os icones recortados do
## painel de referencias do Rafael (moldura dourada, icone azul).
## Layout ancorado nos cantos (funciona em proporcoes vizinhas a
## 1280x720): pausa isolado no topo direito, cluster de acao no
## canto inferior direito com respiro entre os botoes (sem
## sobreposicao visual nem de area de toque) e analogico a esquerda.

signal pause_pressed

var player: Warden = null
var _joy_base: Control
var _joy_knob: Control
var _joy_touch_id: int = -1
var _joy_center: Vector2 = Vector2(150, 560)

func _ready() -> void:
	layer = 10
	# Analogico cinza translucido, como na foto.
	_joy_base = _circle(Color(0.45, 0.48, 0.55, 0.13), Color(0.8, 0.82, 0.88, 0.22), 104.0)
	add_child(_joy_base)
	_joy_knob = _circle(Color(0.55, 0.57, 0.62, 0.34), Color(0.85, 0.87, 0.92, 0.32), 48.0)
	add_child(_joy_knob)
	_update_joy_layout()
	get_viewport().size_changed.connect(_update_joy_layout)
	# Cluster de acao: posicoes relativas ao canto inferior direito.
	# Diametros e vao minimo de 24px entre qualquer par de botoes.
	_add_icon_button("icon_habilidade", Vector2(-352, -132), 88.0, func() -> void: if player != null: player.press_ability())
	_add_icon_button("icon_atacar", Vector2(-236, -144), 100.0, func() -> void: if player != null: player.press_attack())
	_add_icon_button("icon_esquivar", Vector2(-108, -124), 76.0, func() -> void: if player != null: player.press_dash())
	_add_icon_button("icon_pular", Vector2(-124, -268), 88.0, func() -> void: if player != null: player.press_jump())
	# Pausa isolado no topo direito, longe do cluster.
	_add_icon_button("icon_pausa", Vector2(-84, 20), 60.0, func() -> void: pause_pressed.emit(), true)

func _update_joy_layout() -> void:
	var view: Vector2 = get_viewport().get_visible_rect().size
	_joy_center = Vector2(104, view.y - 104)
	_joy_base.position = _joy_center - Vector2(52, 52)
	_joy_knob.position = _joy_center - Vector2(24, 24)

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

func _add_icon_button(icon_name: String, corner_offset: Vector2, diameter: float, action: Callable, top_right: bool = false) -> void:
	var button := TextureButton.new()
	var tex: Texture2D = load("res://assets/ui/icons/" + icon_name + ".png")
	button.texture_normal = tex
	button.texture_pressed = tex
	button.texture_hover = tex
	button.ignore_texture_size = true
	button.stretch_mode = TextureButton.STRETCH_KEEP_ASPECT_CENTERED
	button.custom_minimum_size = Vector2(diameter, diameter)
	button.size = Vector2(diameter, diameter)
	button.anchor_left = 1.0
	button.anchor_right = 1.0
	button.anchor_top = 0.0 if top_right else 1.0
	button.anchor_bottom = 0.0 if top_right else 1.0
	button.offset_left = corner_offset.x
	button.offset_top = corner_offset.y
	button.offset_right = corner_offset.x + diameter
	button.offset_bottom = corner_offset.y + diameter
	button.modulate = Color(1, 1, 1, 0.95)
	button.button_down.connect(func() -> void:
		button.modulate = Color(1.25, 1.25, 1.35, 1.0)
		action.call())
	button.button_up.connect(func() -> void: button.modulate = Color(1, 1, 1, 0.95))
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
	if offset.length() > 44.0:
		offset = offset.normalized() * 44.0
	_joy_knob.position = _joy_center + offset - Vector2(24, 24)
	if player != null:
		player.touch_axis = clampf(offset.x / 44.0, -1.0, 1.0) if absf(offset.x) > 10.0 else 0.0
