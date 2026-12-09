// Review renders for gyro_controller (line A: swashplate): at rest, with a commanded tilt, at maximum tilt, from the
// side and top, the item, and beside an industrial iron block. The plate and the pushrods move exactly as
// GyroControllerRenderer moves them (visual tilt = target * VISUAL_SCALE, pushrods follow the plate's edge).
import { writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';

const out = new URL('previews/', import.meta.url);
mkdirSync(out, { recursive: true });
const PIVOT = [0.5, 13.5 / 16, 0.5];
const VISUAL_SCALE = 12 / 45; // GyroControllerRenderer.VISUAL_SCALE

const rot = (p, axis, degrees, pivot) => {
  const r = degrees * Math.PI / 180, c = Math.cos(r), s = Math.sin(r);
  const [x, y, z] = p.map((v, i) => v - pivot[i]);
  const q = axis === 'x' ? [x, y * c - z * s, y * s + z * c] : axis === 'y' ? [x * c + z * s, y, -x * s + z * c]
    : [x * c - y * s, x * s + y * c, z];
  return q.map((v, i) => v + pivot[i]);
};
// Steps apply right to left, as PoseStack.mulPose does: the last step touches the vertex first.
const turn = (quads, pivot, ...steps) => quads.map(q => ({ ...q, corners: q.corners.map(p =>
  steps.reduceRight((acc, [axis, deg]) => rot(acc, axis, deg, pivot), p)) }));
const shift = (quads, dy) => quads.map(q => ({ ...q, corners: q.corners.map(([x, y, z]) => [x, y + dy, z]) }));

const controller = ({ targetX = 0, targetZ = 0, spin = 0 } = {}) => {
  const ax = targetX * VISUAL_SCALE, az = targetZ * VISUAL_SCALE;
  const quads = [...modelQuads({ model: 'gyro_controller/base' }),
    ...turn(modelQuads({ model: 'gyro_controller/swashplate' }), PIVOT, ['x', ax], ['z', az], ['y', spin])];
  const rod = modelQuads({ model: 'gyro_controller/pushrod' });
  for (let k = 0; k < 4; k++) {
    // Contact under the plate's edge for this rod, moved like the plate (Z first, then X).
    const contact = rot([0.5, 13 / 16, 0.5 - 3.5 / 16], 'y', k * 90, [0.5, 0, 0.5]);
    const moved = rot(rot(contact, 'z', az, PIVOT), 'x', ax, PIVOT);
    quads.push(...shift(turn(rod, [0.5, 0, 0.5], ['y', k * 90]), moved[1] - contact[1]));
  }
  return quads;
};

const save = (name, quads, view = {}) => {
  writeFileSync(new URL(`controller-${name}.png`, out), toPng(render(quads, { yaw: 215, pitch: 25, scale: 290, ...view })));
  console.log(`Wrote gyro_controller/previews/controller-${name}.png`);
};

save('iso', controller(), { yaw: 35, pitch: 24 });
save('iso-tilted', controller({ targetX: 30, targetZ: -20, spin: 30 }), { yaw: 35, pitch: 24 });
save('max-tilt', controller({ targetX: 45, targetZ: 45, spin: 10 }), { yaw: 120, pitch: 15 });
save('side', controller({ targetX: 45 }), { yaw: 90, pitch: 5 });
save('top', controller({ spin: 20 }), { yaw: 0, pitch: 80 });
save('item', modelQuads({ model: 'gyro_controller/item' }), { yaw: 225, pitch: 30 });
save('beside-industrial-iron', [...cubeQuads([-1.05, 0, 0], 'create:block/industrial_iron_block'),
  ...controller({ targetX: 20, targetZ: 15 })], { yaw: 35, pitch: 22, scale: 210 });
