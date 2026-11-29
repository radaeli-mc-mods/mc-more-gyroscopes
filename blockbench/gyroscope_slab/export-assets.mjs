// Mechanical export only: the saved .bbmodel owns the geometry and embedded textures.
import { mkdirSync, writeFileSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

const ROTOR_DROP = -2; // The source centre y 6 exports at y 8; GyroscopePose restores the mount offset.
const projectUrl = new URL('gyroscope_slab.bbmodel', import.meta.url);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, import.meta.url);
const directory = 'models/block/gyroscope_slab/';
mkdirSync(new URL(directory, assetsUrl), { recursive: true });

const isRotor = part => part.name.startsWith('rotor_');
const base = exportBlockModel({ projectUrl, assetsUrl, model: 'gyroscope_slab/base', select: part => !isRotor(part), cull: true });
const rotor = exportBlockModel({ projectUrl, assetsUrl, model: 'gyroscope_slab/rotor', select: isRotor,
  textures: 'verify', shift: [0, -ROTOR_DROP, 0] });

// The runtime draws the north/south pair again at a quarter turn for the X signal.
const strip = (side, z) => ({
  from: [5, 1, z], to: [11, 2, z], faces: { [side]: { uv: [0, 0, 6, 1], texture: '#strip' } },
});
writeFileSync(new URL(`${directory}indicator.json`, assetsUrl), `${JSON.stringify({
  textures: { particle: 'minecraft:block/white_concrete', strip: 'minecraft:block/white_concrete' },
  elements: [strip('north', -.01), strip('south', 16.01)],
}, null, 2)}\n`);
console.log(`Exported slab: ${base.cubes} frame cubes, ${rotor.cubes} rotor cubes, three 32×32 textures and the signal strips.`);
