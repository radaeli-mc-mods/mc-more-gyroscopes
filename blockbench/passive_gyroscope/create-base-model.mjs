// Bootstrap of the Passive Gyroscope, approved design line A ("inertial flywheel in double-bearing cradle").
// Writes passive_gyroscope.bbmodel. 100% official industrial iron + brass palette (zero copper, zero ceramic,
// zero emissive LED). Solid bolted mounting base (y=0, no Create shaft), double-bearing iron/brass cradle
// with a top bridge and continuous vertical 2x2 steel axle, and a heavy cast-iron flywheel accented in brass.
// Modelled for mount DOWN. Rotor centre is (8,8,8) so ROTOR_DROP = 0. Integer coords, 1 texel = 1 unit.
import { existsSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('passive_gyroscope.bbmodel', import.meta.url);
assert.ok(!existsSync(target), 'passive_gyroscope.bbmodel already exists; refine in Blockbench instead of rerunning bootstrap.');

const CAPS = 0, SIDES = 1, ROTOR = 2;
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, '3');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// Top of base perimeter (y 3) + stepped heavy cast-iron floor (y 2).
paint(caps, 'base_top', 0, 0, [
  '9999999999999998',
  '9R888888888888R7',
  '9844444444444487',
  '984R55555555r487',
  '9845666666665487',
  '9845655555565487',
  '9845654444565487',
  '9845654334565487',
  '9845654334565487',
  '9845654444565487',
  '9845655555565487',
  '9845666666665487',
  '984r55555555r487',
  '9844444444444487',
  '9R888888888888r7',
  '8777777777777776',
]);
// Solid bolted mounting plate (y 0): no shaft bore, no copper, pure mechanical anchor plate.
paint(caps, 'bottom', 16, 0, [
  '2222222222222222',
  '2333333333333332',
  '234r44444444r432',
  '2343333333333432',
  '2343444444443432',
  '2343433333343432',
  '234343cccc343432',
  '234343c44c343432',
  '234343c44c343432',
  '234343cccc343432',
  '2343433333343432',
  '2343444444443432',
  '2343333333333432',
  '234r44444444r432',
  '2333333333333332',
  '2222222222222222',
]);
// Roof (y 16): top perimeter + central bearing bridge with brass bearing cap in center.
paint(caps, 'roof', 0, 16, [
  '9999999999999998',
  '9R888888888888R7',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '98............87',
  '989999fffe999987',
  '987777eddc777787',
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
  ...Array(5).fill('23............32'),
  '233333cccc333332',
  '233333cccc333332',
  ...Array(5).fill('23............32'),
  '2333333333333332',
  '2222222222222222',
]);

