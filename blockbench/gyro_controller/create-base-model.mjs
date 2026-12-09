// First bootstrap only. All subsequent edits belong in the saved Blockbench source.
import { existsSync } from 'node:fs';
import { blit, canvas, checkMap, cube, face, group, texture, writeProject } from '../_tools/bbtools.mjs';

const target = new URL('gyro_controller.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Edit gyro_controller.bbmodel in Blockbench. The bootstrap cannot overwrite it.');

const caps = canvas(32, 32, '0');
const sides = canvas(32, 32, '0');
const paint = (atlas, x, y, width, height, name, map) => blit(atlas, checkMap(name, map, width, height), x, y);

// Top cap (lid up): riveted industrial iron housing with a central brass compass bezel.
paint(caps, 0, 0, 16, 16, 'lid top', [
  '9999999999999998',
  '9R777777777777R7',
  '8765555555555567',
  '8754444444444557',
  '875433cccc334557',
  '87543cffffc34557',
  '8754cfe00fec4557',
  '8754cf0h00fc4557',
  '8754cf00h0fc4557',
  '8754cfe00fec4557',
  '87543cddddc34557',
  '875433bbbb334557',
  '8754444444444557',
  '8765555555555567',
  '8r666666666666r6',
  '7666666666666665',
]);

// Bottom cap (base down): solid industrial iron mounting plate with rivets.
paint(caps, 16, 0, 16, 16, 'base bottom', [
  '8888888888888887',
  '8R666666666666R6',
  '8655555555555556',
  '8654444444444456',
  '8654433333334456',
  '8654332222233456',
  '8654322222223456',
  '8654322222223456',
  '8654322222223456',
  '8654322222223456',
  '8654332222233456',
  '8654433333334456',
  '8654444444444456',
  '8655555555555556',
  '8r555555555555r5',
  '6555555555555554',
]);

// Inner overhang rim (base top lip & lid underside).
paint(caps, 0, 16, 16, 16, 'overhang rim', [
  '7777777777777776',
  '6555555555555555',
  '6544444444444444',
  '6543333333333344',
  '6543..........44',
  '6543..........44',
  '6543..........44',
  '6543..........44',
  '6543..........44',
  '6543..........44',
  '6543..........44',
  '6543..........44',
  '6543333333333344',
  '6544444444444444',
  '6555555555555554',
  '5444444444444443',
]);

// Side faces (east/south/west): lid, recessed ventilated body, and base with redstone groove.
paint(sides, 0, 0, 16, 16, 'side faces', [
  '9999999999999998',
  '8R777777777777R6',
  '7666666666666665',
  '.77777777777776.',
  '.76555555555565.',
  '.76422222222465.',
  '.76555555555565.',
  '.76422222222465.',
  '.76555555555565.',
  '.76422222222465.',
  '.76555555555565.',
  '.76444444444465.',
  '.65555555555554.',
  '8888888888888887',
  '8R664000000466R6',
  '6555444444445554',
]);

// Front face (north): lid header, recessed attitude/compass dial + 3 profile markers, and base with redstone groove.
paint(sides, 16, 0, 16, 16, 'front face', [
  '9999999999999998',
  '8R7777effee777R6',
  '7666666666666665',
  '.77777777777776.',
  '.76............5',
  '.76.0000ff0000.5',
  '.76.0011hf1100.5',
  '.76.02eeddee20.5',
  '.76.0011cc1100.5',
  '.76.0000bb0000.5',
  '.76.0000000000.5',
  '.76............5',
  '.65.ff..ff..ff.4',
  '8888888888888887',
  '8R664000000466R6',
  '6555444444445554',
]);

// Brass bezel strip for the front dial frame (12x8 region).
paint(sides, 0, 16, 12, 8, 'brass bezel', [
  'gggggggggggf',
  'fccddddddccf',
  'ebbbbbbbbbbe',
  'ebbbbbbbbbbe',
  'ebbbbbbbbbbe',
  'ebbbbbbbbbbe',
  'ecccccccccce',
  'dddddddddddc',
]);

const textures = [
  texture('gyro_controller_caps', 32, { source: caps }),
  texture('gyro_controller_sides', 32, { source: sides, particle: true }),
];

