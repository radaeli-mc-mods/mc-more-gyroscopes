// Mechanical export of the saved gyroscope.bbmodel (no regeneration):
//   models/block/gyroscope/base.json       frame cubes, with cullfaces on the block boundary
//   models/block/gyroscope/rotor.json      rotor_* cubes, moved down ROTOR_DROP px (GyroscopePose.rotorOffset adds it back)
//   models/block/gyroscope/indicator.json  outward-only redstone strips over the base groove (tinted at runtime)
//   textures/block/gyroscope_{caps,sides,rotor,indicator}.png
//   node blockbench/gyroscope/export-assets.mjs
import { writeFileSync } from 'node:fs';
import { exportBlockModel, png, NS } from '../_tools/bbtools.mjs';

// Must match GyroscopePose.MOTOR_ROTOR_LIFT (2 / 16).
export const ROTOR_DROP = 2;

const root = new URL('./', import.meta.url);
const projectUrl = new URL('gyroscope.bbmodel', root);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, root);
const isRotor = c => c.name.startsWith('rotor_');

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({
  projectUrl, assetsUrl, model: 'gyroscope/rotor', select: isRotor,
  shift: [0, -ROTOR_DROP, 0], textures: 'verify',
});

// Clean grayscale beveled indicator texture (16x16) so runtime tint produces a crisp bar with zero concrete noise.
const indImg = Array.from({ length: 16 }, () => Array.from({ length: 16 }, () => '#c8c8c8'));
const indRow = ['#d8d8d8', '#ffffff', '#ffffff', '#ffffff', '#ffffff', '#d8d8d8'];
for (let x = 0; x < 6; x++) indImg[0][x] = indRow[x];
writeFileSync(new URL('textures/block/gyroscope_indicator.png', assetsUrl), png(indImg));

// Outward-only faces at z = -0.01 (north) and z = 16.01 (south) avoid side-quad bleed against adjacent solid blocks.
const indicator = {
  textures: {
    particle: `${NS}:block/gyroscope_indicator`,
    strip: `${NS}:block/gyroscope_indicator`,
  },
  elements: [
    {
      from: [5, 1, -0.01],
      to: [11, 2, 0],
      faces: { north: { uv: [0, 0, 6, 1], texture: '#strip', cullface: 'north' } },
    },
    {
      from: [5, 1, 16],
      to: [11, 2, 16.01],
      faces: { south: { uv: [0, 0, 6, 1], texture: '#strip', cullface: 'south' } },
    },
  ],
};
writeFileSync(new URL('models/block/gyroscope/indicator.json', assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);

console.log(`Exported gyroscope: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes; ${base.textures.concat(rotor.textures).join(', ')}.`);
