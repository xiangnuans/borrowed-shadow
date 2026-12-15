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
lip=material('风化骨色','946D42',.19)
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
    rows=[0,.30,.55,.77,.90,.963,1] if near else [0,.46,.83,.97,1]
    n=len(rows)-1
    k=6 if near else 4
    wear=patina_rng.uniform(.82,1.45)
    offset=patina_rng.uniform(-.012,.012)
    # A few dents break the silhouette on the most exposed plate edges.
    nick=patina_rng.uniform(-.73,.73)
    depth=patina_rng.choice([.0,.0,.019,.036,.066])
    def plate(t,v):
        u=rows[round(t*n)];s=2*v-1
        x=d+l*(u-.47*s*s*u*u+.12*s*s*(1-u))
        chip=depth*exp(-((s-nick)/.24)**2)*smooth(.69,1,u)
        x-=l*chip*1.32
        bevel=(.054 if u==1 else 0)+chip
        h=r*(.010+.169*u+.048*sin(pi*u)-.057*s*s+.021*(1-abs(s))**3-bevel)
        return flank(x,a+.244*s+offset*u,h)
    def paint(t,v):
        u=rows[round(t*n)];s=abs(v*2-1)
        valley=.26+.74*smooth(.06,.76,u)
        value=valley*(1.13-.55*s*s+.17*(1-s)**5)*patina_rng.uniform(.84,1.14)
        if u>.96:
            rub=patina_rng.random()**.9
            gain=(.28 if u==1 else 1.0)*wear*(.59+.58*rub)
            return tuple((x*rub+y*(1-rub))*gain for x,y in zip(rim.diffuse_color[:3],m.diffuse_color[:3]))
        if u>.83 and patina_rng.random()<.18:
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
        light=.37-.23*sin(a)
        fibre=.68+.24*sin(39*a+t)+.14*cos(21*a-2*t)+.14*cos(63*a)
        edge=.09+.91*(1-smooth(.69,1,t))
        value=(.28+.79*sin(pi*t)**.6)*light*edge*fibre
        return (value,.326*value**1.4,.037*value)
    painted_patch(7,64,iris,streak,eye,amber,flip=s<0,loop=True)
    def pupil(t,v):
        z=(2*t-1)*.89
        x=.176*(2*v-1)*sin(pi*t)**.76+.022*z
        return lens(x,z,.004+.004*sin(pi*t))
    painted_patch(14,4,pupil,lambda t,v:(.006,.002,.001),eye,coal,flip=s>0)
    for x,z,sz in [(.19,.18,.011),(.29,.095,.0038),(-.36,-.59,.004)]:
        pos=lens(x,z,.009)
        oval(pos,(sz,.62*sz,sz),catch,eye,k=14)

