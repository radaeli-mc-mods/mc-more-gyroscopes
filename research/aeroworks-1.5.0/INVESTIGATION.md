# Aeroworks 1.5.0 — investigação interna do Gyroscope

Registro de pesquisa para preparar variantes em Create Aeronautics: More Gyroscopes. Não é documentação pública de uma funcionalidade implementada; não deve ser publicado no portal mod-docs. O material desta pasta está fora de `src/main` e não entra nos JARs do projeto.

## Origem e limites

- Artefato analisado: `aeroworks-1.5.0.jar`, fornecido pelo usuário.
- SHA-256: `30bad4bf907ee5ae2849de163634cf9a5bc8507bb4b12d7d291c59f3265d7bad`.
- Metadata: Minecraft exatamente `1.21.1`, NeoForge `[21,)`, Create `[6.0.0,)`, Sable `[1.1.0,)`.
- Autor declarado: `mred231`. Licença declarada no metadata: `MIT (code), All Rights Reserved (assets)`.
- Extração seletiva de `.class`; decompilação com Vineflower 1.12.0. Os arquivos Java são reconstruídos do bytecode, não fontes originais recuperadas do Git.
- O endereço de fonte encontrado nas referências públicas, `https://github.com/mred231/aeroworks`, retornou `Repository not found` nesta investigação. Não foi possível obter o arquivo `/LICENSE` original. O JAR não inclui esse arquivo na raiz; o aviso dos assets o referencia. Essa ausência precisa ser resolvida antes da distribuição de código derivado, preservando o aviso MIT original e os créditos.
- Nenhuma textura, modelo, tradução, receita, loot table, ponder, ícone, shader, arquivo de física ou outro recurso do mod foi importado. `assets/LICENSE` foi apenas lido para confirmar a separação. Os identificadores de modelos/traduções existentes no código não são cópias dos respectivos recursos.

## Código reunido

Os nomes de pacote originais foram preservados para rastreabilidade. Novas implementações do projeto devem usar `com.radaeli.createmoregyroscopes`.

| Arquivo em `decompiled/com/mred231/aeroworks/` | Responsabilidade |
| --- | --- |
| `content/gyroscope/GyroscopeBlock.java` | Estados, posicionamento, colisão, eixo cinético e conexão ao block entity |
| `content/gyroscope/GyroscopeBlockEntity.java` | RPM efetivo, redstone, integração Sable, sincronização e tooltip |
| `content/gyroscope/GyroscopeController.java` | Controle físico agregado por nave e ciclo de vida |
| `content/gyroscope/GyroscopeRenderer.java` | Renderização convencional, eixo, volante e indicadores |
| `content/gyroscope/GyroscopeVisual.java` | Instâncias Flywheel e compensação visual da orientação |
| `content/gyroscope/GyroscopeItemRenderer.java` | Renderização do item |
| `Config.java` | Parâmetros e atualização dos valores usados na simulação |
| `AeroworksBlocks.java` | Registro do bloco/item e consumo de stress |
| `AeroworksBlockEntityTypes.java` | Registro do tipo de block entity e renderer |
| `AeroworksPartialModels.java` | Identificadores dos modelos parciais, sem os modelos |
| `Aeroworks.java` | Bootstrap, registros nos buses, configuração e isolamento de cliente |
| `AeroworksClient.java` | Visualizador Flywheel, renderer do item e model wrapping |
| `AeroworksRegistrate.java` | Registrate derivado de Create; desativa datagen automático em `onData` |

As classes de bootstrap/configuração foram mantidas completas como contexto; também referenciam controles/servos que não fazem parte do Gyroscope. Não são uma dependência transitiva completa de todo o Aeroworks. Os inner classes do Gyroscope foram reconstruídos nos seus arquivos externos. `bytecode/` contém a inspeção `javap -p -c -constants` dos mesmos componentes para conferência.

