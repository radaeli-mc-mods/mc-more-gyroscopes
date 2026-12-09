# Gyro Controller Blockbench source

The [visual design guide](../../docs/visual-design-guide.md) (§2 and §16) specifies **line A, swashplate**, chosen on 2026-12-09 from three prototypes (`research/gyro-controller-prototypes.html`) to replace the master gimbal, which read as another gyroscope. A near-full riveted industrial iron casing with louvred sides holds a shallow well between a 2 px rim and four corner posts. In the well, a brass command plate sits on an iron mast, and four brass pushrods rise from slots in the floor to its edge. `GyroControllerRenderer` tilts the plate toward the target attitude (scaled to ±12°), slides each pushrod with the plate's edge and turns the plate slowly while the controller governs a ship.

| File | Purpose |
| --- | --- |
| `gyro_controller.bbmodel` | Java Block source with Box UV off, 32 px resolution and three original embedded textures (`caps`, `sides`, `swashplate`). |
| `create-base-model.mjs` | First bootstrap. It refuses to overwrite the saved source. |
| `export-assets.mjs` | Mechanical export of `base` (fixed casing), the `swashplate` and `pushrod` partials, and the all-parts `item` model, plus the three PNGs. |
| `render-preview.mjs` | Review renders at rest, tilted, at maximum tilt, from the side and top, the item, and beside industrial iron. |

```powershell
node blockbench/gyro_controller/export-assets.mjs
node blockbench/gyro_controller/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
