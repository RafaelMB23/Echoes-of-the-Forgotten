# Echoes of the Forgotten

Metroidvania 2.5D de fantasia sombria inspirado em Hollow Knight,
**100% em Godot 4.3** (GDScript). Desde 25/12/2026 esta é a única
versão do jogo neste repositório (a antiga versão Kotlin foi removida).

O projeto fica em [`godot_project/`](godot_project/README.md).

## Como rodar

1. Restaure os assets binários: `python3 godot_project/tools/decode_assets.py`
2. Abra `godot_project/project.godot` no Godot 4.3 e pressione F5.
3. Autoteste headless:
   `godot --headless --path godot_project res://scenes/world/forest.tscn -- --echoes-test`
   (imprime `ECHOES_SELF_TEST_PASS`).

Não gere APK até o Rafael pedir.
