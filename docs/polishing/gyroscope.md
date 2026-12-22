# Giroscópio (Gyroscope) · plano de polimento visual

**Diagnóstico inicial (`diag01`, somente leitura sobre o código e os assets do mod)** na revisão `4698a91` (`0.4.1-beta.1`), cobrindo `create_more_gyroscopes:gyroscope` (`GyroVariant.STANDARD`, linha de design **C — treliça aberta**). Como unidade de referência `1.0×` da família, as decisões de acabamento deste bloco vão ditar o padrão visual das demais variantes (`gyroscope_slab`, `inline_gyroscope`, `mini_gyroscope`, `electric_gyroscope`, `passive_gyroscope`, `mini_battery_gyroscope` e `gyro_controller`).

O que já funciona bem: a gaiola aberta de `16×16×16 px` deixa o mecanismo legível de todos os ângulos, a conexão viva com `AllPartialModels.SHAFT_HALF` (`4×4 px` exposto acima do colar) lê com ou sem shaft externo, e a higiene técnica de paleta/UV (`138` faces em `1:1` texel/unidade, `0` erros de UV, `12`/`13`/`15` cores da `PALETTE`) está limpa. Os principais pontos de atenção são: (1) o clipping matemático do rotor em inclinação de cardan somado ao pivô assimétrico entre `DOWN` e `UP`; (2) o rotor ainda anterior à regra de massa fechada do guia §3 (2026-12-10); (3) a emenda de iluminação/rebites nas colunas e a pintura chapada das vigas de ferro em comparação ao `industrial_iron_block` do Create; (4) o risco de flicker da faixa de redstone a `±0,01 px` e sua ausência no item; e (5) a falta de uma bancada dedicada no `SmokeWorld` para vistas aproximadas e ciclo de movimento.

- **ID original:** `create_more_gyroscopes:gyroscope` (`GyroVariant.STANDARD`; `en_us`: *Gyroscope*, `pt_br`: *Giroscópio*)
- **Revisão:** `4698a91` (working tree limpo; última alteração do modelo em `94a3897` / `749fafe`)
- **Estados e uso:** `FACING` ∈ `{down, up}`, cubo completo `16×16×16 px` (outline e colisão), acoplado por shaft do Create (`256 RPM` de referência) em conveses e casas de máquinas (distância típica `1,5–6` blocos)
- **Cadeia de origem/exportação/render:** `blockbench/gyroscope/gyroscope.bbmodel` (`29` cubos: `20` fixos + `9` rotor, UV `32×32`) → `blockbench/gyroscope/export-assets.mjs` (`ROTOR_DROP = 2`) → `blockstates/gyroscope.json`, `models/block/gyroscope/{base,flywheel,indicator}.json`, `models/item/gyroscope.json`, `textures/block/gyroscope_{caps,sides,rotor}.png` (`32×32`; `12`, `13` e `15` cores da `PALETTE`) → `GyroscopeBlock`, `GyroscopePose`, `GyroscopeRenderer`, `GyroscopeVisual` e `GyroscopeItemRenderer`

## Comparação no jogo

Captura reutilizada da sessão `client-smoke` de `2026-12-21 15:41` na mesma revisão `4698a91` (sem alterações locais): `Gyroscope` em `FACING=down` (extrema esquerda) e `FACING=up` (segundo da esquerda), montados sobre `Creative Motor` do Create a `256 RPM` e sinal de redstone desligado, ao lado do `Slab Gyroscope`, a cerca de `4,6` blocos de distância (`1600×900`, `flywheel:indirect`, `visualization: true`, `guiScale: 3`, luz do dia fixa em `6000`). O item aparece no slot 1 da hotbar em [itens.png](../../runs/gyroscope-review/diag01/itens.png).

Reprodução do smoke atual: `.\gradlew.bat runClient -PclientSmokeTest`

![Gyroscope DOWN (esquerda) e UP (segundo) no jogo em client-smoke a 256 RPM, ao lado do Slab Gyroscope](../../runs/gyroscope-review/diag01/principal.png)

Comparação com 3 referências instaladas:

