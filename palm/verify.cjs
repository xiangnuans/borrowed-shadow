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
  if(name){console.log(name,state.mode,state.orb);await page.screenshot({path:'../evidence/canal/'+name+'.png'})}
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
 await mode(1.68,'won','won');await mode(.64,'tea','tea')
 await move(-41,-138);await page.mouse.down()
 await move(343,-193);await mode(.85,'dive','dive');await page.mouse.up()
 await mode(.48,'portal','dive')
 const opened=await page.evaluate(()=>document.querySelector('#fx').getContext('2d').getImageData(790,490,1,1).data[3])
 assert.equal(opened,255,'The portal must show the river before changing scenes')
 let r=await mode(1.17,'water','canal')
 await mode(2,'still','canal')
 assert.equal(r.lit,0)
 for(const [idx,f] of r.lotus.entries()){
  await move(f.x,f.y);await page.mouse.down()
  r=await frame(idx===2?1.38:2.34,'blossom'+idx)
  assert.equal(r.lit,idx+1)
  await page.mouse.up()
 }
 await mode(2,'reflection','moon')
 await move(34,373);await page.mouse.down();await mode(.51,'','moon');await page.mouse.up()
 await move(36,-137);await page.mouse.down();await frame(.1);await move(21,142)
 await mode(.42,'lift','moon');await page.mouse.up()
 r=await mode(1,'','moon');assert.ok(Math.abs(r.orb.y+137)<14)
 await move(36,-137);await page.mouse.down();await frame(.14);await move(34,373)
 await mode(2.18,'rise','ascend');await page.mouse.up()
 await mode(1.32,'dragon','ascend')
 await mode(3.59,'festival','festival')
 await page.mouse.click(631,421);r=await mode(.08,'restart','lure');assert.equal(r.lit,0)
 assert.deepEqual(errors,[])
 if(process.argv.includes('--movie'))await require('./record.cjs')(page)
 }finally{await browser.close()}
})()
