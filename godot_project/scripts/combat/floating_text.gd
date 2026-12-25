class_name FloatingText
extends Node2D
## Crisp world-space floating damage/parry/heal/echo indicator.

var _label: Label
var _vel: Vector2 = Vector2(0, -68)
var _life: float = 0.72
var _max_life: float = 0.72

static func spawn(parent: Node, pos: Vector2, text: String, color: Color = Color.WHITE, font_size: int = 20) -> void:
	if parent == null:
		return
	var node := FloatingText.new()
	node.global_position = pos + Vector2(randf_range(-14.0, 14.0), -20.0)
	node._label = UiTheme.make_label(text, font_size, color, true)
	node._label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	node._label.position = Vector2(-70, -16)
	node._label.size = Vector2(140, 32)
	node.add_child(node._label)
	parent.add_child(node)

func _process(delta: float) -> void:
	_life -= delta
	if _life <= 0.0:
		queue_free()
		return
	global_position += _vel * delta
	_vel.y = move_toward(_vel.y, -10.0, 90.0 * delta)
	modulate.a = clampf(_life / _max_life, 0.0, 1.0)
