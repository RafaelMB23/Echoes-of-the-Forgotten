class_name HollowBellkeeper
extends CharacterBody2D
## Boss II: The Hollow Bellkeeper ("O Sineiro Oco").
## 2-phase hovering bronze-robed sentinel wielding a colossal censer-bell.
## Features parryable sweeps, jumpable low sonar waves, deflectable orbs, and dive slams.
## Rewards: relic_belfry_heart.

signal awakened(boss_name: String, max_hp: float)
signal hp_changed(current: float, maximum: float, phase: int)
signal defeated(boss_id: String)
signal camera_shake(intensity: float, duration: float)

enum State { DORMANT, AWAKENING, HOVER, PREP_SWEEP, SWEEP, PREP_SONAR, SONAR, PREP_DIVE, DIVE, STAGGER, DEAD }

const BOSS_ID: String = "hollow_bellkeeper"
const MAX_HP: float = 380.0
const ARENA_MIN_X: float = 6120.0
const ARENA_MAX_X: float = 7120.0
const GROUND_Y: float = 655.0
const HOVER_HEIGHT: float = 155.0

var health: HealthComponent
var state: State = State.DORMANT
var phase: int = 1
var target: Node2D = null
var facing: int = -1
var stagger_value: float = 0.0

var _visual: Node2D
var _body_poly: Polygon2D
var _bell_poly: Polygon2D
var _halo: Polygon2D
var _hurtbox: Area2D
var _timer: float = 0.0
var _anim_time: float = 0.0
var _attack_idx: int = 0
var _hit_done: bool = false
var _shot_done: bool = false

func _ready() -> void:
	add_to_group("bosses")
	collision_layer = 4
	collision_mask = 0
	health = HealthComponent.new()
	health.max_health = MAX_HP
	add_child(health)
	health.health_changed.connect(func(c: float, m: float) -> void: hp_changed.emit(c, m, phase))
	health.died.connect(_on_died)

	_visual = Node2D.new()
	add_child(_visual)
	# Ornate spectral bronze robe & hooded bellkeeper silhouette
	_body_poly = Polygon2D.new()
	_body_poly.polygon = PackedVector2Array([
		Vector2(0, -142), Vector2(28, -110), Vector2(46, -24),
		Vector2(28, 12), Vector2(0, -4), Vector2(-28, 12),
		Vector2(-46, -24), Vector2(-28, -110)
	])
	_body_poly.color = Color(0.24, 0.20, 0.38, 0.96)
	_visual.add_child(_body_poly)
	# Colossal bronze censer-bell
	_bell_poly = Polygon2D.new()
	_bell_poly.polygon = PackedVector2Array([
		Vector2(-24, -46), Vector2(24, -46), Vector2(36, 4), Vector2(-36, 4)
	])
	_bell_poly.color = Color(0.82, 0.68, 0.38)
	_bell_poly.position = Vector2(-58, -58)
	_visual.add_child(_bell_poly)
	# Glowing silver-violet eyes
	for ex: float in [-10.0, 10.0]:
		var eye := Polygon2D.new()
		eye.polygon = PackedVector2Array([Vector2(-4, 0), Vector2(0, -5), Vector2(4, 0), Vector2(0, 5)])
		eye.color = Color(0.88, 0.72, 1.0)
		eye.position = Vector2(ex, -104)
		_visual.add_child(eye)

	_halo = Polygon2D.new()
	var pts := PackedVector2Array()
	for i: int in range(18):
		var a: float = TAU * float(i) / 18.0
		pts.append(Vector2(cos(a), sin(a)) * 96.0)
	_halo.polygon = pts
	_halo.color = Color(1.0, 0.84, 0.30, 0.35)
	_halo.position = Vector2(0, -68)
	_halo.visible = false
	add_child(_halo)

	_hurtbox = Area2D.new()
	_hurtbox.collision_layer = 4
	_hurtbox.collision_mask = 0
	var hshape := CollisionShape2D.new()
	var hrect := RectangleShape2D.new()
	hrect.size = Vector2(116, 152)
	hshape.shape = hrect
	hshape.position = Vector2(0, -72)
	_hurtbox.add_child(hshape)
	add_child(_hurtbox)

	if BOSS_ID in GameState.defeated_bosses:
		state = State.DEAD
		visible = false
		_hurtbox.monitoring = false
		_hurtbox.monitorable = false

