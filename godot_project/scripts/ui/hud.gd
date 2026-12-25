class_name Hud
extends CanvasLayer
## Ornate Warden HUD (using Rafael's hud_warden.png art) enhanced with:
## HP + delayed amber ghost bar, Echo/Stamina bar, Level & Skill-Point badge,
## Memory counter, Active Ability gems, Boss Health Bar, Reality Shift timer,
## Zone Title Banner, Interact prompt, and quick toolbar (Map / Inv / Skills / Codex / Pause).

signal open_map_requested
signal open_inventory_requested
signal open_skills_requested
signal open_codex_requested
signal pause_requested

const HUD_POS := Vector2(6, 4)
const HUD_SIZE := Vector2(540, 201)
const HP_RECT := Rect2(186, 65, 322, 25)
const ST_RECT := Rect2(188, 111, 248, 23)

class BarMask:
	extends Control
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
		if ghost_end > fill_end + 0.5:
			draw_rect(Rect2(fill_end, 1, ghost_end - fill_end, h - 2), Color(1.0, 0.78, 0.42, 0.45))
		if ghost_end < w - 0.5:
			draw_rect(Rect2(ghost_end, 0, w - ghost_end, h), Color(0.012, 0.025, 0.06, 0.93))
			draw_rect(Rect2(ghost_end, 0, w - ghost_end, 3), Color(0, 0, 0, 0.55))
		# Segment ticks every 20 HP/energy + top shine for a carved-gem feel.
		var segments: int = maxi(1, int(round(max_value / 20.0)))
		for s: int in range(1, segments):
			var tx: float = w * float(s) / float(segments)
			draw_rect(Rect2(tx - 1.0, 2, 2, h - 4), Color(0.01, 0.02, 0.05, 0.55))
		draw_rect(Rect2(0, 1, fill_end, 3), Color(1, 1, 1, 0.20))
		if frac > 0.001 and frac < 0.999:
			var a: float = 0.55
			if pulse_low and frac < 0.3:
				a = 0.35 + 0.42 * (0.5 + 0.5 * sin(_time * 7.0))
			draw_circle(Vector2(fill_end, h * 0.5), h * 0.38, Color(1, 1, 1, a * 0.35))
			draw_circle(Vector2(fill_end, h * 0.5), h * 0.16, Color(1, 1, 1, a))

var _hp_mask: BarMask
var _st_mask: BarMask
var _hp_label: Label
var _st_label: Label
var _level_label: Label
var _fragments_label: Label
var _ability_row: HBoxContainer
var _zone_banner: PanelContainer
var _zone_label: Label
var _message_banner: PanelContainer
var _message_label: Label
var _interact_pill: PanelContainer
var _interact_label: Label
var _shift_panel: PanelContainer
var _shift_bar: ColorRect
var _boss_panel: PanelContainer
var _boss_name_label: Label
var _boss_phase_label: Label
var _boss_bar_fill: ColorRect
var _boss_max_hp: float = 100.0
var _sp_badge: Label
var _zone_tween: Tween
var _msg_tween: Tween

