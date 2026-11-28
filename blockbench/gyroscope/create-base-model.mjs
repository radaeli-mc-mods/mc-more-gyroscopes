// Bootstrap of the standard Gyroscope, design line C ("open lattice"). Writes gyroscope.bbmodel.
// Industrial-iron girder cage (base frame, four columns, top frame) around a brass spoked rotor. Create's own
// half shaft (rendered by GyroscopeRenderer/GyroscopeVisual, y 0..8) is the exposed spindle: it rises through the
// brass-capped bearing collar to the rotor hub, so the shaft link reads with or without a shaft below.
// Modelled for mount DOWN (shaft face = y 0). The rotor is placed where it sits in the world (rim y 9..12);
// export-assets.mjs moves it down 2 px into flywheel.json, and GyroscopePose.rotorOffset adds those 2 px back.
// Integer coordinates, 1 texel per unit. Refine in Blockbench afterwards; do NOT rerun over a refined source.
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

// --- textures --------------------------------------------------------------------------------
// Composite maps: one map paints a whole face of the assembly, and each cube takes the part it covers, so
// frames, collar and rim read as continuous parts. '.' = no geometry there.
const CAPS = 0, SIDES = 1, ROTOR = 2;
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// Top of the base (beams y 3, stubs y 2, collar y 4) seen from above: u = x, v = z. Brass bushing on the collar.
paint(caps, 'base_top', 0, 0, [
  '9999999999999998',
  '9888888888888887',
  '98.....87.....87',
  '98.....76.....87',
  '98..edddddde..87',
  '98..d......c..87',
  '98..d......c..87',
  '9887d......c8787',
  '9876d......c7687',
  '98..d......c..87',
  '98..d......c..87',
  '98..dccccccb..87',
  '98.....87.....87',
  '98.....76.....87',
  '9888888888888877',
  '8777777777777776',
]);
// Shaft face (y 0) seen from below: u = x, v = 16 - z. The brass ring frames the socket the shaft enters.
paint(caps, 'bottom', 16, 0, [
  '2222222222222222',
  '2333333333333332',
  '23............32',
  '23............32',
  '23..cccccccc..32',
  '23..c......c..32',
  '23..c......c..32',
  '2333c......c3332',
  '2333c......c3332',
  '23..c......c..32',
  '23..c......c..32',
  '23..cccccccc..32',
  '23............32',
  '23............32',
  '2333333333333332',
  '2222222222222222',
]);
// Roof (top frame, y 16) with rivets over the columns.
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

// Side faces. Outer base: rivets under the columns and the dark slot behind the redstone strip (x 5..11, y 1..2).
paint(sides, 'base_outer', 0, 0, ['3999999999999993', '3R766111111667R3', '2333333333333332']);
paint(sides, 'base_inner', 16, 0, ['3777777777777773', '3666666666666663', '2444444444444442']);
paint(sides, 'top_outer', 0, 3, ['3999999999999993', '2R555555555555R2']);
paint(sides, 'top_inner', 16, 3, ['3666666666666663', '2444444444444442']);
// Girder columns: lit left edge and a rivet row, like Create's girder pole.
paint(sides, 'column_outer', 0, 5, ['97', 'R6', '76', '75', 'R6', '76', '75', 'R6', '76', '75', '43']);
paint(sides, 'column_inner', 2, 5, ['76', 'r5', '65', '64', 'r5', '65', '64', 'r5', '65', '64', '32']);
// Bearing collar: iron housing (only its top face is the brass bushing, so it does not compete with the rotor);
// the bore is dark.
paint(sides, 'collar_outer', 4, 5, ['99999998', '87777776', '7R6666r5', '45555554']);
paint(sides, 'collar_inner', 12, 5, ['cccccccc', '11111111', '00000000', '00000000']);
paint(sides, 'stub_side', 20, 5, ['86', '54']);

