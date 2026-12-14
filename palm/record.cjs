const fs=require('fs')
module.exports=async (page,patch=false)=>{
 await page.reload();await page.waitForFunction(()=>window.preview)
 const out='../evidence/canal/playback'
 fs.mkdirSync(out,{recursive:true})
 await page.evaluate(patch=>{
  const c=document.createElement('canvas')
  c.width=1280;c.height=720
  const p=c.getContext('2d'),g=window.preview
  let t=0,start=null,old='',index=0
  const lerp=(a,b,s)=>a+(b-a)*Math.max(0,Math.min(1,s))
  const keys=[[0,109,-20],[.7,111,-27],[1.4,-203,35],[2.3,85,126],[2.87,-26,-38],[3.59,-42,-63],[3.86,300,9],[4.8,290,-76],[5.5,40,108],[6.17,-31,-69],[7.8,-31,-71]]
  window.frame=()=>{
   const s=g.s,dt=1/24
   if(s.mode!==old){console.log(t.toFixed(2),s.mode);old=s.mode}
   if(t<7.8){
    const n=Math.max(1,keys.findIndex(k=>k[0]>=t)),a=keys[n-1],b=keys[n]
    let u=(t-a[0])/(b[0]-a[0]);u=u*u*(3-2*u)
    g.aim(lerp(a[1],b[1],u),lerp(a[2],b[2],u))
    if(index===17)g.down()
   }else if(s.mode==='tea'){
    g.aim(lerp(-41,343,(s.age-.15)/.91),lerp(-136,-193,(s.age-.15)/.91)+Math.sin(Math.min(1,Math.max(0,(s.age-.15)/.91))*Math.PI)*114)
    if(!s.held)g.down()
   }else if(s.mode==='dive'){g.up()}
   else if(s.mode==='canal'){
    const a=s.age-.48
    if(a>0){
     const points=[[-97,-240],[-493,-143],[104,-317],[472,-89]]
     const i=Math.min(2,Math.floor(a/2.1))
     const k=Math.min(1,(a-2.1*i)/1.24),w=k*k*(3-2*k)
     g.aim(lerp(points[i][0],points[i+1][0],w),lerp(points[i][1],points[i+1][1],w))
     if(!s.held)g.down()
    }
   }else if(s.mode==='moon'){
    if(s.age>.97){
     const k=Math.min(1,Math.max(0,(s.age-1.24)/1.68))
     g.aim(36-106*Math.sin(k*Math.PI),lerp(-137,373,k*k*(3-2*k)))
     if(!s.held)g.down()
    }
   }else if(['ascend','festival'].includes(s.mode)){g.up()}
   else if(!start){
    g.up()
    if(s.mode==='hunt'){
     g.aim(lerp(-31,s.orb.x,s.age/1.24),lerp(-71,s.orb.y,s.age/1.24))
     if(s.age>1.24){g.down();start=[t,s.tip.x,s.tip.y]}
    }
   }else{
    const [a,x,y]=start,r=t-a
    g.aim(x+lerp(0,140,r/.77),y-lerp(0,48,r/.77)-lerp(0,221,(r-.8)/.31))
    if(r>1.12)g.up()
   }
   g.advance(dt)
   if(patch&&(index<329||index>385)){t+=dt;index++;return null}
   g.render()
   for(const id of ['room','gl','fx'])p.drawImage(document.getElementById(id),0,0)
   p.save();p.fillStyle='#fff1c9';p.shadowColor='black';p.shadowBlur=6;p.textAlign='center';p.font='17px STSong, serif'
   p.fillText(document.querySelector('p').textContent,640,684);p.restore()
   t+=dt;index++
   return c.toDataURL('image/jpeg',.94).split(',')[1]
  }
 },patch)
 for(let i=0;i<24*33;i++){
  const data=await page.evaluate(()=>frame())
  if(data)fs.writeFileSync(out+'/'+String(i).padStart(4,'0')+'.jpg',Buffer.from(data,'base64'))
 }
 if(!patch)fs.writeFileSync(out+'/track.raw',Buffer.from(await page.evaluate(()=>preview.tape()),'base64'))
 if(await page.evaluate(()=>preview.s.mode!=='festival'))throw Error('replay did not finish')
}
