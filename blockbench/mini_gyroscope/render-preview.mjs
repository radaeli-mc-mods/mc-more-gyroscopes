// Local review only: Create assets are read from ignored reference/, never embedded in our source.
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';
const root = new URL('./', import.meta.url), out = new URL('previews/', root);
mkdirSync(out, { recursive: true });
const reference = name => JSON.parse(readFileSync(new URL(`../../reference/create-models/${name}.json`, root), 'utf8'));
const states = JSON.parse(readFileSync(new URL('../../src/main/resources/assets/create_more_gyroscopes/blockstates/mini_gyroscope.json', root), 'utf8')).variants;
const rotate = (p, axis, degrees, origin = [.5, .5, .5]) => {
  const r = degrees * Math.PI / 180, c = Math.cos(r), s = Math.sin(r);
  const [x, y, z] = p.map((v, i) => v - origin[i]);
  const q = axis === 'x' ? [x, y*c-z*s, y*s+z*c] : axis === 'y' ? [x*c+z*s, y, -x*s+z*c] : [x*c-y*s, x*s+y*c, z];
  return q.map((v, i) => v + origin[i]);
};
const transform = (quads, fn) => quads.map(q => ({ ...q, corners: q.corners.map(fn) }));
const turns = { down: [], up: [['x', 180]], north: [['x', 90]], south: [['x', -90]], east: [['z', 90]], west: [['z', -90]] };
const offsets = { down: [0, 0, 0], up: [0, 0, 0], north: [0, 0, 0], south: [0, 0, 0], east: [0, 0, 0], west: [0, 0, 0] };
const tinted = { width: 1, height: 1, data: new Uint8ClampedArray([86, 0, 1, 255]) };
const mini = ({ spin = 0, tilt = 0, mount = 'down', connected = false } = {}) => {
  const orient = p => turns[mount].reduce((q, [axis, angle]) => rotate(q, axis, angle), p);
  const offset = offsets[mount].map(v => v/16), pivot = offset.map(v => v+.5);
  const indicators = modelQuads({ model: 'mini_gyroscope/indicator', lookup: () => tinted });
  const state = states[`facing=${mount}`];
  const frame = modelQuads({ model: 'mini_gyroscope/base', x: state.x, y: state.y });
  const strips = [...indicators, ...transform(indicators, p => rotate(p, 'y', 90))];
  const rotor = modelQuads({ model: 'mini_gyroscope/rotor' });
  const shaft = transform(modelQuads({ json: reference('shaft_half'), x: -90 }), p => orient([p[0], p[1]*6/8, p[2]]));
  return [...frame, ...transform(strips, orient), ...transform(rotor, p => {
    // The rotor turns with its mount (GyroscopePose.rotorRest), coaxial with the shaft.
    let q = orient(rotate(p, 'y', spin)).map((v, i) => v + offset[i]);
    return rotate(q, 'z', tilt, pivot);
  }), ...shaft, ...(connected ? modelQuads({ json: reference('shaft'), at: [0, -1, 0] }) : [])];
};
const save = (name, quads, view = {}) => {
  writeFileSync(new URL(name, out), toPng(render(quads, { yaw: 225, pitch: 30, scale: 320, ...view })));
  console.log(`Wrote mini_gyroscope/previews/${name}`);
};
save('mini.png', mini());
save('mini-spinning.png', mini({ spin: 35 }));
save('mini-tilted.png', mini({ spin: 35, tilt: 35 }));
save('mini-connected.png', mini({ connected: true }));
save('mini-low.png', mini({ connected: true }), { pitch: 8 });
save('mini-top.png', mini(), { pitch: 70 });
save('mini-below.png', mini(), { pitch: -35 });
for (const mount of Object.keys(turns)) save(`mini-${mount}.png`, mini({ mount, spin: 20 }));
save('mini-beside-industrial-iron.png', [...cubeQuads([-1.25, 0, 0], 'create:block/industrial_iron_block'), ...mini()], { scale: 192 });
