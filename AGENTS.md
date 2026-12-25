# Echoes of the Forgotten — regras do projeto

Responda ao Rafael em português (pt-BR), direto e concreto. Ele testa no
aparelho e corrige com prints e frases curtas: trate o relato dele como
a fonte da verdade. Build verde não prova que funciona no celular.

## Versão oficial: só Godot

Desde 25/12/2026, por decisão do Rafael, este repositório tem **apenas
a versão Godot 4.3/GDScript**, em `godot_project/`. A antiga versão
Android/Kotlin (Google AI Studio) foi removida e não deve voltar.
Não recrie `app/` nem arquivos Gradle/Kotlin.

- Não trabalhe no mesmo arquivo ao mesmo tempo em duas ferramentas
  (Antigravity, Muse). Termine, faça push, depois abra no outro lugar.

## Sincronização

- Antes de trabalhar: `git pull`. O Rafael e a Muse também commitam
  direto na `main` (sem PR).
- Depois de trabalhar: confira `git status`, faça commit com mensagem
  clara e `git push`. Avise o Rafael o que mudou.
- Nunca commite segredos ou arquivos locais: `.env`, `*.keystore`,
  `local.properties`. Confira o `git status` antes de `git add -A`.

## Visual — regra principal do Rafael

- Telas, personagem, mapa e layouts devem ficar IGUAIS às fotos de
  referência dele, não aproximações "inspiradas". Universo fixo:
  fantasia sombria pintada à mão, floresta noturna azul, ciano e
  molduras douradas, The Warden com máscara antiga e manto escuro.
- Toda adição visual começa com uma foto de base gerada no Gemini do
  Rafael (conversa do universo visual), e a implementação segue a
  foto exatamente.
- Nada de elementos sobrepostos, botões cortados na borda ou barras
  simples/chapadas: HUD ornamentado no estilo das referências.
- Progressão estilo Hollow Knight (habilidades que destravam áreas),
  sem copiar arte ou personagens de Hollow Knight.

## Fluxo de entrega

- Implemente um item de cada vez e mostre fotos/capturas de como
  ficou no jogo para o Rafael aprovar antes de seguir.
- NÃO gere APK até o Rafael pedir explicitamente.
- Não declare "completo", "corrigido" ou "testado" sem prova: rode os
  testes, mostre o resultado e, quando depender do aparelho, diga que
  falta o teste dele.
- Se algo falhar, corrija a causa (não só a linha do erro).

## Testes

- Os assets binários viajam em base64 em `godot_project/assets_b64/`;
  restaure com `python3 godot_project/tools/decode_assets.py` antes de
  abrir/rodar (os arquivos restaurados são ignorados pelo Git).
- Autoteste headless:
  `godot --headless --path godot_project res://scenes/world/forest.tscn -- --echoes-test`
  imprime `ECHOES_SELF_TEST_PASS` quando movimento, pulo, dash, ataque,
  parry, chefes, overlays e save estão ok.

## O jogo

Metroidvania 2.5D dark fantasy para Android landscape (1280x720).
Protagonista: The Warden. Região inicial: The Forgotten Woods.
Chefes: The Rootbound Guardian e Hollow Bellkeeper. Habilidades:
Asas do Eco (pulo duplo), Passo Espectral (dash), Garras de Raiz
(escalada), Golpe Descendente (pogo) — cada uma destravando áreas
novas. Salvamento JSON persistente e tolerante a arquivo corrompido.
