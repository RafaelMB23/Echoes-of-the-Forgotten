class_name GameOverlays
extends RefCounted
## Unified factory for all Metroidvania modal overlays:
## Inventory/Relics, Skill Tree, Parchment World Map, Bestiary/Codex,
## Ability Unlock celebration, Boss Victory, and Death Shade respawn.

static func make_backdrop() -> ColorRect:
	var bg := ColorRect.new()
	bg.color = Color(0.01, 0.02, 0.06, 0.78)
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	return bg

static func _make_modal(size: Vector2, border: Color = UiTheme.GOLD) -> PanelContainer:
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", UiTheme.panel_style(border, UiTheme.PANEL, 12, 22))
	p.set_anchors_preset(Control.PRESET_CENTER)
	p.offset_left = -size.x * 0.5
	p.offset_top = -size.y * 0.5
	p.offset_right = size.x * 0.5
	p.offset_bottom = size.y * 0.5
	return p

static func _make_header(parent: Node, title_text: String, on_close: Callable, color: Color = UiTheme.GOLD) -> void:
	var h := HBoxContainer.new()
	var t := UiTheme.make_title(title_text, 26, color)
	t.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	h.add_child(t)
	var x := UiTheme.make_button("✕", 16, Vector2(44, 38), false)
	x.pressed.connect(on_close)
	h.add_child(x)
	parent.add_child(h)

# ---------- INVENTORY / WEAPONS / RELICS ----------

static func build_inventory(on_close: Callable, on_use_vial: Callable) -> Control:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(make_backdrop())
	var modal := _make_modal(Vector2(860, 540), UiTheme.GOLD)
	root.add_child(modal)
	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 12)
	modal.add_child(vbox)
	var lang: String = GameState.language
	_make_header(vbox, "INVENTÁRIO & RELÍQUIAS" if lang == "pt" else "INVENTORY & RELICS", on_close)

	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	vbox.add_child(scroll)
	var list := VBoxContainer.new()
	list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	list.add_theme_constant_override("separation", 10)
	scroll.add_child(list)

	# Consumable Echo Vial
	var vial_row := HBoxContainer.new()
	vial_row.add_theme_constant_override("separation", 12)
	var vlbl := UiTheme.make_label(("Frasco de Eco ×%d  (+40 HP / +50 Eco)" if lang == "pt" else "Echo Vial ×%d  (+40 HP / +50 Echo)") % GameState.echo_vials, 16, UiTheme.EMERALD)
	vlbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	vial_row.add_child(vlbl)
	var vbtn := UiTheme.make_button("USAR" if lang == "pt" else "USE", 14, Vector2(110, 36), true)
	vbtn.disabled = GameState.echo_vials <= 0
	vbtn.pressed.connect(func() -> void:
		on_use_vial.call()
		on_close.call())
	vial_row.add_child(vbtn)
	list.add_child(vial_row)

	# Weapons
	list.add_child(UiTheme.make_title("ARMAS" if lang == "pt" else "WEAPONS", 17, UiTheme.CYAN))
	for w: Dictionary in GameCatalog.WEAPONS:
		var wid: String = str(w["id"])
		if not (wid in GameState.owned_weapons):
			continue
		var row := PanelContainer.new()
		var eq: bool = GameState.equipped_weapon == wid
		row.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.CYAN if eq else UiTheme.GOLD_DIM, UiTheme.PANEL_INNER, 8, 10))
		var h := HBoxContainer.new()
		h.add_theme_constant_override("separation", 12)
		row.add_child(h)
		_add_icon(h, str(w["icon"]), 42)
		var info := VBoxContainer.new()
		info.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		info.add_child(UiTheme.make_label(GameCatalog.localized(w, "name", lang), 16, UiTheme.TEXT, true))
		info.add_child(UiTheme.make_label(GameCatalog.localized(w, "desc", lang), 13, UiTheme.TEXT_MUTED))
		h.add_child(info)
		var b := UiTheme.make_button(("EQUIPADA" if lang == "pt" else "EQUIPPED") if eq else ("EQUIPAR" if lang == "pt" else "EQUIP"), 13, Vector2(116, 36), true)
		b.disabled = eq
		b.pressed.connect(func() -> void:
			GameState.equip_weapon(wid)
			AudioManager.play("ui")
			on_close.call())
		h.add_child(b)
		list.add_child(row)

	# Relics (max 2 equipped like Hollow Knight charm slots!)
	list.add_child(UiTheme.make_title(("RELÍQUIAS (%d/%d)" if lang == "pt" else "RELICS (%d/%d)") % [GameState.equipped_relics.size(), GameCatalog.MAX_EQUIPPED_RELICS], 17, UiTheme.GOLD))
	for r: Dictionary in GameCatalog.RELICS:
		var rid: String = str(r["id"])
		if not (rid in GameState.owned_relics):
			continue
		var row := PanelContainer.new()
		var eq: bool = rid in GameState.equipped_relics
		row.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.GOLD if eq else UiTheme.GOLD_DIM, UiTheme.PANEL_INNER, 8, 10))
		var h := HBoxContainer.new()
		h.add_theme_constant_override("separation", 12)
		row.add_child(h)
		_add_icon(h, str(r["icon"]), 40)
		var info := VBoxContainer.new()
		info.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		info.add_child(UiTheme.make_label(GameCatalog.localized(r, "name", lang), 15, UiTheme.TEXT, true))
		info.add_child(UiTheme.make_label(GameCatalog.localized(r, "desc", lang), 13, UiTheme.TEXT_MUTED))
		h.add_child(info)
		var b := UiTheme.make_button(("REMOVER" if lang == "pt" else "UNEQUIP") if eq else ("EQUIPAR" if lang == "pt" else "EQUIP"), 13, Vector2(116, 36), true)
		b.pressed.connect(func() -> void:
			GameState.toggle_equip_relic(rid)
			AudioManager.play("ui")
			on_close.call())
		h.add_child(b)
		list.add_child(row)
	return root