def groom(s,mane):
    """A dense undercoat and separated lock ends share three flexible spines."""
    rng=random.Random(193 if s<0 else 487)
    chains=[]
    for band,z in enumerate([.65,.23,-.13]):
        chain=[head,mane]
        for j in range(3):
            x=-.61-.73*j
            name=bone(f'{mane}.{band}.{j}',(x,s*.58,z),(x-.73,s*.59,z),chain[-1])
            chain.append(name)
        chains.append(chain)

    for j in range(37):
        a=j/36
        band=min(2,int(a*3))
        root=.082-rng.random()*.27
        height=.565-.88*a+rng.uniform(-.066,.061)
        layer=.265+.176*sin(pi*a)+rng.uniform(-.038,.075)
        length=2.17+1.09*rng.random()+.12*sin(pi*a)
        phase=6.7*a+rng.uniform(-1.09,1.08)
        lift=.397-.49*a+rng.uniform(-.18,.19)
        width=rng.uniform(.056,.105)
        def centre(t):
            # Long s-curves, splitting into tighter individual waves at the ends.
            z=height+lift*t+(.42-.61*a)*sin(pi*t)+.179*sin(8*t+phase)*t
            z+=.082*sin(14.3*t+phase*1.53)*t*t+.05*sin(19*t+phase)*t*t*t
            y=layer+.31*sin(2.35*t)+.13*t*sin(7.1*t+phase)
            return V((root-length*t,s*y,z))
        def weights(p):
            d=-p.x
            return blend(chains[band],(d+.02)/.53 if d<.51 else 1+(d-.51)/.73)
        def radius_at(t):
            return width*(.006+(1-t)**.91*(.42+1.16*sin(t*pi)))*(.09+.91*smooth(0,.12,t))
        def lock(t,v):
            angle=tau*v
            r=radius_at(t)
            return centre(t)+V((.08*r*sin(angle),r*.74*cos(angle),r*sin(angle)))
        base=red[[0,1,3,5,1,2,3][j%7]]
        def tint(t,v):
            gain=(.23+.82*sin(pi*t)**.7)*(.65+.24*cos(tau*v*3+.37*j))
            return tuple(x*gain for x in base.diffuse_color[:3])
        painted_patch(24,6,lock,tint,weights,base,flip=True,loop=True)
        # Stagger the tips, not the roots. Keep wisps on the outer surface
        # of each lock and taper to subpixel width rather than ending square.
        for h in range(12):
            z=rng.uniform(-1,1)
            end=rng.uniform(.88,1.12)
            wave=rng.random()*tau
            spread=rng.uniform(.034,.124)
            strand_width=rng.uniform(.004,.012) if h<10 else .019
            tone=red[[4,1,0,2,1,0,3,1,4,2,0,1,3][h]]
            def fibre(t,v):
                p=centre(t*(1+(end-1)*t*.77))
                r=radius_at(t)
                w=strand_width*(v-.5)*(.015+(1-t)**.54*(.66+1.2*sin(t*pi)))
                p.y+=s*(r*(.93-.43*z*z)+t*.053*sin(wave+t*6)+.026*t+w*.31) * (-1 if h in (2,5,8) else 1)
                p.z+=r*z+t*t*spread*cos(t*11+wave)+w
                return p
            def dye(t,v):
                gain=(.22+.94*sin(pi*t)**.61)*(.69+.25*cos(wave+t*5))
                return tuple(x*gain for x in tone.diffuse_color[:3])
            painted_patch(23,1,fibre,dye,weights,tone,flip=s==1)

def flutter(side,s,frame,clock,accents):
    # Advect the impulses along each tuft in local coordinates. Each joint
    # rotates relative to its parent, so use differences, not summed waves.
    for band in range(3):
        last_y=last_z=0
        for j in range(3):
            delay=(.092+.026*band)*(j+1)
            t=(clock-delay)*tau/3
            phase=.93*band+s*.26
            strength=(j+1)*.34
            lift,lateral=accents(clock-delay)
            y=strength*(.11*sin(2*t+phase)+.057*sin(4*t-phase)+lift)
            z=strength*(s*.073*sin(2*t-.6*phase)+lateral)
            turn(f'Mane.{side}.{band}.{j}',rot(s*.023*sin(2*t+phase),y-last_y,z-last_z),frame)
            last_y,last_z=y,z