const fixed = (tex, u, v, w, h) => face([u, v, u + w, v + h], tex);
const top = (tex, u, v, a, b) => face([u + a[0], v + a[2], u + b[0], v + b[2]], tex);
const bottom = (tex, u, v, a, b) => face([u + a[0], v + 16 - b[2], u + b[0], v + 16 - a[2]], tex);
const sideFace = (tex, u, v, direction, a, b) => {
  const [left, right] = {
    north: [16 - b[0], 16 - a[0]],
    east: [16 - b[2], 16 - a[2]],
    south: [a[0], b[0]],
    west: [a[2], b[2]],
  }[direction];
  return face([u + left, v + 16 - b[1], u + right, v + 16 - a[1]], tex);
};

const parts = [
  cube('base', [0, 0, 0], [16, 3, 16], {
    up: top(0, 0, 16, [0, 0, 0], [16, 3, 16]),
    down: bottom(0, 16, 0, [0, 0, 0], [16, 3, 16]),
    north: sideFace(1, 16, 0, 'north', [0, 0, 0], [16, 3, 16]),
    east: sideFace(1, 0, 0, 'east', [0, 0, 0], [16, 3, 16]),
    south: sideFace(1, 0, 0, 'south', [0, 0, 0], [16, 3, 16]),
    west: sideFace(1, 0, 0, 'west', [0, 0, 0], [16, 3, 16]),
  }, 1),
  cube('body', [1, 3, 1], [15, 13, 15], {
    north: sideFace(1, 16, 0, 'north', [1, 3, 1], [15, 13, 15]),
    east: sideFace(1, 0, 0, 'east', [1, 3, 1], [15, 13, 15]),
    south: sideFace(1, 0, 0, 'south', [1, 3, 1], [15, 13, 15]),
    west: sideFace(1, 0, 0, 'west', [1, 3, 1], [15, 13, 15]),
  }, 1),
  cube('lid', [0, 13, 0], [16, 16, 16], {
    up: top(0, 0, 0, [0, 13, 0], [16, 16, 16]),
    down: bottom(0, 0, 16, [0, 13, 0], [16, 16, 16]),
    north: sideFace(1, 16, 0, 'north', [0, 13, 0], [16, 16, 16]),
    east: sideFace(1, 0, 0, 'east', [0, 13, 0], [16, 16, 16]),
    south: sideFace(1, 0, 0, 'south', [0, 13, 0], [16, 16, 16]),
    west: sideFace(1, 0, 0, 'west', [0, 13, 0], [16, 16, 16]),
  }, 1),
  cube('bezel_top', [2, 11, 0], [14, 12, 1], {
    north: fixed(1, 0, 16, 12, 1),
    up: fixed(1, 0, 16, 12, 1),
    down: fixed(1, 0, 16, 12, 1),
    east: fixed(1, 0, 16, 1, 1),
    west: fixed(1, 11, 16, 1, 1),
  }, 4),
  cube('bezel_bottom', [2, 4, 0], [14, 5, 1], {
    north: fixed(1, 0, 23, 12, 1),
    up: fixed(1, 0, 23, 12, 1),
    down: fixed(1, 0, 23, 12, 1),
    east: fixed(1, 0, 23, 1, 1),
    west: fixed(1, 11, 23, 1, 1),
  }, 4),
  cube('bezel_west', [2, 5, 0], [3, 11, 1], {
    north: fixed(1, 11, 17, 1, 6),
    east: fixed(1, 11, 17, 1, 6),
    west: fixed(1, 11, 17, 1, 6),
  }, 4),
  cube('bezel_east', [13, 5, 0], [14, 11, 1], {
    north: fixed(1, 0, 17, 1, 6),
    east: fixed(1, 0, 17, 1, 6),
    west: fixed(1, 0, 17, 1, 6),
  }, 4),
];

writeProject(target, {
  name: 'gyro_controller',
  elements: parts,
  textures,
  groups: [group('console', [8, 8, 8], parts)],
});
console.log(`Wrote gyro_controller.bbmodel: ${parts.length} cubes.`);
