class_name Warden
extends CharacterBody2D
## The Warden — Hollow Knight-grade 2.5D Metroidvania controller.
## Features: coyote time, jump buffering, variable jump height, double jump,
## wall-slide & wall-jump, spectral dash with i-frames & air-dash reset,
## drop-through one-way platforms, 4-directional slash combo (horizontal 1-2,
## up-slash, down-slash pogo that resets air-dash/double-jump & shatters floors),
## heavy charged nail art, parry/deflect with gold glint, Focus Heal, Echo Pulse,
## hitstop, camera shake signal, squash-and-stretch, and Death Shade respawn.

signal health_changed(current: float, maximum: float)
signal energy_changed(current: float, maximum: float)
signal camera_shake(intensity: float, duration: float)
signal interact_requested
signal died_at(death_pos: Vector2)
signal ability_state_changed

const SPEED: float = 345.0
const ACCELERATION: float = 2800.0
const DECELERATION: float = 2950.0
const AIR_CONTROL: float = 0.84
const GRAVITY: float = 1520.0
const MAX_FALL_SPEED: float = 1040.0
const JUMP_VELOCITY: float = -610.0
const DOUBLE_JUMP_VELOCITY: float = -575.0
const JUMP_CUT_MULT: float = 0.45
const COYOTE_TIME: float = 0.12
const JUMP_BUFFER_TIME: float = 0.13
const WALL_SLIDE_MAX_SPEED: float = 140.0
const WALL_JUMP_VX: float = 375.0
const WALL_JUMP_VY: float = -570.0
const WALL_JUMP_LOCK: float = 0.14
const DASH_SPEED: float = 790.0
const DASH_DURATION: float = 0.19
const DASH_COOLDOWN: float = 0.56
const ATTACK_DURATION: float = 0.20
const ATTACK_COOLDOWN: float = 0.24
const COMBO_WINDOW: float = 0.58
const HEAVY_CHARGE_TIME: float = 0.34
const BASE_ATTACK_DAMAGE: float = 22.0
const POGO_BOUNCE_VY: float = -520.0
const PARRY_DURATION: float = 0.26
const PARRY_COOLDOWN: float = 0.48
const PARRY_ECHO_REWARD: float = 26.0
const HEAL_ECHO_COST: float = 35.0
const HEAL_HP_AMOUNT: float = 32.0
const PULSE_ECHO_COST: float = 25.0
const PULSE_DAMAGE: float = 42.0
const MAX_ENERGY: float = 100.0
const BASE_ECHO_REGEN: float = 5.5
const HURT_INVULN: float = 0.92
const FALL_GRAVITY_MULT: float = 1.38
const APEX_GRAVITY_MULT: float = 0.52
const APEX_VY_WINDOW: float = 95.0
const ACTION_BUFFER_TIME: float = 0.13

var health: HealthComponent
var energy: float = MAX_ENERGY
var facing: int = 1
var spawn_point: Vector2 = WorldData.SPAWN_POS
var touch_axis: float = 0.0
var touch_vertical: float = 0.0
var test_mode: bool = false
var _test_axis: float = 0.0
var _test_vertical: float = 0.0

# Combat & state timers
var _coyote: float = 0.0
var _jump_buffer: float = 0.0
var _jump_held: bool = false
var _can_double_jump: bool = false
var _can_air_dash: bool = true
var _is_wall_sliding: bool = false
var _wall_dir: int = 0
var _wall_jump_lock: float = 0.0
var _dash_timer: float = 0.0
var _dash_cooldown: float = 0.0
var _attack_timer: float = 0.0
var _attack_cooldown: float = 0.0
var _attack_dir: String = "side" # side, up, down, heavy
var _combo_step: int = 0
var _combo_timer: float = 0.0
var _charge_timer: float = 0.0
var _attack_held: bool = false
var _attack_hit_ids: Dictionary = {}
var _parry_timer: float = 0.0
var _parry_cooldown: float = 0.0
var _hurt_timer: float = 0.0
var _invuln_timer: float = 0.0
var _drop_through_timer: float = 0.0
var _anim_time: float = 0.0
var _step_timer: float = 0.0
var _ghost_timer: float = 0.0
var _was_on_floor: bool = false
var _prev_vy: float = 0.0
var _hitstop_active: bool = false
var _is_dead: bool = false
var _dash_buffer: float = 0.0
var _attack_buffer: float = 0.0
var _energy_emit_timer: float = 0.0
var _last_energy_emitted: float = -1.0
# Pooled FX (ghosts + burst dots): no node/Tween allocation during gameplay.
var _fx_pool: Array[Dictionary] = []

# Visual nodes
var _sprite: Sprite2D
var _textures: Dictionary = {}
var _slash_sprite: Sprite2D
var _hitbox: Area2D
var _hit_shape: CollisionShape2D
var _parry_ring: Polygon2D
var _charge_aura: Polygon2D
var _heal_aura: Polygon2D
var _last_scale: Vector2 = Vector2(0.5, 0.5)

