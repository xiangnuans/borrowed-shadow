"""Reopen the authored .blend, check skin weights and compare each GLB motion path."""
from pathlib import Path
from mathutils import Vector
import bpy, math, json, struct
folder=Path(__file__).resolve().parents[1]/'evidence'/'loong'
bpy.ops.wm.open_mainfile(filepath=str(folder/'Yuxie.blend'),load_ui=False,use_scripts=False)
scene=bpy.context.scene
rig,=[o for o in scene.objects if o.type=='ARMATURE']
assert scene.render.fps==24 and scene.frame_end==144 and len(rig.pose.bones)==62
meshes=[o for o in scene.objects if o.parent==rig and o.type=='MESH']
assert len(meshes)==5
for mesh in meshes:
    for v in mesh.data.vertices:
        assert math.isclose(sum(g.weight for g in v.groups),1,abs_tol=1e-4)
    assert mesh.find_armature()==rig
prev={};steps={};stats={}
for f in range(1,145):
    scene.frame_set(f)
    for name in ['Head','Spine.00','Spine.08','Spine.18','Spine.27','Fore.R.Palm','Vibrissa.L.3']:
        pos=rig.pose.bones['Flight'].matrix.inverted()@rig.pose.bones[name].tail
        assert all(math.isfinite(x) for x in pos)
        if name in prev:steps.setdefault(name,[]).append((pos-prev[name]).length)
        prev[name]=pos.copy()
print('RIG CHECK:',len(rig.pose.bones),'bones;',sum(len(m.data.vertices) for m in meshes),'weighted vertices')
for name,path in steps.items():
    assert sum(path)>0.5
    print('Root-relative travel:',name,round(sum(path),3),'max step',round(max(path),3))
def verify(file):
    data=file.read_bytes()
    assert data[:4]==b'glTF'
    size=struct.unpack_from('<I',data,12)[0]
    gltf=json.loads(data[20:20+size])
    def get(i):
        a=gltf['accessors'][i];b=gltf['bufferViews'][a['bufferView']]
        offset=size+28+b.get('byteOffset',0)+a.get('byteOffset',0)
        assert not b.get('byteStride')
        return data[offset:offset+b['byteLength']]
    result={}
    action,=gltf['animations']
    for ch in action['channels']:
        target=ch['target']
        sample=action['samplers'][ch['sampler']]
        result[gltf['nodes'][target['node']]['name'],target['path']]=(get(sample['input']),get(sample['output']))
    assert len(result)==62*3
    return result
fine=verify(folder/'Yuxie.glb')
lite=verify(folder/'Yuxie-lite.glb')
assert fine==lite
print('GLB CHECK: identical sampled animation tracks across both levels of detail')
