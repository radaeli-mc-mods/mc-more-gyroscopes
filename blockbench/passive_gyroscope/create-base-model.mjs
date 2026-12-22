// Bootstrap of the polished Passive Gyroscope preview (`passive_gyroscope`), design line A
// ("inertial flywheel in double-bearing cradle"). Applies the unified 2-px industrial iron cage & mirrored
// smooth columns standard, cohesive top bridge with brass bearing cap, modulated cast-iron flywheel rotor
// accented in brass (100% iron + brass, zero copper/ceramic/LED), and clean beveled redstone indicator.
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap, mirror } from '../_tools/bbtools.mjs';

const target = new URL('passive_gyroscope.bbmodel', import.meta.url);
assert.ok(!existsSync(target), 'passive_gyroscope.bbmodel already exists; refine in Blockbench instead of rerunning bootstrap.');

const CAPS = 0, SIDES = 1, ROTOR = 2;
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, '3');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// --- CAPS (32x32) ----------------------------------------------------------------------------
// Top of base perimeter (y 3) + heavy modulated cast-iron floor (y 2) with corner bolts.
paint(caps, 'base_top', 0, 0, [
  '4545544554455454',
  '4878878878878784',
  '5844454454454485',
  '474R55655655r474',
  '5845655655655485',
  '5855565455565585',
  '4745654444565474',
  '5855544334455585',
  '5745644334465475',
  '4855554444555584',
  '5745655555565475',
  '5845565565565485',
  '484r55655655r484',
  '5744544544544475',
  '4878878878878784',
  '4545544554455454',
]);
// Solid bolted mounting plate (y 0): no shaft bore, no copper, pure mechanical anchor plate with brass bearing cap.
paint(caps, 'bottom', 16, 0, [
  '2222322222232222',
  '23r3433433433r32',
  '2344343343443332',
  '3343433433434332',
  '2334434343443432',
  '2433433333343342',
  '234334eddc433432',
  '233434d44c434332',
  '234334c44b433432',
  '233434ccbb434332',
  '3433433333343332',
  '2343443434434432',
  '2334334334334332',
  '2343433433433432',
  '23r3343334334r32',
  '2222232222232222',
]);
// Roof (y 16): unified 2-px perimeter + central bearing bridge with machined brass upper cap.
paint(caps, 'roof', 0, 16, [
  '3445454454545443',
  '4R887887887887R4',
  '48............84',
  '58............75',
  '48............84',
  '57............85',
  '48............74',
  '487878gffe878784',
  '586767dccb767685',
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
  ...Array(5).fill('23............32'),
  '233433dccb334332',
  '233333ccbb333332',
  ...Array(5).fill('23............32'),
  '2334334334334332',
  '2222232222232222',
]);

