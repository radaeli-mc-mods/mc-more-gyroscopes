# Guia visual — Create Aeronautics: More Gyroscopes

Referência obrigatória para qualquer mudança na aparência de blocos e itens do mod: modelos, texturas, pintura,
partes animadas, poses de render e formas (outline e colisão) que acompanham o modelo. O guia nasceu do gyroscope
normal (commit `94a3897`), que é o exemplo de referência. Se uma decisão nova valer para o mod todo, atualize este
guia no mesmo commit.

## 1. Princípios

1. **Parece feito pela equipe do Create.** Os materiais e a paleta são os do Create. Mostra a função mecânica,
   é robusto e tem camadas.
2. **O mecanismo continua visível.** O rotor de cada gyro tem que aparecer girando. Carcaças e molduras
   enquadram o rotor, sem escondê-lo.
3. **A face do shaft tem conexão visual clara com o shaft do Create**, com ou sem shaft conectado, no bloco
   colocado e no item.
4. **Não atrapalha a composição de veículos.** O objetivo do mod é deixar o jogador compor naves bonitas. As formas
   são limpas, combinam com cascos de industrial iron e não têm penduricalhos que saem do bloco.
5. **Cor com função** (seção 4). Nenhuma cor é decorativa.

## 2. Linhas de design por variante

As três linhas foram escolhidas em 2026-11-27. Os gyros que faltam seguem a linha deles e o vocabulário
compartilhado da seção 3.

| Variante | Linha | Ideia | Status |
| --- | --- | --- | --- |
| Gyroscope (normal) | **C — treliça aberta** | Gaiola de vigas (quadro na base com cruz de travessas, 4 colunas, quadro no topo) em volta de um rotor de latão com raios. O shaft do Create sobe exposto do colar até o cubo do rotor. | Feito |
| Mini | **A revisada — rotor aberto compacto** | Rotor pesado de latão exposto sobre um pé de mancal estreito com indicador de redstone. Sem armação externa, montantes ou pinos; shaft encurtado. Rotor pesado desde 2026-12-10. | Feito |
| Slab | **B — carcaça blindada** | Caixa de industrial iron com rebites nos cantos e o rotor num poço aberto em cima. Janelas de inspeção mostram o shaft subindo até o rotor. | Feito |
| Inline | **A — carretel aberto** | Duas placas de mancal de ferro, ligadas por duas longarinas inferiores, enquadram um rotor de latão aberto. O shaft real atravessa o conjunto e aparece nas duas pontas. Escolhida em 2026-11-29. | Feito |
| Gyro Controller | **A — swashplate** | Carcaça quase cheia de industrial iron rebitada, com venezianas nas laterais e um poço raso no topo entre a borda de 2 px e quatro pinos de canto até y 16. No poço, um prato de comando de latão (como o swashplate de um rotor de helicóptero) sobre um mastro de ferro e quatro bielas de latão que sobem de fendas no piso até a borda do prato. O prato inclina até o ângulo alvo, as bielas acompanham e o prato gira devagar enquanto o controller governa a nave. Lê como unidade de comando e coordenação, não como mais um gyro. Escolhida em 2026-12-09, no lugar do gimbal mestre, que lia como outro gyro, e do console de instrumento, que lia como computador. | Feito |
| Electric Gyroscope | **A — treliça aberta + motor embobinado** | Gaiola aberta de industrial iron (mesma silhueta de 16×16×16 do normal) com terminal FE em cobre/cerâmica no fundo, motor elétrico 3D embobinado em cobre preso por jugos de ferro na base do eixo interno de 2×2, rotor pesado de latão elevado (y 8..12) e LED emissivo piscante nas quatro laterais da base. Escolhida em 2026-12-14. | Feito |
| Passive Gyroscope | **A — volante de inércia em berço duplo** | Gaiola de ferro industrial com piso maciço rebitado e ponte superior com mancais duplos (inferior e superior) ligados por eixo interno contínuo de 2×2. Volante de inércia pesado em ferro fundido com contrapesos, raios, buchas e marca de balanceamento em latão. Sem cobre, sem cerâmica e sem LED: lê imediatamente como amortecedor puramente mecânico sem energia. Escolhida em 2026-12-14. | Feito |
| Mini Battery Gyroscope | **A — célula vertical + mini motor** | Compacto autônomo de 8×12×8 (6 faces, sem shaft): bateria FE modelada em 3 camadas (base de ferro/cobre, corpo de célula de cobre com moldura escura de 6 px para barra emissiva de carga, tampa superior rebitada com anel cerâmico), mini motor embobinado em cobre (4×2×4), eixo interno 2×2 e rotor pesado de latão (y 8..12). Escolhida em 2026-12-14. | Feito |

Quando precisar de uma linha nova, apresente **3 opções** em isométrico com medidas em pixels de bloco, cada uma
com prós, contras e como resolve os princípios 2 e 3, e deixe o usuário escolher antes de modelar.

## 3. Vocabulário formal

- **Viga de industrial iron:** seção de 2 px (base de 3 px de altura quando carrega a faixa de redstone; o mini
  tem base de 2 px e o slab tem soleiras de 2 px), seguindo a gramática do `industrial_iron_block` do Create:
  borda externa de 1 px no perímetro do bloco em ferro escuro-médio (`3`/`4`/`5`, `2`/`3` no rodapé) e bisel
  interno de 1 px em ferro claro modulado (`8`/`9`) voltado para a abertura, com rebites (`R`/`r`) apenas nos
  quatro cantos da moldura.