def carve(s,egg,line,brow):
    """Bony orbit, flared cheek, broken bridge, hanging lip and jaw scales."""
    # Recess the eyeball visually using a dark inner ring and a raised rim.
    line([(.27,.506,.189,.002),(.407,.578,.076,.058),(.572,.573,-.012,.048),
          (.717,.531,-.007,.032),(.82,.419,.056,.018),(.90,.339,.11,.003)],skin,head,14,6)
    line([(.19,.475,.122,.007),(.383,.56,.039,.079),(.536,.581,-.035,.044),
          (.69,.554,-.057,.042),(.805,.429,.006,.026),(.971,.326,.052,.004)],jade[1],head,16,7)
    line([(.21,.559,.097,.001),(.379,.621,.044,.009),(.51,.616,-.011,.012),
          (.672,.587,-.023,.007),(.784,.472,.02,.002)],umber,head,9,5)
    line([(.03,.47,.263,.016),(.29,.502,.274,.133),(.472,.526,.272,.121),
          (.653,.486,.249,.083),(.798,.411,.156,.081),(.974,.277,.079,.011)],jade[5],brow,18,6)
    # Sweep the eyebrow up in short jagged bronze flames; keep the inner
    # corner low and the outer arch clear of the pupil.
    for j in range(7):
        a=j/6
        u=.375+.38*a
        y=.63-.093*a
        z=.30+.058*sin(pi*a)-.118*a
        h=.23+.105*sin(pi*a)+.043*cos(17*a)
        line([(u+.09,y-.146,z-.052,.009),(u+.008,y-.022,z+.012,.065),
              (u-.122,y+.041,z+.068,.082),(u-.249,y+.055,z+.105,.059),
              (u-.373,y+.032,z+.128+.037*sin(j),.031),(u-.491,y-.03,z+h,.001)],
              [umber,horn,umber,horn,horn,umber,horn][j],brow,13,6,.81)
        line([(u+.06,y-.021,z-.009,.002),(u-.07,y+.10,z+.046,.013),
              (u-.21,y+.119,z+.088,.009),(u-.34,y+.074,z+.136,.002)],rim,brow,7,5)
    # Shingled cheek covers, wider on the zygomatic arch than on the muzzle.
    def shield(x,y,z,l,h,angle,m,parent):
        def panel(t,v):
            a=2*v-1
            d=t-.25*a*a*t*t
            dome=sin(pi*t)**.61*(1-.68*a*a)
            return V((x-l*d,s*(y+.084*dome-.039*a*a+.022*d),
                      z+h*a*(.41+.59*sin(pi*t)**.7)+angle*d-.052*sin(pi*d)))
        def enamel(t,v):
            gain=(.37+.73*sin(pi*t)**.5)*(1-.49*(2*v-1)**2)
            k=.48 if t>=.89 and v>.13 and v<.88 else 0
            return tuple(gain*((1-k)*c+k*b) for c,b in zip(m.diffuse_color[:3],umber.diffuse_color[:3]))
        painted_patch(10,6,panel,enamel,parent,m,flip=s>0)
    for j in range(5):
        a=j/4
        shield(.756-.156*j,.523+.079*sin(a*2.6),-.075+.04*a,.39+.15*a,.129+.047*a,
               .054+.17*a,jade[(1+j)%5],head)
    for j in range(4):
        a=j/3
        shield(.54-.18*j,.504+.075*sin(2.8*a),-.141-.045*a,.46,.112,.054+.08*a,jade[j],head)
    for j in range(6):
        x=.993+.149*j
        shield(x,.372-.067*sin(j*.56),.041-.026*j+.027*max(j-3,0),
               .27,.112,.10,jade[(4+j)%6],head)
    # Crown scales stack up the midline, disappearing under the horn bases.
    for j in range(4):
        x=.71-.174*j
        z=.38+.168*sin((j+.1)*.53)
        line([(x+.103,.014,z-.037,.009),(x,.081,z+.022,.061),
              (x-.114,.159,z+.049,.076),(x-.203,.249,z+.029,.051),
              (x-.272,.316,z+.093,.003)],jade[(3+j)%5],head,15,5)
    # A shaded lip with a recurved corner. The lower half is skinned to the jaw.
    # Sweep through the centre plane so there are no open caps on the lips.
    def lip_curve(half,*args):
        if s<0:
            tube(half+[(x,-y,z,r) for x,y,z,r in reversed(half[:-1])],*args)
    lip_curve([(.215,.49,-.133,.012),(.45,.477,-.155,.065),(.72,.38,-.159,.069),
          (.966,.338,-.171,.062),(1.105,.342,-.21,.055),(1.354,.326,-.241,.047),(1.63,.317,-.217,.064),(1.784,.302,-.226,.068),
          (1.90,.236,-.23,.056),(1.96,.131,-.206,.061),(1.97,0,-.193,.057)],lip,head,19,7,.86)
    lip_curve([(.393,.476,-.185,.011),(.679,.39,-.244,.038),(.966,.329,-.338,.048),
          (1.302,.303,-.378,.049),(1.618,.302,-.362,.061),(1.847,.224,-.307,.046),
          (1.91,0,-.283,.045)],lip,jaw,15,7)
    for j in range(6):
        x=.891+.164*j
        shield(x,.281+.047*exp(-((x-.87)/.18)**2),-.318-.064*sin(j*.55),.252,.103,
               .015+.04*sin(j),buff,jaw)
    for j in range(4):
        x=1.14+.147*j
        line([(x,.14,-.391,.024),(x-.042,.214,-.468,.072),(x-.171,.243,-.515,.045),
              (x-.309,.242,-.533-.044*j,.001)],buff,jaw,10,5)
    # The muzzle rolls into the lip and around the nasal cavity.
    for i in range(5):
        a=i/4
        x=1.11+.158*i
        shield(x,.316-.007*i,-.10-.029*sin(6*a),.232,.091,
               -.005+.097*sin(a*pi),jade[(2+i)%5],head)
    lip_curve([(1.566,.242,.011,.01),(1.693,.283,-.029,.058),(1.83,.302,-.083,.06),
          (1.935,.19,-.087,.057),(1.957,.084,-.092,.046),(1.956,0,-.094,.05)],jade[1],head,16,7)
    line([(1.549,.231,.056,.007),(1.707,.238,.157,.071),(1.816,.206,.154,.074),
          (1.936,.135,.082,.049),(1.952,.056,-.031,.008)],jade[2],head,17,7)
    line([(1.658,.317,.098,.007),(1.722,.361,.153,.028),(1.837,.34,.136,.025),
          (1.914,.308,.048,.014),(1.889,.30,.013,.002)],umber,head,14,7)
    if s<0:
        oval((1.863,0,-.038),(.139,.199,.148),jade[2],head,(0,.28,0),30)
    # Nose bridge, fractured central ridge and two hornlets over the brow.
    for j in range(4):
        x=.98-.18*j
        line([(x+.05,.05,.20+.067*j,.034),(x,.17,.24+.066*j,.076),
              (x-.12,.252,.25+.078*j,.064),(x-.26,.267,.334+.097*j,.004)],jade[1+j],head,14,6)
    line([(.593,.224,.327,.032),(.466,.319,.479,.084),(.408,.332,.617,.046),
          (.414,.328,.743,.001)],horn,head,14,6)

