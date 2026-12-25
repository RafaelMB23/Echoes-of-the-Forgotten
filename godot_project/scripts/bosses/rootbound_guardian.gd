class_name RootboundGuardian
extends CharacterBody2D
## Boss I: The Rootbound Guardian ("O Guardião das Raízes").
## 3 escalating phases: Slam + Root Spikes, Parryable Sweep, Thorn Barrage,
## Leap Slam, Ceiling Fall rocks, and Stagger vulnerability.
## Rewards: WALL_CLIMB ability + relic_guardian_crown + memory_rootbound_guardian.

signal awakened(boss_name: String, max_hp: float)
signal hp_changed(current: float, maximum: float, phase: int)
signal defeated(boss_id: String)
signal camera_shake(intensity: float, duration: float)

enum State { DORMANT, AWAKENING, STALK, PREP_SLAM, SLAM, PREP_SWEEP, SWEEP, PREP_BARRAGE, BARRAGE, PREP_LEAP, LEAP, STAGGER, DEAD }

const BOSS_ID: String = "rootbound_guardian"
const MAX_HP: float = 420.0
const GRAVITY: float = 1520.0
const ARENA_MIN_X: float = 3900.0
const ARENA_MAX_X: float = 4860.0
const GROUND_Y: float = 655.0

var health: HealthComponent
var state: State = State.DORMANT
var phase: int = 1
var target: Node2D = null
var facing: int = -1
var stagger_value: float = 0.0

var _sprite: Sprite2D
var _hurtbox: Area2D
var _halo: Polygon2D
var _textures: Dictionary = {}
var _timer: float = 0.0
var _attack_idx: int = 0
var _leap_target_x: float = 4400.0
var _hit_done: bool = false
var _shot_done: bool = false
var _anim_time: float = 0.0

func _ready() -> void:
	add_to_group("bosses")
	collision_layer = 4
	collision_mask = 1
	health = HealthComponent.new()
	health.max_health = MAX_HP
	add_child(health)
	health.health_changed.connect(func(c: float, m: float) -> void: hp_changed.emit(c, m, phase))
	health.died.connect(_on_died)

	for pose: String in ["idle", "stalk", "slam", "sweep", "charge"]:
		var p: String = "res://assets/bosses/rootbound_guardian/" + pose + ".png"
		if ResourceLoader.exists(p):
			_textures[pose] = load(p)

	_sprite = Sprite2D.new()
	_sprite.texture = _textures.get("idle")
	_sprite.scale = Vector2(0.85, 0.85)
	_sprite.position = Vector2(0, -108)
	add_child(_sprite)

	_halo = Polygon2D.new()
	var pts := PackedVector2Array()
	for i: int in range(18):
		var a: float = TAU * float(i) / 18.0
		pts.append(Vector2(cos(a), sin(a)) * 104.0)
	_halo.polygon = pts
	_halo.color = Color(1.0, 0.82, 0.25, 0.35)
	_halo.position = Vector2(0, -105)
	_halo.visible = false
	add_child(_halo)

	var col := CollisionShape2D.new()
	var rect := RectangleShape2D.new()
	rect.size = Vector2(110, 190)
	col.shape = rect
	col.position = Vector2(0, -95)
	add_child(col)

	_hurtbox = Area2D.new()
	_hurtbox.collision_layer = 4
	_hurtbox.collision_mask = 0
	var hshape := CollisionShape2D.new()
	var hrect := RectangleShape2D.new()
	hrect.size = Vector2(138, 200)
	hshape.shape = hrect
	hshape.position = Vector2(0, -100)
	_hurtbox.add_child(hshape)
	add_child(_hurtbox)

	if BOSS_ID in GameState.defeated_bosses:
		state = State.DEAD
		visible = false
		_hurtbox.monitoring = false
		_hurtbox.monitorable = false
		set_deferred("collision_layer", 0)

func is_active() -> bool:
	return state != State.DORMANT and state != State.DEAD

func awaken() -> void:
	if state != State.DORMANT:
		return
	state = State.AWAKENING
	_timer = 1.35
	AudioManager.play("boss_roar", 3.0, 0.04)
	camera_shake.emit(10.0, 0.45)
	var bname: String = "O Guardião das Raízes" if GameState.language == "pt" else "The Rootbound Guardian"
	awakened.emit(bname, MAX_HP)
	hp_changed.emit(health.current_health, MAX_HP, phase)