**Artefato de decompilação confirmado:** Vineflower moveu os inicializadores dos campos de `Config.java` para antes dos `BUILDER.push/pop` que aparecem no bloco estático. Isso altera a ordem efetiva, perde os grupos e cria colisões entre as chaves `stressImpact`. Não usar esse Java literalmente. O `static {}` de `bytecode/Config.javap.txt` preserva a ordem correta: criar builders; `push("gyroscope")`; definir os oito valores do gyro; `pop`; grupos dos servos e console; construir os specs. A futura adaptação deve reconstruir essa ordem. As demais fontes também exigem revisão e compilação com as dependências reais.

## Fluxo completo

1. `Aeroworks` registra blocos/tipos, configuração COMMON e handlers de configuração no mod bus. Registra `GyroscopeController.class` no `NeoForge.EVENT_BUS`. Os handlers de renderização são registrados apenas no cliente físico.
2. `GyroscopeBlockEntity` estende `KineticBlockEntity` de Create e implementa `BlockEntitySubLevelActor` de Sable.
3. No tick de jogo, inicializa a velocidade efetiva com o RPM atual; depois persegue o RPM alvo com `LerpedFloat` exponencial, taxa `1/64`. A leitura de redstone acontece no servidor; ângulo e indicadores são atualizados no cliente.
4. Sable chama `sable$physicsTick(subLevel, handle, timeStep)`. O block entity obtém `partialPhysicsTick` do sistema físico e chama o controlador.
5. Um `WeakHashMap<ServerSubLevel, GyroscopeController>` guarda um controlador por nave. A comparação com `lastTickedPartial` faz a simulação executar uma vez por substep, mesmo quando vários gyros invocam o callback.
6. O controlador percorre os atores do plot, agrega os gyros, calcula impulso e chama `RigidBodyHandle.applyTorqueImpulse`.
7. Os resultados são enviados a todos os gyros da nave; `setFleetState` só chama `sendData()` se algum valor mudou.
8. A remoção do último gyro destaca o controlador. Um observer remove a instância quando o sublevel é removido. Início e parada do servidor limpam o mapa.

## Modelo de controle

### Capacidade da frota

Para cada gyro `i`, usando velocidade efetiva suavizada:

```text
rpmScale_i = min(abs(effectiveRPM_i) / referenceRpm, 1)
authority_i = rpmScale_i * authorityPerUnit
capacity = sum(authority_i)
meanRpmScale = sum(rpmScale_i) / gyroCount
kX = sum(authority_i * (1 - signalX_i / 15)) / capacity
kZ = sum(authority_i * (1 - signalZ_i / 15)) / capacity
Iavg = trace(inertiaTensor) / 3
scale = min(meanRpmScale, capacity / Iavg)  # se Iavg > 0
kp = scale * omegaTarget^2 * Iavg
kd = scale * 2 * dampingRatio * omegaTarget * Iavg
```

Não há multiplicação de força pela posição do gyro na nave: ele contribui para um controlador agregado. A média de RPM inclui gyros parados. Portanto, acrescentar gyros sem alimentação pode reduzir `meanRpmScale`. O sentido do RPM não altera a autoridade; o módulo é usado. Acima do RPM de referência a capacidade individual satura.

### Passo físico

- Usa a orientação lógica do sublevel para transformar velocidade angular e vertical mundial entre coordenadas mundiais e locais.
- Separa a componente de yaw projetando a velocidade sobre a vertical mundial expressa no espaço local.
- Calcula o erro com `currentUpWorld × WORLD_UP`, transformado para o espaço local. Isso é um erro baseado no seno da inclinação, não um ângulo completo ou orientação alvo arbitrária.
- O termo proporcional tenta nivelar a nave; o derivativo amortece sua rotação. A resposta derivativa passa por `clampingFactor` para limitar a mudança de velocidade.
- Um observador estima perturbações externas pela diferença entre a velocidade atual e anterior, descontando o efeito do último impulso pelo tensor inverso de inércia. Limita a magnitude da variação observada a `1.0` por substep e filtra por média exponencial.
- Aplica feed-forward com `scale * feedForwardGain`. Se um eixo está totalmente liberado, zera a componente correspondente do filtro.
- Multiplica as componentes X/Z do impulso por `kX/kZ`. Quando `abs(worldUpLocal.y) > 0.001`, reconstrói Y para não introduzir uma componente de yaw nessa correção.
- Adiciona amortecimento separado de yaw: fração `min(1, scale * yawDamping * timeStep)`.
- Aplica o impulso e armazena o estado do observador. Ausência de capacidade, massa inválida ou escala sem autoridade reinicia o observador.

