// Bootstrap of the polished Slab Gyroscope (`gyroscope_slab`), design line B ("armoured housing").
// Applies the unified 2-px industrial iron frame standard (1-px dark-mid outer perimeter + 1-px bright modulated
// inner window bevel, corner rivets only), clean continuous machined brass 13-cube octagonal rotor (no dark stripe),
// beveled underside brass socket ring, and outward-only beveled redstone indicator.
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import { blit, canvas, checkMap, cube, face, group, texture, writeProject } from '../_tools/bbtools.mjs';

const target = new URL('gyroscope_slab.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Edit gyroscope_slab.bbmodel in Blockbench. The bootstrap cannot overwrite it.');

const caps = canvas(32, 32, '3');
const sides = canvas(32, 32, '3');
const rotor = canvas(32, 32, 'c');
const paint = (atlas, x, y, width, height, name, map) => blit(atlas, checkMap(name, map, width, height), x, y);

// --- CAPS (32x32) ----------------------------------------------------------------------------
paint(caps, 0, 0, 16, 16, 'well rim', [
  '3445454454545443',
  '4R887887887887R4',
  '4867........7684',
  '5778........8775',
  '48............84',
  '57............75',
  '48............84',
  '58............85',
  '47............74',
  '58............85',
  '48............74',
  '57............85',
  '4778........8774',
  '5867........7685',
  '4R887887887887r4',
  '3445454454545443',
]);
paint(caps, 16, 0, 16, 16, 'mounting plate and brass socket', [
  '2222322222232222',
  '23r3433433433r32',
  '2344343343443332',
  '3343334334334332',
  '2334eeddddcc3432',
  '2433d......c4342',
  '2343d......b3432',
  '2334c......b4332',
  '2343c......b3432',
  '2334c......b3332',
  '3433b......b4332',
  '2343ccbbbbbb3432',
  '2334334334334332',
  '2343433433433432',
  '23r3343334334r32',
  '2222232222232222',
]);
paint(caps, 0, 16, 16, 16, 'window sills and well floor', [
  '3445454454545443',
  '4787887887887874',
  '4844343343443484',
  '5743333223333475',
  '4833222222223384',
  '57322......22375',
  '48322......22384',
  '58322......22385',
  '47322......22374',
  '58322......22385',
  '48322......22384',
  '5733222222223375',
  '4743333223333474',
  '5844343343443485',
  '4787887887887874',
  '3445454454545443',
]);

// --- SIDES (32x32) ---------------------------------------------------------------------------
paint(sides, 0, 0, 16, 8, 'armour face with inspection window', [
  '3445454454544443',
  '3R898898898898R3',
  '4658........8564',
  '3567........7653',
  '4657........7564',
  '3546........6453',
  '3R765000000567R3',
  '2334333433343332',
]);
paint(sides, 16, 0, 16, 8, 'inside walls and window jambs', [
  '3665665566566663',
  '3554554455455553',
  '3544343343443453',
  '3443333223333443',
  '3443322222233443',
  '2433222222223342',
  '2332221111222332',
  '2222100000012222',
]);

// --- ROTOR (32x32) ---------------------------------------------------------------------------
paint(rotor, 0, 0, 8, 8, 'rim_top', [
  '..hggf..',
  '.g....d.',
  'g......c',
  'g......c',
  'f......c',
  'f......c',
  '.e....b.',
  '..dccb..',
]);
paint(rotor, 8, 0, 8, 8, 'rim_bottom', [
  '..bbbb..',
  '.b....b.',
  'b......b',
  'b......b',
  'b......b',
  'b......b',
  '.b....b.',
  '..bbbb..',
]);
paint(rotor, 0, 8, 8, 2, 'rim_outer', [
  'fgffgfgf',
  'edcdedcb',
]);
paint(rotor, 8, 8, 6, 2, 'rim_inner', [
  'dddddd',
  'bbbbbb',
]);
paint(rotor, 14, 8, 1, 2, 'weight_side', ['f', 'c']);
paint(rotor, 16, 0, 2, 2, 'spoke_top', ['fe', 'ed']);
paint(rotor, 18, 0, 2, 2, 'spoke_bottom', ['cb', 'cb']);
paint(rotor, 16, 2, 1, 2, 'spoke_edge', ['d', 'b']);
paint(rotor, 20, 0, 4, 4, 'hub_top', [
  'hggf',
  'g87d',
  'g76c',
  'fdcb',
]);
paint(rotor, 20, 4, 4, 4, 'hub_bottom', [
  'dccb',
  'c34b',
  'c45b',
  'bbbb',
]);
paint(rotor, 24, 0, 4, 4, 'hub_edge', [
  'gffe',
  '7886',
  '5664',
  'dccb',
]);

const textures = [
  texture('gyroscope_slab_caps', 32, { source: caps }),
  texture('gyroscope_slab_sides', 32, { source: sides, particle: true }),
  texture('gyroscope_slab_rotor', 32, { source: rotor }),
];
const horizontal = ['north', 'east', 'south', 'west'];
const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, origin, a, b) =>
  face([u + a[0] - origin, v + a[2] - origin, u + b[0] - origin, v + b[2] - origin], tex);
const bottom = (tex, u, v, lo, hi, a, b) =>
  face([u + a[0] - lo, v + hi - b[2], u + b[0] - lo, v + hi - a[2]], tex);