func _physics_process(delta: float) -> void:
	if state == State.DEAD or state == State.DORMANT:
		return
	_anim_time += delta
	_timer -= delta
	if not is_on_floor():
		velocity.y += GRAVITY * delta

	var ratio: float = health.current_health / MAX_HP
	if phase == 1 and ratio < 0.66:
		phase = 2
		AudioManager.play("boss_roar", 2.0, 0.08)
		camera_shake.emit(9.0, 0.35)
		hp_changed.emit(health.current_health, MAX_HP, phase)
	elif phase == 2 and ratio < 0.33:
		phase = 3
		AudioManager.play("boss_roar", 3.0, 0.12)
		camera_shake.emit(12.0, 0.45)
		hp_changed.emit(health.current_health, MAX_HP, phase)

	var dist_x: float = 0.0
	if target != null:
		dist_x = target.global_position.x - global_position.x

	_halo.visible = state in [State.PREP_SWEEP, State.STAGGER]
	match state:
		State.AWAKENING:
			velocity.x = 0.0
			_set_pose("idle")
			if _timer <= 0.0:
				state = State.STALK
				_timer = 0.85
		State.STALK:
			facing = 1 if dist_x > 0.0 else -1
			_set_pose("stalk")
			var spd: float = 135.0 if phase == 1 else (175.0 if phase == 2 else 210.0)
			velocity.x = float(facing) * spd
			if _timer <= 0.0:
				_choose_attack()
		State.PREP_SLAM:
			velocity.x = 0.0
			_set_pose("slam")
			_sprite.modulate = Color(1.4, 0.75, 0.75)
			if _timer <= 0.0:
				_sprite.modulate = Color.WHITE
				state = State.SLAM
				_timer = 0.45
				_spawn_root_spikes()
				AudioManager.play("boss_slam", 3.0, 0.05)
				camera_shake.emit(10.0, 0.25)
		State.SLAM:
			velocity.x = 0.0
			if _timer <= 0.0:
				state = State.STALK
				_timer = 1.0 if phase == 1 else 0.72
		State.PREP_SWEEP:
			velocity.x = 0.0
			facing = 1 if dist_x > 0.0 else -1
			_set_pose("charge")
			_halo.color = Color(1.0, 0.84, 0.25, 0.45)
			if _timer <= 0.0:
				state = State.SWEEP
				_timer = 0.36
				_hit_done = false
		State.SWEEP:
			_set_pose("sweep")
			velocity.x = float(facing) * (470.0 if phase == 1 else 560.0)
			if not _hit_done and target != null and absf(dist_x) < 128.0 and absf(target.global_position.y - global_position.y) < 125.0:
				_hit_done = true
				if target.has_method("take_hit"):
					var hit: bool = target.take_hit(22.0, global_position.x, true)
					if not hit:
						# Player parried the boss sweep -> STAGGER!
						_enter_stagger()
						return
			if _timer <= 0.0:
				state = State.STALK
				_timer = 0.85
		State.PREP_BARRAGE:
			velocity.x = 0.0
			_set_pose("idle")
			if _timer <= 0.0:
				state = State.BARRAGE
				_timer = 0.55
				_shot_done = false
		State.BARRAGE:
			if not _shot_done:
				_shot_done = true
				_fire_thorn_barrage()
			if _timer <= 0.0:
				state = State.STALK
				_timer = 0.9
		State.PREP_LEAP:
			velocity.x = 0.0
			_set_pose("charge")
			if target != null:
				_leap_target_x = clampf(target.global_position.x, ARENA_MIN_X + 80.0, ARENA_MAX_X - 80.0)
			if _timer <= 0.0:
				state = State.LEAP
				_timer = 0.95
				velocity.y = -760.0
				velocity.x = (_leap_target_x - global_position.x) * 1.15
		State.LEAP:
			if is_on_floor() and _timer < 0.72:
				velocity.x = 0.0
				_spawn_root_spikes()
				AudioManager.play("boss_slam", 3.5, 0.05)
				camera_shake.emit(11.0, 0.30)
				state = State.STALK
				_timer = 0.85
		State.STAGGER:
			velocity.x = move_toward(velocity.x, 0.0, 900.0 * delta)
			_halo.color = Color(0.35, 0.92, 1.0, 0.40)
			_sprite.modulate = Color(1.3, 1.3, 1.5)
			if _timer <= 0.0:
				_sprite.modulate = Color.WHITE
				stagger_value = 0.0
				state = State.STALK
				_timer = 0.65

	_sprite.flip_h = facing > 0
	global_position.x = clampf(global_position.x, ARENA_MIN_X, ARENA_MAX_X)
	move_and_slide()

