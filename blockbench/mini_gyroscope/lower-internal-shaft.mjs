// One-time revision of the saved compact source: 4 px internal shaft, rotor 1 px lower.
// Rebate the upper plate edges and retain its 2 px corner caps so the full rotor sweep keeps 1 px clearance.
import { readFileSync, writeFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { cube, face, SIDES } from '../_tools/bbtools.mjs';

const target = new URL('mini_gyroscope.bbmodel', import.meta.url);
const project = JSON.parse(readFileSync(target, 'utf8'));
assert.equal(project.elements.length, 17, 'Expected the previous compact source; do not reapply over a refined source.');
const rotor = project.elements.filter(c => c.name.startsWith('rotor_'));
assert.deepEqual(rotor.find(c => c.name === 'rotor_hub').from, [6,5,6]);
const base = project.elements.filter(c => !c.name.startsWith('rotor_'));
const caps = [];
for (const part of base) {
  const original = structuredClone(part.faces);
  assert.equal(part.to[1], 2);
  part.to[1] = 1;
  for (const side of ['north','east','south','west']) {
    if (part.faces[side].texture !== null) part.faces[side].uv[1] += 1;
  }
  if (!/^plate_(nw|ne|sw|se)$/.test(part.name)) continue;
  const upperFaces = { up: original.up };
  for (const side of ['north','east','south','west']) {
    if (original[side].texture !== null) {
      upperFaces[side] = original[side];
      upperFaces[side].uv[3] -= 1;
    } else {
      // Newly exposed inward edges of the corner cap: dark iron, 1 texel per unit.
      upperFaces[side] = face([7,0,8,1], 1);
    }
  }
  part.faces.up = face([0,0,0,0], null);
  caps.push(cube(`${part.name}_cap`, [part.from[0],1,part.from[2]], [part.to[0],2,part.to[2]], upperFaces, 1));
}
for (const part of rotor) {
  part.from[1] -= 1; part.to[1] -= 1; part.origin[1] -= 1;
}
const frameGroup = project.groups.find(g => g.name === 'frame');
project.groups.find(g => g.name === 'rotor').origin = [8,6,8];
project.outliner.find(g => g.uuid === frameGroup.uuid).children = [...base,...caps].map(c => c.uuid);
project.elements = [...base,...caps,...rotor];
assert.ok(project.elements.every(c => SIDES.every(s => s in c.faces)));
writeFileSync(target, JSON.stringify(project));
console.log('Lowered compact mini: shaft 4 px, source rotor centre y 6, rebated base with 2 px corner caps.');
