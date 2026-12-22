class_name Hud
extends CanvasLayer
## HUD no estilo das referencias: retrato circular do Warden com anel
## dourado ornamentado + barras elaboradas de vida (rubi) e energia
## (ciano), com moldura de bronze/dourado envelhecido, gema na ponta,
## segmentacao, brilho e barra fantasma de dano.

class OrnateBar:
	extends Control
	var max_value: float = 100.0
	var value: float = 100.0
	var ghost_value: float = 100.0
	var display_value: float = 100.0
	var deep: Color
	var main: Color
	var bright: Color
	var gem: Color
	var pulse_low: bool = false
	var _ghost_delay: float = 0.0
	var _time: float = 0.0

	func setup(p_deep: Color, p_main: Color, p_bright: Color, p_gem: Color, p_pulse: bool) -> void:
		deep = p_deep
		main = p_main
		bright = p_bright
		gem = p_gem
		pulse_low = p_pulse
		mouse_filter = Control.MOUSE_FILTER_IGNORE

	func set_value(current: float, maximum: float) -> void:
		max_value = maxf(maximum, 1.0)
		var new_value: float = clampf(current, 0.0, max_value)
		if new_value < value:
			_ghost_delay = 0.45
		else:
			ghost_value = maxf(ghost_value, new_value)
		value = new_value
		queue_redraw()

	func _process(delta: float) -> void:
		_time += delta
		var dirty: bool = false
		if absf(display_value - value) > 0.05:
			display_value = move_toward(display_value, value, max_value * delta * 1.6)
			dirty = true
		if _ghost_delay > 0.0:
			_ghost_delay -= delta
		elif ghost_value > value + 0.05:
			ghost_value = move_toward(ghost_value, value, max_value * delta * 0.55)
			dirty = true
		if pulse_low and value / max_value < 0.3:
			dirty = true
		if dirty:
			queue_redraw()

	func _shape(inset: float, frac: float = 1.0) -> PackedVector2Array:
		var w: float = size.x
		var h: float = size.y
		var right: float = inset + (w - inset * 2.0) * frac
		var tip: float = minf(16.0, h * 0.55)
		if frac >= 0.999:
			return PackedVector2Array([
				Vector2(inset + 9, inset), Vector2(w - inset - tip, inset),
				Vector2(w - inset, h / 2.0), Vector2(w - inset - tip, h - inset),
				Vector2(inset + 9, h - inset), Vector2(inset, h / 2.0)])
		var slant: float = minf(7.0, h * 0.3)
		return PackedVector2Array([
			Vector2(inset + 9, inset), Vector2(right - slant, inset),
			Vector2(right, h / 2.0), Vector2(right - slant, h - inset),
			Vector2(inset + 9, h - inset), Vector2(inset, h / 2.0)])

	func _outline(points: PackedVector2Array, color: Color, width: float) -> void:
		var closed := PackedVector2Array(points)
		closed.append(points[0])
		draw_polyline(closed, color, width, true)

	func _diamond(center: Vector2, radius: float, fill: Color, edge: Color) -> void:
		var pts := PackedVector2Array([
			center + Vector2(0, -radius), center + Vector2(radius * 0.72, 0),
			center + Vector2(0, radius), center + Vector2(-radius * 0.72, 0)])
		draw_colored_polygon(pts, fill)
		_outline(pts, edge, 1.6)
		draw_circle(center + Vector2(-radius * 0.18, -radius * 0.22), radius * 0.2, Color(1, 1, 1, 0.85))

	func _draw() -> void:
		var w: float = size.x
		var h: float = size.y
		var gold_dark := Color(0.32, 0.22, 0.10)
		var gold := Color(0.78, 0.60, 0.30)
		var gold_light := Color(0.98, 0.85, 0.52)
		# Sombra suave
		var shadow := PackedVector2Array()
		for p in _shape(1.0):
			shadow.append(p + Vector2(0, 5))
		draw_colored_polygon(shadow, Color(0, 0, 0, 0.45))
		# Moldura externa de bronze/dourado em camadas (bevel)
		draw_colored_polygon(_shape(0.0), Color(0.13, 0.09, 0.05, 0.98))
		_outline(_shape(1.5), gold_dark, 3.0)
		_outline(_shape(3.0), gold, 2.2)
		_outline(_shape(4.5), gold_light, 1.0)
		# Cavidade escura translucida
		draw_colored_polygon(_shape(6.0), Color(0.015, 0.03, 0.07, 0.92))
		# Barra fantasma (dano recente)
		var ghost_frac: float = clampf(ghost_value / max_value, 0.0, 1.0)
		if ghost_frac > 0.001:
			draw_colored_polygon(_shape(7.0, ghost_frac), Color(1.0, 0.80, 0.50, 0.50))
		# Preenchimento com gradiente vertical e brilho
		var frac: float = clampf(display_value / max_value, 0.0, 1.0)
		if frac > 0.001:
			var pulse: float = 1.0
			if pulse_low and frac < 0.3:
				pulse = 0.78 + 0.22 * sin(_time * 7.0)
			draw_colored_polygon(_shape(7.0, frac), Color(main.r, main.g, main.b, pulse))
			var inner_w: float = (w - 14.0) * frac
			var strips: int = int(h) - 14
			for i in range(maxi(strips, 1)):
				var t: float = float(i) / float(maxi(strips - 1, 1))
				var col: Color
				if t < 0.45:
					col = bright.lerp(main, t / 0.45)
					col.a = 0.55 * pulse
				else:
					col = main.lerp(deep, (t - 0.45) / 0.55)
					col.a = 0.65 * pulse
				var y: float = 7.5 + float(i)
				var taper: float = 9.0 * absf(t - 0.5) * 2.0
				draw_line(Vector2(12.0 + taper * 0.4, y), Vector2(7.0 + inner_w - taper * 0.35, y), col, 1.4)
			# Linha de brilho superior
			draw_line(Vector2(16, 9.5), Vector2(5.0 + inner_w, 9.5), Color(1, 1, 1, 0.55 * pulse), 1.6)
			# Brilho na ponta do preenchimento
			if frac < 0.999:
				var tip_x: float = 7.0 + inner_w
				draw_circle(Vector2(tip_x, h / 2.0), h * 0.34, Color(bright.r, bright.g, bright.b, 0.35))
				draw_circle(Vector2(tip_x, h / 2.0), h * 0.16, Color(1, 1, 1, 0.7))
		# Segmentacao sutil a cada 10%
		for i in range(1, 10):
			var x: float = 7.0 + (w - 14.0) * float(i) / 10.0
			draw_line(Vector2(x, 8), Vector2(x - 3, h - 8), Color(0, 0, 0, 0.38), 2.0)
			draw_line(Vector2(x + 1.4, 8), Vector2(x - 1.6, h - 8), Color(gold.r, gold.g, gold.b, 0.35), 1.0)
			_diamond(Vector2(x, 3.2), 3.4, gold_dark, gold_light)
			_diamond(Vector2(x, h - 3.2), 3.4, gold_dark, gold_light)
		# Rebites e ornamentos das pontas
		_diamond(Vector2(9, h / 2.0), h * 0.30, Color(0.10, 0.14, 0.30), gold_light)
		_diamond(Vector2(9, h / 2.0), h * 0.16, gem, gold)
		# Gema na ponta direita, como na foto
		var gem_center := Vector2(w - 9, h / 2.0)
		_diamond(gem_center, h * 0.52, Color(0.08, 0.10, 0.24), gold_light)
		_diamond(gem_center, h * 0.36, gem, gold)
		_diamond(gem_center, h * 0.17, bright, Color(1, 1, 1, 0.8))
		draw_line(gem_center + Vector2(-h * 0.62, 0), gem_center + Vector2(h * 0.62, 0), Color(1, 1, 1, 0.35), 1.2)
		draw_line(gem_center + Vector2(0, -h * 0.62), gem_center + Vector2(0, h * 0.62), Color(1, 1, 1, 0.35), 1.2)