1. **Create `industrial_iron_block` + `girder_pole`** (`reference/create-textures/`): fornece a rampa de industrial iron (`#2B2B2E`–`#757171`), modulação sutil de chapa e o ritmo de rebites em postes `2×2`. Nossa gaiola combina em matiz e valor ao lado do bloco ([offline-ao-lado-ferro.png](../../runs/gyroscope-review/diag01/offline-ao-lado-ferro.png)), mas faixas uniformes de pixel (`9999...`, `8888...`, `5555...`) deixam as vigas mais chapadas que o `industrial_iron_block`, e `column_outer` sem espelhamento quebra a simetria de brilho e rebites nos cantos das colunas.
2. **Create `flywheel` + `shaft_half`** (`reference/create-textures/flywheel.png`, `reference/create-models/shaft_half.json`): fornece o latão quente do vinho ao amarelo pálido, o aro contínuo com peso visual e o shaft de andesito `4×4`. Nosso `SHAFT_HALF` vivo exposto por `4 px` (`y 4..8`) através do furo `6×6` do colar lê com clareza com ou sem shaft externo ([offline-conectado.png](../../runs/gyroscope-review/diag01/offline-conectado.png), [offline-inferior.png](../../runs/gyroscope-review/diag01/offline-inferior.png)); já o aro do rotor se quebra visualmente em quatro barras soltas nos cantos chanfrados ([offline-topo.png](../../runs/gyroscope-review/diag01/offline-topo.png), [offline-girando.png](../../runs/gyroscope-review/diag01/offline-girando.png)) e usa faixas horizontais chapadas em `rim_side`.
3. **Create Aeronautics `gyroscopic_propeller_bearing` e Simulated `swivel_bearing`** (`build/local-mod-dependencies/aeronautics/*.jar`): referência de hardware aeronáutico (`10–15` elementos fixos, carcaças escuras de ferro com colares/buchas de latão). Nosso colar de mancal (carcaça de ferro + bucha superior de latão + anel inferior de latão no encaixe) conversa bem com essas peças e cabe no orçamento de `20` cubos fixos.

## Evidências e limites do diagnóstico original em `4698a91`

[Galeria local](../../runs/gyroscope-review/diag01/index.html) · [No jogo (DOWN/UP)](../../runs/gyroscope-review/diag01/principal.png) · [Inventário/Item](../../runs/gyroscope-review/diag01/itens.png) · [Offline topo](../../runs/gyroscope-review/diag01/offline-topo.png) · [Offline inferior](../../runs/gyroscope-review/diag01/offline-inferior.png) · [Offline girando](../../runs/gyroscope-review/diag01/offline-girando.png) · [Offline vs Industrial Iron](../../runs/gyroscope-review/diag01/offline-ao-lado-ferro.png)

- **Sessão e ambiente:** Minecraft `1.21.1`, NeoForge `21.1.236`, Create `6.0.10`, Create Aeronautics `1.3.2`, Sable `2.0.5`, Flywheel `flywheel:indirect` (`visualization: true`), `1600×900`, `guiScale: 3`, meio-dia fixo (`time = 6000`), captura em `2026-12-21 15:41` ([resumo do smoke](../../runs/gyroscope-review/diag01/smoke-summary.json)).
- **Arquivos locais fora do Git:** `runs/gyroscope-review/diag01/` fica fora do controle de versão (ignorado por `runs/` no `.gitignore`). Os arquivos `offline-*.png` são **prévias offline sem iluminação** geradas por `blockbench/gyroscope/render-preview.mjs` (sem AO nem sombreamento direcional do Minecraft) e servem apenas como apoio geométrico/de pintura.
- **Limitações e verificações pendentes:** `SmokeWorld.java` não possui bancada dedicada para o `gyroscope` (ao contrário de `mini`, `inline`, `slab`, `gyro_controller` e M3). Faltam capturas no jogo de perto (frente, perfis, topo e face inferior sem shaft conectado), comparação lado a lado no jogo com `create:industrial_iron_block` e `create:flywheel`, sinais de redstone ativos (`REDSTONE_ON` em X e Z) encostados em blocos vizinhos, outline de seleção (`selecao.png`), item em 1ª/3ª pessoa e no chão, e vídeo de ciclo em movimento/inclinação (`ciclo.mp4`) a `30°–45°` em `DOWN` e `UP` (Flywheel e fallback vanilla).

**Preservar** a linha de design **C — treliça aberta** (`16×16×16 px`, seleção e colisão de cubo completo), o `AllPartialModels.SHAFT_HALF` vivo (`y 0..8`, `4 px` visíveis acima do colar) com furo `6×6` (`x/z 5..11`) e anel inferior de latão, a semântica funcional de cor (ferro estático, latão móvel/guia, vermelho exclusivo da faixa de redstone em runtime, marca de balanceamento escura em `b`), densidade `1:1` texel/unidade, cuboides inteiros sem rotação e zero assets do Create copiados.

## 1 · Corrigir clipping do rotor em inclinação de cardan e alinhar o pivô em DOWN e UP — prioridade alta

