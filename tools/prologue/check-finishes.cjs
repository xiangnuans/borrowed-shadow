// Treat the shipped GLB as the source of truth. Blender can show a material
// in the viewport even when the exporter cannot translate its nodes.
const assert = require('node:assert/strict')
const {readFileSync} = require('node:fs')
const {resolve} = require('node:path')
const data = readFileSync(process.argv[2] || resolve(__dirname, '../../app/src/main/assets/yuxie.glb'))
assert.equal(data.toString('ascii',0,4),'glTF')
assert.equal(data.readUInt32LE(8),data.length)
const end = 20+data.readUInt32LE(12)
const doc = JSON.parse(data.toString('utf8',20,end))
const parts = doc.meshes.flatMap(m=>m.primitives)
function finish(name) {
  const p = parts.find(p => doc.materials[p.material].name === name)
  assert(p, 'Missing finish '+name)
  for(const attr of ['POSITION','NORMAL','COLOR_0','JOINTS_0','WEIGHTS_0']) {
    assert(attr in p.attributes, name+' missing '+attr)
  }
  return doc.materials[p.material]
}
function embedded(texture) {
  const id = doc.textures[texture.index].source
  const image = doc.images[id]
  assert.equal(image.mimeType,'image/png')
  const view = doc.bufferViews[image.bufferView]
  const offset = end+8+(view.byteOffset||0)
  assert(offset+view.byteLength<=data.length)
  assert.equal(data.readUInt32BE(offset),0x89504e47)
  assert(data.readUInt32BE(offset+16)>1 && data.readUInt32BE(offset+20)>1)
  return id
}
const jade = finish('Jade')
const copper = finish('Copper')
const silk = finish('Silk')
for(const p of parts) {
  if(doc.materials[p.material].normalTexture) assert('TEXCOORD_0' in p.attributes)
}
assert.notEqual(embedded(jade.normalTexture),embedded(silk.normalTexture))
embedded(copper.normalTexture)
assert.notEqual(embedded(jade.pbrMetallicRoughness.metallicRoughnessTexture),
  embedded(copper.pbrMetallicRoughness.metallicRoughnessTexture))
for(const name of ['Honey','Lacquer','Spark']) finish(name)
console.log('Embedded textures and finishes verified',doc.images.length,'images,',
  parts.reduce((n,p)=>n+doc.accessors[p.indices].count/3,0),'triangles')