func _ready() -> void:
	add_to_group("player")
	collision_layer = 2
	collision_mask = 1 | 64 # World | Breakable
	health = HealthComponent.new()
	health.max_health = GameState.get_max_hp()
	add_child(health)
	health.health_changed.connect(func(c: float, m: float) -> void: health_changed.emit(c, m))
	health.died.connect(_on_died)
	GameState.state_changed.connect(_on_state_changed)

	for pose: String in ["idle", "walk", "run", "jump", "fall", "dash", "attack", "hurt"]:
		var path: String = "res://assets/characters/warden/" + pose + ".png"
		if ResourceLoader.exists(path):
			_textures[pose] = load(path)

	_sprite = Sprite2D.new()
	_sprite.texture = _textures.get("idle")
	_sprite.scale = _last_scale
	_sprite.position = Vector2(0, -74)
	add_child(_sprite)

	var body_shape := CollisionShape2D.new()
	var capsule := CapsuleShape2D.new()
	capsule.radius = 16.0
	capsule.height = 90.0
	body_shape.shape = capsule
	body_shape.position = Vector2(0, -45)
	add_child(body_shape)

	# Directional slash hitbox
	_hitbox = Area2D.new()
	_hitbox.collision_layer = 8
	_hitbox.collision_mask = 4 | 32 | 64 # Enemy | Projectile | Breakable
	_hitbox.monitoring = false
	_hit_shape = CollisionShape2D.new()
	var rect := RectangleShape2D.new()
	rect.size = Vector2(118, 86)
	_hit_shape.shape = rect
	_hit_shape.position = Vector2(68, -50)
	_hitbox.add_child(_hit_shape)
	add_child(_hitbox)
	_hitbox.area_entered.connect(_on_hitbox_area)
	_hitbox.body_entered.connect(_on_hitbox_body)

	# Slash visual (reuses high-craft cyan slash VFX)
	_slash_sprite = Sprite2D.new()
	if ResourceLoader.exists("res://assets/effects/cyan_slash.png"):
		_slash_sprite.texture = load("res://assets/effects/cyan_slash.png")
	_slash_sprite.visible = false
	_slash_sprite.z_index = 5
	add_child(_slash_sprite)

	# Parry gold ring visual
	_parry_ring = _make_ring(54.0, Color(1.0, 0.85, 0.35, 0.72))
	_parry_ring.position = Vector2(0, -52)
	_parry_ring.visible = false
	add_child(_parry_ring)

	# Heavy charge aura
	_charge_aura = _make_ring(46.0, Color(0.35, 0.92, 1.0, 0.55))
	_charge_aura.position = Vector2(0, -52)
	_charge_aura.visible = false
	add_child(_charge_aura)

	# Focus heal aura
	_heal_aura = _make_ring(58.0, Color(0.45, 1.0, 0.88, 0.55))
	_heal_aura.position = Vector2(0, -52)
	_heal_aura.visible = false
	add_child(_heal_aura)

	# Contact shadow grounds the sprite; lantern light carves the hero out of
	# the dark background without touching sprite art.
	var shadow := Polygon2D.new()
	var spts := PackedVector2Array()
	for i: int in range(20):
		var sa: float = TAU * float(i) / 20.0
		spts.append(Vector2(cos(sa) * 34.0, sin(sa) * 8.0))
	shadow.polygon = spts
	shadow.color = Color(0, 0, 0, 0.42)
	shadow.position = Vector2(0, -3)
	shadow.z_index = -1
	add_child(shadow)
	var lgrad := Gradient.new()
	lgrad.set_color(0, Color(1.0, 0.86, 0.58, 0.55))
	lgrad.set_color(1, Color(1.0, 0.86, 0.58, 0.0))
	var ltex := GradientTexture2D.new()
	ltex.gradient = lgrad
	ltex.fill = GradientTexture2D.FILL_RADIAL
	ltex.fill_from = Vector2(0.5, 0.5)
	ltex.fill_to = Vector2(1.0, 0.5)
	ltex.width = 256
	ltex.height = 256
	var lantern := PointLight2D.new()
	lantern.texture = ltex
	lantern.energy = 0.85
	lantern.texture_scale = 2.6
	lantern.position = Vector2(0, -58)
	lantern.blend_mode = Light2D.BLEND_MODE_ADD
	add_child(lantern)

	health_changed.emit(health.current_health, health.max_health)
	energy_changed.emit(energy, MAX_ENERGY)

func _make_ring(radius: float, color: Color) -> Polygon2D:
	var p := Polygon2D.new()
	var pts := PackedVector2Array()
	for i: int in range(20):
		var a: float = TAU * float(i) / 20.0
		pts.append(Vector2(cos(a), sin(a)) * radius)
	p.polygon = pts
	p.color = color
	return p

