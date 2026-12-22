// Bootstrap of the polished Gyro Controller preview (`gyro_controller`), approved design line A ("swashplate").
// Harmonizes the 16x16x16 riveted casing, louvre vents, rim collar, mirrored 2-px corner posts, and machined brass
// swashplate/pushrods with the unified Create industrial iron standard established on `gyroscope`.
// Integer coordinates, 1 texel per unit. Do NOT rerun over a refined .bbmodel.
import { existsSync } from 'node:fs';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap, mirror } from '../_tools/bbtools.mjs';

const target = new URL('gyro_controller.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Source already exists; refine the .bbmodel instead of bootstrapping again.');

const caps = canvas(32, 32, '4'), sides = canvas(32, 32, '4'), swash = canvas(32, 32, 'e');
const paint = (image, name, x, y, rows) => blit(image, checkMap(name, rows, rows[0].length, rows.length), x, y);
const map = (w, h, fn) => Array.from({ length: h }, (_, y) => Array.from({ length: w }, (_, x) => fn(x, y)).join(''));

// --- CAPS (32x32) ----------------------------------------------------------------------------
// Well floor (casing top, y 10): modulated recessed industrial iron around 4 dark pushrod slots and 4 mast rivets.
paint(caps, 'well_floor', 0, 0, [
  '4444444444444444',
  '4444444444444444',
  '4433343343343344',
  '4434454454454444',
  '4434440000445444',
  '4444544444454444',
  '443404R44R404544',
  '4444044334404444',
  '4434044334404544',
  '444404R44R404444',
  '4434544444454444',
  '4444440000445444',
  '4434454454454444',
  '4434544544544544',
  '4444444444444444',
  '4444444444444444',
]);
// Casing bottom (y 0): dark-mid border + corner rivets + subtly modulated cast-iron plate.
paint(caps, 'casing_bottom', 16, 0, [
  '2222322222232222',
  '23r3433433433r32',
  '2344343343443332',
  '3343433433434332',
  '2334434343443432',
  '2433433433343342',
  '2343343343343432',
  '2334343333434332',
  '2343343333433432',
  '2334343343344332',
  '3433433433343332',
  '2343443434434432',
  '2334334334334332',
  '2343433433433432',
  '23r3343334334r32',
  '2222232222232222',
]);
// Rim top (y 13) + post caps (y 16 corners): unified dark-mid outer perimeter + bright modulated inner bevel + rivets.
paint(caps, 'rim_top', 0, 16, [
  '3445454454545443',
  '4R887R8787R887R4',
  '48............84',
  '58............75',
  '48............84',
  '5R............R5',
  '48............74',
  '48............84',
  '58............85',
  '47............74',
  '5R............r5',
  '48............84',
  '48............74',
  '57............85',
  '4R887r8787r887r4',
  '3445454454545443',
]);

// --- SIDES (32x32) ---------------------------------------------------------------------------
// Unified Create industrial iron casing (16x13, rows 0..12 = y 13..0):
// dark-mid symmetrical outer perimeter (3/4, zero corner seams) + bright modulated rim bevel + seam +
// modulated cast-iron plate body framing 3 crisp beveled louvre vents + corner rivets.
paint(sides, 'outer_face', 0, 0, [
  '3445454454544443',
  '4889889889889884',
  '2334333433343332',
  '3788788788788773',
  '4R656655665565R4',
  '3654000000004563',
  '4565787787785654',
  '3654000000004563',
  '4565787787785654',
  '3654000000004563',
  '4564556556554654',
  '3r766776677667r3',
  '2334333433343332',
]);
// Inner rim walls facing the swashplate well (12x3).
paint(sides, 'rim_inner', 0, 16, [
  '366566556656',
  '355455445545',
  '244344434443',
]);
// Mirrored 2-px corner posts (2x3, y 13..16) continuing the dark-mid outer corner + bright inner bevel seamlessly.
const postOuterL = ['38', '48', '37'];
const postInnerL = ['36', '45', '34'];
paint(sides, 'post_outer_L', 16, 0, postOuterL);
paint(sides, 'post_outer_R', 18, 0, mirror(postOuterL));
paint(sides, 'post_inner_L', 20, 0, postInnerL);
paint(sides, 'post_inner_R', 22, 0, mirror(postInnerL));
paint(sides, 'mast_side', 24, 0, ['75', '64', '53']);

