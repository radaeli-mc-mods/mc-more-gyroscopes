# Inline Gyroscope — Blockbench source

Follows the mandatory [visual design guide](../../docs/visual-design-guide.md), line **A: open spool**, chosen
on 2026-11-29. Two iron bearing flanges and two lower rails frame an exposed brass rotor around a real
Create through-shaft. The cross-section is **14×14 block pixels**, with **16 px** along the shaft.

The source uses the Y axis, with its negative mounting face at y 0. Each flange occupies x/z 1..15 and is
2 px thick (y 0..2 and 14..16). A 6×6 socket and brass lip on each outer face make both connections readable.
The two 2×2 rails run along y 2..14 at x 1..3 / 13..15, z 1..3. They sit below the rotor on the Z-axis placement.
The fixed assembly has 18 cubes; all fully shared tile/rail contact faces are disabled.

The nine-cube rotor has a thin 10×10 stepped brass rim at y 7..9, four short spokes and a 6×6 iron hub at
y 6..10. The wider hub covers the 4×4 shaft without coplanar side faces. Its balance mark uses palette key `b`.
All three embedded textures are original 32×32 character-map pixel art using the shared palette.

The rotor is centred at (8,8,8). Export `ROTOR_DROP = 0` matches `GyroscopePose.rotorOffset(INLINE)`; the item,
vanilla renderer and Flywheel visual use this same centre. Inline spins with the kinetic shaft and does not
gimbal. Two real Create half shafts meet at the centre, at full length, without copying any Create assets.

The radial sweep is √34 ≈ 5.831 px. The nearest rail point is √50 ≈ 7.071 px from the shaft, giving
**1.240 px minimum clearance** throughout a full turn. The bearing flanges are at least 4 px away axially.
The same rigid assembly is oriented onto X/Y/Z. Selection and collision follow its 14×14×16 envelope.

Both flanges have dark signal grooves on all four outer edges. Their own `indicator.json` sits 0.01 px proud
of x/z 1 and 15, at y 0..1 and 15..16, with the two existing X/Z signal tints applied by the renderer.

| File | Purpose |
| --- | --- |
| `inline_gyroscope.bbmodel` | Source of truth: Java Block, Box UV off, 32 px resolution, embedded textures. |
| `create-base-model.mjs` | First bootstrap only; refuses to overwrite an existing source. |
| `export-assets.mjs` | Mechanical export of base, rotor, flange indicators and three PNGs. |
| `render-preview.mjs` | Local renders of all three axes, spin, both sockets, connected shafts, top/below/low views and iron comparison. |

```powershell
node blockbench/inline_gyroscope/export-assets.mjs
node blockbench/inline_gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```

Previews read the ignored `reference/` directory for Create shafts and industrial iron. These reference assets
must stay outside Git and the `.bbmodel`. After the bootstrap, edit the saved source rather than rerunning it;
exported JSON/PNG files are never hand-edited.

Resource tests check the swept-cylinder clearance, bearing openings and cube budget. Pose tests check the
shared centre and shaft-driven spin on every axis. The client smoke checks every baked state against its
collision bounds, tests powered passthrough on X/Y/Z, and captures connected/unconnected spools, open sockets,
powered flange strips and inventory items in its isolated test world.
