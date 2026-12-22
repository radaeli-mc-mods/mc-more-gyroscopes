// Bootstrap of the polished Electric Gyroscope preview (`electric_gyroscope`), design line A
// ("open lattice + wound motor"). Applies the unified 2-px industrial iron frame standard (dark-mid outer
// perimeter + bright modulated inner bevel, corner rivets only, smooth mirrored 2-px columns preserving
// ceramic insulator collars & internal copper busbars), clean continuous brass rotor with copper induction
// hub band (no dark stripe), and clean beveled redstone/LED indicators.
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap, mirror } from '../_tools/bbtools.mjs';

const target = new URL('electric_gyroscope.bbmodel', import.meta.url);
assert.ok(!existsSync(target), 'electric_gyroscope.bbmodel already exists; refine in Blockbench instead of rerunning bootstrap.');

const CAPS = 0, SIDES = 1, ROTOR = 2;
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// --- CAPS (32x32) ----------------------------------------------------------------------------
// Top of base perimeter (y 3) + modulated recessed FE stator floor (y 1) with copper power traces to the motor.
paint(caps, 'base_top', 0, 0, [
  '4545544554455454',
  '4878878878878784',
  '5834343O34343385',
  '4735454U45454374',
  '5845445U54454485',
  '5834454445445385',
  '4735444444444374',
  '58OUU444444UUO85',
  '57kUU444444UUk75',
  '4834444444445384',
  '5735454445444375',
  '5844445U54454485',
  '4835454U45454384',
  '5734343k34343375',
  '4878878878878784',
  '4545544554455454',
]);
// Closed FE mounting face (y 0): dark-mid border + corner rivets + recessed copper FE terminal plate + ceramic ring.
paint(caps, 'bottom', 16, 0, [
  '2222322222232222',
  '23r3433433433r32',
  '2344343343443332',
  '3344uuuuuuuu4432',
  '234uOqqqqqqOu432',
  '244uqPPPPPPku442',
  '234uqPfeedPku432',
  '234uqPe87dPku432',
  '234uqPe76dPku432',
  '234uqPddccPku432',
  '344uqPPPPPPku432',
  '234uKkkkkkkKu432',
  '2344uuuuuuuu4432',
  '2343433433433432',
  '23r3343334334r32',
  '2222232222232222',
]);
// Roof (top frame y 16) matching standard gyroscope and create:industrial_iron_block.
paint(caps, 'roof', 0, 16, [
  '3445454454545443',
  '4R887887887887R4',
  '48............84',
  '58............75',
  '48............84',
  '57............85',
  '48............74',
  '48............84',
  '58............85',
  '47............74',
  '58............85',
  '48............84',
  '48............74',
  '57............85',
  '4R887887887887r4',
  '3445454454545443',
]);
paint(caps, 'roof_under', 16, 16, [
  '2222322222232222',
  '2334334334334332',
  ...Array(12).fill('23............32'),
  '2334334334334332',
  '2222232222232222',
]);

// --- SIDES (32x32) ---------------------------------------------------------------------------
// Unified 2-px industrial iron frame + redstone slot x 5..11 + dark LED bezel x 12..14 (y 1..2).
paint(sides, 'base_outer', 0, 0, [
  '3889889889889883',
  '3R765000000400R3',
  '2334333433343332',
]);
paint(sides, 'base_inner', 16, 0, [
  '3776776677677773',
  '3665665566566663',
  '2443444344434442',
]);
paint(sides, 'top_outer', 0, 3, [
  '3445454454544443',
  '3R898898898898R3',
]);
paint(sides, 'top_inner', 16, 3, [
  '3665665566566663',
  '2443444344434442',
]);

// Mirrored smooth 2-px columns preserving Electric's ceramic insulator collars (top & bottom)
// and continuous inner copper busbar, eliminating the old noisy alternating rivet ladder.
const colOuterL = ['Pw', '48', '38', '48', '37', '47', '37', '47', '36', '46', 'pP'];
const colInnerL = ['pP', '4k', '3O', '4k', '3O', '4k', '3O', '4k', '3U', '4U', 'pP'];
paint(sides, 'column_outer_L', 0, 5, colOuterL);
paint(sides, 'column_outer_R', 2, 5, mirror(colOuterL));
paint(sides, 'column_inner_L', 4, 5, colInnerL);
paint(sides, 'column_inner_R', 6, 5, mirror(colInnerL));

// 3D Wound copper electric motor drum (6x3 sides + 6x6 top with ceramic isolator ring).
paint(sides, 'motor_side', 8, 5, [
  'qOOOOK',
  'oUUUku',
  'qOOOOK',
]);
paint(sides, 'motor_top', 14, 5, [
  'wWWWWP',
  'WppppP',
  'Wp44pP',
  'Wp44pP',
  'WppppP',
  'Pppppp',
]);
// Riveted industrial iron stator yokes clamping the copper windings on West/East.
paint(sides, 'yoke_outer', 20, 5, [
  '4894',
  '3R6r',
  '2342',
]);
paint(sides, 'yoke_edge', 24, 5, ['4', '5', '3']);
paint(sides, 'yoke_top', 25, 5, ['4', 'R', '7', 'r']);
// Copper-banded iron bearing collar (4x1) + brass top bushing (4x4) + 2x3 steel motor spindle.
paint(sides, 'collar_side', 8, 8, ['O66K']);
paint(sides, 'collar_top', 8, 9, [
  'hggf',
  'g87d',
  'g76c',
  'fdcb',
]);
paint(sides, 'spindle_side', 12, 9, [
  '85',
  '74',
  'ec',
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
  texture('electric_gyroscope_caps', 32, { source: caps, particle: true }),
  texture('electric_gyroscope_sides', 32, { source: sides }),
  texture('electric_gyroscope_rotor', 32, { source: rotor }),
];

const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, x0, z0, a, b) => face([u + a[0] - x0, v + a[2] - z0, u + b[0] - x0, v + b[2] - z0], tex);
const bottom = (tex, u, v, x0, z1, a, b) => face([u + a[0] - x0, v + z1 - b[2], u + b[0] - x0, v + z1 - a[2]], tex);
const side = (tex, u, v, lo, hi, yTop, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo],
    east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + yTop - b[1], u + r, v + yTop - a[1]], tex);
};