- **Coluna de viga (girder):** seção `2×2 px` usando a **mesma linguagem de 2 px das vigas horizontais**
  (com UVs espelhadas por quiralidade para eliminar emendas nos cantos): coluna externa no canto do bloco em
  ferro escuro-médio (`3`/`4`, contínua com o perímetro superior e inferior) e coluna interna voltada para a
  janela em bisel claro com degradê modulado suave (`8→7→6` do topo para a base). Sem padrão alternado de
  rebites ao longo da haste nem barra chapada de cor única; os rebites ficam concentrados nos cantos das molduras.
- **Colar de mancal:** carcaça de ferro em volta do shaft, com **só a face de cima em latão** (a bucha). Um colar
  inteiro de latão concorre com o rotor e parece um segundo rotor.
- **Encaixe do shaft:** furo com 1 px de folga em volta do shaft de 4×4 (furo x 5..11 para o shaft x 6..10), com
  o interior escuro e um anel de latão na face de montagem, visível por baixo.
- **Rotor de latão:** aro chanfrado (cantos em degrau para parecer octogonal girando), raios e um cubo de
  ferro. No padrão atualizado (`prev02+`), o aro usa latão usinado contínuo sem faixa escura no flanco; a
  leitura de velocidade em alta RPM vem do multiplicador visual (`1,5×`) e de pós-imagens translúcidas em
  movimento proporcionais à velocidade (a ser propagado nas demais variantes conforme o polimento).
- **Massa do rotor** (review de design de 2026-12-10): o rotor tem que pesar mais que a estrutura que o segura.
  Feche o octógono com **contrapesos** de latão nos degraus do chanfro, para o aro não ler como quatro peças soltas.
  Use **raios de 2 px de altura** e um **cubo de ferro com buchas de latão** (topo e base pintados). Dê ao aro a
  maior altura que a folga do rotor permitir; a regra de folga sempre vence. O inline, o mini e o slab já seguem isso.
- **Faixa de redstone:** a entrada X/Z. Fica sobre uma ranhura escura pintada na peça da base.

## 4. Materiais e paleta

A paleta é o `PALETTE` de `blockbench/_tools/bbtools.mjs`. As chaves abaixo são as dos mapas de pixel.

| Família | Chaves (escuro → claro) | HEX | Uso |
| --- | --- | --- | --- |
| Vazio | `0` | `#222227` | Interior de furos e ranhuras |
| Industrial iron | `1`–`9` | `#2B2B2E #353438 #3F3E42 #444444 #494848 #4F4F4F #595858 #676161 #757171` | Tudo que é estrutura fixa. É a rampa do `industrial_iron_block` do Create. |
| Rebite | `R` / `r` | `#989797` / `#8D8B8B` | Cabeça de rebite: acesa (em cima/à esquerda) e de baixo |
| Latão | `a`–`h` | `#592424 #724731 #9E6947 #BF8E55 #CEA05A #E4B763 #F7CB6C #FFEB8C` | Peças de precisão: rotor, buchas, pinos, anel do encaixe |
| Cobre (Create) | `u U k K o O q` | `#4E2417 #6C3422 #8A452D #A85B3B #C4714A #DC8D63 #F0AF85` | Enrolamentos de motor elétrico, células de bateria FE e terminais elétricos (exclusivo de variantes FE) |
| Cerâmica isolante | `p P w W` | `#9E998E #B9B4A8 #D4CFC2 #EAE5D9` | Anéis isolantes entre carcaça de ferro e circuitos/baterias FE |

**Cor com função:**
- **Ferro:** estrutura que não gira (e o volante pesado do passivo, diferenciando-o dos rotores ativos de latão).
- **Latão:** o que gira ou guia o giro (rotores ativos, buchas, contrapesos de calibração, contato central FE).
- **Cobre e cerâmica:** exclusivamente energia elétrica (FE) — bobinas de motor, célula de bateria e terminais isolados. O passivo nunca usa cobre nem cerâmica.
- **Vermelho:** só a faixa de redstone, tingida em runtime (de `REDSTONE_OFF` a `REDSTONE_ON`), e o estado crítico (`<= 20%`) da barra emissiva de bateria do Mini Battery. Nunca pinte vermelho fixo na textura base: na prática, até o latão mais escuro (`a`) lê como redstone numa marca pequena. Por isso a marca de balanceamento usa `b`.
- **Emissivos de runtime (fullbright):** apenas indicadores de status energético sobre molduras escuras (`0`): o LED piscante do Electric Gyroscope (verde ativo, âmbar em falta de energia, apagado sem FE) e a barra de 6 segmentos do Mini Battery (verde > 55%, âmbar 21–55%, vermelho <= 20% piscando em <= 15%).
- **Escuro:** furos, ranhuras, molduras de LED/medidor e o interior do encaixe.

Ficam fora da paleta: cores saturadas, prata fria como material dominante e texturas com ruído.

## 5. Geometria

- **Densidade:** 1 texel = 1 unidade, coordenadas inteiras e cuboides sem rotação. O exportador falha se alguma
  dessas regras quebrar.
- **Sem faces coplanares nem escondidas:** omita a face que encosta em outro cubo. Faces no limite do bloco levam
  `cullface`, que o exportador adiciona com `cull: true`.
- **Faces compostas:** a pintura é feita por face da montagem inteira (topo da base, face do shaft, laterais da
  moldura, aro do rotor), e cada cubo usa o pedaço que cobre. Assim vigas, colares e aros leem como peças contínuas.
- **Orçamento:** cerca de 20 cubos para a parte fixa e 10 para o rotor, no máximo. O normal tem 20 + 9. Um rotor
  com massa (aro, 4 contrapesos, 4 raios e cubo) pode ter **13 cubos**, como o inline, o mini e o slab.
