// Bootstrap of the polished standard Gyroscope (`gyroscope`), design line C ("open lattice").
// Implements polishing decisions 1-A (8x8x4 closed octagonal rotor with 1 px chamfer, world centre (8,10,8),
// ROTOR_DROP = 2, symmetric DOWN/UP offsets, >= 1.323 px spherical clearance) and unified 2-px industrial iron
// frame & columns (1-px dark outer perimeter + 1-px bright modulated inner window bevel, corner rivets only).
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import assert from 'node:assert/strict';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap, mirror } from '../_tools/bbtools.mjs';

const target = new URL('gyroscope.bbmodel', import.meta.url);
assert.ok(!existsSync(target), 'gyroscope.bbmodel already exists; refine in Blockbench instead of rerunning bootstrap.');

const CAPS = 0, SIDES = 1, ROTOR = 2;
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// --- CAPS (32x32) ----------------------------------------------------------------------------
// Top of the base (beams y 3, stubs y 2, collar y 4) seen from above: u = x, v = z.
// Unified dark-mid outer border + bright modulated inner bevel + beveled brass collar bushing.
paint(caps, 'base_top', 0, 0, [
  '4545544554455454',
  '4878878878878784',
  '58.....87.....85',
  '47.....76.....74',
  '58..gffeeeed..85',
  '58..f......d..85',
  '47..e......c..74',
  '5887e......c8785',
  '5776d......c7675',
  '48..d......b..84',
  '57..c......b..75',
  '58..dcccccbb..85',
  '48.....76.....84',
  '57.....76.....75',
  '4878878878878784',
  '4545544554455454',
]);
// Shaft face (y 0) seen from below: u = x, v = 16 - z. Beveled machined brass socket ring + corner rivets.
paint(caps, 'bottom', 16, 0, [
  '2222322222232222',
  '23r3433433433r32',
  '23............32',
  '33............32',
  '23..eeddddcc..32',
  '24..d......c..42',
  '23..d......b..32',
  '2334c......b4332',
  '2333c......b3332',
  '23..c......b..32',
  '34..b......b..32',
  '23..ccbbbbbb..32',
  '23............32',
  '23............32',
  '23r3343334334r32',
  '2222232222232222',
]);
// Roof (top frame y 16) matching create:industrial_iron_block top: dark-mid outer border, bright inner bevel + corner rivets.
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
// Unified 2-px industrial iron frame grammar (matching create:industrial_iron_block):
// 1-px dark-mid outer perimeter border (3/4/5) + 1-px bright modulated inner window bevel (8/9 -> 7/6), rivets at corners only.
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

// Mirrored column UVs continuing the exact 2-px horizontal frame profile vertically:
// col 0 = outer block corner border (3/4, identical on both faces meeting at the corner, zero seam),
// col 1 = bright modulated inner window bevel (8->7->6), no alternating rivet dots along the shaft.
const colOuterL = ['38', '48', '48', '37', '48', '47', '37', '47', '36', '37', '36'];
const colInnerL = ['36', '46', '35', '35', '45', '35', '35', '34', '34', '34', '24'];
paint(sides, 'column_outer_L', 0, 5, colOuterL);
paint(sides, 'column_outer_R', 2, 5, mirror(colOuterL));
paint(sides, 'column_inner_L', 4, 5, colInnerL);
paint(sides, 'column_inner_R', 6, 5, mirror(colInnerL));

// Bearing collar: iron housing with subtle plate modulation and rivets; dark bore inside.
paint(sides, 'collar_outer', 8, 5, [
  '99899898',
  '87787766',
  '7R6556r5',
  '45544554',
]);
paint(sides, 'collar_inner', 16, 5, [
  'cccccccc',
  '11111111',
  '00000000',
  '00000000',
]);
paint(sides, 'stub_side', 24, 5, ['86', '54']);

