import * as T from 'three'
import {waterway} from './canal'
import canal from './art/canal.jpg'
import studio from './art/studio.jpg'
import palm from './art/palm.webp'
import {sculpt,pearl,clock} from './dragon'
const {cos,sin,atan2,hypot,PI,min,max,exp}=Math, tau=2*PI
const clamp=(x,l=0,r=1)=>max(l,min(r,x)),mix=(a,b,t)=>a+(b-a)*t,smooth=x=>clamp(x)**2*(3-2*clamp(x))
const $=s=>document.querySelector(s),stage=$('main'),hint=$('p')
const manual=location.search.includes('verify')
const renderer=new T.WebGLRenderer({canvas:$('#gl'),alpha:true,antialias:true,preserveDrawingBuffer:manual})
const camera=new T.OrthographicCamera(-800,800,450,-450,.1,4000);camera.position.z=1500
const scene=new T.Scene(),shadeScene=new T.Scene()
const dragon=sculpt(),{head,root,eyes,paw,jaw,neck}=dragon
scene.add(root)
const shade=head.clone(),shadeJaw=shade.children[0]
shadeScene.add(shade);shadeScene.overrideMaterial=new T.MeshBasicMaterial({color:0x120704,side:T.DoubleSide})
const room=$('#room').getContext('2d'),fx=$('#fx').getContext('2d')
const mask=document.createElement('canvas').getContext('2d')
mask.canvas.width=800;mask.canvas.height=450
function resize(){
 const w=manual?1280:clamp(Math.round(stage.clientWidth*devicePixelRatio/16)*16,768,1920)
 renderer.setSize(w,w*9/16,false)
 for(const ctx of [room,fx]){
  ctx.canvas.width=w;ctx.canvas.height=w*9/16;ctx.setTransform(w/1600,0,0,w/1600,w/2,w*9/32)
 }
}
resize();onresize=resize
const imgs=[studio,palm,canal].map(src=>{const i=new Image();i.src=src;return i})
const river=waterway({scene,renderer,camera,room,fx,halo,gem,dragon,images:imgs})
function halo(ctx,x,y,w,h,color,edge='rgba(0,0,0,0)'){
 ctx.save();ctx.translate(x,-y);ctx.scale(w,h)
 const g=ctx.createRadialGradient(0,0,0,0,0,1)
 g.addColorStop(0,color);g.addColorStop(1,edge);ctx.fillStyle=g;ctx.fillRect(-1,-1,2,2);ctx.restore()
}
function gem(x,y,r){
 fx.save();fx.globalCompositeOperation='lighter'
 halo(fx,x,y,r*3.9,r*3.9,'#ff991392');halo(fx,x,y,r*2,r*2,'#ffbf338c')
 fx.restore();fx.save();fx.translate(x,-y)
 const fill=fx.createRadialGradient(-r*.36,-r*.42,1,0,0,r)
 for(const [s,c] of [[0,'#fffdd1'],[.25,'#ffd059'],[.55,'#f3920a'],[.82,'#ffb623'],[.98,'#fffdaf']])fill.addColorStop(s,c)
 fx.fillStyle=fill;fx.beginPath();fx.arc(0,0,r,0,tau);fx.fill()
 fx.globalCompositeOperation='lighter'
 for(let i=1;i<42;i++)halo(fx,cos(i*1.31+clock.value)*r*(i%7)/8,sin(i*1.31+clock.value)*r*(i%7)/8,.7+(i%4),.7+(i%4),'#fffba4a7')
 halo(fx,0,-r*.6,1.1*r,.62*r,'#ffea57cf')
 fx.restore()
}
import {game} from './game'
import {play,unlock,mixTape} from './sound'
const events=[]
let elapsed=0
const {s,step,aim,down,up,caption}=game(name=>manual?events.push([elapsed,name]):play(name))
function handShadow(ctx,x,y,g){
 ctx.save();ctx.translate(x,-y);ctx.scale(1.06,1.06);ctx.fillStyle='#251208'
 ctx.beginPath()
 ctx.moveTo(650,440);ctx.lineTo(196,159);ctx.bezierCurveTo(143,131,111,158,67,109)
 ctx.quadraticCurveTo(47,88,7,74-g*63)
 ctx.bezierCurveTo(-19,65-g*63,-12,40-g*63,13,45-g*63)
 ctx.quadraticCurveTo(61,64-g*45,90,65-g*36)
 ctx.bezierCurveTo(88,45,72,-31+g*25,51,-38+g*25)
 ctx.lineTo(7,-39+g*25)
 ctx.bezierCurveTo(-16,-40+g*25,-19,-60+g*25,1,-66+g*25)
 ctx.quadraticCurveTo(72,-95+g*25,113,-63+g*25)
 ctx.bezierCurveTo(154,-65,166,-47,171,-32);ctx.bezierCurveTo(207,-34,221,-5,216,16)
 ctx.quadraticCurveTo(242,33,246,89);ctx.lineTo(750,310);ctx.fill();ctx.restore()
}
function shadow(){
 const {bite,gap,tip,mode}=s
 const tilt=.08-.47*clamp((230-bite.y)/248)
 const size=1.46+.11*s.focus+.14*sin(s.t*1.4)
 shade.scale.setScalar(size);shade.rotation.set(.09,-.08,tilt)
 // Pin the projected jaws to the simulation's bite point.
 shade.position.set(bite.x-size*(174*cos(tilt)+(33+gap*52)*sin(tilt)),bite.y-size*(174*sin(tilt)-(33+gap*52)*cos(tilt)),0)
 shadeJaw.rotation.z=-gap
 renderer.render(shadeScene,camera)
 mask.clearRect(0,0,800,450);mask.drawImage(renderer.domElement,0,0,800,450)
 mask.save();mask.translate(400,225);mask.scale(.5,.5)
 mask.save()
 mask.translate(shade.position.x,-shade.position.y);mask.rotate(-tilt);mask.scale(size,size)
 mask.fillStyle='#120704';mask.beginPath();mask.moveTo(-18,-48)
 const wave=24*sin(s.t*1.88)
 mask.bezierCurveTo(-134,-77,-220,77+wave,-316,-114+wave)
 mask.bezierCurveTo(-420,-309,-523,-257,-820,-143)
 mask.lineTo(-820,-40)
 mask.bezierCurveTo(-519,-185,-481,-184,-373,-31+wave)
 mask.bezierCurveTo(-229,153+wave,-146,19,-10,35);mask.fill()
 for(let i=0;i<11;i++){
  let x=-312-i*9, y=-108-i*11+wave
  mask.beginPath();mask.moveTo(x,y+13)
  mask.quadraticCurveTo(x-2,y-21,x+9+wave*.22,y-53)
  mask.quadraticCurveTo(x-6,y-37,x-19,y);mask.fill()
 }
 mask.translate(72,-14);mask.rotate(.28);mask.scale(1,clamp(.15+s.focus+(['snatch','hunt','pull'].includes(mode)?1:0)+.49*sin(s.t*2),.06,1))
 mask.globalCompositeOperation='destination-out'
 mask.beginPath();mask.moveTo(-21,-5);mask.quadraticCurveTo(4,-6,20,2);mask.quadraticCurveTo(-9,17,-21,-5);mask.fill()
 mask.globalCompositeOperation='source-over';mask.beginPath();mask.ellipse(4,2,3,8,0,0,tau);mask.fill()
 mask.restore()
 if(mode==='hunt'||mode==='pull')handShadow(mask,tip.x,tip.y,s.grab)
 mask.restore()
 room.save();room.beginPath();room.moveTo(-725,-450);room.lineTo(307,-450);room.lineTo(451,155);room.lineTo(-661,155);room.clip()
 const fade=mask.createLinearGradient(26,0,135,0)
 fade.addColorStop(0,'rgba(0,0,0,0)');fade.addColorStop(1,'black')
 mask.globalCompositeOperation='destination-in';mask.fillStyle=fade
 mask.fillRect(0,0,800,450);mask.globalCompositeOperation='source-over'
 room.globalAlpha=(.64+.1*s.focus+.04*sin(s.t*3));room.globalCompositeOperation='multiply';room.filter='blur(1.7px)'
 room.drawImage(mask.canvas,-800,-450,1600,900);room.restore()
}
const hand=document.createElement('canvas');hand.width=1140;hand.height=570
const paint=hand.getContext('2d')
function drawHand(){
 paint.filter='brightness(76%)';paint.drawImage(imgs[1],0,0,1140,570);paint.filter='none'
 paint.globalCompositeOperation='source-atop';paint.setTransform(1.2,0,0,1.2,1020,-72)
 halo(paint,-435,-232,302,167,'#140602fa');halo(paint,-355,-282,185,52,'#160600ed')
 halo(paint,-280,-318,83,34,'#140502d5');halo(paint,-563,-228,100,140,'#100800e3')
}
function render(){
 const label=caption()
 if(label!==hint.textContent)hint.textContent=label
 hint.style.opacity=label?1:0
 renderScene()
}
function renderScene(){
 const {t,orb,mode,reach,age}=s,{x,y}=orb
 clock.value=t;pearl.value.set(x,y,92)
 fx.clearRect(-800,-450,1600,900)
 if(['canal','moon','ascend','festival'].includes(mode)){river.crossing(s);return}
 room.drawImage(imgs[0],-800,-450,1600,900)
 halo(room,0,380,880,700,'#8f421947');halo(room,694,-91,115+9*sin(7*t),142,'#f578143c')
 if(!["won","tea","dive"].includes(mode))shadow()
 room.drawImage(hand,-850,60,950,475)
 river.atelier(s)
 const rub=s.smile
 const won=mode==='won',delight=won?smooth(age/.6):0
 const flinch=mode==='snatch'?sin(clamp(age/.8)*PI):0
 const gaze=clamp(atan2(y+65,max(100,x+270)),-.38,.88)
 root.position.set(-271,-48+2.3*sin(t*2.34),0)
 neck.rotation.z=gaze*.69+.03*sin(t*2.4)+flinch*.21-.09*delight+.146*rub
 const lunge=mode==='strike'?sin(PI*clamp(age/.55)):0
 const lift=9*s.lean+4*sin(t*2.34)-delight*13+17*lunge+rub*9
 neck.position.set(29*s.lean-21*flinch+14*lunge,lift,0)
 dragon.bend.value.copy(neck.position)
 dragon.digits.forEach(({claw,i})=>{
  claw.rotation.z=-.27*s.lean+.42*flinch-.19*lunge-.28*rub
  claw.rotation.y=i*(.13*s.lean+.11*flinch)
 })
 head.rotation.y=-.43+.16*reach-.36*flinch-.23*delight+.045*sin(t*2.9)
 head.rotation.x=.08+.18*flinch+.07*sin(t*2.1)
 head.scale.setScalar(1.1)
 const blink=clamp(1-Math.abs(t%3.61-3.28)*10)
 eyes.scale.y=1-.94*max(blink,delight*.96,rub)
 eyes.position.x=75+reach*3-4*flinch
 eyes.position.y=17+gaze*5
 const snap=mode==='miss'?sin(PI*clamp(age/.55)):0
 jaw.rotation.z=-.045-.13*reach-.27*flinch-.29*s.open+.025*sin(t*3)+.04*delight-.19*snap
 paw.rotation.z=.04+.34*s.lean+.49*s.swipe+.047*sin(3*t)+.36*flinch+.27*snap-.32*delight-.27*rub
 paw.rotation.y=-.19*s.lean+.058*sin(t*2)
 paw.position.x=-31+18*s.lean-12*flinch
 paw.position.y=-115+lift*.69
 dragon.wrist.rotation.z=-.48*paw.rotation.z+.18*flinch-.37*delight+.18*s.lean
 renderer.render(scene,camera)
 if(s.pull>0&&mode==='pull'){
  fx.strokeStyle='#ffdb75';fx.lineWidth=1.2
  for(let j=0;j<3;j++){
   fx.beginPath();fx.moveTo(x,-y);fx.quadraticCurveTo(mix(x,s.bite.x,.5),-y+sin(t*21+j*3)*11,s.bite.x,-s.bite.y);fx.stroke()
  }
 }
 if(mode==='hunt')halo(fx,s.tip.x,s.tip.y,15,15,'#ffe294bb')
 if(mode!=='dive'||age<.45)gem(x,y,24+(mode==="pull"?s.pull*2:0)+sin(t*3)*1.2)
 river.reveal(s)
 if(s.flash>0){
  for(let i=0;i<46;i++){
    const k=(1-s.flash)*(71+i*3)
    halo(fx,x+k*cos(i*4),y+k*sin(i*4)-63*(1-s.flash)**2,4*s.flash+1,6*s.flash+1,'#ffe688')
  }
 }
 if(won)for(let i=0;i<22;i++){
  const q=(age*.37+i*.173)%1
  halo(fx,x+sin(i*42+q*3)*(34+q*225),y+q*425,3,4,'rgba(255,205,100,'+sin(q*PI)+')')
 }
}
function input(e){
 const r=stage.getBoundingClientRect()
 aim((e.clientX-r.left)/r.width*1600-800,450-(e.clientY-r.top)/r.height*900)
}
stage.onpointerdown=e=>{if(e.isPrimary){if(!manual)unlock();stage.setPointerCapture(e.pointerId);input(e);down()}}
stage.onpointermove=e=>{if(e.isPrimary)input(e)}
stage.onpointerup=stage.onpointercancel=stage.onlostpointercapture=e=>{if(e.isPrimary)up()}
window.addEventListener('blur',up)
function advance(dt){
 while(dt>1e-7){const d=min(dt,1/90);elapsed+=d;step(d);dt-=d}
}
Promise.all([river.ready,...imgs.map(i=>i.decode())]).then(()=>{
 drawHand();render()
 if(manual){window.preview={guest:river.guest,s,aim,down,up,advance,render,stats:renderer.info.render,tape:()=>mixTape(events,elapsed)};return}
 let last=performance.now()
 function loop(now){advance(min(.09,(now-last)/1000));last=now;render();requestAnimationFrame(loop)}
 requestAnimationFrame(loop)
}).catch(e=>hint.textContent=e.message)
