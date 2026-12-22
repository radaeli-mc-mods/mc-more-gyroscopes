// Bootstrap of the polished Mini Gyroscope (`mini_gyroscope`), design line A revised
// ("compact open rotor", 8x10x8 px, 6 faces). Aligns bearing foot, underside brass socket ring, clean
// continuous machined brass 13-cube octagonal rotor (no dark stripe), and outward-only beveled redstone
// indicator with the visual standard established on the standard `gyroscope`.
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('mini_gyroscope.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Source already exists; refine the .bbmodel instead of bootstrapping again.');

const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (image, name, x, y, map) => blit(image, checkMap(name, map, map[0].length, map.length), x, y);

// --- CAPS (32x32) ----------------------------------------------------------------------------
paint(caps, 'foot_top', 0, 0, [
  'Rgffeedr',
  'f......d',
  'e......c',
  'e......c',
  'd......c',
  'd......b',
  'c......b',
  'rdccccbr',
]);
paint(caps, 'foot_bottom', 16, 0, [
  '2eedddc2',
  'd......c',
  'd......b',
  'c......b',
  'c......b',
  'c......b',
  'b......b',
  '2ccbbbb2',
]);

// --- SIDES (32x32) ---------------------------------------------------------------------------
paint(sides, 'foot_outer', 0, 0, [
  '48989884',
  '30000003',
]);
paint(sides, 'foot_bore', 16, 0, [
  'cccccc',
  '000000',
]);

// --- ROTOR (32x32) ---------------------------------------------------------------------------
paint(rotor, 'rim_top', 0, 0, [
  '..hggf..',
  '.g....d.',
  'g......c',
  'g......c',
  'f......c',
  'f......c',
  '.e....b.',
  '..dccb..',
]);
paint(rotor, 'rim_bottom', 8, 0, [
  '..bbbb..',
  '.b....b.',
  'b......b',
  'b......b',
  'b......b',
  'b......b',
  '.b....b.',
  '..bbbb..',
]);
paint(rotor, 'rim_outer', 0, 8, [
  'fgffgfgf',
  'efeeedef',
  'dedddcde',
  'cdcccbcd',
]);
paint(rotor, 'rim_inner', 8, 8, [
  'dddddd',
  'cccccc',
  'cccccc',
  'bbbbbb',
]);
paint(rotor, 'weight_side', 14, 8, ['f', 'e', 'd', 'b']);
paint(rotor, 'spoke_top', 16, 0, ['fe', 'ed']);
paint(rotor, 'spoke_bottom', 18, 0, ['cb', 'cb']);
paint(rotor, 'spoke_edge', 16, 2, ['d', 'b']);
paint(rotor, 'hub_top', 20, 0, [
  'hggf',
  'g87d',
  'g76c',
  'fdcb',
]);
paint(rotor, 'hub_bottom', 20, 4, [
  'dccb',
  'c34b',
  'c45b',
  'bbbb',
]);
paint(rotor, 'hub_edge', 24, 0, [
  'gffe',
  '7886',
  '5664',
  'dccb',
]);

const textures = [
  texture('mini_gyroscope_caps', 32, { source: caps, particle: true }),
  texture('mini_gyroscope_sides', 32, { source: sides }),
  texture('mini_gyroscope_rotor', 32, { source: rotor }),
];
const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, x, z, a, b) => face([u + a[0] - x, v + a[2] - z, u + b[0] - x, v + b[2] - z], tex);
const bottom = (tex, u, v, x, z, a, b) => face([u + a[0] - x, v + z - b[2], u + b[0] - x, v + z - a[2]], tex);
const side = (tex, u, v, lo, hi, y, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo],
    east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + y - b[1], u + r, v + y - a[1]], tex);
};

// --- Frame (8 cubes, models/block/mini_gyroscope/base.json) ----------------------------------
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

// --- Rotor (13 cubes, centred at (8,8,8), ROTOR_DROP = 0) ------------------------------------
const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(2, 0, 0, 4, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(2, 0, 8, 4, 12, 10, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(2, 8, 8, 5, 11, 10, s, a, b)])),
}, 4);
const weight = (name, a, b) => cube(name, a, b, {
  up: top(2, 0, 0, 4, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(['north', 'south', 'east', 'west'].map(s => [s, fixed(2, 14, 8, 1, 4)])),
}, 4);
const spoke = (name, a, b, along) => cube(name, a, b, {
  up: fixed(2, 16, 0, ...(along === 'x' ? [1, 2] : [2, 1])), down: fixed(2, 18, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  ...Object.fromEntries((along === 'x' ? ['north', 'south'] : ['west', 'east']).map(s => [s, fixed(2, 16, 2, 1, 2)])),
}, 4);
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
  cube('rotor_hub', [6, 6, 6], [10, 10, 10], {
    up: fixed(2, 20, 0, 4, 4), down: fixed(2, 20, 4, 4, 4),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(2, 24, 0, 4, 4)])),
  }, 5),
];
for (const c of rotors) c.origin = [8, 8, 8];

writeProject(target, {
  name: 'mini_gyroscope',
  elements: [...frame, ...rotors],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 8, 8], rotors)],
});
console.log(`Wrote mini_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes.`);
