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