# ---------- SKILL TREE ----------

static func build_skill_tree(on_close: Callable) -> Control:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(make_backdrop())
	var modal := _make_modal(Vector2(920, 560), UiTheme.CYAN)
	root.add_child(modal)
	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 12)
	modal.add_child(vbox)
	var lang: String = GameState.language
	var avail: int = GameState.get_available_skill_points()
	_make_header(vbox, ("ÁRVORE DE HABILIDADES  •  %d PT" if lang == "pt" else "SKILL TREE  •  %d PT") % avail, on_close, UiTheme.CYAN)

	var cols := HBoxContainer.new()
	cols.size_flags_vertical = Control.SIZE_EXPAND_FILL
	cols.add_theme_constant_override("separation", 14)
	vbox.add_child(cols)

	var branches: Array[Array] = [
		["warrior", "GUERREIRO" if lang == "pt" else "WARRIOR", UiTheme.CRIMSON],
		["wraith", "ESPECTRO" if lang == "pt" else "WRAITH", UiTheme.CYAN],
		["memory", "MEMÓRIA" if lang == "pt" else "MEMORY", UiTheme.VIOLET],
	]
	for binfo: Array in branches:
		var bid: String = str(binfo[0])
		var bcol := VBoxContainer.new()
		bcol.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		bcol.add_theme_constant_override("separation", 10)
		var btitle := UiTheme.make_title(str(binfo[1]), 18, binfo[2])
		btitle.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		bcol.add_child(btitle)
		for node: Dictionary in GameCatalog.SKILL_NODES:
			if str(node["branch"]) != bid:
				continue
			var nid: String = str(node["id"])
			var owned: bool = nid in GameState.unlocked_skills
			var can_buy: bool = GameCatalog.can_unlock_skill(nid, GameState.unlocked_skills, avail)
			var card := PanelContainer.new()
			card.add_theme_stylebox_override("panel", UiTheme.panel_style(binfo[2] if owned else (UiTheme.GOLD if can_buy else UiTheme.GOLD_DIM), UiTheme.PANEL_INNER, 8, 12))
			var cv := VBoxContainer.new()
			cv.add_theme_constant_override("separation", 4)
			cv.add_child(UiTheme.make_label(GameCatalog.localized(node, "name", lang), 15, binfo[2] if owned else UiTheme.TEXT, true))
			var dlbl := UiTheme.make_label(GameCatalog.localized(node, "desc", lang), 12, UiTheme.TEXT_MUTED)
			dlbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			cv.add_child(dlbl)
			var btn := UiTheme.make_button(("ATIVO ✓" if lang == "pt" else "ACTIVE ✓") if owned else (("DESBLOQUEAR (%d PT)" if lang == "pt" else "UNLOCK (%d PT)") % int(node["cost"])), 12, Vector2(0, 34), true)
			btn.disabled = owned or not can_buy
			btn.pressed.connect(func() -> void:
				if GameState.unlock_skill(nid):
					AudioManager.play("unlock", -2.0)
					on_close.call())
			cv.add_child(btn)
			card.add_child(cv)
			bcol.add_child(card)
		cols.add_child(bcol)
	return root

