# Echoes of the Forgotten — regras do projeto

Responda ao Rafael em português (pt-BR), direto e concreto. Ele testa no
aparelho e corrige com prints e frases curtas: trate o relato dele como
a fonte da verdade. Build verde não prova que funciona no celular.

## As duas versões (leia antes de mexer)

Este repositório tem DUAS versões do mesmo jogo na branch `main`:

- `app/` — versão Android/Kotlin (Jetpack Compose), desenvolvida no
  Google AI Studio. É onde estão mapa, inventário, árvore de
  habilidades, o chefe The Rootbound Guardian e o sistema de
  habilidades que destravam áreas (estilo Hollow Knight).
- `godot_project/` — versão Godot 4.3/GDScript, com a vertical slice
  jogável e as telas refeitas a partir das fotos de referência.

Regras:
- Antes de um item grande, confirme com o Rafael em qual versão ele
  quer trabalhar. A decisão de qual é a versão oficial ainda está
  pendente — não presuma.
- Mexa só na pasta da versão escolhida. Não porte nada de uma para a
  outra sem ele pedir, e não apague nenhuma das duas.
- Não trabalhe no mesmo arquivo ao mesmo tempo em duas ferramentas
  (Antigravity, AI Studio, Muse). Termine, faça push, depois abra no
  outro lugar.

## Sincronização

- Antes de trabalhar: `git pull`. O Rafael, o Google AI Studio e a
  Muse também commitam direto na `main` (sem PR).
- Depois de trabalhar: confira `git status`, faça commit com mensagem
  clara e `git push`. Avise o Rafael o que mudou.
- Nunca commite segredos ou arquivos locais: `google-services.json`,
  `.env`, `*.keystore`, `local.properties`. O `.gitignore` da raiz não
  cobre todos — confira o `git status` antes de `git add -A`.

## Visual — regra principal do Rafael

- Telas, personagem, mapa e layouts devem ficar IGUAIS às fotos de
  referência dele, não aproximações "inspiradas". Universo fixo:
  fantasia sombria pintada à mão, floresta noturna azul, ciano e
  molduras douradas, The Warden com máscara antiga e manto escuro.
- Toda adição visual (personagem, cenário, layout de tela) começa com
  uma foto de base gerada no Gemini do Rafael (conversa do universo
  visual), e a implementação segue a foto exatamente.
- Nada de elementos sobrepostos, botões cortados na borda ou barras
  simples/chapadas: HUD ornamentado no estilo das referências.
- Estrutura de progressão estilo Hollow Knight (habilidades que
  destravam áreas antes inacessíveis), sem copiar arte ou personagens
  de Hollow Knight.

## Fluxo de entrega

- Implemente um item de cada vez e mostre fotos/capturas de como
  ficou no jogo para o Rafael aprovar antes de seguir.
- NÃO gere APK até o Rafael pedir explicitamente.
- Não declare "completo", "corrigido" ou "testado" sem prova: rode os
  testes, mostre o resultado e, quando depender do aparelho, diga que
  falta o teste dele.
- Se algo falhar, corrija a causa (não só a linha do erro) e confira
  os outros lugares com o mesmo problema antes de entregar.

## Testes

- Kotlin (`app/`): `./gradlew :app:testDebugUnitTest` (e
  `:app:assembleDebug` só para conferir compilação, sem entregar APK
  sem pedido).
- Godot (`godot_project/`): os assets binários viajam em base64 em
  `assets_b64/`; restaure com `python3 tools/decode_assets.py` antes
  de abrir/rodar (os arquivos restaurados são ignorados pelo Git).
  Autoteste headless imprime `ECHOES_SELF_TEST_PASS` quando movimento,
  pulo, ataque e save estão ok.

## O jogo

Metroidvania 2.5D dark fantasy para Android landscape. Protagonista:
The Warden. Região inicial: The Forgotten Woods. Chefe: The
Rootbound Guardian. Habilidades na ordem: Asas do Eco (pulo duplo),
Passo Espectral (dash), Garras de Raiz (escalada), Golpe Descendente
(pogo) — cada uma destravando áreas novas. Salvamento persistente e
tolerante a arquivo corrompido.