O código prepara vetores no referencial local antes de chamar a API física. O contrato exato de `applyTorqueImpulse` e o contexto de threading devem ser conferidos nas fontes da versão de Sable selecionada antes de portar; a assinatura isolada não prova esses contratos.

### Indicadores

```text
gyrosNeeded = ceil(Iavg / authorityPerUnit)
capacityPercent = round(min(1, capacity / Iavg) * 100)
phaseDistance = min(1, sqrt(tiltX² + tiltZ² + (omegaX² + omegaZ²) / omegaTarget²))
stabilizedPercent = round((1 - phaseDistance) * 100)
```

`tiltX/Z` e `omegaX/Z` já estão ponderados por `kX/kZ`. Isso pode reportar estabilidade alta quando ambos os eixos são liberados; não equivale a nivelamento geométrico absoluto. A capacidade exibida usa RPM, mas `gyrosNeeded` é uma estimativa por unidades no RPM de referência, sem essa ponderação.

## Bloco, redstone e sincronização

- `FACING` aceita apenas `UP`/`DOWN`, com padrão `DOWN`. Clicar a face inferior coloca `UP`; as outras faces produzem `DOWN`.
- Eixo cinético sempre Y; a conexão de eixo existe somente na direção `FACING`.
- Outline é o cubo inteiro. Colisão: Y `0..9/16` em DOWN; `7/16..1` em UP. Render bounds: X/Z `pos-1..pos+2`, Y `pos..pos+1`.
- `signalX = max(signalEast, signalWest)`; `signalZ = max(signalNorth, signalSouth)`. São direções do espaço dos blocos do sublevel, sem remapeamento por uma orientação horizontal.
- Sinal 0 mantém rigidez total; sinal 15 libera a contribuição do gyro naquele eixo. A rigidez da frota é ponderada pela autoridade de cada gyro.
- Chaves enviadas em pacotes NBT de cliente: `StabilizedPercent`, `CapacityPercent`, `GyroCount`, `GyrosNeeded`, `OwnSignalX`, `OwnSignalZ`. Só são lidas/escritas quando `clientPacket == true`; os campos não são persistidos por esse trecho como estado permanente do mundo.
- Animação do volante: incremento por tick `effectiveRPM * 3 / 10`, módulo 360; interpolação no renderer. Indicadores usam chaser exponencial `0.15`.
- Tooltip: OFF se velocidade efetiva for zero; LEVEL em estabilidade >=95; senão UNDERPOWERED se count < needed; senão STEADY em >=50; caso contrário UNSTABLE. As traduções existentes são ARR e precisam de textos novos.

## Parâmetros confirmados no bytecode

Todos no grupo `gyroscope` da configuração COMMON; limites inclusivos:

| Chave | Padrão | Intervalo | Uso |
| --- | ---: | --- | --- |
| `omegaTarget` | 3.0 | 0.1–10.0 | Frequência alvo em rad/s |
| `dampingRatio` | 0.9 | 0.1–2.0 | Amortecimento PD |
| `authorityPerUnit` | 5000.0 | 100–1000000 | Capacidade individual no RPM de referência |
| `feedForwardGain` | 1.0 | 0–1 | Compensação estimada de perturbações |
| `feedForwardSmoothing` | 0.2 | 0.01–1 | Filtro do observador |
| `yawDamping` | 1.0 | 0–20 | Amortecimento de yaw |
| `referenceRpm` | 256.0 | 1–4096 | RPM de saturação |
| `stressImpact` | 16.0 | 0–1024 | Stress por RPM registrado em Create |

