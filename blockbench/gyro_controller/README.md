# Gyro Controller Blockbench source

The [visual design guide](../../docs/visual-design-guide.md) (§2 and §16) specifies **line A, master gimbal**, chosen on 2026-12-09 to replace the instrument console, which read as a computer. A riveted industrial iron pedestal with a heading ring carries two girder posts; between them a brass gimbal (outer ring about the posts' axis, inner ring about the pins' axis) holds a small rotor. `GyroControllerRenderer` tilts the rings to the controller's target attitude and spins the rotor while the controller governs a ship.

| File | Purpose |
| --- | --- |
| `gyro_controller.bbmodel` | Java Block source with Box UV off, 32 px resolution and three original embedded textures. |
| `create-base-model.mjs` | First bootstrap. It refuses to overwrite the saved source. |
| `export-assets.mjs` | Mechanical export of `base` (fixed frame), the `outer_ring`, `inner_ring` and `rotor` partials, and the all-parts `item` model, plus the three PNGs. |
| `render-preview.mjs` | Review renders at rest, tilted, at maximum tilt, from the side and top, the item, and beside industrial iron. |

```powershell
node blockbench/gyro_controller/export-assets.mjs
node blockbench/gyro_controller/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
