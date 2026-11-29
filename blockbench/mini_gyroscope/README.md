# Mini Gyroscope — Blockbench source

Follows the mandatory [visual design guide](../../docs/visual-design-guide.md), revised mini line A: an exposed
brass rotor on a compact iron bearing foot. The approved revision removes the external frame, uprights and pins.

The floor-mounted silhouette is **8×8×8 block pixels**, with an **8×2×8** foot. The 6×6 socket retains its brass
lip. The iron foot carries X/Z redstone strips at y 0..1; its recessed edges do not need to visually touch
adjacent redstone dust. Signal reading is unchanged.

Create's real half shaft is shortened at runtime to **4 px**, keeping its 4×4 cross-section and mounting end.
The same centred transform is used for the item, vanilla renderer and Flywheel mesh. No Create model or texture
is copied into our assets or source. The hub begins at y 4, the rim sits at y 5..7, and the rotor centre is (8,6,8).

The rotor's spherical sweep is √21 ≈ 4.583 px. The closest fixed point is √34 ≈ 5.831 px away, leaving
**1.248 px**, including full attitude compensation. The base has 1 px edge strips and 2 px corner caps, split
into twelve cubes with disabled contact faces; the unchanged nine rotor cubes are lowered by 4 px from the
previous workshop source.

Selection/collision covers the base and neutral rotor together. On a floor/ceiling this is 8×8×8 px. On walls,
the rotor remains upright, so the envelope is 10 px deep along the mounting axis with an 8×8 px cross-section.
The rotor can extend beyond its neutral outline while turning, and remains within the block cell.

| File | Purpose |
| --- | --- |
| `mini_gyroscope.bbmodel` | Source of truth: Java Block, Box UV off, embedded 32×32 textures, 12 fixed and 9 rotor cubes. |
| `create-base-model.mjs` | Historical first bootstrap; refuses to overwrite an existing source. |
| `refine-compact-model.mjs` | One-time guarded revision of the original 25-cube workshop source, preserving its rotor and embedded rotor texture. Refuses to run on the compact revision. |
| `lower-internal-shaft.mjs` | One-time guarded revision of the 17-cube compact source: rebated plate and rotor lowered another pixel for the 4 px shaft. |
| `export-assets.mjs` | Mechanical export of the saved source into base, rotor, indicator and three PNGs. |
| `render-preview.mjs` | Local renders of all mounts, spin, compensation, top, underside, shaft connection and iron comparison. |

The source stores the rotor at its placed position. `ROTOR_DROP = -2` lifts it by 2 px for the exported partial;
`GyroscopePose.MINI_ROTOR_LIFT = -2/16` restores its position towards the mount. Resource tests check full
spherical clearance against the fixed base on every mount; pose tests check shaft endpoints and width.
The client smoke compares collision bounds with the combined base and neutral rotor, and captures all mounts,
inventory items, connected/unconnected shaft views, the socket and powered X/Z strips.

```powershell
node blockbench/mini_gyroscope/export-assets.mjs
node blockbench/mini_gyroscope/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```

Previews need the ignored `reference/` directory with local Create shaft models/textures and industrial iron.
Those assets remain outside Git and the `.bbmodel`. Client screenshots are written to
`runs/client-smoke/screenshots/`; the smoke creates its own test world.
