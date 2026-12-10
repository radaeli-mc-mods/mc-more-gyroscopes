<span align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/title.png" alt="Create Aeronautics: More Gyroscopes, an addon for Create Aeronautics" width="1600"></span>

<p align="center" style="text-align: center;">This project is under development!</p>

<span align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/overview.png" alt="Keep your build level with four shaft-powered gyroscope shapes for Minecraft 1.21.1 on NeoForge" width="1600"></span>

<p align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/gyroscopes.png" alt="Four gyroscope variants: full-size Gyroscope, Slab Gyroscope, Inline Gyroscope and Mini Gyroscope" width="1600"></p>

<p align="center" style="text-align: center;"><img src="https://raw.githubusercontent.com/radaeli-mc-mods/mc-more-gyroscopes/main/docs/gallery/media-kit/roadmap.png" alt="Roadmap: Power and Gyro Controller in progress, followed by integrations" width="1600"></p>

## Gyro Controller

Place one **Gyro Controller** on a ship to steer all its gyroscopes at once. Right-click it to open its screen.

- **Target tilt:** hold a chosen X and Z angle instead of staying level.
- **Yaw:** Free, Damp, or Hold heading.
- **Response:** Gentle, Balanced or Firm presets, or tune omega and damping in Advanced mode. Both are capped by the server config. A strength limit caps how much gyroscope power it uses.
- **Redstone Links:** open the **Redstone Links** page of the screen to drive its settings from Create Redstone Links. Each analog channel (target X and Z, X and Z stiffness, target heading, authority limit) has an **increase** and a **decrease** link, each a pair of frequency items, and its own **step**: the change per point of redstone power. The value becomes the stored setting plus (increase power − decrease power) × step, and a preview shows the swing and the values the step can reach (step 2° gives ±30°).
- **One per ship:** extra controllers show as inactive in goggles.

With a controller on the ship, its stiffness overrides the individual gyroscopes. Without one, gyroscopes behave as before. Right-click a gyroscope with an empty hand to switch it on or off and set its X and Z stiffness; neighbouring redstone still applies and wins when stronger.

Addons can drive the controller through the public API in `com.radaeli.createmoregyroscopes.api`.

**Requirements:** the Gyro Controller screen needs **R-Ui Lib** on the client.

**Not recommended:** mixing these gyroscopes with Aeroworks gyroscopes on the same ship. Each mod controls the ship on its own.

## Credits

Thanks to **mred231**, creator of **Create: Aeroworks**. This mod adapts the gyroscope code from Create: Aeroworks 1.5.0 under the MIT License. [Original mod](https://www.curseforge.com/minecraft/mc-mods/create-aeroworks) · [mred231’s projects](https://www.curseforge.com/members/mred231/projects)

