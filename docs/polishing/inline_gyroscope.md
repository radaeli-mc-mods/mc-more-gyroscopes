# Relatório de polimento visual — Giroscópio em Linha (`inline_gyroscope`)

## Estado inicial e diagnóstico

- **Bloco:** `create_more_gyroscopes:inline_gyroscope` (linha A — carretel aberto `14×14×16 px`, eixos `X`/`Y`/`Z`, `ROTOR_DROP = 0`).
- **Problemas encontrados em comparação ao padrão consolidado no `gyroscope` (commit `1547dac`) e ao `create:industrial_iron_block`:**
  1. **Longarinas com padrão repetido de rebites alternados:** `rail_outer` repetia faixas claras/escuras `R` a cada 3 px nas duas longarinas `2×12×2`, exatamente o padrão rejeitado no `gyroscope`.
  2. **Flanges com borda clara invertida e chapas uniformes:** `outer_flange` tinha contorno claro `9`/`8` e miolo `7` chapado, destoando do perímetro escuro + bisel interno claro do `industrial_iron_block` e do `gyroscope`.
  3. **Faixa escura `bb` no volante de latão e flanco chapado:** a marca de balanceamento escura quebrava a continuidade do volante de latão em rotação.
  4. **Indicador com ruído de concreto, faces internas extras e ausente no item:** `indicator.json` usava `minecraft:block/white_concrete` com dupla face em cada tira e o item não renderizava `REDSTONE_OFF`.
  5. **Leitura de velocidade em alta RPM:** sem pós-imagens translúcidas ao longo do eixo do shaft acima de `64 RPM`.

## Prévia `inline-prev01` (`create_more_gyroscopes:new_inline_gyroscope`)

Implementada em bloco duplicado isolado (`new_inline_gyroscope`) para comparação lado a lado no jogo sem alterar `inline_gyroscope`:

- **Longarinas `2×12×2` espelhadas no padrão de 2 px:** substituído o padrão alternado de rebites pelo perfil unificado das colunas do `gyroscope` (`railOuterL`/`R` com borda externa `3`/`4` sem emenda nos cantos + bisel interno claro modulado `8→7→6`).
- **Flanges `14×14` padronizadas:** borda externa escura-média (`3`/`4`/`5`) + chanfro interno claro modulado (`8`/`7`/`8`) + rebites apenas nos 4 cantos estruturais + chapa modulada de ferro industrial + bucha chanfrada de latão ao redor do furo `6×6`.
- **Volante de latão contínuo + rastro coaxial:** 13 cubos (`10×10×4`, varredura radial `√34 ≈ 5,831 px`, folga `√50 − √34 ≈ 1,240 px ≥ 1 px`), sem faixa escura, mantendo sincronia mecânica com o shaft (`shaftRadians`) e adicionando pós-imagens douradas translúcidas ao redor do eixo `X`/`Y`/`Z` acima de `64 RPM`.
- **Indicadores de flange limpos e item:** `new_inline_gyroscope_indicator.png` com faces apenas externas (`z = 0,99` e `15,01`), renderizado em `REDSTONE_OFF` no item.

![Comparação inline-prev01 no jogo: inline_gyroscope original (esq.) | industrial_iron_block (centro) | new_inline_gyroscope (dir.)](../../runs/gyroscope-review/inline-prev01/inline-compare-front.png)

[Galeria inline-prev01](../../runs/gyroscope-review/inline-prev01/index.html) · [Vertical eixo Y (256 RPM)](../../runs/gyroscope-review/inline-prev01/inline-compare-vertical.png) · [Itens](../../runs/gyroscope-review/inline-prev01/items.png)

**Validação (`inline-prev01`):**
- Previews offline (`new-inline-vs-old.png`, `new-inline-beside-industrial-iron.png`) revisados após exportação mecânica (0 erros).
- `.\gradlew.bat build` verde (`test` incluindo `inlineSpoolHasClearanceForItsFullShaftDrivenSweep` para `new_inline_gyroscope` + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); capturas conferidas em eixo `Z`, eixo `Y` e inventário.

## Promoção definitiva (`inline_gyroscope`)

- Aprovada pelo usuário e promovida integralmente para `create_more_gyroscopes:inline_gyroscope` (`blockbench/inline_gyroscope/`, `models/block/inline_gyroscope/*`, `textures/block/inline_gyroscope_*.png`, `GyroscopeRenderer`, `GyroscopeItemRenderer` e §14 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_inline_gyroscope`.

