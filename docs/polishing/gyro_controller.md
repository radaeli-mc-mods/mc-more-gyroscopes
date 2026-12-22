# Relatório de polimento visual — Controlador de Giroscópios (`gyro_controller`)

## Estado inicial e diagnóstico

- **Bloco:** `create_more_gyroscopes:gyro_controller` (linha A — swashplate inclinável em poço aberto `16×16×16 px`, `HORIZONTAL_FACING`).
- **Problemas encontrados em comparação ao padrão consolidado no `gyroscope` (commit `1547dac`) e ao `create:industrial_iron_block`:**
  1. **Carcaça lateral mais clara e lisa que o `industrial_iron_block`:** o corpo e o aro superior tinham chapas pouco moduladas e quinas com contraste menos alinhado ao bloco de ferro industrial do Create quando encostados lado a lado.
  2. **Postes de canto `2×3×2` sem espelhamento simétrico:** a face externa dos 4 postes (`post_nw/ne/sw/se`) não continuava a linha escuro-fora / claro-dentro das colunas unificadas do mod.
  3. **Marca escura `bb` no swashplate de latão:** o prato oscilante trazia uma mancha marrom escura na borda frontal que quebrava a leitura do latão usinado contínuo.

## Prévia `controller-prev01` (`create_more_gyroscopes:new_gyro_controller`)

Implementada em bloco duplicado isolado (`new_gyro_controller`) para comparação lado a lado no jogo sem alterar `gyro_controller`:

- **Carcaça `16×16×16` fundida ao `create:industrial_iron_block`:** perímetro externo escuro-médio simétrico (`3`/`4`, `2`/`3` na base) + chanfro interno claro modulado (`8`/`9`) no aro superior e no topo da placa, 4 rebites estruturais limpos por face (sem empilhamento duplo no aro), corpo de ferro fundido modulado e 3 venezianas com profundidade.
- **Postes de canto `2×3×2` espelhados (`post_nw/ne/sw/se`):** dão continuidade direta ao contorno escuro externo e ao chanfro interno claro da carcaça até `y = 16`.
- **Swashplate e 4 bielas em latão usinado contínuo:** removida a marca escura `bb` do prato octogonal (`new_gyro_controller/swashplate.json`, `pushrod.json` e `item.json`), preservando exatamente a folga geométrica no poço (`raio ≤ 5 px`, `y ∈ [11, 16]`) em toda inclinação `±12°` e giro `360°`.

![Comparação controller-prev01 no jogo: gyro_controller original (esq.) | industrial_iron_block (centro) | new_gyro_controller (dir.)](../../runs/gyroscope-review/controller-prev01/controller-compare-front.png)

[Galeria controller-prev01](../../runs/gyroscope-review/controller-prev01/index.html) · [Topo (poço + swashplate)](../../runs/gyroscope-review/controller-prev01/controller-compare-top.png) · [Itens (hotbar)](../../runs/gyroscope-review/controller-prev01/remaining-compare-items.png)

**Validação (`controller-prev01`):**
- Previews offline (`new-controller-vs-old.png`, `new-controller-beside-industrial-iron.png`) revisados após exportação mecânica (0 erros) e refinamento do aro superior.
- `.\gradlew.bat build` verde (`test` incluindo `controllerSwashplateClearsTheWellAtEveryTiltAndTurn` em ambos os controllers + `WrenchInteractionTest` nos 12 blocos + `verifyModJar`).
- `.\gradlew.bat runClient -PclientSmokeTest` verde (`flywheel:indirect`, `1600×900`, `guiScale: 3`); baked bounds, modelo de item e capturas comparativas conferidos.

## Promoção definitiva (`gyro_controller`)

- Aprovada pelo usuário e promovida integralmente para `create_more_gyroscopes:gyro_controller` (`blockbench/gyro_controller/`, `models/block/gyro_controller/*`, `textures/block/gyro_controller_*.png` e §16 de [`docs/visual-design-guide.md`](../visual-design-guide.md)).
- Removido o bloco temporário `create_more_gyroscopes:new_gyro_controller`.
