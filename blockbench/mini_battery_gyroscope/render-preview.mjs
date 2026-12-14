// Local review only: Create industrial iron comparison reads from ignored reference/, never embedded in source.
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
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
const turns = { down: [], up: [['x', 180]], north: [['x', 90]], south: [['x', -90]], east: [['z', 90]], west: [['z', -90]] };
const stateRot = { down: {}, up: { x: 180 }, north: { x: 270 }, south: { x: 90 }, east: { x: 270, y: 90 }, west: { x: 270, y: 270 } };

const miniBattery = ({ spin = 0, tilt = 0, mount = 'down', lit = 5, barColor = [107, 224, 107] } = {}) => {
  const orient = p => turns[mount].reduce((q, [axis, angle]) => rotate(q, axis, angle), p);
  const dy = ROTOR_DROP / 16;
  const offset = orient([.5, .5 + dy, .5]).map(v => v - .5);
  const pivot = offset.map(v => v + .5);
  const frame = modelQuads({ model: 'mini_battery_gyroscope/base', ...stateRot[mount] });
  const ind = modelQuads({ model: 'mini_battery_gyroscope/indicator', lookup: () => solidTex(86, 0, 1) });
  const strips = transform([...ind, ...transform(ind, p => rotate(p, 'y', 90))], orient);
  const barQuads = [];
  for (let sideIdx = 0; sideIdx < 4; sideIdx++) {
    const yaw = sideIdx * 90;
    for (let i = 0; i < 6; i++) {
      const col = i < lit ? barColor : [26, 27, 32];
      const seg = modelQuads({ model: 'mini_battery_gyroscope/battery_segment', lookup: () => solidTex(...col) });
      barQuads.push(...transform(seg, p => orient(rotate([p[0] + i / 16, p[1], p[2]], 'y', yaw))));
    }
  }
  const rotor = transform(modelQuads({ model: 'mini_battery_gyroscope/rotor' }), p => {
    const q = orient(rotate(p, 'y', spin)).map((v, i) => v + offset[i]);
    return rotate(q, 'z', tilt, pivot);
  });
  return [...frame, ...strips, ...barQuads, ...rotor];
};
const save = (name, quads, view = {}) => {
  writeFileSync(new URL(name, out), toPng(render(quads, { yaw: 225, pitch: 30, scale: 320, ...view })));
  console.log(`Wrote mini_battery_gyroscope/previews/${name}`);
};
save('mini-battery.png', miniBattery());
save('mini-battery-low.png', miniBattery({ lit: 2, barColor: [255, 209, 102] }));
save('mini-battery-spinning.png', miniBattery({ spin: 35 }));
save('mini-battery-tilted.png', miniBattery({ spin: 35, tilt: 30 }));
save('mini-battery-top.png', miniBattery(), { pitch: 70 });
save('mini-battery-below.png', miniBattery(), { pitch: -35 });
save('mini-battery-low-angle.png', miniBattery(), { pitch: 8 });
for (const mount of Object.keys(turns)) save(`mini-battery-${mount}.png`, miniBattery({ mount, spin: 20 }));
save('mini-battery-beside-industrial-iron.png', [...cubeQuads([-1.25, 0, 0], 'create:block/industrial_iron_block'), ...miniBattery()], { scale: 192 });