func is_active() -> bool:
	return state != State.DORMANT and state != State.DEAD

func awaken() -> void:
	if state != State.DORMANT:
		return
	state = State.AWAKENING
	_timer = 1.25
	AudioManager.play("bell_toll", 3.0, 0.02)
	camera_shake.emit(10.0, 0.45)
	var bname: String = "O Sineiro Oco" if GameState.language == "pt" else "The Hollow Bellkeeper"
	awakened.emit(bname, MAX_HP)
	hp_changed.emit(health.current_health, MAX_HP, phase)

func _physics_process(delta: float) -> void:
	if state == State.DEAD or state == State.DORMANT:
		return
	_anim_time += delta
	_timer -= delta
	if phase == 1 and health.current_health < MAX_HP * 0.52:
		phase = 2
		AudioManager.play("bell_toll", 4.0, 0.06)
		camera_shake.emit(11.0, 0.40)
		hp_changed.emit(health.current_health, MAX_HP, phase)

	var dist_x: float = 0.0
	if target != null:
		dist_x = target.global_position.x - global_position.x
	var target_hover_y: float = GROUND_Y - HOVER_HEIGHT + sin(_anim_time * 3.0) * 18.0
	_halo.visible = state in [State.PREP_SWEEP, State.STAGGER]
	_bell_poly.position.x = -58.0 if facing < 0 else 58.0
	_bell_poly.rotation = sin(_anim_time * 6.0) * 0.14

	match state:
		State.AWAKENING:
			global_position.y = lerpf(global_position.y, target_hover_y, delta * 4.0)
			if _timer <= 0.0:
				state = State.HOVER
				_timer = 0.8
		State.HOVER:
			facing = 1 if dist_x > 0.0 else -1
			global_position.y = lerpf(global_position.y, target_hover_y, delta * 4.0)
			velocity.x = float(facing) * (120.0 if phase == 1 else 165.0)
			if _timer <= 0.0:
				_choose_attack()
		State.PREP_SWEEP:
			velocity.x = 0.0
			_halo.color = Color(1.0, 0.85, 0.30, 0.45)
			global_position.y = lerpf(global_position.y, GROUND_Y - 96.0, delta * 6.0)
			if _timer <= 0.0:
				state = State.SWEEP
				_timer = 0.38
				_hit_done = false
		State.SWEEP:
			velocity.x = float(facing) * (500.0 if phase == 1 else 600.0)
			if not _hit_done and target != null and absf(dist_x) < 116.0 and absf(target.global_position.y - global_position.y) < 130.0:
				_hit_done = true
				if target.has_method("take_hit"):
					if not target.take_hit(20.0, global_position.x, true):
						_enter_stagger()
						return
			if _timer <= 0.0:
				state = State.HOVER
				_timer = 0.82
		State.PREP_SONAR:
			velocity.x = 0.0
			global_position.y = lerpf(global_position.y, target_hover_y - 30.0, delta * 5.0)
			if _timer <= 0.0:
				state = State.SONAR
				_timer = 0.50
				_shot_done = false
		State.SONAR:
			if not _shot_done:
				_shot_done = true
				AudioManager.play("bell_toll", 2.0, 0.05)
				_spawn_sonar_waves()
				_fire_bell_orbs()
			if _timer <= 0.0:
				state = State.HOVER
				_timer = 1.0 if phase == 1 else 0.72
		State.PREP_DIVE:
			velocity.x = 0.0
			global_position.y = lerpf(global_position.y, GROUND_Y - 290.0, delta * 5.0)
			if _timer <= 0.0:
				state = State.DIVE
				_timer = 0.55
		State.DIVE:
			global_position.y = move_toward(global_position.y, GROUND_Y - 40.0, delta * 900.0)
			if global_position.y >= GROUND_Y - 46.0:
				AudioManager.play("boss_slam", 3.0, 0.06)
				camera_shake.emit(10.0, 0.28)
				_spawn_sonar_waves()
				state = State.HOVER
				_timer = 0.9
		State.STAGGER:
			velocity.x = 0.0
			global_position.y = lerpf(global_position.y, GROUND_Y - 82.0, delta * 6.0)
			_halo.color = Color(0.84, 0.68, 1.0, 0.45)
			if _timer <= 0.0:
				stagger_value = 0.0
				state = State.HOVER
				_timer = 0.65

	global_position.x = clampf(global_position.x + velocity.x * delta, ARENA_MIN_X, ARENA_MAX_X)

