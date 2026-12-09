// First bootstrap only. The saved .bbmodel is the source of truth after this runs.
// Approved line A: open spool, 14 x 14 cross-section, 16 px along the real through-shaft.
import { existsSync } from 'node:fs';
import { texture, face, cube, group, writeProject, canvas, blit, checkMap } from '../_tools/bbtools.mjs';
const target = new URL('inline_gyroscope.bbmodel', import.meta.url);
if (existsSync(target)) throw new Error('Source already exists; refine the .bbmodel instead of bootstrapping again.');
const caps = canvas(32, 32, '3'), sides = canvas(32, 32, '3'), rotor = canvas(32, 32, 'c');
const paint = (image, name, x, y, map) => blit(image, checkMap(name, map, map[0].length, map.length), x, y);
// One composite per flange face: iron structure, riveted corners and a brass bearing lip.
paint(caps, 'outer_flange', 0, 0, [
  '99999999999998', '9R8888888888R7', '98777777777787', '987hggggggf787',
  '987g......d787', '987g......d787', '987g......d787', '987g......d787',
  '987g......d787', '987g......d787', '987fddddddc787', '98777777777787',
  '9r8888888888r7', '87777777777776',
]);
paint(caps, 'inner_flange', 16, 0, [
  '66666666666665', '67777777777765', '67555555555565', '67588888887565',
  '6758......6565', '6758......6565', '6758......6565', '6758......6565',
  '6758......6565', '6758......6565', '67576666665565', '67555555555565',
  '66555555555555', '54444444444443',
]);
// The two outer-end strips are mirrored in length, not on a floating full-block plane.
paint(sides, 'lower_flange_edge', 0, 0, ['9R8888888888R7', '65110000001143']);
paint(sides, 'upper_flange_edge', 0, 2, ['95110000001147', '6r5555555555r4']);
paint(sides, 'bore', 16, 0, ['111111', '000000']);
paint(sides, 'rail_outer', 0, 5, ['97','R6','76','75','R6','76','75','R6','76','75','R6','43']);
paint(sides, 'rail_inner', 2, 5, ['76','r5','65','64','r5','65','64','r5','65','64','r5','32']);
// Heavy brass flywheel (2026-12-09 revamp): a 4 px tall stepped rim closed into an octagon by four brass
// counterweights, 2 px tall spokes and an iron hub with brass bushing faces. The hub is wider than the 4 px Create
// shaft, so its sides cannot z-fight with the shaft.
paint(rotor, 'rim_top', 0, 0, [
  '..hbbffg..', '.ge....dc.', 'he......ed', 'g........c', 'g........c',
  'g........c', 'g........c', 'fe......dc', '.dd....cc.', '..dccccb..',
]);
paint(rotor, 'rim_bottom', 10, 0, [
  '..bbbbbb..', '.bc....cb.', 'bc......cb', 'b........b', 'b........b',
  'b........b', 'b........b', 'bc......cb', '.bc....cb.', '..bbbbbb..',
]);
paint(rotor, 'rim_outer', 0, 10, ['effffffffe','dffffffffd','ceeeeeeeec','bccccccccb']);
paint(rotor, 'rim_mark', 0, 14, ['effbbffffe','dffbbffffd','ceebbeeeec','bccbbccccb']);
paint(rotor, 'rim_inner', 10, 10, ['dddddddd','cccccccc','cccccccc','bbbbbbbb']);
paint(rotor, 'weight_side', 18, 10, ['f','e','d','b']);
paint(rotor, 'spoke_top', 20, 0, ['fe','ed']);
paint(rotor, 'spoke_bottom', 22, 0, ['cb','cb']);
paint(rotor, 'spoke_edge', 20, 2, ['d','b']);
paint(rotor, 'hub_top', 24, 0, ['hggggf','g8998d','g9887d','g9877c','g8776c','fdddcb']);
paint(rotor, 'hub_bottom', 24, 6, ['dccccb','c3443b','c4554b','c4554b','c3443b','bbbbbb']);
paint(rotor, 'hub_edge', 20, 12, ['gffffe','899997','766665','dccccb']);
const textures = [texture('inline_gyroscope_caps', 32, {source:caps,particle:true}),
  texture('inline_gyroscope_sides', 32, {source:sides}), texture('inline_gyroscope_rotor', 32, {source:rotor})];
