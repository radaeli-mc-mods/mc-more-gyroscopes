# Guia visual — Create: More Gyroscopes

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
| Mini | **A — cardan de oficina** | Chapa com pé de mancal, montantes laterais, anel de cardan preso por pinos de latão, rotor dentro do anel. | A fazer |
| Slab | **B — carcaça blindada** | Caixa de industrial iron com rebites nos cantos e o rotor num poço aberto em cima. Janela de inspeção nas laterais mostra o shaft subindo até o rotor. | A fazer |
| Inline | — | Linha ainda não definida. Proponha opções antes de modelar. | A definir |

Quando precisar de uma linha nova, apresente **3 opções** em isométrico com medidas em pixels de bloco, cada uma
com prós, contras e como resolve os princípios 2 e 3, e deixe o usuário escolher antes de modelar.

## 3. Vocabulário formal

- **Viga de industrial iron:** seção de 2 px (base de 3 px de altura quando carrega a faixa de redstone), com
  aresta clara em cima, rebites nas pontas e aresta escura embaixo.
- **Coluna de viga (girder):** 2×2 px, borda esquerda clara e uma fileira de rebites a cada 3 px, como o
  `girder_pole` do Create.
- **Colar de mancal:** carcaça de ferro em volta do shaft, com **só a face de cima em latão** (a bucha). Um colar
  inteiro de latão concorre com o rotor e parece um segundo rotor.
- **Encaixe do shaft:** furo com 1 px de folga em volta do shaft de 4×4 (furo x 5..11 para o shaft x 6..10), com
  o interior escuro e um anel de latão na face de montagem, visível por baixo.
- **Rotor de latão:** aro chanfrado (cantos em degrau de 2 px, para parecer octogonal girando), raios e um cubo de
  ferro. Tem uma **marca de balanceamento** escura num só lado, para o giro ser legível de cima e de lado.
- **Faixa de redstone:** a entrada X/Z. Fica sobre uma ranhura escura pintada na peça da base.

## 4. Materiais e paleta

A paleta é o `PALETTE` de `blockbench/_tools/bbtools.mjs`. As chaves abaixo são as dos mapas de pixel.

| Família | Chaves (escuro → claro) | HEX | Uso |
| --- | --- | --- | --- |
| Vazio | `0` | `#222227` | Interior de furos e ranhuras |
| Industrial iron | `1`–`9` | `#2B2B2E #353438 #3F3E42 #444444 #494848 #4F4F4F #595858 #676161 #757171` | Tudo que é estrutura fixa. É a rampa do `industrial_iron_block` do Create. |
| Rebite | `R` / `r` | `#989797` / `#8D8B8B` | Cabeça de rebite: acesa (em cima/à esquerda) e de baixo |
| Latão | `a`–`h` | `#592424 #724731 #9E6947 #BF8E55 #CEA05A #E4B763 #F7CB6C #FFEB8C` | Peças de precisão: rotor, buchas, pinos, anel do encaixe |

**Cor com função:**
- **Ferro:** estrutura que não gira.
- **Latão:** o que gira ou guia o giro.
- **Vermelho:** só a faixa de redstone, tingida em runtime (de `REDSTONE_OFF` a `REDSTONE_ON`). Nunca pinte
  vermelho em outra peça: na prática, até o latão mais escuro (`a`) lê como redstone numa marca pequena. Por isso a
  marca de balanceamento usa `b`.
- **Escuro:** furos, ranhuras e o interior do encaixe.

Ficam fora da paleta: cores saturadas, prata fria como material dominante e texturas com ruído.

## 5. Geometria

- **Densidade:** 1 texel = 1 unidade, coordenadas inteiras e cuboides sem rotação. O exportador falha se alguma
  dessas regras quebrar.
- **Sem faces coplanares nem escondidas:** omita a face que encosta em outro cubo. Faces no limite do bloco levam
  `cullface`, que o exportador adiciona com `cull: true`.
- **Faces compostas:** a pintura é feita por face da montagem inteira (topo da base, face do shaft, laterais da
  moldura, aro do rotor), e cada cubo usa o pedaço que cobre. Assim vigas, colares e aros leem como peças contínuas.
- **Orçamento:** cerca de 20 cubos para a parte fixa e 10 para o rotor, no máximo. O normal tem 20 + 9.
- **Folga do rotor:** o rotor fica em cardan, ou seja, se mantém nivelado enquanto a nave inclina. Calcule o raio de
  varredura (o canto mais distante do eixo) e mantenha **pelo menos 1 px** até as estruturas fixas. No normal, a
  varredura é de ≈ 7,2 px e os cantos internos das colunas ficam a 8,5 px do eixo. O rotor gira em torno do próprio
  centro (`GyroscopePose.compensationPivot`).
