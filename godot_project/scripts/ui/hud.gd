class_name Hud
extends CanvasLayer
## HUD do Warden no design enviado pelo Rafael (foto de referencia):
## retrato circular ornamentado (mascara branca, olho azul, cranio com
## chifre, runas e gemas ciano), "THE WARDEN LV. 1", barra HP vermelha
## e barra STAMINA ciano com moldura dourada ornamentada e tres gemas.
## A arte-base (assets/ui/hud_warden.png) foi gerada a partir da foto
## dele e recortada com transparencia; o Godot desenha por cima a parte
## esvaziada de cada barra (mascara escura + barra fantasma de dano) e
## os textos nitidos com os valores reais.
## Nota: STAMINA e a apresentacao do recurso Echo Energy existente
## (Warden.energy / MAX_ENERGY), conforme a foto.

# Geometria da arte em coordenadas de exibicao (imagem 1580x589 -> 540x201).
const HUD_POS := Vector2(6, 4)
const HUD_SIZE := Vector2(640, 238)
const HP_RECT := Rect2(220, 77, 382, 30) # cavidade vermelha
const ST_RECT := Rect2(223, 132, 294, 27) # cavidade ciano

class BarMask:
	extends Control
	## Mascara sobre a cavidade da barra: escurece a parte esvaziada e
	## mostra a barra fantasma ambar do dano recente.
	var max_value: float = 100.0
	var value: float = 100.0
	var ghost_value: float = 100.0
	var display_value: float = 100.0
	var pulse_low: bool = false
	var _ghost_delay: float = 0.0
	var _time: float = 0.0

	func setup(p_pulse: bool) -> void:
		pulse_low = p_pulse
		mouse_filter = Control.MOUSE_FILTER_IGNORE

	func set_value(current: float, maximum: float) -> void:
		max_value = maxf(maximum, 1.0)
		var new_value: float = clampf(current, 0.0, max_value)
		if new_value < value:
			_ghost_delay = 0.45
		else:
			ghost_value = maxf(ghost_value, new_value)
			display_value = maxf(display_value, new_value)
		value = new_value
		queue_redraw()

	func _process(delta: float) -> void:
		_time += delta
		var dirty: bool = false
		if absf(display_value - value) > 0.05:
			display_value = move_toward(display_value, value, max_value * delta * 1.8)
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

	func _draw() -> void:
		var w: float = size.x
		var h: float = size.y
		var frac: float = clampf(display_value / max_value, 0.0, 1.0)
		var ghost_frac: float = clampf(ghost_value / max_value, 0.0, 1.0)
		var fill_end: float = w * frac
		var ghost_end: float = w * ghost_frac
		# Barra fantasma ambar entre o valor atual e o dano recente.
		if ghost_end > fill_end + 0.5:
			draw_rect(Rect2(fill_end, 1, ghost_end - fill_end, h - 2), Color(1.0, 0.78, 0.42, 0.38))
		# Parte esvaziada: cavidade escura sobre a arte cheia.
		if ghost_end < w - 0.5:
			var dark := Color(0.012, 0.025, 0.06, 0.93)
			draw_rect(Rect2(ghost_end, 0, w - ghost_end, h), dark)
			# Sombra interna superior/inferior para profundidade.
			draw_rect(Rect2(ghost_end, 0, w - ghost_end, 3), Color(0, 0, 0, 0.55))
			draw_rect(Rect2(ghost_end, h - 3, w - ghost_end, 3), Color(0, 0, 0, 0.45))
			draw_line(Vector2(ghost_end, 3), Vector2(w, 3), Color(0.45, 0.65, 0.95, 0.18), 1.2)
		# Brilho na ponta do preenchimento; pulso com vida baixa.
		if frac > 0.001 and frac < 0.999:
			var a: float = 0.55
			if pulse_low and frac < 0.3:
				a = 0.35 + 0.4 * (0.5 + 0.5 * sin(_time * 7.0))
			draw_circle(Vector2(fill_end, h / 2.0), h * 0.42, Color(1, 1, 1, a * 0.35))
			draw_circle(Vector2(fill_end, h / 2.0), h * 0.18, Color(1, 1, 1, a))

var _hp_mask: BarMask
var _st_mask: BarMask
var _hp_label: Label
var _st_label: Label
var _level_label: Label
var _message: Label
var _fragments: Label
var _banner: Panel

func _ready() -> void:
	layer = 9
	var art := TextureRect.new()
	art.texture = load("res://assets/ui/hud_warden.png")
	art.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	art.stretch_mode = TextureRect.STRETCH_SCALE
	art.position = HUD_POS
	art.size = HUD_SIZE
	art.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(art)
	_hp_mask = BarMask.new()
	_hp_mask.setup(true)
	_hp_mask.position = HUD_POS + HP_RECT.position
	_hp_mask.size = HP_RECT.size
	add_child(_hp_mask)
	_st_mask = BarMask.new()
	_st_mask.setup(false)
	_st_mask.position = HUD_POS + ST_RECT.position
	_st_mask.size = ST_RECT.size
	add_child(_st_mask)
	_level_label = UiTheme.make_label("THE WARDEN  ✦  LV. 1", 24, Color(0.92, 0.80, 0.55))
	_level_label.position = HUD_POS + Vector2(226, 20)
	add_child(_level_label)
	_hp_label = UiTheme.make_label("HP 100 / 100", 21, Color(1.0, 0.96, 0.92))
	_hp_label.position = HUD_POS + Vector2(264, 79)
	add_child(_hp_label)
	_st_label = UiTheme.make_label("STAMINA 100 / 100", 19, Color(0.92, 1.0, 1.0))
	_st_label.position = HUD_POS + Vector2(264, 134)
	add_child(_st_label)
	# Contador ao lado das tres gemas ciano da arte.
	_fragments = UiTheme.make_label("✦ Fragmentos: 0", 17, UiTheme.CYAN)
	_fragments.position = HUD_POS + Vector2(348, 186)
	add_child(_fragments)
	# Banner de objetivo deslocado para nao encostar no HUD nem no pausa.
	var banner := Panel.new()
	var mstyle := StyleBoxFlat.new()
	mstyle.bg_color = Color(0.01, 0.03, 0.09, 0.55)
	mstyle.border_color = Color(0.78, 0.60, 0.30, 0.45)
	mstyle.set_border_width_all(1)
	mstyle.set_corner_radius_all(14)
	banner.add_theme_stylebox_override("panel", mstyle)
	banner.set_anchors_preset(Control.PRESET_CENTER_TOP)
	banner.position = Vector2(52, 16)
	banner.size = Vector2(440, 76)
	banner.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(banner)
	_message = UiTheme.make_label("", 20, UiTheme.GOLD)
	_message.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_message.position = Vector2(60, 22)
	_message.size = Vector2(424, 64)
	_message.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_message.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	add_child(_message)
	_banner = banner

func set_health(current: float, maximum: float) -> void:
	_hp_mask.set_value(current, maximum)
	_hp_label.text = "HP %d / %d" % [int(round(current)), int(round(maximum))]

func set_energy(current: float, maximum: float) -> void:
	# STAMINA na foto = Echo Energy do jogo.
	_st_mask.set_value(current, maximum)
	_st_label.text = "STAMINA %d / %d" % [int(round(current)), int(round(maximum))]

func set_level(level: int) -> void:
	_level_label.text = "THE WARDEN  ✦  LV. " + str(level)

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
