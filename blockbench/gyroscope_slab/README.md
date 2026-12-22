# Slab Gyroscope — Blockbench source

Source project (`blockbench/gyroscope_slab/gyroscope_slab.bbmodel`) for `create_more_gyroscopes:gyroscope_slab`,
following design line B ("armoured housing", `16×8×16 px`) in
[`docs/visual-design-guide.md`](../../docs/visual-design-guide.md) and
[`docs/polishing/gyroscope_slab.md`](../../docs/polishing/gyroscope_slab.md).

## Geometry and materials

- **Unified 2-px industrial iron frame:** dark-mid outer perimeter (`3`/`4`/`5`, `2`/`3` at base) + bright
  modulated inner bevel framing both the top well and all four `8×4` inspection windows, with rivets (`R`/`r`)
  strictly at the structural corners and subtle cast-iron modulation across the `4×8` corner piers.
- **Beveled underside brass socket ring:** matches the standard `gyroscope` mounting plate around the `5..11` bore.
- **Clean continuous brass rotor & speed perception:** 13-cube closed octagonal rotor (`8×8×2`, `ROTOR_DROP = -2`,
  sweep `√21 ≈ 4.583 px`, clearance `1.074 px`) without the dark balance stripe, using `1.5×` visual spin
  multiplier and translucent golden trailing afterimages above `64 RPM`.
- **Clean beveled indicator:** `gyroscope_slab_indicator.png` with outward-only `cullface` quads, also rendered
  in `REDSTONE_OFF` on the item.

## Workflow

```powershell
node blockbench/gyroscope_slab/export-assets.mjs
node blockbench/gyroscope_slab/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
