import {riverStart,cross,riverHint} from './river-state.js'
const {sin,cos,max,min,hypot,exp,PI}=Math
export const clamp=(v,l=0,h=1)=>max(l,min(h,v)),mix=(a,b,t)=>a+(b-a)*t,ease=t=>clamp(t)**2*(3-2*clamp(t))
const atanForClaw=p=>Math.atan2(p.y+212,max(95,p.x+265))
const dist=(a,b)=>hypot(a.x-b.x,a.y-b.y)
const between=(a,b,t)=>({x:mix(a.x,b.x,t),y:mix(a.y,b.y,t)})
export function fresh(){
 return {...riverStart(),mode:'lure',age:0,t:0,orb:{x:112,y:-26},tip:{x:210,y:16},held:false,focus:0,miss:0,
    bite:{x:82,y:132},gap:.19,reach:0,pull:0,flash:0,grab:0,open:0,failed:false,played:false}
}
export function game(sound){
 const s=fresh()
 function change(mode,fx){
  s.age=0;s.mode=mode
  if(fx)sound(fx)
 }
 function aim(x,y){
  s.tip={x:clamp(x,-730,730),y:clamp(y,-394,394)}
 }
 function down(){
   if(s.mode==='festival'&&s.age>.7){Object.assign(s,fresh());sound('bell');return}
   if(s.held||['ascend','festival','won','dive'].includes(s.mode))return
   s.held=s.played=true
   if(s.mode==='lure')sound('bell')
   if(s.mode==='hunt')tryGrip()
 }
 function tryGrip(){
   if(dist(s.tip,s.orb)>84)return
   s.anchor=s.tip;s.base=s.orb;s.pull=0;change('pull','grip')
 }
 function up(){
  s.held=false
  if(s.mode==='pull'){s.failed=true;change('hunt','snap');s.pull=0}
 }
 function step(dt){
  s.t+=dt;s.age+=dt
  let t=s.t,u=s.age
  s.flash=max(0,s.flash-dt*2.7);s.open=max(0,s.open-2.6*dt)
  const chase=1-exp(-dt*16)
  if(['lure','strike','miss'].includes(s.mode)){
   if(s.held)s.orb=between(s.orb,s.tip,chase)
   else if(!s.played)s.orb.y=-26+7*sin(t*1.7)
   const close=dist(s.orb,{x:-62,y:-42})<140
   if(s.mode==='lure'){
    s.focus=clamp(s.focus+dt*(close&&s.played?1.22:-.9))
    s.bite=between(s.bite,{x:clamp(s.orb.x,-180,187),y:150+28*sin(t*1.33)+s.focus*122},1-exp(-dt*3))
    s.gap=.15+.05*sin(t*2)+s.focus*.38
    if(s.focus===1){
     s.start=s.bite;s.target={...s.orb};change('strike','rustle')
    }
   }else if(s.mode==='strike'){
     s.bite=between(s.start,s.target,ease((u-.13)/.38))
     s.gap=.59-.52*ease((u-.4)/.19)
     if(u>.56){
      s.focus=0;s.start=s.bite
      if(dist(s.orb,s.target)<98){
       s.orb=s.target;s.flash=1;change('snatch','snap')
      }else{s.miss++;change('miss','dodge')}
     }
   }else{
    s.bite=between(s.start,{x:98,y:170},ease(u/.78))
    s.gap=.09+.24*sin(clamp(u/.78)*PI)
    if(u>.85)change('lure')
   }
  }else if(s.mode==='snatch'){
   s.orb=s.bite=between(s.start,{x:130,y:191},ease(u/.72))
   s.gap=.095
   if(u>.96){s.failed=false;change('hunt','gong')}
  }else if(s.mode==='hunt'){
   const q=t*1.46
   s.orb=s.bite=between(s.orb,{x:44+151*sin(q),y:194+65*sin(q*1.67)},1-exp(-dt*3.6))
   s.gap=.08+.03*sin(t*3)
   if(s.held)tryGrip()
  }else if(s.mode==='pull'){
   const dx=s.tip.x-s.anchor.x,dy=s.tip.y-s.anchor.y
   s.pull=clamp(hypot(dx,dy)/180)
   s.bite={x:s.base.x+dx*.32,y:s.base.y+dy*.32}
   s.orb={x:s.base.x+dx*.64,y:s.base.y+dy*.64}
   s.gap=.095+s.pull*.2
   if(s.pull>=1){
    s.start={...s.orb};s.flash=1;s.escape=s.bite;change('free','release')
   }
  }else if(s.mode==='free'){
   const k=ease(u/1.05)
   s.bite=between(s.escape,{x:-766,y:553},ease(u/1.22))
   s.gap=.48
   s.orb=between(s.start,{x:-59,y:-71},k)
   s.orb.y+=min(159,407-s.start.y)*sin(PI*k)
   s.open=sin(PI*k)
   if(u>=1.05){s.flash=1;change('won','chime')}
  }else if(s.mode==='won'){
   s.orb={x:-59+18*ease(u),y:-71-65*ease(u)+4*sin(4*t)}
   if(u>1.38){s.held=false;change('tea','bell')}
  }else cross(s,dt,change,sound)
  const rub=s.mode==='lure'&&s.held?clamp((96-dist(s.orb,{x:-206,y:35}))/56):0
  if(!s.pet&&rub>.75){s.pet=true;sound('purr')}
  if(rub<.15)s.pet=false
  s.smile=mix(s.smile,rub,1-exp(-dt*9))
  s.lean=mix(s.lean,s.reach,1-exp(-dt*5))
  s.swipe=mix(s.swipe,clamp(atanForClaw(s.orb),-.15,.95),1-exp(-dt*8))
  s.reach=mix(s.reach,clamp((285-dist(s.orb,{x:-68,y:-59}))/200),1-exp(-dt*5))
  s.grab=mix(s.grab,s.mode==='pull'?1:0,chase)
 }
 function caption(){
  switch(s.mode){
   case 'lure':return s.miss?'扑空了！再把珠子放到鼻尖试试':!s.played?'按住龙珠，逗逗掌中的小龙':s.age>3&&s.focus<.2?'把珠子靠近它的鼻尖':''
   case 'hunt':return s.failed?'抓住后别松手，往外一拽':'用你的手影，夺回龙珠'
   case 'pull':return '别松手，往外拉'
   case 'won':return ''
   default:return riverHint(s)
  }
 }
 return {s,aim,down,up,step,caption}
}
