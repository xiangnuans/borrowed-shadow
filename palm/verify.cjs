const {chromium}=require('playwright'),fs=require('fs'),assert=require('node:assert/strict')
;(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--enable-webgl','--ignore-gpu-blocklist','--use-angle=metal']})
 try{
 const page=await browser.newPage({viewport:{width:1280,height:720}})
 const errors=[]
 page.on('pageerror',e=>errors.push(String(e)));page.on('console',e=>console.log(e.text().slice(0,1100)))
 await page.goto('file://'+__dirname+'/build.html?verify')
 await page.waitForFunction(()=>!!window.preview,null,{timeout:22000})
 const frame=async(t,name)=>{
  const state=await page.evaluate(t=>{preview.advance(t);preview.render();return preview.s},t)
  if(name){console.log(name,state.mode,state.orb);await page.screenshot({path:'../evidence/'+name+'.png'})}
  return state
 }
 const move=(x,y)=>page.mouse.move(640+x*.8,360-y*.8)
 const mode=async(t,name,expected)=>{let state=await frame(t,name);assert.equal(state.mode,expected);return state}
 console.log(await page.evaluate(()=>preview.stats))
 await mode(.4,'palm','lure');await move(111,-21);await page.mouse.down()
 await move(-47,0);await mode(.77,'close','lure')
 await mode(.24,'attack','strike');await move(350,-160)
 await mode(.58,'miss','miss');await mode(1,'','lure')
 await move(-23,-67);await mode(1.69,'snatch','snatch');await page.mouse.up()
 let h=await mode(1.22,'hunt','hunt')
 await move(h.orb.x,h.orb.y);await page.mouse.down();await mode(.07,'','pull');await page.mouse.up()
 h=await mode(.43,'retry','hunt')
 await move(h.orb.x,h.orb.y);await page.mouse.down();await move(h.orb.x+95,h.orb.y-80);await mode(.18,'tug','pull')
 await move(h.orb.x+170,h.orb.y-190);await mode(.54,'free','free');await page.mouse.up()
 await mode(1.68,'won','won');await frame(.64);await page.mouse.click(631,421);await mode(.08,'','lure')
 assert.deepEqual(errors,[])
 if(process.argv.includes('--movie'))await require('./record.cjs')(page)
 }finally{await browser.close()}
})()