func _ready() -> void:
	layer = 9
	# Ornate portrait & dual-bar art
	var art := TextureRect.new()
	if ResourceLoader.exists("res://assets/ui/hud_warden.png"):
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

	_level_label = UiTheme.make_label("THE WARDEN  ✦  LV. 1", 19, UiTheme.GOLD, true)
	_level_label.position = HUD_POS + Vector2(190, 17)
	add_child(_level_label)

	_hp_label = UiTheme.make_label("HP 100 / 100", 16, Color(1.0, 0.96, 0.92), false)
	_hp_label.position = HUD_POS + Vector2(215, 65)
	add_child(_hp_label)

	_st_label = UiTheme.make_label("ECO 100 / 100", 15, Color(0.92, 1.0, 1.0), false)
	_st_label.position = HUD_POS + Vector2(215, 111)
	add_child(_st_label)

	_fragments_label = UiTheme.make_label("✦ 0/6", 15, UiTheme.CYAN, true)
	_fragments_label.position = HUD_POS + Vector2(296, 155)
	add_child(_fragments_label)

	_sp_badge = UiTheme.make_label("", 13, UiTheme.GOLD, true)
	_sp_badge.position = HUD_POS + Vector2(390, 157)
	add_child(_sp_badge)

	# Compact Ability Icons Strip under portrait
	_ability_row = HBoxContainer.new()
	_ability_row.position = HUD_POS + Vector2(20, 206)
	_ability_row.add_theme_constant_override("separation", 6)
	add_child(_ability_row)

	# Top-right Quick Toolbar (Map, Inventory, Skills, Codex, Pause)
	var toolbar := HBoxContainer.new()
	toolbar.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	toolbar.offset_left = -438
	toolbar.offset_top = 14
	toolbar.offset_right = -16
	toolbar.offset_bottom = 58
	toolbar.alignment = BoxContainer.ALIGNMENT_END
	toolbar.add_theme_constant_override("separation", 8)
	add_child(toolbar)
	_add_tool_btn(toolbar, "MAPA" if GameState.language == "pt" else "MAP", "M", func() -> void: open_map_requested.emit())
	_add_tool_btn(toolbar, "ITENS" if GameState.language == "pt" else "INV", "I", func() -> void: open_inventory_requested.emit())
	_add_tool_btn(toolbar, "ÁRVORE" if GameState.language == "pt" else "SKILLS", "T", func() -> void: open_skills_requested.emit())
	_add_tool_btn(toolbar, "CÓDICE" if GameState.language == "pt" else "CODEX", "B", func() -> void: open_codex_requested.emit())
	_add_tool_btn(toolbar, "❚❚", "Esc", func() -> void: pause_requested.emit(), 48.0)

	# Zone Title Banner (Hollow Knight area reveal style)
	_zone_banner = PanelContainer.new()
	_zone_banner.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD, Color(0.015, 0.03, 0.08, 0.78), 10, 14))
	_zone_banner.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_zone_banner.offset_left = -210
	_zone_banner.offset_top = 92
	_zone_banner.offset_right = 210
	_zone_banner.offset_bottom = 148
	_zone_banner.modulate.a = 0.0
	_zone_banner.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_zone_label = UiTheme.make_title("", 24, UiTheme.GOLD)
	_zone_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_zone_banner.add_child(_zone_label)
	add_child(_zone_banner)

	# Event / Objective Toast
	_message_banner = PanelContainer.new()
	_message_banner.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.CYAN, Color(0.01, 0.035, 0.09, 0.80), 10, 10))
	_message_banner.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_message_banner.offset_left = -240
	_message_banner.offset_top = 18
	_message_banner.offset_right = 240
	_message_banner.offset_bottom = 72
	_message_banner.modulate.a = 0.0
	_message_banner.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_message_label = UiTheme.make_label("", 16, UiTheme.TEXT)
	_message_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_message_banner.add_child(_message_label)
	add_child(_message_banner)

	# Reality Shift Active Countdown Bar
	_shift_panel = PanelContainer.new()
	_shift_panel.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.CYAN, Color(0.02, 0.06, 0.14, 0.82), 8, 8))
	_shift_panel.set_anchors_preset(Control.PRESET_CENTER_TOP)
	_shift_panel.offset_left = -140
	_shift_panel.offset_top = 156
	_shift_panel.offset_right = 140
	_shift_panel.offset_bottom = 188
	_shift_panel.visible = false
	_shift_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var shift_vbox := VBoxContainer.new()
	shift_vbox.add_theme_constant_override("separation", 3)
	var slbl := UiTheme.make_label("✦ REALIDADE ALTERADA" if GameState.language == "pt" else "✦ REALITY SHIFT", 11, UiTheme.CYAN, true)
	slbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	shift_vbox.add_child(slbl)
	var sbg := ColorRect.new()
	sbg.color = Color(0.04, 0.08, 0.18, 0.9)
	sbg.custom_minimum_size = Vector2(240, 6)
	_shift_bar = ColorRect.new()
	_shift_bar.color = UiTheme.CYAN
	_shift_bar.size = Vector2(240, 6)
	sbg.add_child(_shift_bar)
	shift_vbox.add_child(sbg)
	_shift_panel.add_child(shift_vbox)
	add_child(_shift_panel)

	# Interact Prompt Pill
	_interact_pill = PanelContainer.new()
	_interact_pill.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD, Color(0.02, 0.04, 0.10, 0.92), 14, 8))
	_interact_pill.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	_interact_pill.offset_left = -150
	_interact_pill.offset_top = -104
	_interact_pill.offset_right = 150
	_interact_pill.offset_bottom = -64
	_interact_pill.visible = false
	_interact_pill.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_interact_label = UiTheme.make_label("[F] Interagir", 15, UiTheme.GOLD, true)
	_interact_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_interact_pill.add_child(_interact_label)
	add_child(_interact_pill)

	# Boss Health Bar (bottom-center ornate bar)
	_boss_panel = PanelContainer.new()
	_boss_panel.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD, Color(0.02, 0.03, 0.08, 0.90), 8, 12))
	_boss_panel.set_anchors_preset(Control.PRESET_CENTER_BOTTOM)
	_boss_panel.offset_left = -310
	_boss_panel.offset_top = -86
	_boss_panel.offset_right = 310
	_boss_panel.offset_bottom = -20
	_boss_panel.visible = false
	_boss_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var bvbox := VBoxContainer.new()
	bvbox.add_theme_constant_override("separation", 6)
	var btop := HBoxContainer.new()
	_boss_name_label = UiTheme.make_title("BOSS", 18, UiTheme.GOLD)
	_boss_name_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_boss_phase_label = UiTheme.make_label("FASE 1", 13, UiTheme.CRIMSON, true)
	btop.add_child(_boss_name_label)
	btop.add_child(_boss_phase_label)
	bvbox.add_child(btop)
	var bbg := ColorRect.new()
	bbg.color = Color(0.07, 0.05, 0.09, 0.95)
	bbg.custom_minimum_size = Vector2(580, 14)
	_boss_bar_fill = ColorRect.new()
	_boss_bar_fill.color = Color(0.84, 0.22, 0.24)
	_boss_bar_fill.size = Vector2(580, 14)
	bbg.add_child(_boss_bar_fill)
	bvbox.add_child(bbg)
	_boss_panel.add_child(bvbox)
	add_child(_boss_panel)

	GameState.state_changed.connect(refresh_meta)
	GameState.memory_shift_changed.connect(_on_shift_changed)
	refresh_meta()

