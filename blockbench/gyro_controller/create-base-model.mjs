// First bootstrap only. The saved .bbmodel is the source of truth after this runs.
// Approved line A (2026-12-09): master gimbal. A riveted industrial iron pedestal with a heading ring on top, two
// girder posts along the block's X axis, and a brass gimbal between them: the outer ring turns about X on the posts,
// the inner ring turns about Z on two pins, and a small rotor spins above the inner ring. The renderer tilts the
// rings to the controller's target attitude and spins the rotor while the controller governs a ship.
import { existsSync } from 'node:fs';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('gyro_controller.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Source already exists; refine the .bbmodel instead of bootstrapping again.');

const caps = canvas(32, 32, '5'), sides = canvas(32, 32, '5'), gimbal = canvas(32, 32, 'e');
const paint = (image, name, x, y, map) => blit(image, checkMap(name, map, map[0].length, map.length), x, y);

// --- Pedestal top: lit/shaded bevel, a rivet in each corner and a recessed heading ring with brass ticks. -------
const pedestalTop = Array.from({ length: 16 }, (_, z) => Array.from({ length: 16 }, (_, x) => {
  if ((x === 1 || x === 14) && (z === 1 || z === 14)) return z === 1 ? 'R' : 'r';
  if (z === 0 || x === 0) return '9';
  if (z === 15 || x === 15) return '3';
  if (z === 1 || x === 1) return '8';
  if (z === 14 || x === 14) return '4';
  const d = Math.hypot(x - 7.5, z - 7.5);
  const axis = (x === 7 || x === 8) ? z : (z === 7 || z === 8) ? x : -1;
  if (d >= 4.2 && d < 5.6) {
    if (axis === 2 || axis === 13) return axis === 2 && (x === 7 || x === 8) ? 'g' : 'd'; // north tick lit
    return '0';
  }
  if (d >= 5.6 && d < 6.3) return '7';
  if (d < 1.2) return '6';
  return d < 4.2 ? '4' : '6';
}).join(''));
paint(caps, 'pedestal_top', 0, 0, pedestalTop);
paint(caps, 'pedestal_bottom', 16, 0, Array.from({ length: 16 }, (_, z) =>
  Array.from({ length: 16 }, (_, x) => (z === 0 || x === 0 ? '4' : z === 15 || x === 15 ? '2' : '3')).join('')));
paint(caps, 'cap_top', 0, 16, ['9R8', '988', '987', '8r6']);
paint(caps, 'cap_bottom', 6, 16, ['444', '444', '443', '333']);
paint(caps, 'foot_top', 10, 16, ['987', '876', '876', '765']);

// --- Sides: pedestal skirt, girder posts with a rivet every 3 px, brass bushing where the outer ring pivots. ----
paint(sides, 'pedestal_side', 0, 0, [
  '9999999999999998',
  '8R777777777777r6',
  '7655555555555554',
  '3333333333333332',
]);
paint(sides, 'post', 0, 4, ['97', '75', 'R6', '75', '75', 'R6', '75', '64']);
// Inner face: rows 3..4 are y 10..11 and 9..10, the outer ring's pivot band (row 0 is y 13..14).
paint(sides, 'post_bushing', 2, 4, ['97', '75', 'R6', 'gf', 'dc', 'R6', '75', '64']);
paint(sides, 'cap_ns', 4, 4, ['998', '765']);
paint(sides, 'cap_ew', 8, 4, ['9998', '7665']);
paint(sides, 'foot_ns', 4, 6, ['887', '654']);
paint(sides, 'foot_ew', 8, 6, ['8887', '6554']);