func _on_state_changed() -> void:
	if health == null:
		return
	var new_max: float = GameState.get_max_hp()
	if absf(health.max_health - new_max) > 0.5:
		var delta_hp: float = new_max - health.max_health
		health.max_health = new_max
		if delta_hp > 0.0:
			health.current_health = minf(new_max, health.current_health + delta_hp)
		health_changed.emit(health.current_health, health.max_health)
	ability_state_changed.emit()

func _physics_process(delta: float) -> void:
	if _is_dead:
		return
	_anim_time += delta
	var mods: Dictionary = GameState.get_modifiers()
	var move_speed: float = SPEED * float(mods["move_speed_mult"])

	_coyote = maxf(0.0, _coyote - delta)
	_jump_buffer = maxf(0.0, _jump_buffer - delta)
	_wall_jump_lock = maxf(0.0, _wall_jump_lock - delta)
	_dash_cooldown = maxf(0.0, _dash_cooldown - delta)
	_attack_cooldown = maxf(0.0, _attack_cooldown - delta)
	_combo_timer = maxf(0.0, _combo_timer - delta)
	_parry_timer = maxf(0.0, _parry_timer - delta)
	_parry_cooldown = maxf(0.0, _parry_cooldown - delta)
	_hurt_timer = maxf(0.0, _hurt_timer - delta)
	_invuln_timer = maxf(0.0, _invuln_timer - delta)
	_drop_through_timer = maxf(0.0, _drop_through_timer - delta)
	_dash_buffer = maxf(0.0, _dash_buffer - delta)
	_attack_buffer = maxf(0.0, _attack_buffer - delta)
	_update_fx_pool(delta)
	if _dash_buffer > 0.0 and _dash_cooldown <= 0.0 and _dash_timer <= 0.0:
		_dash_buffer = 0.0
		press_dash()
	if _attack_buffer > 0.0 and _attack_cooldown <= 0.0 and _dash_timer <= 0.0:
		_attack_buffer = 0.0
		press_attack()

	if _combo_timer <= 0.0:
		_combo_step = 0

	# Ground / landing reset
	var on_floor: bool = is_on_floor()
	if on_floor:
		if not _was_on_floor and _prev_vy > 180.0:
			_on_landed(_prev_vy)
		_coyote = COYOTE_TIME
		_can_double_jump = GameState.has_ability("double_jump")
		_can_air_dash = true
	_was_on_floor = on_floor

	# One-way platform drop-through handling
	if _drop_through_timer > 0.0:
		position.y += 2.0

	var axis: float = _read_axis()
	var vert: float = _read_vertical()
	if axis != 0.0 and _wall_jump_lock <= 0.0 and _dash_timer <= 0.0:
		facing = 1 if axis > 0.0 else -1

	# Heavy attack charging
	if _attack_held and _attack_timer <= 0.0:
		_charge_timer += delta
		_charge_aura.visible = _charge_timer >= HEAVY_CHARGE_TIME * 0.45
		var pulse: float = 0.85 + sin(_anim_time * 22.0) * 0.2
		_charge_aura.scale = Vector2(pulse, pulse)
		_charge_aura.color = Color(1.0, 0.86, 0.35, 0.65) if _charge_timer >= HEAVY_CHARGE_TIME else Color(0.35, 0.92, 1.0, 0.38)
	else:
		_charge_aura.visible = false

	# Wall detection (for Garras de Raiz / wall-slide & wall-jump)
	_is_wall_sliding = false
	_wall_dir = 0
	if not on_floor and is_on_wall() and GameState.has_ability("wall_climb"):
		var wn: Vector2 = get_wall_normal()
		if absf(wn.x) > 0.6:
			_wall_dir = -1 if wn.x > 0.0 else 1
			if velocity.y > 0.0 and signf(axis) == float(_wall_dir):
				_is_wall_sliding = true
				_can_air_dash = true

	# Movement state machine
	if _dash_timer > 0.0:
		_dash_timer -= delta
		velocity.x = float(facing) * DASH_SPEED
		velocity.y = 0.0
		_ghost_timer -= delta
		if _ghost_timer <= 0.0:
			_ghost_timer = 0.045
			_spawn_ghost(Color(0.38, 0.90, 1.0, 0.46))
	else:
		var accel: float = ACCELERATION if on_floor else ACCELERATION * AIR_CONTROL
		if _wall_jump_lock <= 0.0:
			if axis != 0.0:
				velocity.x = move_toward(velocity.x, axis * move_speed, accel * delta)
			else:
				var decel: float = DECELERATION if on_floor else DECELERATION * 0.55
				velocity.x = move_toward(velocity.x, 0.0, decel * delta)

		if not on_floor:
			# Snappier arc: float briefly at the apex, fall decisively after it.
			var g_mult: float = 1.0
			if velocity.y > 40.0:
				g_mult = FALL_GRAVITY_MULT
			elif _jump_held and absf(velocity.y) < APEX_VY_WINDOW:
				g_mult = APEX_GRAVITY_MULT
			velocity.y += GRAVITY * g_mult * delta
			var max_fall: float = WALL_SLIDE_MAX_SPEED if _is_wall_sliding else MAX_FALL_SPEED
			if velocity.y > max_fall:
				velocity.y = max_fall
			# Variable jump height (Hollow Knight crisp jump cut)
			if not _jump_held and velocity.y < -140.0:
				velocity.y = move_toward(velocity.y, velocity.y * JUMP_CUT_MULT, GRAVITY * delta * 2.2)
		elif velocity.y > 0.0:
			velocity.y = 0.0

		if _jump_buffer > 0.0:
			if vert > 0.55 and on_floor:
				_jump_buffer = 0.0
				_drop_through_timer = 0.22
				position.y += 4.0
				AudioManager.play("step", -4.0)
			elif _coyote > 0.0:
				_do_jump(false)
			elif GameState.has_ability("wall_climb") and _wall_dir != 0:
				_do_wall_jump()
			elif _can_double_jump and GameState.has_ability("double_jump"):
				_do_jump(true)

	# Invulnerability combines dash + hurt i-frames
	health.invulnerable = (_dash_timer > 0.0) or (_invuln_timer > 0.0)

	# Parry visual
	_parry_ring.visible = _parry_timer > 0.0
	if _parry_ring.visible:
		var ps: float = 0.9 + sin(_anim_time * 32.0) * 0.14
		_parry_ring.scale = Vector2(ps, ps)

	# Active attack window
	if _attack_timer > 0.0:
		_attack_timer -= delta
		if _attack_timer <= 0.0:
			_hitbox.monitoring = false
			_slash_sprite.visible = false

	# Footstep cadence
	if on_floor and absf(velocity.x) > 90.0 and _dash_timer <= 0.0:
		_step_timer -= delta
		if _step_timer <= 0.0:
			_step_timer = 0.24 if absf(velocity.x) > 250.0 else 0.34
			AudioManager.play("step", -10.0, 0.12)
			if absf(velocity.x) > 250.0:
				_spawn_burst(global_position + Vector2(-float(facing) * 10.0, -2.0), Color(0.70, 0.78, 0.88, 0.35), 2)
	else:
		_step_timer = 0.08

	_prev_vy = velocity.y
	move_and_slide()
	_update_pose(axis)

	# Passive Echo regeneration (enhanced by relics/skills)
	var regen: float = BASE_ECHO_REGEN * float(mods["echo_regen_mult"])
	if energy < MAX_ENERGY:
		energy = minf(MAX_ENERGY, energy + regen * delta)
		_energy_emit_timer -= delta
		if _energy_emit_timer <= 0.0 or absf(energy - _last_energy_emitted) >= 2.0:
			_energy_emit_timer = 0.12
			_last_energy_emitted = energy
			energy_changed.emit(energy, MAX_ENERGY)

	# Pit safety respawn
	if global_position.y > WorldData.WORLD_HEIGHT + 160.0:
		take_hit(20.0, global_position.x)
		if not _is_dead:
			global_position = spawn_point
			velocity = Vector2.ZERO

