"""Close-up surface and grooming details for the skinned Spatial model.
Executed by atelier.py with its local geometry and rig helpers.
"""
import numpy as np
patina_rng=random.Random(827)
jade_colours=['344E42','394E43','43594C','314D46','426153','263C38']
for m,h in zip(jade+[skin,buff,horn,gold]+red,
               jade_colours+['101D19','CAA06A','764725','CC9655',
                              '75200F','9A3518','44100A','862514','CA5824','52170B']):
    m.diffuse_color=rgb(h)
colours={}
combed_uv={}
umber=material('旧金','85532F',.64)
rim=material('磨痕','C29256',.64)
# Independent random stream keeps the body and both bridge takes reproducible.
def painted_patch(n,k,point,shade,w,finish,flip=False,loop=False):
    g=batches["青龙 · LOD"]
    first=len(g.v)
    width=k if loop else k+1
    for i in range(n+1):
        for j in range(width):
            t=i/n;v=j/k
            idx=g.point(point(t,v),w)
            colours[idx]=shade(t,v)
            if loop and finish in red:
                combed_uv[idx]=(t,v)
    for i in range(n):
        for j in range(k):
            a=first+i*width+j;b=first+i*width+(j+1)%width
            face=(a,b,b+width,a+width)
            g.face(face[::-1] if flip else face,finish(i,j) if callable(finish) else finish)

def armour(d,a,r,l,m):
    # A convex shoulder, recessed gilt lip and dark return edge give each
    # scute a distinct silhouette even without realtime shadow maps.
    near=d<5.7
    rows=[0,.30,.55,.77,.92,.985,1] if near else [0,.46,.83,.97,1]
    n=len(rows)-1
    k=6 if near else 4
    wear=patina_rng.uniform(.65,1.3)
    offset=patina_rng.uniform(-.012,.012)
    def plate(t,v):
        u=rows[round(t*n)];s=2*v-1
        x=d+l*(u-.47*s*s*u*u+.12*s*s*(1-u))
        bevel=.054 if u==1 else 0
        h=r*(.010+.169*u+.048*sin(pi*u)-.057*s*s+.021*(1-abs(s))**3-bevel)
        return flank(x,a+.244*s+offset*u,h)
    def paint(t,v):
        u=rows[round(t*n)];s=abs(v*2-1)
        valley=.26+.74*smooth(.06,.76,u)
        value=valley*(1.13-.55*s*s+.17*(1-s)**5)*patina_rng.uniform(.84,1.14)
        if u>.96:
            return tuple(x*wear*(.39 if u==1 else .95) for x in rim.diffuse_color[:3])
        if u>.83 and patina_rng.random()<.13:
            return tuple((x*.54+y*.46*wear)*value for x,y in zip(m.diffuse_color[:3],rim.diffuse_color[:3]))
        return tuple(x*value for x in m.diffuse_color[:3])
    painted_patch(n,k,plate,paint,body_w,lambda i,j: rim if i==n-1 else m)

def molten_eye(s,eye,lid):
    # Iris on a shallow dome; a raised almond pupil follows its curvature.
    out=V((.427,s*.904,0));across=V((.904,-s*.427,0));up=V((0,0,1))
    origin=V((.665,s*.526,.104))
    def lens(x,z,depth=0):
        return origin+across*(x*.137)+up*(z*.119)+out*(.041+.033*(1-x*x-z*z)+depth)
    def iris(t,v):
        r=.005+.995*t
        return lens(r*cos(tau*v),r*sin(tau*v))
    def streak(t,v):
        a=tau*v
        light=.51-.37*sin(a)
        fibre=.68+.24*sin(39*a+t)+.14*cos(21*a-2*t)+.14*cos(63*a)
        edge=.09+.91*(1-smooth(.69,1,t))
        value=(.28+.79*sin(pi*t)**.6)*light*edge*fibre
        return (value,.326*value**1.4,.037*value)
    painted_patch(7,64,iris,streak,eye,amber,flip=s<0,loop=True)
    def pupil(t,v):
        z=(2*t-1)*.89
        x=.202*(2*v-1)*sin(pi*t)**.76+.022*z
        return lens(x,z,.004+.004*sin(pi*t))
    painted_patch(14,4,pupil,lambda t,v:(.006,.002,.001),eye,coal,flip=s>0)
    for x,z,sz in [(.20,.32,.014),(.36,.20,.004),(-.36,-.59,.004)]:
        pos=lens(x,z,.009)
        oval(pos,(sz,.62*sz,sz),catch,eye,k=14)

