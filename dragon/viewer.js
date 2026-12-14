import * as T from 'three'
import {GLTFLoader} from 'three/addons/loaders/GLTFLoader.js'
import {OrbitControls} from 'three/addons/controls/OrbitControls.js'
const $=id=>document.getElementById(id)
const canvas=new T.WebGLRenderer({antialias:true,alpha:true})
canvas.setPixelRatio(Math.min(1.6,devicePixelRatio));canvas.toneMapping=T.ACESFilmicToneMapping
canvas.toneMappingExposure=1.11
document.body.append(canvas.domElement)
const scene=new T.Scene(),camera=new T.PerspectiveCamera(33,1,.02,100)
const orbit=new OrbitControls(camera,canvas.domElement)
orbit.enablePan=false;orbit.minDistance=2.25;orbit.maxDistance=48
function home(){
  orbit.target.set(-3,0,0)
  camera.position.set(1.5,2.14,14.15).sub(orbit.target).multiplyScalar(Math.max(1,1.41/camera.aspect)).add(orbit.target)
  orbit.update()
}
function resize(){canvas.setSize(innerWidth,innerHeight);camera.aspect=innerWidth/innerHeight;camera.updateProjectionMatrix();home()}
window.addEventListener('resize',resize);resize()
function light(c,n,x,y,z){
  const key=new T.DirectionalLight(c,n);key.position.set(x,y,z);scene.add(key)
}
scene.add(new T.HemisphereLight(0xe9faff,0x8b7169,1.4))
light(0xffe2bd,3.6,4,7,4);light(0x9dd4ff,1.75,-6,3,1)
light(0xffb055,5,-2,3,-4);light(0x79bbce,1.3,0,-4,2)
const raw=Uint8Array.from(atob($('model').textContent),x=>x.charCodeAt(0))
$('model').remove()
new GLTFLoader().parse(raw.buffer,'',g=>{
  const root=g.scene, mixer=new T.AnimationMixer(root), clip=g.animations[0]
  scene.add(root)
  const flight=root.getObjectByName('Flight')
  const action=mixer.clipAction(clip);action.play().setLoop(T.LoopOnce,1);action.clampWhenFinished=true
  const skel=new T.SkeletonHelper(root)
  skel.material.vertexColors=false;skel.material.color.setHex(0xffdd91);skel.material.toneMapped=false
  skel.material.depthTest=false;skel.material.transparent=true;skel.renderOrder=10
  scene.add(skel);skel.visible=false
  const dots=new T.Points(skel.geometry,new T.PointsMaterial({color:0xfff2cc,size:5,sizeAttenuation:false,depthTest:false,transparent:true,toneMapped:false}))
  skel.add(dots);dots.renderOrder=11
  root.traverse(o=>{if(o.isSkinnedMesh){o.frustumCulled=false;o.material.side=T.DoubleSide}})
  let play=true,f=0,last=performance.now(),rate=1,lock=false
  function toggle(v){play=v;$('run').textContent=v?'暂停':f>=143?'重播':'播放';if(v&&f>=143)f=0}
  $('run').onclick=()=>toggle(!play)
  $('speed').onclick=()=>{rate=rate===1?.5:rate===.5?.25:1;$('speed').textContent=(rate===1?'1.0':rate)+' ×'}
  $('reset').onclick=()=>{home();if(lock)$('still').click();if(skel.visible)$('bones').click();rate=1;$('speed').textContent='1.0 ×';f=0;toggle(true)}
  $('bones').onclick=()=>{skel.visible=!skel.visible
    root.traverse(o=>{if(o.isSkinnedMesh){o.material.color.multiplyScalar(skel.visible?.21:1/.21)}})
    $('bones').setAttribute('aria-pressed',skel.visible)}
  $('still').onclick=()=>{lock=!lock;$('still').setAttribute('aria-pressed',lock)}
  $('scrub').oninput=()=>{f=+$('scrub').value-1;toggle(false)}
  document.addEventListener('keydown',e=>{if(e.code==='Space'){e.preventDefault();toggle(!play)}})
  let pos=new T.Vector3()
  function animate(now){
    const dt=Math.min(.1,(now-last)/1000);last=now
    if(play){f=Math.min(143,f+24*rate*dt);if(f>=143)toggle(false)}
    action.reset().play();mixer.setTime(f/24)
    root.position.set(0,0,0)
    if(lock&&flight){flight.getWorldPosition(pos);root.position.copy(pos).multiplyScalar(-1)}
    const frame=Math.floor(f)+1
    $('cue').textContent=frame<47?'入场':frame<70?'收势':frame<91?'回眸':frame<105?'颔首':'收爪'
    $('tick').textContent=('00'+frame).slice(-3)+' / 144'
    $('scrub').value=frame;orbit.update();canvas.render(scene,camera);requestAnimationFrame(animate)
  }
  requestAnimationFrame(animate)
},err=>{$('cue').textContent='模型加载失败';console.error(err)})
