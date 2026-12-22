# Relatório de polimento visual — Giroscópio Passivo (`passive_gyroscope`)

## Estado inicial e diagnóstico

- **Bloco:** `create_more_gyroscopes:passive_gyroscope` (cubo completo `16×16×16 px`, `DOWN`/`UP`, `ROTOR_DROP = 0`, amortecedor inercial passivo sem energia nem eixo).
- **Problemas encontrados em comparação ao padrão consolidado no `gyroscope` (commit `1547dac`) e ao `create:industrial_iron_block`:**
  1. **Colunas verticais pontilhadas ("escadinha"):** as 4 colunas repetiam pontos claros/escuros alternados em vez de usar colunas espelhadas suaves.
  2. **Aros de base/topo e ponte superior menos integrados ao `industrial_iron_block`:** faltava o perímetro externo escuro-médio de `1 px` (`3`/`4`/`5`, `2`/`3` na base) + chanfro interno claro modulado (`8`/`9`) e rebites concentrados apenas nos cantos estruturais.
  3. **Volante inercial de ferro com faixa escura assimétrica e leitura apagada:** textura menos modulada no corpo de ferro fundido do volante.
  4. **Indicador de redstone com ruído de concreto e ausente no item:** `indicator.json` usava `minecraft:block/white_concrete` sem `cullface` e o item não exibia `REDSTONE_OFF`.

## Prévia `passive-prev01` (`create_more_gyroscopes:new_passive_gyroscope`)

Implementada em bloco duplicado isolado (`new_passive_gyroscope`) para comparação lado a lado no jogo sem alterar `passive_gyroscope`:

- **Gaiola 100% ferro fundido + latão (zero cobre, cerâmica ou LED):** perímetro externo escuro-médio (`3`/`4`/`5`, `2`/`3` na base) + chanfro interno claro modulado (`8`/`9`), colunas verticais espelhadas (`8→7→6`), rebites apenas nos cantos estruturais e ponte superior (`top_bridge`) com mancal central de latão usinado (`bearing_top`/`bearing_bot`).
- **Volante inercial pesado de ferro fundido + contrapesos de latão:** 13 cubos (`8×8×4`, varredura `√24 ≈ 4,899 px`, folga `≥ 1 px` em `DOWN` e `UP`), com ferro fundido modulado e destaques de latão limpos (rotação suave de `40 RPM`, multiplicador `1,0×`, sem motion blur).
- **Indicador limpo e item:** `new_passive_gyroscope_indicator.png` com `cullface` apenas nas faces externas, renderizado em `REDSTONE_OFF` no item.

![Comparação passive-prev01 no jogo: passive_gyroscope original (esq.) | industrial_iron_block (centro) | new_passive_gyroscope (dir.)](../../runs/gyroscope-review/passive-prev01/passive-compare-front.png)

[Galeria passive-prev01](../../runs/gyroscope-review/passive-prev01/index.html) · [Topo (ponte + mancal de latão)](../../runs/gyroscope-review/passive-prev01/passive-compare-top.png) · [Itens (hotbar)](../../runs/gyroscope-review/passive-prev01/remaining-compare-items.png)

**Validação (`passive-prev01`):**
- Previews offline (`new-passive-vs-old.png`, `new-passive-beside-industrial-iron.png`) revisados após exportação mecânica (0 erros).
- `.\gradlew.bat build` verde (`test` incluindo `assertGimballedClearance(NEW_PASSIVE, 13, √24)` + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); ausência de FE capability, modo passivo ativo e capturas conferidos.

## Promoção definitiva (`passive_gyroscope`)

- Aprovada pelo usuário e promovida integralmente para `create_more_gyroscopes:passive_gyroscope` (`blockbench/passive_gyroscope/`, `models/block/passive_gyroscope/*`, `textures/block/passive_gyroscope_*.png`, `GyroscopeItemRenderer` e §19 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_passive_gyroscope`.
