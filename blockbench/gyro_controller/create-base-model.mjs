// First bootstrap only. The saved .bbmodel is the source of truth after this runs.
// Approved line A (2026-12-09, second round): swashplate. A near-full riveted industrial iron casing with louvred
// sides and a shallow well on top, framed by a 2 px rim and four corner posts that reach the top of the block. In the
// well a brass command plate (a helicopter swashplate) sits on an iron mast, and four brass pushrods rise from slots
// in the well floor to the plate's edge. The renderer tilts the plate to the controller's target attitude, slides
// each pushrod with the plate's edge and turns the plate slowly while the controller governs a ship.
import { existsSync } from 'node:fs';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('gyro_controller.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Source already exists; refine the .bbmodel instead of bootstrapping again.');

const caps = canvas(32, 32, '5'), sides = canvas(32, 32, '5'), swash = canvas(32, 32, 'e');
const paint = (image, name, x, y, rows) => blit(image, checkMap(name, rows, rows[0].length, rows.length), x, y);
const map = (w, h, fn) => Array.from({ length: h }, (_, y) => Array.from({ length: w }, (_, x) => fn(x, y)).join(''));

// --- Caps -------------------------------------------------------------------------------------------------------
// Well floor (casing top, y 10): only x/z 2..14 shows inside the rim. The north and west walls shade the floor next
// to them; four rivets hold the mast's foot; each pushrod rises through a dark slot one pixel wider than the rod.
const slot = (x, z) => ((z === 4 || z === 11) && x >= 6 && x <= 9) || ((x === 4 || x === 11) && z >= 6 && z <= 9);
paint(caps, 'well_floor', 0, 0, map(16, 16, (x, z) => {
  if (x < 2 || z < 2 || x > 13 || z > 13) return '5';
  if (slot(x, z)) return '0';
  if (z === 2 || x === 2) return '3';
  if ((x === 6 || x === 9) && (z === 6 || z === 9)) return 'R';
  if (z === 13 || x === 13) return '5';
  return '4';
}));
paint(caps, 'casing_bottom', 16, 0, map(16, 16, (x, z) => (z === 0 || x === 0 ? '4' : z === 15 || x === 15 ? '2' : '3')));
// Rim top: a 2 px band, outer edge lit on the north/west runs and shaded on the south/east runs, a rivet pair on
// each side. The corner posts stand on the corners, so those pixels are never shown.
paint(caps, 'rim_top', 0, 16, map(16, 16, (x, z) => {
  const band = Math.min(x, z, 15 - x, 15 - z);
  if (band > 1) return '.';
  const along = (z <= 1 || z >= 14) ? x : z;
  const lit = z <= 1 || x <= 1;
  if (band === 1 && (along === 5 || along === 10)) return lit ? 'R' : 'r';
  if (band === 0) return lit ? '9' : '7';
  return lit ? '8' : '6';
}));
paint(caps, 'post_top', 16, 16, ['98', '86']);

// --- Sides ------------------------------------------------------------------------------------------------------
// One composite per outer face, rows top to bottom: 0..2 the rim (y 13..10), 3..12 the casing (y 10..0). A lit lip,
// a seam under the rim, a rivet row, a louvre block of three dark slots and a shaded plinth with rivets.
paint(sides, 'outer_face', 0, 0, map(16, 13, (x, y) => {
  if (y === 0) return x === 15 ? '7' : '9';
  if (y === 1) return x === 0 ? '8' : x === 15 ? '4' : '7';
  if (y === 2) return '3';
  if (y === 12) return '2';
  if (x === 0) return '8';
  if (x === 15) return '3';
  if ((y === 4 || y === 11) && (x === 1 || x === 14)) return y === 4 ? 'R' : 'r';
  if (y === 11) return '4';
  if (x >= 3 && x <= 12 && y >= 5 && y <= 10) {
    if (x === 3 || x === 12) return '5';
    return y % 2 === 1 ? '0' : (y === 10 ? '4' : '7');
  }
  return '6';
}));
// Inner rim walls face the well: in shadow, darker toward the floor.
paint(sides, 'rim_inner', 0, 16, map(12, 3, (x, y) => '543'[y]));
paint(sides, 'post_side', 16, 0, ['98', 'R6', '64']);
paint(sides, 'mast_side', 18, 0, ['76', '65', '54']);

// --- Swashplate (brass: only the parts that move) ------------------------------------------------------------------
// Plate top 8x8 at x/z 4..12 with chamfered corners (it sweeps a 5 px radius when it turns, 1 px inside the rim):
// lit north/west edge, shaded south/east edge, the four pushrod lugs, a groove around the hub and the dark balancing
// mark on the north run (`b`, never red), so the turn reads from above.
paint(swash, 'plate_top', 0, 0, map(8, 8, (x, z) => {
  if ((x === 0 || x === 7) && (z === 0 || z === 7)) return '.';
  if (z === 0 && (x === 3 || x === 4)) return 'b';
  if (z === 0 || x === 0) return 'g';
  if (z === 7 || x === 7) return 'd';
  if ((z === 7 - 1 && (x === 3 || x === 4)) || ((x === 1 || x === 6) && (z === 3 || z === 4)) || (z === 1 && (x === 3 || x === 4))) return 'h';
  if (x >= 2 && x <= 5 && z >= 2 && z <= 5) return 'c';
  return x + z < 7 ? 'f' : 'e';
}));
paint(swash, 'plate_bottom', 8, 0, map(8, 8, (x, z) => {
  if ((x === 0 || x === 7) && (z === 0 || z === 7)) return '.';
  return (z === 0 || x === 0) ? 'c' : 'b';
}));
paint(swash, 'plate_edge_lit', 0, 10, ['ffffffff']);
paint(swash, 'plate_edge_shade', 0, 11, ['dddddddd']);
paint(swash, 'hub_top', 20, 0, ['98', '87']);
paint(swash, 'hub_side', 22, 0, ['87', '76']);
// Pushrod: 2x1 section, 5 tall; only the top 3 px show above the well floor at rest.
paint(swash, 'rod_face', 0, 12, ['gf', 'fe', 'ed', 'ed', 'dc']);
paint(swash, 'rod_end', 2, 12, ['f', 'e', 'd', 'd', 'c']);

