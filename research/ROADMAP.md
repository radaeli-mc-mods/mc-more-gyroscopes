# Create Aeronautics: More Gyroscopes — roadmap técnico

## Contexto

O mod tem hoje um único gyro (`placeholder_gyroscope`), cópia validada do Aeroworks 1.5.0 (paridade coberta por `GyroscopeParityTest`). Ele ocupa 1 bloco inteiro, só monta UP/DOWN, consome RPM e é controlado por redstone X/Z.

O objetivo principal é dar ao jogador gyros que **não atrapalhem a composição visual** de veículos e contraptions. Os objetivos secundários são controle mais rico (interface, ângulo alvo, CC, Fly by Instruments) e fontes de energia além de RPM.

## Decisões tomadas (com o usuário)

| Tema | Decisão |
|---|---|
| Formatos | Slab (meia-laje), Inline encased (no meio de uma linha de eixo), Mini (≤ 1/4 de bloco). Sem painel de parede. |
| Balanço | Autoridade proporcional ao tamanho; stress e custo de receita menores. Vários pequenos ≈ um grande. |
| Portátil | Bloco mini autônomo, sem eixo, com **bateria interna de FE**. |
| Energia | RPM (já existe), FE, passivo (só amortece). Bateria interna no mini. Combustível em item fica adiado. |
| Onde mora a config | **Ambos**: cada gyro tem config básica; um **Gyro Controller** opcional na nave sobrescreve tudo. |
| Controles | Proporção por eixo, ângulo alvo, yaw (amortecer/travar rumo), resposta (omega/damping), limite de potência e perfis. |
| Eixos | Mantém **X/Z do grid** da nave (sem pitch/roll relativo a uma "frente"). |
| Integrações | Periférico CC (ler + comandar), telemetria no FBI, FBI comandando o gyro, redstone analógico mantido. |
| Aeroworks junto | Independentes: cada mod tem seu controlador; documentar que misturar na mesma nave não é recomendado. |
| FBI ↔ gyros | "API neutra": este mod expõe uma API pública de atitude alvo; o FBI ganha um conceito **genérico** de atuador/comando na rede. Nenhum mod depende do outro no núcleo. Adaptadores opcionais ficam deste lado (ver M5). |
| 1º marco | Formatos novos com RPM. |

## Arquitetura base (vale para todos os marcos)

1. **Contrato de participante.** Hoje `GyroscopeController` faz `instanceof GyroscopeBlockEntity` em três pontos: `computeFleetState`, `pushFleetStateToBEs` e o `remove()` do BE. Os três passam a usar uma interface `GyroParticipant` em `gyroscope/`:
   - `double levelingAuthority()` = escala de potência × `authorityPerUnit` × multiplicador da variante
   - `double dampingAuthority()` = igual à de nivelamento para gyros ativos; só esta é diferente de zero no passivo (M3)
   - `double powerScale()` substitui `currentRpmScale()`: vem de RPM, de FE satisfeito ou da carga da bateria
   - `double stiffnessX()` / `stiffnessZ()` em 0..1 (hoje `1 - signal/15`)
   - `void setFleetState(...)`
2. **Especificação de variante.** O record `GyroVariant(id, authorityMultiplier, stressMultiplier, powerSource, shapes)` é registrado em `GyroscopeRegistry`. Multiplicadores ficam no config COMMON, num subgrupo por variante. O gyro padrão fica com multiplicador `1.0` e a matemática dele precisa ficar **bit a bit igual**, para `GyroscopeParityTest` continuar verde.
3. **Um controlador por sublevel, um impulso por substep.** O `WeakHashMap` e a guarda por `partialPhysicsTick` continuam iguais. Variantes e o futuro Gyro Controller só alimentam o mesmo controlador, nunca criam outro.
4. **Correção na média de RPM.** `meanRpmScale` passa a ser ponderado pela autoridade máxima de cada participante. Senão, um mini parado puxa a nave inteira para baixo tanto quanto um gyro grande parado. Para a variante única, ponderar pelo mesmo peso dá o mesmo resultado, então a paridade fica preservada.
5. **Alvo vertical inalterado** para todas as variantes de forma. Montar o inline deitado é só visual e não muda o alvo do controlador.

## M1 — Formatos novos (RPM)  ← primeira release

**Refatoração**
- Criar `GyroParticipant` e `GyroVariant` (ver acima). `GyroscopeBlockEntity` implementa a interface e recebe a variante pelo bloco.
- `GyroscopeController`: trocar os três `instanceof`, ponderar a autoridade e ajustar `gyrosNeeded` para "equivalentes de gyro padrão".
- Config: subgrupos `slab`, `inline` e `mini` com `authorityMultiplier` e `stressMultiplier`. Valores iniciais: slab 0.5, inline 0.75, mini 0.25, todos ajustáveis.
- Renomear `placeholder_gyroscope` → `gyroscope` (block, item, assets, loot, recipe, physics props, testes). Nenhum mundo publicado depende do nome atual.
- Stress por variante em `CreateMoreGyroscopes` (`BlockStressValues.IMPACTS.register` para cada bloco).