**Evidência** — Defeito provado matematicamente em `models/block/gyroscope/flywheel.json`, `GyroscopePose.java`, `GyroscopeRenderer.java`, `GyroscopeVisual.java` e `GyroscopeResourcesTest.java`. No modelo exportado, `flywheel.json` ocupa `[2,6,2]..[14,11,14]` (centro geométrico `(8, 8.5, 8)`), enquanto Flywheel e vanilla giram em torno de `(8, 8, 8)` + `rotorOffset` (`+2 px` em `DOWN` → `(8, 10, 8)`; `-3 px` em `UP` → `(8, 5, 8)`), deslocando o pivô em `0,5 px` e quebrando a simetria entre `DOWN` e `UP`. Além disso, o raio de varredura esférica real em 3D em torno de `(8, 8, 8)` é `√56 ≈ 7,483 px` (e não o raio 2D horizontal `≈ 7,2 px` citado em `docs/visual-design-guide.md` §5/§12):
- Em `DOWN` (pivô `y = 10`): `collar_*` fica a `6,708 px` (folga `-0,775 px`) e `top_*` a `7,211 px` (folga `-0,272 px`). Na simulação de inclinação, `rotor_rim_*` atravessa `top_west`/`top_east` a `45°` (alcançando `y = 16,51 px`, já saindo do bloco a `40°`) e invade `collar_*` a `60°` (`y = 17,24 px`).
- Em `UP` (pivô `y = 5`): `top_*` (quadro inferior em `y 0..2`) fica a `6,708 px` (folga `-0,775 px`) e `collar_*` a `7,616 px` (`+0,133 px`, abaixo da regra de `1 px`). Na simulação de inclinação, o rotor invade `top_north` já a partir de **`25°`** (dentro da inclinação de `30°` do smoke e da faixa de `±45°` do `GyroController`) e sai do bloco (`y = -0,40 px`) a `40°`.
- `GyroscopeResourcesTest.compactRotorsHaveOnePixelOfClearanceFromEveryFixedPartOnEveryMount()` valida todas as outras variantes em cardan, mas omite `GyroVariant.STANDARD`.

- [ ] Em conjunto com o item #2, recentralizar e redimensionar o rotor para centro inteiro `(8, 8, 8)` em `flywheel.json` após `ROTOR_DROP` com offsets simétricos em `DOWN`/`UP` (`±2/16`), garantir folga esférica `≥ 1 px` até todos os cubos fixos e permanência dentro de `[0, 16]` na inclinação, incluir `GyroVariant.STANDARD` em `GyroscopeResourcesTest` e atualizar `docs/visual-design-guide.md` §5/§12.
- **Aceite** — `GyroscopeResourcesTest` passa com folga esférica `≥ 1 px` para `STANDARD` em `DOWN` e `UP`; no jogo em nave inclinada (`30°` e `45°`, `DOWN` e `UP`, Flywheel e fallback vanilla), o rotor gira sem atravessar vigas ou colar, sem sair do bloco e mantendo o cubo apoiado exatamente no `SHAFT_HALF` (`y = 8`).

## 2 · Atualizar o rotor para o padrão de massa fechada da família (guia §3) — prioridade alta

**Evidência** — Defeito visual reproduzido em [principal.png](../../runs/gyroscope-review/diag01/principal.png), [offline-topo.png](../../runs/gyroscope-review/diag01/offline-topo.png) e [offline-girando.png](../../runs/gyroscope-review/diag01/offline-girando.png), em desacordo direto com `docs/visual-design-guide.md` §3 (*Massa do rotor*, revisão de 2026-12-10). Os quatro segmentos de aro (`rotor_rim_*`) se tocam apenas por arestas de largura zero sem contrapesos nos chanfros, os raios têm apenas `1 px` de altura (`y 10..11`) em vez de `2 px`, e `rotor_hub` tem tampas de ferro sem buchas de latão — ao contrário de `mini`, `slab`, `inline`, `electric`, `passive` e `mini_battery`.

- [ ] Em conjunto com o item #1, atualizar o rotor em `blockbench/gyroscope/gyroscope.bbmodel` para um octógono pesado fechado de `13` cubos (4 barras de aro + 4 contrapesos de canto + 4 raios de `2 px` de altura + cubo de ferro com buchas de latão no topo/base e marca de balanceamento clara em `b` no lado norte), seguindo a opção dimensional escolhida em *Decisões em aberto*.
- **Aceite** — Parado e girando a `1,5` e `4` blocos (perspectiva e topo), o rotor lê como um volante contínuo e pesado de latão com marca de balanceamento nítida, alinhado à seção 3 do guia, preservando a visibilidade do shaft e a folga do item #1.

## 3 · Corrigir emenda de iluminação/rebites nas colunas e enriquecer a pintura do ferro industrial — prioridade média