# ---------- PARCHMENT WORLD MAP ----------

static func build_world_map(player_pos: Vector2, on_close: Callable) -> Control:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(make_backdrop())
	var modal := _make_modal(Vector2(980, 560), UiTheme.GOLD)
	root.add_child(modal)
	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 10)
	modal.add_child(vbox)
	var lang: String = GameState.language
	_make_header(vbox, "MAPA — THE FORGOTTEN WOODS" if lang == "en" else "MAPA — FLORESTA ESQUECIDA", on_close)

	var map_frame := Control.new()
	map_frame.custom_minimum_size = Vector2(920, 420)
	map_frame.size_flags_vertical = Control.SIZE_EXPAND_FILL
	map_frame.clip_contents = true
	vbox.add_child(map_frame)

	var parchment := TextureRect.new()
	if ResourceLoader.exists("res://assets/environments/map_parchment.jpg"):
		parchment.texture = load("res://assets/environments/map_parchment.jpg")
	parchment.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	parchment.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	parchment.set_anchors_preset(Control.PRESET_FULL_RECT)
	parchment.modulate = Color(0.55, 0.58, 0.65, 0.92)
	map_frame.add_child(parchment)

	var scale_x: float = 900.0 / WorldData.WORLD_WIDTH
	var scale_y: float = 380.0 / WorldData.WORLD_HEIGHT
	var offset := Vector2(10, 20)
	for z: Dictionary in WorldData.get_zones():
		var zid: String = str(z["id"])
		var r: Rect2 = z["rect"]
		var visited: bool = zid in GameState.visited_zones
		var panel := ColorRect.new()
		var zc: Color = GameCatalog.zone_color(zid)
		panel.color = Color(zc.r, zc.g, zc.b, 0.44 if visited else 0.12)
		panel.position = offset + Vector2(r.position.x * scale_x, r.position.y * scale_y)
		panel.size = Vector2(maxf(r.size.x * scale_x - 3.0, 24.0), maxf(r.size.y * scale_y - 3.0, 22.0))
		map_frame.add_child(panel)
		var lbl := UiTheme.make_label(GameCatalog.zone_name(zid, lang) if visited else "???", 10, Color.WHITE if visited else UiTheme.TEXT_MUTED, true)
		lbl.position = Vector2(4, 4)
		lbl.size = Vector2(panel.size.x - 8, 24)
		lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		panel.add_child(lbl)

	# Shrines, Altars, Shade, and Player marker
	for item: Dictionary in WorldData.get_interactables():
		var itype: String = str(item["type"])
		var pos: Vector2 = item["pos"]
		var dot := ColorRect.new()
		dot.size = Vector2(8, 8)
		dot.position = offset + Vector2(pos.x * scale_x - 4, pos.y * scale_y - 4)
		if itype == "shrine":
			dot.color = UiTheme.CYAN if str(item["id"]) in GameState.activated_shrines else Color(0.5, 0.6, 0.7)
		elif itype == "altar":
			dot.color = UiTheme.GOLD
		elif itype == "memory":
			if str(item["id"]) in GameState.collected_memories:
				continue
			dot.color = UiTheme.VIOLET
		else:
			continue
		map_frame.add_child(dot)

	if GameState.shade_active:
		var shade_dot := ColorRect.new()
		shade_dot.size = Vector2(12, 12)
		shade_dot.color = Color(0.15, 0.95, 1.0)
		shade_dot.position = offset + Vector2(GameState.shade_pos.x * scale_x - 6, GameState.shade_pos.y * scale_y - 6)
		map_frame.add_child(shade_dot)

	var p_dot := ColorRect.new()
	p_dot.size = Vector2(14, 14)
	p_dot.color = Color(1.0, 0.95, 0.45)
	p_dot.position = offset + Vector2(player_pos.x * scale_x - 7, player_pos.y * scale_y - 7)
	map_frame.add_child(p_dot)

	var legend := UiTheme.make_label("■ Você   ■ Santuário   ■ Altar   ■ Memória   ■ Sombra (Eco)" if lang == "pt" else "■ You   ■ Shrine   ■ Altar   ■ Memory   ■ Shade (Echo)", 13, UiTheme.TEXT_MUTED)
	legend.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vbox.add_child(legend)
	return root

