# Inline Gyroscope — Blockbench source

Source project (`blockbench/inline_gyroscope/inline_gyroscope.bbmodel`) for
`create_more_gyroscopes:inline_gyroscope`, following design line A ("open spool", `14×14×16 px`) in
[`docs/visual-design-guide.md`](../../docs/visual-design-guide.md) and
[`docs/polishing/inline_gyroscope.md`](../../docs/polishing/inline_gyroscope.md).

## Geometry and materials

- **Smooth mirrored 2-px side rails:** `rail_west` and `rail_east` (`2×12×2`) use the exact mirrored 2-px
  column profile of the standard `gyroscope` (dark-mid `3`/`4` outer corner seamless across faces + bright
  modulated `8→7→6` inner bevel, rivets strictly on the flange corners).
- **Unified industrial iron flanges:** `14×14` flanges with dark-mid outer border, bright modulated inner
  bevel, subtle cast-iron plate modulation, and beveled machined brass collar lip around the `6×6` through-shaft bore.
- **Clean continuous brass flywheel & coaxial motion trails:** 13-cube heavy octagonal flywheel (`10×10×4`,
  `ROTOR_DROP = 0`, radial sweep `√34 ≈ 5.831 px`, clearance `1.240 px`) without the dark balance stripe,
  staying mechanically locked to the shaft (`shaftRadians`) with translucent golden trailing afterimages above `64 RPM`.
- **Clean beveled flange indicators:** `inline_gyroscope_indicator.png` with outward-only faces on both
  flanges, also rendered in `REDSTONE_OFF` on the item.

## Workflow

```powershell
node blockbench/inline_gyroscope/export-assets.mjs
node blockbench/inline_gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
