class_name EnemyBase
extends CharacterBody2D
## Unified enemy entity supporting all 5 archetypes from the repository:
## hollow_crawler, ash_sentinel, wisp_reaver, bell_acolyte, root_wraith.

signal died(enemy: EnemyBase)

enum State { PATROL, CHASE, PREPARE, ATTACK, RECOVERY, HURT, DEAD }

const GRAVITY: float = 1500.0

var kind: String = "root_wraith"
var health: HealthComponent
var state: State = State.PATROL
var patrol_min_x: float = 0.0
var patrol_max_x: float = 0.0
var home_y: float = 0.0
var direction: int = -1
var target: Node2D = null

var is_flying: bool = false
var detect_range: float = 340.0
var attack_range: float = 110.0
var patrol_speed: float = 65.0
var chase_speed: float = 135.0
var attack_damage: float = 16.0
var telegraph_sec: float = 0.50
var attack_sec: float = 0.30
var recovery_sec: float = 0.68

var _sprite: Sprite2D
var _hurtbox: Area2D
var _hp_bar_bg: ColorRect
var _hp_bar_fill: ColorRect
var _textures: Dictionary = {}
var _timer: float = 0.0
var _anim_time: float = 0.0
var _hit_done: bool = false
var _shot_fired: bool = false
var _flash_timer: float = 0.0
var _poise: float = 0.0
var _telegraph_ring: Polygon2D

func configure(p_kind: String, p_min_x: float, p_max_x: float) -> void:
	kind = p_kind
	patrol_min_x = p_min_x
	patrol_max_x = p_max_x