# ---------- CODEX (BESTIARY & MEMORIES) ----------

static func build_codex(on_close: Callable) -> Control:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(make_backdrop())
	var modal := _make_modal(Vector2(880, 540), UiTheme.VIOLET)
	root.add_child(modal)
	var vbox := VBoxContainer.new()
	vbox.add_theme_constant_override("separation", 10)
	modal.add_child(vbox)
	var lang: String = GameState.language
	_make_header(vbox, "CÓDICE — BESTIÁRIO & MEMÓRIAS" if lang == "pt" else "CODEX — BESTIARY & MEMORIES", on_close, UiTheme.VIOLET)

	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	vbox.add_child(scroll)
	var list := VBoxContainer.new()
	list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	list.add_theme_constant_override("separation", 10)
	scroll.add_child(list)

	list.add_child(UiTheme.make_title("BESTIÁRIO" if lang == "pt" else "BESTIARY", 17, UiTheme.GOLD))
	for e: Dictionary in GameCatalog.BESTIARY:
		var card := PanelContainer.new()
		card.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.CRIMSON if bool(e["is_boss"]) else UiTheme.GOLD_DIM, UiTheme.PANEL_INNER, 8, 12))
		var cv := VBoxContainer.new()
		cv.add_theme_constant_override("separation", 3)
		cv.add_child(UiTheme.make_label("%s  •  %s  •  HP %d" % [GameCatalog.localized(e, "name", lang), GameCatalog.localized(e, "threat", lang), int(e["max_hp"])], 15, UiTheme.GOLD if bool(e["is_boss"]) else UiTheme.TEXT, true))
		var l1 := UiTheme.make_label(GameCatalog.localized(e, "lore", lang), 13, UiTheme.TEXT_MUTED)
		l1.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		cv.add_child(l1)
		var l2 := UiTheme.make_label(("Fraqueza: " if lang == "pt" else "Weakness: ") + GameCatalog.localized(e, "weak", lang), 12, UiTheme.CYAN)
		l2.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		cv.add_child(l2)
		card.add_child(cv)
		list.add_child(card)

	list.add_child(UiTheme.make_title("FRAGMENTOS DE MEMÓRIA" if lang == "pt" else "MEMORY FRAGMENTS", 17, UiTheme.CYAN))
	for m: Dictionary in GameCatalog.MEMORIES:
		var collected: bool = str(m["id"]) in GameState.collected_memories
		var card := PanelContainer.new()
		card.add_theme_stylebox_override("panel", UiTheme.panel_style(UiTheme.CYAN if collected else UiTheme.GOLD_DIM, UiTheme.PANEL_INNER, 8, 12))
		var cv := VBoxContainer.new()
		cv.add_child(UiTheme.make_label(GameCatalog.localized(m, "title", lang) if collected else "??? (" + GameCatalog.localized(m, "zone", lang) + ")", 15, UiTheme.CYAN if collected else UiTheme.TEXT_MUTED, true))
		if collected:
			var ql := UiTheme.make_label(GameCatalog.localized(m, "quote", lang), 13, UiTheme.TEXT)
			ql.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			cv.add_child(ql)
		card.add_child(cv)
		list.add_child(card)
	return root

# ---------- ABILITY UNLOCK ----------