// --- SWASHPLATE (32x32, machined brass: only moving parts) -----------------------------------
// Clean continuous machined brass octagon (8x8 with 1-px chamfer, bright lugs over pushrods, no dark balance mark).
paint(swash, 'plate_top', 0, 0, [
  '.ggfffe.',
  'gfehhefd',
  'gecccced',
  'fhceechd',
  'fhceechd',
  'fdccccdc',
  'edehhedc',
  '.edccbb.',
]);
paint(swash, 'plate_bottom', 8, 0, [
  '.cccccc.',
  'ccbbbbbb',
  'cbbbbbbb',
  'cbbbbbbb',
  'cbbbbbbb',
  'cbbbbbbb',
  'bbbbbbbb',
  '.bbbbbb.',
]);
paint(swash, 'plate_edge_lit', 0, 10, ['fgffgfgf']);
paint(swash, 'plate_edge_shade', 0, 11, ['edcdedcb']);
paint(swash, 'hub_top', 20, 0, ['87', '76']);
paint(swash, 'hub_side', 22, 0, ['76', '54']);
paint(swash, 'rod_face', 0, 12, ['gf', 'fe', 'ed', 'ed', 'dc']);
paint(swash, 'rod_end', 2, 12, ['f', 'e', 'd', 'd', 'c']);

const textures = [
  texture('gyro_controller_caps', 32, { source: caps, particle: true }),
  texture('gyro_controller_sides', 32, { source: sides }),
  texture('gyro_controller_swashplate', 32, { source: swash }),
];
const C = 0, S = 1, W = 2;

const auto = (side, a, b) => ({
  up: [a[0], a[2]], down: [a[0], 16 - b[2]], north: [16 - b[0], 16 - b[1]], south: [a[0], 16 - b[1]],
  west: [a[2], 16 - b[1]], east: [16 - b[2], 16 - b[1]],
})[side];
const size = (side, a, b) => ({
  up: [b[0] - a[0], b[2] - a[2]], down: [b[0] - a[0], b[2] - a[2]], north: [b[0] - a[0], b[1] - a[1]],
  south: [b[0] - a[0], b[1] - a[1]], east: [b[2] - a[2], b[1] - a[1]], west: [b[2] - a[2], b[1] - a[1]],
})[side];
const box = (name, a, b, spec, color) => {
  const faces = {};
  for (const [side, [tex, u0, v0, ou, ov]] of Object.entries(spec)) {
    const [w, h] = size(side, a, b);
    let [u, v] = [u0, v0];
    if (ou !== undefined) { const [au, av] = auto(side, a, b); u += au - ou; v += av - ov; }
    faces[side] = face([u, v, u + w, v + h], tex);
  }
  return cube(name, a, b, faces, color);
};
const OUT = [S, 0, 0, 0, 3];
const UP_FLOOR = [C, 0, 0, 0, 0], UP_RIM = [C, 0, 16, 0, 0], INNER = [S, 0, 16];
const POST_OL = [S, 16, 0], POST_OR = [S, 18, 0], POST_IL = [S, 20, 0], POST_IR = [S, 22, 0];

