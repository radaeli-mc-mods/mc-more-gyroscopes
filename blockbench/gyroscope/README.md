# Standard Gyroscope — Blockbench source

Source project (`blockbench/gyroscope/gyroscope.bbmodel`) for `create_more_gyroscopes:gyroscope`, following
design line C ("open lattice") in [`docs/visual-design-guide.md`](../../docs/visual-design-guide.md) and the
polishing decisions recorded in [`docs/polishing/gyroscope.md`](../../docs/polishing/gyroscope.md).

## Geometry and materials

- **Closed heavy octagonal rotor:** `8×8×4` with `1 px` chamfer (`x/z 4..12`, `y 8..12`), 4 corner
  counterweights, `2 px` tall spokes, and iron hub with brass top/bottom bushings (13 cubes). Clean continuous
  machined brass rim (no dark stripe), `1.5×` visual spin multiplier, and speed-scaled trailing translucent
  afterimages above `64 RPM`. World centre is `(8, 10, 8)` (`ROTOR_DROP = 2`), giving a spherical sweep radius
  of `√29 ≈ 5.385 px` and at least `1.323 px` of clearance to every fixed cube on both `DOWN` and `UP`
  (symmetric `±2/16` offsets).
- **Unified 2-px industrial iron frame & columns:** all 12 cage bars (top beams, base beams, and corner
  columns) plus `roof` and `base_top` share the same `create:industrial_iron_block` profile — 1-px dark-mid
  outer perimeter border (`3`/`4`/`5`, seamless across corners via mirrored column UVs) + 1-px bright modulated
  inner window bevel (`8`/`9` on horizontals, soft modulated `8→7→6` taper on columns), with rivets (`R`/`r`)
  only at frame corners and a beveled brass socket ring on the underside (`y = 0`).
- **Outward-only redstone indicator:** `gyroscope_indicator.png` (clean grayscale bevel) with outward-only
  culled faces in `indicator.json`, also rendered as `REDSTONE_OFF` on the item.

## Workflow

```powershell
node blockbench/gyroscope/export-assets.mjs
node blockbench/gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
