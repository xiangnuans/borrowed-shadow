// The same voices feed both live playback and the deterministic recorded mix.
let ctx,track
export function unlock(){
 if(!ctx){
  ctx=new AudioContext()
  track=ctx.createGain();track.gain.value=.42;track.connect(ctx.destination)
  rain(ctx,track,8)
 }
 ctx.resume()
}
function rain(c,out,seconds){
 const b=c.createBuffer(1,c.sampleRate*seconds,c.sampleRate),a=b.getChannelData(0)
 let v=0
 for(let i=0;i<a.length;i++){
   const n=Math.random()-.5;v=v*.955+n*.075;a[i]=v*.4+n*.026
 }
 const r=c.createBufferSource();r.buffer=b;r.loop=true;r.connect(out);r.start()
}
function synth(c,out,start,name){
 function note(f,g,d,delay=0,end=f,w='sine'){
  const o=c.createOscillator(),a=c.createGain(),t=start+delay
  o.type=w;o.frequency.setValueAtTime(f,t);o.frequency.exponentialRampToValueAtTime(end,t+d)
  a.gain.setValueAtTime(.00001,t);a.gain.exponentialRampToValueAtTime(g,t+.017);a.gain.exponentialRampToValueAtTime(.00001,t+d)
  o.connect(a);a.connect(out);o.start(t);o.stop(t+d+.05)
 }
 function bell(f,g,d,l=0){
  note(f,g,d,l);note(f*2.012,g*.32,d*.56,l);note(f*3.91,g*.12,d*.37,l)
  note(f*.998,g*.22,d,l+.1)
 }
 if(name==='bell')bell(660,.25,1.8)
 if(name==='rustle'){note(72,.5,1.1,0,212,'triangle');note(340,.12,.7,.05,53)}
 if(name==='snap'){note(129,.8,.62,0,37);note(811,.25,.19,0,65,'triangle');note(182,.3,.42,.045,48)}
 if(name==='dodge'){note(275,.33,.64,0,93);note(422,.18,.66,.13,164)}
 if(name==='grip')bell(494,.43,.54)
 if(name==='release'){bell(880,.32,2);bell(1318,.15,2,.15);note(77,.6,1.2,0,37)}
 if(name==='gong'){bell(97,.32,3);bell(145,.15,2.2)}
 if(name==='chime')[330,494,587,740,988].forEach((n,i)=>bell(n,.22,3,i*.155))
}
export function play(name){if(ctx)synth(ctx,track,ctx.currentTime,name)}
export async function mixTape(events,length){
 const c=new OfflineAudioContext(1,Math.ceil(length*24000),24000)
 const out=c.createGain();out.gain.value=.6;out.connect(c.destination);rain(c,out,4)
 events.forEach(([t,n])=>synth(c,out,t,n))
 const m=(await c.startRendering()).getChannelData(0)
 const bytes=new Uint8Array(new Int16Array(m.map(v=>Math.min(1,Math.max(-1,v))*32767)).buffer)
 let str='';for(let i=0;i<bytes.length;i+=16384)str+=String.fromCharCode(...bytes.subarray(i,i+16384))
 return btoa(str)
}
