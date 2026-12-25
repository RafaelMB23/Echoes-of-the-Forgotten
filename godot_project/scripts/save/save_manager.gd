extends Node
## Corruption-tolerant JSON persistence (Autoload: SaveManager).
## Syncs seamlessly with GameState and preserves user settings.

const SAVE_PATH: String = "user://echoes_save.json"
const SETTINGS_PATH: String = "user://echoes_settings.json"

var progress: Dictionary = {}
var settings: Dictionary = {
	"music": 0.8,
	"sfx": 0.85,
	"voices": 0.8,
	"ambient": 0.65,
	"night_mode": true,
	"vibration": true,
	"touch_opacity": 0.85,
	"language": "pt",
	"screen_shake": true,
}

func _ready() -> void:
	load_settings()
	load_progress()
	GameState.language = str(settings.get("language", "pt"))

func _read_json(path: String) -> Dictionary:
	if not FileAccess.file_exists(path):
		return {}
	var file: FileAccess = FileAccess.open(path, FileAccess.READ)
	if file == null:
		return {}
	var parsed: Variant = JSON.parse_string(file.get_as_text())
	if typeof(parsed) != TYPE_DICTIONARY:
		push_warning("Invalid JSON ignored: " + path)
		return {}
	return parsed

func _write_json(path: String, data: Dictionary) -> bool:
	var file: FileAccess = FileAccess.open(path, FileAccess.WRITE)
	if file == null:
		return false
	file.store_string(JSON.stringify(data, "\t"))
	file.flush()
	return true

func load_settings() -> void:
	var data: Dictionary = _read_json(SETTINGS_PATH)
	for key: String in data.keys():
		settings[key] = data[key]
	GameState.language = str(settings.get("language", "pt"))

func save_settings() -> void:
	settings["language"] = GameState.language
	_write_json(SETTINGS_PATH, settings)

func load_progress() -> void:
	progress = _read_json(SAVE_PATH)
	if not progress.is_empty():
		GameState.load_from_dict(progress)

func has_save() -> bool:
	return not progress.is_empty()

func save_game_state() -> void:
	progress = GameState.to_save_dict()
	_write_json(SAVE_PATH, progress)

func save_progress(data: Dictionary) -> void:
	progress = data.duplicate(true)
	_write_json(SAVE_PATH, progress)

func clear_progress() -> void:
	progress = {}
	GameState.reset_new_game()
	if FileAccess.file_exists(SAVE_PATH):
		DirAccess.remove_absolute(SAVE_PATH)