**Evidência** — Defeito de UV/pintura reproduzido em [offline-principal.png](../../runs/gyroscope-review/diag01/offline-principal.png), [offline-perfil-baixo.png](../../runs/gyroscope-review/diag01/offline-perfil-baixo.png) e [offline-ao-lado-ferro.png](../../runs/gyroscope-review/diag01/offline-ao-lado-ferro.png) (fonte: `blockbench/gyroscope/create-base-model.mjs` linhas 88 e 187–190). A textura `column_outer` é aplicada sem espelhamento nas duas faces externas de cada coluna `2×11×2`, deixando a borda clara e os rebites no canto externo de uma face e na borda interna da face adjacente. Além disso, `base_outer`, `top_outer`, `roof` e `bottom` usam faixas uniformes (`9999...`, `8888...`, `5555...` e anel de latão chapado em `'c'` na base inferior), parecendo mais lisos que o `industrial_iron_block` ao lado. Como `electric_gyroscope` e `passive_gyroscope` herdaram essa mesma gaiola, o ajuste aqui define o padrão da família.

- [ ] Orientar/espelhar as UVs das faces externas das colunas para alinhar o bisel claro e os rebites de forma simétrica nos quatro cantos verticais; adicionar modulação discreta em clusters (dentro da `PALETTE`, sem ruído procedural) às vigas de ferro e bisel/contraste ao anel de latão do encaixe inferior (`bottom`) em `gyroscope.bbmodel`.
- **Aceite** — Os quatro cantos de coluna exibem bisel contínuo e rebites simétricos em perspectiva e perfis cardinais; ao lado de `create:industrial_iron_block` no jogo a `~1,5` e `~4` blocos, a gaiola lê como o mesmo material e o anel inferior lê como colar usinado.

## 4 · Revisar projeção (±0,01 px) e consistência da faixa de redstone no bloco e no item — prioridade média

**Evidência** — Risco derivado de código e inconsistência na apresentação de item (`export-assets.mjs` linhas 24–27, `models/block/gyroscope/indicator.json`, `GyroscopeItemRenderer.java` linhas 47–60, [itens.png](../../runs/gyroscope-review/diag01/itens.png)). `indicator.json` projeta `0,01 px` para fora de `[0, 16]` em `z = -0.01..0.01` e `15.99..16.01` com `6` faces sem `cullface` usando `minecraft:block/white_concrete` tingida (`#560101` → `#CD0000`), com risco de vazamento/z-fighting quando encostado em blocos sólidos (enquanto a própria base tem `cullface`). Além disso, `GyroscopeItemRenderer` não desenha `indicator.json` no item (deixando a ranhura vazia no slot 1 de `itens.png`), diferente dos blocos M3 que exibem seus indicadores no item.

