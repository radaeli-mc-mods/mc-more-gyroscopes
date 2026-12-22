// Bootstrap of the polished Inline Gyroscope (`inline_gyroscope`), design line A ("open spool").
// Applies the unified 2-px industrial iron standard (1-px dark-mid outer perimeter + 1-px bright modulated
// inner bevel, corner rivets only, mirrored smooth 2-px side rails with zero alternating rivet ladders),
// clean continuous machined brass 13-cube flywheel (no dark stripe), and outward-only beveled redstone indicators.
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap, mirror } from '../_tools/bbtools.mjs';

const target = new URL('inline_gyroscope.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Source already exists; refine the .bbmodel instead of bootstrapping again.');

const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (image, name, x, y, map) => blit(image, checkMap(name, map, map[0].length, map.length), x, y);

// --- CAPS (32x32) ----------------------------------------------------------------------------
paint(caps, 'outer_flange', 0, 0, [
  '34454544545443',
  '4R8878878878R4',
  '48565565565584',
  '575gffeeeed575',
  '486f......d684',
  '575e......c575',
  '485e......c584',
  '586d......c685',
  '475d......b574',
  '585c......b585',
  '486dcccccbb684',
  '47556556556574',
  '4R8878878878r4',
  '34454544545443',
]);
paint(caps, 'inner_flange', 16, 0, [
  '23343433434332',
  '36656655665663',
  '35454454454453',
  '45487777776454',
  '3557......5553',
  '4547......5454',
  '3547......5453',
  '4556......5554',
  '3546......4453',
  '4546......4454',
  '35565555554553',
  '35445445445453',
  '36556556556553',
  '23343433434332',
]);

// --- SIDES (32x32) ---------------------------------------------------------------------------
paint(sides, 'lower_flange_edge', 0, 0, [
  '3R8988988988R3',
  '23540000004532',
]);
paint(sides, 'upper_flange_edge', 0, 2, [
  '34540000004543',
  '3R8988988988R3',
]);
paint(sides, 'bore', 16, 0, [
  'cccccc',
  '000000',
]);

const railOuterL = ['38', '48', '48', '37', '48', '47', '37', '47', '37', '46', '37', '36'];
const railInnerL = ['36', '46', '35', '35', '45', '35', '35', '34', '34', '34', '34', '24'];
paint(sides, 'rail_outer_L', 0, 5, railOuterL);
paint(sides, 'rail_outer_R', 2, 5, mirror(railOuterL));
paint(sides, 'rail_inner_L', 4, 5, railInnerL);
paint(sides, 'rail_inner_R', 6, 5, mirror(railInnerL));

// --- ROTOR (32x32) ---------------------------------------------------------------------------
paint(rotor, 'rim_top', 0, 0, [
  '..hhggff..',
  '.ge....ed.',
  'he......dc',
  'g........c',
  'g........c',
  'f........c',
  'f........c',
  'ed......cb',
  '.dc....cb.',
  '..dccbbb..',
]);
paint(rotor, 'rim_bottom', 10, 0, [
  '..bbbbbb..',
  '.bc....cb.',
  'bc......cb',
  'b........b',
  'b........b',
  'b........b',
  'b........b',
  'bc......cb',
  '.bc....cb.',
  '..bbbbbb..',
]);
paint(rotor, 'rim_outer', 0, 10, [
  'fgffgfgfgf',
  'efeeedefed',
  'dedddcdedc',
  'cdcccbcdcb',
]);
paint(rotor, 'rim_inner', 10, 10, [
  'dddddddd',
  'cccccccc',
  'cccccccc',
  'bbbbbbbb',
]);
paint(rotor, 'weight_side', 18, 10, ['f', 'e', 'd', 'b']);
paint(rotor, 'spoke_top', 20, 0, ['fe', 'ed']);
paint(rotor, 'spoke_bottom', 22, 0, ['cb', 'cb']);
paint(rotor, 'spoke_edge', 20, 2, ['d', 'b']);
paint(rotor, 'hub_top', 24, 0, [
  'hggggf',
  'g8987d',
  'g9876d',
  'g8776c',
  'g7665c',
  'fdddcb',
]);
paint(rotor, 'hub_bottom', 24, 6, [
  'dccccb',
  'c3443b',
  'c4554b',
  'c4554b',
  'c3443b',
  'bbbbbb',
]);
paint(rotor, 'hub_edge', 20, 12, [
  'gffffe',
  '788876',
  '566654',
  'dccccb',
]);

const textures = [
  texture('inline_gyroscope_caps', 32, { source: caps, particle: true }),
  texture('inline_gyroscope_sides', 32, { source: sides }),
  texture('inline_gyroscope_rotor', 32, { source: rotor }),
];
const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, x, z, a, b) => face([u + a[0] - x, v + a[2] - z, u + b[0] - x, v + b[2] - z], tex);
const bottom = (tex, u, v, x, z, a, b) => face([u + a[0] - x, v + z - b[2], u + b[0] - x, v + z - a[2]], tex);
const side = (tex, u, v, lo, hi, y, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo], east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + y - b[1], u + r, v + y - a[1]], tex);
};

