# Electric Gyroscope — Blockbench source

Follows [`docs/visual-design-guide.md`](../../docs/visual-design-guide.md), approved design line **A — open lattice + wound motor**.

## Design rules

- **3D wound electric motor at the axle base.** A `6×3×6` horizontal copper coil drum (`y 1..4`) clamped by two riveted industrial-iron stator yokes sits over the recessed FE floor (`y 0..1`). A copper-banded bearing collar with a brass top bushing (`y 4..5`) and an internal `2×2` steel spindle (`y 5..8`) connect the motor cleanly to the rotor hub.
- **No external Create shaft.** The bottom mounting face (`y=0`) is a closed iron frame around a Create-copper FE terminal plate with a ceramic insulator ring and brass contact pin.
- **Emissive blinking status LED.** A dark recessed `2×1` bezel on each side of the base (`x 12..14` in composite side coords, `y 1..2`) carries `led.json`, rendered fullbright by `PoweredGyroRenderer` (green blink when FE is healthy, fast amber blink on brownout, dim when unpowered/disabled).
- **Clearance.** Rotor (`4..12, y 8..12`, centre `(8,10,8)`, 13 cubes) has spherical sweep $\sqrt{24} \approx 4.899\text{ px}$. Closest outer fixed point is the wound motor drum top at `y=4` (`6.00 px` away), leaving **1.101 px** of full spherical clearance.

## Workflow

```powershell
node blockbench/electric_gyroscope/export-assets.mjs
node blockbench/electric_gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
