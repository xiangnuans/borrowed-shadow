// Desktop close-up. All positions come from the Android simulation.
// Three.js uses its own lights and camera, so this is not headset footage.
import * as T from 'three'
import {GLTFLoader} from 'three/examples/jsm/loaders/GLTFLoader.js'
import rig from '../../app/src/main/assets/yuxie.glb'
import town from '../../app/src/main/assets/canal.jpg'
import gold from '../../app/src/main/assets/canal-pigment.png'
import foam from '../../app/src/main/assets/tea-ripple.png'
import soft from '../../app/src/main/assets/canal-soft.png'
import silk from '../../app/src/main/assets/koi-silk.png'
import orange from '../../app/src/main/assets/carp-0.png'
import yellow from '../../app/src/main/assets/carp-1.png'
import normal from '../../app/src/main/assets/carp-n.png'
import fins from '../../app/src/main/assets/carp-fin.png'
import spray from '../../app/src/main/assets/pond-spray.png'
import stageBytes from '../../app/src/main/assets/canal-mesh.dat'
import bytes from '../../app/src/main/assets/koi.dat'
import take from '../../evidence/river24/take.json'
const {sin,cos,PI,min,max,abs}=Math,D=PI/180
const ease=v=>{v=min(1,max(0,v));return v*v*(3-2*v)}
async function run(){
 const renderer=new T.WebGLRenderer({antialias:true,preserveDrawingBuffer:true,powerPreference:'low-power'})
 const scene=new T.Scene(),camera=new T.PerspectiveCamera(39,innerWidth/innerHeight,.01,8)
 renderer.setSize(innerWidth,innerHeight)
 document.body.append(renderer.domElement)
 const load=new T.TextureLoader()
 const maps=await Promise.all([town,gold,foam,soft,silk,orange,yellow,normal,fins,spray].map(url=>load.loadAsync(url)))
 const [lake,porcelain,waveTex,falloff,brocade,red,amber,norm,veil,lip]=maps
 for(const m of maps)if(m!==norm)m.colorSpace=T.SRGBColorSpace
 for(const m of [brocade,porcelain]){m.minFilter=T.LinearFilter;m.generateMipmaps=false}
 const add=(o,parent,x=0,y=0,z=0)=>{parent.add(o);o.position.set(x,y,z);return o}
 const group=(...a)=>add(new T.Group(),...a)
 const flat=(color,map=null)=>new T.MeshBasicMaterial({color,map,side:T.DoubleSide})
 const mesh=(parent,g,m,...p)=>add(new T.Mesh(g,m),parent,...p)
 const canal=group(scene)
 function parts(bytes){
  const buf=new DataView(bytes.buffer,bytes.byteOffset,bytes.byteLength)
  let k=4;const i32=()=>{k+=4;return buf.getUint32(k-4)},i16=()=>{k+=2;return buf.getUint16(k-2)},flt=()=>{k+=4;return buf.getFloat32(k-4)}
  const dict={},count=i32()
  for(let n=0;n<count;n++){
   const len=i16(),name=new TextDecoder().decode(bytes.subarray(k,k+len));k+=len
   const N=i32(),I=i32(),pts=[],uv=[],idx=[]
   for(let v=0;v<N;v++){pts.push(flt()*.001,flt()*.001,flt()*.001);uv.push(flt(),flt())}
   for(let v=0;v<I;v++)idx.push(i16())
   const g=new T.BufferGeometry();g.setAttribute('position',new T.Float32BufferAttribute(pts,3));g.setAttribute('uv',new T.Float32BufferAttribute(uv,2));g.setIndex(idx)
   ;(dict[name]??=[]).push(g)
  }
  return dict
 }
 const g=parts(bytes),stage=parts(stageBytes)
 const obj=(p,key,mat,...pos)=>mesh(p,g[key][0],mat,...pos)
 const luminous=flat(0xffffff,brocade), white=flat(0xfff2c2)
 const plane=new T.PlaneGeometry(2,2), ball=new T.SphereGeometry(.018,24,14)
 function glow(p,c,s,x=0,y=0,z=0,opacity=.45){
   const m=flat(c,falloff)
   Object.assign(m,{transparent:true,opacity,depthWrite:false,blending:T.AdditiveBlending})
   const o=mesh(p,plane,m,x,y,z);o.scale.setScalar(s);return o
 }
 function onWater(p,tex,color,x,y,z,sx,sz,alpha){
   let m=flat(color,tex);m.transparent=true;m.depthWrite=false;m.opacity=alpha
   const o=mesh(p,plane,m,x,y,z);o.rotation.x=-PI/2;o.scale.set(sx,sz,1);return o
 }
 const waterY=-.201
 const sky=new T.CylinderGeometry(2.75,2.75,2.32,100,1,true,-1.57,3.14)
 const bg=mesh(scene,sky,flat(0xffffff,lake),0,waterY+1.16,.94)
 bg.rotation.y=PI
 const uv=sky.attributes.uv
 for(let i=0;i<uv.count;i++)uv.setXY(i,.5+(.5-uv.getX(i))*1.87,.56+uv.getY(i)*.5)
 const river=new T.PlaneGeometry(5.6,2.64,150,160)
 const attr=river.attributes.position,waterUV=river.attributes.uv
 const surface=mesh(scene,river,flat(0xb4d6db,lake),0,waterY,-.49)
 surface.rotation.x=-PI/2
 const boat=group(canal)
 for(const part of stage.boat)mesh(boat,part,flat(0xffecd4,porcelain))
 boat.scale.setScalar(.59)
 onWater(boat,falloff,0x100c09,0,-.009,0,.2,.085,.87)
 const lilies=[[-.26,-.12],[0,.16],[.26,-.12]].map(([x,z],i)=>{
    const base=group(canal,x,-.197,z)
    onWater(base,falloff,0x0a1412,0,-.002,0,.14,.1,.98)
    for(let j=0;j<3;j++){
      let a=j*2.28+i*1.7, d=j?.057:.014
      const pad=obj(base,'pad',luminous,d*cos(a),j*.00055,d*sin(a))
      pad.rotation.y=-a+.58;pad.scale.setScalar(1.15-j*.2)
    }
    const head=group(base,0,.005,0)
    for(let j=0;j<21;j++){
      const k=Math.floor(j/7),socket=group(head)
      socket.rotation.y=j*PI*2/7+k*.45
      obj(socket,'lotus'+k,luminous).rotation.z=D*(3+17*k+3*sin(j*9))
    }
    obj(head,'pollen',luminous);obj(head,'calyx',luminous)
    mesh(head,ball,white,0,.029,0).scale.set(.48,.66,.48)
    glow(head,0xffab41,.104,0,.035,0,.82)
    onWater(base,falloff,0xff7f29,0,0,.064,.045,.14,.48)
    return head
 })
 const lights=Array.from({length:12},()=>{
    const p=group(scene)
    obj(p,'float',luminous)
    glow(p,0xff8221,.084,0,.023,.02,.29)
    onWater(p,falloff,0xff7422,0,0,.1,.046,.21,.55)
    const mat=flat(0xffba44);mat.transparent=true;mat.opacity=.56
    obj(p,'lanternglint',mat).scale.set(.73,1,1.65)
    return p
 })
 const dragon=group(scene)
 const glb=await new GLTFLoader().parseAsync(rig.buffer.slice(rig.byteOffset,rig.byteOffset+rig.byteLength),'')
 dragon.add(glb.scene)
 const mixer=new T.AnimationMixer(glb.scene)
 mixer.clipAction(glb.animations[0]).play()
 glb.scene.traverse(o=>o.frustumCulled=false)
 add(new T.HemisphereLight(0xfff2d6,0x81aebc,1.1),scene)
 add(new T.DirectionalLight(0xffdbb0,2.13),scene,1,2,2)
 add(new T.DirectionalLight(0xbef5ff,3.26),scene,-1,2,-2)
 add(new T.DirectionalLight(0x90cfe7,1.21),scene,1,1,-2)
 const fill=add(new T.PointLight(0xffae57,.08,.76),scene)
 const point=add(new T.PointLight(0xffbf64,.03,.54),scene)
 const pearl=mesh(scene,ball,new T.MeshStandardMaterial({color:0xffdc87,emissive:0xed9022,roughness:.22}))
 glow(pearl,0xff8223,.077,0,0,.012,.8)
 const coats=[red,amber].map(map=>new T.MeshStandardMaterial({map,normalMap:norm,normalScale:new T.Vector2(.78,.78),roughness:.31,metalness:.09,side:T.DoubleSide}))
 const fin=flat(0xffeee4,veil);fin.transparent=true;fin.depthWrite=false
 for(const key of ['brocade','peduncle'])g[key][0].computeVertexNormals()
 function splash(){
   const root=group(scene);root.visible=false
   const mat=flat(0xffffff,lip);mat.transparent=true;mat.depthWrite=false
   const crown=obj(root,'crown',mat)
   const a=onWater(root,waveTex,0xb4faff,0,0,0,1,1,1)
   const b=onWater(root,waveTex,0xe0fbff,0,.0001,0,1,1,1)
   const sprayMat=flat(0xc5f4ff);sprayMat.transparent=true;sprayMat.depthWrite=false
   const broken=obj(root,'spindrift',sprayMat)
   return (t,x,z,w)=>{
      root.visible=t>=0&&t<1.18&&w>0
      if(!root.visible)return
      const r=(.021+.219*t-.065*t*t)*(.63+.37*w),fade=1-ease(t/1.18)
      const p=min(1,t/.37),k=4*p*(1-p),spread=(.48+2.6*min(.37,t))*w
      root.position.set(x,waterY+.0026,z)
      crown.scale.set(spread,.001+w*k*1.54,spread);mat.opacity=k*.91
      broken.scale.set(r*16,1,r*15);sprayMat.opacity=fade*fade*w*.87
      a.scale.setScalar(r);b.scale.setScalar(r*.68);a.material.opacity=fade*w*.91;b.material.opacity=fade*w*.69*ease(t/.18)
   }
 }
 const first=splash(),second=splash()
 const drops=Array.from({length:39},(_,i)=>mesh(scene,ball,i%4===0?white:flat(0xadf4ff)))
 const fish=Array.from({length:7},(_,i)=>{
   const spine=group(scene),arch=group(spine),coat=coats[+(i%3===1)]
   obj(arch,'brocade',coat);obj(arch,'trim',luminous)
   const hip=group(arch,-.013),tail=obj(hip,'veil',fin,-.026)
   obj(hip,'peduncle',coat,.013)
   const fins=[-1,1].map(s=>{const q=obj(arch,'fin',fin,.019,-.002,s*.009);q.scale.z=s;return q})
   const m=flat(0xd0e0e3,coat.map);m.transparent=true;m.depthWrite=false
   const mirror=obj(scene,'carpReflection',m)
   const shadow=onWater(scene,falloff,0x0a1116,0,-.199,0,1,1,.8)
   const wave=splash()
   return (p,t,swim)=>{
      shadow.visible=mirror.visible=spine.visible=!!p
      if(!p){wave(-1,0,0,0);return}
      const [x,y,z,yaw,pitch,size,age,cx,cz,energy,roll,flex,stroke,lift,fan,sweep]=p
      const f=swim+i*1.7
      spine.position.set(x,y,z);spine.rotation.y=yaw*D;spine.scale.setScalar(size)
      arch.rotation.set(roll*D,0,pitch*D,'ZXY')
      hip.rotation.y=flex*D;tail.rotation.y=stroke*D;tail.rotation.z=lift*D
      fins.forEach((q,j)=>q.rotation.set(((j?1:-1)*fan+.35*roll)*D,(j?1:-1)*sweep*D,0))
      const h=(y+.201)/(y+.402+camera.position.y),w=(1-h)*size,side=cos(yaw*D)
      mirror.position.set(x*(1-h)+camera.position.x*h+.003*sin(f),-.1993,z+(camera.position.z-z)*h)
      mirror.scale.set(Math.sign(side)*(.36+.64*abs(side))*w,1,w*(camera.position.z-z)/(.201+camera.position.y)*(1-h)*(.75+.11*sin(t*5.6+i)))
      m.opacity=min(.36,.35*w)
      shadow.position.set(x,-.1989,z);shadow.scale.set(.068*size,.031*size,1);shadow.material.opacity=.79*ease((-.134-y)/.055)
      wave(age,cx,cz,energy)
   }
 })
 window.paint=i=>{
   const [[t,x,y,z,swim,age,lx,lz,bite],[ax,ay,az,scale,phase,yaw,bend],shoal,[bx,bz,bow],lit]=take.frames[i]
   const s=i/30
   const arc=ease((s-1.7)/1.15)-ease((s-5)/2.7)
   const close=1-ease((s-1.96)/.75)
   const pan=.044*sin(.62*s)-close*.125
   camera.position.set(pan,.032+.097*ease((s-4.6)/3)-.041*close,.628+.32*arc+.22*ease((s-5)/2.7)-.191*close)
   camera.lookAt(pan*.4-.04*close,-.12+.184*arc+.13*ease((s-5)/2.7)-.033*close,.01+.049*close)
   camera.fov=33+15*arc+17*ease((s-5)/2.7)
   camera.updateProjectionMatrix()
   dragon.position.set(ax,ay,az);dragon.scale.setScalar(scale)
   dragon.rotation.set(0,yaw*D,bend*D,'ZYX')
   mixer.setTime(glb.animations[0].duration*phase)
   pearl.position.set(x,y,z);pearl.scale.setScalar(bite&&i<75?1.62:1.05)
   fill.position.set(ax+.24+.055*sin(t*1.4),-.084+.016*cos(t*2.2),az+.287)
   point.position.set(x-.105,y+.116,z+.153)
   boat.position.set(bx,-.188+.002*sin(t*2.7),bz);boat.rotation.y=bow
   lilies.forEach((h,j)=>{
     const [x,z]=[[-.26,-.12],[0,.16],[.26,-.12]][j]
     const drift=(j===1?.154:.103)*ease(1-Math.hypot(x-bx,z-bz)/.189)
     h.parent.position.set(x+drift*(j===0?-1:1),-.197,z+drift*.26)
     h.rotation.y=j*74*D;h.rotation.x=.05*cos(t*2+j)
   })
   lights.forEach((p,j)=>{
     const s=((t-lit[j%3]-Math.floor(j/3)*1.22)/(19+2.1*(j%4)))%1,a=t*1.24+j*4.97
     p.position.set((j%2?1:-1)*(.045+s*(.89+.083*sin(j*5)))+.058*sin(a*.21+4*s),-.199,-1.65+1.24*s+.043*cos(a*.29))
     p.scale.setScalar(.001+(.76+.14*sin(j*12.2)+s*.38)*ease(s*10)*ease((1-s)*7))
   })
   for(let n=0;n<attr.count;n++){
     const dx=attr.getX(n),dz=1.43+attr.getY(n)
     const r=Math.max(.3,Math.hypot(dx,dz)),v=.56-.56*(2.75/r-1)/7.35
     const a=Math.atan2(dx,dz)
     const phase=sin(125*dz+t*2.6+sin(dx*15))+sin(212*dz+4*t+dx*7)*.47
     waterUV.setXY(n,.5+a/1.68+phase*.002,v+phase*.0045)
   }
   waterUV.needsUpdate=true
   first(age,lx,lz,1.18);second(age-.51,lx-.037,lz+.016,.78)
   drops.forEach((p,j)=>{
      const u=age-j%7*.18,a=j*2.39996,v=.57+.39*cos(a*3)+.19*cos(a*5),dy=u*(v-2.9*u)
      p.visible=dy>0
      if(!p.visible)return
      const d=.019+(.19+.17*sin(a*4))*u
      p.position.set(lx+d*cos(a),waterY+dy,lz+d*sin(a))
      const s=(.087+.053*sin(a*9))*ease(dy/.009)
      p.scale.set(s,s*(1+abs(v-5.8*u)),s)
   })
   fish.forEach((f,j)=>f(shoal[j],t,swim))
   renderer.render(scene,camera)
   return renderer.domElement.toDataURL('image/jpeg',.956).split(',')[1]
 }
}
run().catch(e=>window.failure=String(e))