def groom(s,mane):
    # Locks leave the crown, sweep around the ear, then lift in the wake.
    # Each tuft has its own spine and fine, offset guard hairs.
    rng=random.Random(193 if s<0 else 487)
    for j in range(21):
        a=j/20
        root=-.08+rng.uniform(-.24,.14)
        height=.49-.75*a
        length=1.93+1.03*rng.random()+.22*sin(pi*a)
        roll=rng.random()*tau
        lift=.04+.49*(1-a)+rng.uniform(-.22,.28)
        sway=.12+.105*rng.random()
        width=.062+.053*rng.random()
        layer=.16+.176*sin(pi*a)+rng.uniform(-.04,.09)
        def centre(t):
            return V((root-length*t,
                s*(layer+.26*sin(t*pi)+.18*t+.103*t*cos(t*tau+roll)),
                height+lift*t+(.45-.68*a)*sin(pi*t)+sway*t*sin(9.3*t+roll)))
        def flow_locks(p):
            return blend([head,mane],(-p.x-.035)*.85)
        def radius_at(t):
            return width*(.014+(1-t)**.66*(.47+.83*sin(t*pi)))*(.12+.88*smooth(0,.18,t))
        def lock(t,v):
            angle=tau*v
            r=radius_at(t)
            return centre(t)+V((.13*r*sin(angle),r*.72*cos(angle),r*sin(angle)))
        base=red[[0,1,3,5,1,2,3][j%7]]
        def tint(t,v):
            gain=(.16+.94*sin(pi*t)**.66)*(.65+.33*cos(tau*v*3+.37*j))
            return tuple(x*gain for x in base.diffuse_color[:3])
        painted_patch(19,7,lock,tint,flow_locks,base,flip=True,loop=True)
        for h in range(5):
            z=rng.uniform(-1,1)
            end=rng.uniform(.92,1.065)
            wave=rng.random()*tau
            strand=[]
            for i in range(10):
                t=i/9
                r=radius_at(t)
                v=centre(t*end)
                v.y+=s*(r*(.87-.25*z*z)+t*.045*sin(wave+t*6))
                v.z+=r*z+t*t*.047*cos(t*7+wave)
                strand.append((*v,(.006 if h%3 else .011)*(1-t)**.75+.0004))
            tube(strand,red[[4,1,0,2,1][h]],flow_locks,5,2,.64)
    # Fine tapered ribbons rise above the main locks. The resting positions
    # run along the crest and the vertices have the same skin weights as its roots.
    for j in range(9):
        z=.39+.063*j
        length=1.96+.77*rng.random()
        phase=j*.76
        for f in range(10):
            height=z+.09*rng.random()
            length_f=length+rng.uniform(-.19,.14)
            def fibre(t,v):
                w=(.022 if f<4 else .008)*(.021+sin(t*pi)**.67)*(v-.5)
                y=.195+.24*sin(pi*t)+.135*sin(phase)+.12*t*sin(7*t+phase)+f*.017
                h=.36+(.12+height*.44)*sin(t*pi*.89)+.21*t+.185*t*sin(9*t+phase)
                h+=.18*sin(4*t)*sin(phase)+t*(height-.61)+w
                return V((-.05-length_f*t,s*y,h))
            tone=red[[0,1,3,2,4][f%5]]
            def dye(t,v):
                return tuple(x*(.22+sin(pi*t)**.53) for x in tone.diffuse_color[:3])
            painted_patch(21,1,fibre,dye,flow_locks,tone,flip=s==1)

