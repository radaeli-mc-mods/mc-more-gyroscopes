// Mechanical export only: geometry and embedded textures come from the saved inline_gyroscope.bbmodel.
import { mkdirSync, writeFileSync } from 'node:fs';
import { exportBlockModel, png, NS } from '../_tools/bbtools.mjs';

export const ROTOR_DROP = 0; // GyroscopePose.rotorOffset(INLINE) is zero.
const projectUrl = new URL('inline_gyroscope.bbmodel', import.meta.url);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, import.meta.url);
mkdirSync(new URL('models/block/inline_gyroscope/', assetsUrl), { recursive: true });

const isRotor = c => c.name.startsWith('rotor_');
const base = exportBlockModel({ projectUrl, assetsUrl, model: 'inline_gyroscope/base', select: c => !isRotor(c), cull: true });
const rotor = exportBlockModel({
  projectUrl, assetsUrl, model: 'inline_gyroscope/rotor', select: isRotor,
  textures: 'verify', shift: [0, -ROTOR_DROP, 0],
});

// Clean grayscale beveled indicator texture (16x16) so runtime tint produces crisp flange bars with zero concrete noise.
const indImg = Array.from({ length: 16 }, () => Array.from({ length: 16 }, () => '#c8c8c8'));
const indRow = ['#d8d8d8', '#ffffff', '#ffffff', '#ffffff', '#ffffff', '#d8d8d8'];
for (let x = 0; x < 6; x++) indImg[0][x] = indRow[x];
writeFileSync(new URL('textures/block/inline_gyroscope_indicator.png', assetsUrl), png(indImg));

// Outward-only faces on both flanges (z = 0.99 north, z = 15.01 south) avoid inward-bleed faces.
const stripNorth = y => ({
  from: [5, y, 0.99], to: [11, y + 1, 1],
  faces: { north: { uv: [0, 0, 6, 1], texture: '#strip' } },
});
const stripSouth = y => ({
  from: [5, y, 15], to: [11, y + 1, 15.01],
  faces: { south: { uv: [0, 0, 6, 1], texture: '#strip' } },
});
writeFileSync(new URL('models/block/inline_gyroscope/indicator.json', assetsUrl), `${JSON.stringify({
  textures: {
    particle: `${NS}:block/inline_gyroscope_indicator`,
    strip: `${NS}:block/inline_gyroscope_indicator`,
  },
  elements: [stripNorth(0), stripSouth(0), stripNorth(15), stripSouth(15)],
}, null, 2)}\n`);
console.log(`Exported inline_gyroscope: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes; ${base.textures.concat(rotor.textures).join(', ')}.`);
