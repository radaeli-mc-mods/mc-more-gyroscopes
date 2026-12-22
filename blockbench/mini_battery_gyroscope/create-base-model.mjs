// Bootstrap of the polished Mini Battery Gyroscope preview (`mini_battery_gyroscope`), design line A
// ("vertical cell + mini wound motor", 8x12x8 px, 6 faces). Harmonizes the 3-layer FE battery casing with
// the industrial iron dark-outer-corner + bright-modulated-bevel grammar, clean continuous machined brass
// 13-cube rotor with copper induction hub band (no dark stripe), and clean beveled indicator/bar segments.
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('mini_battery_gyroscope.bbmodel', import.meta.url);
assert.ok(!existsSync(target), 'mini_battery_gyroscope.bbmodel already exists; refine in Blockbench instead of rerunning bootstrap.');

const CAPS = 0, SIDES = 1, ROTOR = 2;
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// --- CAPS (32x32) ----------------------------------------------------------------------------
// Top of battery cap (8x8, y=4): dark-mid outer corners + bright modulated inner frame + corner rivets + ceramic isolator ring.
paint(caps, 'cap_top', 0, 0, [
  '34545443',
  '4RPPPP R'.replace(' ', 'P'),
  '5PwwwwP4',
  '4Pw44wP5',
  '5Pw44wP4',
  '4PppppP5',
  '4rPPPPr4',
  '34545443',
]);
// Bottom FE charging contact face (8x8, y=0): dark iron corners around copper FE contact pad.
paint(caps, 'bat_bottom', 8, 0, [
  '22uuuu22',
  '2uOqqOu2',
  'uOqkKOku',
  'uqKddKku',
  'uqKccKku',
  'uKkkkkKu',
  '2uUUUUu2',
  '22uuuu22',
]);
// Top of mini wound motor (4x4, y=6): brass bushing collar around the 2x2 steel spindle.
paint(caps, 'motor_top', 16, 0, [
  'hggf',
  'g87d',
  'g76c',
  'fdcb',
]);

// --- SIDES (32x32) ---------------------------------------------------------------------------
// Harmonized 3-layer battery sides: dark-mid outer corners (3/4, zero corner seam, matching industrial_iron_block)
// + bright modulated cap bevel (898988) + 6-px dark gauge bezel + copper cell band + redstone groove.
paint(sides, 'bat_base_side', 0, 0, ['30000003']);
paint(sides, 'bat_cell_side', 0, 1, [
  '30000003',
  '4qOOOOu4',
]);
paint(sides, 'bat_cap_side', 0, 3, ['48989884']);
// Mini wound copper motor (4x2) + 2x2 internal steel spindle.
paint(sides, 'mini_motor_side', 8, 0, [
  'qOOK',
  'oUUu',
]);
paint(sides, 'spindle_side', 12, 0, [
  '85',
  '74',
]);

// --- ROTOR (32x32) ---------------------------------------------------------------------------
// Clean continuous machined brass 13-cube octagonal rotor (no dark stripe) + copper induction hub band.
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
  'qOOK',
  'oUUu',
  'dccb',
]);

const textures = [
  texture('mini_battery_gyroscope_caps', 32, { source: caps, particle: true }),
  texture('mini_battery_gyroscope_sides', 32, { source: sides }),
  texture('mini_battery_gyroscope_rotor', 32, { source: rotor }),
];

const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, x0, z0, a, b) => face([u + a[0] - x0, v + a[2] - z0, u + b[0] - x0, v + b[2] - z0], tex);
const bottom = (tex, u, v, x0, z1, a, b) => face([u + a[0] - x0, v + z1 - b[2], u + b[0] - x0, v + z1 - a[2]], tex);
const side = (tex, u, v, lo, hi, yTop, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo],
    east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + yTop - b[1], u + r, v + yTop - a[1]], tex);
};