- **Folga do rotor:** o rotor fica em cardan, ou seja, se mantém nivelado enquanto a nave inclina. Calcule o raio de
  varredura (o canto mais distante do eixo) e mantenha **pelo menos 1 px** até as estruturas fixas. No normal, a
  varredura é de ≈ 7,2 px e os cantos internos das colunas ficam a 8,5 px do eixo. O rotor gira em torno do próprio
  centro (`GyroscopePose.compensationPivot`).
- **Exceção funcional do inline:** seu rotor é solidário ao shaft e não fica em cardan. A folga é calculada pela
  varredura cilíndrica do giro no próprio eixo, incluindo a altura do cubo, e vale igualmente nos eixos X/Y/Z.
- **Montagem de referência:** modele para mount `DOWN` (face do shaft em y 0). O blockstate gira o modelo para `UP`.

## 6. Conexão com o shaft (princípio 3)

- **O eixo é o shaft do Create.** O renderer desenha o meio-shaft do Create (`AllPartialModels.SHAFT_HALF`,
  4×4 em x 6..10, z 6..10) da face de montagem até o centro do bloco, inclusive no item
  (`GyroscopePose.visibleShafts`). Não modele um eixo falso: deixe esse shaft à vista e leve o cubo do rotor até
  ele (no normal, o cubo começa em y 8). **Exceção aprovada para o mini e o slab:** o mesmo meio-shaft é encurtado em
  runtime somente no comprimento (4 px no slab, 6 px no mini), mantendo a seção 4×4 e a ponta externa na face de
  montagem.
  A transformação é compartilhada entre item, renderer vanilla e malha Flywheel; nenhum asset do Create é copiado.
- **Nunca cubra o shaft com geometria coplanar.** Furos e colares têm 1 px de folga para o shaft girar sem cortar
  e sem z-fighting.
- **A face de montagem mostra o encaixe**: um anel de latão em volta do furo, visível quando se olha a junção por
  baixo ou de lado.
- No mini e no slab, o encaixe tem furo 5..11. No slab o meio-shaft vai até o cubo em y 4; no mini, até o cubo em
  y 6, exposto por 4 px acima do pé de mancal. No slab fica visível pelas janelas de inspeção e pelo encaixe na face de montagem.
- **Exceção funcional para variantes não-cinéticas (M3 — Electric, Passive, Mini Battery):** estas variantes não
  recebem rotação externa do Create (`visibleShafts` vazio). Por isso a face de montagem em y 0 é **fechada** (terminal
  FE em cobre/cerâmica no Electric e Mini Battery; chapa rebitada maciça no Passive), e o rotor é apoiado num **eixo
  interno de aço 2×2 px** ligado ao motor embobinado ou aos mancais fixos — nunca flutuando.

## 7. Pintura

- **Mapas de caracteres** com as chaves da paleta e `.` onde não há geometria. Nada de ruído procedural.
- **Luz de cima e da esquerda:** a aresta de cima e a da esquerda são as mais claras, a de baixo e a da direita as
  mais escuras.
- **Rebites** (`R` em cima, `r` embaixo) onde as peças se apoiam: pontas de vigas, juntas das molduras e
  carcaça (nunca repetidos em faixas alternadas ao longo de colunas estreitas `2×2`).
- **Sem antialiasing, sem texto, sem gradientes longos.** Use de 7 a 20 cores por textura de 16×16. Nas
  gaiolas de ferro industrial, mantenha vigas horizontais e colunas verticais `2×2` unificadas no mesmo
  perfil de 2 px (borda externa `3`/`4`/`5` + bisel interno claro modulado `8`/`9` nas horizontais e
  `8→7→6` nas colunas, sem listras repetidas nem barras chapadas).
- **Texturas do mod:** `textures/block/<bloco>_<parte>.png` em 32×32. O normal usa `gyroscope_caps` (tampas de
  cima e de baixo), `gyroscope_sides` e `gyroscope_rotor`.

## 8. Contratos com o código

| O quê | Onde | Regra |
| --- | --- | --- |
| Posição do rotor | `ROTOR_DROP` em `blockbench/<bloco>/export-assets.mjs` ↔ `GyroscopePose.rotorOffset` | O rotor fica no `.bbmodel` na posição de mundo. O exportador desce o rotor, e o offset devolve exatamente a mesma distância. Mude os dois juntos e o teste de `GyroscopeVariantTest`. |
| Pivô da inclinação | `GyroscopePose.compensationPivot` | Centro do próprio rotor, nos dois backends (vanilla e Flywheel). |
| Item | `GyroscopeItemRenderer` | Mostra o rotor onde o bloco colocado mostra, usando `rotorOffset`, sem offset próprio. |
| Colisão e outline | `GyroscopeBlock` / blocos das variantes | Seguem a forma visível. O normal é um bloco inteiro, porque a gaiola ocupa o bloco. |
| Limites do modelo | `ClientSmokeCheck` | A caixa do modelo assado tem que ser igual à colisão de cada estado. No mini, slab e mini battery, some a caixa do rotor em repouso à base, pois só o modelo fixo não cobre o mecanismo exposto. |
| Texturas | `GyroscopeResourcesTest` | Só ids `minecraft:` ou `create_more_gyroscopes:`, e todo PNG referenciado existe. Nunca use `create:`. |
| Faixa de redstone | `models/block/<bloco>/indicator.json` (gerado pelo exportador) | Plano de 0,01 px sobre a ranhura pintada. O renderer desenha duas vezes (Z e X) e tinge pelo sinal. |
| Indicadores emissivos M3 | `led.json` (Electric) e `battery_segment.json` (Mini Battery) ↔ `PoweredGyroRenderer` / `GyroscopeItemRenderer` | Planos de 0,01 px sobre molduras escuras, renderizados em `LightTexture.FULL_BRIGHT` conforme estado de energia. |