// Sides: base outer with redstone slot x 5..11 (y 1..2), columns, top beams, bridge, bearings & axle.
paint(sides, 'base_outer', 0, 0, [
  '3999999999999993',
  '3R766000000667R3',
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
paint(sides, 'column_outer', 0, 5, ['97', 'R6', '76', '75', 'R6', '76', '75', 'R6', '76', '75', '43']);
paint(sides, 'column_inner', 2, 5, ['76', 'r5', '65', '64', 'r5', '65', '64', 'r5', '65', '64', '32']);
paint(sides, 'bridge_side', 4, 5, [
  '9999feef9999',
  '4555cddc5554',
]);
paint(sides, 'bearing_side', 4, 7, ['8R7r']);
paint(sides, 'bearing_top', 4, 8, ['hggf', 'g87d', 'g76c', 'fdcb']);
paint(sides, 'bearing_bot', 8, 8, ['dccb', 'c43b', 'c32b', 'bbbb']);
paint(sides, 'spindle_side', 12, 8, ['85', '74', '64']);

// Heavy cast-iron inertial flywheel rotor (dark industrial iron rim + crisp bevels + brass counterweights, spokes, balance mark & hub bushings).
paint(rotor, 'rim_top', 0, 0, [
  '..9ff8..', '.g....d.', '8......5', '8......5', '8......5', '7......5', '.e....c.', '..6554..',
]);
paint(rotor, 'rim_bottom', 8, 0, [
  '..2222..', '.b....b.', '2......2', '2......2', '2......2', '2......2', '.b....b.', '..2222..',
]);
paint(rotor, 'rim_outer', 0, 8, ['89999998', '67777776', '45555554', '23333332']);
paint(rotor, 'rim_mark', 0, 12, ['89fgge98', '67effd76', '45deec54', '23bccb32']);
paint(rotor, 'rim_inner', 8, 8, ['555555', '444444', '333333', '222222']);
paint(rotor, 'weight_side', 14, 8, ['g', 'f', 'd', 'b']);
paint(rotor, 'spoke_top', 16, 0, ['fe', 'ed']);
paint(rotor, 'spoke_bottom', 18, 0, ['cb', 'cb']);
paint(rotor, 'spoke_edge', 16, 2, ['d', 'b']);
paint(rotor, 'hub_top', 20, 0, ['hggf', 'g87d', 'g76c', 'fdcb']);
paint(rotor, 'hub_bottom', 20, 4, ['dccb', 'c34b', 'c45b', 'bbbb']);
paint(rotor, 'hub_edge', 24, 0, ['gffe', '7886', '5664', 'dccb']);

const textures = [
  texture('passive_gyroscope_caps', 32, { source: caps, particle: true }),
  texture('passive_gyroscope_sides', 32, { source: sides }),
  texture('passive_gyroscope_rotor', 32, { source: rotor }),
];

const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, x0, z0, a, b) => face([u + a[0] - x0, v + a[2] - z0, u + b[0] - x0, v + b[2] - z0], tex);
const bottom = (tex, u, v, x0, z1, a, b) => face([u + a[0] - x0, v + z1 - b[2], u + b[0] - x0, v + z1 - a[2]], tex);
const side = (tex, u, v, lo, hi, yTop, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo],
    east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + yTop - b[1], u + r, v + yTop - a[1]], tex);
};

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
  cube('base_floor', [2, 0, 2], [14, 2, 14], {
    up: top(CAPS, 0, 0, 0, 0, [2, 0, 2], [14, 2, 14]),
    down: bottom(CAPS, 16, 0, 0, 16, [2, 0, 2], [14, 2, 14]),
  }, 1),
  // Double-bearing cradle + continuous vertical 2x2 steel axle
  cube('bearing_bot', [6, 2, 6], [10, 3, 10], {
    north: fixed(SIDES, 4, 7, 4, 1), south: fixed(SIDES, 4, 7, 4, 1),
    west: fixed(SIDES, 4, 7, 4, 1), east: fixed(SIDES, 4, 7, 4, 1),
    up: fixed(SIDES, 4, 8, 4, 4),
  }, 2),
  cube('spindle_low', [7, 3, 7], [9, 6, 9], {
    north: fixed(SIDES, 12, 8, 2, 3), south: fixed(SIDES, 12, 8, 2, 3),
    west: fixed(SIDES, 12, 8, 2, 3), east: fixed(SIDES, 12, 8, 2, 3),
  }, 5),
  cube('spindle_top', [7, 10, 7], [9, 13, 9], {
    north: fixed(SIDES, 12, 8, 2, 3), south: fixed(SIDES, 12, 8, 2, 3),
    west: fixed(SIDES, 12, 8, 2, 3), east: fixed(SIDES, 12, 8, 2, 3),
  }, 5),
  cube('bearing_top', [6, 13, 6], [10, 14, 10], {
    north: fixed(SIDES, 4, 7, 4, 1), south: fixed(SIDES, 4, 7, 4, 1),
    west: fixed(SIDES, 4, 7, 4, 1), east: fixed(SIDES, 4, 7, 4, 1),
    down: fixed(SIDES, 8, 8, 4, 4),
  }, 2),
  column('column_nw', 0, 0, ['north', 'west'], ['south', 'east']),
  column('column_ne', 14, 0, ['north', 'east'], ['south', 'west']),
  column('column_sw', 0, 14, ['south', 'west'], ['north', 'east']),
  column('column_se', 14, 14, ['south', 'east'], ['north', 'west']),
  topBeam('top_north', [0, 14, 0], [16, 16, 2], ['north', 'west', 'east'], ['south']),
  topBeam('top_south', [0, 14, 14], [16, 16, 16], ['south', 'west', 'east'], ['north']),
  topBeam('top_west', [0, 14, 2], [2, 16, 14], ['west'], ['east']),
  topBeam('top_east', [14, 14, 2], [16, 16, 14], ['east'], ['west']),
  cube('top_bridge', [2, 14, 7], [14, 16, 9], {
    north: fixed(SIDES, 4, 5, 12, 2), south: fixed(SIDES, 4, 5, 12, 2),
    up: top(CAPS, 0, 16, 0, 0, [2, 14, 7], [14, 16, 9]),
    down: bottom(CAPS, 16, 16, 0, 16, [2, 14, 7], [14, 16, 9]),
  }, 1),
];

const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(ROTOR, 0, 0, 4, 4, a, b), down: bottom(ROTOR, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(ROTOR, 0, name.endsWith('north') && s === 'north' ? 12 : 8, 4, 12, 10, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(ROTOR, 8, 8, 5, 11, 10, s, a, b)])),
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
    up: fixed(ROTOR, 20, 0, 4, 4), down: fixed(ROTOR, 20, 4, 4, 4),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(ROTOR, 24, 0, 4, 4)])),
  }, 5),
];

writeProject(target, {
  name: 'passive_gyroscope',
  elements: [...frame, ...rotors],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 8, 8], rotors)],
});
console.log(`Created passive_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes, rotor centre (8,8,8).`);
