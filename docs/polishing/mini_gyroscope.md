# Relatório de polimento visual — Mini Giroscópio (`mini_gyroscope`)

## Estado inicial e diagnóstico

- **Bloco:** `create_more_gyroscopes:mini_gyroscope` (linha A revisada — rotor aberto compacto `8×10×8 px`, 6 faces, `ROTOR_DROP = 0`).
- **Problemas encontrados em comparação ao padrão consolidado no `gyroscope` (commit `1547dac`) e ao `create:industrial_iron_block`:**
  1. **Pé de mancal com cantos brancos duros e lateral chapada:** `foot_outer` colocava `R`/`r` brilhantes na quina extrema do pé (`0` e `7`) sobre uma faixa única `777777`, destoando do perímetro externo escuro + chanfro interno claro do restante da família.
  2. **Face inferior sem chanfro de latão:** `foot_bottom` usava anel de latão chapado (`c`/`b`) em vez da bucha chanfrada do `gyroscope`.
  3. **Faixa escura `bb` no rotor de latão e flanco liso:** a marca escura cortava o topo e o flanco norte do rotor de 8 px.
  4. **Indicador com ruído de concreto e ausente no item:** `indicator.json` usava `minecraft:block/white_concrete` e o item exibia a ranhura escura vazia.
  5. **Leitura de velocidade em alta RPM:** sem multiplicador visual `1,5×` nem pós-imagens coaxiais acima de `64 RPM`.

## Prévia `mini-prev01` (`create_more_gyroscopes:new_mini_gyroscope`)

Implementada em bloco duplicado isolado (`new_mini_gyroscope`) para comparação lado a lado no jogo sem alterar `mini_gyroscope`:

- **Pé de mancal harmonizado:** cantos externos em ferro escuro-médio (`4`/`3`, sem emenda nas quinas) + bisel claro modulado (`898988`) sobre a ranhura de redstone, topo em bucha de latão usinada presa pelos 4 cantos rebitados e anel de latão chanfrado na face inferior (`y = 0`).
- **Rotor de latão contínuo + percepção de velocidade coaxial:** 13 cubos (`8×8×4`, varredura esférica `√24 ≈ 4,899 px`, folga `1,809 px ≥ 1 px` nas 6 faces), sem faixa escura, com multiplicador visual `1,5×` e pós-imagens douradas translúcidas coaxiais (respeitando `rotorRest` no chão, teto e paredes) acima de `64 RPM`.
- **Indicador limpo e item:** `new_mini_gyroscope_indicator.png` com faces apenas externas, renderizado em `REDSTONE_OFF` no item (`display.gui` com `scale 0.9` igual ao original).

![Comparação mini-prev01 no jogo: mini_gyroscope original (esq.) | industrial_iron_block (centro) | new_mini_gyroscope (dir.)](../../runs/gyroscope-review/mini-prev01/mini-compare-front.png)

[Galeria mini-prev01](../../runs/gyroscope-review/mini-prev01/index.html) · [Parede NORTH (256 RPM)](../../runs/gyroscope-review/mini-prev01/mini-compare-wall.png) · [Itens](../../runs/gyroscope-review/mini-prev01/items.png)

**Validação (`mini-prev01`):**
- Previews offline (`new-mini-vs-old.png`, `new-mini-beside-industrial-iron.png`) revisados após exportação mecânica (0 erros).
- `.\gradlew.bat build` verde (`test` incluindo `assertGimballedClearance(NEW_MINI, 13, √24)` nas 6 faces + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); capturas conferidas em chão, parede e inventário.

## Promoção definitiva (`mini_gyroscope`)

- Aprovada pelo usuário e promovida integralmente para `create_more_gyroscopes:mini_gyroscope` (`blockbench/mini_gyroscope/`, `models/block/mini_gyroscope/*`, `textures/block/mini_gyroscope_*.png`, `GyroscopePose`, `GyroscopeRenderer`, `GyroscopeItemRenderer` e §13 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_mini_gyroscope`.

