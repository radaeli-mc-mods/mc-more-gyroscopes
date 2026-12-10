# Mini Gyroscope — Blockbench source

Follows the mandatory [visual design guide](../../docs/visual-design-guide.md), revised mini line A: an exposed
heavy brass rotor on a compact iron bearing foot. The approved revision removes the external frame, uprights and pThe floor-mounted silhouette is **8×10×8 block pixels** (design review of 2026-12-10, "tall rotor"). The
**8×2×8** foot is a full 2 px iron ring around the 6×6 socket: a brass bushing on top clamped by riveted iron
corners, a lit lip over the dark groove of the X/Z redstone strips (y 0..1) and a brass socket ring on the mounting
face. Signal reading is unchanged.

The rotor carries the inline flywheel's mass: a 4 px rim (y 6..10) closed into an octagon by four brass
counterweights, 2 px tall spokes and an iron hub with brass bushing faces, 13 cubes centred at (8,8,8). Create's
real half shaft is shortened at runtime to **6 px**, keeping its 4×4 cross-section and mounting end, and meets the
hub at y 6. The same transform is used for the item, vanilla renderer and Flywheel mesh. No Create model or texture
is copied into our assets or source.

The rotor's spherical sweep is √24 ≈ 4.899 px. The closest fixed point, the inner top edge of the foot, is
√45 ≈ 6.708 px away, leaving **1.809 px**, including full attitude compensation on every mount.

The rotor turns with its mount (`GyroscopePose.rotorRest`), so at rest it is coaxial with the shaft on every face,
and gimbal compensation applies on top of that attitude. Selection/collision covers the foot and neutral rotor
together: 10 px along the mounting axis with an 8×8 px cross-section, on every face.
The rotor can extend beyond its neutral outline while turning, and remains within the block cell.

ell.

| File | Purpose |
| --- | --- |
| `mini_gyroscope.bbmodel` | Source of truth: Java Block, Box UV off, embedded 32×32 textures, 8 fixed and 13 rotor cubes. |
| `create-base-model.mjs` | Historical first bootstrap; refuses to overwrite an existing source. |
| `refine-compact-model.mjs` | One-time guarded revision of the original 25-cube workshop source, preserving its rotor and embedded rotor texture. Refuses to run on the compact revision. |
| `lower-internal-shaft.mjs` | One-time guarded revision of the 17-cube compact source: rebated plate and rotor lowered another pixel for the 4 px shaft. |
| `heavy-rotor-revision.mjs` | One-time guarded revision of the 21-cube compact source into the heavy rotor and full 2 px foot. Refuses to run again. |
| `export-assets.mjs` | Mechanical export of the saved source into base, rotor, indicator and three PNGs. |
| `render-preview.mjs` | Local renders of all mounts, spin, compensation, top, underside, shaft connection and iron comparison. |

The source stores the rotor at its placed position, centred in the block: `ROTOR_DROP = 0` and
`GyroscopePose.rotorOffset` is zero for the mini. Resource tests check full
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
