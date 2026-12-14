import * as T from 'three'
import {cup} from './river-state'
const {PI,sin,cos,max,abs,pow}=Math,tau=PI*2
const group=p=>{const g=new T.Group();p.add(g);return g}
const mat=(color,extra)=>new T.MeshStandardMaterial({color,roughness:.51,metalness:.15,...extra})
const gold=mat(0xe2a24c,{metalness:.57,roughness:.32}),wood=mat(0x472314),trim=mat(0x97381d),sand=mat(0xc18b4c)
function mesh(p,g,m,x=0,y=0,z=0){
 const o=new T.Mesh(g,m);p.add(o);o.position.set(x,y,z);return o
}
const box=(p,m,x,y,z,w,h,d)=>mesh(p,new T.BoxGeometry(w,h,d),m,x,y,z)
function ring(p,r,d,y,m){
 const a=mesh(p,new T.TorusGeometry(r,d,7,80),m,0,y,0);a.rotation.x=PI/2
}
function surface(n,m,fn){
 const g=new T.BufferGeometry(),pos=[],uv=[],idx=[]
 for(let i=0;i<=n;i++)for(let j=0;j<=m;j++){
  const s=i/n,t=j/m,a=i*(m+1)+j,b=a+m+1
  pos.push(...fn(s,t));uv.push(s,t)
  if(i<n&&j<m)idx.push(a,b,a+1,a+1,b,b+1)
 }
 g.setAttribute('position',new T.Float32BufferAttribute(pos,3))
 g.setAttribute('uv',new T.Float32BufferAttribute(uv,2))
 g.setIndex(idx);g.computeVertexNormals();return g
}
export function setLights(scene){
 scene.add(new T.HemisphereLight(0xfff1d2,0x7a4833,1.47))
 const beam=new T.DirectionalLight(0xffd497,2.65);beam.position.set(440,560,250);scene.add(beam)
 const moon=new T.DirectionalLight(0x99d6ff,2.9);moon.position.set(-350,230,-250);scene.add(moon)
}
function porcelain(){
 const tile=document.createElement('canvas');tile.width=1024;tile.height=512
 const c=tile.getContext('2d')
 c.fillStyle='#d6e1ce';c.fillRect(0,0,1024,512)
 for(let i=0;i<24000;i++){c.fillStyle=i%2?'#43645d1f':'#ffffef55';c.fillRect(i*619%1024,(i*i*53.14)%512,1.4,2)}
 c.strokeStyle='#204974'
 for(let i=0;i<14;i++){
  c.save();c.translate(73*i+36,274)
  for(let j=0;j<7;j++){
   c.rotate(tau/7);c.beginPath();c.moveTo(0,0);c.bezierCurveTo(-17,-26,-4,-36,0,-47);c.bezierCurveTo(7,-30,14,-18,0,0)
   c.fillStyle='#436b86';c.fill();c.lineWidth=2.8;c.stroke()
  }
  c.restore()
 }
 for(const y of [189,197,345,350,364,460]){
  c.fillStyle='#1c456c';c.fillRect(0,y,1024,4)
 }
 const texture=new T.CanvasTexture(tile);texture.colorSpace=T.SRGBColorSpace;return texture
}
export function teacup(scene,porcelainMap=porcelain()){
 const p=group(scene);p.position.set(cup.x,cup.y,0);p.rotation.x=.35
 const body=mat(0xffffff,{map:porcelainMap,roughness:.19,side:T.DoubleSide})
 const profile=[[0,-119],[67,-119],[66,-105],[97,-92],[126,-66],[141,-31],[148,-2],[147,2],[141,2],[134,-39],[119,-57],[0,-59]]
 mesh(p,new T.LatheGeometry(profile.map(v=>new T.Vector2(...v)),96),body)
 ring(p,146,2.4,2,gold);ring(p,66,2,-117,gold)
 const tea=mesh(p,new T.CylinderGeometry(138,135,5,96),mat(0x41200b,{metalness:.4,roughness:.13}),0,-13)
 ring(p,132,1,-10,mat(0xc17e35))
 const glint=mesh(p,new T.SphereGeometry(1,32,12),new T.MeshBasicMaterial({color:0xffe3a7}),-39,-9,-42);glint.scale.set(27,1,21)
 return p
}
export function skiff(scene){
 const boat=group(scene)
 const plane=(t,s,v=1)=>{let a=(t-.5)*2;return [a*156,5+pow(abs(a),3)*34+v*13,(s-.5)*(1-pow(abs(a),2.4))*87]}
 const double=m=>{const a=m.clone();a.side=T.DoubleSide;return a}
 mesh(boat,surface(48,5,(t,s)=>plane(t,s,.54)),double(wood))
 for(const edge of [0,1]){
  for(let j=0;j<5;j++){
   const panel=surface(40,2,(t,u)=>{
    const v=(j+u)/5,[x,y,z]=plane(t,edge,v)
    return [x*(.89+.11*v),y-13*(1-v),z*(.66+.34*v)]
   })
   mesh(boat,panel,double([wood,trim,wood,trim,gold][j]))
  }
  for(const x of [-75,-20,36]){
    box(boat,wood,x,42,(edge-.5)*66,5,63,5)
    box(boat,gold,x,41,(edge-.5)*70,1.3,60,1.3)
  }
  for(let i=0;i<16;i++){
   const x=-72+i*7
   box(boat,i%4?trim:gold,x,31,(edge-.5)*65,1.8,34,2)
  }
 }
 for(let j=0;j<24;j++){
  const x=-126+j*11
  box(boat,j%3?wood:sand,x,12+abs(x/156)**3*34,0,10,2,72*(1-abs(x/156)**2.4))
 }
 // Bamboo shelter with lacquer hoops and paper lamps.
 const arch=(t,s,r)=>[t*132-89,55+sin(s*PI)*r,cos(s*PI)*r]
 for(let j=0;j<27;j++){
  mesh(boat,surface(3,3,(t,s)=>arch(t,(j+s)/27,42)),double([wood,trim,wood,wood][j%4]))
 }
 for(let j=0;j<6;j++){
  const arc=new T.CatmullRomCurve3(Array.from({length:19},(_,k)=>new T.Vector3(...arch(j/5,k/18,44))))
  mesh(boat,new T.TubeGeometry(arc,25,2.3,6),j===0||j===5?gold:wood)
 }
 const paper=mat(0xf5521b,{emissive:0xff5910,emissiveIntensity:1.14})
 const candle=new T.PointLight(0xff842b,16000,225,2);candle.position.set(1,42,1);boat.add(candle)
 for(let side of [-1,1]){
  box(boat,wood,81,54,side*22,3,80,3)
  box(boat,gold,92,93,side*22,28,2,2)
  const lamp=mesh(boat,new T.SphereGeometry(12,20,16),paper,101,72,side*22)
  lamp.scale.y=1.25
  for(let i=-2;i<=2;i++){
    const hoop=mesh(boat,new T.TorusGeometry(12.2*Math.sqrt(1-(i/3)**2),.54,4,16),trim,101,72+5*i,side*22)
    hoop.rotation.x=PI/2
  }
  for(const y of [56,86])box(boat,gold,101,y,side*22,12,4,12)
  box(boat,trim,101,48,side*22,2,13,2)
 }
 return boat
}
export function lotus(scene){
 const g=group(scene),petals=[]
 const petal=surface(16,10,(t,s)=>{
  const w=sin(PI*t)**.69
  return [58*t,6*sin(t*PI*.85)+12*(2*s-1)**2*w+22*t**3+.61*sin(s*26)*w,(s-.5)*39*w]
 })
 const mats=[0xb65973,0xee9e84,0xffdf96].map(color=>mat(color,{side:T.DoubleSide,roughness:.65,metalness:0}))
 for(let j=0;j<3;j++)for(let i=0;i<9;i++){
  const base=group(g);base.rotation.y=i*tau/9+j*.38
  const leaf=mesh(base,petal,mats[j],0,j*5,0);leaf.scale.setScalar(1-.14*j)
  petals.push({leaf,j,i})
 }
 const pad=surface(36,5,(t,u)=>{
  const a=.44+t*5.81
  const r=43*u*(1+.04*sin(a*7))
  return [r*cos(a)-9,1+r*.078+u*2*cos(a*6),r*sin(a)]
 })
 mesh(g,pad,mat(0x266452,{side:T.DoubleSide,roughness:.37}))
 const wick=mesh(g,new T.SphereGeometry(10,14,9),mat(0xffff93,{emissive:0xff6519}),0,32);wick.scale.y=1.6
 const fill=new T.PointLight(0xff6014,0,170,2);fill.position.set(0,46,0);g.add(fill)
 return (f,t,open,size)=>{
  g.position.set(f.x,f.y+sin(2*t+f.x)*3,120-f.y)
  g.scale.setScalar(size)
  g.rotation.set(.37+.06*sin(t+f.x),t*.11+.01*f.x,.04*sin(t*2))
  wick.visible=open>.23;fill.intensity=4700*open
  mats.forEach((m,k)=>{m.emissive.setHex([0xe7250e,0xff5713,0xffbd47][k]);m.emissiveIntensity=open*(.13+.13*k)})
  for(const {leaf,j,i} of petals)leaf.rotation.z=.67+.097*j-open*(.85-.224*j)+.035*sin(i+t*2)
 }
}
