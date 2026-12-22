// Mechanical export only: the saved gyroscope_slab.bbmodel owns the geometry and embedded textures.
import { mkdirSync, writeFileSync } from 'node:fs';
import { exportBlockModel, png, NS } from '../_tools/bbtools.mjs';

export const ROTOR_DROP = -2; // Source centre y 6 exports at y 8; GyroscopePose restores the mount offset.
const projectUrl = new URL('gyroscope_slab.bbmodel', import.meta.url);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, import.meta.url);
const directory = 'models/block/gyroscope_slab/';
mkdirSync(new URL(directory, assetsUrl), { recursive: true });

const isRotor = part => part.name.startsWith('rotor_');
const base = exportBlockModel({ projectUrl, assetsUrl, model: 'gyroscope_slab/base', select: part => !isRotor(part), cull: true });
const rotor = exportBlockModel({
  projectUrl, assetsUrl, model: 'gyroscope_slab/rotor', select: isRotor,
  textures: 'verify', shift: [0, -ROTOR_DROP, 0],
});

// Clean grayscale beveled indicator texture (16x16) so runtime tint produces a crisp bar with zero concrete noise.
const indImg = Array.from({ length: 16 }, () => Array.from({ length: 16 }, () => '#c8c8c8'));
const indRow = ['#d8d8d8', '#ffffff', '#ffffff', '#ffffff', '#ffffff', '#d8d8d8'];
for (let x = 0; x < 6; x++) indImg[0][x] = indRow[x];
writeFileSync(new URL('textures/block/gyroscope_slab_indicator.png', assetsUrl), png(indImg));

// Outward-only faces at z = -0.01 (north) and z = 16.01 (south) avoid side-quad bleed against adjacent solid blocks.
const indicator = {
  textures: {
    particle: `${NS}:block/gyroscope_slab_indicator`,
    strip: `${NS}:block/gyroscope_slab_indicator`,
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
writeFileSync(new URL(`${directory}indicator.json`, assetsUrl), `${JSON.stringify(indicator, null, 2)}\n`);
console.log(`Exported gyroscope_slab: ${base.cubes} frame cubes, ${rotor.cubes} rotor cubes; ${base.textures.concat(rotor.textures).join(', ')}.`);