func _read_axis() -> float:
	if test_mode:
		return _test_axis
	var axis: float = touch_axis
	if Input.is_physical_key_pressed(KEY_A) or Input.is_physical_key_pressed(KEY_LEFT):
		axis -= 1.0
	if Input.is_physical_key_pressed(KEY_D) or Input.is_physical_key_pressed(KEY_RIGHT):
		axis += 1.0
	return clampf(axis, -1.0, 1.0)

func _read_vertical() -> float:
	if test_mode:
		return _test_vertical
	var v: float = touch_vertical
	if Input.is_physical_key_pressed(KEY_W) or Input.is_physical_key_pressed(KEY_UP):
		v -= 1.0
	if Input.is_physical_key_pressed(KEY_S) or Input.is_physical_key_pressed(KEY_DOWN):
		v += 1.0
	return clampf(v, -1.0, 1.0)

func _unhandled_input(event: InputEvent) -> void:
	if _is_dead:
		return
	if event is InputEventKey and not event.echo:
		var key: InputEventKey = event
		if key.physical_keycode in [KEY_SPACE, KEY_W, KEY_UP]:
			if key.pressed:
				_jump_held = true
				press_jump()
			else:
				_jump_held = false
		elif key.physical_keycode in [KEY_J, KEY_X]:
			if key.pressed:
				_attack_held = true
				_charge_timer = 0.0
				press_attack()
			else:
				if _charge_timer >= HEAVY_CHARGE_TIME:
					press_heavy_attack()
				_attack_held = false
				_charge_timer = 0.0
		elif key.physical_keycode in [KEY_C, KEY_U] and key.pressed:
			press_heavy_attack()
		elif key.physical_keycode in [KEY_SHIFT, KEY_K, KEY_L] and key.pressed:
			press_dash()
		elif key.physical_keycode in [KEY_Q, KEY_Z] and key.pressed:
			press_parry()
		elif key.physical_keycode in [KEY_H, KEY_R] and key.pressed:
			press_heal()
		elif key.physical_keycode == KEY_E and key.pressed:
			press_pulse()
		elif key.physical_keycode in [KEY_F, KEY_ENTER] and key.pressed:
			interact_requested.emit()

