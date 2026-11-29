// One-off bootstrap, line A: workshop gimbal. Do not overwrite a source refined in Blockbench.
// DOWN mount, 14 x 12 x 14 px. The diagonal uprights and low cardan leave a full 1 px around
// the rotor's spherical sweep, including attitude compensation on wall/ceiling mounts.
import { existsSync } from 'node:fs';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';

const target = new URL('mini_gyroscope.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Source already exists; refine the saved .bbmodel instead of bootstrapping again.');
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (img, name, x, y, map) => blit(img, checkMap(name, map, map[0].length, map.length), x, y);

// Composite plate top: rivets at the four corners, iron bearing housing with a brass lip.
paint(caps, 'plate_top', 0, 0, [
  '99999999999998',
  '9R8888888888R7',
  '98777777777787',
  '987edddddde787',
  '987d......c787',
  '987d......c787',
  '987d......c787',
  '987d......c787',
  '987d......c787',
  '987d......c787',
  '987dccccccb787',
  '98777777777787',
  '9R8888888888r7',
  '87777777777776',
]);
paint(caps, 'socket_under', 16, 0, [
  '22222222222222',
  '23333333333332',
  '23444444444432',
  '234cccccccc432',
  '234c......c432',
  '234c......c432',
  '234c......c432',
  '234c......c432',
  '234c......c432',
  '234c......c432',
  '234cccccccc432',
  '23444444444432',
  '23333333333332',
  '22222222222222',
]);
paint(caps, 'cardan_top', 0, 16, [
  '999999999998',
  '9..........7',
  '9..........7',
  '9..........7',
  '9..........7',
  '9..........7',
  '9..........7',
  '9..........7',
  '9..........7',
  '9..........7',
  '9..........7',
  '877777777776',
]);
paint(caps, 'column_cap', 16, 16, ['9R', '87']);
paint(caps, 'pin_cap', 20, 16, ['hg', 'ed']);
paint(sides, 'plate_outer', 0, 0, ['39999999999993', '3R6611111166r3', '23333333333332']);
paint(sides, 'bore', 16, 0, ['11111111111111', '00000000000000', '00000000000000', '00000000000000']);
paint(sides, 'column_outer', 0, 5, ['97', 'R6', '76', '75', 'R6', '76', '75', 'R6', '43']);
paint(sides, 'column_inner', 2, 5, ['76', 'r5', '65', '64', 'r5', '65', '64', 'r5', '32']);
paint(sides, 'cardan_edge', 4, 5, ['877777777776']);
paint(sides, 'bearing_edge', 4, 7, ['98777776']);
paint(sides, 'pin_edge', 4, 9, ['fe', 'cb']);

// 8 px chamfered rim, 1 px wide, four spokes and a dark iron hub. The mark uses b, never red a.
paint(rotor, 'rim_top', 0, 0, [
  '..hbbf..',
  '..e..d..',
  'he....ed',
  'g......c',
  'g......c',
  'fe....dc',
  '..d..c..',
  '..dccb..',
]);
paint(rotor, 'rim_bottom', 8, 0, [
  '..bbbb..', '..c..c..', 'bc....cb', 'b......b', 'b......b', 'bc....cb', '..c..c..', '..bbbb..',
]);
paint(rotor, 'rim_side', 0, 8, ['effffffe', 'bccccccb']);
paint(rotor, 'rim_side_mark', 0, 10, ['effbbffe', 'bccccccb']);
paint(rotor, 'rim_inside', 8, 8, ['dddddd', 'bbbbbb']);
paint(rotor, 'spoke_top', 16, 0, ['fe', 'dc']);
paint(rotor, 'spoke_bottom', 18, 0, ['cc', 'bb']);
paint(rotor, 'spoke_side', 16, 2, ['dc']);
paint(rotor, 'hub_top', 20, 0, ['8998', '9R98', '9987', '8776']);
paint(rotor, 'hub_bottom', 24, 0, ['3443', '4554', '4554', '3443']);
paint(rotor, 'hub_side', 20, 4, ['8997', '7886', '7665', '5554']);

const textures = [texture('mini_gyroscope_caps', 32, { source: caps, particle: true }),
  texture('mini_gyroscope_sides', 32, { source: sides }), texture('mini_gyroscope_rotor', 32, { source: rotor })];
