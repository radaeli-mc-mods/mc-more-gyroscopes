// Mechanical export only: geometry and embedded textures come from the saved .bbmodel.
// base = fixed frame (blockstate), outer_ring / inner_ring / rotor = partials the renderer turns about the gimbal
// pivot (8, 10, 8) in world position (no shift), item = every part at rest, so the item needs no custom renderer.
import { mkdirSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

export const PIVOT = [8, 10, 8]; // GyroControllerRenderer.PIVOT_* in block pixels
const projectUrl = new URL('gyro_controller.bbmodel', import.meta.url);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, import.meta.url);
mkdirSync(new URL('models/block/gyro_controller/', assetsUrl), { recursive: true });

const part = prefix => c => c.name.startsWith(prefix);
const moving = c => ['outer_ring', 'inner_ring', 'rotor_'].some(p => c.name.startsWith(p));
const base = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/base', select: c => !moving(c), cull: true });
const outer = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/outer_ring', select: part('outer_ring'), textures: 'verify' });
const inner = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/inner_ring', select: part('inner_ring'), textures: 'verify' });
const rotor = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/rotor', select: part('rotor_'), textures: 'verify' });
const item = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/item', textures: 'verify' });
console.log(`Exported gyro_controller: base ${base.cubes}, outer ring ${outer.cubes}, inner ring ${inner.cubes}, `
  + `rotor ${rotor.cubes}, item ${item.cubes} cubes; three 32x32 textures.`);
