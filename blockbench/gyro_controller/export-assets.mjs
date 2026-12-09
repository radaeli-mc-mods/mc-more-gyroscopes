// Mechanical export only: geometry and embedded textures come from the saved .bbmodel.
// base = fixed body (blockstate); swashplate = partial the renderer tilts about PIVOT and turns about its own axis;
// pushrod = the north pushrod, which the renderer draws four times (turned about the block's Y) and slides with the
// plate's edge; item = every part at rest, so the item needs no custom renderer. All partials stay in world position.
import { mkdirSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';

export const PIVOT = [8, 13.5, 8]; // GyroControllerRenderer.PIVOT_* in block pixels
const projectUrl = new URL('gyro_controller.bbmodel', import.meta.url);
const assetsUrl = new URL(`../../src/main/resources/assets/${NS}/`, import.meta.url);
mkdirSync(new URL('models/block/gyro_controller/', assetsUrl), { recursive: true });

const moving = c => c.name.startsWith('plate_') || c.name.startsWith('pushrod_');
const base = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/base', select: c => !moving(c), cull: true });
const plate = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/swashplate', select: c => c.name.startsWith('plate_'), textures: 'verify' });
const rod = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/pushrod', select: c => c.name === 'pushrod_north', textures: 'verify' });
const item = exportBlockModel({ projectUrl, assetsUrl, model: 'gyro_controller/item', textures: 'verify' });
console.log(`Exported gyro_controller: base ${base.cubes}, swashplate ${plate.cubes}, pushrod ${rod.cubes}, `
  + `item ${item.cubes} cubes; three 32x32 textures.`);
