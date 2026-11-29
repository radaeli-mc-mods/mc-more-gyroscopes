// Mechanical export of the saved source; never regenerate the bootstrap here.
import { writeFileSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

// Must match GyroscopePose.MINI_ROTOR_LIFT: saved centre y 6, runtime partial centre y 8.
// Negative drop lifts the compact source by 2 px; the runtime offset lowers it again.
export const ROTOR_DROP = -2;
const root = new URL('./', import.meta.url);
const projectUrl = new URL('mini_gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
const isRotor = c => c.name.startsWith('rotor_');
const base = exportBlockModel({ projectUrl, assetsUrl, model: 'mini_gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({ projectUrl, assetsUrl, model: 'mini_gyroscope/rotor', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify' });
// Runtime draws this pair again after a 90-degree turn for X. Only the outward face is needed.
const strip = (z, side) => ({ from: [5, 0, z], to: [11, 1, z],
  faces: { [side]: { uv: [0, 0, 6, 1], texture: '#strip' } } });
const indicator = { textures: { particle: 'minecraft:block/white_concrete', strip: 'minecraft:block/white_concrete' },
  elements: [strip(3.99, 'north'), strip(12.01, 'south')] };
writeFileSync(new URL('models/block/mini_gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);
console.log(`Exported mini: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes.`);