func _add_tool_btn(parent: Node, label_text: String, _hotkey: String, action: Callable, min_w: float = 78.0) -> void:
	var btn := UiTheme.make_button(label_text, 12, Vector2(min_w, 36), true)
	btn.pressed.connect(action)
	parent.add_child(btn)

func refresh_meta() -> void:
	var lv: int = GameState.get_player_level()
	_level_label.text = "THE WARDEN  ✦  LV. %d" % lv
	_fragments_label.text = "✦ %d/%d" % [GameState.collected_memories.size(), GameCatalog.MEMORIES.size()]
	var sp: int = GameState.get_available_skill_points()
	_sp_badge.text = ("+%d PT" % sp) if sp > 0 else ""
	for child: Node in _ability_row.get_children():
		child.queue_free()
	for ab_id: String in ["double_jump", "spectral_dash", "wall_climb", "down_strike"]:
		var icon := TextureRect.new()
		icon.custom_minimum_size = Vector2(36, 36)
		icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		var info: Dictionary = GameCatalog.ABILITIES[ab_id]
		if ResourceLoader.exists(str(info["icon"])):
			icon.texture = load(str(info["icon"]))
		icon.modulate = Color(1, 1, 1, 1.0) if GameState.has_ability(ab_id) else Color(0.28, 0.32, 0.42, 0.45)
		_ability_row.add_child(icon)

func set_health(current: float, maximum: float) -> void:
	_hp_mask.set_value(current, maximum)
	_hp_label.text = "HP %d / %d" % [int(round(current)), int(round(maximum))]

func set_energy(current: float, maximum: float) -> void:
	_st_mask.set_value(current, maximum)
	var prefix: String = "ECO" if GameState.language == "pt" else "ECHO"
	_st_label.text = "%s %d / %d" % [prefix, int(round(current)), int(round(maximum))]

func set_level(level: int) -> void:
	_level_label.text = "THE WARDEN  ✦  LV. " + str(level)

func set_fragments(count: int) -> void:
	_fragments_label.text = "✦ %d/%d" % [count, GameCatalog.MEMORIES.size()]

func set_interact_prompt(text: String) -> void:
	_interact_pill.visible = text != ""
	_interact_label.text = text

func show_zone(zone_id: String) -> void:
	if _zone_tween != null:
		_zone_tween.kill()
	var zcolor: Color = GameCatalog.zone_color(zone_id)
	_zone_label.text = "✦  " + GameCatalog.zone_name(zone_id, GameState.language).to_upper() + "  ✦"
	_zone_label.add_theme_color_override("font_color", zcolor)
	_zone_banner.modulate.a = 0.0
	_zone_tween = create_tween()
	_zone_tween.tween_property(_zone_banner, "modulate:a", 1.0, 0.45)
	_zone_tween.tween_interval(2.6)
	_zone_tween.tween_property(_zone_banner, "modulate:a", 0.0, 0.85)

func show_message(text: String, seconds: float = 3.5) -> void:
	if _msg_tween != null:
		_msg_tween.kill()
	_message_label.text = text
	_message_banner.modulate.a = 1.0
	_msg_tween = create_tween()
	_msg_tween.tween_interval(seconds)
	_msg_tween.tween_property(_message_banner, "modulate:a", 0.0, 0.75)

func show_boss_bar(boss_name: String, max_hp: float) -> void:
	_boss_max_hp = maxf(max_hp, 1.0)
	_boss_name_label.text = boss_name.to_upper()
	_boss_phase_label.text = "FASE 1" if GameState.language == "pt" else "PHASE 1"
	_boss_bar_fill.size.x = 580.0
	_boss_panel.visible = true

func update_boss_bar(current: float, maximum: float, phase: int) -> void:
	_boss_max_hp = maxf(maximum, 1.0)
	_boss_bar_fill.size.x = 580.0 * clampf(current / _boss_max_hp, 0.0, 1.0)
	var pword: String = "FASE" if GameState.language == "pt" else "PHASE"
	_boss_phase_label.text = "%s %d" % [pword, phase]
	_boss_bar_fill.color = Color(0.95, 0.40, 0.25) if phase == 2 else (Color(0.86, 0.22, 0.56) if phase >= 3 else Color(0.84, 0.22, 0.24))

func hide_boss_bar() -> void:
	_boss_panel.visible = false

func _on_shift_changed(active: bool, remaining: float, duration: float) -> void:
	_shift_panel.visible = active
	if active:
		_shift_bar.size.x = 240.0 * clampf(remaining / maxf(duration, 0.1), 0.0, 1.0)