- [ ] Verificar no jogo (via #6) com `industrial_iron_block` e `redstone_block` adjacentes em sinal `0` e `15` se a projeção `±0,01 px` gera flicker/vazamento; se confirmado (ou para padronizar), ajustar geometria/culling/textura da faixa e aplicar a política definida para o item em toda a família cinética.
- **Aceite** — Encostado em blocos sólidos e de redstone em sinal `0` e `15` (X e Z), a faixa aparece nítida nos lados livres e sem vazamento/flicker nas faces ocluídas, e o item segue a convenção escolhida para a família.

## 5 · Melhorar leitura lateral do aro do rotor em giro (preferência estética) — prioridade baixa

**Evidência** — Observação estética em [offline-perfil-baixo.png](../../runs/gyroscope-review/diag01/offline-perfil-baixo.png) e `gyroscope_rotor.png`. `rim_side` usa três faixas horizontais uniformes (`effffffffffe`, `deeeeeeeeeed`, `bccccccccccb`); em ângulos rasos, quando a marca norte `b` passa para o lado oposto, a leitura de giro depende apenas dos degraus octogonais da silhueta.

- [ ] Após fechar #1 e #2, aplicar modulação circunferencial contida de latão na face lateral do aro (inspirada no `flywheel` do Create, sem ruído), mantendo a marca assimétrica `b` única e sem confundir com redstone.
- **Aceite** — Em perfil raso (`pitch ~8°`) e a `~4` blocos em movimento, o giro permanece legível nos `360°` sem cintilação de pixel nem confusão com redstone.

## 6 · Montar bancada de captura in-game dedicada para o Gyroscope (e ciclo de cardan) — prioridade de verificação

**Evidência** — Lacuna de verificação em `src/clientSmoke/java/com/radaeli/createmoregyroscopes/client/SmokeWorld.java`. Todas as demais variantes têm bancada dedicada no smoke, mas o `gyroscope` aparece apenas a média distância em `standard-and-slab.png` e em `itens.png`. (Registro menor de drift documental: `blockbench/gyroscope/README.md` linha 7 ainda afirma *"slab line B (armoured housing) is not done yet"*.)

- [ ] Adicionar uma bancada isolada de diagnóstico para o `gyroscope` (shaft conectado, encaixe inferior sem shaft, `DOWN` e `UP`, redstone X/Z ativa com `industrial_iron_block` e `create:flywheel` ao lado, outline de seleção, item em 1ª/3ª pessoa e ciclo em nave inclinada a `30°` e `45°` em `DOWN` e `UP`, comparando Flywheel e fallback) gerando `runs/gyroscope-review/diag02/` (ou `prev01/` após seleção de mudanças).
- **Aceite** — Galeria local com capturas completas em resolução nativa e `ciclo.mp4` silencioso cobrindo todos os estados visuais antes e depois das edições.

## Execução futura

1. Resolver as decisões em aberto abaixo antes de editar `.bbmodel` ou código.
2. Opcionalmente capturar a bancada/ciclo de linha de base (#6) para registrar `DOWN`/`UP` antes da edição.
3. Implementar **#1 + #2** primeiro (geometria do rotor, pivô simétrico e `GyroscopeResourcesTest`), depois **#3** (UVs das colunas e pintura do ferro), **#4** (faixa de redstone/item) e **#5** (acabamento lateral do aro).
4. Atualizar `docs/visual-design-guide.md` (§3, §5, §7, §12) e `blockbench/gyroscope/README.md`, rodar `node blockbench/gyroscope/export-assets.mjs`, `node blockbench/gyroscope/render-preview.mjs`, `.\gradlew.bat build` e `.\gradlew.bat runClient -PclientSmokeTest` + conferência visual de #6.
5. Propagar o padrão aprovado de gaiola, colunas, rotor e redstone para os outros 7 blocos em rodadas seguintes.

## Decisões em aberto

1. **Dimensão do rotor fechado (#1 + #2)** — opções verificadas matematicamente dentro da gaiola `16×16×16`:
   - **Opção A (recomendada se o padrão precisar parecer mais robusto que Mini/Electric sem alterar o colar):** Aro `8×8×4` com chanfro de `1 px` (`x/z 4..12`, `y 8..12`, contrapesos nos 4 cantos, centro exato `(8, 10, 8)`, `ROTOR_DROP = 2`) — `sweep = √29 ≈ 5,385 px`, folga esférica `≥ 1,323 px` até o colar `y 0..4`, `1,826 px` até o quadro do topo, `3,100 px` até as colunas e `+0,615 px` dentro do bloco mesmo a `90°`; cubo `y 8..12` apoia direto no `SHAFT_HALF` (`y 0..8`) com offsets simétricos (`±2/16`) em `DOWN` e `UP`.
   - **Opção B (uniformidade máxima com `electric`/`passive`/`mini`):** Aro `8×8×4` com chanfro de `2 px` (`x/z 4..12`, `y 8..12`, `ROTOR_DROP = 2`) — `sweep = √24 ≈ 4,899 px`, folga `≥ 1,809 px`, geometria idêntica ao rotor do `electric_gyroscope` e `passive_gyroscope` (risco: pode parecer ligeiramente pequeno dentro da gaiola `16×16` aberta sem motor abaixo).
   - **Opção C (aro maior `10×10`, diferenciando o `1.0×` em diâmetro):** Aro `10×10×3` com chanfro de `2 px`, pivô `y = 9,5` e colar reduzido para `y 0..3` — `sweep = √36,25 ≈ 6,021 px`, folga `≥ 1,138 px` em todas as peças e `+0,479 px` dentro do bloco, porém exige reduzir o colar (`4 → 3 px`) e usar centro meio-pixel em Y (`9,5`). *(Nota: `10×10×4` em `y 8..12` com colar `y 0..3` tem `sweep = √38 ≈ 6,164 px` e passa `≥ 1,047 px` nas vigas/colar, mas ultrapassa o topo do bloco em `0,164 px` acima de `~68°` de inclinação.)*
2. **Propagação da pintura de vigas/colunas (#3):** Confirmar se o padrão de colunas espelhadas e modulação sutil de chapa de ferro do `gyroscope` deve ser herdado por `electric_gyroscope` e `passive_gyroscope` nas rodadas seguintes (atualizando `docs/visual-design-guide.md` §3/§7).
3. **Faixa de redstone no item (#4):** Definir se o item no inventário/mão deve renderizar `indicator.json` em `REDSTONE_OFF` (alinhando com os blocos M3 que mostram seus indicadores) ou manter apenas a ranhura vazia como hoje.

## Resultado da prévia

### Rodada prev01 — prévia isolada `new_gyroscope` (#1–#6)

**Decisões aplicadas:** 1 = **Opção A** (`8×8×4` chanfro `1 px`, centro `(8, 10, 8)`, `ROTOR_DROP = 2`, offsets simétricos `±2/16` em `DOWN`/`UP`); 2 = **Sim** (novo padrão de colunas/vigas estabelecido para a família); 3 = **Renderizar como `REDSTONE_OFF` no item**.

Para preservar o `create_more_gyroscopes:gyroscope` original intacto para comparação lado a lado no jogo, todas as mudanças foram implementadas na prévia isolada `create_more_gyroscopes:new_gyroscope` (`GyroVariant.NEW_STANDARD`, fonte em `blockbench/new_gyroscope/new_gyroscope.bbmodel`).

![Comparação no jogo (frente, 256 RPM, Z=15): industrial_iron_block + gyroscope original (esquerda) vs industrial_iron_block + new_gyroscope + create:flywheel (direita)](../../runs/gyroscope-review/prev01/standard-compare-front.png)

[Galeria prev01](../../runs/gyroscope-review/prev01/index.html) · [Topo](../../runs/gyroscope-review/prev01/standard-compare-top.png) · [Perfil raso](../../runs/gyroscope-review/prev01/standard-compare-low.png) · [Teto UP](../../runs/gyroscope-review/prev01/standard-compare-up.png) · [Inferior sem shaft](../../runs/gyroscope-review/prev01/standard-compare-below.png) · [Distância ~4 blocos](../../runs/gyroscope-review/prev01/standard-compare-distance.png) · [Hotbar/Itens](../../runs/gyroscope-review/prev01/items.png)

**Resultado por critério na prévia `new_gyroscope`:**
- **#1 (pivô simétrico e folga esférica ≥ 1 px):** **Atendido em geometria e poses estáticas (`DOWN`/`UP`).** `GyroscopeResourcesTest` valida `sweep = √29 ≈ 5,385 px` e folga esférica `≥ 1,323 px` até todas as partes fixas em `DOWN` e `UP`; em [standard-compare-up.png](../../runs/gyroscope-review/prev01/standard-compare-up.png), o rotor em `y = 6` apoia no `SHAFT_HALF` com folga nítida até o quadro inferior. *Pendente de verificação dinâmica:* captura em vídeo (`ciclo.mp4`) de nave inclinada a `30°`/`45°` em `DOWN` e `UP` (Flywheel e fallback vanilla).
- **#2 (rotor de massa fechada, 13 cubos):** **Atendido.** Em [standard-compare-top.png](../../runs/gyroscope-review/prev01/standard-compare-top.png) e [standard-compare-distance.png](../../runs/gyroscope-review/prev01/standard-compare-distance.png), o aro fechado com contrapesos de canto, raios de `2 px` e cubo com buchas de latão lê como volante único e sólido.
- **#3 (colunas espelhadas, pintura industrial iron e anel inferior chanfrado):** **Atendido.** Em [standard-compare-front.png](../../runs/gyroscope-review/prev01/standard-compare-front.png), [standard-compare-low.png](../../runs/gyroscope-review/prev01/standard-compare-low.png) e [standard-compare-below.png](../../runs/gyroscope-review/prev01/standard-compare-below.png), os quatro cantos das colunas mostram bisel contínuo e rebites simétricos, as vigas combinam com o `create:industrial_iron_block` adjacente e o anel inferior do encaixe mostra chanfro usinado.
- **#4 (faixa de redstone e item):** **Atendido.** `new_gyroscope_indicator.png` + `indicator.json` (apenas faces externas com `cullface`) exibe sinal `Z = 15` nítido e sem vazamento junto ao `industrial_iron_block` ([standard-compare-front.png](../../runs/gyroscope-review/prev01/standard-compare-front.png)), e o slot 2 de [items.png](../../runs/gyroscope-review/prev01/items.png) renderiza a faixa em `REDSTONE_OFF`.
- **#5 (leitura lateral do aro em giro):** **Atendido.** A modulação circunferencial no flanco e a marca vertical `b` mantêm a leitura de giro nítida em [standard-compare-low.png](../../runs/gyroscope-review/prev01/standard-compare-low.png), sem confusão com redstone.
- **#6 (bancada dedicada no jogo):** **Parcialmente atendido.** `SmokeWorld.buildStandardComparisonWorkshop` gerou as `6` vistas comparativas lado a lado (`256 RPM`, `DOWN`/`UP`, inferior sem shaft, `Z = 15`, ao lado de `industrial_iron_block` e `create:flywheel`); permanecem pendentes vídeo `ciclo.mp4` em inclinação de cardan, outline de seleção (`selecao.png`), item em 1ª/3ª pessoa e promoção de `new_gyroscope` para `gyroscope` após aprovação final no jogo pelo usuário (junto à atualização do `docs/visual-design-guide.md`).

### Validação e limites
- **Testes automatizados (`.\gradlew.bat build`):** verde (`test` + `verifyModJar`), validando `NEW_STANDARD` em `GyroscopeResourcesTest` (folga esférica `≥ 1 px` em `DOWN`/`UP`), `GyroscopeVariantTest` e `WrenchInteractionTest`.
- **Smoke no jogo (`.\gradlew.bat runClient -PclientSmokeTest`):** verde (`flywheel:indirect`, `visualization: true`, `1600×900`, `guiScale: 3`), todas as verificações aprovadas em [resumo do smoke](../../runs/gyroscope-review/prev01/smoke-summary.json).
- **Nota:** os checkboxes `#1–#6` acima permanecem em aberto até a decisão de promoção da prévia `new_gyroscope` para o bloco definitivo `gyroscope` e eventual checagem de inclinação em vídeo.

### Rodada prev02 — remoção da faixa escura no aro e impressão de velocidade

**Ajustes solicitados pelo usuário sobre a prévia `new_gyroscope`:**
1. **Remoção da faixa escura no aro:** removida a marca escura `b`/`bb` em `rim_top` e `rim_mark` (`rotor_rim_north` agora usa `rim_outer` contínuo como os demais lados) e clareada a borda inferior de `rim_outer` em `blockbench/new_gyroscope/create-base-model.mjs`. *(Nota: na promoção definitiva e nas próximas variantes, esta decisão substitui a regra antiga de marca de balanceamento escura no aro em `docs/visual-design-guide.md` §3.)*
2. **Impressão de velocidade vista de cima:** adicionado `GyroscopePose.visualSpinMultiplier(NEW_STANDARD) = 1.5F` (`384 RPM` visuais a `256 RPM`, mantendo `38,4°/quadro` a `60 FPS` abaixo do limite estroboscópico de `45°`) e `GyroscopeRenderer.renderMotionBlurTrails` renderizando `2` pós-imagens translúcidas douradas (`-16°` e `-32°` atrás do sentido de giro, escalando de `64` a `256 RPM`) em `RenderType.translucent()`.

![Comparação prev02 no topo a 256 RPM: gyroscope original (esquerda) vs new_gyroscope sem faixa escura e com rastro de velocidade (direita)](../../runs/gyroscope-review/prev02/standard-compare-top.png)

[Galeria prev02](../../runs/gyroscope-review/prev02/index.html) · [Frente](../../runs/gyroscope-review/prev02/standard-compare-front.png) · [Perfil raso](../../runs/gyroscope-review/prev02/standard-compare-low.png) · [Teto UP](../../runs/gyroscope-review/prev02/standard-compare-up.png) · [Distância ~4 blocos](../../runs/gyroscope-review/prev02/standard-compare-distance.png)

**Resultado e validação (`prev02`):**
- `.\gradlew.bat build` verde (`test` + `verifyModJar`, incluindo asserção de `visualSpinMultiplier` em `GyroscopeVariantTest`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); [standard-compare-top.png](../../runs/gyroscope-review/prev02/standard-compare-top.png), [standard-compare-front.png](../../runs/gyroscope-review/prev02/standard-compare-front.png), [standard-compare-low.png](../../runs/gyroscope-review/prev02/standard-compare-low.png) e [standard-compare-up.png](../../runs/gyroscope-review/prev02/standard-compare-up.png) confirmam o aro de latão contínuo sem faixa escura e o rastro translúcido limpo, sem z-fighting nem artefatos.

### Rodada prev03 — suavização das colunas em degradê uniforme e atualização do guia visual

**Ajuste solicitado pelo usuário:**
- Substituído o padrão alternado de rebites/faixas claras e escuras nas quatro colunas `2×11×2` de `blockbench/new_gyroscope/create-base-model.mjs` por um degradê vertical suave e contínuo (`7→6→5→4→3`), aplicado de forma idêntica nos quatro lados de todas as colunas (`column_nw`, `column_ne`, `column_sw`, `column_se`), mantendo os rebites (`R`/`r`) apenas nas juntas das molduras.
- Atualizado o guia oficial [`docs/visual-design-guide.md`](../visual-design-guide.md) (§3 e §7) para formalizar tanto o novo padrão de **coluna de viga (`2×2`) em degradê vertical uniforme nos quatro lados** quanto o **rotor de latão contínuo sem faixa escura**, garantindo aplicação automática nas próximas variantes.

![Comparação prev03 no jogo: gyroscope original (esquerda) vs new_gyroscope com colunas em degradê suave nos quatro lados (direita)](../../runs/gyroscope-review/prev03/standard-compare-front.png)

[Galeria prev03](../../runs/gyroscope-review/prev03/index.html) · [Perfil raso](../../runs/gyroscope-review/prev03/standard-compare-low.png) · [Teto UP](../../runs/gyroscope-review/prev03/standard-compare-up.png) · [Topo](../../runs/gyroscope-review/prev03/standard-compare-top.png) · [Distância ~4 blocos](../../runs/gyroscope-review/prev03/standard-compare-distance.png)

**Resultado e validação (`prev03`):**
- `.\gradlew.bat build` verde (`test` + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); [standard-compare-front.png](../../runs/gyroscope-review/prev03/standard-compare-front.png), [standard-compare-low.png](../../runs/gyroscope-review/prev03/standard-compare-low.png), [standard-compare-up.png](../../runs/gyroscope-review/prev03/standard-compare-up.png) e [standard-compare-distance.png](../../runs/gyroscope-review/prev03/standard-compare-distance.png) confirmam colunas suaves, contínuas e sem padrão alternado nos quatro lados.

### Rodada prev04 — padronização unificada das barras verticais e horizontais

**Mudanças aplicadas sobre `prev03` (atendendo ao feedback de que as colunas ficaram flat e destoantes das vigas horizontais):**
- Padronizadas todas as 12 barras da gaiola (`top_*`, `base_*`, `column_*`) e as molduras `roof` e `base_top` em `blockbench/new_gyroscope/create-base-model.mjs` sob o mesmo perfil de moldura de 2 px inspirado no `create:industrial_iron_block`: **1 px de borda externa escura** (`3`/`4`/`5`, descendo para `2`/`3` no pé da base) percorrendo o perímetro do bloco sem costuras, e **1 px de chanfro interno claro modulado** (`8`/`9` nas vigas horizontais; `8→7→6` com modulação sutil nas colunas verticais via pares espelhados `colOuterL`/`colOuterR` e `colInnerL`/`colInnerR`).
- Mantidos os rebites (`R`/`r`) exclusivamente nos 4 cantos estruturais das juntas (`(1,14)`, `(14,14)`, `(1,1)`, `(14,1)`), eliminando tanto o padrão alternado da `prev01`/`prev02` quanto o aspecto flat da `prev03`.
- Atualizado o guia oficial [`docs/visual-design-guide.md`](../visual-design-guide.md) (§3 e §7) e [`blockbench/gyroscope/README.md`](../../blockbench/gyroscope/README.md) (promovido a partir da prévia) para fixar o perfil unificado de 2 px (borda externa escura + chanfro interno claro modulado) como padrão automático para as próximas variantes.

![Comparação prev04 no jogo: gyroscope original (esquerda) vs new_gyroscope com barras verticais e horizontais padronizadas no perfil de 2 px (direita)](../../runs/gyroscope-review/prev04/standard-compare-front.png)

[Galeria prev04](../../runs/gyroscope-review/prev04/index.html) · [Perfil raso](../../runs/gyroscope-review/prev04/standard-compare-low.png) · [Teto UP](../../runs/gyroscope-review/prev04/standard-compare-up.png) · [Topo](../../runs/gyroscope-review/prev04/standard-compare-top.png) · [Inferior](../../runs/gyroscope-review/prev04/standard-compare-below.png) · [Distância ~4 blocos](../../runs/gyroscope-review/prev04/standard-compare-distance.png)

**Resultado e validação (`prev04`):**
- Previews offline (`new-gyroscope.png`, `new-gyroscope-low.png`, `new-gyroscope-beside-industrial-iron.png`, `new-gyroscope-vs-old.png`) revisados após exportação mecânica via `export-assets.mjs` (0 erros).
- `.\gradlew.bat build` verde (`test` + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); [standard-compare-front.png](../../runs/gyroscope-review/prev04/standard-compare-front.png), [standard-compare-low.png](../../runs/gyroscope-review/prev04/standard-compare-low.png), [standard-compare-up.png](../../runs/gyroscope-review/prev04/standard-compare-up.png), [standard-compare-top.png](../../runs/gyroscope-review/prev04/standard-compare-top.png) e [standard-compare-distance.png](../../runs/gyroscope-review/prev04/standard-compare-distance.png) confirmam moldura contínua e coesa entre colunas, vigas e `create:industrial_iron_block`, mantendo o bloco original `create_more_gyroscopes:gyroscope` intocado para comparação lado a lado.

### Promoção definitiva (`gyroscope`)

- Aprovada a rodada `prev04` pelo usuário e promovida integralmente para `create_more_gyroscopes:gyroscope` (`blockbench/gyroscope/`, `models/block/gyroscope/{base,rotor,indicator}.json`, `textures/block/gyroscope_{caps,sides,rotor,indicator}.png`, `GyroscopePose`, `GyroscopeRenderer`, `GyroscopeItemRenderer` e §12 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_gyroscope` e o antigo `models/block/gyroscope/flywheel.json`.
- Validado após promoção com `.\gradlew.bat build` e `.\gradlew.bat runClient -PclientSmokeTest` verdes.





