// Mechanical export of the saved electric_gyroscope.bbmodel (no regeneration):
//   models/block/electric_gyroscope/base.json      frame + central wound motor + 2x2 internal spindle
//   models/block/electric_gyroscope/rotor.json     rotor_* cubes shifted down ROTOR_DROP px
//   models/block/electric_gyroscope/indicator.json X/Z redstone strip over x 5..11, y 1..2
//   models/block/electric_gyroscope/led.json       emissive blinking LED on all 4 base faces (x 12..14, y 1..2)
//   textures/block/electric_gyroscope_{caps,sides,rotor}.png
import { writeFileSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

// Must match GyroscopePose.ELECTRIC_ROTOR_OFFSET (2 / 16 away from mount).
export const ROTOR_DROP = 2;

const root = new URL('./', import.meta.url);
const projectUrl = new URL('electric_gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
const isRotor = c => c.name.startsWith('rotor_');

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'electric_gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({ projectUrl, assetsUrl, model: 'electric_gyroscope/rotor', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify' });

const strip = (z, side) => ({ from: [5, 1, z], to: [11, 2, z],
  faces: { [side]: { uv: [0, 0, 6, 1], texture: '#strip' } } });
const indicator = { textures: { particle: 'minecraft:block/white_concrete', strip: 'minecraft:block/white_concrete' },
  elements: [strip(-0.01, 'north'), strip(16.01, 'south')] };
writeFileSync(new URL('models/block/electric_gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);

// Emissive status LED sits 0.01 px proud of its dark recessed bezel on all four faces of the base.
// On north/east the composite side map runs right-to-left, so x 12..14 in map coordinates is [2..4] on north/east
// and [12..14] on south/west — matching the exact dark bezel painted in electric_gyroscope_sides.
const ledQuad = (from, to, side) => ({ from, to, faces: { [side]: { uv: [0, 0, 2, 1], texture: '#led' } } });
const led = {
  textures: { particle: 'minecraft:block/white_concrete', led: 'minecraft:block/white_concrete' },
  elements: [
    ledQuad([2, 1, -0.01], [4, 2, -0.01], 'north'),
    ledQuad([12, 1, 16.01], [14, 2, 16.01], 'south'),
    ledQuad([-0.01, 1, 12], [-0.01, 2, 14], 'west'),
    ledQuad([16.01, 1, 2], [16.01, 2, 4], 'east'),
  ],
};
writeFileSync(new URL('models/block/electric_gyroscope/led.json', assetsUrl), `${JSON.stringify(led, null, 2)}\n`);

console.log(`Exported electric_gyroscope: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes.`);
