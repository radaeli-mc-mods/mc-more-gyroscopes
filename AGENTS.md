# Create Aeronautics: More Gyroscopes — instruções para agentes

## Aparência de blocos e itens (obrigatório)

Toda mudança na aparência de um bloco ou item deste mod **segue e respeita sempre**
[`docs/visual-design-guide.md`](docs/visual-design-guide.md). Isso inclui modelos (`.bbmodel`, JSON de bloco e de
item), texturas, pintura, partes animadas (rotor, indicadores), poses de render (`GyroscopePose`, renderers,
item renderer) e as formas de outline e colisão que acompanham o modelo.

1. **Leia o guia inteiro antes de começar.** Nenhuma instrução de um pedido isolado substitui o guia em silêncio.
   Se o pedido conflitar com o guia, aponte o conflito e pergunte ao usuário antes de seguir.
2. **Use a linha de design da variante** (seção 2 do guia). Se a variante ainda não tem linha, proponha 3 opções e
   deixe o usuário escolher antes de modelar.
3. **Trabalhe pelo pipeline do guia** (seção 9): o bootstrap só na primeira vez, o `.bbmodel` como fonte, a
   exportação mecânica e os previews revisados. Não edite à mão JSON ou PNG gerados pelo exportador.
4. **Mantenha os contratos com o código** (seção 8) e os testes em sincronia com o modelo.
5. **Não traga assets do Create para o repositório** (seção 10).
6. **Feche com a checklist** (seção 11) e diga exatamente o que foi verificado. Não declare build verde ou validação
   no jogo sem ter rodado.
7. Se uma decisão nova de estilo valer para o mod todo, **atualize o guia no mesmo commit**.

## Validação

- `./gradlew build`: testes unitários e verificação do jar.
- `./gradlew runClient -PclientSmokeTest`: smoke de cliente, com screenshots em `runs/client-smoke/screenshots/`.
  O `./gradlew build -PclientSmokeTest` falha no `verifyModJar` e não serve como smoke.
