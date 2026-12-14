# Mini Battery Gyroscope — Blockbench source

Follows [`docs/visual-design-guide.md`](../../docs/visual-design-guide.md), approved design line **A — vertical battery cell + mini wound motor**.

## Design rules

- **8×12×8 compact autonomous silhouette** (mounts on all 6 faces, no Create shaft).
- **3-layer modeled FE battery (`y 0..4`).** Bottom iron cap (`y 0..1`) with copper FE charging pad underneath and dark X/Z redstone grooves; copper battery cell body (`y 1..3`) with riveted iron corner posts and a 6-px dark recessed gauge bezel on all four sides (`y 2..3`); riveted iron top cap (`y 3..4`) with ceramic isolator ring.
- **Mini wound copper motor (`y 4..6`) + internal `2×2` steel spindle (`y 6..8`).** Connects the battery cell cleanly to the heavy 13-cube brass rotor (`y 8..12`, centre `(8,10,8)`, `ROTOR_DROP = 2`).
- **Emissive 6-segment battery progress bar.** `battery_segment.json` renders 6 crisp 1×1 segments across all four faces at `LightTexture.FULL_BRIGHT` (green > 55%, amber 21–55%, red ≤ 20% blinking when ≤ 15%, dark unlit when empty).
- **Clearance.** Rotor sweep is $\sqrt{24} \approx 4.899\text{ px}$. Closest outer battery face is `bat_cap` at `y=4` (`6.00 px` from `(8,10,8)`), leaving **1.101 px** of full spherical clearance on every mount.

## Workflow

```powershell
node blockbench/mini_battery_gyroscope/export-assets.mjs
node blockbench/mini_battery_gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```
