# Mini Gyroscope — Blockbench source

Source project (`blockbench/mini_gyroscope/mini_gyroscope.bbmodel`) for
`create_more_gyroscopes:mini_gyroscope`, following design line A revised ("compact open rotor",
`8×10×8 px`, 6 faces) in [`docs/visual-design-guide.md`](../../docs/visual-design-guide.md) and
[`docs/polishing/mini_gyroscope.md`](../../docs/polishing/mini_gyroscope.md).

## Geometry and materials

- **Harmonized bearing foot:** dark-mid outer corners (`4`/`3`, zero corner seam) + bright modulated bevel
  (`898988`) above the redstone groove, beveled brass bushing top clamped by iron corner rivets, and beveled
  underside machined brass socket ring.
- **Clean continuous brass rotor & coaxial speed perception:** 13-cube closed octagonal rotor (`8×8×4`,
  `ROTOR_DROP = 0`, spherical sweep `√24 ≈ 4.899 px`, clearance `1.809 px`) without the dark balance stripe,
  using `1.5×` visual spin multiplier and translucent golden trailing afterimages above `64 RPM` across all 6 faces.
- **Clean beveled indicator:** `mini_gyroscope_indicator.png` with outward-only faces, also rendered in
  `REDSTONE_OFF` on the item (`display.gui` scale `0.9`).

## Workflow

```powershell
node blockbench/mini_gyroscope/export-assets.mjs
node blockbench/mini_gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
