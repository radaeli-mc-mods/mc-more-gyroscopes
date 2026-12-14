// Local review only: Create industrial iron comparison reads from ignored reference/, never embedded in source.
import { writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';

const root = new URL('./', import.meta.url), out = new URL('previews/', root);
mkdirSync(out, { recursive: true });
const rotate = (p, axis, degrees, origin = [.5, .5, .5]) => {
  const r = degrees * Math.PI / 180, c = Math.cos(r), s = Math.sin(r);
  const [x, y, z] = p.map((v, i) => v - origin[i]);
  const q = axis === 'x' ? [x, y * c - z * s, y * s + z * c] : axis === 'y' ? [x * c + z * s, y, -x * s + z * c] : [x * c - y * s, x * s + y * c, z];
  return q.map((v, i) => v + origin[i]);
};
const transform = (quads, fn) => quads.map(q => ({ ...q, corners: q.corners.map(fn) }));
const tinted = { width: 1, height: 1, data: new Uint8ClampedArray([86, 0, 1, 255]) };

const passive = ({ spin = 0, tilt = 0 } = {}) => {
  const frame = modelQuads({ model: 'passive_gyroscope/base' });
  const ind = modelQuads({ model: 'passive_gyroscope/indicator', lookup: () => tinted });
  const strips = [...ind, ...transform(ind, p => rotate(p, 'y', 90))];
  const rotor = transform(modelQuads({ model: 'passive_gyroscope/rotor' }), p => rotate(rotate(p, 'y', spin), 'z', tilt));
  return [...frame, ...strips, ...rotor];
};
const save = (name, quads, view = {}) => {
  writeFileSync(new URL(name, out), toPng(render(quads, { yaw: 225, pitch: 30, scale: 320, ...view })));
  console.log(`Wrote passive_gyroscope/previews/${name}`);
};
save('passive.png', passive());
save('passive-spinning.png', passive({ spin: 35 }));
save('passive-tilted.png', passive({ spin: 35, tilt: 30 }));
save('passive-top.png', passive(), { pitch: 70 });
save('passive-below.png', passive(), { pitch: -35 });
save('passive-low.png', passive(), { pitch: 8 });
save('passive-beside-industrial-iron.png', [...cubeQuads([-1.25, 0, 0], 'create:block/industrial_iron_block'), ...passive()], { scale: 192 });
