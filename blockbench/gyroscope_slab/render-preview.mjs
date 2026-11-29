// Review renders use the real Create shaft and industrial iron from the ignored reference directory.
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';

const root = new URL('./', import.meta.url);
const out = new URL('previews/', root);
mkdirSync(out, { recursive: true });
const reference = name => JSON.parse(readFileSync(new URL(`../../reference/create-models/${name}.json`, root), 'utf8'));
const rotate = (p, axis, degrees, pivot = [.5, .5, .5]) => {
  const radians = degrees * Math.PI / 180;
  const c = Math.cos(radians), s = Math.sin(radians);
  const [x, y, z] = p.map((v, i) => v - pivot[i]);
  const q = { x: [x, y*c-z*s, y*s+z*c], y: [x*c+z*s, y, -x*s+z*c], z: [x*c-y*s, x*s+y*c, z] }[axis];
  return q.map((v, i) => v + pivot[i]);
};
const transform = (quads, fn) => quads.map(quad => ({ ...quad, corners: quad.corners.map(fn) }));
const tint = (r, g, b) => ({ width: 1, height: 1, data: new Uint8ClampedArray([r, g, b, 255]) });
const strips = color => modelQuads({ model: 'gyroscope_slab/indicator', lookup: () => color });
const slab = ({ spin = 0, tilt = 0, ceiling = false, connected = false, powered = false } = {}) => {
  const orient = p => ceiling ? rotate(p, 'x', 180) : p;
  const offset = (ceiling ? 2 : -2) / 16;
  const pivot = [.5, .5 + offset, .5];
  const frame = modelQuads({ model: 'gyroscope_slab/base', x: ceiling ? 180 : 0 });
  const off = tint(86, 0, 1);
  const xSignal = powered ? tint(205, 0, 0) : off;
  const signals = [...strips(off), ...transform(strips(xSignal), p => rotate(p, 'y', 90))];
  const rotor = transform(modelQuads({ model: 'gyroscope_slab/rotor' }), p => {
    const q = rotate(p, 'y', spin);
    q[1] += offset;
    return rotate(q, 'z', tilt, pivot);
  });
  const shaft = transform(modelQuads({ json: reference('shaft_half'), x: -90 }), p => orient([p[0], p[1] / 2, p[2]]));
  const external = connected ? modelQuads({ json: reference('shaft'), at: [0, ceiling ? 1 : -1, 0] }) : [];
  return [...frame, ...transform(signals, orient), ...rotor, ...shaft, ...external];
};
const save = (name, quads, view = {}) => {
  writeFileSync(new URL(`slab-${name}.png`, out), toPng(render(quads, { yaw: 225, pitch: 30, scale: 320, ...view })));
  console.log(`Wrote gyroscope_slab/previews/slab-${name}.png`);
};

save('floor', slab());
save('top', slab(), { pitch: 75 });
save('socket', slab(), { pitch: -45 });
save('inspection', slab(), { yaw: 180, pitch: 3 });
save('connected', slab({ connected: true, powered: true, spin: 25 }), { pitch: 15, scale: 235 });
save('ceiling', slab({ ceiling: true, connected: true, spin: 25 }), { pitch: -22, scale: 235 });
save('tilted', slab({ spin: 35, tilt: 35 }));
save('beside-industrial-iron', [...cubeQuads([-1.1, 0, 0], 'create:block/industrial_iron_block'), ...slab()], { scale: 210 });
