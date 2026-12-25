class_name EnemyProjectile
extends Area2D
## Deflectable enemy/boss orb projectile. Can be slashed or parried
## straight back at enemies for massive damage + Echo gain.

var velocity: Vector2 = Vector2.ZERO
var damage: float = 14.0
var lifetime: float = 4.0
var from_player: bool = false
var tint: Color = Color(0.75, 0.45, 1.0)
var radius: float = 12.0
var _time: float = 0.0
var _visual: Polygon2D

func setup(pos: Vector2, vel: Vector2, dmg: float, p_tint: Color = Color(0.75, 0.45, 1.0), p_radius: float = 12.0) -> void:
	global_position = pos
	velocity = vel
	damage = dmg
	tint = p_tint
	radius = p_radius

func _ready() -> void:
	collision_layer = 32 # Layer 6: Projectile
	collision_mask = 2 | 1 # Player | World
	var col := CollisionShape2D.new()
	var circle := CircleShape2D.new()
	circle.radius = radius
	col.shape = circle
	add_child(col)
	_visual = Polygon2D.new()
	var pts := PackedVector2Array()
	for i: int in range(12):
		var a: float = TAU * float(i) / 12.0
		pts.append(Vector2(cos(a), sin(a)) * radius)
	_visual.polygon = pts
	_visual.color = tint
	add_child(_visual)
	var core := Polygon2D.new()
	var core_pts := PackedVector2Array()
	for i: int in range(8):
		var a: float = TAU * float(i) / 8.0
		core_pts.append(Vector2(cos(a), sin(a)) * (radius * 0.5))
	core.polygon = core_pts
	core.color = Color.WHITE
	add_child(core)
	body_entered.connect(_on_body_entered)

func _physics_process(delta: float) -> void:
	_time += delta
	lifetime -= delta
	if lifetime <= 0.0:
		queue_free()
		return
	global_position += velocity * delta
	var pulse: float = 1.0 + sin(_time * 16.0) * 0.14
	scale = Vector2(pulse, pulse)

func deflect(new_dir: Vector2) -> void:
	if from_player:
		return
	from_player = true
	velocity = new_dir.normalized() * maxf(velocity.length() * 1.45, 520.0)
	damage *= 2.2
	lifetime = 3.0
	collision_mask = 4 | 1 # Enemy | World
	tint = Color(0.35, 0.95, 1.0)
	if is_instance_valid(_visual):
		_visual.color = tint

func _on_body_entered(body: Node) -> void:
	if body == null:
		return
	if from_player:
		if body.is_in_group("enemies") or body.is_in_group("bosses"):
			if body.has_method("take_hit"):
				body.take_hit(damage, global_position.x, true)
			queue_free()
		elif body is StaticBody2D:
			queue_free()
	else:
		if body.is_in_group("player"):
			if body.has_method("take_hit"):
				body.take_hit(damage, global_position.x, true, self)
			queue_free()
		elif body is StaticBody2D:
			queue_free()
