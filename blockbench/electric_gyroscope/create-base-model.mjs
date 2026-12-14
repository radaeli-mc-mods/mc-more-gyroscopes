// Bootstrap of the Electric Gyroscope, approved design line A ("open lattice + wound motor").
// Writes electric_gyroscope.bbmodel. Open iron girder cage with ceramic collars, recessed FE copper
// terminal plate underneath (y=0, no Create shaft), a 3D wound copper electric motor + iron stator yokes
// at the base of the 2x2 internal steel axle, and a heavy brass rotor with a copper induction hub band.
// Modelled for mount DOWN. Rotor centre is (8,10,8); export-assets.mjs drops rotor_* by 2 px to (8,8,8)
// and GyroscopePose.rotorOffset lifts it back. Integer coords, 1 texel = 1 unit.
import { existsSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('electric_gyroscope.bbmodel', import.meta.url);
assert.ok(!existsSync(target), 'electric_gyroscope.bbmodel already exists; refine in Blockbench instead of rerunning bootstrap.');

const CAPS = 0, SIDES = 1, ROTOR = 2;
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// Top of base perimeter (y 3) + recessed FE stator floor (y 1) with copper power traces to the motor.
paint(caps, 'base_top', 0, 0, [
  '9999999999999998',
  '9R888888888888R7',
  '9833333O33333387',
  '9835555U55555387',
  '9835444U44445387',
  '9835444444445387',
  '9835444444445387',
  '98OUU444444UUO87',
  '98kUU444444UUk87',
  '9835444444445387',
  '9835444444445387',
  '9835444U44445387',
  '9835555U55555387',
  '9833333k33333387',
  '9R888888888888r7',
  '8777777777777776',
]);
// Closed FE mounting face (y 0): solid riveted iron frame around a Create copper FE terminal plate + ceramic ring.
paint(caps, 'bottom', 16, 0, [
  '2222222222222222',
  '2333333333333332',
  '234R44444444r432',
  '2344uuuuuuuu4432',
  '234uOqqqqqqOu432',
  '234uqPPPPPPku432',
  '234uqPfeedPku432',
  '234uqPe87dPku432',
  '234uqPe76dPku432',
  '234uqPddccPku432',
  '234uqPPPPPPku432',
  '234uKkkkkkkKu432',
  '2344uuuuuuuu4432',
  '234r44444444r432',
  '2333333333333332',
  '2222222222222222',
]);
// Roof (top frame y 16) with corner rivets over the columns.
paint(caps, 'roof', 0, 16, [
  '9999999999999998',
  '9R888888888888R7',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '9R888888888888r7',
  '8777777777777776',
]);
paint(caps, 'roof_under', 16, 16, [
  '2222222222222222',
  '2333333333333332',
  ...Array(12).fill('23............32'),
  '2333333333333332',
  '2222222222222222',
]);

// Base outer side (16x3): redstone slot x 5..11 (y 1..2) + dark recessed LED bezel x 12..14 (y 1..2).
paint(sides, 'base_outer', 0, 0, [
  '3999999999999993',
  '3R765000000400r3',
  '2333333333333332',
]);
paint(sides, 'base_inner', 16, 0, [
  '3777777777777773',
  '3666666666666663',
  '2444444444444442',
]);
paint(sides, 'top_outer', 0, 3, [
  '3999999999999993',
  '2R555555555555R2',
]);
paint(sides, 'top_inner', 16, 3, [
  '3666666666666663',
  '2444444444444442',
]);
// Slender 2x11 girder columns with ceramic insulator collars top & bottom and inner copper power busbar.
paint(sides, 'column_outer', 0, 5, ['wP', 'Pp', '97', 'R6', '75', 'R6', '75', 'R6', '75', 'Pp', 'p4']);
paint(sides, 'column_inner', 2, 5, ['Pp', 'O6', 'U5', 'O6', 'U5', 'O6', 'U5', 'O6', 'U5', 'Pp', '32']);
// 3D Wound copper electric motor drum (6x3 sides: alternating horizontal copper wire windings; 6x6 top with ceramic ring).
paint(sides, 'motor_side', 4, 5, [
  'qOOOOK',
  'oUUUku',
  'qOOOOK',
]);
paint(sides, 'motor_top', 10, 5, [
  'wWWWWP',
  'WppppP',
  'Wp44pP',
  'Wp44pP',
  'WppppP',
  'Pppppp',
]);
// Riveted iron stator pole yokes clamping the copper windings on West/East.
paint(sides, 'yoke_outer', 16, 5, [
  '8997',
  'R66r',
  '3442',
]);
paint(sides, 'yoke_edge', 20, 5, ['8', '6', '3']);
paint(sides, 'yoke_top', 21, 5, ['9', 'R', '7', 'r']);
// Copper-banded iron bearing collar (4x1) with brass top bushing (4x4), plus 2x3 steel motor spindle.
paint(sides, 'collar_side', 4, 8, ['O66K']);
paint(sides, 'collar_top', 4, 9, [
  'hggf',
  'g87d',
  'g76c',
  'fdcb',
]);
paint(sides, 'spindle_side', 8, 9, [
  '85',
  '74',
  'ec',
]);

// Heavy brass rotor (4..12, 4 px rim, copper induction equator band on iron hub, north balance mark b).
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
paint(rotor, 'hub_edge', 24, 0, ['gffe', 'qOOK', 'oUUu', 'dccb']);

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

// Frame & wound motor (18 fixed cubes).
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
const column = (name, x, z, outer, inner) => cube(name, [x, 3, z], [x + 2, 14, z + 2], {
  ...Object.fromEntries(outer.map(s => [s, fixed(SIDES, 0, 5, 2, 11)])),
  ...Object.fromEntries(inner.map(s => [s, fixed(SIDES, 2, 5, 2, 11)])),
}, 1);

const frame = [
  baseBeam('base_north', [0, 0, 0], [16, 3, 2], ['north', 'west', 'east'], ['south']),
  baseBeam('base_south', [0, 0, 14], [16, 3, 16], ['south', 'west', 'east'], ['north']),
  baseBeam('base_west', [0, 0, 2], [2, 3, 14], ['west'], ['east']),
  baseBeam('base_east', [14, 0, 2], [16, 3, 14], ['east'], ['west']),
  cube('stator_floor', [2, 0, 2], [14, 1, 14], {
    up: top(CAPS, 0, 0, 0, 0, [2, 0, 2], [14, 1, 14]),
    down: bottom(CAPS, 16, 0, 0, 16, [2, 0, 2], [14, 1, 14]),
  }, 1),
  // Central 3D wound copper motor + iron stator yokes + bearing collar + 2x2 internal steel axle
  cube('motor_drum', [5, 1, 5], [11, 4, 11], {
    north: fixed(SIDES, 4, 5, 6, 3), south: fixed(SIDES, 4, 5, 6, 3),
    west: fixed(SIDES, 4, 5, 6, 3), east: fixed(SIDES, 4, 5, 6, 3),
    up: fixed(SIDES, 10, 5, 6, 6),
  }, 2),
  cube('motor_yoke_west', [4, 1, 6], [5, 4, 10], {
    west: fixed(SIDES, 16, 5, 4, 3), north: fixed(SIDES, 20, 5, 1, 3), south: fixed(SIDES, 20, 5, 1, 3),
    up: fixed(SIDES, 21, 5, 1, 4),
  }, 1),
  cube('motor_yoke_east', [11, 1, 6], [12, 4, 10], {
    east: fixed(SIDES, 16, 5, 4, 3), north: fixed(SIDES, 20, 5, 1, 3), south: fixed(SIDES, 20, 5, 1, 3),
    up: fixed(SIDES, 21, 5, 1, 4),
  }, 1),
  cube('motor_collar', [6, 4, 6], [10, 5, 10], {
    north: fixed(SIDES, 4, 8, 4, 1), south: fixed(SIDES, 4, 8, 4, 1),
    west: fixed(SIDES, 4, 8, 4, 1), east: fixed(SIDES, 4, 8, 4, 1),
    up: fixed(SIDES, 4, 9, 4, 4),
  }, 2),
  cube('spindle_low', [7, 5, 7], [9, 8, 9], {
    north: fixed(SIDES, 8, 9, 2, 3), south: fixed(SIDES, 8, 9, 2, 3),
    west: fixed(SIDES, 8, 9, 2, 3), east: fixed(SIDES, 8, 9, 2, 3),
  }, 5),
  // Four corner columns & top frame
  column('column_nw', 0, 0, ['north', 'west'], ['south', 'east']),
  column('column_ne', 14, 0, ['north', 'east'], ['south', 'west']),
  column('column_sw', 0, 14, ['south', 'west'], ['north', 'east']),
  column('column_se', 14, 14, ['south', 'east'], ['north', 'west']),
  topBeam('top_north', [0, 14, 0], [16, 16, 2], ['north', 'west', 'east'], ['south']),
  topBeam('top_south', [0, 14, 14], [16, 16, 16], ['south', 'west', 'east'], ['north']),
  topBeam('top_west', [0, 14, 2], [2, 16, 14], ['west'], ['east']),
  topBeam('top_east', [14, 14, 2], [16, 16, 14], ['east'], ['west']),
];

// Rotor (13 cubes, world centre (8,10,8); exporter drops y by ROTOR_DROP = 2).
const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(ROTOR, 0, 0, 4, 4, a, b), down: bottom(ROTOR, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(ROTOR, 0, name.endsWith('north') && s === 'north' ? 12 : 8, 4, 12, 12, s, a, b)])),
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

writeProject(target, {
  name: 'electric_gyroscope',
  elements: [...frame, ...rotors],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 10, 8], rotors)],
});
console.log(`Created electric_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes, rotor centre (8,10,8).`);
