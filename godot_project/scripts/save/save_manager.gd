extends Node
## Persistencia tolerante a arquivo corrompido (JSON em user://).

const SAVE_PATH: String = "user://echoes_save.json"
const SETTINGS_PATH: String = "user://echoes_settings.json"

var progress: Dictionary = {}
var settings: Dictionary = {
	"music": 0.8, "sfx": 0.8, "voices": 0.8, "ambient": 0.7,
	"night_mode": true, "vibration": true, "touch_opacity": 0.85,
}

func _ready() -> void:
	load_settings()
	load_progress()

func _read_json(path: String) -> Dictionary:
	if not FileAccess.file_exists(path):
		return {}
	var file: FileAccess = FileAccess.open(path, FileAccess.READ)
	if file == null:
		return {}
	var parsed: Variant = JSON.parse_string(file.get_as_text())
	if typeof(parsed) != TYPE_DICTIONARY:
		push_warning("Arquivo invalido ignorado: " + path)
		return {}
	return parsed

func _write_json(path: String, data: Dictionary) -> bool:
	var file: FileAccess = FileAccess.open(path, FileAccess.WRITE)
	if file == null:
		return false
	file.store_string(JSON.stringify(data, "\t"))
	return true

func load_settings() -> void:
	var data: Dictionary = _read_json(SETTINGS_PATH)
	for key: String in data.keys():
		settings[key] = data[key]

func save_settings() -> void:
	_write_json(SETTINGS_PATH, settings)

func load_progress() -> void:
	progress = _read_json(SAVE_PATH)

func has_save() -> bool:
	return not progress.is_empty()

func save_progress(data: Dictionary) -> void:
	progress = data.duplicate(true)
	_write_json(SAVE_PATH, progress)

func clear_progress() -> void:
	progress = {}
	if FileAccess.file_exists(SAVE_PATH):
		DirAccess.remove_absolute(SAVE_PATH)
