// Review renders for gyro_controller (Option A: instrument console), including comparison beside industrial iron.
import { writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';

const out = new URL('previews/', import.meta.url);
mkdirSync(out, { recursive: true });

const save = (name, quads, view = {}) => {
  writeFileSync(new URL(`controller-${name}.png`, out), toPng(render(quads, { yaw: 215, pitch: 25, scale: 290, ...view })));
  console.log(`Wrote gyro_controller/previews/controller-${name}.png`);
};

const controller = () => modelQuads({ model: 'gyro_controller/base' });

save('front-iso', controller(), { yaw: 35, pitch: 22 });
save('front', controller(), { yaw: 0, pitch: 6 });
save('back-iso', controller(), { yaw: 215, pitch: 25 });
save('top', controller(), { yaw: 0, pitch: 75 });
save('beside-industrial-iron', [...cubeQuads([-1.05, 0, 0], 'create:block/industrial_iron_block'), ...controller()], { yaw: 35, pitch: 22, scale: 210 });