## 9. Pipeline

1. **Bootstrap** (`blockbench/<bloco>/create-base-model.mjs`): gera a geometria e a pixel art do `.bbmodel`.
   **Nunca rode sobre uma fonte já refinada no Blockbench**, porque ele apaga os ajustes.
2. **Blockbench:** a fonte da verdade é o `.bbmodel` (Java Block, Box UV desligado, texturas embutidas, resolução
   de projeto 32). No formato Java Block, todas as texturas compartilham o espaço de UV do projeto.
3. **Exportação** (`export-assets.mjs`): gera os JSON em `models/block/<bloco>/` e os PNG. A exportação é
   mecânica, sem regenerar nada.
4. **Preview** (`render-preview.mjs`): renders sem iluminação em `previews/`, com o shaft do Create, de cima, de
   baixo, de perto do chão e ao lado de um bloco de industrial iron.
5. **Validação:** `./gradlew build` (testes) e `./gradlew runClient -PclientSmokeTest`, que carrega modelos e
   renderers, monta naves de teste e tira screenshots em `runs/client-smoke/screenshots/`. O
   `./gradlew build -PclientSmokeTest` falha no `verifyModJar` e não serve como smoke.

## 10. Licença dos assets do Create

Os assets do Create são **All Rights Reserved**. Referencie por id em código. Nunca copie PNG, pixels ou modelos
do Create para o repositório, para o `.bbmodel` ou para texturas do mod. Para previews, use cópias locais em
`reference/` (extraídas do jar do Create). `reference/` e `blockbench/*/previews/` ficam fora do git.

## 11. Checklist antes de entregar

- [ ] A linha de design da variante foi seguida (seção 2), ou uma nova foi escolhida pelo usuário.
- [ ] O mecanismo continua visível, e a conexão com o shaft é legível com e sem shaft conectado.
- [ ] Só cores da paleta, cada uma com sua função, e nenhum vermelho fora da faixa de redstone.
- [ ] O exportador passa, com coordenadas inteiras, 1 texel por unidade e sem rotação.
- [ ] A folga do rotor é de pelo menos 1 px na varredura.
- [ ] Os contratos com o código (seção 8) estão atualizados, com os testes junto.
- [ ] Previews revisados, `./gradlew build` verde e `runClient -PclientSmokeTest` verde, com as screenshots
  conferidas.
- [ ] O README do bloco em `blockbench/<bloco>/` está atualizado.
- [ ] Ao entregar, diga exatamente o que foi verificado (preview, Blockbench, testes, smoke, jogo).

## 12. Ficha do gyroscope normal (referência)

As medidas são em pixels de bloco, para mount `DOWN` (atualizado na fase de polimento visual, 2026-12-21).

| Peça | Cubos | Medidas |
| --- | --- | --- |
| Vigas da base | 4 | Perímetro de 2 px de largura, y 0..3, perfil unificado de 2 px (borda externa escura + bisel interno claro), rebites nos cantos e ranhura de redstone em x 5..11, y 1..2 nas quatro faces |
| Travessas | 4 | 2×2 px, y 0..2, ligando a base ao colar |
| Colar de mancal | 4 | x/z 4..12 com furo 5..11, y 0..4, topo em bucha de latão e anel de latão chanfrado na face y 0 |
| Colunas | 4 | 2×2 px nos cantos, y 3..14, mesmo perfil de 2 px das vigas (UVs espelhadas sem emenda nos cantos, bisel interno `8→7→6`) |
| Quadro do topo | 4 | Perímetro de 2 px, y 14..16, borda externa escura + bisel interno claro com rebites nos 4 cantos |
| Aro do rotor | 4 | Externo 4..12 com chanfro de 1 px (6×4×1), y 8..12, latão usinado contínuo sem faixa escura |
| Contrapesos | 4 | Colunas de latão 1×4×1 px nos degraus do chanfro (x/z 5..6 e 10..11), fechando o octógono |
| Raios | 4 | 2 px de largura, 1 px de comprimento e 2 px de altura, y 9..11 |
| Cubo do rotor | 1 | Ferro, x/z 6..10, y 8..12, com buchas de latão no topo e na base; centro (8, 10, 8), `ROTOR_DROP = 2` |

A varredura esférica do rotor é √29 ≈ 5,385 px em torno de (8, 10, 8), com **≥ 1,323 px** de folga para qualquer
cubo fixo em ambos os mounts (`DOWN` e `UP`, offsets simétricos `±2/16`). O rotor gira com multiplicador visual
`1,5×` e pós-imagens translúcidas acima de `64 RPM`; o item exibe as faixas de redstone em `REDSTONE_OFF` usando
`gyroscope_indicator.png` com faces externas apenas (`cullface`).

A fonte é `blockbench/gyroscope/gyroscope.bbmodel`. Os detalhes do fluxo estão em `blockbench/gyroscope/README.md`.

## 13. Ficha do mini gyroscope

Fonte: `blockbench/mini_gyroscope/mini_gyroscope.bbmodel`; fluxo em `blockbench/mini_gyroscope/README.md`.
Revisão compacta escolhida pelo usuário em 2026-11-28, sem armação externa, montantes, anel externo nem pinos.
No review de design de 2026-12-10 o usuário escolheu o **rotor alto**: o mini recebeu a massa do rotor do inline
(seção 3) e passou a ocupar **8×10×8 px no chão**, com pé de 8×2×8 px, shaft de 6 px e rotor centrado no bloco.

