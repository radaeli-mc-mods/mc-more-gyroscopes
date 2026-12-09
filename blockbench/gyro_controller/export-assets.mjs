// Mechanical export only: the saved .bbmodel owns the geometry and embedded textures.
import { mkdirSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

const projectUrl = new URL('gyro_controller.bbmodel', import.meta.url);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, import.meta.url);
mkdirSync(new URL('models/block/gyro_controller/', assetsUrl), { recursive: true });

const base = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/base', cull: true });
console.log(`Exported gyro_controller: ${base.cubes} cubes and two 32x32 textures.`);
