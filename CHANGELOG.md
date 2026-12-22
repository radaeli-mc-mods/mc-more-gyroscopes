# Changelog

## [0.5.0] - 2026-12-22

### Changed

- **Unified industrial-iron visual overhaul** — Rebuilt all seven gyroscopes and the Gyro Controller to match Create's Industrial Iron Blocks, with beveled frames, smooth corner columns, corner-only rivets, and distinct material finishes for kinetic, electric, passive, and battery variants.
- **High-speed rotor visuals** — Removed the dark seam stripe from spinning brass rotors and added golden motion trails with faster visual spin above 64 RPM so high-speed gyroscopes read clearly from any angle.
- **Redstone indicators and item previews** — Replaced noisy redstone strips with clean beveled indicator bars that now also appear on gyroscope items in inventories.

## [0.4.1-beta.1] - 2026-12-16

### Fixed

- **Create Wrench on every block** — Holding a Wrench no longer opens the config screen, so it rotates the block where possible and Shift + right-click picks up all gyroscopes and the Gyro Controller; a Mini Battery Gyroscope keeps its charge.

## [0.4.0-beta.1] - 2026-12-14

### Added

- **Electric Gyroscope** — Runs on Forge Energy (default 20 FE/t at full load, 2 FE/t idle) with a configurable internal FE buffer (default 500 FE, at least 10× max draw; clears on break), an open industrial-iron frame with a wound copper motor, and an emissive blinking status LED.
- **Mini Battery Gyroscope** — Compact 8×12×8 autonomous stabilizer that mounts on any face without a shaft. Stores 90,000 FE by default (15 minutes at 5 FE/t max draw), drains only while on an active ship, keeps its charge when broken, and shows charge on a 6-segment emissive bar, the item bar, and Engineer's Goggles.
- **Passive Gyroscope** — Zero-energy cast-iron flywheel in a double-bearing cradle that damps pitch, roll, and yaw rotation without adding active leveling force.

## [0.3.0-beta.2] - 2026-12-10

### Added

- **Redstone Link control for the Gyro Controller** — Redstone signals can raise or lower the target tilt, stiffness, heading and strength limit, and your own setting returns when they stop. Frequencies are set by dragging items from your inventory or JEI.

### Changed

- **Mini and Slab Gyroscope looks** — Both get heavier brass rotors with counterweights and bushings, and the Mini is now 10 px tall instead of 8.
- **Mini Gyroscope on walls** — Its rotor now faces out along the shaft instead of lying flat beside it.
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