// --- Gimbal: brass rings lit on the north/west run, shaded on the south/east run (light from the top left). ----
const ringTop = (size, lit, shade, glint) => Array.from({ length: size }, (_, z) => Array.from({ length: size }, (_, x) => {
  const edge = x === 0 || z === 0 || x === size - 1 || z === size - 1;
  const corner = (x === 0 || x === size - 1) && (z === 0 || z === size - 1);
  if (!edge || corner) return '.';
  if (z === 0 && x === 2) return glint;
  return z === 0 || x === 0 ? lit : shade;
}).join(''));
paint(gimbal, 'outer_top', 0, 0, ringTop(12, 'g', 'd', 'h'));
paint(gimbal, 'outer_bottom', 12, 0, ringTop(12, 'c', 'b', 'c'));
paint(gimbal, 'inner_top', 0, 12, ringTop(6, 'g', 'd', 'h'));
paint(gimbal, 'inner_bottom', 6, 12, ringTop(6, 'c', 'b', 'c'));
paint(gimbal, 'ring_outer', 0, 20, ['ffffffffff', 'cccccccccc']);
paint(gimbal, 'ring_inner', 0, 22, ['dddddddddd', 'bbbbbbbbbb']);
paint(gimbal, 'ring_end', 10, 20, ['e', 'c']);
paint(gimbal, 'pin_top', 16, 12, ['ge', 'fd']);
paint(gimbal, 'pin_bottom', 16, 14, ['cb', 'cb']);
paint(gimbal, 'pin_side', 18, 12, ['fe', 'dc']);
// Rotor: iron hub through the centre, four brass vanes; the north vane carries the dark balancing mark (`b`).
paint(gimbal, 'hub_top', 24, 0, ['98', '87']);
paint(gimbal, 'hub_bottom', 24, 2, ['43', '32']);
paint(gimbal, 'hub_side', 26, 0, ['98', '87', '87', '76', '76', '65']);
paint(gimbal, 'vanes_top', 24, 6, ['.bb.', 'g..d', 'f..c', '.dc.']);
paint(gimbal, 'vanes_bottom', 28, 6, ['.bb.', 'c..b', 'c..b', '.bb.']);
paint(gimbal, 'vane_face', 24, 10, ['fe']);
paint(gimbal, 'vane_mark', 26, 10, ['bb']);
paint(gimbal, 'vane_edge', 28, 10, ['e']);

const textures = [
  texture('gyro_controller_caps', 32, { source: caps, particle: true }),
  texture('gyro_controller_sides', 32, { source: sides }),
  texture('gyro_controller_gimbal', 32, { source: gimbal }),
];

// A face is [texture, u, v]; its size follows the cube, so every face keeps 1 texel per unit.
const dims = (a, b) => ({ up: [b[0] - a[0], b[2] - a[2]], down: [b[0] - a[0], b[2] - a[2]],
  north: [b[0] - a[0], b[1] - a[1]], south: [b[0] - a[0], b[1] - a[1]],
  east: [b[2] - a[2], b[1] - a[1]], west: [b[2] - a[2], b[1] - a[1]] });
const box = (name, a, b, spec, color) => {
  const size = dims(a, b), faces = {};
  for (const [side, [tex, u, v]] of Object.entries(spec)) {
    const [w, h] = size[side];
    faces[side] = face([u, v, u + w, v + h], tex);
  }
  return cube(name, a, b, faces, color);
};
// Up/down faces of a ring bar read their pixels from the ring's composite map, at the bar's own position.
const topAt = (tex, u, v, ox, oz, a) => [tex, u + a[0] - ox, v + a[2] - oz];

// --- Fixed frame (base model) ------------------------------------------------------------------------------------
const C = 0, S = 1, G = 2;
const frame = [
  box('pedestal', [0, 0, 0], [16, 4, 16], {
    up: [C, 0, 0], down: [C, 16, 0],
    north: [S, 0, 0], south: [S, 0, 0], east: [S, 0, 0], west: [S, 0, 0],
  }, 1),
];
for (const [name, x0, inner] of [['west', 0, 'east'], ['east', 14, 'west']]) {
  const footX = name === 'west' ? [0, 3] : [13, 16];
  const outer = name === 'west' ? 'west' : 'east';
  frame.push(box(`foot_${name}`, [footX[0], 4, 6], [footX[1], 6, 10], {
    up: [C, 10, 16], north: [S, 4, 6], south: [S, 4, 6], [outer]: [S, 8, 6], [inner]: [S, 8, 6],
  }, 1));
  frame.push(box(`post_${name}`, [x0, 6, 7], [x0 + 2, 14, 9], {
    north: [S, 0, 4], south: [S, 0, 4], [outer]: [S, 0, 4], [inner]: [S, 2, 4],
  }, 1));
  frame.push(box(`cap_${name}`, [footX[0], 14, 6], [footX[1], 16, 10], {
    up: [C, 0, 16], down: [C, 6, 16], north: [S, 4, 4], south: [S, 4, 4], [outer]: [S, 8, 4], [inner]: [S, 8, 4],
  }, 1));
}