func _ready() -> void:
	add_to_group("enemies")
	collision_layer = 4
	collision_mask = 1
	home_y = global_position.y
	if patrol_max_x <= patrol_min_x:
		patrol_min_x = global_position.x - 220.0
		patrol_max_x = global_position.x + 220.0

	var max_hp: float = 60.0
	var body_size: Vector2 = Vector2(56, 110)
	var sprite_scale: Vector2 = Vector2(0.46, 0.46)
	var sprite_offset_y: float = -72.0

	match kind:
		"hollow_crawler":
			max_hp = 44.0
			detect_range = 280.0
			attack_range = 145.0
			patrol_speed = 62.0
			chase_speed = 128.0
			attack_damage = 14.0
			telegraph_sec = 0.44
			attack_sec = 0.30
			recovery_sec = 0.58
			body_size = Vector2(64, 52)
			sprite_scale = Vector2(0.68, 0.68)
			sprite_offset_y = -42.0
			_load_tex("idle", "res://assets/enemies/hollow_crawler/idle.png")
			_load_tex("walk", "res://assets/enemies/hollow_crawler/walk.png")
			_load_tex("attack", "res://assets/enemies/hollow_crawler/attack.png")
		"ash_sentinel":
			max_hp = 88.0
			detect_range = 320.0
			attack_range = 98.0
			patrol_speed = 50.0
			chase_speed = 122.0
			attack_damage = 22.0
			telegraph_sec = 0.58
			attack_sec = 0.26
			recovery_sec = 0.72
			body_size = Vector2(60, 118)
			sprite_scale = Vector2(0.95, 0.95)
			sprite_offset_y = -62.0
			_load_tex("idle", "res://assets/enemies/ash_sentinel/idle.png")
			_load_tex("walk", "res://assets/enemies/ash_sentinel/walk_1.png")
			_load_tex("attack", "res://assets/enemies/ash_sentinel/attack.png")
			_load_tex("guard", "res://assets/enemies/ash_sentinel/guard.png")
		"wisp_reaver":
			is_flying = true
			max_hp = 52.0
			detect_range = 420.0
			attack_range = 330.0
			patrol_speed = 70.0
			chase_speed = 110.0
			attack_damage = 14.0
			telegraph_sec = 0.62
			attack_sec = 0.28
			recovery_sec = 1.25
			body_size = Vector2(52, 74)
			sprite_scale = Vector2(0.75, 0.75)
			sprite_offset_y = -42.0
			_load_tex("idle", "res://assets/enemies/wisp_reaver/idle.png")
			_load_tex("walk", "res://assets/enemies/wisp_reaver/hover.png")
			_load_tex("attack", "res://assets/enemies/wisp_reaver/attack.png")
		"bell_acolyte":
			is_flying = true
			max_hp = 68.0
			detect_range = 440.0
			attack_range = 350.0
			patrol_speed = 65.0
			chase_speed = 100.0
			attack_damage = 16.0
			telegraph_sec = 0.68
			attack_sec = 0.30
			recovery_sec = 1.35
			body_size = Vector2(58, 84)
			sprite_scale = Vector2(0.84, 0.84)
			sprite_offset_y = -46.0
			_load_tex("idle", "res://assets/enemies/wisp_reaver/idle.png")
			_load_tex("walk", "res://assets/enemies/wisp_reaver/hover.png")
			_load_tex("attack", "res://assets/enemies/wisp_reaver/attack.png")
		_:
			max_hp = 70.0
			detect_range = 420.0
			attack_range = 150.0
			patrol_speed = 72.0
			chase_speed = 160.0
			attack_damage = 16.0
			telegraph_sec = 0.54
			attack_sec = 0.36
			recovery_sec = 0.78
			body_size = Vector2(68, 128)
			sprite_scale = Vector2(0.46, 0.46)
			sprite_offset_y = -74.0
			_load_tex("idle", "res://assets/enemies/root_wraith/idle.png")
			_load_tex("walk", "res://assets/enemies/root_wraith/walk.png")
			_load_tex("attack", "res://assets/enemies/root_wraith/attack.png")
			_load_tex("death", "res://assets/enemies/root_wraith/death.png")

	health = HealthComponent.new()
	health.max_health = max_hp
	add_child(health)
	health.health_changed.connect(_on_health_changed)
	health.died.connect(_on_died)

	_sprite = Sprite2D.new()
	_sprite.texture = _textures.get("idle")
	_sprite.scale = sprite_scale
	_sprite.position = Vector2(0, sprite_offset_y)
	if kind == "bell_acolyte":
		_sprite.modulate = Color(0.88, 0.74, 1.0)
	add_child(_sprite)

	var eshadow := Polygon2D.new()
	var epts := PackedVector2Array()
	for i: int in range(18):
		var ea: float = TAU * float(i) / 18.0
		epts.append(Vector2(cos(ea) * body_size.x * 0.52, sin(ea) * 7.0))
	eshadow.polygon = epts
	eshadow.color = Color(0, 0, 0, 0.40)
	eshadow.position = Vector2(0, -3)
	eshadow.z_index = -1
	add_child(eshadow)

	var col := CollisionShape2D.new()
	var rect := RectangleShape2D.new()
	rect.size = Vector2(body_size.x * 0.75, body_size.y * 0.9)
	col.shape = rect
	col.position = Vector2(0, -body_size.y * 0.45)
	add_child(col)

	_hurtbox = Area2D.new()
	_hurtbox.collision_layer = 4
	_hurtbox.collision_mask = 0
	var hshape := CollisionShape2D.new()
	var hrect := RectangleShape2D.new()
	hrect.size = body_size
	hshape.shape = hrect
	hshape.position = Vector2(0, -body_size.y * 0.5)
	_hurtbox.add_child(hshape)
	add_child(_hurtbox)

	_telegraph_ring = Polygon2D.new()
	var ring_pts := PackedVector2Array()
	for i: int in range(24):
		var a: float = TAU * float(i) / 24.0
		ring_pts.append(Vector2(cos(a), sin(a)) * 46.0)
	_telegraph_ring.polygon = ring_pts
	_telegraph_ring.color = Color(1.0, 0.78, 0.30, 0.35)
	_telegraph_ring.position = Vector2(0, -body_size.y * 0.5)
	_telegraph_ring.visible = false
	add_child(_telegraph_ring)

	# Compact diegetic health bar (shown after taking damage)
	_hp_bar_bg = ColorRect.new()
	_hp_bar_bg.color = Color(0.05, 0.06, 0.12, 0.85)
	_hp_bar_bg.size = Vector2(54, 6)
	_hp_bar_bg.position = Vector2(-27, -body_size.y - 18)
	_hp_bar_bg.visible = false
	add_child(_hp_bar_bg)
	_hp_bar_fill = ColorRect.new()
	_hp_bar_fill.color = Color(0.92, 0.28, 0.30)
	_hp_bar_fill.size = Vector2(54, 6)
	_hp_bar_fill.position = Vector2(0, 0)
	_hp_bar_bg.add_child(_hp_bar_fill)

