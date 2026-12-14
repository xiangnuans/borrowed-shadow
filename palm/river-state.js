const {hypot,sin,cos,min,max,exp,PI,atan2}=Math
const clamp=(n,l=0,h=1)=>max(l,min(n,h)),ease=n=>clamp(n)**2*(3-2*clamp(n))
const dist=(a,b)=>hypot(a.x-b.x,a.y-b.y)
export const cup={x:343,y:-193},moon={x:34,y:373},reflection={x:36,y:-137}
export function riverStart(){
 return {boat:{x:-182,y:-279,dx:0,dy:0,heading:0},trail:[],lit:0,
 lotus:[[-493,-143],[104,-317],[472,-89]].map(([x,y])=>({x,y,litAt:null,homeX:x,homeY:y,driftX:0,driftY:0})),hold:0,bloomAt:0,picked:false,
 steer:false,wave:0,smile:0,lean:0,swipe:0}
}
export function cross(s,dt,change,sound){
 const {mode,age:u,t,tip,boat:b,orb:p}=s
 const follow=(a,x,y,k)=>{a.x+=(x-a.x)*k;a.y+=(y-a.y)*k}
 const easeIn=1-exp(-dt*15)
 if(mode==='tea'){
  if(s.held){
   follow(p,tip.x,tip.y,easeIn)
  }else{
   follow(p,-41,-136+3*sin(t*3),easeIn*.45)
  }
  if(Math.hypot((p.x-cup.x)*.54,p.y-cup.y)<64){
   s.entry={...p};change('dive','drop')
  }
 }else if(mode==='dive'){
  const k=ease(u/.45)
  p.x=s.entry.x*(1-k)+cup.x*k;p.y=s.entry.y*(1-k)+cup.y*k+48*sin(PI*k)
  if(u>=2.12){
   p.x=b.x+85;p.y=b.y+39
   s.held=false;change('canal','water')
  }
 }else if(mode==='canal'){
  if(s.held){
   follow(p,clamp(tip.x,-694,694),clamp(tip.y,-365,18),easeIn)
   s.steer=true
  }
  // Set the equilibrium under the pearl. Acceleration is damped; letting go cuts the pull.
  const dx=p.x-b.x,dy=p.y-b.y-20,d=hypot(dx,dy)
  const force=s.held?min(6,483/max(.01,d)):0
  b.dx+=(dx*force-b.dx)*(1-exp(-dt*6.2));b.dy+=(dy*force-b.dy)*(1-exp(-dt*6.2))
  b.x=clamp(b.x+dt*b.dx,-686,686);b.y=clamp(b.y+dt*b.dy,-357,0)
  if(hypot(b.dx,b.dy)>20){
   const want=atan2(-b.dy*1.7,b.dx)
   b.heading+=atan2(sin(want-b.heading),cos(want-b.heading))*(1-exp(-dt*6))
  }
  if(!s.trail.length||dist(b,s.trail.at(-1))>13)s.trail.push({x:b.x,y:b.y,t})
  s.trail=s.trail.filter(w=>t-w.t<1.7)
  for(const f of s.lotus){
   // The bow lights the lotus before its wake carries it to one side.
   const flatten=.61
   const sx=f.homeX-b.x,sy=(f.homeY-b.y)/flatten
   const range=hypot(sx,sy)
   const strength=clamp(1-range/204)
   if(range>30||f.away===undefined){
    f.away=atan2(sy,sx)
   }
   const displacement=202*strength
   const px=clamp(f.homeX+cos(f.away)*displacement,-685,685)
   const py=clamp(f.homeY+sin(f.away)*flatten*displacement,-349,-32)
   follow(f,px,py,1-exp(-dt*(strength>0?9:3)))

   if(f.litAt===null&&dist({x:f.homeX,y:f.homeY},b)<137&&s.steer){
    f.litAt=t;s.lit++;s.bloomAt=t;sound('bloom'+s.lit)
   }
  }
  if(s.lit===3&&t-s.bloomAt>1.1){
   s.held=false;s.picked=false;change('moon','moon')
  }
 }else if(mode==='moon'){
  for(const f of s.lotus){
   if(dist(b,{x:f.homeX,y:f.homeY})>192)follow(f,f.homeX,f.homeY,1-exp(-dt*3))
  }
  s.trail=s.trail.filter(w=>t-w.t<1.7)
  if(s.held&&!s.picked&&dist(tip,reflection)<106){s.picked=true;sound('grip')}
  if(!s.held)s.picked=false
  const dest=s.picked?tip:reflection
  follow(p,dest.x,dest.y+3*sin(t*2),s.picked?easeIn:1-exp(-dt*4))
  if(s.picked&&dist(p,moon)<72){change('ascend','rise');s.held=false}
 }else if(mode==='ascend'){
  follow(p,moon.x,moon.y,easeIn)
  if(u>5.7)change('festival','chime')
 }
}
export function riverHint(s){
 switch(s.mode){
 case 'tea':return '把龙珠轻轻放进茶盏'
 case 'canal':
  if(!s.steer)return '按住龙珠引船，靠近三盏睡莲'
  if(s.lit===3)return ''
  if(s.t-s.bloomAt<1.1)return ''
  return s.held?'让船身靠近花苞，点亮莲灯':'按住拖动引船，松手停船'
 case 'moon':return s.picked?'送回天上':'捞起水里的月亮，送它回天上'
 case 'festival':return s.age>.7?'满城灯火　·　轻点重回作坊':''
 default:return ''
 }
}
