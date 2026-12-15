// Run after Take.java. Check the actual exported claw against the wooden deck
// while the pearl moves, independently of the transform math in OpeningStance.
const {readFileSync} = require('node:fs')
const assert = require('node:assert/strict')
const T = require('three')
const {GLTFLoader} = require('three/examples/jsm/loaders/GLTFLoader.js')

async function check() {
  const bytes = readFileSync('app/src/main/assets/yuxie.glb')
  // Node needs only the skeleton and vertices. The WebGL recording loads
  // the embedded PBR images using the browser's real texture decoder.
  const loader = new GLTFLoader().register(() => ({
    name: 'geometryOnly', loadTexture: async () => new T.Texture()
  }))
  const {scene, animations} = await loader.parseAsync(
    bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '')
  const actor = new T.Group()
  actor.add(scene)
  const mixer = new T.AnimationMixer(scene)
  mixer.clipAction(animations[0]).play()
  const copper = scene.getObjectsByProperty('isSkinnedMesh', true).find(m => m.material.name === 'Copper')
  const indices = copper.geometry.attributes.skinIndex
  const palm = copper.skeleton.bones.findIndex(b => b.name === 'ForeRPalm')
  const vertices = Array.from({length:indices.count}, (_,i) => i).filter(i => indices.getX(i) === palm)
  assert(vertices.length > 0)
  function point(i) {
    const p = new T.Vector3().fromBufferAttribute(copper.geometry.attributes.position, i)
    return copper.applyBoneTransform(i,p).applyMatrix4(copper.matrixWorld)
  }
  for(const route of ['dodge','steal']) {
    const {frames} = JSON.parse(readFileSync('evidence/spark/'+route+'.json'))
    let index, origin, maxSlide=0, minHeight=Infinity, lift=0, samples=0
    for(const [act,,data] of frames) {
      if(act === 'CROSS') break
      const [x,y,z,pitch,yaw,scale,contact] = data.slice(16)
      actor.position.set(x,y,z)
      actor.rotation.set(0,T.MathUtils.degToRad(yaw),T.MathUtils.degToRad(pitch),'ZYX')
      actor.scale.setScalar(scale)
      mixer.setTime(data[6])
      actor.updateMatrixWorld(true)
      if(!origin) {
        index=vertices.reduce((a,b) => point(a).y < point(b).y ? a : b)
        origin=point(index)
      }
      const tip=point(index)
      for(const i of vertices) minHeight=Math.min(minHeight,point(i).y+.209)
      if(contact >= .9999) {
        maxSlide=Math.max(maxSlide,tip.distanceTo(origin))
        samples++
      }
      if(act==='POUNCE') lift=Math.max(lift,tip.y-origin.y)
    }
    console.log(route, {samples,maxSlide,minHeight,lift})
    assert(samples>60 && maxSlide<.002 && Math.abs(origin.y+.209)<.003)
    assert(minHeight>-.002 && lift>.05)
  }
}
check().catch(error=>{ console.error(error); process.exitCode=1 })