// --- ROTOR (32x32) ---------------------------------------------------------------------------
// Option A: 8x8x4 closed octagonal brass rotor with 1 px chamfer (x/z 4..12, y 8..12) + 4 corner weights + 2 px spokes + bushed hub.
paint(rotor, 'rim_top', 0, 0, [
  '.hhggff.',
  'he....ed',
  'g......c',
  'g......c',
  'f......c',
  'f......c',
  'ed....cb',
  '.dccbbb.',
]);
paint(rotor, 'rim_bottom', 8, 0, [
  '.bbbbbb.',
  'bc....cb',
  'b......b',
  'b......b',
  'b......b',
  'b......b',
  'bb....bb',
  '.bbbbbb.',
]);
// Restrained circumferential brass modulation on 6x4 rim flank, clean continuous brass without dark stripe.
paint(rotor, 'rim_outer', 0, 8, [
  'fgffgf',
  'efeeed',
  'dedddc',
  'cdcccb',
]);
paint(rotor, 'rim_inner', 6, 8, [
  'dddddd',
  'cccccc',
  'cccccc',
  'bbbbbb',
]);
paint(rotor, 'rim_chamfer', 12, 8, ['f', 'e', 'd', 'b']);
// 2 px tall spokes: x-spokes (1x2 top/bot, 1x2 side), z-spokes (2x1 top/bot, 1x2 side).
paint(rotor, 'spoke_top_x', 16, 0, ['f', 'd']);
paint(rotor, 'spoke_bot_x', 17, 0, ['c', 'b']);
paint(rotor, 'spoke_top_z', 18, 0, ['fe']);
paint(rotor, 'spoke_bot_z', 18, 1, ['cb']);
paint(rotor, 'spoke_side', 16, 2, ['d', 'b']);
// Hub: iron core with brass bushing caps on top/bottom and brass collar bands on sides.
paint(rotor, 'hub_top', 20, 0, [
  'hggf',
  'g87d',
  'g76c',
  'fdcb',
]);
paint(rotor, 'hub_bottom', 24, 0, [
  'dccb',
  'c34b',
  'c45b',
  'bbbb',
]);
paint(rotor, 'hub_side', 20, 4, [
  'gffe',
  '7886',
  '5664',
  'dccb',
]);

const textures = [
  texture('gyroscope_caps', 32, { source: caps, particle: true }),
  texture('gyroscope_sides', 32, { source: sides }),
  texture('gyroscope_rotor', 32, { source: rotor }),
];

// --- UV helpers ------------------------------------------------------------------------------
const side = (comp, s, from, to) => {
  const [h0, h1] = comp.h;
  const [a, b] = {
    north: [h1 - to[0], h1 - from[0]],
    south: [from[0] - h0, to[0] - h0],
    west: [from[2] - h0, to[2] - h0],
    east: [h1 - to[2], h1 - from[2]],
  }[s];
  return face([comp.u + a, comp.v + comp.top - to[1], comp.u + b, comp.v + comp.top - from[1]], comp.tex);
};
const up = (comp, from, to) => face([
  comp.u + from[0] - comp.x0, comp.v + from[2] - comp.z0,
  comp.u + to[0] - comp.x0, comp.v + to[2] - comp.z0,
], comp.tex);
const down = (comp, from, to) => face([
  comp.u + from[0] - comp.x0, comp.v + comp.z1 - to[2],
  comp.u + to[0] - comp.x0, comp.v + comp.z1 - from[2],
], comp.tex);
const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);

const C = {
  baseTop: { tex: CAPS, u: 0, v: 0, x0: 0, z0: 0 },
  bottom: { tex: CAPS, u: 16, v: 0, x0: 0, z1: 16 },
  roof: { tex: CAPS, u: 0, v: 16, x0: 0, z0: 0 },
  roofUnder: { tex: CAPS, u: 16, v: 16, x0: 0, z1: 16 },
  baseOuter: { tex: SIDES, u: 0, v: 0, h: [0, 16], top: 3 },
  baseInner: { tex: SIDES, u: 16, v: 0, h: [0, 16], top: 3 },
  topOuter: { tex: SIDES, u: 0, v: 3, h: [0, 16], top: 16 },
  topInner: { tex: SIDES, u: 16, v: 3, h: [0, 16], top: 16 },
  collarOuter: { tex: SIDES, u: 8, v: 5, h: [4, 12], top: 4 },
  collarInner: { tex: SIDES, u: 16, v: 5, h: [4, 12], top: 4 },
  rimTop: { tex: ROTOR, u: 0, v: 0, x0: 4, z0: 4 },
  rimBottom: { tex: ROTOR, u: 8, v: 0, x0: 4, z1: 12 },
  rimOuter: { tex: ROTOR, u: 0, v: 8, h: [5, 11], top: 12 },
  rimInner: { tex: ROTOR, u: 6, v: 8, h: [5, 11], top: 12 },
};