def crest(s,egg,line,ear,brow):
    # Overlapping fan plates underneath the sideburns, with a gilded return
    # that follows the moving ear instead of floating above it.
    for j in range(4):
        z=.04-.086*j
        y=.61+.017*j
        line([(.33,y-.18,z,.018),(.12,y-.032,z-.03,.105),(-.13,y,z,.104),
              (-.39-.06*j,y+.085,z+.09,.049),(-.66-.094*j,y+.14,z+.26,.001)],jade[3-j],head,15,5,.62)
        line([(.23,y-.07,z-.056,.001),(.058,y+.051,z-.086,.014),
              (-.135,y+.077,z-.058,.009),(-.401,y+.116,z+.051,.001)],umber,head,9,6)
    line([(.11,.37,.132,.006),(-.13,.642,.131,.125),(-.54,.81,.167,.185),
          (-.99,.874,.334,.127),(-1.324,.895,.595,.079),(-1.52,.839,.906,.002)],jade[0],ear,20,6,.56)
    line([(-.23,.734,.129,.012),(-.496,.906,.19,.118),(-.9,.964,.29,.109),
          (-1.26,.955,.552,.056),(-1.462,.906,.812,.002)],horn,ear,17,6,.68)
    for j in range(3):
        z=.061*j
        line([(-.067,.609,.146,.001),(-.489,.963,.078+z,.021),(-.82,1.023,.184+z,.017),
              (-1.14,1.016,.388+z,.009),(-1.412,.943,.74,.001)],buff if j==2 else jade[j],ear,8,5)
    # Raised temple arches and small, asymmetric scales over the bridge.
    for i in range(4):
        x=.229+.132*i
        line([(x+.178,.017,.50-.066*i,.002),(x+.107,.17,.513-.064*i,.046),
              (x-.049,.334,.423-.047*i,.071),(x-.295,.438,.422-.031*i,.027),
              (x-.505,.416,.598-.073*i,.001)],jade[(i+2)%5],head,15,6,.82)
        line([(x+.153,.063,.512-.061*i,.001),(x+.053,.263,.497-.058*i,.008),
              (x-.152,.417,.439-.036*i,.014),(x-.398,.449,.509-.051*i,.001)],rim,head,8,5)
    for i in range(6):
        x=.931+.143*i
        y=.175+.015*sin(i*2)
        z=.184-.026*i+.034*max(i-3,0)
        egg(x,y,z,.12,.107,.049,jade[(i+1)%6],head,.29,-.23,20)
        line([(x+.104,y-.056,z+.006,.003),(x+.064,y+.048,z+.041,.011),
              (x-.034,y+.108,z+.048,.008),(x-.104,y+.147,z+.052,.001)],umber,head,7,4)
    line([(.83,.344,.082,.009),(.964,.346,.071,.021),(1.041,.31,.134,.012),
          (.99,.284,.224,.005)],gold,brow,10,6)
    for i in range(4):
        egg(1.69+i*.068,.117+.048*sin(i*.98),.12-i*.040,.115,.098,.053,
            jade[2+i%3],head,.24*i,-.32,18)
    # Soften the nasal tip and carry the cheek pattern to the base of the whisker.
    for i in range(3):
        egg(1.73+.063*i,.28-.036*i,-.101,.117,.066,.079,jade[2+i],head,.18,-.65,18)
    line([(1.407,.224,-.121,.011),(1.665,.327,-.106,.046),(1.848,.281,-.086,.035),
          (1.973,.115,-.125,.021),(1.97,.0,-.12,.001)],jade[4],head,12,6)
    line([(1.432,.298,-.132,.001),(1.713,.354,-.149,.011),
          (1.872,.292,-.122,.008),(1.961,.142,-.139,.001)],umber,head,10,5)

