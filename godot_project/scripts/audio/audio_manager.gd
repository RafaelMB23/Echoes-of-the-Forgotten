extends Node
## Professional audio bus manager (Autoload: AudioManager).
## Creates Music, SFX, and Ambient buses, pools SFX players with subtle
## pitch variation, plays a seamless ambient woods drone, and handles haptics.

var _players: Array[AudioStreamPlayer] = []
var _index: int = 0
var _ambient_player: AudioStreamPlayer
var _stream_cache: Dictionary = {}

func _ready() -> void:
	for bus_name: String in ["Music", "SFX", "Ambient"]:
		if AudioServer.get_bus_index(bus_name) == -1:
			AudioServer.add_bus()
			AudioServer.set_bus_name(AudioServer.bus_count - 1, bus_name)
	for i: int in range(12):
		var player := AudioStreamPlayer.new()
		player.bus = "SFX"
		add_child(player)
		_players.append(player)
	_ambient_player = AudioStreamPlayer.new()
	_ambient_player.bus = "Ambient"
	add_child(_ambient_player)
	apply_settings()

func _exit_tree() -> void:
	_stream_cache.clear()
	if _ambient_player != null:
		_ambient_player.stop()
		_ambient_player.stream = null

func apply_settings() -> void:
	var music: float = float(SaveManager.settings.get("music", 0.8))
	var sfx: float = float(SaveManager.settings.get("sfx", 0.85))
	var ambient: float = float(SaveManager.settings.get("ambient", 0.65))
	_set_bus("Music", music)
	_set_bus("SFX", sfx)
	_set_bus("Ambient", ambient)

func _set_bus(bus_name: String, linear: float) -> void:
	var idx: int = AudioServer.get_bus_index(bus_name)
	if idx < 0:
		return
	AudioServer.set_bus_volume_db(idx, linear_to_db(maxf(linear, 0.001)))
	AudioServer.set_bus_mute(idx, linear <= 0.01)

func play(sound_name: String, volume_db: float = 0.0, pitch_jitter: float = 0.06) -> void:
	var stream: AudioStream = _get_stream(sound_name)
	if stream == null:
		return
	var player: AudioStreamPlayer = _players[_index]
	_index = (_index + 1) % _players.size()
	player.stream = stream
	player.volume_db = volume_db
	player.pitch_scale = randf_range(1.0 - pitch_jitter, 1.0 + pitch_jitter) if pitch_jitter > 0.0 else 1.0
	player.play()

func start_ambient(sound_name: String = "ambient_woods") -> void:
	if _ambient_player == null:
		return
	var stream: AudioStream = _get_stream(sound_name)
	if stream == null:
		return
	if stream is AudioStreamWAV:
		var wav: AudioStreamWAV = stream as AudioStreamWAV
		wav.loop_mode = AudioStreamWAV.LOOP_FORWARD
		wav.loop_begin = 0
		wav.loop_end = int(wav.get_length() * wav.mix_rate)
	if _ambient_player.stream != stream or not _ambient_player.playing:
		_ambient_player.stream = stream
		_ambient_player.volume_db = -8.0
		_ambient_player.play()

func stop_ambient() -> void:
	if _ambient_player != null:
		_ambient_player.stop()

func vibrate(duration_ms: int = 50) -> void:
	if bool(SaveManager.settings.get("vibration", true)):
		Input.vibrate_handheld(duration_ms)

func _get_stream(sound_name: String) -> AudioStream:
	if _stream_cache.has(sound_name):
		return _stream_cache[sound_name]
	var path: String = "res://assets/audio/" + sound_name + ".wav"
	if not ResourceLoader.exists(path):
		return null
	var stream: AudioStream = load(path) as AudioStream
	if stream != null:
		_stream_cache[sound_name] = stream
	return stream