class PortraitRing:
	extends Control
	func _ready() -> void:
		mouse_filter = Control.MOUSE_FILTER_IGNORE

	func _draw() -> void:
		var center: Vector2 = size / 2.0
		var radius: float = size.x / 2.0 - 4.0
		var gold := Color(0.80, 0.62, 0.32)
		var gold_light := Color(0.98, 0.86, 0.54)
		draw_arc(center, radius, 0, TAU, 72, Color(0.25, 0.17, 0.08), 7.0, true)
		draw_arc(center, radius, 0, TAU, 72, gold, 3.4, true)
		draw_arc(center, radius - 4.0, 0, TAU, 72, Color(gold_light.r, gold_light.g, gold_light.b, 0.65), 1.2, true)
		for i in range(8):
			var ang: float = TAU * float(i) / 8.0 + PI / 8.0
			var pos: Vector2 = center + Vector2(cos(ang), sin(ang)) * radius
			var r: float = 6.5 if i % 2 == 0 else 4.5
			var pts := PackedVector2Array([
				pos + Vector2(0, -r), pos + Vector2(r * 0.7, 0),
				pos + Vector2(0, r), pos + Vector2(-r * 0.7, 0)])
			draw_colored_polygon(pts, Color(0.10, 0.16, 0.34))
			var closed := PackedVector2Array(pts)
			closed.append(pts[0])
			draw_polyline(closed, gold_light, 1.4, true)
		# Gema ciano inferior e espinho superior
		var bottom: Vector2 = center + Vector2(0, radius)
		var bpts := PackedVector2Array([
			bottom + Vector2(0, -10), bottom + Vector2(7, 0),
			bottom + Vector2(0, 12), bottom + Vector2(-7, 0)])
		draw_colored_polygon(bpts, Color(0.15, 0.65, 1.0))
		var bclosed := PackedVector2Array(bpts)
		bclosed.append(bpts[0])
		draw_polyline(bclosed, gold_light, 1.6, true)
		draw_circle(bottom + Vector2(-2, -3), 2.2, Color(1, 1, 1, 0.9))