func _load_tex(key: String, path: String) -> void:
	if ResourceLoader.exists(path):
		_textures[key] = load(path)

func _physics_process(delta: float) -> void:
	if state == State.DEAD:
		return
	# Performance: distant patrol enemies tick at a reduced rate.
	if target != null and state == State.PATROL and absf(target.global_position.x - global_position.x) > 1500.0:
		if Engine.get_physics_frames() % 4 != 0:
			return
		delta *= 4.0
	if _flash_timer > 0.0:
		_flash_timer -= delta
		if _flash_timer <= 0.0 and state != State.PREPARE:
			_restore_tint()
	_poise = maxf(0.0, _poise - 26.0 * delta)
	_anim_time += delta
	_timer -= delta
	if is_flying:
		var hover_y: float = home_y + sin(_anim_time * 2.8) * 18.0
		velocity.y = (hover_y - global_position.y) * 4.0
	elif not is_on_floor():
		velocity.y += GRAVITY * delta

	var dist_x: float = 99999.0
	var dist_y: float = 99999.0
	if target != null:
		dist_x = target.global_position.x - global_position.x
		dist_y = target.global_position.y - global_position.y
	var dist: float = sqrt(dist_x * dist_x + dist_y * dist_y)

	match state:
		State.PATROL:
			velocity.x = float(direction) * patrol_speed
			if global_position.x <= patrol_min_x:
				direction = 1
			elif global_position.x >= patrol_max_x:
				direction = -1
			_set_pose("walk")
			if dist < detect_range and absf(dist_y) < (240.0 if is_flying else 160.0):
				state = State.CHASE
		State.CHASE:
			direction = 1 if dist_x > 0.0 else -1
			var move_dir: float = float(direction)
			if is_flying and absf(dist_x) < 180.0:
				move_dir = -float(direction) * 0.6
			velocity.x = move_dir * chase_speed
			_set_pose("walk")
			if dist < attack_range and (is_flying or absf(dist_y) < 120.0):
				state = State.PREPARE
				_timer = telegraph_sec
				_shot_fired = false
				_hit_done = false
				velocity.x = 0.0
			elif dist > detect_range * 1.9:
				state = State.PATROL
		State.PREPARE:
			velocity.x = 0.0
			_telegraph_ring.visible = true
			var tp: float = 1.0 - clampf(_timer / maxf(telegraph_sec, 0.01), 0.0, 1.0)
			_telegraph_ring.scale = Vector2.ONE * lerpf(1.35, 0.72, tp)
			_telegraph_ring.color.a = lerpf(0.16, 0.55, tp)
			_set_pose("guard" if _textures.has("guard") else "idle")
			# Golden telegraph glint indicates parryable strike!
			_sprite.modulate = Color(1.6, 1.35, 0.55) if int(_anim_time * 16.0) % 2 == 0 else Color(1.4, 0.85, 0.75)
			if _timer <= 0.0:
				state = State.ATTACK
				_timer = attack_sec
				_telegraph_ring.visible = false
				_restore_tint()
		State.ATTACK:
			_set_pose("attack")
			if is_flying:
				velocity.x = 0.0
				if not _shot_fired and target != null:
					_shot_fired = true
					_fire_projectile()
			else:
				velocity.x = float(direction) * (390.0 if kind == "hollow_crawler" else 310.0)
				if not _hit_done and target != null and absf(dist_x) < 92.0 and absf(dist_y) < 98.0:
					_hit_done = true
					if target.has_method("take_hit"):
						target.take_hit(attack_damage, global_position.x, true)
			if _timer <= 0.0:
				state = State.RECOVERY
				_timer = recovery_sec
		State.RECOVERY:
			velocity.x = move_toward(velocity.x, 0.0, 900.0 * delta)
			_set_pose("idle")
			if _timer <= 0.0:
				state = State.CHASE
		State.HURT:
			velocity.x = move_toward(velocity.x, 0.0, 1200.0 * delta)
			if _timer <= 0.0:
				state = State.CHASE

	_sprite.flip_h = (direction > 0) if kind == "root_wraith" else (direction < 0)
	move_and_slide()