**Blocos**

| Variante | Montagem | Eixo / shaft | Visual |
|---|---|---|---|
| `gyroscope_slab` | FACING UP/DOWN, 8px (mesma lógica de colocação atual) | Y, shaft só na face de FACING | Volante achatado com compensação de orientação, igual ao original |
| `inline_gyroscope` | `AXIS` em qualquer direção (padrão de encased shaft do Create) | Shaft passa pelas **duas** faces e transmite rotação | Rotor girando com o eixo, visível por janela na carcaça, sem gimbal |
| `mini_gyroscope` | FACING em qualquer das 6 faces (gruda na face clicada), ~8×8×8 px ou menor | Shaft só na face de trás | Rotor pequeno; compensação de orientação opcional |

- Cada bloco precisa de outline, colisão, render bounds e pivôs próprios. Os offsets atuais em `GyroscopeRenderer`, `GyroscopeVisual` e `GyroscopeItemRenderer` valem só para o modelo de 1 bloco.
- Generalizar `GyroscopePartialModels` por variante. Renderer e Visual recebem os parâmetros de pivô da variante em vez de constantes.
- Redstone X/Z continua por bloco. No mini, a face montada é ignorada.
- Assets próprios: blockstates, modelos (JSON placeholder agora, Blockbench final pelo usuário), lang en_us/pt_br, receitas proporcionais, loot e `physics_block_properties` com massa proporcional (padrão 4.0; slab 2.0; inline 3.0; mini 1.0).

**Arquivos principais**
- `gyroscope/GyroscopeController.java`, `gyroscope/GyroscopeBlockEntity.java`, `gyroscope/GyroscopeBlock.java` (a classe base vira genérica, com subclasses ou parâmetros por variante)
- `gyroscope/GyroscopeRenderer.java`, `GyroscopeVisual.java`, `GyroscopeItemRenderer.java`, `client/GyroscopePartialModels.java`, `client/GyroscopeClient.java`
- `GyroscopeRegistry.java`, `GyroscopeConfig.java`, `neoforge/CreateMoreGyroscopes.java`
- `src/main/resources/**` e os testes em `src/test/java/.../gyroscope/`

**Docs.** README e páginas do `mod-docs` seguindo a skill `mod-docs-sync` (exigência do AGENTS.md): guia de variantes, tabela de força e stress, e o aviso sobre misturar com o Aeroworks.

## M2 — Gyro Controller + interfaces

Status: implementado (aguardando validação no jogo).

- **Bloco `gyro_controller`**, um por nave. Se houver mais de um, vale o primeiro encontrado e os outros mostram "inativo" no goggle. Sem controller, o comportamento é o do M1. Com controller, os ajustes dele sobrescrevem os dos gyros.
- **Config do controller**, persistida em NBT:
  - rigidez X/Z
  - ângulo alvo X/Z (inclinação em graus no grid)
  - yaw: modo `livre` / `amortecer` / `segurar rumo`, com o rumo capturado ao ativar
  - resposta: omega e damping por nave, limitados pelo config global (ou presets simples no modo casual)
  - teto de autoridade (%)
  - toggle Simples / Completo na UI do controller (sem perfis)
- **Canais de Redstone Link (controller):** página própria atrás de uma tecla na tela principal. Cada canal analógico (alvo X/Z, rigidez X/Z, rumo alvo, limite de autoridade) tem um link de **incremento** e um de **decremento**, cada um um par de itens de frequência (slots `ItemSlot` da R-Ui Lib, escolhidos no inventário), mais um **passo** por canal: valor = configurado + (potência de incremento − potência de decremento) × passo, limitado como o próprio ajuste (rumo dá a volta). A tela mostra o preview do alcance (passo 2° = ±30°). O valor guardado não é sobrescrito; a API `getStatus()` reporta o valor efetivo. Implementado com `IRedstoneLinkable` direto no BE (`GyroLinkReceiver`), sem `SmartBlockEntity`.
- **Config por gyro:** rigidez X/Z e liga/desliga numa tela simples. O redstone vizinho continua funcionando e prevalece se for maior.
- **Matemática do controlador:**
  - Erro passa a ser `worldUpLocal × desiredUpLocal`, com `desiredUpLocal` derivado do ângulo alvo. Com alvo 0/0 o resultado é igual ao atual.
  - Tratar a singularidade de verticais opostas, já anotada no INVESTIGATION.md.
  - Heading hold com termo P+D em torno da vertical do mundo, no lugar do amortecimento puro de yaw.
