"""Build a fully local, editable character, rig and performance in Blender 4.5."""
import bpy, math, random, sys, os
from math import sin,cos,pi,exp,sqrt,tau,atan2
from mathutils import Vector as V, Quaternion as Q, Matrix
from pathlib import Path
from collections import defaultdict
args=sys.argv[sys.argv.index('--')+1:]
mode=args[0]
prologue=mode=="prologue"
lite=mode in ("lite","prologue")
root=Path(__file__).resolve().parents[1]
out=root/('evidence/spark' if prologue else 'evidence/loong')
out.mkdir(parents=True,exist_ok=True)
random.seed(287)
rand=random.random
bpy.ops.wm.read_factory_settings(use_empty=True)
scene=bpy.context.scene
scene.render.engine='CYCLES'
scene.render.fps=24
scene.frame_start=1
scene.frame_end=144
scene.view_settings.view_transform='AgX'
scene.view_settings.look='AgX - Medium High Contrast'
scene.render.image_settings.file_format='PNG'
scene.render.resolution_percentage=100
scene.cycles.max_bounces=3
scene.cycles.use_denoising=True
scene.cycles.use_adaptive_sampling=True
scene.render.film_transparent=False
scene.render.use_persistent_data=True
def collection(name):
    c=bpy.data.collections.new(name);scene.collection.children.link(c);return c
art=collection('01   |   雨歇    ·    Celadon')
rig=collection('02   |   骨架    ·    Performance')
setc=collection('03   |   灯棚    ·    Studio')
def rgb(h):
    return tuple((int(h[i:i+2],16)/255)**2.2 for i in (0,2,4))+(1,)
def material(name,h,m=.25,r=.35,grain=0,lit=0):
    a=bpy.data.materials.new(name);a.use_nodes=True
    col=rgb(h);a.diffuse_color=col;a.metallic=m;a.roughness=r
    t=a.node_tree
    b=t.nodes.get('Principled BSDF')
    b.inputs['Base Color'].default_value=col
    b.inputs['Metallic'].default_value=m
    b.inputs['Roughness'].default_value=r
    if lit:
        b.inputs['Emission Color'].default_value=col
        b.inputs['Emission Strength'].default_value=lit
    if grain:
        b.inputs['Coat Weight'].default_value=.17
        n=t.nodes.new('ShaderNodeTexNoise');n.location=(-690,-180)
        tc=t.nodes.new('ShaderNodeTexCoord');tc.location=(-940,-170)
        t.links.new(tc.outputs['Object'],n.inputs['Vector'])
        n.inputs['Scale'].default_value=34;n.inputs['Detail'].default_value=3.8
        bump=t.nodes.new('ShaderNodeBump');bump.location=(-310,-230)
        bump.inputs['Strength'].default_value=grain;bump.inputs['Distance'].default_value=.021
        t.links.new(n.outputs['Fac'],bump.inputs['Height']);t.links.new(bump.outputs[0],b.inputs['Normal'])
    return a
jade=[material('翡青 '+str(i),h,.27,.382,.38) for i,h in enumerate(['246467','285355','356961','2C5654','23605D','154143'])]
skin=material('黛 · Shadow','123033',.2,.47,.32)
gold=material('鎏金 · edge','D79A50',.79,.27,.17)
buff=material('象牙 · belly','CF9C66',.31,.38,.22)
horn=material('乌铜 · antler','86502E',.63,.32,.35)
ivory=material('齿','FFE4B6',.09,.29)
coal=material('瞳','0C0605',.07,.19)
velvet=material('口','330E0C',.0,.49)
amber=material('琥珀','E2780D',.49,.16,0,.42)
catch=material('星光','FFF1C9',.02,.14,0,2)
red=[material('绛鬃 '+str(i),h,.14,.478,.19) for i,h in enumerate(['762311','872910','48160C','962809','B8521D','462011'])]
bones={}
def bone(name,a,b,parent=None):
    bones[name]=(V(a),V(b),parent);return name
N=28
L=11.76
step=L/N
base=bone('Flight',(0,0,0),(0,0,.8))
head=bone('Head',(0,0,0),(1.65,0,0),base)
jaw=bone('Jaw',(.36,0,-.19),(1.89,0,-.36),head)
frill=bone('Beard',(1.36,0,-.4),(.66,0,-.84),jaw)
spine=[bone('Spine.%02d'%i,(-step*i,0,0),(-step*(i+1),0,0),base if i==0 else 'Spine.%02d'%(i-1)) for i in range(N)]
def blend(chain,t):
    t=max(0,min(len(chain)-1,t));i=int(t)
    if i==len(chain)-1 or t==i:return {chain[i]:1.}
    return {chain[i]:1-t+i,chain[i+1]:t-i}
