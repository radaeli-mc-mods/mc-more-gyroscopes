<p align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/hero.png" alt="Create Aeronautics: More Gyroscopes" width="1600"></p>

<p align="center" style="text-align: center;">An addon for <b>Create Aeronautics</b></p>

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/section-titles/what_it_is.png" alt="WHAT IT IS?" width="240"></p>

Give your airship a steadier ride, even when there’s barely room for a shaft. **Create Aeronautics: More Gyroscopes** adds **seven gyroscopes** for decks, shaft lines and tight spaces.

Use rotation, Forge Energy or a rechargeable battery to keep a ship level. Fit a passive flywheel to damp unwanted spin, or add a **Gyro Controller** to set a target tilt and hold a heading.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/section-titles/what_can_it_do.png" alt="WHAT CAN IT DO?" width="240"></p>

<p align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/kinetic.png" alt="Shaft-powered stabilizers: Gyroscope, Slab Gyroscope, Inline Gyroscope, Mini Gyroscope" width="1600"></p>

- **Power** comes from a **Create Shaft**. The **Inline Gyroscope** passes rotation through to the next machine.
- **Placement** depends on the block. Mount the **Gyroscope** or **Slab Gyroscope** on a floor or ceiling, the **Inline Gyroscope** along any shaft axis, or the **Mini Gyroscope** on any face.
- **Tuning** trades leveling strength for stress. At `256 RPM`, the defaults are **Gyroscope** `100% / 4,096 SU`, **Slab** `50% / 2,048 SU`, **Inline** `75% / 3,072 SU` and **Mini** `25% / 1,024 SU`.

<p align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/shaftless.png" alt="Stabilizers that work without a shaft: Electric Gyroscope, Mini Battery Gyroscope, Passive Gyroscope" width="1600"></p>

- **Power** the **Electric Gyroscope** with Forge Energy, connect a Forge Energy source to recharge the **Mini Battery Gyroscope**, or fit a **Passive Gyroscope** for damping without a power supply.
- **Placement** works on floors and ceilings for **Electric** and **Passive**, and on any face for **Mini Battery**.
- **Tuning** depends on the job. **Electric** delivers the standard gyro’s leveling strength at up to `20 FE/t`. **Mini Battery** delivers `25%` at up to `5 FE/t` and stores `90,000 FE`. **Passive** damps pitch, roll and yaw.

<p align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/controller.png" alt="Gyro Controller with a brass swashplate in a riveted housing" width="1600"></p>

- **Power** comes from the gyroscopes already running on your ship.
- **Placement** only takes a block on the ship. One **Gyro Controller** is active per ship. **Engineer’s Goggles** show which controller is active.
- **Tuning** covers target tilt, response, strength and yaw. Pick **Gentle**, **Balanced** or **Firm**, or open **Advanced** for finer control. Use **Redstone Links** to adjust the target tilt, axis strength, heading and strength limit in flight.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/section-titles/how-do-i-use-it.png" alt="HOW DO I USE IT?" width="440"></p>

1. **Install a gyroscope** on your Aeronautics build where its shaft or power connection can reach.
2. **Power the block and assemble the ship.** Give kinetic gyroscopes rotation or supply Forge Energy to the electric models. The **Passive Gyroscope** is ready once the ship is assembled.
3. **Right-click with an empty hand** to switch a gyro on or off and adjust **X strength** and **Z strength**. Check the result with **Engineer’s Goggles**.
4. **Add a Gyro Controller** for ship-wide control. Right-click it, choose a response preset, and set the target tilt or **Lock Heading**. An active controller takes over the individual strength settings. Use **Sneak + Right-click** with a **Wrench** to pick up a block.

> **Heads up** · Use one set of gyroscopes per ship. Aeroworks gyroscopes apply their own corrections when fitted alongside these.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/section-titles/can_i_config.png" alt="CAN I CONFIGURE IT?" width="440"></p>

Edit `config/create_more_gyroscopes-common.toml` in your game or server directory.

| Option | Side | Default | What it does |
| :--- | :--- | :--- | :--- |
| `referenceRpm` / `stressImpact` | Common | `256 RPM` / `16 SU per RPM` | Sets when shaft-powered gyros reach full strength and their base stress cost |
| `omegaTarget` / `dampingRatio` | Common | `3.0` / `0.9` | Tunes how quickly the ship corrects its tilt and settles |
| `authorityPerUnit` / `yawDamping` | Common | `5000.0` / `1.0` | Sets base stabilization strength and resistance to yaw |
| `authorityMultiplier` / `stressMultiplier` | Common | Varies by block | Adjusts a gyroscope’s strength and, for kinetic blocks, stress cost |
| `electric.maxFePerTick` / `electric.idleFePerTick` / `electric.bufferCapacity` | Common | `20` / `2` / `500` | Sets the Electric Gyroscope’s full-load draw, idle draw and buffer |
| `mini_battery.maxFePerTick` / `mini_battery.idleFePerTick` / `mini_battery.batteryCapacity` / `mini_battery.maxChargeRate` | Common | `5` / `1` / `90,000` / `200` | Sets the Mini Battery Gyroscope’s draw, storage and charging rate |

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/section-titles/requirements.png" alt="REQUIREMENTS" width="340"></p>

- **Minecraft** `1.21.1`
- **Mod loader** NeoForge `21.1.236+`
- **Required** Create `6.0.10+`, Create Aeronautics `1.3+` and Sable `2.0.5+` below `2.1.0`
- **Required on the client** R-Ui Lib `0.14.0+`
- **Environment** Install More Gyroscopes on both client and server.

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/section-titles/found_a_bug.png" alt="FOUND A BUG?" width="240"></p>

Open a [GitHub issue](https://github.com/radaeli-mc-mods/mc-more-gyroscopes/issues) with the following information.

- Versions of Minecraft, NeoForge, Create, Create Aeronautics, Sable, R-Ui Lib and More Gyroscopes
- Which gyroscope you used, how it was mounted and powered, and what you were doing
- Your `latest.log` if the game crashed

---

<p align="center" style="background-color: #f7f1e8; text-align: center; padding-top: 6px;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/section-titles/can_i_use.png" alt="CAN I USE THIS IN A MODPACK?" width="440"></p>

Yes. **Create Aeronautics: More Gyroscopes** is licensed under **MIT** and can be included in public or private modpacks.

---

*Thanks to mred231, creator of Create: Aeroworks, whose work this addon builds on. [Original mod](https://www.curseforge.com/minecraft/mc-mods/create-aeroworks) · [Changelog](https://github.com/radaeli-mc-mods/mc-more-gyroscopes/blob/main/CHANGELOG.md)*