// --- SIDES (32x32) ---------------------------------------------------------------------------
paint(sides, 'base_outer', 0, 0, [
  '3889889889889883',
  '3R765000000567R3',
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

const colOuterL = ['38', '48', '48', '37', '48', '47', '37', '47', '36', '37', '36'];
const colInnerL = ['36', '46', '35', '35', '45', '35', '35', '34', '34', '34', '24'];
paint(sides, 'column_outer_L', 0, 5, colOuterL);
paint(sides, 'column_outer_R', 2, 5, mirror(colOuterL));
paint(sides, 'column_inner_L', 4, 5, colInnerL);
paint(sides, 'column_inner_R', 6, 5, mirror(colInnerL));

paint(sides, 'bridge_side', 8, 5, [
  '4556gffe6554',
  '3787dccb7873',
]);
paint(sides, 'bearing_side', 8, 7, ['4R7r']);
paint(sides, 'bearing_top', 8, 8, ['hggf', 'g87d', 'g76c', 'fdcb']);
paint(sides, 'bearing_bot', 12, 8, ['dccb', 'c43b', 'c32b', 'bbbb']);
paint(sides, 'spindle_side', 16, 8, ['85', '74', '64']);

// --- ROTOR (32x32) ---------------------------------------------------------------------------
// Heavy modulated cast-iron inertial flywheel rim + brass corner weights, spokes & hub bushings (no jarring stripe).
paint(rotor, 'rim_top', 0, 0, [
  '..8877..',
  '.g....d.',
  '7......5',
  '7......5',
  '6......4',
  '6......4',
  '.e....c.',
  '..5544..',
]);
paint(rotor, 'rim_bottom', 8, 0, [
  '..2222..',
  '.b....b.',
  '2......2',
  '2......2',
  '2......2',
  '2......2',
  '.b....b.',
  '..2222..',
]);
paint(rotor, 'rim_outer', 0, 8, [
  '78788787',
  '56656656',
  '45455454',
  '23323332',
]);
paint(rotor, 'rim_inner', 8, 8, [
  '555555',
  '444444',
  '333333',
  '222222',
]);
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

// --- Frame (18 fixed cubes) ------------------------------------------------------------------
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
  cube('base_floor', [2, 0, 2], [14, 2, 14], {
    up: top(CAPS, 0, 0, 0, 0, [2, 0, 2], [14, 2, 14]),
    down: bottom(CAPS, 16, 0, 0, 16, [2, 0, 2], [14, 2, 14]),
  }, 1),
  cube('bearing_bot', [6, 2, 6], [10, 3, 10], {
    north: fixed(SIDES, 8, 7, 4, 1), south: fixed(SIDES, 8, 7, 4, 1),
    west: fixed(SIDES, 8, 7, 4, 1), east: fixed(SIDES, 8, 7, 4, 1),
    up: fixed(SIDES, 8, 8, 4, 4),
  }, 2),
  cube('spindle_low', [7, 3, 7], [9, 6, 9], {
    north: fixed(SIDES, 16, 8, 2, 3), south: fixed(SIDES, 16, 8, 2, 3),
    west: fixed(SIDES, 16, 8, 2, 3), east: fixed(SIDES, 16, 8, 2, 3),
  }, 5),
  cube('spindle_top', [7, 10, 7], [9, 13, 9], {
    north: fixed(SIDES, 16, 8, 2, 3), south: fixed(SIDES, 16, 8, 2, 3),
    west: fixed(SIDES, 16, 8, 2, 3), east: fixed(SIDES, 16, 8, 2, 3),
  }, 5),
  cube('bearing_top', [6, 13, 6], [10, 14, 10], {
    north: fixed(SIDES, 8, 7, 4, 1), south: fixed(SIDES, 8, 7, 4, 1),
    west: fixed(SIDES, 8, 7, 4, 1), east: fixed(SIDES, 8, 7, 4, 1),
    down: fixed(SIDES, 12, 8, 4, 4),
  }, 2),
  cube('column_nw', [0, 3, 0], [2, 14, 2], { west: colOuterLFace, north: colOuterRFace, south: colInnerLFace, east: colInnerRFace }, 3),
  cube('column_ne', [14, 3, 0], [16, 14, 2], { north: colOuterLFace, east: colOuterRFace, west: colInnerLFace, south: colInnerRFace }, 3),
  cube('column_sw', [0, 3, 14], [2, 14, 16], { south: colOuterLFace, west: colOuterRFace, east: colInnerLFace, north: colInnerRFace }, 3),
  cube('column_se', [14, 3, 14], [16, 14, 16], { east: colOuterLFace, south: colOuterRFace, north: colInnerLFace, west: colInnerRFace }, 3),
  topBeam('top_north', [0, 14, 0], [16, 16, 2], ['north', 'west', 'east'], ['south']),
  topBeam('top_south', [0, 14, 14], [16, 16, 16], ['south', 'west', 'east'], ['north']),
  topBeam('top_west', [0, 14, 2], [2, 16, 14], ['west'], ['east']),
  topBeam('top_east', [14, 14, 2], [16, 16, 14], ['east'], ['west']),
  cube('top_bridge', [2, 14, 7], [14, 16, 9], {
    north: fixed(SIDES, 8, 5, 12, 2), south: fixed(SIDES, 8, 5, 12, 2),
    up: top(CAPS, 0, 16, 0, 0, [2, 14, 7], [14, 16, 9]),
    down: bottom(CAPS, 16, 16, 0, 16, [2, 14, 7], [14, 16, 9]),
  }, 1),
];

// --- Rotor (13 cubes, centred at (8,8,8), ROTOR_DROP = 0) ------------------------------------
const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(ROTOR, 0, 0, 4, 4, a, b), down: bottom(ROTOR, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(ROTOR, 0, 8, 4, 12, 10, s, a, b)])),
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
for (const c of rotors) c.origin = [8, 8, 8];

writeProject(target, {
  name: 'passive_gyroscope',
  elements: [...frame, ...rotors],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 8, 8], rotors)],
});
console.log(`Created passive_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes.`);