def crest(s,egg,line,ear,brow):
    # Overlapping fan plates underneath the sideburns, with a gilded return
    # that follows the moving ear instead of floating above it.
    carve(s,egg,line,brow)
    for j in range(3):
        z=.04-.099*j
        y=.61+.017*j
        line([(.20,y-.18,z,.018),(.05,y-.032,z-.03,.105),(-.13,y,z,.104),
              (-.39-.06*j,y+.085,z+.09,.049),(-.66-.094*j,y+.14,z+.26,.001)],jade[3-j],head,15,5,.62)
        line([(.23,y-.07,z-.056,.001),(.058,y+.051,z-.086,.014),
              (-.135,y+.077,z-.058,.009),(-.401,y+.116,z+.051,.001)],umber,head,9,6)
    line([(.11,.37,.132,.006),(-.13,.642,.131,.125),(-.54,.81,.167,.185),
          (-.99,.874,.334,.127),(-1.324,.895,.595,.079),(-1.52,.839,.906,.002)],jade[0],ear,20,6,.56)
    # The auricle has a concave inside and a folded, forked outer edge.
    for j in range(3):
        def leaflet(t,v):
            q=2*v-1
            return V((-.047-(1.11+.191*j)*t+.12*q*sin(pi*t),
                s*(.584+.46*sin(2*t)+.068*q*q*sin(pi*t)+.026*j),
                .077+.041*j+(.09+.26*j)*t*t+.165*t+.154*q*sin(pi*t)-.06*sin(5*t)))
        def ear_dye(t,v):
            gain=(.44+.81*abs(2*v-1)**2)*(.42+.72*sin(pi*t)**.55)
            c=jade[j].diffuse_color[:3]
            return tuple(x*gain for x in c)
        painted_patch(16,8,leaflet,ear_dye,ear,jade[j],flip=s>0)
        line([(*[abs(n) if i==1 else n for i,n in enumerate(leaflet(k/10,1))],
               .017*sin(pi*k/10)+.001) for k in range(11)],umber,ear,9,3)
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
    N=512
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
    # A chipped lacquer layer with wear and hairline scoring. Bind all three
    # maps to the same field so the exposed substrate has a distinct highlight.
    grain=noise(31)
    crack=np.exp(-((grain+.21*fine)/.081)**2)*np.clip(.169+.55*broad,0,1)
    scored=np.clip((cut-.96)*24,0,1)*np.clip(grain*.61,0,1)*np.clip(fine+.16,0,1)
    chip=np.clip((.59*grain+.47*fine+.28*broad-1.315)*3.8,0,1)
    exposed=np.maximum.reduce([chip,crack,scored])
    height-=.21*exposed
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
    mineral=.92+.088*broad+.073*grain+.056*fine-.13*pits
    fleck=texture('Worn gilt over celadon',(.293*mineral+.715*exposed,.60*mineral+.394*exposed,.923*mineral-.27*exposed))
    fleck.colorspace_settings.name='sRGB'
    uv=mesh.uv_layers.new(name='Carving')
    colors=mesh.color_attributes["Enamel"]
    coords=[]
    for loop in mesh.loops:
        x,y,z=g.v[loop.vertex_index]
        # Curl around the front of the muzzle to keep the grain from
        # stretching across the nostrils when the dragon looks head-on.
        bend=smooth(1.61,2.06,x)
        coords.extend(combed_uv.get(loop.vertex_index,(.694*x+(.32+.56*bend)*y,.78*z-.40*y+.094*x)))
    uv.data.foreach_set('uv',coords)
    finishes=[material("Jade","FFFFFF",.25,.39),material("Copper","FFFFFF",.61,.33),
              material("Honey","FFFFFF",.06,.24),material("Spark","FFF5C0",.04,.19,lit=1.1),
              material("Silk","FFFFFF",.09,.54),material("Lacquer","FFFFFF",.02,.19),
              material("Ivory","FFFFFF",.11,.52)]
    for i,m in enumerate(finishes):
        mesh.materials.append(m)
        t=m.node_tree
        shader=t.nodes.get('Principled BSDF')
        vert=t.nodes.new('ShaderNodeVertexColor');vert.layer_name=colors.name
        t.links.new(vert.outputs['Color'],shader.inputs['Base Color'])
        if i==0:
            paint=t.nodes.new('ShaderNodeTexImage');paint.image=fleck
            mix=t.nodes.new('ShaderNodeMixRGB');mix.blend_type='MULTIPLY'
            mix.inputs[0].default_value=1
            t.links.new(vert.outputs['Color'],mix.inputs[1])
            t.links.new(paint.outputs['Color'],mix.inputs[2])
            t.links.new(mix.outputs[0],shader.inputs['Base Color'])
        if i==2:
            shader.inputs['Emission Color'].default_value=rgb('C36C18')
            shader.inputs['Emission Strength'].default_value=.056
        if i>1 and i not in (4,6):continue
        normal=t.nodes.new('ShaderNodeNormalMap')
        normal.inputs['Strength'].default_value=.98 if i==0 else .67 if i==4 else .83
        img=t.nodes.new('ShaderNodeTexImage');img.image=satin if i==4 else relief
        t.links.new(img.outputs['Color'],normal.inputs['Color'])
        t.links.new(normal.outputs['Normal'],shader.inputs['Normal'])
        if i in (4,6):continue
        rough=(.465 if i==0 else .383)+.079*broad+.081*fine+.16*pits-.18*exposed
        metal=(.16 if i==0 else .59)+.059*broad-.087*pits+.43*exposed
        img=t.nodes.new('ShaderNodeTexImage')
        img.image=texture(m.name+' roughness',(np.ones_like(u),rough,metal))
        channels=t.nodes.new('ShaderNodeSeparateColor')
        t.links.new(img.outputs['Color'],channels.inputs['Color'])
        t.links.new(channels.outputs['Green'],shader.inputs['Roughness'])
        t.links.new(channels.outputs['Blue'],shader.inputs['Metallic'])
    def index(m):
        if m in (ivory,buff,lip):return 6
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
                    depth*=.59+.41*smooth(-.22,.32,z)
                    depth*=1-.57*exp(-((x-.55)/.21)**2-((z-.12)/.13)**2)
                if m in (buff,horn,lip):depth*=.74+.21*cos(29*x+7*z)
                if m==lip:depth*=.93+.24*cos(42*x-23*z+19*y)
                c=tuple(ch*depth for ch in m.diffuse_color[:3])
            # Preserve the red-channel headroom for small exposed brass flecks
            # after the sRGB texture is multiplied by linear vertex colours.
            if m in jade:
                c=(min(1,c[0]*12.1),min(1,c[1]*3.11),min(1,c[2]*1.23))
            elif m==skin:
                c=(min(1,c[0]*10.4),min(1,c[1]*2.75),min(1,c[2]*1.19))
            assert len(c)==3
            shades.extend((*c,1))
    colors.data.foreach_set("color",shades)