// --- Frame (18 cubes, models/block/inline_gyroscope/base.json) -------------------------------
const frame = [];
const tiles = [
  ['nw', [1, 1], [5, 5], ['north', 'west']], ['n', [5, 1], [11, 5], ['north', 'south']],
  ['ne', [11, 1], [15, 5], ['north', 'east']], ['w', [1, 5], [5, 11], ['west', 'east']],
  ['e', [11, 5], [15, 11], ['east', 'west']], ['sw', [1, 11], [5, 15], ['south', 'west']],
  ['s', [5, 11], [11, 15], ['south', 'north']], ['se', [11, 11], [15, 15], ['south', 'east']],
];
for (const y of [0, 14]) for (const [name, lo, hi, visible] of tiles) {
  const a = [lo[0], y, lo[1]], b = [hi[0], y + 2, hi[1]], lower = y === 0;
  const faces = { up: top(0, lower ? 16 : 0, 0, 1, 1, a, b), down: bottom(0, lower ? 0 : 16, 0, 1, 15, a, b) };
  for (const s of visible) {
    const bore = (name === 'n' && s === 'south') || (name === 's' && s === 'north') || (name === 'w' && s === 'east') || (name === 'e' && s === 'west');
    faces[s] = bore ? side(1, 16, 0, 5, 11, y + 2, s, a, b) : side(1, 0, lower ? 0 : 2, 1, 15, y + 2, s, a, b);
  }
  frame.push(cube(`flange_${lower ? 'lower' : 'upper'}_${name}`, a, b, faces, 1));
}
const railOuterLFace = fixed(1, 0, 5, 2, 12);
const railOuterRFace = fixed(1, 2, 5, 2, 12);
const railInnerLFace = fixed(1, 4, 5, 2, 12);
const railInnerRFace = fixed(1, 6, 5, 2, 12);
frame.push(cube('rail_west', [1, 2, 1], [3, 14, 3], {
  west: railOuterLFace, north: railOuterRFace, south: railInnerLFace, east: railInnerRFace,
}, 3));
frame.push(cube('rail_east', [13, 2, 1], [15, 14, 3], {
  north: railOuterLFace, east: railOuterRFace, west: railInnerLFace, south: railInnerRFace,
}, 3));

// --- Rotor (13 cubes, centred at (8,8,8), ROTOR_DROP = 0) ------------------------------------
const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(2, 0, 0, 3, 3, a, b), down: bottom(2, 10, 0, 3, 13, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(2, 0, 10, 3, 13, 10, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(2, 10, 10, 4, 12, 10, s, a, b)])),
}, 4);
const weight = (name, a, b) => cube(name, a, b, {
  up: top(2, 0, 0, 3, 3, a, b), down: bottom(2, 10, 0, 3, 13, a, b),
  ...Object.fromEntries(['north', 'south', 'east', 'west'].map(s => [s, fixed(2, 18, 10, 1, 4)])),
}, 4);
const spoke = (name, a, b, along) => cube(name, a, b, {
  up: fixed(2, 20, 0, ...(along === 'x' ? [1, 2] : [2, 1])), down: fixed(2, 22, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  ...Object.fromEntries((along === 'x' ? ['north', 'south'] : ['west', 'east']).map(s => [s, fixed(2, 20, 2, 1, 2)])),
}, 4);
const rotors = [
  rim('rotor_rim_north', [5, 6, 3], [11, 10, 4], ['north', 'west', 'east'], ['south']),
  rim('rotor_rim_south', [5, 6, 12], [11, 10, 13], ['south', 'west', 'east'], ['north']),
  rim('rotor_rim_west', [3, 6, 5], [4, 10, 11], ['west', 'north', 'south'], ['east']),
  rim('rotor_rim_east', [12, 6, 5], [13, 10, 11], ['east', 'north', 'south'], ['west']),
  weight('rotor_weight_nw', [4, 6, 4], [5, 10, 5]),
  weight('rotor_weight_ne', [11, 6, 4], [12, 10, 5]),
  weight('rotor_weight_sw', [4, 6, 11], [5, 10, 12]),
  weight('rotor_weight_se', [11, 6, 11], [12, 10, 12]),
  spoke('rotor_spoke_west', [4, 7, 7], [5, 9, 9], 'x'),
  spoke('rotor_spoke_east', [11, 7, 7], [12, 9, 9], 'x'),
  spoke('rotor_spoke_north', [7, 7, 4], [9, 9, 5], 'z'),
  spoke('rotor_spoke_south', [7, 7, 11], [9, 9, 12], 'z'),
  cube('rotor_hub', [5, 6, 5], [11, 10, 11], {
    up: fixed(2, 24, 0, 6, 6), down: fixed(2, 24, 6, 6, 6),
    ...Object.fromEntries(['north', 'east', 'south', 'west'].map(s => [s, fixed(2, 20, 12, 6, 4)])),
  }, 5),
];
for (const c of rotors) c.origin = [8, 8, 8];

writeProject(target, {
  name: 'inline_gyroscope',
  elements: [...frame, ...rotors],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 8, 8], rotors)],
});
console.log(`Wrote inline_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes.`);
