# Passive Gyroscope — Blockbench source

Follows [`docs/visual-design-guide.md`](../../docs/visual-design-guide.md), approved design line **A — inertial flywheel in double-bearing cradle**.

## Design rules

- **100% official Iron + Brass palette.** No copper, no ceramic, no emissive LED — visually unmistakable as a zero-power mechanical damper.
- **Double-bearing cradle.** Solid bolted industrial-iron mounting base (`y=0`, no shaft bore), four riveted corner columns, top perimeter frame with a central bearing bridge (`top_bridge`), bottom and top brass-bushed bearing collars (`y 2..3` and `y 13..14`), and a continuous `2×2` internal steel axle.
- **Heavy cast-iron inertial flywheel.** Dark industrial-iron chamfered octagonal rim (`4..12, y 6..10`, centre `(8,8,8)`, `ROTOR_DROP = 0`, 13 cubes) accented with brass calibration counterweights, brass spokes, brass hub bushings, and a bright brass balance mark on the north face so slow damping motion stays readable.
- **Clearance.** Rotor sweep is $\sqrt{24} \approx 4.899\text{ px}$. Closest outer fixed faces are `base_floor` (`y=2`) and `top_bridge` (`y=14`), both `6.00 px` from `(8,8,8)`, leaving **1.101 px** of full spherical clearance.

## Workflow

```powershell
node blockbench/passive_gyroscope/export-assets.mjs
node blockbench/passive_gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