- **Montagem de referência:** modele para mount `DOWN` (face do shaft em y 0). O blockstate gira o modelo para `UP`.

## 6. Conexão com o shaft (princípio 3)

- **O eixo é o shaft do Create.** O renderer sempre desenha o meio-shaft do Create (`AllPartialModels.SHAFT_HALF`,
  4×4 em x 6..10, z 6..10) da face de montagem até o centro do bloco, inclusive no item
  (`GyroscopePose.visibleShafts`). Não modele um eixo falso: deixe esse shaft à vista e leve o cubo do rotor até
  ele (no normal, o cubo começa em y 8).
- **Nunca cubra o shaft com geometria coplanar.** Furos e colares têm 1 px de folga para o shaft girar sem cortar
  e sem z-fighting.
- **A face de montagem mostra o encaixe**: um anel de latão em volta do furo, visível quando se olha a junção por
  baixo ou de lado.
- As variantes compactas (slab e mini) hoje escondem o shaft (`visibleShafts` vazio). Ao modelar essas variantes,
  a conexão ainda precisa ser legível: pela janela de inspeção no slab e pelo pé de mancal no mini. Ajuste
  `visibleShafts` se for o caso.

## 7. Pintura

- **Mapas de caracteres** com as chaves da paleta e `.` onde não há geometria. Nada de ruído procedural.
- **Luz de cima e da esquerda:** a aresta de cima e a da esquerda são as mais claras, a de baixo e a da direita as
  mais escuras.
- **Rebites** (`R` em cima, `r` embaixo) onde as peças se apoiam: pontas de vigas, topo das colunas, carcaça.
- **Sem antialiasing, sem texto, sem gradientes longos.** Use de 7 a 20 cores por textura de 16×16.
- **Texturas do mod:** `textures/block/<bloco>_<parte>.png` em 32×32. O normal usa `gyroscope_caps` (tampas de
  cima e de baixo), `gyroscope_sides` e `gyroscope_rotor`.

## 8. Contratos com o código

| O quê | Onde | Regra |
| --- | --- | --- |
| Posição do rotor | `ROTOR_DROP` em `blockbench/<bloco>/export-assets.mjs` ↔ `GyroscopePose.rotorOffset` | O rotor fica no `.bbmodel` na posição de mundo. O exportador desce o rotor, e o offset devolve exatamente a mesma distância. Mude os dois juntos e o teste de `GyroscopeVariantTest`. |
| Pivô da inclinação | `GyroscopePose.compensationPivot` | Centro do próprio rotor, nos dois backends (vanilla e Flywheel). |
| Item | `GyroscopeItemRenderer` | Mostra o rotor onde o bloco colocado mostra, usando `rotorOffset`, sem offset próprio. |
| Colisão e outline | `GyroscopeBlock` / blocos das variantes | Seguem a forma visível. O normal é um bloco inteiro, porque a gaiola ocupa o bloco. |
| Limites do modelo | `ClientSmokeCheck` | A caixa do modelo assado tem que ser igual à colisão de cada estado. |
| Texturas | `GyroscopeResourcesTest` | Só ids `minecraft:` ou `create_more_gyroscopes:`, e todo PNG referenciado existe. Nunca use `create:`. |
| Faixa de redstone | `models/block/<bloco>/indicator.json` (gerado pelo exportador) | Plano de 0,01 px sobre a ranhura pintada. O renderer desenha duas vezes (Z e X) e tinge pelo sinal. |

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

As medidas são em pixels de bloco, para mount `DOWN`.

| Peça | Cubos | Medidas |
| --- | --- | --- |
| Vigas da base | 4 | Perímetro de 2 px de largura, y 0..3, com ranhura de redstone em x 5..11, y 1..2 nas quatro faces |
| Travessas | 4 | 2×2 px, y 0..2, ligando a base ao colar |
| Colar de mancal | 4 | x/z 4..12 com furo 5..11, y 0..4, topo de latão |
| Colunas | 4 | 2×2 px nos cantos, y 3..14 |
| Quadro do topo | 4 | Perímetro de 2 px, y 14..16, com rebites sobre as colunas |
| Aro do rotor | 4 | Externo 2..14 com chanfro de 2 px, 2 px de largura, y 9..12, marca de balanceamento no lado norte |
| Raios | 4 | 2 px de largura, 1 px de altura, y 10..11 |
| Cubo do rotor | 1 | x/z 6..10, y 8..13, apoiado no meio-shaft (que termina em y 8) |

A fonte é `blockbench/gyroscope/gyroscope.bbmodel`. Os detalhes do fluxo estão em `blockbench/gyroscope/README.md`.
