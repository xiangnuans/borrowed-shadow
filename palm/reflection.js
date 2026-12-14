import * as T from 'three'
// Reflect the boat, cabin lights, petals and stalks across their own local
// waterlines. Their vertical roots differ because the camera is orthographic.
export function mirror(renderer,camera,scene){
 const target=new T.WebGLRenderTarget(800,450,{depthBuffer:true})
 const mirrorScene=new T.Scene()
 const material=new T.ShaderMaterial({
  depthWrite:false,depthTest:false,transparent:true,
  uniforms:{map:{value:target.texture},time:{value:0}},
  vertexShader:`
    varying vec2 st;
    void main(){st=uv;gl_Position=vec4(position.xy,0.,1.);}
  `,
  fragmentShader:`
    varying vec2 st;uniform sampler2D map;uniform float time;
    float noise(float a){return fract(sin(a*31.5)*4833.21);}
    void main(){
     if(st.y>.55)discard;
     float j=st.y*370., x=st.x*65.;
     float k=noise(floor(j));
     float a=sin(j*.72+x*.3+time*2.2)+sin(j*.33-x*.66-time*2.)+.75*sin(j*1.31+x*.86+time*3.);
     float b=sin(j*4.4+x+.5*time)+(k-.5)*3.;
     vec2 uv=st+vec2(a*.004+b*.005,(a+b)*.0036);
     vec4 r=texture2D(map,uv);
     float strength=(.43+.13*a+.085*b)*smoothstep(.0,.17,st.y);
     vec3 c=r.rgb*vec3(.86,.95,.88)+vec3(.002,.016,.018);
     gl_FragColor=vec4(c,clamp(strength,.09,.68)*r.a);
     #include <colorspace_fragment>
    }
  `
 })
 mirrorScene.add(new T.Mesh(new T.PlaneGeometry(2,2),material))
 return function render(t,dragon,objects){
  const active=dragon.visible;dragon.visible=false
  // Use a parent transform so heel, yaw, pitch and opening flowers all reflect.
  const saved=objects.map(o=>{
    o.updateMatrix();const m=o.matrix.clone()
    o.matrixAutoUpdate=false
    const reflect=new T.Matrix4().makeScale(1,-.84,1)
    reflect.setPosition(0,1.84*o.position.y-3,0)
    o.matrix.premultiply(reflect);o.matrixWorldNeedsUpdate=true
    return m
  })
  renderer.setRenderTarget(target);renderer.render(scene,camera)
  renderer.setRenderTarget(null)
  objects.forEach((o,i)=>{o.matrix.copy(saved[i]);o.matrixAutoUpdate=true;o.matrixWorldNeedsUpdate=true})
  dragon.visible=active
  material.uniforms.time.value=t
  renderer.render(mirrorScene,camera)
  renderer.autoClear=false;renderer.render(scene,camera);renderer.autoClear=true
 }
}
