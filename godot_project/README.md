# Echoes of the Forgotten — Godot 4.3

Metroidvania 2.5D dark fantasy hand-painted para Android (landscape).
Projeto Godot em `godot_project/`; o projeto Kotlin original na raiz do
repositorio foi preservado intacto.

## Como rodar

1. Restaure os assets binarios (imagens/audio viajam em base64 porque o
   push da integracao GitHub so aceita texto):
   `python3 tools/decode_assets.py`
2. Abra `project.godot` no Godot 4.3 e rode (F5), ou:
   `godot --path .`
3. Teste automatizado de gameplay:
   `godot --headless --path . res://scenes/world/forest.tscn -- --echoes-test`
   (imprime `ECHOES_SELF_TEST_PASS` se movimento/pulo/ataque/save ok)

## Controles

- Teclado: A/D ou setas mover, Espaco/W pular (2x = pulo duplo),
  J atacar, K/Shift esquivar (dash com i-frames), E habilidade (cura
  com Echo Energy), Esc/P pausa.
- Touch: analogico virtual a esquerda; botoes de ataque, pulo, dash e
  habilidade a direita (multitouch).

## Arquitetura

- `scripts/player/warden.gd` — CharacterBody2D: aceleracao, coyote time,
  jump buffer, pulo duplo, dash, hitbox de ataque, poses do sprite.
- `scripts/combat/health.gd` — HealthComponent reutilizavel (signals).
- `scripts/enemies/root_wraith.gd` — IA com maquina de estados
  (patrulha/persegue/prepara/ataca/recupera/ferido/morto).
- `scripts/world/forest_level.gd` — Floresta Esquecida: parallax 4
  planos, plataformas/ponte, lanternas, particulas, fragmento de
  memoria que revela passagem, checkpoint.
- `scripts/ui/` — menu principal, opcoes (layout da referencia), HUD,
  controles touch, tema visual compartilhado.
- `scripts/ui/hud.gd` — HUD do Warden no design da foto do Rafael
  (retrato ornamentado, HP vermelho, STAMINA ciano = Echo Energy do
  jogo, tres gemas de fragmentos); arte-base gerada a partir da foto
  dele em `assets/ui/hud_warden.png`, valores renderizados pelo Godot.
- `scripts/save/save_manager.gd` — JSON em `user://`, tolerante a
  arquivo corrompido; `scripts/audio/audio_manager.gd` — buses
  Music/SFX e efeitos.
- `assets_b64/` + `tools/decode_assets.py` — assets em base64 (ver acima).

## Estado (Etapa A + base B/C)

Jogavel: menu, opcoes funcionais, trecho da Floresta com combate,
inimigos, fragmento, salvamento e pausa. Ainda NAO incluido: chefe
Rootbound Guardian, inventario/reliquias, arvore de habilidades, mapa,
regioes seguintes (etapas B-F do master prompt).
