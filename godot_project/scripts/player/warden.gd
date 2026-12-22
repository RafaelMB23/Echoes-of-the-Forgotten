class_name Warden
extends CharacterBody2D
## The Warden: movimentacao precisa (coyote, jump buffer, pulo duplo,
## dash com i-frames) + combate corpo a corpo com hitbox.

signal health_changed(current: float, maximum: float)
signal energy_changed(current: float, maximum: float)
signal died

const SPEED: float = 340.0
const ACCELERATION: float = 2600.0
const DECELERATION: float = 3000.0
const AIR_CONTROL: float = 0.75
const JUMP_VELOCITY: float = -720.0
const GRAVITY: float = 1500.0
const COYOTE_TIME: float = 0.12
const JUMP_BUFFER_TIME: float = 0.14
const DASH_SPEED: float = 900.0
const DASH_TIME: float = 0.18
const DASH_COOLDOWN: float = 0.55
const ATTACK_TIME: float = 0.32
const ATTACK_DAMAGE: float = 34.0
const MAX_ENERGY: float = 100.0

var health: HealthComponent
var energy: float = 60.0
var facing: int = 1
var touch_axis: float = 0.0
var spawn_point: Vector2 = Vector2.ZERO

var _sprite: Sprite2D
var _hitbox: Area2D
var _coyote: float = 0.0
var _jump_buffer: float = 0.0
var _jumps_left: int = 2
var _dash_timer: float = 0.0
var _dash_cooldown: float = 0.0
var _attack_timer: float = 0.0
var _hurt_timer: float = 0.0
var _anim_time: float = 0.0
var _textures: Dictionary = {}
var _test_axis: float = 0.0
var test_mode: bool = false

func _ready() -> void:
	spawn_point = global_position
	health = HealthComponent.new()
	health.max_health = 100.0
	add_child(health)
	health.died.connect(_on_died)
	health.health_changed.connect(func(c: float, m: float) -> void: health_changed.emit(c, m))
	for pose: String in ["idle", "walk", "run", "jump", "fall", "dash", "attack", "hurt"]:
		_textures[pose] = load("res://assets/characters/warden/" + pose + ".png")
	_sprite = Sprite2D.new()
	_sprite.texture = _textures["idle"]
	_sprite.scale = Vector2(0.5, 0.5)
	_sprite.position = Vector2(0, -74)
	add_child(_sprite)
	var body_shape := CollisionShape2D.new()
	var capsule := CapsuleShape2D.new()
	capsule.radius = 16.0
	capsule.height = 92.0
	body_shape.shape = capsule
	body_shape.position = Vector2(0, -46)
	add_child(body_shape)
	_hitbox = Area2D.new()
	_hitbox.collision_layer = 8
	_hitbox.collision_mask = 4
	_hitbox.monitoring = false
	var hit_shape := CollisionShape2D.new()
	var rect := RectangleShape2D.new()
	rect.size = Vector2(105, 80)
	hit_shape.shape = rect
	hit_shape.position = Vector2(62, -55)
	_hitbox.add_child(hit_shape)
	add_child(_hitbox)
	_hitbox.area_entered.connect(_on_hitbox_area)
	health_changed.emit(health.current_health, health.max_health)
	energy_changed.emit(energy, MAX_ENERGY)

func _physics_process(delta: float) -> void:
	_anim_time += delta
	_coyote = maxf(0.0, _coyote - delta)
	_jump_buffer = maxf(0.0, _jump_buffer - delta)
	_dash_cooldown = maxf(0.0, _dash_cooldown - delta)
	_hurt_timer = maxf(0.0, _hurt_timer - delta)
	if is_on_floor():
		_coyote = COYOTE_TIME
		_jumps_left = 2
	var axis: float = _read_axis()
	if axis != 0.0:
		facing = 1 if axis > 0.0 else -1
	# Dash
	if _dash_timer > 0.0:
		_dash_timer -= delta
		velocity.x = float(facing) * DASH_SPEED
		velocity.y = 0.0
		health.invulnerable = true
		if _dash_timer <= 0.0:
			health.invulnerable = false
	else:
		var accel: float = ACCELERATION if is_on_floor() else ACCELERATION * AIR_CONTROL
		if axis != 0.0:
			velocity.x = move_toward(velocity.x, axis * SPEED, accel * delta)
		else:
			velocity.x = move_toward(velocity.x, 0.0, DECELERATION * delta)
		if not is_on_floor():
			velocity.y += GRAVITY * delta
			if velocity.y > 1100.0:
				velocity.y = 1100.0
		elif velocity.y > 0.0:
			velocity.y = 0.0
		if _jump_buffer > 0.0 and (_coyote > 0.0 or _jumps_left > 0):
			_do_jump()
	# Ataque
	if _attack_timer > 0.0:
		_attack_timer -= delta
		if _attack_timer <= 0.0:
			_hitbox.monitoring = false
	move_and_slide()
	_update_pose(axis)
	# Energia regenera devagar
	if energy < MAX_ENERGY:
		energy = minf(MAX_ENERGY, energy + 4.0 * delta)
		energy_changed.emit(energy, MAX_ENERGY)