def finish_materials(mesh,g):
    # Periodic pitting and tool marks in rest-space UVs. Bake as ordinary
    # glTF textures so all of the relief moves with the skin on device.
    N=384
    random_field=np.random.default_rng(318)
    v,u=np.mgrid[0:N,0:N]/N
    def noise(size):
        grid=random_field.standard_normal((size,size))
        x=u*size;y=v*size
        i=x.astype(int);j=y.astype(int)
        a=x-i;b=y-j
        a=a*a*(3-2*a);b=b*b*(3-2*b)
        return ((1-b)*((1-a)*grid[j,i]+a*grid[j,(i+1)%size])+
                b*((1-a)*grid[(j+1)%size,i]+a*grid[(j+1)%size,(i+1)%size]))
    broad=noise(9);fine=noise(74)
    pits=np.maximum(0,noise(108)-1.05)
    cut=np.sin(tau*(21*v+6*u)+.4*broad+.13*fine)
    height=.21*broad+.094*noise(40)+.052*fine-.17*pits-.082*np.maximum(0,cut-.82)*5
    dx=np.roll(height,1,1)-np.roll(height,-1,1)
    dy=np.roll(height,1,0)-np.roll(height,-1,0)
    norm=np.sqrt(1+dx**2+dy**2)
    def texture(name,channels):
        im=bpy.data.images.new(name,width=N,height=N,alpha=False)
        im.colorspace_settings.name='Non-Color'
        pixels=np.stack([*channels,np.ones_like(u)],axis=-1)
        im.pixels.foreach_set(np.clip(pixels,0,1).astype('float32').ravel())
        im.update();im.pack()
        return im
    relief=texture('Peened relief',(.5+.5*dx/norm,.5+.5*dy/norm,.5+.5/norm))
    # Striations follow each lock from root to tip. Keep this subtle enough
    # to filter into a broad satin highlight in the distant river shot.
    strand=np.sin(tau*(48*v+.23*np.sin(tau*u)+.12*np.sin(3*tau*u+tau*v*2)))
    strand+=.53*np.sin(tau*(89*v+.5*np.sin(tau*u+tau*v*4)))
    slope=.34*strand+.04*fine
    satin=texture('Groom flow',(.5+.009*broad,.5+.5*slope,.5+.5*np.sqrt(1-np.minimum(.99,slope*slope))))
    uv=mesh.uv_layers.new(name='Carving')
    colors=mesh.color_attributes["Enamel"]
    coords=[]
    for loop in mesh.loops:
        x,y,z=g.v[loop.vertex_index]
        coords.extend(combed_uv.get(loop.vertex_index,(1.58*x+.59*y,1.72*z-.97*y+.31*x)))
    uv.data.foreach_set('uv',coords)
    finishes=[material("Jade","FFFFFF",.25,.39),material("Copper","FFFFFF",.61,.33),
              material("Honey","FFFFFF",.06,.24),material("Spark","FFF5C0",.04,.19,lit=1.1),
              material("Silk","FFFFFF",.09,.54),material("Lacquer","FFFFFF",.02,.19)]
    for i,m in enumerate(finishes):
        mesh.materials.append(m)
        t=m.node_tree
        shader=t.nodes.get('Principled BSDF')
        vert=t.nodes.new('ShaderNodeVertexColor');vert.layer_name=colors.name
        t.links.new(vert.outputs['Color'],shader.inputs['Base Color'])
        if i==2:
            shader.inputs['Emission Color'].default_value=rgb('C36C18')
            shader.inputs['Emission Strength'].default_value=.056
        if i>1 and i!=4:continue
        normal=t.nodes.new('ShaderNodeNormalMap')
        normal.inputs['Strength'].default_value=.98 if i==0 else .67 if i==4 else .83
        img=t.nodes.new('ShaderNodeTexImage');img.image=satin if i==4 else relief
        t.links.new(img.outputs['Color'],normal.inputs['Color'])
        t.links.new(normal.outputs['Normal'],shader.inputs['Normal'])
        if i==4:continue
        rough=(.391 if i==0 else .351)+.073*broad+.072*fine+.16*pits
        metal=(.24 if i==0 else .61)+.059*broad-.087*pits
        img=t.nodes.new('ShaderNodeTexImage')
        img.image=texture(m.name+' roughness',(np.ones_like(u),rough,metal))
        channels=t.nodes.new('ShaderNodeSeparateColor')
        t.links.new(img.outputs['Color'],channels.inputs['Color'])
        t.links.new(channels.outputs['Green'],shader.inputs['Roughness'])
        t.links.new(channels.outputs['Blue'],shader.inputs['Metallic'])
    def index(m):
        if m==amber:return 2
        if m==catch:return 3
        if m in red:return 4
        if m in (coal,velvet):return 5
        return int(m.metallic>.5)
    mesh.polygons.foreach_set('material_index',[index(m) for m in g.m])
    shades=[]
    for face,m in zip(g.f,g.m):
        for idx in face:
            c=colours.get(idx)
            if c is None:
                x,y,z=g.v[idx]
                depth=.85+.13*sin(16*x+6*y-5*z)+.093*sin(66*z+41*x)
                if m in jade or m==buff:
                    depth*=.68+.32*smooth(-.22,.32,z)
                    depth*=1-.57*exp(-((x-.55)/.21)**2-((z-.12)/.13)**2)
                if m in (buff,horn):depth*=.74+.21*cos(29*x+7*z)
                c=tuple(ch*depth for ch in m.diffuse_color[:3])
            assert len(c)==3
            shades.extend((*c,1))
    colors.data.foreach_set("color",shades)