// Rotor (brass). Rim top seen from above, u = x - 2, v = z - 2; the dark balance mark makes the spin readable.
paint(rotor, 'rim_top', 0, 0, [
  '..hggggggf..',
  '..feebbeed..',
  'hf........ed',
  'gf........dc',
  'gf........dc',
  'gf........dc',
  'gf........dc',
  'gf........dc',
  'gf........dc',
  'fe........dc',
  '..eddddddc..',
  '..dcccccbb..',
]);
paint(rotor, 'rim_bottom', 12, 0, [
  '..bbbbbbbb..',
  '..cccccccc..',
  ...Array(8).fill('bc........cb'),
  '..cccccccc..',
  '..bbbbbbbb..',
]);
paint(rotor, 'rim_side', 0, 12, ['effffffffffe', 'deeeeeeeeeed', 'bccccccccccb']);
paint(rotor, 'rim_side_mark', 0, 15, ['effffffffffe', 'deeeebbeeeed', 'bccccccccccb']);
paint(rotor, 'rim_inner', 12, 12, ['dddddddd', 'cccccccc', 'bbbbbbbb']);
paint(rotor, 'spoke_top', 20, 12, ['ee', 'dd']);
paint(rotor, 'spoke_bottom', 22, 12, ['cc', 'bb']);
paint(rotor, 'spoke_side', 24, 12, ['dc']);
paint(rotor, 'hub_top', 24, 0, ['8998', '9R98', '9987', '8776']);
paint(rotor, 'hub_bottom', 28, 0, ['3443', '4554', '4554', '3443']);
paint(rotor, 'hub_side', 24, 4, ['8997', '7886', 'eddc', '7665', '5554']);

const textures = [
  texture('gyroscope_caps', 32, { source: caps, particle: true }),
  texture('gyroscope_sides', 32, { source: sides }),
  texture('gyroscope_rotor', 32, { source: rotor }),
];

// --- UV helpers ------------------------------------------------------------------------------
// A side composite covers world span h0..h1 (x for north/south, z for east/west) and world y down from `top`.
// Each face is seen from outside its cube, so north and east run backwards (as Minecraft maps them).
const side = (comp, s, from, to) => {
  const [h0, h1] = comp.h;
  const [a, b] = { north: [h1 - to[0], h1 - from[0]], south: [from[0] - h0, to[0] - h0],
    west: [from[2] - h0, to[2] - h0], east: [h1 - to[2], h1 - from[2]] }[s];
  return face([comp.u + a, comp.v + comp.top - to[1], comp.u + b, comp.v + comp.top - from[1]], comp.tex);
};
const up = (comp, from, to) => face([comp.u + from[0] - comp.x0, comp.v + from[2] - comp.z0,
  comp.u + to[0] - comp.x0, comp.v + to[2] - comp.z0], comp.tex);
const down = (comp, from, to) => face([comp.u + from[0] - comp.x0, comp.v + comp.z1 - to[2],
  comp.u + to[0] - comp.x0, comp.v + comp.z1 - from[2]], comp.tex);
const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);

const C = {
  baseTop: { tex: CAPS, u: 0, v: 0, x0: 0, z0: 0 }, bottom: { tex: CAPS, u: 16, v: 0, x0: 0, z1: 16 },
  roof: { tex: CAPS, u: 0, v: 16, x0: 0, z0: 0 }, roofUnder: { tex: CAPS, u: 16, v: 16, x0: 0, z1: 16 },
  baseOuter: { tex: SIDES, u: 0, v: 0, h: [0, 16], top: 3 }, baseInner: { tex: SIDES, u: 16, v: 0, h: [0, 16], top: 3 },
  topOuter: { tex: SIDES, u: 0, v: 3, h: [0, 16], top: 16 }, topInner: { tex: SIDES, u: 16, v: 3, h: [0, 16], top: 16 },
  collarOuter: { tex: SIDES, u: 4, v: 5, h: [4, 12], top: 4 }, collarInner: { tex: SIDES, u: 12, v: 5, h: [4, 12], top: 4 },
  rimTop: { tex: ROTOR, u: 0, v: 0, x0: 2, z0: 2 }, rimBottom: { tex: ROTOR, u: 12, v: 0, x0: 2, z1: 14 },
  rimSide: { tex: ROTOR, u: 0, v: 12, h: [2, 14], top: 12 }, rimMark: { tex: ROTOR, u: 0, v: 15, h: [2, 14], top: 12 },
  rimInner: { tex: ROTOR, u: 12, v: 12, h: [4, 12], top: 12 },
};
const columnOuter = fixed(SIDES, 0, 5, 2, 11), columnInner = fixed(SIDES, 2, 5, 2, 11);
const stubSide = fixed(SIDES, 20, 5, 2, 2);