const side = (tex, u, v, lo, hi, y, direction, a, b) => {
  const [left, right] = {
    north: [hi - b[0], hi - a[0]], east: [hi - b[2], hi - a[2]],
    south: [a[0] - lo, b[0] - lo], west: [a[2] - lo, b[2] - lo],
  }[direction];
  return face([u + left, v + y - b[1], u + right, v + y - a[1]], tex);
};

// --- Frame (18 cubes, models/block/gyroscope_slab/base.json) ---------------------------------
const shell = (name, a, b, outside, inside) => cube(name, a, b, {
  up: top(0, 0, b[1] === 8 ? 0 : 16, 0, a, b),
  down: a[1] === 0 ? bottom(0, 16, 0, 0, 16, a, b) : bottom(0, 0, 16, 0, 16, a, b),
  ...Object.fromEntries(outside.map(s => [s, side(1, 0, 0, 0, 16, 8, s, a, b)])),
  ...Object.fromEntries(inside.map(s => [s, side(1, 16, 0, 0, 16, 8, s, a, b)])),
}, 1);
const frame = [
  shell('corner_nw', [0, 0, 0], [4, 8, 4], ['north', 'west'], ['east', 'south']),
  shell('corner_ne', [12, 0, 0], [16, 8, 4], ['north', 'east'], ['west', 'south']),
  shell('corner_sw', [0, 0, 12], [4, 8, 16], ['south', 'west'], ['east', 'north']),
  shell('corner_se', [12, 0, 12], [16, 8, 16], ['south', 'east'], ['west', 'north']),
  shell('floor_north', [4, 0, 2], [12, 1, 5], [], ['south']),
  shell('floor_south', [4, 0, 11], [12, 1, 14], [], ['north']),
  shell('floor_west', [2, 0, 4], [4, 1, 12], [], []),
  shell('floor_east', [12, 0, 4], [14, 1, 12], [], []),
  shell('socket_west', [4, 0, 5], [5, 1, 11], [], ['east']),
  shell('socket_east', [11, 0, 5], [12, 1, 11], [], ['west']),
];
for (const [edge, x0, z0, x1, z1, interior] of [
  ['north', 4, 0, 12, 2, 'south'], ['east', 14, 4, 16, 12, 'west'],
  ['south', 4, 14, 12, 16, 'north'], ['west', 0, 4, 2, 12, 'east'],
]) {
  frame.push(shell(`window_sill_${edge}`, [x0, 0, z0], [x1, 2, z1], [edge], [interior]));
  frame.push(shell(`well_lip_${edge}`, [x0, 6, z0], [x1, 8, z1], [edge], [interior]));
}

// --- Rotor (13 cubes, world centre (8,6,8); exporter lifts by ROTOR_DROP = -2) ---------------
const rim = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(2, 0, 0, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(2, 0, 8, 4, 12, 7, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(2, 8, 8, 5, 11, 7, s, a, b)])),
}, 4);
const weight = (name, a, b) => cube(name, a, b, {
  up: top(2, 0, 0, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(horizontal.map(s => [s, fixed(2, 14, 8, 1, 2)])),
}, 4);
const spoke = (name, a, b, along) => cube(name, a, b, {
  up: fixed(2, 16, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  down: fixed(2, 18, 0, ...(along === 'x' ? [1, 2] : [2, 1])),
  ...Object.fromEntries((along === 'x' ? ['north', 'south'] : ['west', 'east']).map(s => [s, fixed(2, 16, 2, 1, 2)])),
}, 4);
const rotorParts = [
  rim('rotor_rim_north', [6, 5, 4], [10, 7, 5], ['north', 'west', 'east'], ['south']),
  rim('rotor_rim_south', [6, 5, 11], [10, 7, 12], ['south', 'west', 'east'], ['north']),
  rim('rotor_rim_west', [4, 5, 6], [5, 7, 10], ['west', 'north', 'south'], ['east']),
  rim('rotor_rim_east', [11, 5, 6], [12, 7, 10], ['east', 'north', 'south'], ['west']),
  weight('rotor_weight_nw', [5, 5, 5], [6, 7, 6]),
  weight('rotor_weight_ne', [10, 5, 5], [11, 7, 6]),
  weight('rotor_weight_sw', [5, 5, 10], [6, 7, 11]),
  weight('rotor_weight_se', [10, 5, 10], [11, 7, 11]),
  spoke('rotor_spoke_west', [5, 5, 7], [6, 7, 9], 'x'),
  spoke('rotor_spoke_east', [10, 5, 7], [11, 7, 9], 'x'),
  spoke('rotor_spoke_north', [7, 5, 5], [9, 7, 6], 'z'),
  spoke('rotor_spoke_south', [7, 5, 10], [9, 7, 11], 'z'),
  cube('rotor_hub', [6, 4, 6], [10, 8, 10], {
    up: fixed(2, 20, 0, 4, 4), down: fixed(2, 20, 4, 4, 4),
    ...Object.fromEntries(horizontal.map(s => [s, fixed(2, 24, 0, 4, 4)])),
  }, 5),
];
for (const part of rotorParts) part.origin = [8, 6, 8];

writeProject(target, {
  name: 'gyroscope_slab',
  elements: [...frame, ...rotorParts],
  textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 6, 8], rotorParts)],
});
console.log(`Wrote gyroscope_slab.bbmodel: ${frame.length} frame cubes, ${rotorParts.length} rotor cubes.`);
