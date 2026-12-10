// One-time revision of the saved compact source (2026-12-10 design review): the heavy brass rotor of the inline
// flywheel on the mini. Rotor centre rises to (8,8,8): a 4 px rim closed into an octagon by four counterweights,
// 2 px spokes and an iron hub with brass bushing faces. The bearing foot becomes a full 2 px ring. Create's half
// shaft grows to 6 px to reach the hub. Refuses to run on anything but the previous 12 + 9 cube source.
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('mini_gyroscope.bbmodel', import.meta.url);
const previous = JSON.parse(readFileSync(target, 'utf8'));
assert.equal(previous.elements.length, 21, 'Expected the 12 + 9 cube compact source; do not reapply.');
assert.deepEqual(previous.elements.find(c => c.name === 'rotor_hub').from, [6, 4, 6]);

const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (image, name, x, y, map) => blit(image, checkMap(name, map, map[0].length, map.length), x, y);
// Bearing foot: the collar's top face is the brass bushing (guide §3), clamped by riveted iron corners.
paint(caps, 'foot_top', 0, 0, [
  'Rhggggfr', 'g......d', 'g......c', 'g......c', 'g......c', 'g......c', 'f......c', 'rddddccr',
]);
// Mounting face: iron corners and the brass socket ring around the 6 x 6 bore.
paint(caps, 'foot_bottom', 16, 0, [
  '2cccccc2', 'c......b', 'c......b', 'c......b', 'c......b', 'c......b', 'c......b', '2bbbbbb2',
]);
// Outer sides: lit lip with corner rivets over the dark groove that carries the X/Z redstone strip (x 5..11).
paint(sides, 'foot_outer', 0, 0, ['R777777r', '50000004']);
paint(sides, 'foot_bore', 16, 0, ['222222', '111111']);
// Heavy brass rotor, scaled from the inline flywheel to the 8 px rim.
paint(rotor, 'rim_top', 0, 0, [
  '..hbbf..', '.g....c.', 'g......c', 'g......c', 'g......c', 'f......c', '.e....c.', '..dccb..',
]);
paint(rotor, 'rim_bottom', 8, 0, [
  '..bbbb..', '.b....b.', 'b......b', 'b......b', 'b......b', 'b......b', '.b....b.', '..bbbb..',
]);
paint(rotor, 'rim_outer', 0, 8, ['effffffe', 'dffffffd', 'ceeeeeec', 'bccccccb']);
paint(rotor, 'rim_mark', 0, 12, ['effbbffe', 'dffbbffd', 'ceebbeec', 'bccbbccb']);
paint(rotor, 'rim_inner', 8, 8, ['dddddd', 'cccccc', 'cccccc', 'bbbbbb']);
paint(rotor, 'weight_side', 14, 8, ['f', 'e', 'd', 'b']);
paint(rotor, 'spoke_top', 16, 0, ['fe', 'ed']);
paint(rotor, 'spoke_bottom', 18, 0, ['cb', 'cb']);
paint(rotor, 'spoke_edge', 16, 2, ['d', 'b']);
paint(rotor, 'hub_top', 20, 0, ['hggf', 'g98d', 'g87c', 'fdcb']);
paint(rotor, 'hub_bottom', 20, 4, ['dccb', 'c34b', 'c45b', 'bbbb']);
paint(rotor, 'hub_edge', 24, 0, ['gffe', '8997', '7665', 'dccb']);
const textures = [texture('mini_gyroscope_caps', 32, { source: caps, particle: true }),
  texture('mini_gyroscope_sides', 32, { source: sides }), texture('mini_gyroscope_rotor', 32, { source: rotor })];

const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, x, z, a, b) => face([u + a[0] - x, v + a[2] - z, u + b[0] - x, v + b[2] - z], tex);
const bottom = (tex, u, v, x, z, a, b) => face([u + a[0] - x, v + z - b[2], u + b[0] - x, v + z - a[2]], tex);
const side = (tex, u, v, lo, hi, y, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo],
    east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + y - b[1], u + r, v + y - a[1]], tex);
};