func _fire_projectile() -> void:
	if target == null or get_parent() == null:
		return
	var origin: Vector2 = global_position + Vector2(0, -40)
	var aim: Vector2 = (target.global_position + Vector2(0, -48) - origin).normalized()
	if kind == "bell_acolyte":
		AudioManager.play("sonar", -4.0, 0.08)
		for angle_deg: float in [-10.0, 10.0]:
			var p := EnemyProjectile.new()
			p.add_to_group("projectiles")
			p.setup(origin, aim.rotated(deg_to_rad(angle_deg)) * 310.0, attack_damage, Color(0.82, 0.62, 1.0), 11.0)
			get_parent().add_child(p)
	else:
		AudioManager.play("pulse", -8.0, 0.14)
		var p := EnemyProjectile.new()
		p.add_to_group("projectiles")
		p.setup(origin, aim * 320.0, attack_damage, Color(0.35, 0.90, 1.0), 11.0)
		get_parent().add_child(p)

func _set_pose(key: String) -> void:
	if _textures.has(key):
		_sprite.texture = _textures[key]

func _restore_tint() -> void:
	_sprite.modulate = Color(0.88, 0.74, 1.0) if kind == "bell_acolyte" else Color.WHITE

func _on_health_changed(current: float, maximum: float) -> void:
	if _hp_bar_bg == null:
		return
	_hp_bar_bg.visible = current < maximum and current > 0.0
	_hp_bar_fill.size.x = 54.0 * clampf(current / maxf(maximum, 1.0), 0.0, 1.0)

func take_hit(amount: float, from_x: float, heavy: bool = false) -> void:
	if state == State.DEAD:
		return
	if health.take_damage(amount):
		# Poise: light hits don't cancel a telegraphed strike; heavy hits and
		# accumulated pressure break it, rewarding aggressive play.
		_poise += 55.0 if heavy else 24.0
		var interrupted: bool = state != State.PREPARE or _poise >= 70.0
		if interrupted:
			state = State.HURT
			_timer = 0.42 if heavy else 0.28
			_telegraph_ring.visible = false
			if _poise >= 70.0:
				_poise = 0.0
				_timer = 0.62
		velocity.x = signf(global_position.x - from_x) * (340.0 if heavy else 235.0)
		AudioManager.play("hit", 2.0 if heavy else 0.0, 0.10)
		_sprite.modulate = Color(2.2, 2.2, 2.2)
		_flash_timer = 0.09

func _on_died() -> void:
	state = State.DEAD
	velocity = Vector2.ZERO
	_hp_bar_bg.visible = false
	if _textures.has("death"):
		_sprite.texture = _textures["death"]
	_hurtbox.set_deferred("monitoring", false)
	_hurtbox.set_deferred("monitorable", false)
	set_deferred("collision_layer", 0)
	AudioManager.play("enemy_die")
	GameState.record_kill(kind)
	died.emit(self)
	var tw: Tween = create_tween()
	tw.tween_interval(0.55)
	tw.tween_property(_sprite, "modulate:a", 0.0, 0.6)
	tw.tween_callback(queue_free)