// --- Frame & wound motor (18 fixed cubes) ----------------------------------------------------
const baseBeam = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(CAPS, 0, 0, 0, 0, a, b), down: bottom(CAPS, 16, 0, 0, 16, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(SIDES, 0, 0, 0, 16, 3, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(SIDES, 16, 0, 0, 16, 3, s, a, b)])),
}, 1);
const topBeam = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(CAPS, 0, 16, 0, 0, a, b), down: bottom(CAPS, 16, 16, 0, 16, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(SIDES, 0, 3, 0, 16, 16, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(SIDES, 16, 3, 0, 16, 16, s, a, b)])),
}, 1);
const colOuterLFace = fixed(SIDES, 0, 5, 2, 11);
const colOuterRFace = fixed(SIDES, 2, 5, 2, 11);
const colInnerLFace = fixed(SIDES, 4, 5, 2, 11);
const colInnerRFace = fixed(SIDES, 6, 5, 2, 11);

const frame = [
  baseBeam('base_north', [0, 0, 0], [16, 3, 2], ['north', 'west', 'east'], ['south']),
  baseBeam('base_south', [0, 0, 14], [16, 3, 16], ['south', 'west', 'east'], ['north']),
  baseBeam('base_west', [0, 0, 2], [2, 3, 14], ['west'], ['east']),
  baseBeam('base_east', [14, 0, 2], [16, 3, 14], ['east'], ['west']),
  cube('stator_floor', [2, 0, 2], [14, 1, 14], {
    up: top(CAPS, 0, 0, 0, 0, [2, 0, 2], [14, 1, 14]),
    down: bottom(CAPS, 16, 0, 0, 16, [2, 0, 2], [14, 1, 14]),
  }, 1),
  cube('motor_drum', [5, 1, 5], [11, 4, 11], {
    north: fixed(SIDES, 8, 5, 6, 3), south: fixed(SIDES, 8, 5, 6, 3),
    west: fixed(SIDES, 8, 5, 6, 3), east: fixed(SIDES, 8, 5, 6, 3),
    up: fixed(SIDES, 14, 5, 6, 6),
  }, 2),
  cube('motor_yoke_west', [4, 1, 6], [5, 4, 10], {
    west: fixed(SIDES, 20, 5, 4, 3), north: fixed(SIDES, 24, 5, 1, 3), south: fixed(SIDES, 24, 5, 1, 3),
    up: fixed(SIDES, 25, 5, 1, 4),
  }, 1),
  cube('motor_yoke_east', [11, 1, 6], [12, 4, 10], {
    east: fixed(SIDES, 20, 5, 4, 3), north: fixed(SIDES, 24, 5, 1, 3), south: fixed(SIDES, 24, 5, 1, 3),
    up: fixed(SIDES, 25, 5, 1, 4),
  }, 1),
  cube('motor_collar', [6, 4, 6], [10, 5, 10], {
    north: fixed(SIDES, 8, 8, 4, 1), south: fixed(SIDES, 8, 8, 4, 1),
    west: fixed(SIDES, 8, 8, 4, 1), east: fixed(SIDES, 8, 8, 4, 1),
    up: fixed(SIDES, 8, 9, 4, 4),
  }, 2),
  cube('spindle_low', [7, 5, 7], [9, 8, 9], {
    north: fixed(SIDES, 12, 9, 2, 3), south: fixed(SIDES, 12, 9, 2, 3),
    west: fixed(SIDES, 12, 9, 2, 3), east: fixed(SIDES, 12, 9, 2, 3),
  }, 5),
  cube('column_nw', [0, 3, 0], [2, 14, 2], { west: colOuterLFace, north: colOuterRFace, south: colInnerLFace, east: colInnerRFace }, 3),
  cube('column_ne', [14, 3, 0], [16, 14, 2], { north: colOuterLFace, east: colOuterRFace, west: colInnerLFace, south: colInnerRFace }, 3),
  cube('column_sw', [0, 3, 14], [2, 14, 16], { south: colOuterLFace, west: colOuterRFace, east: colInnerLFace, north: colInnerRFace }, 3),
  cube('column_se', [14, 3, 14], [16, 14, 16], { east: colOuterLFace, south: colOuterRFace, north: colInnerLFace, west: colInnerRFace }, 3),
  topBeam('top_north', [0, 14, 0], [16, 16, 2], ['north', 'west', 'east'], ['south']),
  topBeam('top_south', [0, 14, 14], [16, 16, 16], ['south', 'west', 'east'], ['north']),
  topBeam('top_west', [0, 14, 2], [2, 16, 14], ['west'], ['east']),
  topBeam('top_east', [14, 14, 2], [16, 16, 14], ['east'], ['west']),
];

// --- Rotor (13 cubes, world centre (8,10,8); exporter drops y by ROTOR_DROP = 2) ---------------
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
  name: 'electric_gyroscope',
  elements: [...frame, ...rotors],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 10, 8], rotors)],
});
console.log(`Created electric_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes.`);
