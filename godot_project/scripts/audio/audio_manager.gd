extends Node
## Buses Music/SFX criados em runtime + players de efeitos sintetizados.

var _players: Array[AudioStreamPlayer] = []
var _index: int = 0

func _ready() -> void:
	for bus_name: String in ["Music", "SFX"]:
		if AudioServer.get_bus_index(bus_name) == -1:
			AudioServer.add_bus()
			AudioServer.set_bus_name(AudioServer.bus_count - 1, bus_name)
	for i: int in range(8):
		var player := AudioStreamPlayer.new()
		player.bus = "SFX"
		add_child(player)
		_players.append(player)
	apply_settings()

func apply_settings() -> void:
	var music: float = float(SaveManager.settings.get("music", 0.8))
	var sfx: float = float(SaveManager.settings.get("sfx", 0.8))
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("Music"), linear_to_db(maxf(music, 0.001)))
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("SFX"), linear_to_db(maxf(sfx, 0.001)))
	AudioServer.set_bus_mute(AudioServer.get_bus_index("Music"), music <= 0.01)
	AudioServer.set_bus_mute(AudioServer.get_bus_index("SFX"), sfx <= 0.01)

func play(sound_name: String) -> void:
	var path: String = "res://assets/audio/" + sound_name + ".wav"
	if not ResourceLoader.exists(path):
		return
	var stream: AudioStream = load(path) as AudioStream
	if stream == null:
		return
	var player: AudioStreamPlayer = _players[_index]
	_index = (_index + 1) % _players.size()
	player.stream = stream
	player.play()
