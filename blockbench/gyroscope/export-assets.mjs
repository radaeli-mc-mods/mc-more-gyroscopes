// Mechanical export of the saved gyroscope.bbmodel (no regeneration):
//   models/block/gyroscope/base.json      frame cubes, with cullfaces on the block boundary
//   models/block/gyroscope/flywheel.json  rotor_* cubes, moved down ROTOR_DROP px (GyroscopePose.rotorOffset adds it back)
//   models/block/gyroscope/indicator.json redstone strip over the slot painted on the base (tinted at runtime)
//   textures/block/gyroscope_{caps,sides,rotor}.png
//   node blockbench/gyroscope/export-assets.mjs
import { writeFileSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

// Must match GyroscopePose.STANDARD_ROTOR_LIFT (2 / 16).
export const ROTOR_DROP = 2;

const root = new URL('./', import.meta.url);
const projectUrl = new URL('gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
const isRotor = c => c.name.startsWith('rotor_');

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({ projectUrl, assetsUrl, model: 'gyroscope/flywheel', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify' });

// The strip sits 0.01 px proud of the north and south faces of the base, over the slot at x 5..11, y 1..2.
// GyroscopeRenderer draws it twice (Z and X tilt, the second turned 90 degrees) and tints it by signal.
const strip = z => ({ from: [5, 1, z - 0.01], to: [11, 2, z + 0.01], faces: Object.fromEntries(
  ['north', 'east', 'south', 'west', 'up', 'down'].map(side => [side, { uv: [0, 0, 6, 1], texture: '#strip' }])) });
const indicator = { textures: { particle: 'minecraft:block/white_concrete', strip: 'minecraft:block/white_concrete' },
  elements: [strip(0), strip(16)] };
writeFileSync(new URL('models/block/gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);

console.log(`Exported gyroscope: base ${base.cubes} cubes, flywheel ${rotor.cubes} cubes; ${base.textures.concat(rotor.textures).join(', ')}.`);
