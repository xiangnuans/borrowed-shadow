const {chromium}=require('playwright'),assert=require('node:assert/strict'),fs=require('fs')
;(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--enable-webgl','--ignore-gpu-blocklist','--use-angle=metal']})
 try{
 const page=await browser.newPage({viewport:{width:1280,height:800}}),errors=[]
 page.on('pageerror',e=>errors.push(String(e)))
 await page.goto('file://'+__dirname+'/build.html')
 await page.waitForFunction(()=>document.getElementById('gl').width===1280)
 await page.waitForTimeout(900)
 const fps=await page.evaluate(async()=>{
   let start=performance.now(),frames=0
   while(performance.now()-start<2000){await new Promise(requestAnimationFrame);frames++}
   return Math.round(frames*1000/(performance.now()-start))
 })
 console.log('2s sampled rAF',fps)
 await page.mouse.move(730,422);await page.mouse.down()
 await page.mouse.move(478,372,{steps:6});await page.waitForTimeout(350)
 await page.screenshot({path:'../evidence/canal/rub.png'})
 await page.mouse.move(616,448,{steps:8})
 await page.waitForFunction(()=>document.querySelector('p').textContent.includes('手影'),null,{timeout:14000})
 await page.mouse.up()
 await page.screenshot({path:'../evidence/canal/live-hand.png'})
 assert.deepEqual(errors,[])
 console.log('live gesture OK')
 }finally{await browser.close()}
})()