| Peça | Cubos | Medidas (mount DOWN) |
| --- | --- | --- |
| Pé de mancal | 8 | Anel de 1 px em x/z 4..12 em volta do furo 5..11, **y 0..2 em todo o perímetro**. Cantos externos em ferro escuro-médio (`4`/`3`) + bisel claro modulado (`898988`) sobre a ranhura de redstone; topo em bucha de latão presa pelos 4 cantos rebitados; anel de latão chanfrado na face de montagem |
| Aro | 4 | Externo 4..12, chanfro de 2 px, largura de 1 px, **4 px de altura** (y 6..10), latão usinado contínuo sem faixa escura (`1,5×` + pós-imagens coaxiais acima de `64 RPM`) |
| Contrapesos | 4 | Colunas de latão 1×4×1 px nos degraus do chanfro (x/z 5..6 e 10..11), fechando o octógono |
| Raios | 4 | 2 px de largura, 1 px de comprimento e 2 px de altura, y 7..9 |
| Cubo | 1 | Ferro, x/z 6..10, y 6..10, com buchas de latão no topo e na base; centro do rotor (8, 8, 8) |

A varredura esférica do rotor é √24 ≈ 4,899 px. O ponto fixo mais próximo é a aresta interna do topo do pé, a
√45 ≈ 6,708 px do centro: folga de **1,809 px**, inclusive na compensação de inclinação e nas paredes. O rotor fica
no centro do bloco em todos os mounts: o exportador usa `ROTOR_DROP = 0` e `GyroscopePose.rotorOffset` é zero
para o mini, como no inline. Com o pé de 2 px em volta de todo o anel, o rotor não cabe mais em 8 px de altura:
centrado em y 7 a folga cairia para 0,93 px, por isso o rotor subiu para y 8.

O rotor gira junto com o mount (`GyroscopePose.rotorRest`): em repouso o eixo dele fica alinhado com o shaft em
qualquer face, e a compensação do cardan atua por cima dessa atitude. Antes ele ficava sempre deitado. Na parede,
o shaft horizontal entrava pela lateral do aro, e com o aro de 4 px (a mesma seção 4×4 do shaft) o shaft parecia
furar o volante. As formas de seleção/colisão cobrem pé e rotor em repouso: **8×8×10 px** em todas as faces, com
10 px no eixo de montagem. A rotação pode ultrapassar a envoltória de repouso; o mecanismo permanece dentro da
célula de bloco.

Os indicadores X/Z continuam nos quatro lados do pé, x 5..11, y 0..1, sobre a ranhura pintada abaixo do lábio.

## 14. Ficha do inline gyroscope

Fonte: `blockbench/inline_gyroscope/inline_gyroscope.bbmodel`; fluxo em `blockbench/inline_gyroscope/README.md`.
Linha **A — carretel aberto**, escolhida pelo usuário em 2026-11-29. A referência é um shaft vertical (eixo Y),
com a face negativa em y 0. O blockstate orienta o conjunto nos eixos X e Z; as duas longarinas ficam na parte
inferior quando o eixo está em Z.

| Peça | Cubos | Medidas (eixo Y) |
| --- | --- | --- |
| Placas de mancal | 16 | x/z 1..15, y 0..2 e 14..16, oito peças por placa; perfil unificado (borda externa escura + bisel interno claro + rebites nos 4 cantos), furo 5..11 e bucha chanfrada de latão na face externa |
| Longarinas | 2 | 2×2 px em x 1..3 e 13..15, z 1..3, y 2..14, mesmo perfil espelhado de 2 px das colunas do gyroscope (sem rebites alternados) |
| Aro | 4 | Externo 3..13, chanfro de 2 px, largura de 1 px, **4 px de altura** (y 6..10), latão usinado contínuo sem faixa escura (sincronizado ao shaft + pós-imagens coaxiais acima de `64 RPM`) |
| Contrapesos | 4 | Colunas de latão 1×4×1 px nos degraus do chanfro (x/z 4..5 e 11..12), fechando o aro num octógono |
| Raios | 4 | 2 px de largura, 1 px de comprimento e 2 px de altura, y 7..9 |
| Cubo | 1 | Ferro, x/z 5..11, y 6..10, com faces de bucha em latão (topo e base pintados); mais largo que o shaft para evitar faces coplanares |

Revamp de 2026-12-09: o rotor ganhou massa de latão (aro mais alto, contrapesos, raios mais grossos e buchas no
cubo) para pesar mais que a carcaça de ferro. O orçamento do rotor do inline sobe para **13 cubos**
(`GyroscopeResourcesTest`), exceção aprovada para esta variante; a varredura e a altura (y 6..10) não mudaram.

O shaft do Create mantém a seção 4×4 e o comprimento normal: dois meios-shafts encontram-se no centro e
atravessam o cubo. O rotor fica centrado em (8,8,8), sem deslocamento na exportação (`ROTOR_DROP = 0`) nem
no item. O aro usa a mesma linguagem de quatro segmentos chanfrados do mini.

A varredura radial máxima é √34 ≈ 5,831 px. As longarinas começam a √50 ≈ 7,071 px do eixo, deixando
**1,240 px** de folga durante o giro completo. As placas têm pelo menos 4 px de afastamento axial do rotor.
Não há compensação de inclinação relativa à carcaça no inline.

A seleção e a colisão medem **14×14 px de seção e 16 px ao longo do shaft**, orientadas com cada blockstate.
As faixas X/Z ficam nas quatro bordas laterais de ambas as placas, y 0..1 e 15..16. São exportadas para um
partial próprio: não usam as faixas do gyroscope normal, que ficam no limite de um bloco inteiro.

## 15. Ficha do slab gyroscope