const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, x0, z0, a, b) => face([u + a[0] - x0, v + a[2] - z0, u + b[0] - x0, v + b[2] - z0], tex);
const bottom = (tex, u, v, x0, z1, a, b) => face([u + a[0] - x0, v + z1 - b[2], u + b[0] - x0, v + z1 - a[2]], tex);
const side = (tex, u, v, lo, hi, y, s, a, b) => {
  const [l, r] = { north: [hi - b[0], hi - a[0]], south: [a[0] - lo, b[0] - lo],
    east: [hi - b[2], hi - a[2]], west: [a[2] - lo, b[2] - lo] }[s];
  return face([u + l, v + y - b[1], u + r, v + y - a[1]], tex);
};
const horizontal = ['north', 'east', 'south', 'west'];
const plate = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(0, 0, 0, 1, 1, a, b), down: bottom(0, 16, 0, 1, 15, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(1, 0, 0, 1, 15, 3, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(1, 16, 0, 1, 15, 4, s, a, b)])),
}, 1);
const collar = (name, a, b, outer, inner) => cube(name, a, b, {
  up: top(0, 0, 0, 1, 1, a, b),
  ...Object.fromEntries(outer.map(s => [s, side(1, 4, 7, 4, 12, 4, s, a, b)])),
  ...Object.fromEntries(inner.map(s => [s, side(1, 16, 0, 5, 11, 4, s, a, b)])),
}, 2);
const column = (name, a, b, outer) => cube(name, a, b, {
  up: fixed(0, 16, 16, 2, 2),
  ...Object.fromEntries(horizontal.map(s => [s, fixed(1, outer.includes(s) ? 0 : 2, 5, 2, 9)])),
}, 3);
const ring = (name, a, b, visible) => cube(name, a, b, {
  up: top(0, 0, 16, 2, 2, a, b), down: bottom(0, 0, 16, 2, 14, a, b),
  ...Object.fromEntries(visible.map(s => [s, side(1, 4, 5, 2, 14, 7, s, a, b)])),
}, 1);
const pin = (name, a, b, visible) => cube(name, a, b, {
  up: fixed(0, 20, 16, 1, 1), down: fixed(0, 21, 17, 1, 1),
  ...Object.fromEntries(visible.map(s => [s, fixed(1, 4, 9, 1, 1)])),
}, 4);
const frame = [
  plate('plate_north', [1, 0, 1], [15, 3, 5], ['north', 'east', 'west'], ['south']),
  plate('plate_south', [1, 0, 11], [15, 3, 15], ['south', 'east', 'west'], ['north']),
  plate('plate_west', [1, 0, 5], [5, 3, 11], ['west'], ['east']),
  plate('plate_east', [11, 0, 5], [15, 3, 11], ['east'], ['west']),
  collar('bearing_north', [4, 3, 4], [12, 4, 5], ['north', 'west', 'east'], ['south']),
  collar('bearing_south', [4, 3, 11], [12, 4, 12], ['south', 'west', 'east'], ['north']),
  collar('bearing_west', [4, 3, 5], [5, 4, 11], ['west'], ['east']),
  collar('bearing_east', [11, 3, 5], [12, 4, 11], ['east'], ['west']),
  column('upright_nw', [1, 3, 3], [3, 12, 5], ['north', 'west']),
  column('upright_se', [13, 3, 11], [15, 12, 13], ['south', 'east']),
  ring('cardan_north', [2, 6, 2], [14, 7, 3], ['north', 'south', 'east']),
  ring('cardan_south', [2, 6, 13], [14, 7, 14], ['north', 'south', 'west']),
  ring('cardan_west', [2, 6, 5], [3, 7, 13], ['west', 'east']),
  ring('cardan_east', [13, 6, 3], [14, 7, 11], ['west', 'east']),
  pin('cardan_pin_nw', [1, 6, 2], [2, 7, 3], ['north', 'west']),
  pin('cardan_pin_se', [14, 6, 13], [15, 7, 14], ['south', 'east']),
];
const rim = (name, a, b, marked, inner) => cube(name, a, b, {
  up: top(2, 0, 0, 4, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(horizontal.map(s => [s, side(2, inner === s ? 8 : 0, marked === s ? 10 : 8,
    inner === s ? 5 : 4, inner === s ? 11 : 12, 11, s, a, b)])),
}, 4);
const spoke = (name, a, b, along) => cube(name, a, b, {
  up: fixed(2, 16, 0, b[0] - a[0], b[2] - a[2]),
  down: fixed(2, 18, 0, b[0] - a[0], b[2] - a[2]),
  ...Object.fromEntries((along === 'x' ? ['north', 'south'] : ['west', 'east']).map(s =>
    [s, fixed(2, 16, 2, 1, 1)])),
}, 4);
const rotorParts = [
  rim('rotor_rim_north', [6, 9, 4], [10, 11, 5], 'north', 'south'),
  rim('rotor_rim_south', [6, 9, 11], [10, 11, 12], null, 'north'),
  rim('rotor_rim_west', [4, 9, 6], [5, 11, 10], null, 'east'),
  rim('rotor_rim_east', [11, 9, 6], [12, 11, 10], null, 'west'),
  spoke('rotor_spoke_north', [7, 9, 5], [9, 10, 6], 'z'),
  spoke('rotor_spoke_south', [7, 9, 10], [9, 10, 11], 'z'),
  spoke('rotor_spoke_west', [5, 9, 7], [6, 10, 9], 'x'),
  spoke('rotor_spoke_east', [10, 9, 7], [11, 10, 9], 'x'),
  cube('rotor_hub', [6, 8, 6], [10, 12, 10], {
    up: fixed(2, 20, 0, 4, 4), down: fixed(2, 24, 0, 4, 4),
    ...Object.fromEntries(horizontal.map(s => [s, fixed(2, 20, 4, 4, 4)])),
  }, 5),
];
for (const c of rotorParts) c.origin = [8, 10, 8];
writeProject(target, { name: 'mini_gyroscope', elements: [...frame, ...rotorParts], textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 10, 8], rotorParts)] });
console.log(`Wrote mini_gyroscope.bbmodel: ${frame.length} frame cubes, ${rotorParts.length} rotor cubes.`);