- **Telas** com **R-Ui Lib** (`Slider`, `Tabs`, `Toggle`, `Radio`), no padrão de payload do FBI: `*ScreenPayload` do servidor para o cliente, `*ActionPayload` de volta, sem `AbstractContainerMenu`. A referência mais próxima é `create-aeronautics-easy-pressure-curve/.../client/PressureCurveScreen.java`. R-Ui Lib entra como dependência de cliente obrigatória, como no FBI.
- **API pública** `com.radaeli.createmoregyroscopes.api`: `GyroControlApi` / `AttitudeCommandTarget` com `setTarget(x, z)`, `setYawMode`, `setStiffness`, `setAuthorityLimit`, `setResponse` e `getStatus()`. Ela é a base de M4 e M5.

## M3 — Energia

- **Gyro FE (`electric_gyroscope`):** expõe `Capabilities.EnergyStorage.BLOCK` (registrado em `RegisterCapabilitiesEvent`). Consome FE/t proporcional à autoridade realmente usada no tick anterior, com um mínimo em idle. `powerScale` = energia recebida ÷ demanda. É o primeiro FE do workspace, então não há código para reaproveitar.
- **Gyro passivo (`passive_gyroscope`):** sem energia. Só `dampingAuthority > 0`: contribui para o termo D e para o amortecimento de yaw, nunca para o P. O controlador separa capacidade de nivelamento e de amortecimento (`FleetState` ganha os dois totais).
- **Mini autônomo (`mini_battery_gyroscope`):**
  - Usa o modelo do mini do M1 e não tem shaft.
  - Bateria interna configurável, recarregada por FE.
  - Ao quebrar o bloco, a carga fica no item via data component.
  - Barra de carga no goggle e no item.
  - Consome bateria só enquanto está numa nave ativa.
- Combustível em item fica adiado; dá para reavaliar depois do M3.

## M4 — ComputerCraft (opcional)

- Mesmo padrão do FBI: `compileOnly` do cc-tweaked, `type="optional"` no mods.toml, `ModList.isLoaded("computercraft")`, `IPeripheral` à mão com `@LuaFunction(mainThread = true)` e registro via `PeripheralCapability`. Nenhum tipo do CC fica no núcleo.
- Periférico `gyro_controller`:
  - `getStatus()`: estabilidade %, capacidade %, gyros, ângulos atuais
  - `setTarget(x, z)`, `setStiffness(x, z)`, `setYawMode(mode[, heading])`, `setProfile(n)`, `setAuthorityLimit(p)`
- Periférico `gyroscope` (por gyro), só leitura e rigidez.
- Tudo passa pela API do M2.

## M5 — Fly by Instruments

- **Do lado do FBI, um conceito genérico:** a interface `AvionicsCommandSink` (canais de comando que um dispositivo aceita) e um módulo de mesa modular **Attitude Hold / Autopilot** que publica comandos `attitude.target.*`. O FBI não sabe que gyros existem.
- **Do lado deste mod, compat opcional** (`compileOnly` no jar do FBI e `ModList` check):
  - O Gyro Controller implementa `AvionicsEndpoint` e `AvionicsSignalProvider`, publicando `gyro.stabilized`, `gyro.capacity`, `gyro.count` e `gyro.target.*`.
  - O controller também implementa `AvionicsCommandSink`, traduzindo os comandos para a API do M2.
- Os dois repositórios mudam no M5. A mudança no FBI é independente e entra lá em release própria.

## Itens em aberto (não bloqueiam o M1)
- Licença: o INVESTIGATION.md aponta que o LICENSE MIT original do Aeroworks não foi obtido. Resolver antes de publicar qualquer release.
- Modelos finais em Blockbench. Não existe skill de modelagem para este mod; decidir se o guia visual do FBI serve de base.
- Números finais de balanço (multiplicadores, FE/t, capacidade da bateria) a partir de playtest.

## Verificação

- `./gradlew test`: `GyroscopeParityTest` precisa continuar verde depois da refatoração (gyro padrão idêntico ao original). Testes novos:
  - frota mista (padrão + slab + mini) soma a autoridade ponderada
  - mini parado não derruba a escala da frota mais do que seu peso
  - inline transmite rotação pelas duas faces e aceita os três eixos
  - recursos e traduções de cada variante existem (extensão de `GyroscopeResourcesTest`)
  - multiplicadores do config respeitam os limites
- `./gradlew build -PclientSmokeTest` (source set `src/clientSmoke`) para o carregamento de modelos e renderers no cliente.
- `./gradlew runClient`, roteiro manual:
  - uma nave com cada variante sozinha
  - frota mista
  - inline no meio de uma linha de eixo alimentando outra máquina
  - slab/mini em teto e parede
  - redstone 0/15 por eixo
  - quebrar e recolocar
  - unload/reload do mundo
  - com e sem Flywheel (backend `off`)
  - goggles mostrando capacidade e "equivalentes necessários"
