// Export the browser sculpt in independent movable parts. UV.x encodes lighting,
// UV.y addresses a pigment band. Keep every mesh below the device index limit.
const fs=require('node:fs'),path=require('node:path'),zlib=require('node:zlib'),T=require('three')
const out=path.join(__dirname,'../app/src/main/assets')
const built=require('esbuild').buildSync({stdin:{contents:"export * from './dragon'; export * from './craft'",resolveDir:__dirname},nodePaths:(process.env.NODE_PATH||'').split(path.delimiter),platform:'node',format:'cjs',bundle:true,external:['three'],write:false})
const api={}
new Function('module','require',built.outputFiles[0].text)(api,require)
const {sculpt,skiff,lotus,teacup}=api.exports
const d=sculpt(),scene=new T.Group(),boat=skiff(scene),cup=teacup(scene,null),flower=new T.Group()
const open=lotus(flower)
open({x:0,y:0},0,0,1)
const bud=flower.children[0]
const chunks=[],bands=new Map()
function take(name,parent,filter=()=>true){
 parent.updateWorldMatrix(true,true)
 const origin=parent.matrixWorld.clone().invert(),v=[],indices=[]
 parent.traverse(o=>{
  if(!o.isMesh||!filter(o))return
  const xform=origin.clone().multiply(o.matrixWorld),nm=new T.Matrix3().getNormalMatrix(xform)
  const g=o.geometry,a=g.attributes,offset=v.length
  for(let i=0;i<a.position.count;i++){
   const p=new T.Vector3().fromBufferAttribute(a.position,i).applyMatrix4(xform)
   const n=new T.Vector3().fromBufferAttribute(a.normal,i).applyMatrix3(nm).normalize()
   let c=a.color?new T.Color().fromBufferAttribute(a.color,i):o.material.color.clone()
   if(!a.color&&o.material.emissive?.r>0)c=new T.Color(0xffae43)
   if(name==='cup'&&o.geometry.type==='LatheGeometry')c=new T.Color(Math.abs(p.y+51)<16&&Math.sin(Math.atan2(p.x,p.z)*18+p.y*.14)>.12?0x2b5677:0xc7d3bb)
   if(name==='petal')c=new T.Color(0xff9963)
   const lum=Math.max(.003,c.r,c.g,c.b)
   const hue=[c.r,c.g,c.b].map(q=>Math.round(7*q/lum)).join('')
   if(!bands.has(hue))bands.set(hue,bands.size)
   const light=Math.max(0,.33*n.x+.82*n.y+.53*Math.abs(n.z))
   const spec=Math.pow(Math.max(0,.17*n.x+.49*n.y+.84*Math.abs(n.z)),29)
   let intensity=lum*(.42+.83*light)+(.09+.38*lum)*spec
   if(a.color){
    // Bake a warm edge and cool fill over the carved plates, retaining
    // continuous UVs along the original moving parts and fine guard hairs.
    const grain=Math.sin(p.x*38.913+p.y*63.271+p.z*11.779)*7139.61
    const f=grain-Math.floor(grain)
    const mottling=Math.sin(.19*p.x+.16*p.y)*Math.sin(.17*p.z-.12*p.y)
    const up=n.y+.13*(f-.5), front=Math.abs(n.z)
    const back=Math.max(0,-.53*n.x+.81*up-.24*front)
    const glint=Math.pow(Math.max(0,-.44*n.x+.68*up+.585*front),26)
    const edge=Math.pow(1-Math.min(1,front),4)*Math.max(0,up+.25)
    intensity=lum*(.235+.99*light+1.56*back)*(.73+.39*f+.17*mottling)
         +(.32+.31*lum)*(.22+f)*spec+.53*glint*(.28+f)+.103*edge
    if(name==='eyes')intensity=lum*(.84+.65*light)+.09*spec
   }
   if(name==='petal')intensity=.078+.67*(1-p.x/60)+.085*Math.cos(p.z*.42)+.19*light
   else if(!a.color&&o.material.emissive?.r>0)intensity=1.42
   v.push([p.x,p.y,p.z,Math.min(.99,Math.sqrt(intensity/1.72)),bands.get(hue)])
  }
  const src=g.index?g.index.array:Array.from({length:a.position.count},(_,i)=>i)
  for(const i of src)indices.push(offset+i)
 })
 let sub=0,lookup=new Map(),points=[],faces=[]
 const flush=()=>{
  if(!faces.length)return
  chunks.push({name,sub:sub++,points,faces});lookup=new Map();points=[];faces=[]
 }
 for(let i=0;i<indices.length;i+=3){
  if(points.length>48000)flush()
  for(const j of indices.slice(i,i+3)){
   if(!lookup.has(j)){lookup.set(j,points.length);points.push(v[j])}
   faces.push(lookup.get(j))
  }
 }
 flush()
}
take('body',d.root,o=>o.parent===d.root)
take('head',d.head,o=>o.parent===d.head)
take('eyes',d.eyes);take('jaw',d.jaw);take('paw',d.paw)
take('boat',boat);take('cup',cup)
take('petal',bud.children[0].children[0])
take('leaf',bud,o=>o.parent===bud&&o.isMesh&&o.visible)
const buf=[]
function num(n){const b=Buffer.alloc(4);b.writeUInt32BE(n);return b}
buf.push(num(0x4a4e3031),num(chunks.length))
for(const {name,sub,points,faces} of chunks){
 console.log(name,sub,points.length,faces.length/3)
 buf.push(Buffer.from([0,name.length]),Buffer.from(name),num(points.length),num(faces.length))
 const b=Buffer.alloc(points.length*20+faces.length*2)
 let k=0
 for(const p of points){p[4]=(p[4]+.5)/bands.size*.5;for(const x of p){if(!Number.isFinite(x))throw Error(name);b.writeFloatBE(x,k);k+=4}}
 for(const i of faces){b.writeUInt16BE(i,k);k+=2}
 buf.push(b)
}
fs.writeFileSync(out+'/canal-mesh.dat',Buffer.concat(buf))
// Mirrored pigment ramps support either vertical texture origin.
const w=128,h=bands.size*32,raw=Buffer.alloc(h*(1+w*3)),palette=[...bands.keys()]
for(let y=0;y<h;y++){
 const rgb=palette[Math.floor(Math.min(y,h-1-y)/16)].split('').map(Number)
 for(let x=0;x<w;x++)for(let j=0;j<3;j++){
  const l=1.72*(x/127)**2
  const jade=rgb[1]>rgb[0]&&rgb[2]>2
  const gilded=jade?Math.min(1,Math.max(0,(l-.092)*3)):0
  const base=rgb[j]/7*[1,.93,.87][j]
  const v=l*(base*(1-gilded)+[1,.795,.49][j]*gilded)+Math.max(0,l-.72)*.17
  raw[y*(1+3*w)+1+x*3+j]=Math.min(255,Math.round(255*Math.pow(v,.455)))
 }
}
const chunk=(key,p)=>{const a=Buffer.concat([Buffer.from(key),p]);return Buffer.concat([num(p.length),a,num(zlib.crc32(a))])}
fs.writeFileSync(out+'/canal-pigment.png',Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([num(w),num(h),Buffer.from([8,2,0,0,0])])),chunk('IDAT',zlib.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]))
console.log('palette',w,h)
// A radial opacity falloff shared by contact, reflected light and lantern haze.
const n=128,rgba=Buffer.alloc(n*(1+4*n))
for(let y=0;y<n;y++)for(let x=0;x<n;x++){
 const i=y*(1+4*n)+1+4*x
 const r=Math.hypot((x+.5)/64-1,(y+.5)/64-1)
 rgba[i]=rgba[i+1]=rgba[i+2]=255
 rgba[i+3]=Math.round(255*Math.max(0,1-r*r)**3)
}
fs.writeFileSync(out+'/canal-soft.png',Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([num(n),num(n),Buffer.from([8,6,0,0,0])])),chunk('IDAT',zlib.deflateSync(rgba)),chunk('IEND',Buffer.alloc(0))]))
