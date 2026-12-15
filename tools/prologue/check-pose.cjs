// Check the exported skin at the opening's neutral stage transform.
// The old curl brought the hind palms forward past the shoulders.
const {readFileSync} = require('node:fs')
const {resolve} = require('node:path')
const assert = require('node:assert/strict')
const T = require('three')
const {GLTFLoader} = require('three/examples/jsm/loaders/GLTFLoader.js')

async function check(path) {
  const bytes = readFileSync(path)
  // Node needs only the skeleton and vertices. The WebGL recording loads
  // the embedded PBR images using the browser's real texture decoder.
  const loader = new GLTFLoader().register(() => ({
    name: 'geometryOnly', loadTexture: async () => new T.Texture()
  }))
  const {scene, animations} = await loader.parseAsync(
    bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '')
  const model = new T.Group()
  model.add(scene)
  model.position.set(-.163, .074, -.044)
  model.rotation.set(0, -5 * Math.PI / 180, -3 * Math.PI / 180, 'ZYX')
  model.scale.setScalar(.094)
  const mixer = new T.AnimationMixer(scene)
  const clip = animations[0]
  assert(clip.duration >= 379 / 24 - .0001)
  mixer.clipAction(clip).setLoop(T.LoopOnce, 1).play().clampWhenFinished = true
  const camera = new T.PerspectiveCamera(49, 1, .025, 6)
  const x = name => scene.getObjectByName(name).getWorldPosition(new T.Vector3()).project(camera).x
  // Inspect exported weights as well as tracks. Animated bones that have
  // lost all their vertices on export are invisible during playback.
  const silk=scene.getObjectsByProperty('isSkinnedMesh',true).find(m=>m.material.name==='Silk')
  const {skinIndex,skinWeight}=silk.geometry.attributes
  const used = new Set()
  for(let i=0;i<skinIndex.array.length;i++) {
    if(skinWeight.array[i]>.2) used.add(silk.skeleton.bones[skinIndex.array[i]].name)
  }
  const angles=t=>{
    mixer.setTime(151/24+t)
    return joints.map(b=>b.quaternion.clone())
  }
  const joints=[]
  for(const side of ['R','L']) for(let band=0;band<3;band++) for(let j=0;j<3;j++){
    const bone=scene.getObjectByName('Mane'+side+band+j)
    assert(bone && used.has(bone.name),'missing mane skin '+side+band+j)
    joints.push(bone)
  }
  const start=angles(0), loop=angles(3), pounce=angles(4.55), catchPose=angles(6.25)
  const swing=angles(4.98), recovery=angles(5.32)
  for(let i=0;i<joints.length;i++){
    assert(start[i].angleTo(loop[i])<.01,'idle seam on '+joints[i].name)
    assert(pounce[i].angleTo(catchPose[i])<.018,'branch seam on '+joints[i].name)
    assert(swing[i].angleTo(recovery[i])>.009,'frozen '+joints[i].name)
  }
  console.log(joints.length+' mane joints passed skin, motion and seam checks')
  let checked = 0
  for (const degrees of [-22, -15, 0, 15, 22]) {
    const angle = degrees * Math.PI / 180
    camera.position.set(.94 * Math.sin(angle), .047, .94 * Math.cos(angle))
    camera.lookAt(0, .047, 0)
    camera.updateMatrixWorld()
    mixer.stopAllAction()
    mixer.clipAction(clip).reset().play()
    for (let frame = 151; frame <= 379; frame++) {
      mixer.setTime(frame / 24)
      model.updateMatrixWorld(true)
      const shoulder = Math.min(x('ForeRUpper'), x('ForeLUpper'))
      const paw = Math.max(x('HindRPalm'), x('HindLPalm'))
      assert(paw < shoulder, `hind paw crossed shoulder at frame ${frame}, view ${degrees}°`)
      checked++
    }
  }
  console.log(`${checked} projected poses passed`)
}

check(process.argv[2] || resolve(__dirname, '../../app/src/main/assets/yuxie.glb'))
  .catch(error => { console.error(error.message); process.exitCode = 1 })
