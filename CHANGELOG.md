# Changelog

## [0.3.0-beta.2] - 2026-12-10

### Changed

- **Mini Gyroscope look** — A heavier brass rotor with a taller rim, counterweights and brass bushings sits on a sturdier bearing foot, and the block is now 10 px tall instead of 8.
- **Mini Gyroscope on walls** — Its rotor now faces out along the shaft instead of lying flat beside it.
- **Slab Gyroscope look** — Its brass rotor is closed into a solid wheel by counterweights, and the hub gets brass bushings.

## [0.3.0-beta.1] - 2026-12-10

### Added

- **Redstone Link control for the Gyro Controller** — A new Redstone Links page lets increase and decrease signals move the target tilt, stiffness, heading and strength limit, with a step per channel and a preview of the range. The swashplate and the main screen follow the signal, and your own setting returns when it stops. Each link's two frequencies are red and blue slots: drag an item onto them from your inventory or from JEI, and right-click a slot to empty it.

### Changed

- R-Ui Lib 0.14.0 or newer is now required on the client.

## [0.2.0-beta.1] - 2026-12-09

### Added

- **Gyro Controller** — One per ship: sets a target tilt on X and Z and a yaw mode (Free, Damp or Hold heading), with response presets or Advanced tuning within the server limits. Its brass swashplate tilts toward the commanded attitude and turns while it flies a ship.
- **Gyroscope config screen** — Right-click a gyroscope with an empty hand to switch it on or off and set its X and Z stiffness; a Gyro Controller on the ship overrides it.
- **Public API** — `com.radaeli.createmoregyroscopes.api` lets addons command a ship's attitude and read its status.

### Changed

- The mod's screens use a riveted industrial iron theme, and their title stays in place while the content scrolls.
- The Inline Gyroscope now spins a heavy brass flywheel.
- R-Ui Lib is now a required dependency on the client.

### Notes

- Using these gyroscopes together with Aeroworks gyroscopes on the same ship is not recommended: each mod controls the ship on its own.

## [0.1.0-beta.1] - 2026-11-29 - Initial release

### Added

- **Gyroscope** — A full-size (single block) stabilizer with an open frame and the strongest leveling support for airships.
- **Slab Gyroscope** — A half-height stabilizer that fits into decks and under low ceilings.
- **Inline Gyroscope** — A stabilizer that fits into a shaft line and passes rotation through to machinery on the other side.
- **Mini Gyroscope** — A compact stabilizer that mounts on any face and fits into tight spaces.
