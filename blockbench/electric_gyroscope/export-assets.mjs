// Mechanical export of the saved electric_gyroscope.bbmodel (no regeneration).
import { mkdirSync, writeFileSync } from 'node:fs';
import { exportBlockModel, png, NS } from '../_tools/bbtools.mjs';

export const ROTOR_DROP = 2;
const root = new URL('./', import.meta.url);
const projectUrl = new URL('electric_gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
mkdirSync(new URL('models/block/electric_gyroscope/', assetsUrl), { recursive: true });
const isRotor = c => c.name.startsWith('rotor_');

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'electric_gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({
  projectUrl, assetsUrl, model: 'electric_gyroscope/rotor', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify',
});

// Clean grayscale beveled indicator texture (shared for redstone strip and LED, zero concrete noise).
const indImg = Array.from({ length: 16 }, () => Array.from({ length: 16 }, () => '#c8c8c8'));
const indRow = ['#d8d8d8', '#ffffff', '#ffffff', '#ffffff', '#ffffff', '#d8d8d8'];
for (let x = 0; x < 6; x++) indImg[0][x] = indRow[x];
indImg[1][0] = '#ffffff';
indImg[1][1] = '#eaeaea';
writeFileSync(new URL('textures/block/electric_gyroscope_indicator.png', assetsUrl), png(indImg));

const indicator = {
  textures: {
    particle: `${NS}:block/electric_gyroscope_indicator`,
    strip: `${NS}:block/electric_gyroscope_indicator`,
  },
  elements: [
    { from: [5, 1, -0.01], to: [11, 2, 0], faces: { north: { uv: [0, 0, 6, 1], texture: '#strip', cullface: 'north' } } },
    { from: [5, 1, 16], to: [11, 2, 16.01], faces: { south: { uv: [0, 0, 6, 1], texture: '#strip', cullface: 'south' } } },
  ],
};
writeFileSync(new URL('models/block/electric_gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);

const ledQuad = (from, to, side) => ({ from, to, faces: { [side]: { uv: [0, 1, 2, 2], texture: '#led', cullface: side } } });
const led = {
  textures: {
    particle: `${NS}:block/electric_gyroscope_indicator`,
    led: `${NS}:block/electric_gyroscope_indicator`,
  },
  elements: [
    ledQuad([2, 1, -0.01], [4, 2, 0], 'north'),
    ledQuad([12, 1, 16], [14, 2, 16.01], 'south'),
    ledQuad([-0.01, 1, 12], [0, 2, 14], 'west'),
    ledQuad([16, 1, 2], [16.01, 2, 4], 'east'),
  ],
};
writeFileSync(new URL('models/block/electric_gyroscope/led.json', assetsUrl), `${JSON.stringify(led, null, 2)}\n`);
console.log(`Exported electric_gyroscope: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes.`);
