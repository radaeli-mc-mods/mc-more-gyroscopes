# Changelog

## [Unreleased]

### Added

- **Gyro Controller** — One per ship. Sets a target tilt on the X and Z axes, and a yaw mode: Free, Damp or Hold heading. Pick a response preset (Gentle, Balanced or Firm), or tune omega and damping yourself in Advanced mode, up to the limits set in the server config. A strength limit caps how much of the ship's gyroscope power it uses. The screen has a Simple and an Advanced view. If a ship has more than one controller, the extras show as inactive in goggles.
- **Gyroscope config screen** — Right-click a gyroscope with an empty hand to switch it on or off and set its X and Z stiffness. Neighbouring redstone still applies and wins when it is stronger. A Gyro Controller on the ship overrides the gyroscope's own stiffness.
- **Public API** — `com.radaeli.createmoregyroscopes.api` (`GyroControlApi`, `AttitudeCommandTarget`, `GyroStatus`) lets addons command a ship's attitude and read its status.

### Changed

- R-Ui Lib is now a required dependency on the client.
- **New screen look** — Gyroscope and Gyro Controller screens now use the mod's own industrial iron theme: a riveted iron frame, a brass rotor in the title that spins with your fleet, brass section titles and bevelled iron buttons.
- **Gyro Controller look** — The controller is now a master gimbal: two brass rings between iron posts tilt to the attitude you command, and a small rotor spins while the controller is flying a ship.
- **Inline Gyroscope look** — The spinning part is now a heavy brass flywheel, with a taller rim, counterweights and thicker spokes.

### Notes

- Using these gyroscopes together with Aeroworks gyroscopes on the same ship is not recommended: each mod controls the ship on its own.

## [0.1.0-beta.1] - 2026-11-29 - Initial release

### Added

- **Gyroscope** — A full-size (single block) stabilizer with an open frame and the strongest leveling support for airships.
- **Slab Gyroscope** — A half-height stabilizer that fits into decks and under low ceilings.
- **Inline Gyroscope** — A stabilizer that fits into a shaft line and passes rotation through to machinery on the other side.
- **Mini Gyroscope** — A compact stabilizer that mounts on any face and fits into tight spaces.