func press_jump() -> void:
	_jump_held = true
	_jump_buffer = JUMP_BUFFER_TIME

func release_jump() -> void:
	_jump_held = false

func _do_jump(is_double: bool) -> void:
	_jump_buffer = 0.0
	if is_double:
		_can_double_jump = false
		velocity.y = DOUBLE_JUMP_VELOCITY
		_spawn_burst(global_position + Vector2(0, -12), Color(0.45, 0.95, 1.0, 0.85), 8)
		AudioManager.play("jump", 0.0, 0.09)
		_sprite.scale = Vector2(0.42, 0.58)
	else:
		_coyote = 0.0
		velocity.y = JUMP_VELOCITY
		_spawn_burst(global_position, Color(0.75, 0.85, 0.95, 0.5), 5)
		AudioManager.play("jump", -2.0, 0.06)
		_sprite.scale = Vector2(0.43, 0.57)

func _do_wall_jump() -> void:
	_jump_buffer = 0.0
	_wall_jump_lock = WALL_JUMP_LOCK
	facing = -_wall_dir
	velocity.x = float(facing) * WALL_JUMP_VX
	velocity.y = WALL_JUMP_VY
	_can_double_jump = GameState.has_ability("double_jump")
	_can_air_dash = true
	_spawn_burst(global_position + Vector2(_wall_dir * 16.0, -40.0), Color(0.8, 0.9, 1.0, 0.6), 6)
	AudioManager.play("jump", 0.0, 0.14)
	_sprite.scale = Vector2(0.44, 0.56)

func _on_landed(impact_vy: float) -> void:
	var heavy: bool = impact_vy > 620.0
	AudioManager.play("land", -2.0 if heavy else -7.0, 0.08)
	_sprite.scale = Vector2(0.58, 0.42) if heavy else Vector2(0.55, 0.46)
	_spawn_burst(global_position, Color(0.72, 0.80, 0.90, 0.45), 7 if heavy else 4)
	if heavy:
		camera_shake.emit(5.0, 0.14)

func press_dash() -> void:
	if not GameState.has_ability("spectral_dash"):
		FloatingText.spawn(get_parent(), global_position + Vector2(0, -100), "Requer Passo Espectral" if GameState.language == "pt" else "Requires Spectral Dash", UiTheme.CYAN, 15)
		return
	if _dash_cooldown > 0.0 or _dash_timer > 0.0:
		_dash_buffer = ACTION_BUFFER_TIME
		return
	if not is_on_floor() and not _can_air_dash:
		return
	if not is_on_floor():
		_can_air_dash = false
	var mods: Dictionary = GameState.get_modifiers()
	_dash_timer = DASH_DURATION + float(mods["dash_invuln_bonus"])
	_dash_cooldown = DASH_COOLDOWN * float(mods["dash_cd_mult"])
	_ghost_timer = 0.0
	AudioManager.play("dash", 0.0, 0.08)
	_spawn_ghost(Color(0.35, 0.92, 1.0, 0.55))

func press_attack() -> void:
	if _attack_cooldown > 0.0 or _dash_timer > 0.0:
		_attack_buffer = ACTION_BUFFER_TIME
		return
	var vert: float = _read_vertical()
	if not is_on_floor() and vert > 0.5:
		_start_attack("down")
	elif vert < -0.5:
		_start_attack("up")
	else:
		_start_attack("side")

func press_heavy_attack() -> void:
	if _attack_cooldown > 0.05:
		return
	_start_attack("heavy")

