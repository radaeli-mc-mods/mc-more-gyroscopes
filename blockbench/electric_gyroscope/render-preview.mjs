// Local review only: Create industrial iron comparison reads from ignored reference/, never embedded in source.
import { writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';
import { ROTOR_DROP } from './export-assets.mjs';

const root = new URL('./', import.meta.url), out = new URL('previews/', root);
mkdirSync(out, { recursive: true });
const rotate = (p, axis, degrees, origin = [.5, .5, .5]) => {
  const r = degrees * Math.PI / 180, c = Math.cos(r), s = Math.sin(r);
  const [x, y, z] = p.map((v, i) => v - origin[i]);
  const q = axis === 'x' ? [x, y * c - z * s, y * s + z * c] : axis === 'y' ? [x * c + z * s, y, -x * s + z * c] : [x * c - y * s, x * s + y * c, z];
  return q.map((v, i) => v + origin[i]);
};
const transform = (quads, fn) => quads.map(q => ({ ...q, corners: q.corners.map(fn) }));
const solidTex = (r, g, b) => ({ width: 1, height: 1, data: new Uint8ClampedArray([r, g, b, 255]) });

const electric = ({ spin = 0, tilt = 0, led = [107, 224, 107] } = {}) => {
  const dy = ROTOR_DROP / 16, pivot = [.5, .5 + dy, .5];
  const frame = modelQuads({ model: 'electric_gyroscope/base' });
  const ind = modelQuads({ model: 'electric_gyroscope/indicator', lookup: () => solidTex(86, 0, 1) });
  const strips = [...ind, ...transform(ind, p => rotate(p, 'y', 90))];
  const leds = modelQuads({ model: 'electric_gyroscope/led', lookup: () => solidTex(...led) });
  const rotor = transform(modelQuads({ model: 'electric_gyroscope/rotor' }), p => {
    const q = rotate(p, 'y', spin).map((v, i) => v + (i === 1 ? dy : 0));
    return rotate(q, 'z', tilt, pivot);
  });
  return [...frame, ...strips, ...leds, ...rotor];
};
const save = (name, quads, view = {}) => {
  writeFileSync(new URL(name, out), toPng(render(quads, { yaw: 225, pitch: 30, scale: 320, ...view })));
  console.log(`Wrote electric_gyroscope/previews/${name}`);
};
save('electric.png', electric());
save('electric-spinning.png', electric({ spin: 35 }));
save('electric-tilted.png', electric({ spin: 35, tilt: 30 }));
save('electric-top.png', electric(), { pitch: 70 });
save('electric-below.png', electric(), { pitch: -35 });
save('electric-low.png', electric(), { pitch: 8 });
save('electric-beside-industrial-iron.png', [...cubeQuads([-1.25, 0, 0], 'create:block/industrial_iron_block'), ...electric()], { scale: 192 });