// --- Frame (5 fixed cubes) -------------------------------------------------------------------
const fourSides = (tex, u, v, w, h) => Object.fromEntries(['north', 'south', 'east', 'west'].map(s => [s, fixed(tex, u, v, w, h)]));
const frame = [
  cube('bat_base', [4, 0, 4], [12, 1, 12], {
    ...fourSides(SIDES, 0, 0, 8, 1),
    down: fixed(CAPS, 8, 0, 8, 8),
  }, 1),
  cube('bat_cell', [4, 1, 4], [12, 3, 12], {
    ...fourSides(SIDES, 0, 1, 8, 2),
  }, 2),
  cube('bat_cap', [4, 3, 4], [12, 4, 12], {
    ...fourSides(SIDES, 0, 3, 8, 1),
    up: fixed(CAPS, 0, 0, 8, 8),
  }, 1),
  cube('mini_motor', [6, 4, 6], [10, 6, 10], {
    ...fourSides(SIDES, 8, 0, 4, 2),
    up: fixed(CAPS, 16, 0, 4, 4),
  }, 2),
  cube('spindle_low', [7, 6, 7], [9, 8, 9], {
    ...fourSides(SIDES, 12, 0, 2, 2),
  }, 5),
];

// --- Rotor (13 cubes, centre (8,10,8); exporter drops y by ROTOR_DROP = 2) -------------------
const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(ROTOR, 0, 0, 4, 4, a, b), down: bottom(ROTOR, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(ROTOR, 0, 8, 4, 12, 12, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(ROTOR, 8, 8, 5, 11, 12, s, a, b)])),
}, 4);
const weight = (name, a, b) => cube(name, a, b, {
  up: top(ROTOR, 0, 0, 4, 4, a, b), down: bottom(ROTOR, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(['north', 'south', 'east', 'west'].map(s => [s, fixed(ROTOR, 14, 8, 1, 4)])),
}, 4);
const spoke = (name, a, b, along) => cube(name, a, b, {
  up: fixed(ROTOR, 16, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  down: fixed(ROTOR, 18, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  ...Object.fromEntries((along === 'x' ? ['north', 'south'] : ['west', 'east']).map(s => [s, fixed(ROTOR, 16, 2, 1, 2)])),
}, 4);
const rotors = [
  rim('rotor_rim_north', [6, 8, 4], [10, 12, 5], ['north', 'west', 'east'], ['south']),
  rim('rotor_rim_south', [6, 8, 11], [10, 12, 12], ['south', 'west', 'east'], ['north']),
  rim('rotor_rim_west', [4, 8, 6], [5, 12, 10], ['west', 'north', 'south'], ['east']),
  rim('rotor_rim_east', [11, 8, 6], [12, 12, 10], ['east', 'north', 'south'], ['west']),
  weight('rotor_weight_nw', [5, 8, 5], [6, 12, 6]),
  weight('rotor_weight_ne', [10, 8, 5], [11, 12, 6]),
  weight('rotor_weight_sw', [5, 8, 10], [6, 12, 11]),
  weight('rotor_weight_se', [10, 8, 10], [11, 12, 11]),
  spoke('rotor_spoke_west', [5, 9, 7], [6, 11, 9], 'x'),
  spoke('rotor_spoke_east', [10, 9, 7], [11, 11, 9], 'x'),
  spoke('rotor_spoke_north', [7, 9, 5], [9, 11, 6], 'z'),
  spoke('rotor_spoke_south', [7, 9, 10], [9, 11, 11], 'z'),
  cube('rotor_hub', [6, 8, 6], [10, 12, 10], {
    up: fixed(ROTOR, 20, 0, 4, 4), down: fixed(ROTOR, 20, 4, 4, 4),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(ROTOR, 24, 0, 4, 4)])),
  }, 5),
];
for (const c of rotors) c.origin = [8, 10, 8];

writeProject(target, {
  name: 'mini_battery_gyroscope',
  elements: [...frame, ...rotors],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 10, 8], rotors)],
});
console.log(`Created mini_battery_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes.`);
