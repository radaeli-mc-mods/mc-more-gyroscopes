// Mechanical export only: geometry and embedded textures come from the saved .bbmodel.
import { mkdirSync, writeFileSync } from 'node:fs';
import { exportBlockModel, NS } from '../_tools/bbtools.mjs';
export const ROTOR_DROP = 0; // GyroscopePose.rotorOffset(INLINE) is zero.
const projectUrl=new URL('inline_gyroscope.bbmodel',import.meta.url);
const assetsUrl=new URL(`../../src/main/resources/assets/${NS}/`,import.meta.url);
mkdirSync(new URL('models/block/inline_gyroscope/',assetsUrl),{recursive:true});
const isRotor=c=>c.name.startsWith('rotor_');
const base=exportBlockModel({projectUrl,assetsUrl,model:'inline_gyroscope/base',select:c=>!isRotor(c),cull:true});
const rotor=exportBlockModel({projectUrl,assetsUrl,model:'inline_gyroscope/rotor',select:isRotor,textures:'verify',shift:[0,-ROTOR_DROP,0]});
// Both flanges: renderer draws this pair twice, once for local Z and once for local X.
const strip=(y,z)=>({from:[5,y,z-.01],to:[11,y+1,z+.01],faces:Object.fromEntries(
  ['north','south'].map(side=>[side,{uv:[0,0,6,1],texture:'#strip'}]))});
writeFileSync(new URL('models/block/inline_gyroscope/indicator.json',assetsUrl),JSON.stringify({
  textures:{particle:'minecraft:block/white_concrete',strip:'minecraft:block/white_concrete'},
  elements:[strip(0,1),strip(0,15),strip(15,1),strip(15,15)],
},null,2)+'\n');
console.log(`Exported inline: base ${base.cubes} cubes, rotor ${rotor.cubes} cubes; own 32x32 textures and flange indicators.`);
