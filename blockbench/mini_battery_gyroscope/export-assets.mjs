// Mechanical export of the saved mini_battery_gyroscope.bbmodel (no regeneration).
import { mkdirSync, writeFileSync } from 'node:fs';
import { exportBlockModel, png, NS } from '../_tools/bbtools.mjs';

export const ROTOR_DROP = 2;
const root = new URL('./', import.meta.url);
const projectUrl = new URL('mini_battery_gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
mkdirSync(new URL('models/block/mini_battery_gyroscope/', assetsUrl), { recursive: true });
const isRotor = c => c.name.startsWith('rotor_');

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'mini_battery_gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({
  projectUrl, assetsUrl, model: 'mini_battery_gyroscope/rotor', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify',
});

// Clean grayscale beveled indicator & bar-segment texture (16x16, zero concrete noise).
const indImg = Array.from({ length: 16 }, () => Array.from({ length: 16 }, () => '#c8c8c8'));
const indRow = ['#d8d8d8', '#ffffff', '#ffffff', '#ffffff', '#ffffff', '#d8d8d8'];
for (let x = 0; x < 6; x++) indImg[0][x] = indRow[x];
indImg[1][0] = '#ffffff';
writeFileSync(new URL('textures/block/mini_battery_gyroscope_indicator.png', assetsUrl), png(indImg));

const indicator = {
  textures: {
    particle: `${NS}:block/mini_battery_gyroscope_indicator`,
    strip: `${NS}:block/mini_battery_gyroscope_indicator`,
  },
  elements: [
    { from: [5, 0, 3.99], to: [11, 1, 4], faces: { north: { uv: [0, 0, 6, 1], texture: '#strip' } } },
    { from: [5, 0, 12], to: [11, 1, 12.01], faces: { south: { uv: [0, 0, 6, 1], texture: '#strip' } } },
  ],
};
writeFileSync(new URL('models/block/mini_battery_gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);

const segment = {
  textures: {
    particle: `${NS}:block/mini_battery_gyroscope_indicator`,
    bar: `${NS}:block/mini_battery_gyroscope_indicator`,
  },
  elements: [{ from: [5, 2, 3.99], to: [6, 3, 4], faces: { north: { uv: [0, 1, 1, 2], texture: '#bar' } } }],
};
writeFileSync(new URL('models/block/mini_battery_gyroscope/battery_segment.json', assetsUrl), `${JSON.stringify(segment, null, 2)}\n`);
console.log(`Exported mini_battery_gyroscope: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes.`);
