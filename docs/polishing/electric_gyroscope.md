# Relatório de polimento visual — Giroscópio Elétrico (`electric_gyroscope`)

## Estado inicial e diagnóstico

- **Bloco:** `create_more_gyroscopes:electric_gyroscope` (cubo completo `16×16×16 px`, `DOWN`/`UP`, `ROTOR_DROP = 2`, alimentado por FE sem eixo cinético).
- **Problemas encontrados em comparação ao padrão consolidado no `gyroscope` (commit `1547dac`) e ao `create:industrial_iron_block`:**
  1. **Colunas verticais pontilhadas ("escadinha"):** as 4 colunas de canto alternavam pixels claros/escuros ao longo de toda a altura, quebrando a continuidade com a moldura do `gyroscope` e do `industrial_iron_block`.
  2. **Bordas da base e do anel superior chapadas/invertidas:** faltava o perímetro externo escuro-médio de `1 px` (`3`/`4`/`5`, `2`/`3` na base) combinado ao chanfro interno claro modulado (`8`/`9`) e rebites exclusivos nos cantos estruturais.
  3. **Faixa escura `bb` no rotor de latão + leitura em alta RPM:** a marca escura no aro criava efeito visual estranho girando em 256 RPM, e o rotor não usava o multiplicador visual `1,5×` nem as pós-imagens douradas translúcidas acima de `64 RPM`.
  4. **Indicador de redstone com ruído de concreto e ausente no item:** `indicator.json` usava `minecraft:block/white_concrete` sem `cullface` e o item não exibia `REDSTONE_OFF`.

## Prévia `electric-prev01` (`create_more_gyroscopes:new_electric_gyroscope`)

Implementada em bloco duplicado isolado (`new_electric_gyroscope`) para comparação lado a lado no jogo sem alterar `electric_gyroscope`:

- **Gaiola unificada de 2 px + identidade elétrica preservada:** perímetro externo escuro-médio (`3`/`4`/`5`, `2`/`3` na base) + chanfro interno claro modulado (`8`/`9` nos anéis horizontais; colunas espelhadas com degradação vertical contínua `8→7→6`), rebites só nos cantos, colares isoladores cerâmicos no topo e base das colunas e barramento interno de cobre contínuo.
- **Motor bobinado 3D + placa FE inferior:** tambor de bobinas em cobre com jugos de estator em ferro fundido (`motor_drum`, `motor_yoke_west/east`), anel cerâmico e placa de terminal FE em cobre/cerâmica na face inferior.
- **Rotor de latão contínuo com faixa de indução em cobre:** 13 cubos (`8×8×4`, varredura `√24 ≈ 4,899 px`, folga `≥ 1 px` em `DOWN` e `UP`), sem faixa escura `bb`, com multiplicador visual `1,5×` e pós-imagens douradas translúcidas acima de `64 RPM`.
- **Indicador limpo + LED emissivo + item:** `new_electric_gyroscope_indicator.png` chanfrado com `cullface` apenas nas faces externas, LED emissivo (`new_electric_gyroscope/led.json`) e item renderizado com `REDSTONE_OFF`.

![Comparação electric-prev01 no jogo: electric_gyroscope original (esq.) | industrial_iron_block (centro) | new_electric_gyroscope (dir.)](../../runs/gyroscope-review/electric-prev01/electric-compare-front.png)

[Galeria electric-prev01](../../runs/gyroscope-review/electric-prev01/index.html) · [Vista inferior (placa FE + rotor)](../../runs/gyroscope-review/electric-prev01/electric-compare-below.png) · [Itens (hotbar)](../../runs/gyroscope-review/electric-prev01/remaining-compare-items.png)

**Validação (`electric-prev01`):**
- Previews offline (`new-electric-vs-old.png`, `new-electric-beside-industrial-iron.png`) revisados após exportação mecânica (0 erros).
- `.\gradlew.bat build` verde (`test` incluindo `assertGimballedClearance(NEW_ELECTRIC, 13, √24)` + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); FE capability, LED ativo, sinal redstone Z e capturas conferidos.

## Promoção definitiva (`electric_gyroscope`)

- Aprovada pelo usuário e promovida integralmente para `create_more_gyroscopes:electric_gyroscope` (`blockbench/electric_gyroscope/`, `models/block/electric_gyroscope/*`, `textures/block/electric_gyroscope_*.png`, `GyroscopePose`, `PoweredGyroRenderer`, `GyroscopeItemRenderer` e §18 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_electric_gyroscope`.
