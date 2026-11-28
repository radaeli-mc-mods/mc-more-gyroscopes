// Review renders of the exported Gyroscope (flat-lit, no AO), with Create's half shaft inside the block and a
// full shaft below it, as the game draws them. Needs reference/ (Create textures and shaft models, outside git).
//   node blockbench/gyroscope/render-preview.mjs
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';
const ROTOR_DROP = 2; // export-assets.mjs ROTOR_DROP, GyroscopePose.STANDARD_ROTOR_LIFT

const reference = name => JSON.parse(readFileSync(new URL(`../../reference/create-models/${name}.json`, import.meta.url), 'utf8'));
const out = new URL('previews/', import.meta.url);
mkdirSync(out, { recursive: true });

// Rotor turned by `spin` degrees about its axis, like the renderer does each frame.
const gyroscope = (at, spin = 0) => [
  ...modelQuads({ model: 'gyroscope/base', at }),
  ...modelQuads({ model: 'gyroscope/flywheel', at, offset: [0, ROTOR_DROP / 16, 0], yaw: spin }),
  ...modelQuads({ json: reference('shaft_half'), at, x: -90 }),
];
const save = (name, quads, view) => {
  writeFileSync(new URL(name, out), toPng(render(quads, { yaw: 225, pitch: 30, scale: 192, ...view })));
  console.log(`Wrote blockbench/gyroscope/previews/${name}.`);
};

const connected = [...gyroscope([0, 0, 0]), ...modelQuads({ json: reference('shaft'), at: [0, -1, 0] })];
save('gyroscope.png', gyroscope([0, 0, 0]));
save('gyroscope-spinning.png', gyroscope([0, 0, 0], 30));
save('gyroscope-connected.png', connected);
save('gyroscope-low.png', connected, { pitch: 8 });
save('gyroscope-top.png', gyroscope([0, 0, 0]), { pitch: 70 });
save('gyroscope-below.png', gyroscope([0, 0, 0]), { pitch: -35 });
save('gyroscope-beside-industrial-iron.png', [
  ...cubeQuads([-1.25, 0, 0], 'create:block/industrial_iron_block'),
  ...gyroscope([0, 0, 0]),
], { scale: 128 });
