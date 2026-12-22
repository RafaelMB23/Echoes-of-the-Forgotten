class_name HealthComponent
extends Node
## Vida reutilizavel para jogador, inimigos e (futuro) chefes.

signal health_changed(current: float, maximum: float)
signal damaged(amount: float)
signal died

@export var max_health: float = 100.0
var current_health: float = 100.0
var invulnerable: bool = false

func _ready() -> void:
	current_health = max_health

func take_damage(amount: float) -> bool:
	if invulnerable or current_health <= 0.0:
		return false
	current_health = maxf(0.0, current_health - amount)
	damaged.emit(amount)
	health_changed.emit(current_health, max_health)
	if current_health <= 0.0:
		died.emit()
	return true

func heal(amount: float) -> void:
	current_health = minf(max_health, current_health + amount)
	health_changed.emit(current_health, max_health)

func reset_health() -> void:
	current_health = max_health
	health_changed.emit(current_health, max_health)