func _start_attack(dir_mode: String) -> void:
	_attack_dir = dir_mode
	_attack_hit_ids.clear()
	_attack_timer = 0.28 if dir_mode == "heavy" else ATTACK_DURATION
	_attack_cooldown = 0.36 if dir_mode == "heavy" else ATTACK_COOLDOWN
	_combo_timer = COMBO_WINDOW
	_combo_step = (_combo_step + 1) % 2
	var mods: Dictionary = GameState.get_modifiers()
	var slash_color: Color = mods.get("slash_color", Color(0.35, 0.92, 1.0, 0.95))

	var rect: RectangleShape2D = _hit_shape.shape as RectangleShape2D
	_slash_sprite.visible = true
	_slash_sprite.modulate = Color(1.0, 0.88, 0.42, 0.98) if dir_mode == "heavy" else slash_color
	match dir_mode:
		"up":
			rect.size = Vector2(96, 118)
			_hit_shape.position = Vector2(0, -112)
			_slash_sprite.position = Vector2(0, -112)
			_slash_sprite.rotation = -PI * 0.5
			_slash_sprite.scale = Vector2(1.0, 1.0)
		"down":
			rect.size = Vector2(102, 108)
			_hit_shape.position = Vector2(0, 12)
			_slash_sprite.position = Vector2(0, 14)
			_slash_sprite.rotation = PI * 0.5
			_slash_sprite.scale = Vector2(1.0, 1.0)
		"heavy":
			rect.size = Vector2(168, 112)
			_hit_shape.position = Vector2(float(facing) * 84.0, -52)
			_slash_sprite.position = Vector2(float(facing) * 84.0, -52)
			_slash_sprite.rotation = 0.0
			_slash_sprite.scale = Vector2(float(facing) * 1.55, 1.35)
			camera_shake.emit(4.5, 0.12)
		_:
			rect.size = Vector2(124, 84)
			_hit_shape.position = Vector2(float(facing) * 68.0, -52)
			_slash_sprite.position = Vector2(float(facing) * 68.0, -52)
			_slash_sprite.rotation = 0.0
			_slash_sprite.scale = Vector2(float(facing) * 1.08, 1.0 if _combo_step == 0 else -1.0)
	_hitbox.monitoring = true
	AudioManager.play("slash", 2.0 if dir_mode == "heavy" else 0.0, 0.10)

func press_parry() -> void:
	if _parry_cooldown > 0.0 or _parry_timer > 0.0:
		return
	var mods: Dictionary = GameState.get_modifiers()
	_parry_timer = PARRY_DURATION + float(mods["parry_window_bonus"])
	_parry_cooldown = PARRY_COOLDOWN * float(mods["parry_cd_mult"])
	AudioManager.play("ui", 2.0, 0.05)

func press_heal() -> void:
	if energy < HEAL_ECHO_COST or health.current_health >= health.max_health:
		return
	var mods: Dictionary = GameState.get_modifiers()
	energy -= HEAL_ECHO_COST
	var heal_amt: float = HEAL_HP_AMOUNT + float(mods["heal_bonus_hp"])
	health.heal(heal_amt)
	energy_changed.emit(energy, MAX_ENERGY)
	AudioManager.play("heal")
	FloatingText.spawn(get_parent(), global_position + Vector2(0, -108), "+%d HP" % int(round(heal_amt)), UiTheme.EMERALD, 20)
	_heal_aura.visible = true
	_heal_aura.scale = Vector2(0.5, 0.5)
	var tw: Tween = create_tween()
	tw.tween_property(_heal_aura, "scale", Vector2(1.45, 1.45), 0.38)
	tw.parallel().tween_property(_heal_aura, "modulate:a", 0.0, 0.38)
	tw.tween_callback(func() -> void:
		if is_instance_valid(_heal_aura):
			_heal_aura.visible = false
			_heal_aura.modulate.a = 1.0)

func press_ability() -> void:
	# Kept for compatibility: heals if hurt, else unleashes Echo Pulse.
	if health.current_health < health.max_health * 0.85 and energy >= HEAL_ECHO_COST:
		press_heal()
	else:
		press_pulse()

func press_pulse() -> void:
	if energy < PULSE_ECHO_COST:
		return
	energy -= PULSE_ECHO_COST
	energy_changed.emit(energy, MAX_ENERGY)
	AudioManager.play("pulse")
	camera_shake.emit(6.5, 0.18)
	var ring := _make_ring(28.0, Color(0.35, 0.92, 1.0, 0.78))
	ring.global_position = global_position + Vector2(0, -52)
	ring.z_index = 6
	get_parent().add_child(ring)
	var tw: Tween = ring.create_tween()
	tw.tween_property(ring, "scale", Vector2(9.5, 9.5), 0.34).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	tw.parallel().tween_property(ring, "modulate:a", 0.0, 0.34)
	tw.tween_callback(ring.queue_free)
	# Damage nearby enemies, bosses, and deflect projectiles!
	var mods: Dictionary = GameState.get_modifiers()
	var pulse_dmg: float = PULSE_DAMAGE * float(mods["damage_mult"])
	var origin: Vector2 = global_position + Vector2(0, -52)
	for node: Node in get_tree().get_nodes_in_group("enemies") + get_tree().get_nodes_in_group("bosses"):
		if node is Node2D and node.has_method("take_hit"):
			if (node as Node2D).global_position.distance_to(origin) < 250.0:
				node.take_hit(pulse_dmg, global_position.x, true)
	for proj: Node in get_tree().get_nodes_in_group("projectiles"):
		if proj is EnemyProjectile and proj.global_position.distance_to(origin) < 260.0:
			var dir: Vector2 = (proj.global_position - origin).normalized()
			proj.deflect(dir)

func gain_echo(amount: float) -> void:
	energy = minf(MAX_ENERGY, energy + amount)
	energy_changed.emit(energy, MAX_ENERGY)

