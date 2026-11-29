// Review renders only. Create's real shafts/textures are read from ignored reference/.
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { modelQuads, cubeQuads, render, toPng } from '../_tools/render-scene.mjs';
const root=new URL('./',import.meta.url), out=new URL('previews/',root);
mkdirSync(out,{recursive:true});
const reference=name=>JSON.parse(readFileSync(new URL(`../../reference/create-models/${name}.json`,root),'utf8'));
const states=JSON.parse(readFileSync(new URL('../../src/main/resources/assets/create_more_gyroscopes/blockstates/inline_gyroscope.json',root),'utf8')).variants;
const rotate=(p,axis,degrees)=>{
  const r=degrees*Math.PI/180,c=Math.cos(r),s=Math.sin(r),[x,y,z]=p.map(v=>v-.5);
  return (axis==='x'?[x,y*c-z*s,y*s+z*c]:axis==='y'?[x*c+z*s,y,-x*s+z*c]:[x*c-y*s,x*s+y*c,z]).map(v=>v+.5);
};
const transform=(quads,fn)=>quads.map(q=>({...q,corners:q.corners.map(fn)}));
const tint={width:1,height:1,data:new Uint8ClampedArray([86,0,1,255])};
const inline=({axis='z',spin=0,connected=false}={})=>{
  const state=states[`axis=${axis}`];
  const orient=p=>axis==='y'?p:rotate(p,axis==='x'?'z':'x',axis==='x'?-90:90);
  const frame=modelQuads({model:'inline_gyroscope/base',x:state.x,y:state.y});
  const strips=modelQuads({model:'inline_gyroscope/indicator',lookup:()=>tint});
  const rotor=transform(modelQuads({model:'inline_gyroscope/rotor'}),p=>orient(rotate(p,'y',spin)));
  const shafts=[...modelQuads({json:reference('shaft_half'),x:-90}),...modelQuads({json:reference('shaft_half'),x:90})];
  const external=connected?[-1,1].flatMap(y=>modelQuads({json:reference('shaft'),at:[0,y,0]})):[];
  return [...frame,...transform([...strips,...transform(strips,p=>rotate(p,'y',90))],orient),...rotor,
    ...transform([...shafts,...external],p=>orient(rotate(p,'y',spin)))];
};
const save=(name,quads,view={})=>{
  writeFileSync(new URL(name,out),toPng(render(quads,{yaw:225,pitch:30,scale:320,...view})));
  console.log(`Wrote inline_gyroscope/previews/${name}`);
};
save('inline.png',inline());
save('inline-spinning.png',inline({spin:35}));
save('inline-connected.png',inline({connected:true,spin:20}),{scale:200});
save('inline-low.png',inline({connected:true}),{pitch:8,scale:200});
save('inline-top.png',inline(),{pitch:70});
save('inline-below.png',inline(),{pitch:-35});
save('inline-socket.png',inline({axis:'y'}),{pitch:-55});
for(const axis of ['x','y','z']) save(`inline-axis-${axis}.png`,inline({axis,spin:25}));
save('inline-beside-industrial-iron.png',[
  ...cubeQuads([-1.25,0,0],'create:block/industrial_iron_block'),...inline(),
],{scale:192});