// A cube whose sides come from composites: outer/inner = { side: composite }, plus optional up/down composites.
const part = (name, from, to, { faces = {}, top = null, bottom = null } = {}, color = 0) => {
  const out = {};
  for (const [s, comp] of Object.entries(faces)) out[s] = comp.tex === undefined ? comp : side(comp, s, from, to);
  if (top) out.up = up(top, from, to);
  if (bottom) out.down = down(bottom, from, to);
  return cube(name, from, to, out, color);
};

// --- frame (static, models/block/gyroscope/base.json) -----------------------------------------------
// Faces that touch another cube are left out (no coplanar pairs, no hidden quads).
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
  part('column_nw', [0, 3, 0], [2, 14, 2], { faces: { north: columnOuter, west: columnOuter, south: columnInner, east: columnInner } }, 3),
  part('column_ne', [14, 3, 0], [16, 14, 2], { faces: { north: columnOuter, east: columnOuter, south: columnInner, west: columnInner } }, 3),
  part('column_sw', [0, 3, 14], [2, 14, 16], { faces: { south: columnOuter, west: columnOuter, north: columnInner, east: columnInner } }, 3),
  part('column_se', [14, 3, 14], [16, 14, 16], { faces: { south: columnOuter, east: columnOuter, north: columnInner, west: columnInner } }, 3),
  part('top_north', [0, 14, 0], [16, 16, 2], { faces: { north: T, south: Ti, west: T, east: T }, top: C.roof, bottom: C.roofUnder }, 1),
  part('top_south', [0, 14, 14], [16, 16, 16], { faces: { south: T, north: Ti, west: T, east: T }, top: C.roof, bottom: C.roofUnder }, 1),
  part('top_west', [0, 14, 2], [2, 16, 14], { faces: { west: T, east: Ti }, top: C.roof, bottom: C.roofUnder }, 1),
  part('top_east', [14, 14, 2], [16, 16, 14], { faces: { east: T, west: Ti }, top: C.roof, bottom: C.roofUnder }, 1),
];

// --- rotor (gimballed, models/block/gyroscope/flywheel.json; names start with rotor_) ---------------------
const R = C.rimSide, Ri = C.rimInner;
const spokeTop = fixed(ROTOR, 20, 12, 2, 2), spokeBottom = fixed(ROTOR, 22, 12, 2, 2), spokeSide = fixed(ROTOR, 24, 12, 2, 1);
const rim = { top: C.rimTop, bottom: C.rimBottom };
const spoke = (name, from, to, along) => cube(name, from, to, {
  up: spokeTop, down: spokeBottom,
  ...(along === 'x' ? { north: spokeSide, south: spokeSide } : { west: spokeSide, east: spokeSide }),
}, 4);
const rotorParts = [
  part('rotor_rim_north', [4, 9, 2], [12, 12, 4], { faces: { north: C.rimMark, south: Ri, west: R, east: R }, ...rim }, 4),
  part('rotor_rim_south', [4, 9, 12], [12, 12, 14], { faces: { south: R, north: Ri, west: R, east: R }, ...rim }, 4),
  part('rotor_rim_west', [2, 9, 4], [4, 12, 12], { faces: { west: R, east: Ri, north: R, south: R }, ...rim }, 4),
  part('rotor_rim_east', [12, 9, 4], [14, 12, 12], { faces: { east: R, west: Ri, north: R, south: R }, ...rim }, 4),
  spoke('rotor_spoke_west', [4, 10, 7], [6, 11, 9], 'x'),
  spoke('rotor_spoke_east', [10, 10, 7], [12, 11, 9], 'x'),
  spoke('rotor_spoke_north', [7, 10, 4], [9, 11, 6], 'z'),
  spoke('rotor_spoke_south', [7, 10, 10], [9, 11, 12], 'z'),
  cube('rotor_hub', [6, 8, 6], [10, 13, 10], {
    up: fixed(ROTOR, 24, 0, 4, 4), down: fixed(ROTOR, 28, 0, 4, 4),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(ROTOR, 24, 4, 4, 5)])),
  }, 5),
];
// Rotor cubes spin about the block's vertical axis: their origin is the rotor centre.
for (const c of rotorParts) c.origin = [8, 10.5, 8];

const elements = [...frame, ...rotorParts];
writeProject(new URL('gyroscope.bbmodel', import.meta.url), {
  name: 'gyroscope', elements, textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 10.5, 8], rotorParts)],
});
console.log(`Wrote gyroscope.bbmodel: ${frame.length} frame cubes, ${rotorParts.length} rotor cubes.`);
