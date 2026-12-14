import * as T from 'three'
import {mergeGeometries} from 'three/addons/utils/BufferGeometryUtils.js'
const {cos,sin,PI,pow,abs,max}=Math, tau=2*PI,V=(...a)=>new T.Vector3(...a)
export const pearl={value:V(0,0,100)}, clock={value:0}
let seed=133
const rand=()=>((seed=seed*16807%2147483647)/2147483647)
const bend={value:V()}
const skin=new T.ShaderMaterial({
 uniforms:{pearl,clock,bend},vertexColors:true,side:T.DoubleSide,
 vertexShader:`
 varying vec3 N,P,C,L;
 attribute float hair, curl, spine;
 uniform vec3 bend;
 uniform float clock;
 void main(){
   L=position;
   vec3 p=position+spine*bend;
   p.x+=spine*(1.-spine)*12.*sin(clock*2.6);
   p.y+=spine*(1.-spine)*10.*sin(clock*2.6+1.);
   p.y-=hair*bend.y*.32;
   p.y+=curl*(6.*sin(clock*2.45+position.x*.023)+3.*cos(clock*1.3));
   p.x+=curl*7.*sin(clock*1.5+position.y*.036);
   p.z+=curl*6.*cos(clock*2.3+position.x*.03);
   p.y+=hair*(sin(position.x*.034+clock*3.7+position.z*.033)*6.+sin(clock*2.+position.x*.018)*4.);
   p.z+=hair*4.*sin(position.x*.02+clock*2.);
   N=mat3(modelMatrix)*normal;
   P=(modelMatrix*vec4(p,1.)).xyz; C=color;
   gl_Position=projectionMatrix*viewMatrix*vec4(P,1.);
 }`,
 fragmentShader:`
 varying vec3 N,P,C,L;
 uniform vec3 pearl;
 float hash(vec3 p){
   p=fract(p*.1031);
   p+=dot(p,p.yzx+33.33);
   return fract((p.x+p.y)*p.z);
 }
 float noise(vec3 p){
  vec3 f=fract(p); p=floor(p);f=f*f*(3.-2.*f);
  vec2 a=vec2(1,0);
  return mix(mix(mix(hash(p),hash(p+a.xyy),f.x),mix(hash(p+a.yxy),hash(p+a.xxy),f.x),f.y),
    mix(mix(hash(p+a.yyx),hash(p+a.xyx),f.x),mix(hash(p+a.yxx),hash(p+1.),f.x),f.y),f.z);
 }
 void main(){
   vec3 n=normalize(N); if(!gl_FrontFacing)n=-n;
   float fleck=noise(L*.45), v=noise(L*.085), micro=hash(floor(L*2.6));
   n=normalize(n+vec3(fleck-.5,v-.5,micro-.5)*vec3(.18,.12,.074));
   float rim=pow(1.-clamp(n.z,0.,1.),3.);
   vec3 key=normalize(vec3(.4,.83,.48)),back=normalize(vec3(-.5,.81,-.42));
   vec3 lamp=pearl-P;float power=1.7/(.5+dot(lamp,lamp)*.00011);
   vec3 warm=vec3(1.,.54,.215);
   vec3 tint=C*(.46+.53*v+.34*fleck+.15*micro);
   vec3 light=vec3(.35,.24,.17)+max(0.,dot(n,key))*vec3(.97,.81,.62)+
    max(0.,dot(n,back))*warm*2.5+max(0.,dot(n,normalize(lamp)))*power*warm;
   vec3 h=normalize(key+vec3(0,0,1));
   float shine=pow(max(0.,dot(n,h)),55.)*.42+pow(max(0.,dot(n,normalize(back+vec3(0,0,1)))),24.)*1.7
      +pow(max(0.,dot(n,normalize(normalize(lamp)+vec3(0,0,1)))),32.)*power;
   vec3 outC=tint*light*vec3(.91,.82,.79)+shine*(.4+fleck)*vec3(1.,.74,.43)*(.25+2.*C.r+C.g)+rim*warm*(.075+.37*max(n.y,0.));
   gl_FragColor=vec4(outC,1.);
   #include <colorspace_fragment>
 }`
})
const jade=0x34645a, dark=0x122927, blue=0x204037, ochre=0xb67c3d, brass=0x82532a, bone=0xe8b972, red=0x873317, deep=0x451a12,black=0x190c06
const sq=(x,e)=>Math.sign(x)*pow(abs(x),e)
export function sculpt(){
 const root=new T.Group(), group=(par,x=0,y=0,z=0)=>{
  const o=new T.Group();par.add(o);o.position.set(x,y,z);return o}
 const neck=group(root),head=group(neck),jaw=group(head,42,-13),eyes=group(head,75,17),paw=group(root,-31,-115,-45)
 // one indexed surface batch for each moving bone
 const buckets=new Map(),wrist=group(paw,142,-31,-76),digits=[]
 function batch(o,g,col,flex=0,tone){
  g.deleteAttribute('uv')
  const p=g.attributes.position,c=[],h=[],base=new T.Color(col)
  for(let i=0;i<p.count;i++){
   const k=tone?tone(i):1
   c.push(base.r*k,base.g*k,base.b*k)
   h.push(flex?flex(i):0)
  }
  const factor=Array.from({length:p.count},(_,i)=>{
   if(o!==root||p.getX(i)<-125||p.getZ(i)>85)return 0
   const u=Math.max(0,Math.min(1,(p.getY(i)+166)/132))
   return u*u*(3-2*u)
  })
  g.setAttribute('spine',new T.Float32BufferAttribute(factor,1))
  g.setAttribute('curl',new T.Float32BufferAttribute(Array.from({length:p.count},(_,i)=>o===root?Math.min(2,Math.max(0,-p.getX(i)/185-.32)):0),1))
  g.setAttribute('color',new T.Float32BufferAttribute(c,3));g.setAttribute('hair',new T.Float32BufferAttribute(h,1))
  if(!buckets.has(o))buckets.set(o,[])
  buckets.get(o).push(g)
 }
 function oval(o,col,x,y,z,rx,ry,rz,tilt=0,yaw=0,seg=18){
  const g=new T.SphereGeometry(1,seg,Math.ceil(seg*.7))
  g.scale(rx,ry,rz).rotateZ(tilt).rotateY(yaw).translate(x,y,z);batch(o,g,col)
 }
 function grid(o,col,len,steps,fn,flex=0,tone,loop=false){
   const ps=[],ix=[]
   for(let i=0;i<=len;i++)for(let j=0;j<=steps;j++){
     ps.push(...fn(i/len,j/steps))
     const a=i*(steps+1)+j,b=a+steps+1
     if(i<len&&j<steps)ix.push(a,a+1,b,b,a+1,b+1)
   }
   const g=new T.BufferGeometry()
   g.setAttribute('position',new T.Float32BufferAttribute(ps,3));g.setIndex(ix);g.computeVertexNormals()
   if(loop){const n=g.attributes.normal;for(let i=0;i<=len;i++){
      const a=i*(steps+1),b=a+steps
      const avg=V().fromBufferAttribute(n,a).add(V().fromBufferAttribute(n,b)).normalize()
      n.setXYZ(a,...avg);n.setXYZ(b,...avg)
   }}
   batch(o,g,col,flex?i=>flex(Math.floor(i/(steps+1))/len):null,tone?i=>tone(Math.floor(i/(steps+1))/len,(i%(steps+1))/steps):null)
 }
 // Parallel transport around each curved axial profile
 function axis(points,N){
   const path=new T.CatmullRomCurve3(points.map(a=>V(...a.slice(0,3))))
   const radius=new T.CatmullRomCurve3(points.map((a,i)=>V(i*12,a[3],a[4]??a[3])),false,'catmullrom')
   const frames=[];let front=V(0,0,1)
   for(let i=0;i<=N;i++){
    let t=i/N,cen=path.getPoint(t),T=path.getTangent(t)
    if(abs(T.dot(front))>.999)front=V(0,1,0)
    if(N===360)front=V(0,0,1);const up=front.clone().cross(T).normalize();front=T.clone().cross(up).normalize()
    const r=radius.getPoint(t), right=front
    frames.push((a,lift=0,e=1)=>cen.clone().addScaledVector(up,(max(.01,r.y)+lift)*sq(cos(a),e)).addScaledVector(right,(max(.01,r.z)+lift)*sq(sin(a),e)))
   }
   return (t,a,l=0,e=1)=>frames[Math.round(Math.min(1,max(t,0))*N)](a,l,e)
 }
 function tube(o,col,pts,n=9,m=(pts.length-1)*4,flex=false,e=1){
   const curve=axis(pts,m)
   grid(o,col,m,n,(t,a)=>curve(t,a*tau,0,e),flex?t=>t*t:null,t=>.66+.46*t,true)
   return curve
 }
 const face=tube(head,blue,[[-45,-5,0,3],[-31,0,0,38,35],[-5,3,0,53,52],[25,2,0,56,55],[56,3,0,47,50],[85,0,0,37,41],[112,-6,0,25,31],[145,-9,0,23,28],[168,-8,0,26,32],[184,-10,0,21,27],[194,-13,0,10,16],[196,-15,0,.2]],44,99,false,.78)
 // Tiled ridged lacquer lamellae over the cranium and neck
 function plates(o,curve,start,end,rows,columns,spread,cols){
   for(let i=0;i<rows;i++)for(let j=-columns;j<=columns;j++){
     const step=(end-start)/rows, u=start+step*(i+abs(j%2)*.5), angle=j*spread, hue=cols[Math.floor(rand()*cols.length)]
     const point=(t,v,edge=0)=>{
       let s=2*v-1
       return curve(u+step*(t*1.49+.47*s*s),angle+s*spread*(.55+.15*sin(t*PI)),edge+1.3+4*(1-t)*(1-.55*s*s)+1.7*sin(t*PI))
     }
     grid(o,hue,6,6,point,null,(t,v)=>.42+.84*(1-t)+.22*sin(v*PI))
     grid(o,rand()>.45?brass:ochre,1,6,(t,v)=>point(t*.046,v,.28))
   }
 }
 plates(head,face,.12,.43,5,3,.31,[jade,0x3f7060,0x426e5e,0x315649])
 plates(head,face,.49,.73,4,1,.42,[jade,blue,0x386354])
 const torso=tube(root,dark,[[-452,-219,68,.3],[-436,-272,98,12],[-375,-304,108,19],[-314,-267,123,22],[-300,-193,91,30],[-312,-131,42,37],[-261,-103,0,40],[-206,-135,-17,56],[-157,-177,5,67],[-72,-185,10,66],[-17,-143,0,55],[0,-73,0,47],[-4,-28,0,41],[0,4,0,30]],32,360)
 plates(root,torso,.046,.94,33,5,.41,[0x33594e,0x376c5d,0x2d5549,0x25493c,0x36635e])
 for(let i=0;i<22;i++){
    grid(root,i%3?ochre:brass,6,9,(t,v)=>torso(.34+(i+t*1.18+.19*cos(v*PI*2))*.026,PI+(v-.5)*1.73,2+3*sin(PI*t)),null,t=>.45+.57*sin(t*PI))
 }
 for(let i=0;i<43;i++){
   const at=.2+i*.016, p=torso(at,rand()*.38,1),q=torso(at-.052,0,16+rand()*18)
   tube(root,i%3?red:brass,[[...p,6],[...p.clone().lerp(q,.5).add(V(2,7,0)),4],[...q,.1]],6,6,true)
 }
 // Jaw with a hinged lip, teeth, tongue and chin fringe
 tube(jaw,0x734320,[[0,0,0,2],[22,-9,0,16,37],[58,-18,0,13,29],[105,-21,0,10,25],[136,-22,0,10,27],[148,-20,0,5,14],[150,-20,0,.1]],26,38)
 oval(jaw,0x591d0f,91,-11,0,56,6,24,-.06)
 for(let s of [-1,1]){
  const line=(parent,col,list,...args)=>tube(parent,col,list.map(([x,y,z,...other])=>[x,y,z*s,...other]),...args)
  line(jaw,ochre,[[20,-10,32,1],[73,-14,29,4],[125,-17,25,4],[144,-17,16,.5]])
  line(head,ochre,[[29,-16,49,.1],[75,-25,39,6],[115,-29,29,4],[165,-32,28,5],[190,-28,13,2]])
  for(let i=0;i<7;i++){
    let x=105+i*12
    line(head,bone,[[x,-27,22,4],[x+1,-35,23,3],[x-3,i===5?-51:-39,22,.1]],9,6)
  }
  for(let i=0;i<12;i++)line(jaw,i%2?brass:red,[[120+rand()*14,-26,rand()*18,3],[97+rand()*19,-40,13,3],[69+rand()*34,-45-rand()*12,rand()*23,.1]],6,9,true)
  // layered cheek fins, ridged eyelids, nostril and muzzle
  line(head,jade,[[-79,54,65,.1],[-52,26,60,12,6],[-20,18,52,19,9],[15,22,42,7]])
  for(let i=0;i<4;i++){
   line(head,i%2?jade:0x477061,[[-64+i*9,23-i*19,57,.1],[-26,5-i*13,53,8,5],[13,7-i*10,50,11,10],[39,-i*7,44,.2]])
   line(head,brass,[[-64+i*9,23-i*19,57,.1],[-26,1-i*13,58,2],[18,1-i*10,59,1],[39,-i*7,44,.1]])
  }
  oval(head,black,73,16,43*s,26,18,8,-.28,.18*s)
  oval(eyes,0xa8550e,0,0,48*s,17,14,9,-.24,.14*s)
  oval(eyes,0xf8aa27,4,-1,54*s,9,11,5,0,.12*s)
  oval(eyes,0x140b05,6,0,58*s,4.5,12,2,0,0)
  oval(eyes,0xffedc7,10,6,59*s,2.9,2.5,2.1)
  line(head,brass,[[43,17,49,.4],[61,6,54,4],[80,3,52,3],[97,10,43,1]])
  line(head,jade,[[15,-1,50,2],[42,2,51,8],[68,-3,48,7],[97,7,40,1]])
  line(head,jade,[[52,40,41,2],[81,36,43,10],[94,21,42,8],[106,8,32,1]])
  for(let i=0;i<12;i++)line(head,i%4?ochre:bone,[[10+rand()*27,52+rand()*31,48+rand()*16,.08],[45,48+i*1.3,57+rand()*5,3],[71,35+i,55+rand()*3,4],[91,21+i*.6,46,1]],7,13,true)
  line(head,jade,[[102,-8,30,3],[128,1,30,7],[153,3,30,10],[177,8,25,14],[190,-4,20,5]])
  oval(head,black,174,4,34*s,11,8,4,.5,.5*s)
  line(head,ochre,[[157,4,34,1],[170,14,35,4],[181,13,31,5],[186,1,29,3],[180,-5,33,.2]])
  line(head,ochre,[[146,-9,36,3],[115,-13,64,2.7],[68,-63,84,2],[-5,-94,114,1.6],[-84,-69,127,1],[-96,-30,119,.15]],9,47,true)
  // forked bronze antlers
  line(head,brass,[[31,33,31,15],[12,66,42,12],[-29,93,62,10],[-80,98,81,7],[-116,115,91,4],[-138,141,95,.3]],14,31)
  line(head,brass,[[-22,90,58,9],[-43,117,64,6],[-46,148,73,.1]],12,17)
  for(let i=0;i<11;i++)line(head,i%3===0?ochre:0x5e361c,[[25-i*3,50+i*3,25+i*1.5,1],[20-i*3,53+i*3,42+i*1.4,2],[10-i*3,46+i*3,52+i*1.4,.3]],7,7)
  // individual locks and fine guard hairs
  for(let i=0;i<167;i++){
   const q=rand(), y=q*112-52,x=rand()*28-4,z=21+rand()*29, l=107+rand()*111, w=(i<41?6+rand()*4:.65+rand()*1.7)
   const shade=[0x6d2112,0x912f16,0x48150b,0x9d4119,0x531909,0xb75923][Math.floor(rand()*6)]
   line(head,shade,[[x,y,z,w*.4],[x-43,y*1.15+16,z+rand()*12,w],[x-l*.5,y*1.42+17+rand()*19,z+rand()*25,w*.62],[x-l*.77,y*1.54+8+rand()*21,z+7,w*.37],[x-l,y*1.63+rand()*40,z+37*rand(),.02]],5,15,true)
  }
  const arm=s>0?root:paw, dx=s>0?0:31,dy=s>0?0:115
  const limb=(pts,c)=>line(arm,c,pts.map(([x,y,z,r])=>[x+dx,y+dy,z-(s>0?0:45),r]))
  const x=s>0?-26:111,y=s>0?-245:-146
  limb([[-55,-130,34,27],[-89,-174,69,23],[s>0?-61:12,s>0?-211:-193,100,17],[x,y,121,12]],jade)
  for(let i=0;i<4;i++){
   const k=i*.21+.1, ax=s>0?-61:12,ay=s>0?-211:-193
   const px=ax+(x-ax)*k,py=ay+(y-ay)*k
   oval(arm,i===3?brass:blue,px+dx,py+dy,s*(100+21*k-(s>0?0:45)),10,17-i,17-i,s>0?-.73:.45)
  }
  const palm=s>0?root:wrist
  const palmPart=(o,ps,c)=>{
   if(s>0)limb(ps,c)
   else tube(o,c,ps.map(([px,py,pz,r])=>[px-x,py-y,121-pz,r]))
  }
  palmPart(palm,[[x-12,y,121,12],[x,y,120,16],[x+19,y-4,123,11]],brass)
  for(let i=-1;i<=1;i++){
   const a=x+49-abs(i)*15,b=y-i*23-6,z=121+i*19
   const claw=s>0?root:group(wrist)
   if(s<0)digits.push({claw,i})
   palmPart(claw,[[x+7,y,121,8],[a-17,b+6,z,6],[a,b,z,4]],jade)
   palmPart(claw,[[a-3,b,z,5],[a+11,b-2,z+2,3],[a+13,b-20,z+1,.1]],ochre)
  }
 }
 for(const [bone,parts] of buckets){
  const mesh=new T.Mesh(mergeGeometries(parts),skin); bone.add(mesh)
  parts.forEach(g=>g.dispose())
 }
 return {root,head,jaw,eyes,paw,neck,bend,digits,wrist}
}
