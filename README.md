<!-- Pending: replace this heading with the logo from the CurseForge CDN once the project page has one. -->
<p align="center" style="text-align: center;"><b>Create: More Gyroscopes</b></p>

<p align="center" style="text-align: center;">An addon for <b>Create</b> and <b>Create Aeronautics</b></p>

<p align="center" style="background-color: #F4ECD0; text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-more-gyroscopes/main/docs/gallery/section-titles/what_it_is.png" alt="WHAT IT IS?" width="267"></p>

Your aircraft flies, but a bulky gyroscope block ruins the build. **Create: More Gyroscopes** gives you the same self-leveling behavior in **four shapes**, so you can pick the one that fits your floor, ceiling, shaft line or tiny corner.

Smaller shapes stabilize less and cost less stress. Mix them freely: all gyroscopes on a ship work together.

---

<p align="center" style="background-color: #F4ECD0; text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-more-gyroscopes/main/docs/gallery/section-titles/what_can_it_do.png" alt="WHAT CAN IT DO?" width="375"></p>

| Gyroscope | Footprint | Strength | Stress at 256 RPM |
|---|---|---|---|
| **Gyroscope** | Full block | 1 unit | 4096 SU |
| **Slab Gyroscope** | Half block | 0.5 units | 2048 SU |
| **Inline Gyroscope** | 14×14 px section, 16 px long | 0.75 units | 3072 SU |
| **Mini Gyroscope** | Half size in every direction | 0.25 units | 1024 SU |

### Gyroscope

**The full-size classic.**

- Mounts on the floor or the ceiling
- Takes a shaft on its mounting side
- Its flywheel stays level while the ship tilts

### Slab Gyroscope

**Flat enough to sit in a floor or ceiling.**

- Occupies only half a block
- Takes a shaft on its mounting side, hidden under the base plate

### Inline Gyroscope

**A gyroscope that lives inside your shaft line.**

- Works on all three axes
- Passes rotation through to whatever comes next
- Open iron bearings frame the spinning brass rotor
- Its shaft stays visible between both ends

### Mini Gyroscope

**For corners, details and small craft.**

- Sticks to any of the six faces
- Takes a shaft from the face it is mounted on
- Four of them match one full-size **Gyroscope**

---

<p align="center" style="background-color: #F4ECD0; text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-more-gyroscopes/main/docs/gallery/section-titles/how-do-i-use-it.png" alt="HOW DO I USE IT?" width="371"></p>

1. Place one or more gyroscopes on your build.
2. Power them with a Create shaft. They reach full strength at **256 RPM**, in either direction.
3. Assemble the ship. The gyroscopes level it and slow down unwanted turning.
4. Look at a gyroscope with **Engineer's Goggles** to see **Stability** and **Standard units: installed / needed**.
5. Apply redstone to release an axis: signals on the east or west side control **X**, signals on the north or south side control **Z**. No signal is full correction and strength 15 releases that gyroscope's share.

> **Heads up:** a gyroscope without power still counts toward the installed size and can weaken the whole ship in proportion to that size. Power all of them.

Gyroscopes only act on assembled ships. They always level toward the world's vertical and do not hold a heading. If you also use gyroscopes from **Aeroworks**, do not put both kinds on the same ship, because each mod controls the ship on its own.

---

<p align="center" style="background-color: #F4ECD0; text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-more-gyroscopes/main/docs/gallery/section-titles/can_i_config.png" alt="CAN I CONFIGURE IT?" width="479"></p>

Yes, in `config/create_more_gyroscopes-common.toml`. Restart the game or server after editing.

| Option (under `gyroscope`) | Default | What it does |
|---|---|---|
| `authorityPerUnit` | 5000 | Ship inertia one unit can stabilize |
| `referenceRpm` | 256 | Speed of full strength |
| `stressImpact` | 16 | Stress per RPM of the full-size gyroscope |
| `omegaTarget` | 3.0 | How quickly the ship is brought level |
| `dampingRatio` | 0.9 | How strongly oscillation is damped |
| `yawDamping` | 1.0 | How strongly turning is slowed |
| `feedForwardGain` | 1.0 | How much outside disturbance is cancelled |
| `feedForwardSmoothing` | 0.2 | How fast the disturbance estimate reacts |
| `slab.authorityMultiplier`, `slab.stressMultiplier` | 0.5 | Slab strength and stress |
| `inline.authorityMultiplier`, `inline.stressMultiplier` | 0.75 | Inline strength and stress |
| `mini.authorityMultiplier`, `mini.stressMultiplier` | 0.25 | Mini strength and stress |

---

<p align="center" style="background-color: #F4ECD0; text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-create-more-gyroscopes/main/docs/gallery/section-titles/requirements.png" alt="REQUIREMENTS" width="355"></p>

- Minecraft **1.21.1**
- NeoForge **21.1.236** or newer
- Create **6.0.10** or newer
- Create Aeronautics **1.3** or newer
- Sable **2.0.5** or newer, below 2.1

Install it on both the **client** and the **server**.

*The gyroscope control model is derived from Aeroworks by mred231 (MIT code). No Aeroworks assets are included.*
