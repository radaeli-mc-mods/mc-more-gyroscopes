// First bootstrap only. All subsequent edits belong in the saved Blockbench source.
import { existsSync } from 'node:fs';
import { blit, canvas, checkMap, cube, face, group, texture, writeProject } from '../_tools/bbtools.mjs';

const target = new URL('gyroscope_slab.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Edit gyroscope_slab.bbmodel in Blockbench. The bootstrap cannot overwrite it.');

const caps = canvas(32, 32, '0');
const sides = canvas(32, 32, '0');
const rotor = canvas(32, 32, '0');
const paint = (atlas, x, y, width, height, name, map) => blit(atlas, checkMap(name, map, width, height), x, y);

paint(caps, 0, 0, 16, 16, 'well rim', [
  '9999999999999998',
  '9R778888888877R7',
  '8754........5647',
  '8632........2647',
  '86............47',
  '86............47',
  '86............47',
  '86............47',
  '86............47',
  '86............47',
  '86............47',
  '86............47',
  '8654........5647',
  '8642........2647',
  '8r555555555555r6',
  '7666666666666665',
]);
paint(caps, 16, 0, 16, 16, 'mounting plate and brass socket', [
  '8888888888888887',
  '8R666666666666R6',
  '8655555555555546',
  '8654444444444346',
  '8654chffffffd346',
  '8654g......ec346',
  '8654f......dc346',
  '8654f......dc346',
  '8654f......dc346',
  '8654f......dc346',
  '8654f......dc346',
  '8654bccccccbc346',
  '8654333333333246',
  '8644444444444446',
  '8r555555555555r6',
  '6555555555555554',
]);
paint(caps, 0, 16, 16, 16, 'window sills and well floor', [
  '7777777777777776',
  '6555555555555554',
  '5544444444444443',
  '5544333333334443',
  '5543322222233443',
  '55432......23443',
  '55432......23443',
  '55432......23443',
  '55432......23443',
  '55432......23443',
  '55432......23443',
  '5543322222233443',
  '5544333333334443',
  '5544444444444443',
  '5444444444444443',
  '4333333333333332',
]);
paint(sides, 0, 0, 16, 8, 'armour face with inspection window', [
  '9999999999999998',
  '8R774444444477R6',
  '8651........2466',
  '8651........2466',
  '8651........2466',
  '8r65........55r6',
  '8655300000035546',
  '6544333333334445',
]);
paint(sides, 16, 0, 16, 8, 'inside walls and window jambs', [
  '6666666666666665',
  '5555555555555554',
  '5444444444444443',
  '5443333333333443',
  '5443333333333443',
  '5443222222223443',
  '4332222222222332',
  '3222200000022221',
]);
paint(rotor, 0, 0, 8, 8, 'brass rotor face', [
  '..hbbg..',
  '........',
  'g......f',
  'f......e',
  'f......e',
  'e......d',
  '........',
  '..fedd..',
]);
paint(rotor, 8, 0, 8, 8, 'opposite brass rotor face', [
  '..gfed..',
  '........',
  'g......f',
  'f......e',
  'f......e',
  'e......d',
  '........',
  '..hbbg..',
]);
paint(rotor, 0, 8, 8, 2, 'rim flank', ['gfffeefg', 'eddccccd']);
paint(rotor, 0, 10, 8, 2, 'balance mark', ['gfebbffg', 'edcbbccd']);
paint(rotor, 8, 8, 8, 2, 'rim interior', ['deeeeedc', 'cbcccccb']);
paint(rotor, 16, 0, 4, 4, 'machined iron hub', ['9887', '8755', '8545', '7554']);
paint(rotor, 20, 0, 4, 4, 'iron hub sides', ['8776', '7655', '7655', '6544']);
paint(rotor, 24, 0, 2, 2, 'brass spokes', ['fe', 'dc']);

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

const rim = (name, a, b, marked, inside) => cube(name, a, b, {
  up: top(2, 0, 0, 4, a, b), down: bottom(2, 8, 0, 4, 12, a, b),
  ...Object.fromEntries(horizontal.map(s => [s, side(2, s === inside ? 8 : 0, s === marked ? 10 : 8, 4, 12, 7, s, a, b)])),
}, 4);
const spoke = (name, a, b, edges) => cube(name, a, b, {
  up: fixed(2, 24, 0, b[0] - a[0], b[2] - a[2]),
  down: fixed(2, 24, 0, b[0] - a[0], b[2] - a[2]),
  ...Object.fromEntries(edges.map(s => [s, fixed(2, 24, 0, 1, 2)])),
}, 4);
const rotorParts = [
  rim('rotor_rim_north', [6, 5, 4], [10, 7, 5], 'north', 'south'),
  rim('rotor_rim_south', [6, 5, 11], [10, 7, 12], null, 'north'),
  rim('rotor_rim_west', [4, 5, 6], [5, 7, 10], null, 'east'),
  rim('rotor_rim_east', [11, 5, 6], [12, 7, 10], null, 'west'),
  spoke('rotor_spoke_north', [7, 5, 5], [9, 7, 6], ['east', 'west']),
  spoke('rotor_spoke_south', [7, 5, 10], [9, 7, 11], ['east', 'west']),
  spoke('rotor_spoke_west', [5, 5, 7], [6, 7, 9], ['north', 'south']),
  spoke('rotor_spoke_east', [10, 5, 7], [11, 7, 9], ['north', 'south']),
  cube('rotor_hub', [6, 4, 6], [10, 8, 10], {
    up: fixed(2, 16, 0, 4, 4), down: fixed(2, 16, 0, 4, 4),
    ...Object.fromEntries(horizontal.map(s => [s, fixed(2, 20, 0, 4, 4)])),
  }, 5),
];
for (const part of rotorParts) part.origin = [8, 6, 8];
writeProject(target, { name: 'gyroscope_slab', elements: [...frame, ...rotorParts], textures,
  groups: [group('frame', [8, 0, 8], frame), group('rotor', [8, 6, 8], rotorParts)] });
console.log(`Wrote gyroscope_slab.bbmodel: ${frame.length} frame cubes, ${rotorParts.length} rotor cubes.`);
