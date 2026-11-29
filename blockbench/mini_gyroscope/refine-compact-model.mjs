// One-time revision of the saved workshop source, retaining its rotor, texture UUIDs and group UUIDs.
// Never bootstrap over the saved source. Refuses to apply twice or to an unexpected/refined layout.
import { readFileSync, writeFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { cube, face, canvas, blit, checkMap, png } from '../_tools/bbtools.mjs';

const target = new URL('mini_gyroscope.bbmodel', import.meta.url);
const project = JSON.parse(readFileSync(target, 'utf8'));
assert.equal(project.elements.length, 25, 'Expected the original workshop source, not a newer revision');
const rotor = project.elements.filter(c => c.name.startsWith('rotor_'));
assert.equal(rotor.length, 9);
assert.deepEqual(rotor.find(c => c.name === 'rotor_hub').from, [6, 8, 6]);

const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);
// The plate and bearing are now one thin iron foot. Only its top lip and socket lip are brass.
paint(caps, 'bearing_top', 0, 0, [
  'Rhgggggr', 'g......c', 'g......c', 'g......c', 'g......c', 'g......c', 'f......c', 'rddddddr',
]);
paint(caps, 'socket_bottom', 16, 0, [
  '2cccccc2', 'c......b', 'c......b', 'c......b', 'c......b', 'c......b', 'c......b', '2bbbbbb2',
]);
paint(sides, 'plate_outer', 0, 0, ['9R9999r8', '31111112']);
paint(sides, 'bore', 8, 0, ['dddddddc', '10000001']);
for (const [name, img] of [['mini_gyroscope_caps.png', caps], ['mini_gyroscope_sides.png', sides]]) {
  const tex = project.textures.find(t => t.name === name);
  assert.ok(tex);
  tex.source = `data:image/png;base64,${png(img).toString('base64')}`;
}

const up = (a, b) => face([a[0]-4, a[2]-4, b[0]-4, b[2]-4], 0);
const down = (a, b) => face([16+a[0]-4, 12-b[2], 16+b[0]-4, 12-a[2]], 0);
const side = (s, a, b, inner) => {
  const [l,r] = {north:[12-b[0],12-a[0]], south:[a[0]-4,b[0]-4],
    east:[12-b[2],12-a[2]], west:[a[2]-4,b[2]-4]}[s];
  const u = inner ? 8 : 0;
  return face([u+l,2-b[1],u+r,2-a[1]], 1);
};
const plate = (name, a, b, outer, inner = []) => cube(name, a, b, {
  up: up(a,b), down: down(a,b),
  ...Object.fromEntries(outer.map(s => [s,side(s,a,b,false)])),
  ...Object.fromEntries(inner.map(s => [s,side(s,a,b,true)])),
}, 1);
// Split corners so every contact face is disabled, including the previously partially hidden plate faces.
const base = [
  plate('plate_nw', [4,0,4], [5,2,5], ['north','west']),
  plate('plate_north', [5,0,4], [11,2,5], ['north'], ['south']),
  plate('plate_ne', [11,0,4], [12,2,5], ['north','east']),
  plate('plate_west', [4,0,5], [5,2,11], ['west'], ['east']),
  plate('plate_east', [11,0,5], [12,2,11], ['east'], ['west']),
  plate('plate_sw', [4,0,11], [5,2,12], ['south','west']),
  plate('plate_south', [5,0,11], [11,2,12], ['south'], ['north']),
  plate('plate_se', [11,0,11], [12,2,12], ['south','east']),
];
for (const c of rotor) {
  c.from[1] -= 3; c.to[1] -= 3; c.origin[1] -= 3;
}
const frameGroup = project.groups.find(g => g.name === 'frame');
const rotorGroup = project.groups.find(g => g.name === 'rotor');
assert.ok(frameGroup && rotorGroup);
rotorGroup.origin = [8,7,8];
project.outliner.find(g => g.uuid === frameGroup.uuid).children = base.map(c => c.uuid);
project.elements = [...base, ...rotor];
writeFileSync(target, JSON.stringify(project));
console.log('Refined saved mini: 8 plate cubes, 9 unchanged rotor cubes lowered 3 px; no external frame.');
