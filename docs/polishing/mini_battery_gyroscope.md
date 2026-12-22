# Relatório de polimento visual — Mini Giroscópio a Bateria (`mini_battery_gyroscope`)

## Estado inicial e diagnóstico

- **Bloco:** `create_more_gyroscopes:mini_battery_gyroscope` (compacto `8×12×8 px` montável nas `6` faces, `ROTOR_DROP = 2`, bateria interna recarregável de 90.000 FE com barra de 6 segmentos).
- **Problemas encontrados em comparação ao padrão consolidado no `gyroscope` / `mini_gyroscope` e ao `create:industrial_iron_block`:**
  1. **Cantos e tampa superior da bateria chapados:** a caixa `8×4×8` tinha menos contraste entre perímetro escuro-médio e chanfro interno claro modulado, destoando do bloco de ferro industrial quando montada em chão ou parede.
  2. **Faixa escura `bb` no rotor de latão + leitura em alta RPM:** a marca escura vertical no aro quebrava a continuidade do latão (muito visível na montagem em parede), e o rotor não usava o multiplicador visual `1,5×` nem as pós-imagens douradas acima de `64 RPM`.
  3. **Indicador de redstone com ruído de concreto e ausente no item:** `indicator.json` usava `minecraft:block/white_concrete` sem `cullface` e o item não exibia `REDSTONE_OFF`.

## Prévia `mini-battery-prev01` (`create_more_gyroscopes:new_mini_battery_gyroscope`)

Implementada em bloco duplicado isolado (`new_mini_battery_gyroscope`) para comparação lado a lado no jogo sem alterar `mini_battery_gyroscope`:

- **Bateria `8×4×8` em 3 camadas alinhada ao `industrial_iron_block`:** cantos externos escuro-médios (`3`/`4`), tampa chanfrada com borda clara modulada (`898988`), rebites sutis nos cantos, anel isolador cerâmico, mini-motor bobinado em cobre e barra de carga emissiva de 6 segmentos (`new_mini_battery_gyroscope/battery_segment.json`).
- **Rotor de latão contínuo com faixa de indução em cobre:** 13 cubos (`8×8×4`, varredura `√24 ≈ 4,899 px`, folga `≥ 1 px` nas `6` faces), sem faixa escura `bb`, com multiplicador visual `1,5×` e pós-imagens douradas translúcidas acima de `64 RPM` quando ativo em nave.
- **Indicador limpo + preservação de carga no item:** `new_mini_battery_gyroscope_indicator.png` com `cullface`, renderizado em `REDSTONE_OFF` no item junto à barra de 6 segmentos e barra de durabilidade FE.

![Comparação mini-battery-prev01 no jogo (chão 85%): mini_battery_gyroscope original (esq.) | industrial_iron_block (centro) | new_mini_battery_gyroscope (dir.)](../../runs/gyroscope-review/mini-battery-prev01/mini-battery-compare-front.png)

[Galeria mini-battery-prev01](../../runs/gyroscope-review/mini-battery-prev01/index.html) · [Parede (50% carga)](../../runs/gyroscope-review/mini-battery-prev01/mini-battery-compare-wall.png) · [Itens (hotbar)](../../runs/gyroscope-review/mini-battery-prev01/remaining-compare-items.png)

**Validação (`mini-battery-prev01`):**
- Previews offline (`new-mini-battery-vs-old.png`, `new-mini-battery-beside-industrial-iron.png`) revisados após exportação mecânica (0 erros).
- `.\gradlew.bat build` verde (`test` incluindo `assertGimballedClearance(NEW_MINI_BATTERY, 13, √24)` e bounds `8×12×8` nas 6 faces + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); capacidade 90.000 FE, não-drenagem fora de nave, barra de 6 segmentos (85% chão e 50% parede) e capturas conferidos.

## Promoção definitiva (`mini_battery_gyroscope`)

- Aprovada pelo usuário e promovida integralmente para `create_more_gyroscopes:mini_battery_gyroscope` (`blockbench/mini_battery_gyroscope/`, `models/block/mini_battery_gyroscope/*`, `textures/block/mini_battery_gyroscope_*.png`, `GyroscopePose`, `PoweredGyroRenderer`, `GyroscopeItemRenderer` e §20 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_mini_battery_gyroscope`.
