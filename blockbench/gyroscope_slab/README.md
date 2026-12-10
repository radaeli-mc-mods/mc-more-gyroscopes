# Slab Gyroscope Blockbench source

The [visual design guide](../../docs/visual-design-guide.md) specifies line **B, armoured housing**. The
16×8×16 px half-block frame has four riveted corners and four 8×4 px inspection windows. Its open well
frames a stepped brass rotor: a 2 px rim closed into an octagon by four brass counterweights, 2 px spokes
and an iron hub with brass bushing faces (13 cubes, design review of 2026-12-10). A taller or wider rim would
break the 1 px clearance to the riveted corners. The shaft connection is visible through the windows and
through a 6×6 px mounting socket with a brass lip.

The source is floor-mounted. The ceiling blockstate flips the housing, while `GyroscopePose` places the
rotor 2 px toward the mount in both orientations. The exporter raises the rotor from y 6 to y 8 so it can
spin and gimbal around the centre of the exported model. The 4×4 Create half shaft is shortened to 4 px
along its length in the item renderer, vanilla block renderer and Flywheel visual. Its mounting end stays
at the block face and its inner end meets the hub in the neutral pose.

The rotor's spherical sweep reaches √21 px from its centre. The closest fixed corners are √32 px away,
leaving **1.074 px** of clearance throughout the spin and tilt. The selection and collision envelope
occupies the mounted half of the block. The dedicated indicator model places the X/Z signal strips
over the four sill grooves at y 1..2.

| File | Purpose |
| --- | --- |
| `gyroscope_slab.bbmodel` | Java Block source with Box UV off, 32 px resolution and three original embedded textures. |
| `create-base-model.mjs` | First bootstrap. It refuses to overwrite the saved source. |
| `heavy-rotor-revision.mjs` | One-time guarded revision of the 18 + 9 cube source: counterweights and hub bushings. Refuses to run again. |
| `export-assets.mjs` | Mechanical export of the base, rotor, indicator and three PNGs. |
| `render-preview.mjs` | Review renders covering the well, windows, socket, tilt, floor and ceiling mounts, and industrial iron comparison. |

Edit the `.bbmodel` in Blockbench, then regenerate the JSON and PNG files using the exporter. Previews
read the ignored `reference/` directory for Create's real shaft and industrial iron.

```powershell
node blockbench/gyroscope_slab/export-assets.mjs
node blockbench/gyroscope_slab/render-preview.mjs
.\gradlew.bat build
.\gradlew.bat runClient -PclientSmokeTest
```

The resource tests check the cube budget, swept clearance and texture references. Pose tests check the
rotor centre and shaft transforms. The client smoke checks baked bounds and captures the powered floor
and ceiling mounts, the free socket, the open well and the inventory in `runs/client-smoke/screenshots/`.
