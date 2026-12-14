import * as T from 'three'
import {GLTFLoader} from 'three/addons/loaders/GLTFLoader.js'
import bytes from './art/yuxie.glb'
import {ease,clamp} from './game'

// Keep the animator's local rotations. Replace only the approach path and
// depth with the coordinates of the bridge in the orthographic game camera.
export function arrival(scene){
 const stage=new T.Group()
 scene.add(stage);stage.visible=false
 let model,mixer,action,flight,head,duration
 const glow=new T.DirectionalLight(0xffa054,2.45)
 glow.position.set(-300,510,-325)
 stage.add(glow)
 const ready=new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset,bytes.byteOffset+bytes.byteLength),'').then(g=>{
  model=g.scene
  stage.add(model)
  model.traverse(o=>{if(o.isSkinnedMesh){o.frustumCulled=false;o.material.side=T.DoubleSide}})
  flight=model.getObjectByName('Flight')
  head=model.getObjectByName('Head')
  if(!flight||!head||g.animations.length!==1)throw new Error('青龙骨架或动画不完整')
  mixer=new T.AnimationMixer(model)
  duration=g.animations[0].duration
  action=mixer.clipAction(g.animations[0]).setLoop(T.LoopOnce,1)
  action.clampWhenFinished=true
  action.play()
 })
 const turn=new T.Quaternion(),response=new T.Quaternion()
 const z=new T.Vector3(0,0,1),y=new T.Vector3(0,1,0)
 let last=-1
 function draw(age,tip){
  stage.visible=true
  const k=ease(age/2.85), stop=ease((age-2.15)/.84)
  // The last beats oscillate within the settling pose, never back to entry.
  const time=age<5.7?age*duration/5.7:duration-.32*(1-Math.cos((age-5.7)*2.18))
  action.reset().play();mixer.setTime(time)
  const lift=flight.position.y
  flight.position.set(0,0,0)
  stage.scale.setScalar(3+103*k)
  stage.position.set(17+322*k-131*Math.sin(Math.PI*k)+29*Math.sin(stop*Math.PI),
                    54+72*k+lift*65*k+45*Math.sin(k*Math.PI),220+470*k)
  if(age<last||age<5.7)response.identity()
  if(age>=5.7){
   const pitch=clamp((tip.y-stage.position.y)/540,-.33,.26)
   const yaw=clamp((465-tip.x)/810,0,.71)
   turn.setFromAxisAngle(y,-yaw).multiply(new T.Quaternion().setFromAxisAngle(z,pitch))
   response.slerp(turn,1-Math.exp(-Math.max(0,age-last)*6))
   head.quaternion.premultiply(response)
  }
  last=age
 }
 return {ready,stage,draw}
}