// Foot: 1 px ring, x/z 4..12 around the 5..11 bore, y 0..2. Contact faces between tiles are disabled.
const frame = [];
const tiles = [
  ['nw', [4, 4], [5, 5], ['north', 'west'], []], ['north', [5, 4], [11, 5], ['north'], ['south']],
  ['ne', [11, 4], [12, 5], ['north', 'east'], []], ['west', [4, 5], [5, 11], ['west'], ['east']],
  ['east', [11, 5], [12, 11], ['east'], ['west']], ['sw', [4, 11], [5, 12], ['south', 'west'], []],
  ['south', [5, 11], [11, 12], ['south'], ['north']], ['se', [11, 11], [12, 12], ['south', 'east'], []],
];
for (const [name, lo, hi, outer, bore] of tiles) {
  const a = [lo[0], 0, lo[1]], b = [hi[0], 2, hi[1]];
  frame.push(cube(`foot_${name}`, a, b, {
    up: top(0, 0, 0, 4, 4, a, b), down: bottom(0, 16, 0, 4, 12, a, b),
    ...Object.fromEntries(outer.map(s => [s, side(1, 0, 0, 4, 12, 2, s, a, b)])),
    ...Object.fromEntries(bore.map(s => [s, side(1, 16, 0, 5, 11, 2, s, a, b)])),
  }, 1));
}

const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(2, 0, 0, 4, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(2, 0, name.endsWith('north') && s === 'north' ? 12 : 8, 4, 12, 10, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(2, 8, 8, 5, 11, 10, s, a, b)])),
}, 4);
// Counterweights close each 2 px chamfer step diagonally, as on the inline flywheel.
const weight = (name, a, b) => cube(name, a, b, {
  up: top(2, 0, 0, 4, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(['north', 'south', 'east', 'west'].map(s => [s, fixed(2, 14, 8, 1, 4)])),
}, 4);
const spoke = (name, a, b, along) => cube(name, a, b, {
  up: fixed(2, 16, 0, ...(along === 'x' ? [1, 2] : [2, 1])), down: fixed(2, 18, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  ...Object.fromEntries((along === 'x' ? ['north', 'south'] : ['west', 'east']).map(s => [s, fixed(2, 16, 2, 1, 2)])),
}, 4);
// Source and exported partial share centre (8,8,8): no rotor drop and no runtime offset.
const rotors = [
  rim('rotor_rim_north', [6, 6, 4], [10, 10, 5], ['north', 'west', 'east'], ['south']),
  rim('rotor_rim_south', [6, 6, 11], [10, 10, 12], ['south', 'west', 'east'], ['north']),
  rim('rotor_rim_west', [4, 6, 6], [5, 10, 10], ['west', 'north', 'south'], ['east']),
  rim('rotor_rim_east', [11, 6, 6], [12, 10, 10], ['east', 'north', 'south'], ['west']),
  weight('rotor_weight_nw', [5, 6, 5], [6, 10, 6]),
  weight('rotor_weight_ne', [10, 6, 5], [11, 10, 6]),
  weight('rotor_weight_sw', [5, 6, 10], [6, 10, 11]),
  weight('rotor_weight_se', [10, 6, 10], [11, 10, 11]),
  spoke('rotor_spoke_west', [5, 7, 7], [6, 9, 9], 'x'),
  spoke('rotor_spoke_east', [10, 7, 7], [11, 9, 9], 'x'),
  spoke('rotor_spoke_north', [7, 7, 5], [9, 9, 6], 'z'),
  spoke('rotor_spoke_south', [7, 7, 10], [9, 9, 11], 'z'),
  cube('rotor_hub', [6, 6, 6], [10, 10, 10], { up: fixed(2, 20, 0, 4, 4), down: fixed(2, 20, 4, 4, 4),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(2, 24, 0, 4, 4)])) }, 5),
];
writeProject(target, { name: 'mini_gyroscope', elements: [...frame, ...rotors], textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 8, 8], rotors)] });
console.log(`Revised mini_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes, rotor centre (8,8,8).`);