const textures = [
  texture('gyro_controller_caps', 32, { source: caps, particle: true }),
  texture('gyro_controller_sides', 32, { source: sides }),
  texture('gyro_controller_swashplate', 32, { source: swash }),
];
const C = 0, S = 1, W = 2;

// Faces follow Minecraft's automatic UV layout, so composite maps line up across neighbouring cubes:
// up [x, z], down [x, 16 - z], north [16 - x, 16 - y], south [x, 16 - y], west [z, 16 - y], east [16 - z, 16 - y].
const auto = (side, a, b) => ({
  up: [a[0], a[2]], down: [a[0], 16 - b[2]], north: [16 - b[0], 16 - b[1]], south: [a[0], 16 - b[1]],
  west: [a[2], 16 - b[1]], east: [16 - b[2], 16 - b[1]],
})[side];
const size = (side, a, b) => ({
  up: [b[0] - a[0], b[2] - a[2]], down: [b[0] - a[0], b[2] - a[2]], north: [b[0] - a[0], b[1] - a[1]],
  south: [b[0] - a[0], b[1] - a[1]], east: [b[2] - a[2], b[1] - a[1]], west: [b[2] - a[2], b[1] - a[1]],
})[side];
// spec[side] = [texture, u, v] reads a fixed region; [texture, u, v, ou, ov] reads a composite whose block-space
// origin is (ou, ov) in automatic UV terms, at the face's own position.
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
// Outer faces read the 16x13 composite whose row 0 is y 13 (automatic v = 16 - 13 = 3).
const OUT = [S, 0, 0, 0, 3];
const UP_FLOOR = [C, 0, 0, 0, 0], UP_RIM = [C, 0, 16, 0, 0], INNER = [S, 0, 16];

// --- Fixed body (base model): casing, rim, corner columns with posts, and the mast. Touching faces are omitted. ----
const body = [
  box('casing', [0, 0, 0], [16, 10, 16], { north: OUT, south: OUT, east: OUT, west: OUT, up: UP_FLOOR, down: [C, 16, 0] }, 1),
  box('rim_north', [2, 10, 0], [14, 13, 2], { north: OUT, up: UP_RIM, south: INNER }, 1),
  box('rim_south', [2, 10, 14], [14, 13, 16], { south: OUT, up: UP_RIM, north: INNER }, 1),
  box('rim_west', [0, 10, 2], [2, 13, 14], { west: OUT, up: UP_RIM, east: INNER }, 1),
  box('rim_east', [14, 10, 2], [16, 13, 14], { east: OUT, up: UP_RIM, west: INNER }, 1),
];
const opposite = { west: 'east', east: 'west', north: 'south', south: 'north' };
for (const [name, x0, z0] of [['nw', 0, 0], ['ne', 14, 0], ['sw', 0, 14], ['se', 14, 14]]) {
  const xs = x0 === 0 ? 'west' : 'east', zs = z0 === 0 ? 'north' : 'south';
  body.push(box(`corner_${name}`, [x0, 10, z0], [x0 + 2, 13, z0 + 2], { [xs]: OUT, [zs]: OUT }, 1));
  const side = [S, 16, 0];
  body.push(box(`post_${name}`, [x0, 13, z0], [x0 + 2, 16, z0 + 2],
    { up: [C, 16, 16], [xs]: side, [zs]: side, [opposite[xs]]: side, [opposite[zs]]: side }, 1));
}
const mastSide = [S, 18, 0];
body.push(box('mast', [7, 10, 7], [9, 13, 9], { north: mastSide, south: mastSide, east: mastSide, west: mastSide }, 1));

// --- Swashplate partial: plate (three cubes for the chamfer) and the iron hub on top; tilts about (8, 13.5, 8). ---
const PT = [W, 0, 0, 4, 4], PB = [W, 8, 0, 4, 4], LIT = [W, 0, 10], SHADE = [W, 0, 11];
const plate = [
  box('plate_core', [4, 13, 5], [12, 14, 11], { up: PT, down: PB, west: LIT, east: SHADE, north: LIT, south: SHADE }, 4),
  box('plate_north', [5, 13, 4], [11, 14, 5], { up: PT, down: PB, north: LIT, west: LIT, east: SHADE }, 4),
  box('plate_south', [5, 13, 11], [11, 14, 12], { up: PT, down: PB, south: SHADE, west: LIT, east: SHADE }, 4),
  box('plate_hub', [7, 14, 7], [9, 15, 9],
    { up: [W, 20, 0], north: [W, 22, 0], south: [W, 22, 0], east: [W, 22, 0], west: [W, 22, 0] }, 5),
];

// --- Pushrods: brass, y 8..13, under the plate's edge. The renderer draws the north rod four times. --------------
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
