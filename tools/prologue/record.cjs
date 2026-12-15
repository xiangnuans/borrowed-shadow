const fs=require('node:fs'),path=require('node:path'),{chromium}=require('playwright'),{spawn}=require('node:child_process')
const portrait=process.argv.includes('portrait')
const width=portrait?1280:960,height=portrait?720:960
const dir=path.resolve('evidence/spark')
const src=require('esbuild').buildSync({nodePaths:(process.env.NODE_PATH||'').split(path.delimiter), entryPoints:['tools/prologue/view.js'], bundle:true,minify:true,write:false,loader:{'.glb':'binary','.dat':'binary','.jpg':'dataurl','.png':'dataurl'},legalComments:'inline'}).outputFiles[0].text
const html='<!doctype html><meta charset="utf-8"><style>body{margin:0;background:#201005}#guide{position:absolute;right:9%;top:13%;font:18px system-ui;color:#ffe2ad;background:#171a1bcb;border-radius:30px;padding:9px 18px}#guide:empty{display:none}</style><span id="guide"></span><script>'+src+'</script>'
fs.writeFileSync(dir+'/screen.html',html)
;(async()=>{
 const b=await chromium.launch({channel:'chrome',headless:true,args:['--ignore-gpu-blocklist','--enable-webgl','--use-angle=metal','--disable-background-networking','--disable-extensions','--no-first-run']})
 try{
 const page=await b.newPage({viewport:{width,height},offline:true})
 page.on('pageerror',e=>console.error(String(e)))
 page.on('console',m=>{if(m.type()==='error')console.error(m.text().slice(0,300))})
 await page.goto('file://'+dir+'/screen.html',{timeout:80000})
 await page.waitForFunction(()=>window.paint||window.failure,null,{timeout:80000})
 const reason=await page.evaluate(()=>window.failure)
 if(reason)throw new Error(reason)
 const sample=process.argv[2]==='check'
 for(const route of (sample?(portrait?['portrait']:['dodge','steal']):process.argv.slice(2))){
 const checks={
  portrait:[0,14,29,44,72,80,92,109,126,156],
  dodge:[0,43,74,91,106,118,124,158,195,234,253,271,287,301,324,351],
  steal:[120,136,164]
 }
 const ids=sample?checks[route]:Array.from({length:portrait?174:360},(_,i)=>i)
 let encoder,done
 if(!sample){
 encoder=spawn(process.env.FF,['-hide_banner','-v','error','-y','-f','image2pipe','-framerate','30','-vcodec','mjpeg','-i','-','-threads','2','-c:v','libx264','-preset','veryfast','-crf','15','-pix_fmt','yuv420p',dir+'/'+route+'.mp4'],{stdio:['pipe','ignore','inherit']})
 done=new Promise(resolve=>encoder.on('exit',resolve))
 }
 for(const i of ids){
 const s=await page.evaluate(([route,i])=>{
  const hint=window.paint(route,i)
  let c=window.composite
  if(!c){c=window.composite=document.createElement('canvas');c.width=innerWidth;c.height=innerHeight}
  const q=c.getContext('2d')
  q.drawImage(document.querySelector('canvas'),0,0)
  if(hint){
    q.font='18px "PingFang SC",sans-serif';q.textBaseline='middle'
    const w=q.measureText(hint).width
    q.fillStyle='#171a1bcb';q.beginPath();q.roundRect(839-w,122,w+36,40,21);q.fill()
    q.fillStyle='#ffe2ad';q.fillText(hint,857-w,142)
  }
  return c.toDataURL('image/jpeg',.965).split(',')[1]
 },[route,i])
 const buf=Buffer.from(s,'base64')
 if(sample)fs.writeFileSync(dir+'/'+route+i+'.jpg',buf)
 else if(!encoder.stdin.write(buf))await new Promise(r=>encoder.stdin.once('drain',r))
 if(i%50===0)console.log(route,i)
 }
 if(encoder){encoder.stdin.end();if(await done!==0)throw new Error('encode')}
 }
 }finally{await b.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