Fonte `blockbench/gyroscope_slab/gyroscope_slab.bbmodel`. Fluxo em `blockbench/gyroscope_slab/README.md`.
A linha **B — carcaça blindada** ocupa **16×8×16 px**, com cantos rebitados e quatro janelas de inspeção.
O modelo está em mount `DOWN` e a carcaça gira 180° sobre X no teto.

| Peça | Cubos | Medidas (mount DOWN) |
| --- | --- | --- |
| Cantos rebitados | 4 | Seção 4×4 px, y 0..8, perfil unificado (borda externa escura + bisel interno nas janelas + chapa modulada + rebites nos cantos) |
| Soleiras e bordas do poço | 8 | Seção 2×2 px, y 0..2 e 6..8, perfil de 2 px unificado ao `gyroscope`, deixando janelas de 8×4 px |
| Fundo e encaixe | 6 | y 0..1, furo x/z 5..11 e anel de latão chanfrado voltado ao mount |
| Aro e raios | 8 | Aro externo de 8×8 px, chanfros em degrau de 2 px, y 5..7, latão contínuo sem faixa escura (`1,5×` + pós-imagens acima de `64 RPM`); raios de 2 px de altura |
| Contrapesos | 4 | Colunas de latão 1×2×1 px nos degraus do chanfro (x/z 5..6 e 10..11), fechando o octógono |
| Cubo | 1 | Ferro, x/z 6..10, y 4..8, com buchas de latão no topo e na base, centro (8, 6, 8) |

Review de design de 2026-12-10: o rotor recebeu a massa da seção 3 (contrapesos e buchas). O aro **continua com
2 px de altura e 8 px de largura**: com 4 px de altura a varredura seria √24 e, com 10 px de largura, √35, e as
duas passam do limite de 1 px até os cantos rebitados (√32) e a borda do poço. Os contrapesos ficam a √19, dentro
da varredura atual.

O meio-shaft do Create tem 4 px de comprimento e conserva a seção 4×4. O rotor exporta em torno de (8, 8, 8)
com `ROTOR_DROP = -2`. `GyroscopePose` desloca o rotor e o pivô 2 px em direção ao mount. A varredura esférica
é √21 ≈ 4,583 px e o canto mais próximo está a √32 ≈ 5,657 px, deixando **1,074 px** de folga. O rotor pode
passar pela abertura do poço durante a inclinação. A seleção e a colisão acompanham o envelope de meia laje.

As faixas X/Z ficam no centro das quatro soleiras, entre y 1 e 2, 0,01 px sobre as ranhuras.

## 16. Ficha do gyro controller

Fonte `blockbench/gyro_controller/gyro_controller.bbmodel`. Fluxo em `blockbench/gyro_controller/README.md`.
Linha **A — swashplate**, escolhida pelo usuário em 2026-12-09 entre três protótipos
(`research/gyro-controller-prototypes.html`). O bloco é **uma unidade de comando**, não um estabilizador: não tem
rotor de gyro, frente de computador nem mostrador. É quase cheio (**16×16×16 px** com os pinos de canto), orientado
em `HORIZONTAL_FACING` (frente padrão em `north`) e sem shaft.

| Peça | Cubos | Medidas (frente NORTH) |
| --- | --- | --- |
| Carcaça | 1 | `16×10×16 px`, y 0..10. Laterais moduladas alinhadas ao `create:industrial_iron_block`: perímetro externo escuro-médio simétrico (`3`/`4`, `2`/`3` na base), aro superior chanfrado, junta rebaixada, 4 rebites estruturais por face (sem pilha dupla no aro) e três venezianas com profundidade. O topo é o piso do poço com fendas escuras `4×1` sob as bielas e quatro rebites no pé do mastro |
| Borda e cantos | 8 | Borda de 2 px, y 10..13, perímetro escuro externo + chanfro interno claro modulado com rebites em pares no topo, paredes internas em sombra; quatro cantos `2×3×2` |
| Pinos de canto | 4 | `2×3×2`, y 13..16, faces externas espelhadas (`post_nw/ne/sw/se`) dando continuidade direta ao contorno escuro externo e ao chanfro interno claro. Fecham a silhueta do bloco e a caixa do modelo assado |
| Mastro | 1 | Ferro `2×3×2` em x/z 7..9, y 10..13 |
| Prato (partial `swashplate`) | 4 | Octógono de latão usinado contínuo `8×1×8`, y 13..14, chanfro de 1 px (sem marca escura `bb`); olhais acesos sobre as bielas e cubo de ferro `2×1×2` em y 14..15 |
| Biela (partial `pushrod`) | 1 | Latão `2×5×1` em x 7..9, z 4..5, y 8..13; 3 px ficam acima do piso em repouso. O renderer desenha a mesma biela nos quatro lados |

O pivô do prato é (8, 13,5, 8) px (`GyroControllerRenderer.PIVOT_*` ↔ `PIVOT` no exportador). O prato e a biela são
partials em posição de mundo; o `base` assado é só a parte fixa, e o modelo de item (`item`) junta tudo em repouso.
O renderer converte o ângulo alvo do grid (X/Z) para os eixos do modelo conforme o `facing`
(`GyroControllerRenderer.modelAngles`), **reduz a inclinação na escala `VISUAL_SCALE` (±45° de alvo viram ±12°)**,
aproxima o ângulo com suavização e sobe ou desce cada biela tanto quanto a borda do prato acima dela
(`pushrodLift`). O prato gira a 90°/s só quando o controller está ativo numa nave.