As variáveis consultadas pelo controlador são `volatile`, atualizadas pelo handler `ModConfigEvent`. Não copiar apenas getters e esquecer seu carregamento.

## Renderização e assets próprios

O renderer convencional e o visual Flywheel são caminhos distintos. O visualizador usa `neverSkipVanillaRender()` porque os indicadores continuam no renderer convencional; este desenha volante/eixo apenas se Flywheel não estiver ativo.

Ambos compensam a orientação da nave com a inversa de `renderPose(partialTick).orientation()` no volante. O eixo continua preso ao bloco. Essa compensação é visual e não define a orientação alvo do controlador físico. O renderer do item tem offsets próprios. Os offsets, formas e lifts atuais foram escritos para o modelo original: variantes com outra geometria precisam de pivôs, bounds e offsets novos, mesmo reutilizando as equações.

Modelos e traduções referidos pelo código não foram importados. Para uma implementação independente: criar modelos, texturas, blockstates, traduções, receitas e propriedades físicas próprios. Não usar os caminhos `aeroworks:block/gyroscope/*` como se fossem assets do novo projeto.

## Base proposta para as variantes — ainda não implementada

1. Separar um contrato de participante de gyro da classe concreta de block entity: autoridade, RPM efetivo, rigidez por eixo e atualização de estado. O controlador atual faz `instanceof GyroscopeBlockEntity` em coleta, feedback e remoção; esses três pontos precisam mudar juntos.
2. Manter um controlador por sublevel, com um único impulso por substep. Não criar controladores independentes por bloco ou variante que tentem nivelar a mesma nave ao mesmo tempo.
3. Definir propriedades por variante: capacidade, RPM de referência, stress, tempo de resposta e orientação dos eixos. Para preservar o comportamento inicial, manter os valores originais até decidir o balanceamento.
4. Se Aeroworks também estiver instalado, decidir explicitamente como os gyros originais e novos cooperam. Um controlador novo separado não é automaticamente reconhecido pelo original, e subclasses do original podem ser contadas por ele. Escolher integração com o controlador existente ou agregação unificada antes de implementar.
5. Preservar o target vertical do sublevel para variantes puramente cosméticas; montar o modelo de lado não deve por acidente mudar o alvo de estabilização. Variantes direcionais exigem especificação própria.
6. Reconstruir configuração e registros no namespace do projeto. Registrar tipos válidos para todos os blocos desejados, stress por variante e cliente isolado. Não transportar todo o bootstrap de consoles/servos.
7. Validar com as versões reais de Create, Sable e Flywheel: um gyro, frota mista, gyro parado, redstone 0/15 por eixo, restart, remoção do último gyro, unload/reload e caminhos de renderização com/sem Flywheel.

## Casos que merecem atenção

- No alinhamento exatamente invertido, o produto vetorial de duas verticais opostas é zero. O erro proporcional pode não detectar a inversão perfeita. A métrica de estabilidade usa esse mesmo erro; testar antes de alterar a matemática.
- A média da diagonal do tensor é usada para balancear ganhos, mas os tensores completos participam do observador e amortecimento. Uma frota pode reagir diferente em naves com distribuição de massa muito anisotrópica.
- Não presumir equivalência entre tick de jogo e substep físico; a suavização de RPM é atualizada no primeiro e o controlador no segundo.
- A guarda por `partialPhysicsTick` depende do contrato desse valor na versão de Sable. Preservá-la inicialmente e conferir sua semântica antes de substituir.

## Verificação realizada

Inventário do JAR, hash de origem, decompilação seletiva e inspeção de bytecode. O diretório de pesquisa não contém arquivos binários ou assets e fica fora dos source sets do scaffold. Nenhuma variante foi registrada ou testada no jogo nesta etapa. Compilar o scaffold não valida os Java decompilados nem a física; as próximas mudanças precisam de compilação com Create/Sable e testes práticos.