func _read_axis() -> float:
	if test_mode:
		return _test_axis
	var axis: float = touch_axis
	if Input.is_physical_key_pressed(KEY_A) or Input.is_physical_key_pressed(KEY_LEFT):
		axis -= 1.0
	if Input.is_physical_key_pressed(KEY_D) or Input.is_physical_key_pressed(KEY_RIGHT):
		axis += 1.0
	return clampf(axis, -1.0, 1.0)

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		var key: InputEventKey = event
		if key.physical_keycode in [KEY_SPACE, KEY_W, KEY_UP]:
			press_jump()
		elif key.physical_keycode in [KEY_J, KEY_X]:
			press_attack()
		elif key.physical_keycode in [KEY_K, KEY_SHIFT, KEY_L]:
			press_dash()
		elif key.physical_keycode == KEY_E:
			press_ability()

func press_jump() -> void:
	_jump_buffer = JUMP_BUFFER_TIME

func _do_jump() -> void:
	_jump_buffer = 0.0
	if _coyote > 0.0:
		_coyote = 0.0
		_jumps_left = 1
	else:
		_jumps_left -= 1
	velocity.y = JUMP_VELOCITY
	AudioManager.play("jump")

func press_dash() -> void:
	if _dash_cooldown > 0.0 or _dash_timer > 0.0:
		return
	_dash_timer = DASH_TIME
	_dash_cooldown = DASH_COOLDOWN
	AudioManager.play("dash")
	_spawn_ghost()

func press_attack() -> void:
	if _attack_timer > 0.0:
		return
	_attack_timer = ATTACK_TIME
	_hitbox.scale.x = float(facing)
	_hitbox.monitoring = true
	AudioManager.play("slash")

func press_ability() -> void:
	# Habilidade especial da vertical slice: cura consumindo Echo Energy.
	if energy >= 35.0 and health.current_health < health.max_health:
		energy -= 35.0
		health.heal(30.0)
		energy_changed.emit(energy, MAX_ENERGY)
		AudioManager.play("pickup")

func take_hit(amount: float, from_x: float) -> void:
	if health.take_damage(amount):
		_hurt_timer = 0.35
		velocity.x = signf(global_position.x - from_x) * 320.0
		velocity.y = -260.0
		AudioManager.play("hit")
		if bool(SaveManager.settings.get("vibration", true)):
			Input.vibrate_handheld(60)

func _on_hitbox_area(area: Area2D) -> void:
	var enemy: Node = area.get_parent()
	if enemy != null and enemy.has_method("take_hit"):
		enemy.take_hit(ATTACK_DAMAGE, global_position.x)
		energy = minf(MAX_ENERGY, energy + 12.0)
		energy_changed.emit(energy, MAX_ENERGY)
		Engine.time_scale = 0.35
		await get_tree().create_timer(0.045, true, false, true).timeout
		Engine.time_scale = 1.0

func _on_died() -> void:
	died.emit()
	health.reset_health()
	energy = 60.0
	global_position = spawn_point
	velocity = Vector2.ZERO

func _spawn_ghost() -> void:
	var ghost := Sprite2D.new()
	ghost.texture = _sprite.texture
	ghost.scale = _sprite.scale
	ghost.flip_h = _sprite.flip_h
	ghost.modulate = Color(0.4, 0.85, 1.0, 0.45)
	ghost.global_position = _sprite.global_position
	get_parent().add_child(ghost)
	var tween: Tween = ghost.create_tween()
	tween.tween_property(ghost, "modulate:a", 0.0, 0.35)
	tween.tween_callback(ghost.queue_free)

func _update_pose(axis: float) -> void:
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
	_sprite.texture = _textures[pose]
	_sprite.flip_h = facing < 0
	# Respiracao/bob sutil sem trocar a arte
	var bob: float = sin(_anim_time * (9.0 if pose in ["walk", "run"] else 2.4)) * (3.0 if pose in ["walk", "run"] else 1.6)
	_sprite.position.y = -74.0 + bob
