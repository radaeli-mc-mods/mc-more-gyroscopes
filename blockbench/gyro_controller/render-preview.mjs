// Review renders for gyro_controller (line A: master gimbal): at rest, with a commanded tilt, from the top and
// beside an industrial iron block. The gimbal parts turn exactly as GyroControllerRenderer turns them.
import { writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';

const out = new URL('previews/', import.meta.url);
mkdirSync(out, { recursive: true });
const PIVOT = [0.5, 10 / 16, 0.5];

const rotate = (p, axis, degrees) => {
  const r = degrees * Math.PI / 180, c = Math.cos(r), s = Math.sin(r);
  const [x, y, z] = p.map((v, i) => v - PIVOT[i]);
  const q = axis === 'x' ? [x, y * c - z * s, y * s + z * c] : axis === 'y' ? [x * c + z * s, y, -x * s + z * c]
    : [x * c - y * s, x * s + y * c, z];
  return q.map((v, i) => v + PIVOT[i]);
};
const turn = (quads, ...steps) => quads.map(q => ({ ...q, corners: q.corners.map(p =>
  steps.reduceRight((acc, [axis, deg]) => rotate(acc, axis, deg), p)) }));

// Outer ring about X; inner ring and rotor ride on it, the inner ring about Z; the rotor spins about Y last.
const controller = ({ tiltX = 0, tiltZ = 0, spin = 0 } = {}) => [
  ...modelQuads({ model: 'gyro_controller/base' }),
  ...turn(modelQuads({ model: 'gyro_controller/outer_ring' }), ['x', tiltX]),
  ...turn(modelQuads({ model: 'gyro_controller/inner_ring' }), ['x', tiltX], ['z', tiltZ]),
  ...turn(modelQuads({ model: 'gyro_controller/rotor' }), ['x', tiltX], ['z', tiltZ], ['y', spin]),
];

const save = (name, quads, view = {}) => {
  writeFileSync(new URL(`controller-${name}.png`, out), toPng(render(quads, { yaw: 215, pitch: 25, scale: 290, ...view })));
  console.log(`Wrote gyro_controller/previews/controller-${name}.png`);
};

save('iso', controller(), { yaw: 35, pitch: 24 });
save('iso-tilted', controller({ tiltX: 20, tiltZ: -15, spin: 30 }), { yaw: 35, pitch: 24 });
save('max-tilt', controller({ tiltX: 45, tiltZ: 45, spin: 10 }), { yaw: 120, pitch: 15 });
save('side', controller({ tiltX: 25 }), { yaw: 90, pitch: 5 });
save('top', controller({ spin: 20 }), { yaw: 0, pitch: 80 });
save('item', modelQuads({ model: 'gyro_controller/item' }), { yaw: 225, pitch: 30 });
save('beside-industrial-iron', [...cubeQuads([-1.05, 0, 0], 'create:block/industrial_iron_block'),
  ...controller({ tiltX: 10, tiltZ: 8 })], { yaw: 35, pitch: 22, scale: 210 });