func take_hit(amount: float, from_x: float, parryable: bool = true, projectile: Node = null) -> bool:
	if _is_dead:
		return false
	# Successful Hollow Knight-style PARRY!
	if _parry_timer > 0.0 and parryable:
		var mods: Dictionary = GameState.get_modifiers()
		var gain: float = PARRY_ECHO_REWARD + float(mods["parry_echo_bonus"])
		gain_echo(gain)
		_parry_timer = 0.0
		_invuln_timer = maxf(_invuln_timer, 0.38)
		AudioManager.play("parry", 3.0, 0.04)
		AudioManager.vibrate(45)
		camera_shake.emit(7.5, 0.16)
		_trigger_hitstop(0.075)
		FloatingText.spawn(get_parent(), global_position + Vector2(0, -110), "PARRY!" if GameState.language == "en" else "APARAR!", UiTheme.GOLD, 24)
		if projectile is EnemyProjectile:
			(projectile as EnemyProjectile).deflect(Vector2(signf(from_x - global_position.x), -0.15))
		return false
	var mods: Dictionary = GameState.get_modifiers()
	var reduced: float = maxf(1.0, amount * (1.0 - float(mods["damage_reduction"])))
	if health.take_damage(reduced):
		_hurt_timer = 0.28
		_invuln_timer = HURT_INVULN
		velocity.x = signf(global_position.x - from_x) * 330.0
		velocity.y = -260.0
		AudioManager.play("hurt")
		AudioManager.vibrate(70)
		camera_shake.emit(8.0, 0.20)
		_trigger_hitstop(0.055)
		FloatingText.spawn(get_parent(), global_position + Vector2(0, -104), "-%d" % int(round(reduced)), UiTheme.CRIMSON, 22)
		return true
	return false

func _on_hitbox_area(area: Area2D) -> void:
	if area is EnemyProjectile:
		var p: EnemyProjectile = area as EnemyProjectile
		if not p.from_player:
			p.deflect(Vector2(float(facing), -0.12))
			gain_echo(10.0)
			AudioManager.play("parry", 0.0, 0.10)
			_trigger_hitstop(0.045)
			if _attack_dir == "down":
				_pogo_bounce()
		return
	var target: Node = area.get_parent()
	if target != null:
		_apply_melee_hit(target)

func _on_hitbox_body(body: Node) -> void:
	if body == null:
		return
	if body.is_in_group("breakable_floor"):
		if _attack_dir == "down" and GameState.has_ability("down_strike"):
			if body.has_method("shatter"):
				body.shatter()
			_pogo_bounce()
		return
	_apply_melee_hit(body)

func _apply_melee_hit(target: Node) -> void:
	if not target.has_method("take_hit"):
		return
	var tid: int = target.get_instance_id()
	if _attack_hit_ids.has(tid):
		return
	_attack_hit_ids[tid] = true
	var mods: Dictionary = GameState.get_modifiers()
	var is_heavy: bool = _attack_dir == "heavy"
	var dmg: float = BASE_ATTACK_DAMAGE * float(mods["damage_mult"])
	if is_heavy:
		dmg *= 2.1 * float(mods["heavy_mult"])
	elif _attack_dir == "down":
		dmg *= 1.15
	target.take_hit(dmg, global_position.x, is_heavy)
	gain_echo(18.0 if is_heavy else 12.0)
	FloatingText.spawn(get_parent(), (target as Node2D).global_position + Vector2(0, -110), str(int(round(dmg))), UiTheme.GOLD if is_heavy else UiTheme.CYAN, 24 if is_heavy else 19)
	camera_shake.emit(6.5 if is_heavy else 3.2, 0.14 if is_heavy else 0.08)
	_trigger_hitstop(0.068 if is_heavy else 0.042)
	# Authentic Hollow Knight hit recoil & pogo bounce
	if _attack_dir == "down":
		_pogo_bounce()
	elif _attack_dir == "side":
		velocity.x -= float(facing) * 145.0

func _pogo_bounce() -> void:
	velocity.y = POGO_BOUNCE_VY
	_can_double_jump = GameState.has_ability("double_jump")
	_can_air_dash = true
	AudioManager.play("pogo")
	_spawn_burst(global_position + Vector2(0, 8), Color(0.45, 0.96, 1.0, 0.9), 8)

func _trigger_hitstop(duration: float) -> void:
	if _hitstop_active or test_mode:
		return
	_hitstop_active = true
	Engine.time_scale = 0.22
	await get_tree().create_timer(duration, true, false, true).timeout
	Engine.time_scale = 1.0
	_hitstop_active = false

func _on_died() -> void:
	_is_dead = true
	var death_pos: Vector2 = global_position
	GameState.shade_active = true
	GameState.shade_pos = death_pos
	GameState.shade_echo_held = maxf(energy * 0.5, 40.0)
	AudioManager.play("hurt", 2.0, 0.04)
	died_at.emit(death_pos)