// --- Outer ring: outer 2..14, 1 px wide, chamfered corners, y 9..11; pivots about X on the posts. ---------------
const ring = (prefix, lo, hi, tops, contact) => {
  const [topU, topV, botU, botV] = tops;
  const bars = [
    [`${prefix}_north`, [lo + 1, 9, lo], [hi - 1, 11, lo + 1], 'north', 'south', ['west', 'east']],
    [`${prefix}_south`, [lo + 1, 9, hi - 1], [hi - 1, 11, hi], 'south', 'north', ['west', 'east']],
    [`${prefix}_west`, [lo, 9, lo + 1], [lo + 1, 11, hi - 1], 'west', 'east', ['north', 'south']],
    [`${prefix}_east`, [hi - 1, 9, lo + 1], [hi, 11, hi - 1], 'east', 'west', ['north', 'south']],
  ];
  return bars.map(([name, a, b, out, inn, ends]) => {
    const spec = {
      up: topAt(G, topU, topV, lo, lo, a), down: topAt(G, botU, botV, lo, lo, a),
      [out]: [G, 0, 20], [inn]: [G, 0, 22],
      ...Object.fromEntries(ends.map(e => [e, [G, 10, 20]])),
    };
    for (const side of contact[name] ?? []) delete spec[side];
    return box(name, a, b, spec, 4);
  });
};
// The outer ring's west/east bars run against the posts' inner faces; outside the posts they stay exposed.
const outerRing = ring('outer_ring', 2, 14, [0, 0, 12, 0], {});

// --- Inner ring: outer 5..11, y 9..11; pivots about Z on two brass pins that reach the outer ring. --------------
const innerRing = [
  ...ring('inner_ring', 5, 11, [0, 12, 6, 12], {}),
  box('inner_ring_pin_north', [7, 9, 3], [9, 11, 5], { up: [G, 16, 12], down: [G, 16, 14], west: [G, 18, 12], east: [G, 18, 12] }, 4),
  box('inner_ring_pin_south', [7, 9, 11], [9, 11, 13], { up: [G, 16, 12], down: [G, 16, 14], west: [G, 18, 12], east: [G, 18, 12] }, 4),
];
// The pins' own end faces are omitted where they meet the rings, so nothing is coplanar.

// --- Rotor: iron hub y 8..14 through the centre, four brass vanes y 12..13 above the inner ring. -----------------
const rotor = [
  box('rotor_hub', [7, 8, 7], [9, 14, 9], {
    up: [G, 24, 0], down: [G, 24, 2], north: [G, 26, 0], south: [G, 26, 0], east: [G, 26, 0], west: [G, 26, 0],
  }, 5),
  box('rotor_vane_north', [7, 12, 6], [9, 13, 7], {
    up: topAt(G, 24, 6, 6, 6, [7, 12, 6]), down: topAt(G, 28, 6, 6, 6, [7, 12, 6]),
    north: [G, 26, 10], west: [G, 28, 10], east: [G, 28, 10],
  }, 5),
  box('rotor_vane_south', [7, 12, 9], [9, 13, 10], {
    up: topAt(G, 24, 6, 6, 6, [7, 12, 9]), down: topAt(G, 28, 6, 6, 6, [7, 12, 9]),
    south: [G, 24, 10], west: [G, 28, 10], east: [G, 28, 10],
  }, 5),
  box('rotor_vane_west', [6, 12, 7], [7, 13, 9], {
    up: topAt(G, 24, 6, 6, 6, [6, 12, 7]), down: topAt(G, 28, 6, 6, 6, [6, 12, 7]),
    west: [G, 24, 10], north: [G, 28, 10], south: [G, 28, 10],
  }, 5),
  box('rotor_vane_east', [9, 12, 7], [10, 13, 9], {
    up: topAt(G, 24, 6, 6, 6, [9, 12, 7]), down: topAt(G, 28, 6, 6, 6, [9, 12, 7]),
    east: [G, 24, 10], north: [G, 28, 10], south: [G, 28, 10],
  }, 5),
];

writeProject(target, {
  name: 'gyro_controller', elements: [...frame, ...outerRing, ...innerRing, ...rotor], textures,
  groups: [group('frame', [8, 0, 8], frame), group('outer_ring', [8, 10, 8], outerRing),
    group('inner_ring', [8, 10, 8], innerRing), group('rotor', [8, 10, 8], rotor)],
});
console.log(`Wrote gyro_controller.bbmodel: ${frame.length} fixed, ${outerRing.length} outer ring, `
  + `${innerRing.length} inner ring and ${rotor.length} rotor cubes.`);