Folgas na inclinação visual máxima (±12° em cada eixo) com o prato em qualquer ângulo de giro: o prato varre até
5 px do eixo, contra a parede interna da borda a 6 px; desce no máximo até y ≈ 11,5, acima do piso em y 10; e não
passa de y 16. O teste `controllerSwashplateClearsTheWellAtEveryTiltAndTurn` confere isso. As bielas sobem ou descem
no máximo ≈ 0,75 px e continuam visíveis acima do piso. A paleta usa só industrial iron, vazio, rebites e latão,
sem vermelho, e o latão fica só no que se mexe (prato e bielas). O outline e a colisão continuam o cubo completo.

## 17. Telas e HUD

As telas do mod (Gyro Controller e configuração de cada gyro) seguem o mesmo nível de acabamento das telas do Fly by
Instruments, com identidade própria em **ferro industrial**, escolhida em 2026-12-09. O tema é `GyroTheme`
(R-Ui Lib 0.14), e o painel é `GyroHudPanel`, desenhado dentro de um `UiScreen` da R-Ui Lib.

- **Painel:** placa de grafite quase opaca (`#262629`) numa moldura de ferro com bisel aceso em cima e à esquerda
  (`#757171`/`#676161`) e sombreado embaixo e à direita, com **rebites** nos cantos livres (cabeça `#989797`). Faixa de
  acento de 2 px à esquerda, na cor do estado.
- **Latão só no que gira:** o rotor da placa de título, os títulos de seção, a opção escolhida e o polegar da barra
  de rolagem. Ferro é tudo o que fica parado.
- **Placa de título:** faixa de ferro mais clara fechada por régua de latão, com o **rotor** num poço escuro antes do
  título. O rotor gira na velocidade da frota (gyro: escala de potência; controller: estabilidade, só quando ativo),
  fica parado e cinza sem energia e toma a cor do estado em aviso ou erro. Título à esquerda com sombra, metadado
  apagado à direita; logo abaixo, a linha `»` com o que importa agora.
- **Seções:** divisor da R-Ui Lib com 4 px livres acima e abaixo, título curto em maiúsculas em latão e 2 px extras
  abaixo do título. A tooltip de seção só responde sobre o título.
- **Linhas:** rótulo apagado à esquerda, valor à direita cortado com reticências; valor que acabou de mudar acende em
  âmbar e esmaece. Linha clicável ganha fundo de ferro e um fio de latão à esquerda no hover.
- **Controles:** teclas de ferro com bisel, contorno de latão no hover; a tecla escolhida fica afundada com rótulo em
  latão. Listas usam o radio da R-Ui Lib; números usam o stepper `‹ valor ›`, que responde à roda do mouse mesmo
  quando a tela rola.
- **Cores com função:** verde (`#8CC084`) quando a frota segura, latão claro para atenção, redstone (`#E5534B`) para
  falha. Nada de ícones decorativos nem texto de ajuda permanente: dica só em tooltip.
- **Redstone Links (página própria):** a lista de canais não aparece na tela principal. Ali só há uma seção curta
  com o resumo (`n de 12` links ligados) e uma tecla de ferro que abre a página; a página tem a tecla `‹ Voltar`.
  Cada canal é uma linha de radio da R-Ui Lib (nome à esquerda, `passo / potência, n ligado(s)` à direita) e abre
  como sanfona, um por vez. O canal aberto mostra duas linhas com o **`RedstoneLinkFrequencySlots` da R-Ui Lib**
  (slots de 20 px à direita, potência recebida em latão antes deles, apagada em zero), o inventário do jogador
  (`InventoryGrid`) sempre visível logo abaixo, o stepper do passo e as linhas `Variação`, `Alcance` e `Saída agora`.
  O item vai para o slot por arraste, clique no item e no slot, ou arraste do JEI; o clique direito esvazia. Toda tela
  que escolher frequência de Redstone Link usa esse componente, nunca slots próprios.
- **Exceção de cor:** os dois slots de frequência mantêm o vermelho e o azul do componente, que são os do Redstone
  Link do Create e distinguem a 1ª da 2ª frequência. Escolhida em 2026-12-10. Fora deles, os valores seguem só em
  ferro e latão.
- **Rolagem:** painel mais alto que a tela rola pela roda, pelas setas/PgUp/PgDn ou pela barra de 2 px com polegar de
  latão.

## 18. Ficha do electric gyroscope

Fonte: `blockbench/electric_gyroscope/electric_gyroscope.bbmodel`; fluxo em `blockbench/electric_gyroscope/README.md`.
Linha **A — treliça aberta + motor embobinado**, escolhida em 2026-12-14. Ocupa **16×16×16 px**, monta em `DOWN` ou
`UP`, não tem shaft externo do Create e opera por Forge Energy com buffer interno (mínimo 10× o consumo máximo/t; não
mantém carga ao quebrar).

| Peça | Cubos | Medidas (mount DOWN) |
| --- | --- | --- |
| Vigas da base | 4 | Perímetro de 2 px unificado ao `gyroscope` (externo escuro-médio `3`/`4`/`5`, `2`/`3` na base + chanfro interno claro modulado `8`/`9`, rebites só nos cantos), y 0..3, com ranhura de redstone (`electric_gyroscope_indicator.png`, `REDSTONE_OFF` no item) em x 5..11 (y 1..2) e moldura escura de LED 2×1 em x 12..14 (y 1..2) nas quatro faces |
| Piso e terminal FE | 1 | `stator_floor`, x/z 2..14, y 0..1; face inferior fechada com placa de cobre, anel cerâmico e pino de latão |
| Motor embobinado | 3 | Tambor de cobre `motor_drum` (x/z 5..11, y 1..4) com enrolamentos pintados, flanqueado por dois jugos de ferro rebitados (`motor_yoke_west/east`, x 4..5 e 11..12, z 6..10, y 1..4) |
| Colar e eixo interno | 2 | `motor_collar` (x/z 6..10, y 4..5, topo de latão) e `spindle_low` (aço 2×2 em x/z 7..9, y 5..8) |
| Colunas e quadro do topo | 8 | 4 colunas 2×2 espelhadas (y 3..14, degradação suave `8→7→6`, sem escadinha) com colares isoladores cerâmicos no topo/base, barramento interno de cobre contínuo e quadro superior 2 px unificado (y 14..16) |
| Rotor de latão | 13 | Aro octogonal externo 4..12, y 8..12 em latão usinado contínuo sem faixa escura `bb`, com faixa de indução em cobre no cubo (`6..10`), multiplicador visual `1,5×` e pós-imagens douradas acima de `64 RPM`; centro (8, 10, 8), `ROTOR_DROP = 2` |
| LED emissivo (`led.json`) | 4 | Planos 2×1 a 0,01 px sobre a moldura de cada lado da base; fullbright verde piscante (ativo), âmbar rápido (brownout) ou escuro (desligado) |

