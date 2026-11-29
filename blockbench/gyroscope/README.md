# Gyroscope (standard) — Blockbench source

Follows [`docs/visual-design-guide.md`](../../docs/visual-design-guide.md) (mandatory for any appearance change).

Design line C, "open lattice": an industrial-iron girder cage (base frame with a cross of stubs, four girder
columns, top frame) around a brass spoked rotor. Mini uses revised line A ([compact open rotor](../mini_gyroscope/README.md));
slab line B (armoured housing) is not done yet.

## Design rules

- **The mechanism stays visible.** The cage is open on all six sides; the rotor spins in the middle.
- **The shaft link reads with or without a shaft.** Create's half shaft, which `GyroscopeRenderer` and
  `GyroscopeVisual` always draw from the mount face to the block centre, is the exposed spindle: it rises from the
  bearing collar (iron housing, brass bushing on top) to the rotor hub at y 8. Seen from below, a brass ring frames
  the socket the shaft enters.
- **Materials.** Industrial iron, using the ramp of Create's `industrial_iron_block`, for everything static. Brass
  marks the precision parts (rotor, bushings). The dark slot on the base (x 5..11, y 1..2 on all four sides) sits
  under the redstone strips that show the X and Z inputs.
- **Clearance.** The rotor (rim 12×12 with chamfered corners, sweep radius ≈ 7.2 px) turns about its own centre while
  the ship tilts; the columns' inner corners are 8.5 px from the axis.

## Files

| File | Role |
| --- | --- |
| `gyroscope.bbmodel` | Source of truth (Java Block, textures embedded). Frame cubes plus `rotor_*` cubes in their world position. |
| `create-base-model.mjs` | One-off bootstrap of geometry and pixel art. **Do not rerun over a source refined in Blockbench.** |
| `export-assets.mjs` | Exports `models/block/gyroscope/{base,flywheel,indicator}.json` and `textures/block/gyroscope_{caps,sides,rotor}.png`. |
| `render-preview.mjs` | Flat-lit review renders in `previews/`, with Create's shafts (needs `reference/`, outside git). |

The exporter moves the `rotor_*` cubes down `ROTOR_DROP` (2 px) into `flywheel.json`;
`GyroscopePose.STANDARD_ROTOR_LIFT` puts them back. Change both together.

## Workflow

```powershell
node blockbench/gyroscope/export-assets.mjs
node blockbench/gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```

`reference/` holds Create textures and models extracted from the Create jar for previews only; Create's assets are
All Rights Reserved and never enter the repository or the `.bbmodel`.