const colOuterLFace = fixed(SIDES, 0, 5, 2, 11);
const colOuterRFace = fixed(SIDES, 2, 5, 2, 11);
const colInnerLFace = fixed(SIDES, 4, 5, 2, 11);
const colInnerRFace = fixed(SIDES, 6, 5, 2, 11);
const stubSide = fixed(SIDES, 24, 5, 2, 2);

const part = (name, from, to, { faces = {}, top = null, bottom = null } = {}, color = 0) => {
  const out = {};
  for (const [s, comp] of Object.entries(faces)) out[s] = comp.tex === undefined ? comp : side(comp, s, from, to);
  if (top) out.up = up(top, from, to);
  if (bottom) out.down = down(bottom, from, to);
  return cube(name, from, to, out, color);
};

// --- Frame (20 cubes, models/block/gyroscope/base.json) --------------------------------------
const B = C.baseOuter, Bi = C.baseInner, T = C.topOuter, Ti = C.topInner;
const frame = [
  part('base_north', [0, 0, 0], [16, 3, 2], { faces: { north: B, south: Bi, west: B, east: B }, top: C.baseTop, bottom: C.bottom }, 1),
  part('base_south', [0, 0, 14], [16, 3, 16], { faces: { south: B, north: Bi, west: B, east: B }, top: C.baseTop, bottom: C.bottom }, 1),
  part('base_west', [0, 0, 2], [2, 3, 14], { faces: { west: B, east: Bi }, top: C.baseTop, bottom: C.bottom }, 1),
  part('base_east', [14, 0, 2], [16, 3, 14], { faces: { east: B, west: Bi }, top: C.baseTop, bottom: C.bottom }, 1),
  part('stub_west', [2, 0, 7], [4, 2, 9], { faces: { north: stubSide, south: stubSide }, top: C.baseTop, bottom: C.bottom }, 1),
  part('stub_east', [12, 0, 7], [14, 2, 9], { faces: { north: stubSide, south: stubSide }, top: C.baseTop, bottom: C.bottom }, 1),
  part('stub_north', [7, 0, 2], [9, 2, 4], { faces: { west: stubSide, east: stubSide }, top: C.baseTop, bottom: C.bottom }, 1),
  part('stub_south', [7, 0, 12], [9, 2, 14], { faces: { west: stubSide, east: stubSide }, top: C.baseTop, bottom: C.bottom }, 1),
  part('collar_north', [4, 0, 4], [12, 4, 5], { faces: { north: C.collarOuter, south: C.collarInner, west: C.collarOuter, east: C.collarOuter }, top: C.baseTop, bottom: C.bottom }, 2),
  part('collar_south', [4, 0, 11], [12, 4, 12], { faces: { south: C.collarOuter, north: C.collarInner, west: C.collarOuter, east: C.collarOuter }, top: C.baseTop, bottom: C.bottom }, 2),
  part('collar_west', [4, 0, 5], [5, 4, 11], { faces: { west: C.collarOuter, east: C.collarInner }, top: C.baseTop, bottom: C.bottom }, 2),
  part('collar_east', [11, 0, 5], [12, 4, 11], { faces: { east: C.collarOuter, west: C.collarInner }, top: C.baseTop, bottom: C.bottom }, 2),
  part('column_nw', [0, 3, 0], [2, 14, 2], { faces: { west: colOuterLFace, north: colOuterRFace, south: colInnerLFace, east: colInnerRFace } }, 3),
  part('column_ne', [14, 3, 0], [16, 14, 2], { faces: { north: colOuterLFace, east: colOuterRFace, west: colInnerLFace, south: colInnerRFace } }, 3),
  part('column_sw', [0, 3, 14], [2, 14, 16], { faces: { south: colOuterLFace, west: colOuterRFace, east: colInnerLFace, north: colInnerRFace } }, 3),
  part('column_se', [14, 3, 14], [16, 14, 16], { faces: { east: colOuterLFace, south: colOuterRFace, north: colInnerLFace, west: colInnerRFace } }, 3),
  part('top_north', [0, 14, 0], [16, 16, 2], { faces: { north: T, south: Ti, west: T, east: T }, top: C.roof, bottom: C.roofUnder }, 1),
  part('top_south', [0, 14, 14], [16, 16, 16], { faces: { south: T, north: Ti, west: T, east: T }, top: C.roof, bottom: C.roofUnder }, 1),
  part('top_west', [0, 14, 2], [2, 16, 14], { faces: { west: T, east: Ti }, top: C.roof, bottom: C.roofUnder }, 1),
  part('top_east', [14, 14, 2], [16, 16, 14], { faces: { east: T, west: Ti }, top: C.roof, bottom: C.roofUnder }, 1),
];