static func build_ability_unlock(ability_id: String, on_close: Callable) -> Control:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(make_backdrop())
	var modal := _make_modal(Vector2(540, 420), UiTheme.CYAN)
	root.add_child(modal)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 12)
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	modal.add_child(v)
	var info: Dictionary = GameCatalog.ABILITIES.get(ability_id, GameCatalog.ABILITIES["double_jump"])
	var lang: String = GameState.language
	var hdr := UiTheme.make_title("HABILIDADE DESBLOQUEADA" if lang == "pt" else "ABILITY UNLOCKED", 18, UiTheme.CYAN)
	hdr.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(hdr)
	var icon_wrap := CenterContainer.new()
	_add_icon(icon_wrap, str(info["icon"]), 84)
	v.add_child(icon_wrap)
	var title := UiTheme.make_title(GameCatalog.localized(info, "name", lang), 26, UiTheme.GOLD)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(title)
	var lore := UiTheme.make_label(GameCatalog.localized(info, "lore", lang), 15, UiTheme.TEXT)
	lore.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	lore.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	v.add_child(lore)
	var how := UiTheme.make_label(GameCatalog.localized(info, "how", lang), 14, UiTheme.CYAN)
	how.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(how)
	var btn := UiTheme.make_button("CONTINUAR" if lang == "pt" else "CONTINUE", 16, Vector2(200, 44), true)
	btn.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	btn.pressed.connect(on_close)
	v.add_child(btn)
	return root

# ---------- BOSS VICTORY ----------

static func build_boss_victory(boss_title: String, reward_text: String, on_close: Callable) -> Control:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(make_backdrop())
	var modal := _make_modal(Vector2(540, 320), UiTheme.GOLD)
	root.add_child(modal)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	modal.add_child(v)
	var lang: String = GameState.language
	var t1 := UiTheme.make_title("CHEFE DERROTADO" if lang == "pt" else "BOSS VANQUISHED", 18, UiTheme.CYAN)
	t1.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t1)
	var t2 := UiTheme.make_title(boss_title, 28, UiTheme.GOLD)
	t2.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t2)
	var r := UiTheme.make_label(reward_text, 15, UiTheme.TEXT)
	r.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	r.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	v.add_child(r)
	var btn := UiTheme.make_button("CONTINUAR JORNADA" if lang == "pt" else "CONTINUE JOURNEY", 16, Vector2(240, 44), true)
	btn.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	btn.pressed.connect(on_close)
	v.add_child(btn)
	return root

# ---------- DEATH OVERLAY ----------

static func build_death(on_respawn: Callable, on_menu: Callable) -> Control:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	var bg := ColorRect.new()
	bg.color = Color(0.05, 0.01, 0.02, 0.86)
	bg.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(bg)
	var modal := _make_modal(Vector2(480, 300), UiTheme.CRIMSON)
	root.add_child(modal)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	modal.add_child(v)
	var lang: String = GameState.language
	var crest_wrap := CenterContainer.new()
	_add_icon(crest_wrap, "res://assets/props/death_crest.png", 52)
	v.add_child(crest_wrap)
	var t := UiTheme.make_title("ECOS SE DISSIPARAM" if lang == "pt" else "ECHOES FADED", 28, UiTheme.CRIMSON)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(t)
	var sub := UiTheme.make_label("Sua Sombra aguarda onde você caiu." if lang == "pt" else "Your Shade waits where you fell.", 14, UiTheme.TEXT_MUTED)
	sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	v.add_child(sub)
	var row := HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	row.add_theme_constant_override("separation", 12)
	var rbtn := UiTheme.make_button("RENASCER" if lang == "pt" else "RESPAWN", 15, Vector2(180, 42), true)
	rbtn.pressed.connect(on_respawn)
	var mbtn := UiTheme.make_button("MENU" if lang == "pt" else "MENU", 15, Vector2(140, 42), true)
	mbtn.pressed.connect(on_menu)
	row.add_child(rbtn)
	row.add_child(mbtn)
	v.add_child(row)
	return root

static func _add_icon(parent: Node, path: String, px: float) -> void:
	var tex := TextureRect.new()
	tex.custom_minimum_size = Vector2(px, px)
	tex.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	tex.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	if ResourceLoader.exists(path):
		tex.texture = load(path)
	parent.add_child(tex)