// --- Fixed body (14 cubes) -------------------------------------------------------------------
const body = [
  box('casing', [0, 0, 0], [16, 10, 16], { north: OUT, south: OUT, east: OUT, west: OUT, up: UP_FLOOR, down: [C, 16, 0] }, 1),
  box('rim_north', [2, 10, 0], [14, 13, 2], { north: OUT, up: UP_RIM, south: INNER }, 1),
  box('rim_south', [2, 10, 14], [14, 13, 16], { south: OUT, up: UP_RIM, north: INNER }, 1),
  box('rim_west', [0, 10, 2], [2, 13, 14], { west: OUT, up: UP_RIM, east: INNER }, 1),
  box('rim_east', [14, 10, 2], [16, 13, 14], { east: OUT, up: UP_RIM, west: INNER }, 1),
  box('corner_nw', [0, 10, 0], [2, 13, 2], { west: OUT, north: OUT }, 1),
  box('corner_ne', [14, 10, 0], [16, 13, 2], { north: OUT, east: OUT }, 1),
  box('corner_sw', [0, 10, 14], [2, 13, 16], { south: OUT, west: OUT }, 1),
  box('corner_se', [14, 10, 14], [16, 13, 16], { east: OUT, south: OUT }, 1),
  box('post_nw', [0, 13, 0], [2, 16, 2], { up: UP_RIM, west: POST_OL, north: POST_OR, south: POST_IL, east: POST_IR }, 1),
  box('post_ne', [14, 13, 0], [16, 16, 2], { up: UP_RIM, north: POST_OL, east: POST_OR, west: POST_IL, south: POST_IR }, 1),
  box('post_sw', [0, 13, 14], [2, 16, 16], { up: UP_RIM, south: POST_OL, west: POST_OR, east: POST_IL, north: POST_IR }, 1),
  box('post_se', [14, 13, 14], [16, 16, 16], { up: UP_RIM, east: POST_OL, south: POST_OR, north: POST_IL, west: POST_IR }, 1),
  box('mast', [7, 10, 7], [9, 13, 9], { north: [S, 24, 0], south: [S, 24, 0], east: [S, 24, 0], west: [S, 24, 0] }, 1),
];

// --- Swashplate partial (4 cubes, pivot (8, 13.5, 8)) ----------------------------------------
const PT = [W, 0, 0, 4, 4], PB = [W, 8, 0, 4, 4], LIT = [W, 0, 10], SHADE = [W, 0, 11];
const plate = [
  box('plate_core', [4, 13, 5], [12, 14, 11], { up: PT, down: PB, west: LIT, east: SHADE, north: LIT, south: SHADE }, 4),
  box('plate_north', [5, 13, 4], [11, 14, 5], { up: PT, down: PB, north: LIT, west: LIT, east: SHADE }, 4),
  box('plate_south', [5, 13, 11], [11, 14, 12], { up: PT, down: PB, south: SHADE, west: LIT, east: SHADE }, 4),
  box('plate_hub', [7, 14, 7], [9, 15, 9],
    { up: [W, 20, 0], north: [W, 22, 0], south: [W, 22, 0], east: [W, 22, 0], west: [W, 22, 0] }, 5),
];

// --- Pushrods (4 cubes) ----------------------------------------------------------------------
const rod = (name, a, b) => {
  const spec = {};
  for (const s of ['north', 'south', 'east', 'west']) spec[s] = size(s, a, b)[0] === 2 ? [W, 0, 12] : [W, 2, 12];
  return box(name, a, b, spec, 3);
};
const rods = [
  rod('pushrod_north', [7, 8, 4], [9, 13, 5]),
  rod('pushrod_south', [7, 8, 11], [9, 13, 12]),
  rod('pushrod_west', [4, 8, 7], [5, 13, 9]),
  rod('pushrod_east', [11, 8, 7], [12, 13, 9]),
];

writeProject(target, {
  name: 'gyro_controller', elements: [...body, ...plate, ...rods], textures,
  groups: [group('body', [8, 0, 8], body), group('swashplate', [8, 13.5, 8], plate), group('pushrods', [8, 13.5, 8], rods)],
});
console.log(`Wrote gyro_controller.bbmodel: ${body.length} fixed, ${plate.length} swashplate and ${rods.length} pushrod cubes.`);
