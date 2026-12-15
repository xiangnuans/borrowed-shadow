import * as T from 'three'
import {GLTFLoader} from 'three/examples/jsm/loaders/GLTFLoader.js'
import data from '../../app/src/main/assets/yuxie.glb'
import silk from '../../app/src/main/assets/studio.jpg'
import river from '../../app/src/main/assets/canal.jpg'
import glaze from '../../app/src/main/assets/canal-pigment.png'
import silkGold from '../../app/src/main/assets/kingfisher.png'
import foam from '../../app/src/main/assets/tea-ripple.png'
import soft from '../../app/src/main/assets/canal-soft.png'
import stageData from '../../app/src/main/assets/canal-mesh.dat'
import wingData from '../../app/src/main/assets/butterfly.dat'
import escape from '../../evidence/spark/dodge.json'
import stolen from '../../evidence/spark/steal.json'
const {sin,cos,PI,min,max}=Math,D=PI/180
const smooth=u=>{u=max(0,min(1,u));return u*u*(3-2*u)}
async function run(){
 const renderer=new T.WebGLRenderer({antialias:true,preserveDrawingBuffer:true,powerPreference:'low-power'})
 const scene=new T.Scene(),camera=new T.PerspectiveCamera(49,1,.025,6)
 camera.position.set(0,.047,.94)
 renderer.setSize(innerWidth,innerHeight)
 document.body.append(renderer.domElement)
 const load=new T.TextureLoader()
 const [paper,lake,porcelain,leaf,falloff,waveTex]=await Promise.all([silk,river,glaze,silkGold,soft,foam].map(url=>load.loadAsync(url)))
 for(const m of [paper,lake,porcelain,leaf])m.colorSpace=T.SRGBColorSpace
 for(const m of [leaf,porcelain]){m.minFilter=T.LinearFilter;m.generateMipmaps=false}
 const add=(o,parent,x=0,y=0,z=0)=>{parent.add(o);o.position.set(x,y,z);return o}
 const group=(...a)=>add(new T.Group(),...a)
 const flat=(color,map=null)=>new T.MeshBasicMaterial({color,map,side:T.DoubleSide})
 const mesh=(parent,g,m,...p)=>add(new T.Mesh(g,m),parent,...p)
 const room=group(scene),canal=group(scene)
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
 const stage=parts(stageData),butterfly=parts(wingData)
 function obj(p,gs,mat,...pos){const o=group(p,...pos);for(const g of gs)mesh(o,g,mat);return o}
 function cloth(parent,map,water,section=0){
  const vtx=[],uv=[],idx=[]
  for(let j=0;j<=42;j++){
   const edge=water?.44:.69,v=j<18?j/18*edge:edge+(j-18)/24*(1-edge)
   const w=max(0,(v-edge)/(1-edge)),back=water?2.75:2.44,dist=back/(1+(water?7.35:6.32)*w)
   const el=!water?max(0,1-v/edge)*.893:j===0?.879:v<.125?.642-.923*(v-.048):max(0,.571*(edge-v)/(edge-.125))
   for(let i=0;i<=80;i++){
    const u=i/80,rim=max(0,(Math.abs(u-.5)-.435)/.065),a=(u-.5)*(water?1.68:1.53)+Math.sign(u-.5)*.52*rim*rim
    // Fit the same moon and bridge within the fixed square desktop viewport.
    const elevation=water ? (j===0?.84:v<.125 ? .428-.91*(v-.081) : .388*max(0,(edge-v)/(edge-.125))) : el
    vtx.push(dist*sin(a),(water?-.201:-.209)+back*elevation,.94-dist*cos(a));uv.push(u,1-v)
    if(i<80&&j<42&&(!section||section===1&&j<18&&i<40||section===2&&j<18&&i>=40||section===3&&j>=18)){let n=j*81+i;idx.push(n,n+81,n+1,n+1,n+81,n+82)}
   }
  }
  const g=new T.BufferGeometry();g.setAttribute('position',new T.Float32BufferAttribute(vtx,3));g.setAttribute('uv',new T.Float32BufferAttribute(uv,2));g.setIndex(idx)
  return mesh(parent,g,flat(0xffffff,map))
 }
 const backdrop=cloth(room,paper,false,1),other=cloth(room,paper,false,2),deck=cloth(room,paper,false,3)
 const water=cloth(canal,lake,true)
 deck.material.transparent=true;deck.material.depthWrite=false
 const shadows=[]
 const scarlet=flat(0x241008),amber=flat(0xffb238),lamp=flat(0xffec93),enamel=flat(0xffffff,porcelain)
 const ball=new T.SphereGeometry(.018,24,16),ring=new T.TorusGeometry(.0354,.00065,6,56)
 function glow(p,c,strength,size,x=0,y=0,z=0){
  const m=new T.MeshBasicMaterial({map:falloff,transparent:true,depthWrite:false,color:c,opacity:strength,side:T.DoubleSide,blending:c?T.AdditiveBlending:T.NormalBlending})
  const o=mesh(p,new T.PlaneGeometry(2,2),m,x,y,z);o.scale.setScalar(size);return o
 }
 const shadow=obj(room,stage.head,scarlet),jaw=obj(shadow,stage.jaw,scarlet,.042,-.013,0)
 obj(shadow,stage.body,scarlet).rotation.z=-27*D
 const iris=mesh(shadow,ball,amber,.074,.016,.096)
 const cup=obj(room,stage.cup,enamel,.232,-.135,0);cup.scale.setScalar(.62)
 for(const [i,y] of [-.037,-.041,-.099].entries()){
  const border=mesh(cup,ring,flat(0x254667),0,y,0);border.scale.setScalar(i<2?3.74:2.51);border.rotation.x=PI/2
 }
 for(const [x,z,a,b] of [[.23,.004,.142,.116],[-.272,-.06,.33,.19],[0,0,.08,.068]]){
  const sm=glow(room,0,.79,1,x,-.207,z);sm.scale.set(a,b,1);sm.rotation.x=-PI/2;shadows.push(sm)
 }
 const pearl=mesh(scene,ball,lamp),halo=mesh(pearl,ring,amber),fil=mesh(pearl,ring,flat(0xb57733))
 halo.scale.setScalar(.76);fil.scale.setScalar(.63)
 glow(pearl,0xffab34,.83,.08)
 const glint=glow(room,0xff9c42,.57,1);glint.rotation.x=-PI/2
 const rt=group(room),disk=new T.CircleGeometry(1,80),uv=disk.attributes.uv
 for(let i=0;i<uv.count;i++)uv.setXY(i,.5+(uv.getX(i)-.5)*.068,.951+(uv.getY(i)-.5)*.094)
 const portal=mesh(rt,disk,flat(0xffffff,lake))
 const ripples=Array.from({length:4},(_,i)=>{
  const m=flat(i?0xb7eaff:0xffdc94,waveTex);m.transparent=true;m.depthWrite=false
  return mesh(room,new T.PlaneGeometry(2,2),m)
 })
 const shimmer=glow(room,0xffb328,.6,1);shimmer.rotation.x=-PI/2
 const lilies=[]
 const skiff=obj(canal,stage.boat,enamel,0,-.18,.06)
 for(const [x,z] of [[-.26,-.12],[0,.16],[.26,-.12]]){
  let flower=group(canal,x,-.19,z);lilies.push(flower)
  for(let i=0;i<16;i++){
   const pivot=group(flower);pivot.rotation.y=i*PI/4+(i>7?.393:0)
   const petal=obj(pivot,stage.petal,flat(0xe7a6b2,porcelain));petal.scale.setScalar(i<8?.89:.66);petal.rotation.z=.73
  }
 }
 const actor=group(room)
 const glb=await new GLTFLoader().parseAsync(data.buffer.slice(data.byteOffset,data.byteOffset+data.byteLength),'')
 actor.add(glb.scene)
 const mix=new T.AnimationMixer(glb.scene)
 const track=mix.clipAction(glb.animations[0]);track.play()
 glb.scene.traverse(o=>{if(o.isMesh)o.frustumCulled=false})
 add(new T.HemisphereLight(0xffedd1,0xaf643a,.89),scene)
 add(new T.DirectionalLight(0xffdfb9,2.15),scene,1,2,2)
 add(new T.DirectionalLight(0xb9ddda,.91),scene,-2,1,1)
 add(new T.DirectionalLight(0xffba79,3.41),scene,.4,1,-2)
 const point=add(new T.PointLight(0xffb052,.026,.64),scene)
 const wings=Array.from({length:11},()=>{
  const pivot=group(room),mat=flat(0xffffff,leaf)
  const l=obj(pivot,butterfly.foil,mat),r=obj(pivot,butterfly.foil,mat)
  obj(pivot,butterfly.husk,mat);l.scale.x=-1
  const aura=glow(pivot,0xffb449,.4,.088,0,0,-.01)
  return {pivot,l,r}
 })
 const dust=Array.from({length:31},(_,i)=>mesh(room,ball,i%3===0?amber:lamp))
 const flash=glow(room,0xffb449,.78,1)
 const label=document.getElementById('guide')
 window.paint=(route,index)=>{
  const [act,hint,[t,age,x,y,z,q,pose,pitch,yaw,bloom,miss,bx,by,fx,fy,fz,ax,ay,az,tilt,turn,size3d,grip,shadeX,shadeZ,toeX,toeZ],swarm,tide]=(route==='steal'?stolen:escape).frames[index]
  const cross=act==='CROSS',st=act==='STOLEN',tea=act==='TEA',on=act==='TEASE'
  room.visible=act!=='BOAT';canal.visible=cross||!room.visible
  label.textContent=hint
  actor.position.set(ax,ay,az)
  actor.rotation.set(0,turn*D,tilt*D,'ZYX')
  actor.scale.setScalar(size3d);mix.setTime(pose)
  shadows[1].position.set(shadeX,-.207,shadeZ)
  shadows[2].position.set(toeX,-.206,toeZ)
  shadows[2].scale.set(.001+.079*grip,.001+.068*grip,1)
  const strike=act==='POUNCE'?smooth(age/.5):st?1-smooth(age/.6):on?1-smooth(miss/.48):0
  const retreat=tea?smooth(age/.72):cross?(route==="dodge"?.17+.83*smooth(age/.6):1):bloom<50&&on?.17*smooth(bloom):0
  shadow.position.set((st?1.61*x-.405:-.41+.079*cos(t))-retreat*2.5,st?1.61*y+.148:.588-.438*strike,-.6)
  shadow.scale.set(2.39,2.39,.049);shadow.rotation.z=(-16+3*sin(2*t)-8*strike)*D
  iris.scale.set(.67,t%4<.14?.03:.26+.19*strike,.7)
  jaw.rotation.z=(-9-20*q-17*strike)*D
  pearl.position.set(x,y,z);point.position.set(x,y,z+.082)
  halo.rotation.set(PI/2-t*29*D,t*53*D,0);fil.rotation.set(PI/2+t*49*D,t*32*D,0)
  glint.position.set(x,-.205,z);glint.scale.setScalar(.13+.24*y)
  const blackout=bloom<50?smooth(bloom/.26)*(1-.63*smooth((bloom-1.68)/1.1)):0
  backdrop.material.color.setRGB(.87-.787*blackout,.84-.672*blackout,.86-.444*blackout)
  const [moon,spill,flood,reveal,sink,sprout,sail,pads,sx,sy,sz,heading,size,pearlScale,level]=tide
  backdrop.position.x=-1.71*reveal;other.position.x=-backdrop.position.x
  backdrop.position.z=other.position.z=.63*reveal
  backdrop.scale.x=other.scale.x=1-.72*reveal
  other.material.color.copy(backdrop.material.color)
  deck.material.color.setRGB(.87-.79*flood,.84-.49*flood,.86-.24*flood);deck.material.opacity=1-flood
  water.position.y=level
  cup.position.y=-.135-.116*sink;cup.scale.setScalar(.62*(1-.83*sink))
  shadows.forEach((sm,i)=>sm.position.y=-.207-(i===0?.2*sink:cross?.22*smooth(age/.58):0))
  rt.visible=cross;rt.position.set(.232,cup.position.y+.009,0);rt.rotation.x=-PI/2
  const radius=.082*moon*(1-sink)
  rt.scale.setScalar(max(.0001,radius))
  shimmer.visible=cross;shimmer.position.set(.232,cup.position.y+.012,0);shimmer.scale.setScalar(.001+radius*1.74)
  pearl.scale.setScalar(pearlScale)
  ripples.forEach((o,i)=>{
   const u=(age-.31-i*.266)/1.74
   o.visible=cross&&u>=0&&u<1
   o.position.set(.232,-.124-.079*smooth((u-.13)/.09)+.009*flood,0)
   o.material.opacity=(1-smooth((u-.28)/.68))*.94
   o.rotation.set(-PI/2,(83*i+age*6)*D,0,'YXZ')
   o.scale.setScalar(.018+.079*smooth(u/.16)+.81*smooth((u-.15)/.85))
  })
  skiff.position.set(sx,sy+.002*sin(t*2.7),sz);skiff.scale.setScalar(max(.0001,size))
  skiff.rotation.set(2*D*sin(t*3),heading*D,1.5*D*sin(t*2))
  lilies.forEach(o=>o.scale.setScalar(max(.0001,pads)))
  wings.forEach(({pivot,l,r},i)=>{
   const p=swarm[i];pivot.visible=!!p
   if(!p)return
   pivot.position.set(...p.slice(0,3));pivot.scale.setScalar(p[4])
   pivot.rotation.set((-14+12*cos(6*bloom+i))*D,24*sin(5*bloom+i)*D,p[3]*D)
   l.rotation.y=(34+32*sin(20*bloom+i*1.85))*D;r.rotation.y=-l.rotation.y
  })
  flash.visible=bloom<.45;flash.position.set(bx,by,.123)
  flash.scale.setScalar(.001+.198*max(0,sin(PI*min(1,bloom/.45))))
  dust.forEach((d,i)=>{
   d.visible=bloom<50
   if(!d.visible)return
   const u=(bloom*.72+i*.031)%1,a=i*2.4,k=smooth(bloom/1.45),jet=min(1,bloom/.91)
   const x0=bx+(.218+.282*cos(a))*jet,y0=by+(.28+.27*sin(a))*jet-.171*jet*jet
   d.position.set(x0+(fx+.268*cos(a+u*4)*u-x0)*k,y0+(fy+.22*u+.063*sin(a+bloom*3)-y0)*k,.146+.132*cos(a+u*3))
   d.scale.setScalar(.001+(.081+.097*Math.abs(cos(a)))*(1-k+k*sin(PI*u))*(cross?1-smooth(age/.58):1))
  })
  // Optional detail rehearsal with the same geometry, timing and light rig.
  // The in-game camera stays fixed.
  if(route==='portrait'){
   const sweep=smooth(t/5.8)
   const target=new T.Vector3(ax-.015,ay+.006,az+.047)
   const angle=.05+.55*sweep
   const distance=.553+.10*sweep
   camera.position.set(target.x+distance*sin(angle),target.y+.041+.045*sweep,target.z+distance*cos(angle))
   camera.aspect=innerWidth/innerHeight
   camera.fov=33
   camera.lookAt(target)
   camera.updateProjectionMatrix()
  }
  renderer.render(scene,camera)
  return route==='portrait'?'':hint
 }
 window.paint('dodge',0)
}
run().catch(e=>{console.error(e);window.failure=String(e)})