A varredura esférica do rotor é √24 ≈ 4,899 px em torno de (8, 10, 8). O ponto fixo externo mais próximo é o topo do
tambor do motor em y 4 (a 6,00 px do pivô), garantindo **1,101 px** de folga esférica completa em todos os mounts.

## 19. Ficha do passive gyroscope

Fonte: `blockbench/passive_gyroscope/passive_gyroscope.bbmodel`; fluxo em `blockbench/passive_gyroscope/README.md`.
Linha **A — volante de inércia em berço duplo**, escolhida em 2026-12-14. Ocupa **16×16×16 px**, monta em `DOWN` ou
`UP`, não usa energia (nem SU nem FE) e contribui exclusivamente para amortecimento (termo D e amortecimento de yaw).

| Peça | Cubos | Medidas (mount DOWN) |
| --- | --- | --- |
| Vigas da base e piso maciço | 5 | Perímetro de 2 px unificado ao `gyroscope` (y 0..3) com ranhuras de redstone limpas (`passive_gyroscope_indicator.png`, `REDSTONE_OFF` no item) e chapa inferior fechada rebitada `base_floor` (x/z 2..14, y 0..2), sem furo de shaft |
| Mancais duplos e eixo interno | 4 | `bearing_bot` (x/z 6..10, y 2..3), `spindle_low` (7..9, y 3..6), `spindle_top` (7..9, y 10..13) e `bearing_top` (x/z 6..10, y 13..14), ambos com buchas de latão |
| Colunas, quadro e ponte superior | 9 | 4 colunas 2×2 espelhadas suaves (y 3..14), quadro superior unificado (y 14..16, rebites só nos cantos) e ponte central `top_bridge` (x 6..10, z 2..14, y 14..16) que segura o mancal superior |
| Volante de inércia | 13 | Aro pesado de ferro fundido modulado (4..12, y 6..10) com contrapesos, raios e buchas em latão usinado limpo (giro suave a `40 RPM`, multiplicador `1,0×`, sem motion blur); centro (8, 8, 8), `ROTOR_DROP = 0` |

Paleta 100% industrial iron + latão (sem cobre, sem cerâmica, sem emissivos). A varredura esférica é √24 ≈ 4,899 px;
as faces externas mais próximas são `base_floor` (y 2) e `top_bridge` (y 14), ambas a 6,00 px do centro, deixando
**1,101 px** de folga esférica completa.

## 20. Ficha do mini battery gyroscope

Fonte: `blockbench/mini_battery_gyroscope/mini_battery_gyroscope.bbmodel`; fluxo em
`blockbench/mini_battery_gyroscope/README.md`. Linha **A — célula vertical + mini motor**, escolhida em 2026-12-14.
Ocupa **8×12×8 px** no chão (6 faces de montagem, sem shaft), armazena FE para 15 minutos em carga máxima default
(90 000 FE a 5 FE/t), drena somente numa nave ativa e preserva a carga no item ao quebrar.

| Peça | Cubos | Medidas (mount DOWN) |
| --- | --- | --- |
| Bateria FE (3 camadas) | 3 | `bat_base` (4..12, y 0..1, ferro com cantos escuro-médios, pad de carga de cobre embaixo e ranhura de redstone limpa `mini_battery_gyroscope_indicator.png`, `REDSTONE_OFF` no item), `bat_cell` (4..12, y 1..3, célula de cobre com cantos de ferro e moldura escura 6×1 em y 2..3), `bat_cap` (4..12, y 3..4, tampa com borda chanfrada modulada `898988` e anel cerâmico) |
| Mini motor e eixo interno | 2 | `mini_motor` (x/z 6..10, y 4..6, enrolamento de cobre com tampo de latão) e `spindle_low` (aço 2×2 em x/z 7..9, y 6..8) |
| Rotor de latão | 13 | Rotor pesado contínuo sem faixa escura `bb`, com faixa de indução em cobre no cubo (4..12, y 8..12, centro (8, 10, 8), `ROTOR_DROP = 2`, multiplicador `1,5×` + pós-imagens acima de `64 RPM`); gira junto com o mount (`GyroscopePose.rotorRest`) |
| Barra emissiva (`battery_segment.json`) | 1 | Segmento 1×1 replicado em 6 posições por face (4 faces) em fullbright: verde (> 55%), âmbar (21–55%), vermelho (<= 20%, piscando <= 15%) e escuro quando vazio |

A varredura esférica do rotor é √24 ≈ 4,899 px em torno de (8, 10, 8). A face externa mais próxima é `bat_cap` (y 4),
a 6,00 px do centro, mantendo **1,101 px** de folga em qualquer face. Colisão e seleção medem **8×8×12 px** ao longo
do eixo de montagem.
