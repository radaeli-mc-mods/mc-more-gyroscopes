# Changelog

## [Unreleased]

### Added

- **Redstone Link channels on the Gyro Controller** — A new Redstone Links page (behind one key on the main screen) wires Create Redstone Links to the controller's analog settings: target X and Z, X and Z stiffness, target heading and authority limit. Each channel has an increase and a decrease link (a pair of frequency items each) and its own step, the change per point of redstone power, with a live preview of the swing and the range it reaches. The wiring is saved with the controller; the stored setting is never overwritten, so releasing the signal restores it. The swashplate follows the applied target, and the main screen shows the applied value next to the stored one (for example `+12.0° → +22.0°`) while a link is moving it.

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
