# Relatório de polimento visual — Giroscópio Meia-Laje (`gyroscope_slab`)

## Estado inicial e diagnóstico

- **Bloco:** `create_more_gyroscopes:gyroscope_slab` (linha B — carcaça blindada `16×8×16 px`, `DOWN`/`UP`, `ROTOR_DROP = -2`).
- **Problemas encontrados em comparação ao padrão consolidado no `gyroscope` (commit `1547dac`) e ao `create:industrial_iron_block`:**
  1. **Bordas externas invertidas e chapas chapadas:** o topo (`well rim`) e as faces laterais começavam com pixels claros (`9`/`8`) no perímetro externo e chapas uniformes de `5`/`6` nos cantos `4×8`, destoando do perímetro escuro + chanfro interno claro do `industrial_iron_block` e do `gyroscope`.
  2. **Faixa escura `bb` no aro de latão:** a marca de balanceamento escura no topo e no flanco norte do rotor causava leitura estranha em rotação e contrastava com o aro de latão contínuo do `gyroscope`.
  3. **Indicador de redstone com ruído de concreto e ausente no item:** `indicator.json` usava `minecraft:block/white_concrete` sem `cullface` e o item exibia a ranhura preta vazia em vez de `REDSTONE_OFF`.
  4. **Leitura de velocidade em alta RPM:** sem multiplicador visual `1,5×` nem pós-imagens translúcidas acima de `64 RPM`.

## Prévia `slab-prev01` (`create_more_gyroscopes:new_gyroscope_slab`)

Implementada em bloco duplicado isolado (`new_gyroscope_slab`) para comparação lado a lado no jogo sem alterar `gyroscope_slab`:

- **Moldura unificada de 2 px:** perímetro externo escuro-médio (`3`/`4`/`5`, `2`/`3` na base) + chanfro interno claro modulado (`8`/`9` no topo do poço e lábio das janelas; `8→7→6` nas ombreiras das 4 janelas de inspeção `8×4`), rebites (`R`/`r`) apenas nos 4 cantos estruturais e modulação contida de ferro fundido nos pilares `4×8`.
- **Encaixe inferior de latão chanfrado:** placa de montagem (`y = 0`) com anel de latão usinado ao redor do furo `5..11`, igual ao `gyroscope`.
- **Rotor de latão contínuo + percepção de velocidade:** 13 cubos (`8×8×2`, varredura `√21 ≈ 4,583 px`, folga `1,074 px ≥ 1 px` em `DOWN` e `UP`), sem faixa escura, com multiplicador visual `1,5×` e pós-imagens douradas translúcidas acima de `64 RPM`.
- **Indicador limpo e item:** `new_gyroscope_slab_indicator.png` com faces externas `cullface`, renderizado em `REDSTONE_OFF` no item (`display.gui` idêntico ao original).

![Comparação slab-prev01 no jogo: gyroscope_slab original (esq.) | industrial_iron_block (centro) | new_gyroscope_slab + gyroscope promovido (dir.)](../../runs/gyroscope-review/slab-prev01/slab-compare-front.png)

[Galeria slab-prev01](../../runs/gyroscope-review/slab-prev01/index.html) · [Topo (256 RPM)](../../runs/gyroscope-review/slab-prev01/slab-compare-top.png) · [Teto UP](../../runs/gyroscope-review/slab-prev01/slab-compare-up.png) · [Itens](../../runs/gyroscope-review/slab-prev01/items.png)

**Validação (`slab-prev01`):**
- Previews offline (`new-slab-vs-old.png`, `new-slab-beside-industrial-iron.png`) revisados após exportação mecânica (0 erros).
- `.\gradlew.bat build` verde (`test` incluindo `assertGimballedClearance(NEW_SLAB, 13, √21)` + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); capturas conferidas em chão, topo, teto e inventário.

## Promoção definitiva (`gyroscope_slab`)

- Aprovada pelo usuário e promovida integralmente para `create_more_gyroscopes:gyroscope_slab` (`blockbench/gyroscope_slab/`, `models/block/gyroscope_slab/*`, `textures/block/gyroscope_slab_*.png`, `GyroscopePose`, `GyroscopeRenderer`, `GyroscopeItemRenderer` e §15 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_gyroscope_slab`.