func _choose_attack() -> void:
	_attack_idx = (_attack_idx + 1) % (4 if phase >= 2 else 3)
	match _attack_idx:
		0:
			state = State.PREP_SWEEP
			_timer = 0.62 if phase == 1 else 0.48
		1:
			state = State.PREP_SLAM
			_timer = 0.65
		2:
			state = State.PREP_BARRAGE
			_timer = 0.55
		3:
			state = State.PREP_LEAP
			_timer = 0.52

func _enter_stagger() -> void:
	state = State.STAGGER
	_timer = 2.0
	velocity.x = -float(facing) * 200.0
	FloatingText.spawn(get_parent(), global_position + Vector2(0, -170), "ATORDOADO!" if GameState.language == "pt" else "STAGGERED!", UiTheme.GOLD, 26)

func _spawn_root_spikes() -> void:
	if get_parent() == null:
		return
	var count: int = 3 + phase
	for i: int in range(count):
		var sx: float = clampf(global_position.x + float(facing) * (110.0 + float(i) * 115.0), ARENA_MIN_X, ARENA_MAX_X)
		_spawn_single_spike(sx)

func _spawn_single_spike(sx: float) -> void:
	var spike := Polygon2D.new()
	spike.polygon = PackedVector2Array([Vector2(-20, 0), Vector2(0, -130), Vector2(20, 0)])
	spike.color = Color(0.55, 0.38, 0.24, 0.92)
	spike.global_position = Vector2(sx, GROUND_Y)
	spike.scale.y = 0.1
	get_parent().add_child(spike)
	var area := Area2D.new()
	area.collision_layer = 16
	area.collision_mask = 2
	var col := CollisionShape2D.new()
	var rect := RectangleShape2D.new()
	rect.size = Vector2(28, 118)
	col.shape = rect
	col.position = Vector2(0, -59)
	area.add_child(col)
	spike.add_child(area)
	area.body_entered.connect(func(body: Node) -> void:
		if body == target and body.has_method("take_hit"):
			body.take_hit(18.0, sx, false))
	var tw: Tween = spike.create_tween()
	tw.tween_property(spike, "modulate", Color(1.4, 0.5, 0.4), 0.38)
	tw.tween_property(spike, "scale:y", 1.0, 0.08)
	tw.tween_interval(0.32)
	tw.tween_property(spike, "scale:y", 0.0, 0.28)
	tw.tween_callback(spike.queue_free)

func _fire_thorn_barrage() -> void:
	if target == null or get_parent() == null:
		return
	var origin: Vector2 = global_position + Vector2(0, -110)
	var count: int = 2 + phase
	for i: int in range(count):
		var spread: float = (float(i) - float(count - 1) * 0.5) * 0.18
		var dir: Vector2 = Vector2(float(facing), -0.15 + spread).normalized()
		var orb := EnemyProjectile.new()
		orb.add_to_group("projectiles")
		orb.setup(origin, dir * (310.0 + float(phase) * 35.0), 16.0, Color(0.95, 0.48, 0.28), 14.0)
		get_parent().add_child(orb)

func _set_pose(key: String) -> void:
	if _textures.has(key):
		_sprite.texture = _textures[key]

func take_hit(amount: float, _from_x: float, heavy: bool = false) -> void:
	if state == State.DEAD or state == State.DORMANT:
		return
	var mult: float = 1.35 if state == State.STAGGER else 1.0
	if health.take_damage(amount * mult):
		stagger_value += 20.0 if heavy else 8.0
		if stagger_value >= 100.0 and state != State.STAGGER:
			_enter_stagger()
		AudioManager.play("hit", 1.0, 0.08)
		_sprite.modulate = Color(2.0, 2.0, 2.0)
		await get_tree().create_timer(0.08).timeout
		if is_instance_valid(_sprite) and state != State.DEAD and state != State.STAGGER:
			_sprite.modulate = Color.WHITE

func _on_died() -> void:
	state = State.DEAD
	velocity = Vector2.ZERO
	_halo.visible = false
	_hurtbox.set_deferred("monitoring", false)
	_hurtbox.set_deferred("monitorable", false)
	set_deferred("collision_layer", 0)
	AudioManager.play("boss_roar", 3.0, 0.02)
	camera_shake.emit(14.0, 0.65)
	if not (BOSS_ID in GameState.defeated_bosses):
		GameState.defeated_bosses.append(BOSS_ID)
	defeated.emit(BOSS_ID)
	var tw: Tween = create_tween()
	tw.tween_property(_sprite, "modulate:a", 0.0, 1.3)
	tw.tween_callback(func() -> void: visible = false)
