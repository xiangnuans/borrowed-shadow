import {mirror} from './reflection'
import * as T from 'three'
import {setLights,skiff,lotus,teacup} from './craft'
import {moon,cup} from './river-state'
import {clamp,ease,mix} from './game'
const {PI,sin,cos,abs,min,max,sqrt}=Math,tau=PI*2
const scaleAt=y=>.66-y*.00156
export function waterway({scene,renderer,camera,room,fx,halo,gem,dragon,images}){
 setLights(scene)
 const bowl=teacup(scene),barge=skiff(scene),craft=new T.Group()
 const flowers=[0,1,2].map(()=>lotus(craft))
 scene.add(craft)
 const reflected=mirror(renderer,camera,scene)
 const {root,head,neck,paw,eyes,jaw}=dragon
 function atelier(s){
  craft.visible=barge.visible=false;bowl.visible=root.visible=true
  bowl.scale.setScalar(.88);root.scale.setScalar(1);root.rotation.set(0,0,0)
  halo(room,cup.x,-299,206,51,'#0b0602ee')
  if(s.mode==='tea'||s.mode==='dive'){
   const a=.55+.27*sin(s.t*4)
   halo(fx,cup.x,cup.y,142,46,'rgba(254,172,56,'+a+')')
   ripple(fx,cup.x,cup.y,(s.t*.7)%1,118,.28)
  }
 }
 function ripple(c,x,y,k,r,flatten=.33,color='#ffe6a8'){
  c.save();c.translate(x,-y);c.scale(1,flatten);c.globalAlpha=.73*(1-k)
  c.strokeStyle=color;c.lineWidth=2.1;c.beginPath();c.arc(0,0,r*sqrt(k),0,tau);c.stroke();c.restore()
 }
 function reveal(s){
  if(s.mode!=='dive'||s.age<.38)return
  const k=ease((s.age-.38)/1.62),r=12+1470*k,flat=.32+k*.64
  fx.save();fx.translate(cup.x,-cup.y);fx.scale(1,flat)
  fx.beginPath();fx.arc(0,0,r,0,tau)
  fx.shadowBlur=38;fx.shadowColor='#fcad49';fx.strokeStyle='#ffdfa1';fx.lineWidth=6*(1-k)+1;fx.stroke()
  fx.clip();fx.shadowBlur=0;fx.scale(1,1/flat);fx.translate(-cup.x,cup.y)
  fx.drawImage(images[2],-800,-450,1600,900)
  halo(fx,cup.x,cup.y,260,170,'rgba(254,201,98,'+(1-k)+')')
  fx.restore()
  for(let j=0;j<3;j++)ripple(fx,cup.x,cup.y,clamp(k*.97+j*.02),r*sqrt(max(k,.09)),flat)
 }
 function glow(x,y,k,t){
  halo(fx,x,y,99*k,87*k,'#ff9a273f')
  halo(fx,x,y,38*k,28*k,'#ffe29959')
  for(let i=0;i<13;i++){
   const f=(i*.618+t*.44)%1
   halo(fx,x+k*(13*sin(i*13)+f*34*cos(i*4+f*3)),y+k*f*101,3*k,4*k,'rgba(255,224,149,'+sin(PI*f)+')')
  }
 }
 // Reflected highlights break into horizontal bands at the waterline.
 function glitter(x,y,t,r,lit){
  halo(room,x,y-7,r*1.4,r*.31,'#03191ed4')
  if(!lit)return
  room.save();room.globalCompositeOperation='lighter'
  for(let i=0;i<38;i++){
   const k=i/38,amp=.4+.6*sin(i*934.4+t*3.2+x)
   room.globalAlpha=lit*(1-k)*(.28+.22*amp)
   room.fillStyle=i%4?'#d86223':'#ffdb79'
   room.fillRect(x+amp*k*r*.63-r*(.09+.07*amp),-y+k*(r*1.43)+6+2*amp,(.16+.15*amp)*r,1+2.3*(1-k))
  }
  room.restore()
 }
 function water(s){
  const {t,boat:b}=s
  room.drawImage(images[2],-800,-450,1600,900)
  // Small independent wavelets over the distant reflection plate.
  room.save();room.globalCompositeOperation='screen'
  for(let i=0;i<700;i++){
    const q=((i*3917)%701)/701,x=cos(i*72.13)*756+sin(t+i*.65)*8
    const a=sin(i*3.1+t*2.2+q)
    room.globalAlpha=.08*max(0,a)+.16*max(0,a)*max(0,1-abs(x-33)/108)
    room.fillStyle=abs(x)>350?'#f5ab62':'#8ddbf7'
    room.fillRect(x,4+q*q*450+3*a,6+q*19*(1+a),1+q)
  }
  room.restore()
  for(const w of s.trail)ripple(room,w.x,w.y,(t-w.t)/1.7,104,.28,'#95dce4')
  for(let i=0;i<20;i++){
    const k=(t*.68+i*.379)%1
    ripple(room,755*sin(i*137.1),-25-413*((i*.719)%1),k,22,.34,'#89c8d0')
  }
  const size=.87*scaleAt(b.y)
  barge.position.set(b.x,b.y+2*sin(t*2.6),185-b.y)
  barge.rotation.set(.34+.04*sin(t*2.6),-b.heading,.04*sin(t*1.8),'XZY')
  barge.scale.setScalar(size)
  const lightX=b.x+size*cos(b.heading)*101
  glitter(b.x,b.y,t,124*size,0);glitter(lightX,b.y-34*sin(b.heading)*size,t,63*size,.95)
  halo(fx,lightX,b.y+size*(68-34*sin(b.heading)),72*size,90*size,'#ff812970')
  s.lotus.forEach((f,i)=>{
    const lit=f.litAt!==null,dt=lit?t-f.litAt:0,k=ease(dt/.85)
    const scale=1.28*scaleAt(f.y)
    flowers[i](f,t,k,scale)
    glitter(f.x,f.y,t,65*scale,k)
    if(lit){
     glow(f.x,f.y+36*scale,1.5*scale*k,t)
     if(dt<1.54)ripple(fx,f.x,f.y,dt/1.54,183*scale)
    }else{
     halo(room,f.x,f.y+26,109*scale,87*scale,'#79d1fe71')
     ripple(room,f.x,f.y,(t*.59+i*.34)%1,89*scale,.29,'#ffe8d9')
    }
  })
  for(let i=0;i<38;i++){
    const a=143*max(0,sin(i*73+t*1.6)),x=737*cos(i*167)+24*sin(t+i),y=88+122*sin(i*8.36)+12*cos(t*1.7+i*12)
    if(a>0)halo(fx,x,y,4,4,'rgba(248,221,110,'+a/150+')')
  }
 }
 function lanterns(s,age){
   for(let i=0;i<77;i++){
    const start=(i*.623%1)*3.3,d=age-start
    if(d<0)continue
    const z=.2+((i*11.744)%1)**2*1.27,u=(d*(.07+z*.025))%1
    const x=721*cos(i*14.135)+sin(i*63+d)*21,y=32+527*u+sin(i*71)*35
    room.save();room.globalAlpha=ease(u*6)*ease((1-u)*7)
    room.translate(x,-y);room.rotate(sin(i+tide(s))*.135);room.scale(z,z)
    halo(room,0,0,44,44,'#ff8c337a')
    const paper=room.createLinearGradient(-11,0,11,0)
    ;['#a1250f','#ff6427','#ffd684','#ff7522','#ac360e'].forEach((c,j)=>paper.addColorStop(j*.25,c))
    room.fillStyle=paper;room.beginPath();room.moveTo(-9,13);room.lineTo(-12,-11);room.quadraticCurveTo(0,-16,12,-11);room.lineTo(9,13);room.closePath();room.fill()
    room.fillStyle='#fff0a5';room.beginPath();room.ellipse(0,12,8,2.6,0,0,tau);room.fill();room.restore()
   }
 }
 const tide=s=>s.t*1.35
 function crossing(s){
  const {t,age:u,mode,orb:p}=s
  bowl.visible=false;craft.visible=barge.visible=true
  root.visible=mode==='ascend'
  water(s)
  if(mode==='canal'){
   gem(p.x,p.y,15+2*sin(t*3))
   if(s.held)ripple(fx,p.x,p.y-24,(t*1.7)%1,54)
  }else if(mode==='moon'){
   // Leave an eclipsed rim up in the sky while the illuminated disc is in the water.
   const veil=ease((u-.08)/.74)
   room.save();room.globalAlpha=veil
   const dusk=room.createRadialGradient(moon.x,-moon.y,29,moon.x,-moon.y,112)
   dusk.addColorStop(0,'#103342');dusk.addColorStop(.2,'#1b4450');dusk.addColorStop(1,'#193e4b00')
   room.fillStyle=dusk;room.fillRect(-95,-450,260,210)
   room.beginPath();room.arc(moon.x,-moon.y,39,0,tau);room.strokeStyle='#eed69b';room.lineWidth=1.6;room.stroke()
   room.restore()
   if(!s.picked)ripple(fx,p.x,p.y,(t*.94)%1,120)
   halo(fx,p.x,p.y,85,85,'#dcfbffda')
   fx.save();fx.beginPath();fx.arc(p.x,-p.y,33,0,tau);fx.clip()
   fx.drawImage(images[2],821,30,100,100,p.x-35,-p.y-35,70,70);fx.restore()
   if(s.picked)halo(fx,moon.x,moon.y,109,109,'#fffba9bc')
  }else{
   const age=mode==='festival'?u+5.7:u
   lanterns(s,age)
   halo(fx,moon.x,moon.y,178,178,'rgba(254,236,165,'+(.4+.53*max(0,1-age))+')')
   if(age<2.1)ripple(fx,moon.x,moon.y,age/2.1,672,1)
   if(root.visible){
    const k=ease((u-.18)/5.32),a=PI*k
    const size=.013+1.18*ease(k*1.33)
    root.scale.setScalar(size);root.position.set(5+1640*k*k*k-297*sin(a),59+150*sin(PI*k*1.2)+68*sin(PI*k*3),720)
    root.rotation.z=.42*cos(PI*k*3.14)
    neck.rotation.z=.21*sin(t*3);dragon.bend.value.set(0,0,0)
    head.rotation.y=-1.43+.98*ease(k*3.7);head.rotation.x=.12
    eyes.scale.y=1;neck.position.set(0,0,0)
    jaw.rotation.z=-.1-.26*sin(a);paw.rotation.z=.73
    halo(room,root.position.x,root.position.y,212*size,186*size,'#ffe9a339')
   }
  }
  reflected(t,root,[barge,...craft.children])
 }
 return {atelier,reveal,crossing}
}
