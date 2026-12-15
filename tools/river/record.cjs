const fs=require('node:fs'),path=require('node:path'),{chromium}=require('playwright'),{spawn}=require('node:child_process')
const dir=path.resolve('evidence/river24')
const out=require('esbuild').buildSync({nodePaths:(process.env.NODE_PATH||'').split(path.delimiter), entryPoints:['tools/river/view.js'],bundle:true,minify:true,write:false,loader:{'.glb':'binary','.dat':'binary','.jpg':'dataurl','.png':'dataurl'}})
const test=process.argv.includes('check')
;(async()=>{
 const b=await chromium.launch({channel:'chrome',headless:true,args:['--ignore-gpu-blocklist','--enable-webgl','--use-angle=metal','--disable-background-networking','--disable-extensions','--no-first-run']})
 try {
 const page=await b.newPage({viewport:{width:1280,height:720},offline:true})
 page.on('pageerror',e=>console.error(String(e)))
 page.on('console',m=>{if(m.type()==='error')console.error(m.text().slice(0,300))})
 await page.addScriptTag({content:out.outputFiles[0].text})
 await page.waitForFunction(()=>window.paint||window.failure,null,{timeout:80000})
 const reason=await page.evaluate(()=>window.failure)
 if(reason)throw new Error(reason)
 const ids=test?[0,43,81,109,140,180,233,277,340]:Array.from({length:360},(_,i)=>i)
 let encoder,done
 if(!test){
  encoder=spawn(process.env.FF,['-loglevel','error','-y','-f','image2pipe','-framerate','30','-vcodec','mjpeg','-i','-','-threads','2','-c:v','libx264','-preset','veryfast','-crf','15','-pix_fmt','yuv420p',dir+'/closeup.mp4'],{stdio:['pipe','ignore','inherit']})
  done=new Promise(resolve=>encoder.on('exit',resolve))
 }
 for(const i of ids){
  const buf=Buffer.from(await page.evaluate(i=>window.paint(i),i),'base64')
  if(test)fs.writeFileSync(dir+'/probe-'+i+'.jpg',buf)
  else if(!encoder.stdin.write(buf))await new Promise(r=>encoder.stdin.once('drain',r))
  if(i%60===0)console.log(i)
 }
 if(encoder){encoder.stdin.end();if(await done!==0)throw new Error('encode')}
 }finally{await b.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