func _choose_attack() -> void:
	_attack_idx = (_attack_idx + 1) % 3
	match _attack_idx:
		0:
			state = State.PREP_SONAR
			_timer = 0.62
		1:
			state = State.PREP_SWEEP
			_timer = 0.56 if phase == 1 else 0.44
		2:
			state = State.PREP_DIVE
			_timer = 0.58

func _enter_stagger() -> void:
	state = State.STAGGER
	_timer = 2.0
	FloatingText.spawn(get_parent(), global_position + Vector2(0, -165), "ATORDOADO!" if GameState.language == "pt" else "STAGGERED!", UiTheme.VIOLET, 26)

func _spawn_sonar_waves() -> void:
	if get_parent() == null:
		return
	for dir: float in [-1.0, 1.0]:
		var wave := Area2D.new()
		wave.collision_layer = 16
		wave.collision_mask = 2
		wave.global_position = Vector2(global_position.x, GROUND_Y - 26.0)
		var poly := Polygon2D.new()
		poly.polygon = PackedVector2Array([Vector2(-18, 26), Vector2(0, -28), Vector2(18, 26)])
		poly.color = Color(0.84, 0.70, 1.0, 0.88)
		wave.add_child(poly)
		var col := CollisionShape2D.new()
		var rect := RectangleShape2D.new()
		rect.size = Vector2(30, 48)
		col.shape = rect
		wave.add_child(col)
		get_parent().add_child(wave)
		wave.body_entered.connect(func(body: Node) -> void:
			if body == target and body.has_method("take_hit"):
				body.take_hit(18.0, wave.global_position.x, false))
		var tw: Tween = wave.create_tween()
		tw.tween_property(wave, "global_position:x", wave.global_position.x + dir * 720.0, 1.75 if phase == 1 else 1.38)
		tw.parallel().tween_property(wave, "modulate:a", 0.0, 1.75 if phase == 1 else 1.38)
		tw.tween_callback(wave.queue_free)

func _fire_bell_orbs() -> void:
	if target == null or get_parent() == null:
		return
	var origin: Vector2 = global_position + Vector2(0, -68)
	var aim: Vector2 = (target.global_position + Vector2(0, -48) - origin).normalized()
	var angles: Array[float] = [-12.0, 12.0] if phase == 1 else [-20.0, 0.0, 20.0]
	for deg: float in angles:
		var orb := EnemyProjectile.new()
		orb.add_to_group("projectiles")
		orb.setup(origin, aim.rotated(deg_to_rad(deg)) * 330.0, 16.0, Color(0.84, 0.68, 1.0), 13.0)
		get_parent().add_child(orb)

func take_hit(amount: float, _from_x: float, heavy: bool = false) -> void:
	if state == State.DEAD or state == State.DORMANT:
		return
	var mult: float = 1.35 if state == State.STAGGER else 1.0
	if health.take_damage(amount * mult):
		stagger_value += 22.0 if heavy else 9.0
		if stagger_value >= 100.0 and state != State.STAGGER:
			_enter_stagger()
		AudioManager.play("hit", 1.0, 0.08)
		_body_poly.modulate = Color(2.0, 2.0, 2.0)
		await get_tree().create_timer(0.08).timeout
		if is_instance_valid(_body_poly) and state != State.DEAD:
			_body_poly.modulate = Color.WHITE

func _on_died() -> void:
	state = State.DEAD
	_halo.visible = false
	_hurtbox.set_deferred("monitoring", false)
	_hurtbox.set_deferred("monitorable", false)
	AudioManager.play("bell_toll", 4.0, 0.01)
	camera_shake.emit(14.0, 0.65)
	if not (BOSS_ID in GameState.defeated_bosses):
		GameState.defeated_bosses.append(BOSS_ID)
	defeated.emit(BOSS_ID)
	var tw: Tween = create_tween()
	tw.tween_property(_visual, "modulate:a", 0.0, 1.3)
	tw.tween_callback(func() -> void: visible = false)