// --- Rotor (13 cubes, world centre (8,10,8); exporter drops by ROTOR_DROP = 2) -----------------
const rimChamfer = fixed(ROTOR, 12, 8, 1, 4);
const rim = (name, from, to, outerSide, innerSide, chamferSides) => part(name, from, to, {
  faces: {
    [outerSide]: C.rimOuter,
    [innerSide]: C.rimInner,
    ...Object.fromEntries(chamferSides.map(s => [s, rimChamfer])),
  },
  top: C.rimTop,
  bottom: C.rimBottom,
}, 4);

const weight = (name, from, to, visibleSides) => part(name, from, to, {
  faces: Object.fromEntries(visibleSides.map(s => [s, rimChamfer])),
  top: C.rimTop,
  bottom: C.rimBottom,
}, 4);

const spokeSide = fixed(ROTOR, 16, 2, 1, 2);
const spoke = (name, from, to, along) => cube(name, from, to, {
  up: along === 'x' ? fixed(ROTOR, 16, 0, 1, 2) : fixed(ROTOR, 18, 0, 2, 1),
  down: along === 'x' ? fixed(ROTOR, 17, 0, 1, 2) : fixed(ROTOR, 18, 1, 2, 1),
  ...(along === 'x' ? { north: spokeSide, south: spokeSide } : { west: spokeSide, east: spokeSide }),
}, 4);

const rotorParts = [
  rim('rotor_rim_north', [5, 8, 4], [11, 12, 5], 'north', 'south', ['west', 'east']),
  rim('rotor_rim_south', [5, 8, 11], [11, 12, 12], 'south', 'north', ['west', 'east']),
  rim('rotor_rim_west', [4, 8, 5], [5, 12, 11], 'west', 'east', ['north', 'south']),
  rim('rotor_rim_east', [11, 8, 5], [12, 12, 11], 'east', 'west', ['north', 'south']),
  weight('rotor_weight_nw', [5, 8, 5], [6, 12, 6], ['south', 'east']),
  weight('rotor_weight_ne', [10, 8, 5], [11, 12, 6], ['south', 'west']),
  weight('rotor_weight_sw', [5, 8, 10], [6, 12, 11], ['north', 'east']),
  weight('rotor_weight_se', [10, 8, 10], [11, 12, 11], ['north', 'west']),
  spoke('rotor_spoke_west', [5, 9, 7], [6, 11, 9], 'x'),
  spoke('rotor_spoke_east', [10, 9, 7], [11, 11, 9], 'x'),
  spoke('rotor_spoke_north', [7, 9, 5], [9, 11, 6], 'z'),
  spoke('rotor_spoke_south', [7, 9, 10], [9, 11, 11], 'z'),
  cube('rotor_hub', [6, 8, 6], [10, 12, 10], {
    up: fixed(ROTOR, 20, 0, 4, 4),
    down: fixed(ROTOR, 24, 0, 4, 4),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(ROTOR, 20, 4, 4, 4)])),
  }, 5),
];

for (const c of rotorParts) c.origin = [8, 10, 8];

writeProject(target, {
  name: 'gyroscope',
  elements: [...frame, ...rotorParts],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 10, 8], rotorParts)],
});
console.log(`Wrote gyroscope.bbmodel: ${frame.length} frame cubes, ${rotorParts.length} rotor cubes.`);