func respawn_at_checkpoint() -> void:
	_is_dead = false
	health.max_health = GameState.get_max_hp()
	health.reset_health()
	energy = 60.0
	energy_changed.emit(energy, MAX_ENERGY)
	global_position = spawn_point
	velocity = Vector2.ZERO
	_invuln_timer = 1.2
	_hurt_timer = 0.0

func _fx_acquire() -> Dictionary:
	for entry: Dictionary in _fx_pool:
		if not bool(entry["active"]):
			entry["active"] = true
			return entry
	if _fx_pool.size() >= 72:
		return {}
	var node := Polygon2D.new()
	node.polygon = PackedVector2Array([Vector2(-4, 0), Vector2(0, -4), Vector2(4, 0), Vector2(0, 4)])
	node.z_index = 4
	get_parent().add_child(node)
	var ghost := Sprite2D.new()
	ghost.z_index = 3
	ghost.visible = false
	get_parent().add_child(ghost)
	var created: Dictionary = {"active": true, "dot": node, "ghost": ghost,
		"vel": Vector2.ZERO, "life": 0.0, "max_life": 0.3, "is_ghost": false}
	_fx_pool.append(created)
	return created

func _update_fx_pool(delta: float) -> void:
	for entry: Dictionary in _fx_pool:
		if not bool(entry["active"]):
			continue
		entry["life"] = float(entry["life"]) - delta
		var frac: float = clampf(float(entry["life"]) / maxf(float(entry["max_life"]), 0.01), 0.0, 1.0)
		if bool(entry["is_ghost"]):
			var g: Sprite2D = entry["ghost"]
			g.modulate.a = frac * 0.5
			if float(entry["life"]) <= 0.0:
				g.visible = false
				entry["active"] = false
		else:
			var d: Polygon2D = entry["dot"]
			d.global_position += (entry["vel"] as Vector2) * delta
			entry["vel"] = (entry["vel"] as Vector2).lerp(Vector2(0, 60.0), delta * 4.0)
			d.modulate.a = frac
			if float(entry["life"]) <= 0.0:
				d.visible = false
				entry["active"] = false

func _spawn_ghost(tint: Color) -> void:
	if _sprite == null or get_parent() == null:
		return
	var entry: Dictionary = _fx_acquire()
	if entry.is_empty():
		return
	var ghost: Sprite2D = entry["ghost"]
	(entry["dot"] as Polygon2D).visible = false
	ghost.texture = _sprite.texture
	ghost.scale = _sprite.scale
	ghost.flip_h = _sprite.flip_h
	ghost.modulate = tint
	ghost.global_position = _sprite.global_position
	ghost.visible = true
	entry["is_ghost"] = true
	entry["life"] = 0.30
	entry["max_life"] = 0.30

func _spawn_burst(pos: Vector2, color: Color, count: int) -> void:
	if get_parent() == null:
		return
	for i: int in range(count):
		var entry: Dictionary = _fx_acquire()
		if entry.is_empty():
			return
		var dot: Polygon2D = entry["dot"]
		(entry["ghost"] as Sprite2D).visible = false
		dot.color = color
		dot.modulate = Color.WHITE
		dot.global_position = pos
		dot.visible = true
		entry["is_ghost"] = false
		entry["vel"] = Vector2(randf_range(-1.0, 1.0), randf_range(-1.2, 0.2)).normalized() * randf_range(35.0, 110.0)
		entry["life"] = 0.32
		entry["max_life"] = 0.32

func _update_pose(_axis: float) -> void:
	var pose: String = "idle"
	if _hurt_timer > 0.0:
		pose = "hurt"
	elif _attack_timer > 0.0:
		pose = "attack"
	elif _dash_timer > 0.0:
		pose = "dash"
	elif not is_on_floor():
		pose = "jump" if velocity.y < 0.0 else "fall"
	elif absf(velocity.x) > 240.0:
		pose = "run"
	elif absf(velocity.x) > 25.0:
		pose = "walk"
	if _textures.has(pose):
		_sprite.texture = _textures[pose]
	_sprite.flip_h = facing < 0
	# Smooth squash-and-stretch return to 0.5
	_sprite.scale = _sprite.scale.lerp(Vector2(0.5, 0.5), 0.24)
	if _is_wall_sliding:
		_sprite.modulate = Color(0.85, 0.96, 1.0)
	elif _hurt_timer > 0.0:
		_sprite.modulate = Color(1.8, 0.65, 0.65)
	elif _invuln_timer > 0.0 and int(_anim_time * 18.0) % 2 == 0:
		_sprite.modulate = Color(1.0, 1.0, 1.0, 0.45)
	else:
		_sprite.modulate = Color.WHITE
	var bob: float = sin(_anim_time * (9.5 if pose in ["walk", "run"] else 2.5)) * (3.2 if pose in ["walk", "run"] else 1.6)
	_sprite.position.y = -74.0 + bob
