# Media kit

Gera o hero e as vitrines da página do mod em `docs/gallery/media-kit/` a partir dos modelos exportados em `src/main/resources`. Usa o tema creme da skill `mod-branding`, derivado do Create: Horns & Whistles.

## Pré-requisitos

- Node 22 ou mais novo no `PATH`.
- O motor [`mc-mods-media-kit`](https://github.com/radaeli-mc-mods/mc-mods-media-kit) clonado ao lado deste repositório (`../mc-mods-media-kit/` ou `../media-kit/`) ou em `MEDIA_KIT_HOME`, com `npm ci` e `npx playwright install chromium` executados nele.
- O JAR do Create indicado por `create_jar` no `gradle.properties`. Use `CREATE_JAR` para apontar para outra instalação local. O gerador lê o modelo e as texturas do eixo diretamente do JAR.

O mod não tem `node_modules` próprio: as dependências vêm do motor.

## Comandos

Na raiz do repositório:

```sh
node tools/media-kit/cli.mjs prepare-assets   # renders 1024x1024 + provenance.json
node tools/media-kit/cli.mjs render --all     # PNGs + preview.html
node tools/media-kit/verify.mjs               # critérios de aceite
```

Em máquina sem GPU, use `MEDIA_KIT_GL=swiftshader`. No VS Code, **Regenerate Media Kit** prepara os renders antes de gerar as vitrines.

## Arquivos

| Caminho | Conteúdo |
| --- | --- |
| `tools/media-kit/manifests/media-kit.json` | Composição do hero, textos, vitrines e receita do render do Gyro Controller |
| `docs/gallery/title.png` | Arte de título transparente usada no hero |
| `tools/media-kit/theme/` | Tema padrão da skill `mod-branding` |
| `tools/media-kit/scenes/render-scenes.mjs` | Monta os giroscópios com os rotores, eixos e indicadores visíveis |
| `tools/media-kit/.cache/` | Recursos de trabalho, renders transparentes e proveniência |
| `docs/gallery/media-kit/` | `hero.png`, uma PNG por vitrine e `preview.html` para revisão offline |

Depois de mudar um modelo, uma textura ou um texto do manifesto, rode os três comandos e versione o resultado.