def body_w(p):return blend(spine,-p.x/step-.5)
# Each group is an editable mesh with named deformation groups, in rest space.
class Batch:
    def __init__(self): self.v=[];self.f=[];self.m=[];self.w=[]
    def point(self,p,w):
        p=V(p);self.v.append(p);self.w.append(w(p) if callable(w) else w)
        return len(self.v)-1
    def face(self,f,m):self.f.append(f);self.m.append(m)
batches=defaultdict(Batch)
section='01   |   脊背'
def surface(n,k,fn,m,w,wrap=True,rev=False):
    if lite and not wrap:
        # Keep the last bevel of each belly plate in the opening close-up.
        # Reducing to three segments loses the material change at 4/5.
        n=min(n,(5 if prologue else 3) if k==10 else 2);k=5 if k==10 else 4
    g=batches["青龙 · LOD" if lite else section];start=len(g.v)
    width=k if wrap else k+1
    for i in range(n+1):
        for j in range(width):g.point(fn(i/n,j/k),w)
    for i in range(n):
        for j in range(k):
            a=start+i*width+j;b=start+i*width+(j+1)%width
            f=(a,b,b+width,a+width)
            g.face(f[::-1] if rev else f,m(i/n,j/k) if callable(m) else m)
def interpolate(P,t):
    i=min(int((len(P)-1)*t),len(P)-2);u=t*(len(P)-1)-i
    a,b,c,d=P[max(i-1,0)],P[i],P[i+1],P[min(i+2,len(P)-1)]
    return b+.5*u*(c-a+u*(2*a-5*b+4*c-d+u*(3*(b-c)+d-a)))
def tube(P,m,w,k=9,sub=3,flat=1):
    if lite:
        if section.startswith('04') and k==6 and max(p[3] for p in P)<.024:
            if abs(P[0][0]*127.33)%1<.66:return
        k=max(4,round(k*.61));sub=max(1,round(sub*.42))
    path=[V(p[:3]) for p in P];r=[p[3] for p in P];n=sub*(len(P)-1)
    prev=V((0,1,0));samples=[]
    for i in range(n+1):
        t=i/n;d=(interpolate(path,min(1,t+.0003))-interpolate(path,max(0,t-.0003))).normalized()
        if abs(prev.dot(d))>.985:prev=d.orthogonal().normalized()
        B=d.cross(prev).normalized();prev=B.cross(d).normalized()
        radius=max(.0003,interpolate(r,t))
        samples.append((interpolate(path,t),prev*radius,B*radius*flat))
    def ring(t,u):
        o,a,b=samples[round(t*n)];return o+a*cos(tau*u)+b*sin(tau*u)
    surface(n,k,ring,m,w)
