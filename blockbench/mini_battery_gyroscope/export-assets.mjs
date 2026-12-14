// Mechanical export of the saved mini_battery_gyroscope.bbmodel (no regeneration):
//   models/block/mini_battery_gyroscope/base.json            3-layer battery cell + mini wound motor + 2x2 axle
//   models/block/mini_battery_gyroscope/rotor.json           heavy brass rotor shifted down ROTOR_DROP px
//   models/block/mini_battery_gyroscope/indicator.json       X/Z redstone strip over x 5..11, y 0..1
//   models/block/mini_battery_gyroscope/battery_segment.json 1x1 emissive progress-bar segment (drawn x6 on 4 sides)
//   textures/block/mini_battery_gyroscope_{caps,sides,rotor}.png
import { writeFileSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

// Must match GyroscopePose.MINI_BATTERY_ROTOR_OFFSET (2 / 16 away from mount on all 6 faces).
export const ROTOR_DROP = 2;

const root = new URL('./', import.meta.url);
const projectUrl = new URL('mini_battery_gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
const isRotor = c => c.name.startsWith('rotor_');

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'mini_battery_gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({ projectUrl, assetsUrl, model: 'mini_battery_gyroscope/rotor', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify' });

const strip = (z, side) => ({ from: [5, 0, z], to: [11, 1, z],
  faces: { [side]: { uv: [0, 0, 6, 1], texture: '#strip' } } });
const indicator = { textures: { particle: 'minecraft:block/white_concrete', strip: 'minecraft:block/white_concrete' },
  elements: [strip(3.99, 'north'), strip(12.01, 'south')] };
writeFileSync(new URL('models/block/mini_battery_gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);

// Single 1x1 outward-facing segment on the north gauge slot (x 5..6, y 2..3, z 3.99).
// Runtime draws 6 segments (translated along +x by i/16) across all four faces (rotated 0/90/180/270 around Y).
const segment = {
  textures: { particle: 'minecraft:block/white_concrete', bar: 'minecraft:block/white_concrete' },
  elements: [{ from: [5, 2, 3.99], to: [6, 3, 3.99], faces: { north: { uv: [0, 0, 1, 1], texture: '#bar' } } }],
};
writeFileSync(new URL('models/block/mini_battery_gyroscope/battery_segment.json', assetsUrl), `${JSON.stringify(segment, null, 2)}\n`);

console.log(`Exported mini_battery_gyroscope: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes.`);