var _health_bar: OrnateBar
var _energy_bar: OrnateBar
var _message: Label
var _fragments: Label
var _banner: Panel

func _ready() -> void:
	layer = 9
	# Painel translucido unico atras de retrato + barras + fragmentos,
	# para o conjunto nao se misturar com o cenario.
	var backdrop := Panel.new()
	var bstyle := StyleBoxFlat.new()
	bstyle.bg_color = Color(0.01, 0.03, 0.09, 0.42)
	bstyle.border_color = Color(0.78, 0.60, 0.30, 0.35)
	bstyle.set_border_width_all(1)
	bstyle.set_corner_radius_all(18)
	backdrop.add_theme_stylebox_override("panel", bstyle)
	backdrop.position = Vector2(8, 6)
	backdrop.size = Vector2(540, 138)
	backdrop.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(backdrop)
	var portrait := TextureRect.new()
	portrait.texture = load("res://assets/ui/hud_portrait.png")
	portrait.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	portrait.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	portrait.position = Vector2(16, 12)
	portrait.size = Vector2(116, 116)
	portrait.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(portrait)
	var ring := PortraitRing.new()
	ring.position = Vector2(10, 6)
	ring.size = Vector2(128, 128)
	add_child(ring)
	_health_bar = OrnateBar.new()
	_health_bar.setup(Color(0.32, 0.02, 0.06), Color(0.78, 0.08, 0.16), Color(1.0, 0.38, 0.42), Color(0.92, 0.10, 0.24), true)
	_health_bar.position = Vector2(150, 26)
	_health_bar.size = Vector2(380, 36)
	add_child(_health_bar)
	_energy_bar = OrnateBar.new()
	_energy_bar.setup(Color(0.02, 0.10, 0.38), Color(0.05, 0.42, 0.95), Color(0.45, 0.90, 1.0), Color(0.15, 0.70, 1.0), false)
	_energy_bar.position = Vector2(150, 70)
	_energy_bar.size = Vector2(322, 27)
	add_child(_energy_bar)
	_fragments = UiTheme.make_label("✦ Fragmentos: 0", 20, UiTheme.CYAN)
	_fragments.position = Vector2(154, 108)
	add_child(_fragments)
	var banner := Panel.new()
	var mstyle := StyleBoxFlat.new()
	mstyle.bg_color = Color(0.01, 0.03, 0.09, 0.55)
	mstyle.border_color = Color(0.78, 0.60, 0.30, 0.45)
	mstyle.set_border_width_all(1)
	mstyle.set_corner_radius_all(14)
	banner.add_theme_stylebox_override("panel", mstyle)
	banner.set_anchors_preset(Control.PRESET_CENTER_TOP)
	banner.position = Vector2(-80, 16)
	banner.size = Vector2(560, 76)
	banner.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(banner)
	_message = UiTheme.make_label("", 23, UiTheme.GOLD)
	_message.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_message.position = Vector2(-70, 22)
	_message.size = Vector2(540, 64)
	_message.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_message.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	add_child(_message)
	_banner = banner

func set_health(current: float, maximum: float) -> void:
	_health_bar.set_value(current, maximum)

func set_energy(current: float, maximum: float) -> void:
	_energy_bar.set_value(current, maximum)

func set_fragments(count: int) -> void:
	_fragments.text = "✦ Fragmentos: " + str(count)

func show_message(text: String, seconds: float = 3.5) -> void:
	_message.text = text
	_message.modulate.a = 1.0
	_banner.modulate.a = 1.0
	_banner.visible = true
	var tween: Tween = create_tween()
	tween.tween_interval(seconds)
	tween.tween_property(_message, "modulate:a", 0.0, 0.8)
	tween.parallel().tween_property(_banner, "modulate:a", 0.0, 0.8)
