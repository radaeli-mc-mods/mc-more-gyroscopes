# Gyro Controller Blockbench source

The [visual design guide](../../docs/visual-design-guide.md) specifies **Option A, instrument console**. The 16×16×16 px console pairs an industrial iron base (3 px) and riveted top lid (3 px) around a recessed 14×10×14 px ventilated body, with a brass-framed 12×8 px attitude/compass dial and three profile indicators on the front face (`north`).

| File | Purpose |
| --- | --- |
| `gyro_controller.bbmodel` | Java Block source with Box UV off, 32 px resolution and two original embedded textures. |
| `create-base-model.mjs` | First bootstrap. It refuses to overwrite the saved source. |
| `export-assets.mjs` | Mechanical export of `models/block/gyro_controller/base.json` and two PNGs. |
| `render-preview.mjs` | Review renders covering front, isometric, back, top, and industrial iron comparison. |

```powershell
node blockbench/gyro_controller/export-assets.mjs
node blockbench/gyro_controller/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
