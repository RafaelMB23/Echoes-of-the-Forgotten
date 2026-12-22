class_name RootWraith
extends CharacterBody2D
## Inimigo da Floresta Esquecida: patrulha, persegue, prepara e ataca.

signal died(enemy: RootWraith)

enum State { PATROL, CHASE, PREPARE, ATTACK, RECOVERY, HURT, DEAD }

const GRAVITY: float = 1500.0
var health: HealthComponent
var state: State = State.PATROL
var home_x: float = 0.0
var direction: int = -1
var target: Node2D = null

var _sprite: Sprite2D
var _hurtbox: Area2D
var _timer: float = 0.0
var _textures: Dictionary = {}
var _hit_done: bool = false

func _ready() -> void:
	home_x = global_position.x
	health = HealthComponent.new()
	health.max_health = 70.0
	add_child(health)
	health.died.connect(_on_died)
	for pose: String in ["idle", "walk", "attack", "death"]:
		_textures[pose] = load("res://assets/enemies/root_wraith/" + pose + ".png")
	_sprite = Sprite2D.new()
	_sprite.texture = _textures["idle"]
	_sprite.scale = Vector2(0.46, 0.46)
	_sprite.position = Vector2(0, -74)
	add_child(_sprite)
	var shape := CollisionShape2D.new()
	var capsule := CapsuleShape2D.new()
	capsule.radius = 22.0
	capsule.height = 130.0
	shape.shape = capsule
	shape.position = Vector2(0, -65)
	add_child(shape)
	_hurtbox = Area2D.new()
	_hurtbox.collision_layer = 4
	_hurtbox.collision_mask = 0
	var hurt_shape := CollisionShape2D.new()
	var rect := RectangleShape2D.new()
	rect.size = Vector2(80, 140)
	hurt_shape.shape = rect
	hurt_shape.position = Vector2(0, -70)
	_hurtbox.add_child(hurt_shape)
	add_child(_hurtbox)

func _physics_process(delta: float) -> void:
	if state == State.DEAD:
		return
	_timer -= delta
	if not is_on_floor():
		velocity.y += GRAVITY * delta
	var dist: float = 99999.0
	if target != null:
		dist = target.global_position.x - global_position.x
	match state:
		State.PATROL:
			velocity.x = float(direction) * 70.0
			if absf(global_position.x - home_x) > 260.0:
				direction = -direction
			_sprite.texture = _textures["walk"]
			if absf(dist) < 430.0:
				state = State.CHASE
		State.CHASE:
			direction = 1 if dist > 0.0 else -1
			velocity.x = float(direction) * 165.0
			_sprite.texture = _textures["walk"]
			if absf(dist) < 150.0:
				state = State.PREPARE
				_timer = 0.55
				velocity.x = 0.0
			elif absf(dist) > 700.0:
				state = State.PATROL
		State.PREPARE:
			velocity.x = 0.0
			_sprite.texture = _textures["idle"]
			_sprite.modulate = Color(1.4, 0.8, 0.8)
			if _timer <= 0.0:
				state = State.ATTACK
				_timer = 0.38
				_hit_done = false
				_sprite.modulate = Color.WHITE
		State.ATTACK:
			velocity.x = float(direction) * 430.0
			_sprite.texture = _textures["attack"]
			if not _hit_done and target != null and absf(dist) < 105.0 and absf(target.global_position.y - global_position.y) < 110.0:
				_hit_done = true
				if target.has_method("take_hit"):
					target.take_hit(16.0, global_position.x)
			if _timer <= 0.0:
				state = State.RECOVERY
				_timer = 0.8
		State.RECOVERY:
			velocity.x = move_toward(velocity.x, 0.0, 900.0 * delta)
			_sprite.texture = _textures["idle"]
			if _timer <= 0.0:
				state = State.CHASE
		State.HURT:
			velocity.x = move_toward(velocity.x, 0.0, 1200.0 * delta)
			if _timer <= 0.0:
				state = State.CHASE
	_sprite.flip_h = direction > 0
	move_and_slide()

func take_hit(amount: float, from_x: float) -> void:
	if state == State.DEAD:
		return
	if health.take_damage(amount):
		state = State.HURT
		_timer = 0.32
		velocity.x = signf(global_position.x - from_x) * 260.0
		_sprite.modulate = Color(2.0, 2.0, 2.0)
		await get_tree().create_timer(0.09).timeout
		if is_instance_valid(_sprite):
			_sprite.modulate = Color.WHITE

func _on_died() -> void:
	state = State.DEAD
	velocity = Vector2.ZERO
	_sprite.texture = _textures["death"]
	_hurtbox.set_deferred("monitoring", false)
	_hurtbox.set_deferred("monitorable", false)
	set_deferred("collision_layer", 0)
	died.emit(self)
	var tween: Tween = create_tween()
	tween.tween_interval(1.2)
	tween.tween_property(_sprite, "modulate:a", 0.0, 0.8)
	tween.tween_callback(queue_free)
