// One-time revision of the saved slab source (2026-12-10 design review): rotor mass within the housing's clearance.
// Four brass counterweights close the rim into an octagon and the iron hub gets brass bushing faces. The rim stays
// 2 px tall (y 5..7) because a taller or wider rim breaks the 1 px sweep clearance to the riveted corners. The
// housing cubes and their textures are untouched. Refuses to run on anything but the previous 18 + 9 cube source.
import { readFileSync, writeFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, canvas, blit, checkMap, SIDES } from '../_tools/bbtools.mjs';

const target = new URL('gyroscope_slab.bbmodel', import.meta.url);
const project = JSON.parse(readFileSync(target, 'utf8'));
assert.equal(project.elements.length, 27, 'Expected the 18 + 9 cube slab source; do not reapply.');
const frame = project.elements.filter(c => !c.name.startsWith('rotor_'));
assert.equal(frame.length, 18);

const rotor = canvas(32, 32, 'c');
const paint = (name, x, y, map) => blit(rotor, checkMap(name, map, map[0].length, map.length), x, y);
// The mini's heavy rotor painting (guide §3, rotor mass), on a 2 px rim.
paint('rim_top', 0, 0, ['..hbbf..', '.g....c.', 'g......c', 'g......c', 'g......c', 'f......c', '.e....c.', '..dccb..']);
paint('rim_bottom', 8, 0, ['..bbbb..', '.b....b.', 'b......b', 'b......b', 'b......b', 'b......b', '.b....b.', '..bbbb..']);
paint('rim_outer', 0, 8, ['effffffe', 'bccccccb']);
paint('rim_mark', 0, 10, ['effbbffe', 'bccbbccb']);
paint('rim_inner', 8, 8, ['dddddd', 'bbbbbb']);
paint('weight_side', 14, 8, ['f', 'c']);
paint('spoke_top', 16, 0, ['fe', 'ed']);
paint('spoke_bottom', 18, 0, ['cb', 'cb']);
paint('spoke_edge', 16, 2, ['d', 'b']);
paint('hub_top', 20, 0, ['hggf', 'g98d', 'g87c', 'fdcb']);
paint('hub_bottom', 20, 4, ['dccb', 'c34b', 'c45b', 'bbbb']);
paint('hub_edge', 24, 0, ['gffe', '8997', '7665', 'dccb']);
const index = project.textures.findIndex(t => t.name === 'gyroscope_slab_rotor.png');
assert.ok(index >= 0);
const fresh = texture('gyroscope_slab_rotor', 32, { source: rotor });
project.textures[index] = { ...fresh, id: project.textures[index].id, uuid: project.textures[index].uuid };

const T = index;
const fixed = (u, v, w, h) => face([u, v, u + w, v + h], T);
const top = (u, v, x, z, a, b) => face([u + a[0] - x, v + a[2] - z, u + b[0] - x, v + b[2] - z], T);
const bottom = (u, v, x, z, a, b) => face([u + a[0] - x, v + z - b[2], u + b[0] - x, v + z - a[2]], T);
const side = (u, v, lo, hi, y, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo],
    east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + y - b[1], u + r, v + y - a[1]], T);
};
const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(0, 0, 4, 4, a, b), down: bottom(8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(0, name.endsWith('north') && s === 'north' ? 10 : 8, 4, 12, 7, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(8, 8, 5, 11, 7, s, a, b)])),
}, 4);
const weight = (name, a, b) => cube(name, a, b, {
  up: top(0, 0, 4, 4, a, b), down: bottom(8, 0, 4, 12, a, b),
  ...Object.fromEntries(['north', 'south', 'east', 'west'].map(s => [s, fixed(14, 8, 1, 2)])),
}, 4);
const spoke = (name, a, b, along) => cube(name, a, b, {
  up: fixed(16, 0, ...(along === 'x' ? [1, 2] : [2, 1])), down: fixed(18, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  ...Object.fromEntries((along === 'x' ? ['north', 'south'] : ['west', 'east']).map(s => [s, fixed(16, 2, 1, 2)])),
}, 4);
const at = c => ({ ...c, origin: [8, 6, 8] });
// Source rotor centre (8,6,8); the exporter lifts it 2 px (ROTOR_DROP = -2), unchanged.
const rotors = [
  rim('rotor_rim_north', [6, 5, 4], [10, 7, 5], ['north', 'west', 'east'], ['south']),
  rim('rotor_rim_south', [6, 5, 11], [10, 7, 12], ['south', 'west', 'east'], ['north']),
  rim('rotor_rim_west', [4, 5, 6], [5, 7, 10], ['west', 'north', 'south'], ['east']),
  rim('rotor_rim_east', [11, 5, 6], [12, 7, 10], ['east', 'north', 'south'], ['west']),
  weight('rotor_weight_nw', [5, 5, 5], [6, 7, 6]),
  weight('rotor_weight_ne', [10, 5, 5], [11, 7, 6]),
  weight('rotor_weight_sw', [5, 5, 10], [6, 7, 11]),
  weight('rotor_weight_se', [10, 5, 10], [11, 7, 11]),
  spoke('rotor_spoke_west', [5, 5, 7], [6, 7, 9], 'x'),
  spoke('rotor_spoke_east', [10, 5, 7], [11, 7, 9], 'x'),
  spoke('rotor_spoke_north', [7, 5, 5], [9, 7, 6], 'z'),
  spoke('rotor_spoke_south', [7, 5, 10], [9, 7, 11], 'z'),
  cube('rotor_hub', [6, 4, 6], [10, 8, 10], { up: fixed(20, 0, 4, 4), down: fixed(20, 4, 4, 4),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(24, 0, 4, 4)])) }, 5),
].map(at);
const rotorGroup = project.groups.find(g => g.name === 'rotor');
project.outliner.find(g => g.uuid === rotorGroup.uuid).children = rotors.map(c => c.uuid);
project.elements = [...frame, ...rotors];
assert.ok(project.elements.every(c => SIDES.every(s => s in c.faces)));
writeFileSync(target, JSON.stringify(project));
console.log(`Revised gyroscope_slab.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes.`);