const fixed = (tex,u,v,w,h) => face([u,v,u+w,v+h],tex);
const top = (tex,u,v,x,z,a,b) => face([u+a[0]-x,v+a[2]-z,u+b[0]-x,v+b[2]-z],tex);
const bottom = (tex,u,v,x,z,a,b) => face([u+a[0]-x,v+z-b[2],u+b[0]-x,v+z-a[2]],tex);
const side = (tex,u,v,lo,hi,y,s,a,b) => {
  const [l,r] = {north:[hi-b[0],hi-a[0]],south:[a[0]-lo,b[0]-lo],east:[hi-b[2],hi-a[2]],west:[a[2]-lo,b[2]-lo]}[s];
  return face([u+l,v+y-b[1],u+r,v+y-a[1]],tex);
};
const frame=[];
// Eight tiles per flange; contact faces between tiles are disabled.
const tiles = [
  ['nw',[1,1],[5,5],['north','west']], ['n',[5,1],[11,5],['north','south']],
  ['ne',[11,1],[15,5],['north','east']], ['w',[1,5],[5,11],['west','east']],
  ['e',[11,5],[15,11],['east','west']], ['sw',[1,11],[5,15],['south','west']],
  ['s',[5,11],[11,15],['south','north']], ['se',[11,11],[15,15],['south','east']],
];
for(const y of [0,14]) for(const [name,lo,hi,visible] of tiles) {
  const a=[lo[0],y,lo[1]], b=[hi[0],y+2,hi[1]], lower=y===0;
  const faces={up:top(0,lower?16:0,0,1,1,a,b), down:bottom(0,lower?0:16,0,1,15,a,b)};
  for(const s of visible) {
    const bore=(name==='n'&&s==='south')||(name==='s'&&s==='north')||(name==='w'&&s==='east')||(name==='e'&&s==='west');
    faces[s]=bore?side(1,16,0,5,11,y+2,s,a,b):side(1,0,lower?0:2,1,15,y+2,s,a,b);
  }
  frame.push(cube(`flange_${lower?'lower':'upper'}_${name}`,a,b,faces,1));
}
for(const [name,x] of [['west',1],['east',13]]) frame.push(cube(`rail_${name}`,[x,2,1],[x+2,14,3],{
  north:fixed(1,0,5,2,12),south:fixed(1,2,5,2,12),
  west:fixed(1,name==='west'?0:2,5,2,12),east:fixed(1,name==='east'?0:2,5,2,12),
},3));
const rim=(name,a,b,outer,inner)=>cube(name,a,b,{
  up:top(2,0,0,3,3,a,b),down:bottom(2,10,0,3,13,a,b),
  ...Object.fromEntries(outer.map(s=>[s,side(2,0,s==='north'?14:10,3,13,10,s,a,b)])),
  ...Object.fromEntries(inner.map(s=>[s,side(2,10,10,4,12,10,s,a,b)])),
},4);
// Counterweights close each 2 px chamfer step diagonally; every face of the 1x1 column is exposed.
const weight=(name,a,b)=>cube(name,a,b,{
  up:top(2,0,0,3,3,a,b),down:bottom(2,10,0,3,13,a,b),
  ...Object.fromEntries(['north','south','east','west'].map(s=>[s,fixed(2,18,10,1,4)])),
},4);
const spoke=(name,a,b,along)=>cube(name,a,b,{
  up:fixed(2,20,0,...(along==='x'?[1,2]:[2,1])),down:fixed(2,22,0,...(along==='x'?[1,2]:[2,1])),
  ...Object.fromEntries((along==='x'?['north','south']:['west','east']).map(s=>[s,fixed(2,20,2,1,2)])),
},4);
// At rest, source and exported partial share centre (8,8,8); no rotor drop or item-only offset.
const rotors=[
  rim('rotor_rim_north',[5,6,3],[11,10,4],['north','west','east'],['south']),
  rim('rotor_rim_south',[5,6,12],[11,10,13],['south','west','east'],['north']),
  rim('rotor_rim_west',[3,6,5],[4,10,11],['west','north','south'],['east']),
  rim('rotor_rim_east',[12,6,5],[13,10,11],['east','north','south'],['west']),
  weight('rotor_weight_nw',[4,6,4],[5,10,5]),
  weight('rotor_weight_ne',[11,6,4],[12,10,5]),
  weight('rotor_weight_sw',[4,6,11],[5,10,12]),
  weight('rotor_weight_se',[11,6,11],[12,10,12]),
  spoke('rotor_spoke_west',[4,7,7],[5,9,9],'x'),
  spoke('rotor_spoke_east',[11,7,7],[12,9,9],'x'),
  spoke('rotor_spoke_north',[7,7,4],[9,9,5],'z'),
  spoke('rotor_spoke_south',[7,7,11],[9,9,12],'z'),
  cube('rotor_hub',[5,6,5],[11,10,11],{up:fixed(2,24,0,6,6),down:fixed(2,24,6,6,6),
    ...Object.fromEntries(['north','east','south','west'].map(s=>[s,fixed(2,20,12,6,4)]))},5),
];
writeProject(target,{name:'inline_gyroscope',elements:[...frame,...rotors],textures,
  groups:[group('frame',[8,0,8],frame),group('rotor',[8,8,8],rotors)]});
console.log(`Wrote inline_gyroscope.bbmodel: ${frame.length} fixed and ${rotors.length} rotor cubes.`);