def oval(pos,dim,m,w,rot=(0,0,0),k=16):
    if lite:k=max(8,round(k*.61))
    from mathutils import Euler
    R=Euler(rot).to_matrix()
    def f(t,u):
        a=(t-.5)*(pi-.001)
        return V(pos)+R@V((dim[0]*cos(a)*cos(u*tau),dim[1]*cos(a)*sin(u*tau),dim[2]*sin(a)))
    surface(max(6,k//2),k,f,m,w)
def smooth(a,b,t):
    v=max(0,min(1,(t-a)/(b-a)));return v*v*(3-2*v)
def radius(d):
    return .011+(.404+.085*sin(d*.95)**2)*max(0,1-(max(0,min(1,d/L)))**2.05)**.76
def flank(d,a,h=0):
    r=radius(d)+h
    return V((-d,r*sin(a),r*cos(a)*1.05))
if prologue:
    detail=root/'dragon/patina.py'
    exec(compile(detail.read_text(),str(detail),'exec'))
surface(100 if lite else 154,16 if lite else 32,lambda t,u:flank(L*t,tau*u),skin,body_w)
d=.025;row=0
while d<L-.21:
    r=radius(d);l=.082+r*.53
    for j in range(-6,7):
        a=.355*(j+.18*(row%2));x=d+(.5*l if j%2 else 0)
        color=random.choice(jade)
        if prologue:
            armour(x,a,r,l,color)
        else:
            def plate(t,v):
                s=2*v-1
                q=x+l*(.99*t-.57*s*s*t**2+.24*s*s*(1-t))
                lift=r*(.034+.16*t+.048*sin(pi*t)-.041*s*s)
                return flank(q,a+.235*s,lift)
            surface(5,6,plate,lambda t,v:color,body_w,False,False)
            if j%2==0 or rand()<.45:
                def hem(t,v):return plate(.956+.044*t,v)+V((.0004,.0014*sin(a),.0014*cos(a)))
                surface(1,6,hem,gold if rand()<.38 else horn,body_w,False,False)
    def scute(t,v):
        s=2*v-1
        return flank(d+l*(1.23*t-.35*s*s),pi+.91*s,r*(.047+.06*t+.025*cos(s*pi)))
    surface(5,10,scute,lambda t,v:buff if t<.8 else umber if prologue else horn,body_w,False,False)
    if row%2==0:
        tube([(-d,0,r*.9,r*.17),(-d-r*.32,0,r*1.42,r*.19),(-d-r*.7,0,r*1.73,r*.105),(-d-r,0,r*1.91,.002)],gold if row%6==0 else red[3],body_w,9,3,.62)
    d+=l*.785;row+=1
for i in range(37):
    t=rand()*tau;w=rand()*.07+.022
    tube([(-10.91,.055*sin(t),.05*cos(t),w*.6),(-11.42,.15*sin(t),.21*cos(t),w),(-11.84,.18*sin(t),.26*cos(t)+.11,w*.6),(-12.22-rand()*.39,.1*sin(t),.24*cos(t)+.38+rand()*.21,.001)],random.choice(red),body_w,6,4,.6)
section='02   |   龙首'
def loft(rows,m,w):
    path=[V(r[:3]) for r in rows];sz=[r[3] for r in rows]
    def fn(t,v):
        x,z,ry=interpolate(path,t);rz=interpolate(sz,t);a=v*tau
        return V((x,ry*cos(a),z+rz*sin(a)))
    surface(len(rows)*(3 if lite else 5),20 if lite else 36,fn,m,w)
loft([(-.47,0,.01,.01),(-.28,.01,.39,.41),(.05,.035,.53,.57),(.39,.07,.54,.5),(.69,.01,.42,.37),(.99,-.03,.33,.26),(1.33,-.06,.29,.21),(1.64,-.066,.33,.24),(1.84,-.043,.31,.24),(1.95,-.09,.185,.165),(1.98,-.13,.005,.005)],jade[3],head)
loft([(.19,-.15,.02,.03),(.59,-.26,.405,.168),(.96,-.346,.32,.13),(1.45,-.375,.283,.114),(1.77,-.369,.29,.119),(1.89,-.32,.015,.02)],buff,jaw)
oval((1.22,0,-.244),(.687,.296,.046),velvet,jaw)
oval((1.22,0,-.246),(.675,.283,.038),velvet,head)
for i in range(7):
    x=.74+i*.136
    oval((x,0,.308-.039*i),(.159,.177-.009*i,.055),jade[i%4],head,(0,.22,0))
for i in range(14):
    t=i/13
    tube([(1.61-.19*t,.121*(2*t-1),-.365,.019),(1.51,.175*(2*t-1),-.505,.037),
          (1.424+.051*t,.235*(2*t-1),-.594,.032),(1.237,.25*(2*t-1),-.628-rand()*.112,.023),
          (.944+rand()*.235,.28*(2*t-1),-.584-rand()*.167,.001)],buff if i%3 else horn,frill,10,5)

for s,side in [(-1,'R'),(1,'L')]:
    section='02   |   龙首'
    def line(P,m,w=head,k=9,sub=3,flat=1):
        tube([(x,s*y,z,r) for x,y,z,r in P],m,w,k,sub,flat)
    def egg(x,y,z,a,b,c,m,w=head,angle=0,yaw=0,k=16):
        oval((x,y*s,z),(a,b,c),m,w,(0,angle,yaw*s),k)
    eye=bone('Gaze.'+side,(.644,.428*s,.103),(.69,.55*s,.105),head)
    lid=bone('Lids.'+side,(.649,.46*s,.117),(.68,.55*s,.116),head)
    ear=bone('Ear.'+side,(-.1,.36*s,.13),(-.81,.71*s,.37),head)
    brow=bone('Brow.'+side,(.635,.39*s,.208),(.12,.63*s,.425),head)
    egg(.579,.416,.109,.198,.124,.141,coal,lid,.22,-.25)
    egg(.615,.454,.111,.167,.112,.145,horn,lid,.1,-.25,26)
    if prologue:
        crest(s,egg,line,ear,brow)
        molten_eye(s,eye,lid)
        line([(.36,.528,.107,.003),(.49,.572,.015,.018),(.636,.574,-.002,.028),
              (.738,.518,.032,.022),(.836,.409,.099,.003)],horn,lid,12,6)
        line([(.36,.536,.137,.006),(.50,.578,.196,.024),(.656,.565,.188,.031),
              (.778,.524,.133,.024),(.862,.373,.067,.003)],coal,lid,12,6)
    else:
        egg(.666,.506,.104,.112,.077,.114,amber,eye,.16,-.43,24)
        egg(.702,.567,.105,.032,.018,.102,coal,eye,-.07,-.5)
        glow=.021
        egg(.735,.577,.145,glow,glow,glow,catch,eye)
        egg(.666,.584,.118,.007,.009,.008,catch,eye)
    line([(.32,.489,.174,.019),(.517,.544,.223,.071),(.642,.561,.208,.058),(.749,.539,.154,.046),(.87,.377,.089,.005)],skin,brow)
    line([(.254,.501,.171,.021),(.475,.572,.243,.042),(.621,.59,.231,.041),(.76,.532,.167,.032),(.90,.368,.108,.002)],gold,brow)
    line([(.292,.459,.134,.01),(.452,.552,-.004,.048),(.634,.529,-.04,.041),(.787,.413,.032,.04),(.864,.341,.09,.005)],buff)
    line([(.282,.44,.257,.09),(.505,.506,.263,.103),(.701,.477,.208,.074),(.805,.377,.121,.043),(.95,.268,.098,.008)],jade[0],brow)
    for i in range(9):
        a=i/8
        line([(.822-a*.16,.36+.073*a,.15,.02),(.586,.52,.231+a*.1,.049),(.265,.568,.25+a*.211,.051),(-.057,.629,.327+a*.234,.03),(-rand()*.35,.653,.48+a*.24,.001)],gold if i%3==0 else buff,brow,8,4)
    line([(-.25,.33,.02,.09),(.015,.445,-.064,.174),(.28,.451,-.136,.125),(.565,.399,-.09,.077),(.74,.36,-.047,.006)],jade[2])
    for j in range(4):
        x=.275-.163*j
        line([(x+.15,.453,.02,.066),(x,.523,-.068,.121),(x-.205,.553,-.108,.077),(x-.318,.62,-.022,.001)],jade[j])
        line([(x+.08,.536,-.093,.011),(x-.03,.597,-.13,.019),(x-.16,.606,-.14,.014),(x-.29,.607,-.048,.001)],gold)
    for i in range(13):
        a=i/13
        line([(.706,.487,.207,.009),(.56,.588,.272+a*.082,.022),(.218,.636,.319+a*.148,.024),(-.10,.663,.427+a*.183,.013),(-.26-rand()*.18,.642,.679+a*.214,.0006)],horn if i%3 else buff,brow,6)
    line([(.27,.469,-.15,.011),(.47,.443,-.137,.053),(.83,.367,-.184,.034),(1.25,.30,-.227,.026),(1.63,.3,-.217,.036),(1.86,.244,-.212,.021),(1.919,0,-.205,.008)],buff,head,14,6)
    line([(.44,.292,-.235,.003),(.8,.314,-.309,.026),(1.14,.287,-.349,.023),(1.575,.29,-.325,.024),(1.779,.238,-.318,.013),(1.868,.046,-.293,.002)],buff,jaw,12,7)
    for j in range(9):
        x=.784+j*.116
        y=.291 if j<3 else .247
        long=j in [2,7]
        h=.152 if long else .061
        line([(x,y,-.222,.045 if long else .036),(x-.012,y+.013,-.228-.51*h,.031 if long else .019),(x-.043,y+.009,-.23-h,.001)],ivory,head,10)
    egg(1.754,.227,.052,.172,.133,.143,jade[2],head,.21,-.5)
    egg(1.807,.318,.085,.108,.045,.077,coal,head,.48,-.49)
    line([(1.666,.319,.073,.022),(1.735,.351,.154,.034),(1.849,.322,.15,.032),(1.909,.293,.057,.025),(1.884,.298,.028,.002)],horn,head,15,7)
    for j in range(9):
        a=1.02+j*.071
        egg(a,.303,-.086+.027*sin(j*.79),.084,.048,.065,jade[(j+1)%5],head,.38)
    line([(.756,.301,.156,.045),(1.04,.277,.076,.066),(1.336,.262,.041,.076),(1.569,.251,.05,.069),(1.731,.24,.16,.012)],jade[1])
    for i in range(6):
        egg(.98+i*.115,.304,.016-.012*i,.106,.046,.069,jade[i%3],head,.46)
    line([(-.117,.399,.102,.075),(-.426,.673,.137,.255),(-.814,.728,.23,.193),(-1.22,.796,.568,.004)],jade[1],ear,16,6,.42)
    line([(-.178,.512,.083,.028),(-.47,.747,.14,.133),(-.779,.787,.224,.145),(-1.165,.814,.504,.004)],horn,ear,12,4,.38)
    line([(-.038,.408,.207,.037),(-.463,.679,.362,.058),(-.948,.773,.425,.031),(-1.222,.796,.569,.001)],gold,ear)
    if prologue:
        # Layered cheek plates follow the cheekbone. Raised gilt trim catches
        # the moving pearl light at a grazing angle.
        for j in range(7):
            x=.61-j*.117
            y=.49+.069*sin(pi*j/7)
            z=-.065-.018*j
            egg(x,y,z,.156,.067,.092,jade[(j+1)%6],head,-.25,-.24)
            line([(x+.112,y+.037,z-.033,.003),(x+.03,y+.068,z-.074,.012),
                  (x-.081,y+.059,z-.065,.009),(x-.15,y+.041,z-.019,.002)],gold,head,7)
        for j in range(6):
            f=j/5
            line([(.712,.488,.196,.015),(.55,.575,.269+f*.04,.043),
                  (.25,.61,.332+f*.14,.051),(-.06,.64,.426+f*.18,.039),
                  (-.40-f*.26,.66,.497+f*.20,.021),(-.67-f*.37,.69,.70+f*.25,.001)],
                  gold if j%2==0 else horn,brow,10,6)
        for j in range(4):
            a=j/3
            line([(.26,.515,.12-a*.245,.019),(-.035,.61,.055-a*.34,.061),
                  (-.436,.648,.173-a*.49,.037),(-.759-a*.32,.675,.226-a*.71,.001)],
                  red[j%6],head)
    section='03   |   角枝'
    line([(.157,.316,.34,.177),(-.04,.4,.658,.153),(-.385,.498,.913,.123),(-.805,.627,1.032,.091),(-1.28,.733,1.163,.064),(-1.63,.794,1.407,.041),(-1.75,.84,1.671,.002)],horn,head,18,7)
    line([(-.325,.488,.859,.104),(-.54,.501,1.202,.07),(-.728,.524,1.394,.04),(-.82,.55,1.597,.001)],horn,head,14,5)
    line([(-1.014,.67,1.031,.072),(-1.204,.697,1.28,.048),(-1.232,.702,1.47,.002)],horn,head,13,5)
    for i in range(8):
        a=i/8
        egg(.084-a*.218,.378+.053*a,.491+.249*a,.175-.048*a,.169-.047*a,.034,gold if i in (0,3) else horn,head,-.58)
    section='04   |   须 · 鬃'
    path=[(1.56,.284,-.066,.045),(1.43,.472,-.045,.038),(1.19,.717,-.073,.029),(.909,1.039,-.238,.021),(.54,1.32,-.635,.017),(.038,1.53,-.88,.015),(-.434,1.729,-.841,.012),(-.679,1.94,-.663,.009),(-.741,2.14,-.536,.001)]
    whisk=[]
    for i in range(4):
        a,b=path[i*2],path[i*2+2]
        whisk.append(bone('Vibrissa.'+side+'.'+str(i),(a[0],a[1]*s,a[2]),(b[0],b[1]*s,b[2]),head if not whisk else whisk[-1]))
    line(path,gold,lambda p:blend(whisk,(1.61-p.x)*1.75-.28),10,7)
    mane=bone('Mane.'+side,(-.21,.42*s,.008),(-1.56,.66*s,.062),head)
    def flow(p):return blend([head,mane],(-p.x-.18)*1.4)
    if prologue:
        groom(s,mane)
    else:
        for i in range(208):
            h=rand()*1.01-.472
            a=rand();x=.18-rand()*.48;y=.19+.25*a
            l=1.16+rand()*1.23
            r=.052+rand()*.036 if i<29 else .0037+rand()*.012
            q=rand()*.32
            line([(x,y,h*.71,r*.4),(-.33,y+.11,h,r),(-.738,y+.20,h*1.23+.09,r*1.04),(-l*.62,y+.264,h*1.36+.136+q,r*.69),(-l*.834,y+.171,h*1.58+.191,r*.334),(-l,y+.21+rand()*.19,h*1.478+.057+q,.0006)],random.choice(red),flow,6,3,.73)
        for i in range(24):
            a=i/24
            line([(.076,.339,.21,.015),(-.243,.461,.279+a*.135,.017),(-.737,.537,.337+a*.237,.021),(-1.134,.578,.427+a*.319,.012),(-1.53-rand()*.38,.467,.579+a*.237,.0002)],random.choice(red),flow,6)
    section='05   |   四足'
    for pair,d in enumerate((1.45,7.18)):
        r=radius(d)
        a=V((-d,s*r*.73,-.129))
        b=a+V((-.534 if pair==0 else .39,s*.36,-.462))
        c=b+V((.52 if pair==0 else -.43,s*.241,-.486))
        e=c+V((.249,s*.13,-.188))
        k=('Fore' if pair==0 else 'Hind')+'.'+side
        up=bone(k+'.Upper',a,b,spine[round(d/step-.5)])
        lo=bone(k+'.Lower',b,c,up)
        palm=bone(k+'.Palm',c,e,lo)
        def shaft(start,end,r0,r1,name):
            points=[(*start.lerp(end,t),r0*(1-t)+r1*t) for t in (0,.275,.773,1)]
            tube(points,jade[1],name,14,4)
            for i in range(4):
                x=start.lerp(end,.1+.204*i);rr=(r0*(1-i/4)+r1*i/4)
                oval(x,(rr*1.08,rr*1.06,rr*1.1),jade[i],name)
        shaft(a,b,.203,.142,up);shaft(b,c,.148,.086,lo);shaft(c,e,.095,.087,palm)
        for tip,anchor,name,sz in [(b,a,lo,.153),(c,b,palm,.098)]:
            oval(tip,(sz,sz,sz),horn,name)
            oval(tip+V((0,sz*.79*s,0)),(sz*.56,sz*.26,sz*.56),gold,name)
        for digit in range(-1,2):
            p=e+V((.128-abs(digit)*.061,.125*s*digit,.061*digit))
            q=p+V((.183,.083*s*digit,-.068))
            tube([(*e,.06),(*p,.055),(*q,.036)],jade[2],palm,10,4)
            oval(p,(.059,.065,.063),horn,palm)
            tube([(*q,.046),(*(q+V((.089,0,-.046))),.034),(*(q+V((.119,0,-.178))),.001)],gold,palm,10,5)
        for i in range(7):
            tube([(*b,.047),(*(b+V((-.238,.09*s,.028*i))),.034),(*(b+V((-.473-rand()*.26,.15*s,.076*i))),.001)],random.choice(red),up,6)

arm=bpy.data.armatures.new('雨歇   |   skeleton')
dragon=bpy.data.objects.new('青龙   |   Yu Xie',arm)
rig.objects.link(dragon)
bpy.context.view_layer.objects.active=dragon
dragon.select_set(True)
bpy.ops.object.mode_set(mode='EDIT')
for name,(a,b,parent) in bones.items():
    eb=arm.edit_bones.new(name);eb.head=a;eb.tail=b
    if parent:eb.parent=arm.edit_bones[parent]
bpy.ops.object.mode_set(mode='OBJECT')
arm.display_type='STICK'
dragon.show_in_front=False
for key,g in batches.items():
    mesh=bpy.data.meshes.new(key)
    mesh.from_pydata(g.v,[],g.f)
    if lite:
        # Local vertex colours share a few PBR finishes across the skin.
        colors=mesh.color_attributes.new(name='Enamel',type='FLOAT_COLOR',domain='CORNER')
        if prologue:
            finish_materials(mesh,g)
        else:
            finishes=[material("Jade","FFFFFF",.23,.39),material("Copper","FFFFFF",.68,.30)]
            for mat in finishes:
                t=mat.node_tree;v=t.nodes.new('ShaderNodeVertexColor');v.layer_name=colors.name
                t.links.new(v.outputs['Color'],t.nodes.get('Principled BSDF').inputs['Base Color'])
                mesh.materials.append(mat)
            mesh.polygons.foreach_set('material_index',[int(m.metallic>.5) for m in g.m])
            for poly,m in zip(mesh.polygons,g.m):
                for j in poly.loop_indices:colors.data[j].color=m.diffuse_color
    else:
        mats=list(dict.fromkeys(g.m))
        for m in mats:mesh.materials.append(m)
        idx={m:i for i,m in enumerate(mats)}
        mesh.polygons.foreach_set('material_index',[idx[m] for m in g.m])
    mesh.polygons.foreach_set('use_smooth',[True]*len(g.m))
    mesh.update()
    o=bpy.data.objects.new(key,mesh);art.objects.link(o);o.parent=dragon
    weights=defaultdict(list)
    for i,w in enumerate(g.w):
        for b,v in ({w:1} if isinstance(w,str) else w).items():
            assert b in bones
            if v>1e-6:weights[b,round(v,5)].append(i)
    for (b,v),ids in weights.items():
        vg=o.vertex_groups.get(b) or o.vertex_groups.new(name=b)
        vg.add(ids,v,'REPLACE')
    mod=o.modifiers.new('骨骼 · Deform','ARMATURE');mod.object=dragon
    mod.use_deform_preserve_volume=True
    print(key,len(g.v),len(g.f),flush=True)
def rot(x=0,y=0,z=0):
    return Q((0,0,1),z)@Q((0,1,0),y)@Q((1,0,0),x)
pose=dragon.pose.bones
rest={b.name:b.matrix_local.to_quaternion() for b in arm.bones}
prev={}
def turn(b,q,f):
    p=pose[b];u=rest[b].inverted()@q@rest[b]
    if b in prev and prev[b].dot(u)<0:u.negate()
    prev[b]=u
    p.rotation_mode='QUATERNION'
    p.rotation_quaternion=u;p.keyframe_insert('rotation_quaternion',frame=f,group=b)
for f in list(range(1,145,2))+[144]:
    t=(f-1)/24
    rush=smooth(-.08,2.45,t)
    watch=smooth(2.09,3.35,t)-smooth(4.43,5.74,t)
    nod=exp(-((t-3.94)/.238)**2)
    recoil=exp(-((t-2.45)/.47)**2)
    loc=V((-5.75+6.17*rush+.36*recoil-.185*watch,4.2*(1-rush)-1.32*watch,.06+.21*sin(t*3.13)+.27*rush-.254*nod))
    pose[base].location=rest[base].inverted()@loc
    pose[base].keyframe_insert('location',frame=f,group=base)
    turn(base,rot(z=-.226*(1-rush)-.06),f)
    turn(head,rot(.047*watch+.04*sin(t*4),.078*sin(t*3.14+.4)+.169*nod-.135*recoil-.138*watch,-.899*watch+.074*sin(t*2.17)),f)
    turn(jaw,rot(y=.008+.012*sin(4*t)+.112*recoil+.039*exp(-((t-4.23)/.27)**2)),f)
    turn(frill,rot(y=.126*sin(5*t-.7)),f)
    last=Q()
    for i,name in enumerate(spine):
        d=(i+.5)*step
        travel=3.35*t-1.18*d
        settle=smooth(1.96+.19*d,3.29+.19*d,t)
        pitch=-.76*cos(1.055*d-.41)+.035
        pitch+=sin(travel)*(.68-.375*settle)+.078*cos(t*3.141-d)
        yaw=.23*cos(.74*d)+(.483-.19*settle)*sin(travel*.81+.65)-.285*watch*exp(-d*d/5)
        q=rot(.125*sin(travel-.5),pitch,yaw)
        turn(name,last.inverted()@q,f);last=q
    for s,side in [(-1,'R'),(1,'L')]:
        turn('Mane.'+side,rot(0,.115*sin(4.56*t-.97)+.155*recoil,.07*s*cos(t*4)),f)
        turn('Ear.'+side,rot(.124*s*watch,.168*nod+.036*sin(t*5),.13*s*watch),f)
        turn('Brow.'+side,rot(y=.12*watch-.116*nod),f)
        for i in range(4):
            turn('Vibrissa.'+side+'.'+str(i),rot(.024*s*cos(t*4-i),.079*sin(4.2*t-i*.78)+.053*recoil,.049*s*cos(t*4.6-i)),f)
        blink=max(exp(-((t-a)/.057)**2) for a in [1.25,3.917,5.33])
        for eye in ['Lids.'+side,'Gaze.'+side]:
            pose[eye].scale=(1,1,1-.97*blink)
            pose[eye].keyframe_insert('scale',frame=f,group=eye)
        for pair in range(2):
            k=('Fore' if pair==0 else 'Hind')+'.'+side
            phase=3.27*t+pair*2.61+s*1.56
            reach=(watch+.18*sin(t*9)*watch) if pair==0 and s<0 else 0
            turn(k+'.Upper',rot(s*.17,-.208*sin(phase)-.52*reach+.28*(1-rush),0),f)
            turn(k+'.Lower',rot(y=.274*sin(phase+.9)-.294*reach),f)
            turn(k+'.Palm',rot(s*.2,.21+.24*cos(phase)+.31*reach),f)
if prologue:
    extra=root/'dragon/prologue.py'
    exec(compile(extra.read_text(),str(extra),'exec'))
dragon.animation_data.action.name='01   |   破雾 · 悬停 · 回眸 · 颔首'
for f,n in [(1,'入场'),(49,'收势'),(80,'看向你'),(95,'眨眼与点头'),(119,'收爪')]:scene.timeline_markers.new(n,frame=f)
world=bpy.data.worlds.new('青黛');world.use_nodes=True;scene.world=world
world.node_tree.nodes.get('Background').inputs[0].default_value=rgb('686375')
world.node_tree.nodes.get('Background').inputs[1].default_value=.36
def aim(o,at):
    o.rotation_euler=(V(at)-o.location).to_track_quat('-Z','Y').to_euler()
def light(name,p,target,color,power,r):
    l=bpy.data.lights.new(name,'AREA');l.energy=power;l.shape='DISK';l.size=r;l.color=color
    o=bpy.data.objects.new(name,l);setc.objects.link(o);o.location=p;aim(o,target)
light('窗纸', (4,-4,7),(-1,0,0),(1,.79,.57),1160,4.2)
light('天光', (-5,-4,5),(-4,0,0),(.45,.73,1),971,4)
light('灯轮', (-2,3,3),(-1,0,.4),(1,.47,.17),1470,3.6)
light('水面', (1,-2,-4),(0,0,-.6),(.42,.64,.72),329,4)
light('灯火', (6,-8,.85),(1,0,.3),(1,.71,.49),745,3)
light('月光', (-9,2,1),(-8,1,0),(.31,.55,.79),824,3.5)
cam=bpy.data.cameras.new('Camera');o=bpy.data.objects.new('Camera',cam);setc.objects.link(o);scene.camera=o
o.location=(4.4,-18,3.25);aim(o,(-2.88,0,-.16));cam.lens=48
for frame,at,focal in [(1,(-4.84,1,0),52),(37,(-3.7,.35,-.15),45),(58,(-2.86,0,0),48),(85,(-.77,-.48,.065),67),(111,(-.755,-.52,.131),66),(144,(-2.55,0,0),48)]:
    aim(o,at);cam.lens=focal;o.keyframe_insert('rotation_euler',frame=frame);cam.keyframe_insert('lens',frame=frame)
bpy.ops.mesh.primitive_plane_add(size=2,location=(-6.2,8,-1))
bg=bpy.context.object;bg.name='渐层   |   Ink'
for c in list(bg.users_collection):c.objects.unlink(bg)
setc.objects.link(bg)
bg.rotation_euler=o.rotation_euler
bg.scale=(17,10,1)
mat=material('夜色','080A10');t=mat.node_tree;t.nodes.clear()
def node(k,x):
    n=t.nodes.new(k);n.location=(x,0);return n
tex=node('ShaderNodeTexCoord',-820);dist=node('ShaderNodeVectorMath',-580);dist.operation='DISTANCE'
dist.inputs[1].default_value=(.535,.5,0)
t.links.new(tex.outputs['UV'],dist.inputs[0])
ramp=node('ShaderNodeValToRGB',-324);ramp.color_ramp.elements[0].color=rgb('243A42');ramp.color_ramp.elements[1].position=.373;ramp.color_ramp.elements[1].color=rgb('060913')
t.links.new(dist.outputs['Value'],ramp.inputs['Fac'])
e=node('ShaderNodeEmission',-30);t.links.new(ramp.outputs[0],e.inputs[0])
t.links.new(e.outputs[0],node('ShaderNodeOutputMaterial',170).inputs[0])
bg.data.materials.append(mat)
bpy.ops.object.select_all(action='DESELECT')
bpy.context.view_layer.objects.active=dragon
scene.frame_set(68)
for obj in setc.objects:obj.hide_select=True
for area in bpy.context.screen.areas:
    if area.type=='VIEW_3D':
        sp=area.spaces.active;sp.region_3d.view_perspective='CAMERA'
        sp.region_3d.view_camera_zoom=9;sp.overlay.show_overlays=False
        sp.shading.color_type='MATERIAL';sp.shading.show_cavity=True;sp.shading.cavity_type='WORLD'
        sp.shading.show_specular_highlight=True
def render(frame,name,width,samples):
    scene.frame_set(frame);scene.render.resolution_x=width;scene.render.resolution_y=round(width*9/16)
    scene.cycles.samples=samples;scene.render.filepath=str(out/(name+'.png'))
    bpy.ops.render.render(write_still=True)
if mode=='check':
    for f in args[1:]:render(int(f),'p'+f,832,3)

if mode in ('release','lite','prologue'):
    scene.frame_set(57)
    scene.render.resolution_x=1920;scene.render.resolution_y=1080;scene.cycles.samples=24
    if not lite or prologue:bpy.ops.wm.save_as_mainfile(filepath=str(out/'Yuxie.blend'),compress=True)
    dragon.select_set(True)
    for mesh in art.objects:mesh.select_set(True)
    bpy.ops.export_scene.gltf(filepath=str(out/('Yuxie-lite.glb' if lite else 'Yuxie.glb')),export_format='GLB',use_selection=True,
        export_animations=True,export_frame_range=True,export_force_sampling=True,export_frame_step=1,
        export_vertex_color="ACTIVE" if prologue else "MATERIAL",export_skins=True,export_yup=True,export_animation_mode='ACTIVE_ACTIONS',
        export_cameras=False,export_lights=False)
    print('RIG',len(bones),'duration',scene.frame_end,flush=True)
    for f in args[1:]:render(int(f),'art'+f,1920,17)
if mode=='film':
    for f in range(*map(int,args[1:4])):render(f,'frames/%04d'%f,int(args[4]),int(args[5]))
