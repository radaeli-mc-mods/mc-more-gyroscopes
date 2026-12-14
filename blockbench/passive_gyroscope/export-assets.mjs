// Mechanical export of the saved passive_gyroscope.bbmodel (no regeneration):
//   models/block/passive_gyroscope/base.json      double-bearing iron cradle + continuous 2x2 axle
//   models/block/passive_gyroscope/rotor.json     heavy cast-iron + brass inertial flywheel centred at (8,8,8)
//   models/block/passive_gyroscope/indicator.json X/Z redstone strip over x 5..11, y 1..2
//   textures/block/passive_gyroscope_{caps,sides,rotor}.png
import { writeFileSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

export const ROTOR_DROP = 0;

const root = new URL('./', import.meta.url);
const projectUrl = new URL('passive_gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
const isRotor = c => c.name.startsWith('rotor_');

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'passive_gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({ projectUrl, assetsUrl, model: 'passive_gyroscope/rotor', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify' });

const strip = (z, side) => ({ from: [5, 1, z], to: [11, 2, z],
  faces: { [side]: { uv: [0, 0, 6, 1], texture: '#strip' } } });
const indicator = { textures: { particle: 'minecraft:block/white_concrete', strip: 'minecraft:block/white_concrete' },
  elements: [strip(-0.01, 'north'), strip(16.01, 'south')] };
writeFileSync(new URL('models/block/passive_gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);

console.log(`Exported passive_gyroscope: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes.`);
