# Echoes of the Forgotten

Metroidvania 2.5D de fantasia sombria inspirado em **Hollow Knight**, **100% unificado em Godot 4.3** (GDScript 2.0 tipado).

Desde 25/12/2026 esta é a única versão do jogo no repositório (a antiga versão Kotlin/Android foi removida). Os assets binários viajam em base64 em `assets_b64/` e são restaurados com `python3 tools/decode_assets.py` (o CI faz isso antes de importar/exportar).

## Como rodar

1. Restaure os assets (`python3 tools/decode_assets.py`), abra `project.godot` no **Godot 4.3** e pressione `F5`.
2. Teste automatizado headless (CI & local):
   ```bash
   godot --headless --path . res://scenes/world/forest.tscn -- --echoes-test
   ```
   Valida movimento, pulo/pulo duplo, dash espectral, ataque/parry/pulso/cura, alteração de realidade, árvore de habilidades, chefes, overlays e persistência JSON (`ECHOES_SELF_TEST_PASS`).

## Mecânicas (estilo Hollow Knight)

- **Plataforma de precisão**: aceleração/desaceleração responsivas, controle aéreo, **pulo variável** (solte o botão para cortar a altura), **coyote time**, **jump buffer** e descida em plataformas finas (`S`/`↓` + `Espaço`).
- **Progressão Metroidvania (4 habilidades)**:
  - **Asas do Eco** (*Pulo Duplo*) — Altar na Clareira Nebulosa
  - **Passo Espectral** (*Dash com i-frames e rastro*) — Santuário nas Ruínas Ancestrais
  - **Garras de Raiz** (*Wall-Slide & Wall-Jump*) — Derrote *O Guardião das Raízes*
  - **Golpe Descendente** (*Pogo que reseta dash/pulo duplo e quebra pisos rachados*) — Altar na Copa Esquecida
- **Combate em 4 direções**: combo horizontal 1-2, golpe para cima (`↑` + atacar), **pogo para baixo** no ar (`↓` + atacar), **ataque carregado pesado** (segure `J`/`X` ou pressione `C`/`U`), recuo de impacto, **hitstop** e tremor de câmera.
- **Parry & Deflexão** (`Q`/`Z`): aparar ataques e **devolver orbes** inimigos com clarão dourado, ganho extra de Eco e atordoamento (*stagger*) nos chefes.
- **Economia de Eco (Alma)**:
  - **Curar com Eco** (`H`/`R` — 35 Eco)
  - **Pulso de Eco** (`E` — 25 Eco, onda que causa dano e reflete projéteis)
- **Sombra de Morte (Shade)**: ao cair, sua Sombra permanece no local com parte do seu Eco; retorne e toque nela para recuperar.
- **Alteração de Realidade**: coletar Fragmentos de Memória revela pontes etéreas secretas temporariamente.

## Mundo (9 Zonas & 2 Chefes)

1. **Cripta dos Esquecidos** *(Santuário inicial + piso rachado)*
2. **Catacumbas Inferiores** *(desbloqueada com Golpe Descendente)*
3. **Clareira Nebulosa** *(Altar de Pulo Duplo)*
4. **Galeria Subterrânea** *(atalho + baú de relíquia)*
5. **Copa Esquecida** *(desbloqueada com Garras de Raiz — Altar de Golpe Descendente)*
6. **Ruínas Ancestrais** *(Altar de Passo Espectral)*
7. **Santuário das Raízes** *(Chefe I: **O Guardião das Raízes** — 3 fases)*
8. **Campanário Afundado** *(Lâmina Lunar secreta)*
9. **Arena do Sino** *(Chefe II: **O Sineiro Oco** — 2 fases)*

## Controles

| Ação | Teclado | Touch |
|---|---|---|
| Mover | `A`/`D` ou `←`/`→` | Analógico virtual |
| Pular / Pulo Duplo / Wall-Jump | `Espaço` / `W` / `↑` | Botão Pular |
| Descer plataforma fina | `S`/`↓` + `Espaço` | Analógico ↓ + Pular |
| Atacar (↑ cima, ↓ pogo, segurar = pesado) | `J` / `X` (pesado: `C`/`U`) | Botão Atacar |
| Dash Espectral | `Shift` / `K` / `L` | Botão Esquivar |
| Aparar (Parry) | `Q` / `Z` | Botão Parry |
| Curar com Eco | `H` / `R` | Botão Cura |
| Pulso de Eco | `E` | Botão Habilidade |
| Interagir (Santuário/Altar/Baú/Alavanca) | `F` / `Enter` | Botão Interagir |
| Mapa / Itens / Árvore / Códice / Pausa | `M` / `I` / `T` / `B` / `Esc` | Barra superior |

## Estrutura

```text
assets/          # Sprites, cenários/biomas, fontes (Cinzel/Inter), ícones e áudio WAV reais
docs/references/ # Referências visuais (excluídas do APK final)
scenes/          # Cenas Godot 4.3 (main_menu.tscn, forest.tscn)
scripts/
  audio/         # AudioManager (buses Music/SFX/Ambient, pooling, loop ambiente)
  bosses/        # RootboundGuardian (3 fases) e HollowBellkeeper (2 fases)
  combat/        # HealthComponent, EnemyProjectile (refletível), FloatingText
  core/          # GameCatalog (armas, relíquias, memórias, árvore, bestiário), GameState, WorldData
  enemies/       # EnemyBase (5 arquétipos) e RootWraith
  player/        # Warden (física e combate estilo Hollow Knight)
  save/          # SaveManager (JSON tolerante a corrupção)
  ui/            # HUD, TouchControls, MainMenu, OptionsPanel, GameOverlays, UiTheme
  world/         # forest_level.gd (controlador das 9 zonas e self-test)
```
