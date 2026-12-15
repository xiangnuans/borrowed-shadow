"""Bake shared brocade fish meshes in millimetres. Run with Python 3, no packages."""
import math as m
from pathlib import Path
from struct import pack
import zlib

out=Path(__file__).resolve().parents[1]/'app/src/main/assets'
# red lacquer, vermilion, silk, bronze, gold thread, pupil, glint, indigo, amber
palette=['a51e19','eb4420','ffe4b5','a95a21','ffc351','1d1014','fffada','284649','ff8c28','ff98ac','ffd0c7','fff2da','41877b']
def chunk(name,data):
    return pack('>I',len(data))+name+data+pack('>I',zlib.crc32(name+data))
pixels=bytearray()
ramps={
    'ff98ac':['502337','aa394e','ec7581','ffbdaa','ff7899'],
    'ffd0c7':['803347','db6257','ffbd98','ffdfc8','ff92ab'],
    'fff2da':['923535','fb8949','ffe69c','fff7d9','ffbfab'],
    '41877b':['06171d','0d3535','1a554a','447765','a4ab73']
}
for hexcode in reversed(palette):
    rgb=bytes.fromhex(hexcode)
    for _ in range(32):
        pixels.append(0)
        for i in range(256):
            v=i/192
            if hexcode in ramps:
                colors=ramps[hexcode]
                t=min(3.999,v*4)
                a=int(t)
                pixels.extend(round(x+(y-x)*(t-a)) for x,y in zip(
                    bytes.fromhex(colors[a]),bytes.fromhex(colors[a+1])))
                continue
            pixels.extend(min(255,round(c*(.26+.83*v)+max(v-1,0)*240)) for c in rgb)
(out/'koi-silk.png').write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',pack('>IIBBBBB',256,len(palette)*32,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(pixels,9))+chunk(b'IEND',b''))
shapes=[]
def start(name):
    global pts,idx
    pts=[];idx=[]
    shapes.append((name,pts,idx))
def grid(nx,ny,fn):
    base=len(pts)
    for i in range(nx+1):
        for j in range(ny+1):
            x,y,z,c,h=fn(i/nx,j/ny)
            pts.append((x,y,z,max(.01,min(.99,h*.75)),(c+.5)/len(palette)))
            if i<nx and j<ny:
                k=base+i*(ny+1)+j
                idx.extend([k,k+1,k+ny+1,k+1,k+ny+2,k+ny+1])
def bead(pos,r,c):
    def point(u,v):
        a=u*m.tau;b=m.pi*(v-.5)
        x,y,z=m.cos(b)*m.cos(a),m.sin(b),m.cos(b)*m.sin(a)
        return pos[0]+r[0]*x,pos[1]+r[1]*y,pos[2]+r[2]*z,c,.79+.21*y+.13*abs(z)
    grid(12,8,point)
def surface(u,a):
    r=(m.sin(m.pi*u)**.49)*(1.26-.78*u)+2.7*u**9/16
    return 44-83*u,16*r*m.cos(a)+3*m.sin(m.pi*u),12*r*m.sin(a)

# The continuous UVs wrap from the dorsal seam round the belly. The two
# shoulder pigments share one mesh and meet the peduncle in an overlap.
def skin(nx,ny,fn):
    start_at=len(pts)
    for i in range(nx+1):
        for j in range(ny+1):
            u,v=i/nx,j/ny
            pts.append(fn(u,v))
            if i<nx and j<ny:
                k=start_at+i*(ny+1)+j
                idx.extend([k,k+ny+1,k+1,k+1,k+ny+1,k+ny+2])

def coat(u,v):
    return *surface(u,m.tau*v),u,v
start('brocade')
skin(39,36,lambda u,v:coat(.724*u,v))
start('peduncle')
skin(17,36,lambda u,v:coat(.658+.342*u,v))
start('trim')
for s in [-1,1]:
    for offset,c,r in [(0,3,3.65),(1,4,3.05),(2,5,2.38)]:
        bead((32.7,4,8.6*s+offset*s),(r,r,2),c)
    bead((33.4,4.95,12.46*s),(.78,.78,.57),6)
    # Short paired pelvic fins, growing from the belly.
    for k in [1]:
        def wing(u,v):
            w=(.5-v)*m.sin(m.pi*u)**.65
            return (21-30*k-33*u+10*w,-5-8*u+w*13-4*k+3*m.sin(5*u),
                    s*(4+12*u+4*w))
        def side(u,v):
            x,y,z=wing(u,v)
            return x,y,z,1,.45+.56*v+.22*m.cos(34*v)
        grid(12,10,side)
    def barb(u,v):
        return 42-15*u, -2-9*m.sin(2.35*u)+v*.7*(1-u),s*(3+9*u),4,.89
    grid(12,1,barb)
bead((43.1,-.9,0),(1.55,1.65,3.9),8)
def crest(u,v):
    x,y,z=surface(.21+.45*u,0)
    return x-13*v,y-1+v*(3+10*m.sin(u*m.pi)**.7),z+2*v*m.sin(5*u),1,.67+.19*m.cos(60*u)+v*.25
grid(30,5,crest)
start('fin')
def fin(u,v):
    w=(v-.5)*m.sin(u*m.pi)**.75
    return -26*u+5*w,-9*u+14*w+2*m.sin(6*u),13*u+8*w,u,v
skin(12,14,fin)
start('veil')
for s in [-1,1]:
    def tail(u,v):
        # A forked caudal fan: the membrane runs continuously to the root.
        f=m.sin(m.pi*u)
        x=-u*(25+19*v**1.8)+2*m.sin(3*v)*f
        y=s*(1.15*(1-u)+u*(1+18*v)+f*(.4+6*v))
        z=2.8*m.sin(6*u)*u+1.5*(v-.5)*f
        return x,y,z,u,v
    skin(18,19,tail)
# A ribbed paper envelope lit from within, with bronze rims and a hanging knot.
start('sky')
def lathe(rings,c):
    def section(u,v):
        r,y,h=rings[round(v*(len(rings)-1))]
        a=m.tau*u
        return r*m.cos(a),y,r*m.sin(a),c,h*(.9+.1*m.cos(8*a))
    grid(16,len(rings)-1,section)
lathe([(9,-16,.92),(12,-12,1.30),(15,-5,1.21),(15.7,5,1.01),
       (14,12,.76),(11,16,.50),(0,16,.59)],8)
lathe([(9,-16,.92),(0,-15,1.31)],2)
for s in (-1,1):
    lathe([(9.6,17*s,.57),(10,15*s,1.21),(12,14*s,.87)],4)
lathe([(1,-16,.71),(1,-20,1.0),(3,-22,.98),(1,-24,.72),(2,-32,.72)],1)
# Use a complete gradient per petal or leaf. The transverse coordinate follows
# the veins so the rim catches light even when the flower folds inwards.
for layer in range(3):
    start('lotus'+str(layer))
    def petal(u,v):
        s=2*v-1
        f=m.sin(m.pi*u)**.68
        width=(2*(1-u)+f*(19-layer*2))*(1-.25*u)
        along=4+(64-9*layer)*u
        curl=8*f*s*s+12*u*u-6*f+1.8*f*m.cos(v*18)*s*s
        light=.15+.74*u+.08*f*m.cos(s*23)+.045*f*m.cos(s*51)-.12*s*s*f
        return along, curl, width*s+3*u*u, 9+layer, light
    grid(15,14,petal)
start('pad')
def pad(u,v):
    a=.11+v*(m.tau-.22)
    r=u*(47+2*m.sin(a*6)+1.5*m.cos(a*11))
    rib=max(0,m.cos(a*13+u*.53))**6
    return (r*m.cos(a),u*u*(4+2*m.cos(a*4)+1.2*m.sin(a*9))+.55*rib*u,
            r*m.sin(a)*.87,12,.24+.26*u+.069*rib+.083*m.cos(a*3)+.081*u**18)
grid(9,96,pad)
for a,r in [(.45,28),(3.3,19),(3.53,22)]:
    bead((r*m.cos(a),2.5,r*m.sin(a)*.87),(1.3,1,1.3),6)
start('calyx')
for j in range(7):
    def sepal(u,v):
        a=(j+.43*(2*v-1))*m.tau/7
        r=2+u*25-4*u*(2*v-1)**2
        return r*m.cos(a), -6+16*u*u+4*m.sin(m.pi*u)*(2*v-1)**2, r*m.sin(a),12,.32+.38*u
    grid(8,6,sepal)
start('pollen')
bead((0,13,0),(9,6,9),4)
for j in range(27):
    a=j*2.39996
    h=19+2*m.sin(j*13)
    def stem(u,v):
        r=8+u*(6+2*m.sin(j))
        return r*m.cos(a)+v,5+u*h,r*m.sin(a)+.6*v,4,.55+.56*u
    grid(2,1,stem)
    r=14+2*m.sin(j)
    def tip(u,v):
        return r*m.cos(a)+m.sin(u*m.tau)*1.2,4+h+v*2.7,r*m.sin(a)+m.cos(u*m.tau)*1.2,6,.67+.57*v
    grid(5,1,tip)
# Thin, irregular, tapered facets catch the moon or a lantern reflection.
import random
rng=random.Random(435)
for name,count in [('silver',210),('lanternglint',37),('wake',26)]:
    start(name)
    for j in range(count):
        if name=='wake':
            side=1 if j%2 else -1
            x=-rng.uniform(18,136)
            z=side*(11-.34*x+rng.uniform(-5,5))
            length=rng.uniform(4,19)
            width=rng.uniform(.6,2.4)
        else:
            spread=43 if name=='lanternglint' else 640
            z=rng.uniform(0,159) if name=='lanternglint' else rng.uniform(-500,480)
            x=rng.uniform(-1,1)*spread
            length=rng.uniform(2,10 if name=='lanternglint' else 24)
            width=rng.uniform(.6,3.4)
        def facet(u,v):
            q=(u-.5)*length*2
            return (x+q,0,z+q*(-.34*side if name=='wake' else .035)+
                    m.sin(m.pi*u)*width*(v*2-1+.4*m.cos(j)),6,1)
        grid(3,1,facet)

# Several independently swaying sprays, with a shaped midrib and edge light.
start('willow')
for twig in range(9):
    x0=rng.uniform(-210,210)
    length=rng.uniform(115,392)
    wind=rng.uniform(-98,98)
    def tipline(u):
        return x0+wind*u*u+10*m.sin(u*4+twig),-length*u,18*m.sin(3*u+twig)
    def stem(u,v):
        x,y,z=tipline(u)
        return x+(v-.5)*2.4,y,z,12,.18
    grid(11,1,stem)
    for j in range(12):
        x,y,z=tipline((j+.42)/12)
        side=1 if j%2 else -1
        reach=rng.uniform(27,60)*side
        droop=rng.uniform(60,117)
        def willow(u,v):
            bow=m.sin(m.pi*u)
            return (x+reach*(u+.32*bow)+12*bow*(v-.5),y-droop*u*u,
                    z+bow*(6+9*abs(v-.5))+u*reach*.36,12,.095+.15*v+.26*u**6)
        grid(7,2,willow)
# A broken horizontal silhouette, stretched away from the contact point.
start('mirror')
for j in range(56):
    z=j*2.7
    cx=rng.uniform(-6,6)
    d=rng.uniform(17,46)*(.5+.5*m.sin((j+1)/58*m.pi)**.4)
    def facet(u,v):
        return cx+d*(u*2-1),0,z+1.3*m.sin(7*u+j)+v*1.92*m.sin(u*m.pi)**.45,6,1
    grid(6,1,facet)
# A torn sheet curling up around a fish. V measures distance to the lip,
# so the crest can carry white light while the base stays nearly clear.
start('crown')
def curl(u,v):
    a=u*m.tau
    finger=(.5+.5*m.sin(11*a+.71*m.cos(7*a)))**5
    h=7+6*m.cos(3*a)+21*finger+6*m.sin(6*a)**2
    r=20+6*m.sin(5*a)+v*(11+8*finger)+v**3*5
    return r*m.cos(a),v*h,r*m.sin(a),u,v
skin(156,4,curl)
start('spindrift')
for j in range(56):
    a=rng.uniform(0,m.tau)
    d=rng.uniform(22,70)
    l=rng.uniform(2,13)
    width=rng.uniform(.4,1.7)
    def streak(u,v):
        b=a+(u-.5)*l/d
        r=d+width*(v-.5)*m.sin(u*m.pi)
        return r*m.cos(b),0,r*m.sin(b),6,.65+.6*u
    grid(4,1,streak)

# Fragment the reflection into separate water crests, sampling the skin
# from belly to back. Odd and even strips have independent lateral offsets.
start('carpReflection')
for row in range(28):
    shake=rng.uniform(-6.7,6.7)
    thick=rng.uniform(.45,.96)
    def flank(u,v):
        a=(row+v*thick)/28
        s=.02+.96*u
        x,y,z=surface(s,m.pi*(.5+a))
        return x+shake+1.9*m.sin(15*u+row),0,(a-.5)*32+.63*m.sin(row+8*u),s,.25+.5*a
    skin(15,1,flank)
    if 2<row<26:
        def fan(u,v):
            a=(row+v*thick)/28-.5
            return -34-u*(30+abs(a)*32)+shake,0,a*(9+u*41),.87+.118*u,.21+v*.025
        skin(5,1,fan)

# Folded floating lantern. Fluted translucent paper, a darker wooden
# cradle, a narrow top rim and an open wick.
start('float')
def paper(u,v):
    a=m.tau*u
    r=16+5*v+1.5*m.sin(m.pi*v)
    glow=.48+.65*m.sin(m.pi*v)**.7+.15*m.cos(a*3)
    return r*m.cos(a),6+v*36,r*m.sin(a),8,glow
grid(8,6,paper)
for height,radius,depth,shade in [(0,27,6,3),(5,24,2,4),(41,21.6,1.6,3)]:
    def rim(u,v):
        a=m.tau*u
        return radius*m.cos(a),height+depth*v,radius*m.sin(a),shade,.45+.28*v
    grid(8,1,rim)
for j in range(8):
    def rib(u,v):
        a=j*m.pi/4+(u-.5)*.057
        r=16.3+5*v+1.5*m.sin(m.pi*v)
        return r*m.cos(a),6+v*36,r*m.sin(a),3,.58+.26*v
    grid(1,6,rib)
bead((0,34,0),(6,13,6),6)
with (out/'koi.dat').open('wb') as stream:
    stream.write(pack('>II',0x4a4e3031,len(shapes)))
    for name,vertices,faces in shapes:
        print(name,len(vertices),len(faces)//3)
        stream.write(pack('>H',len(name))+name.encode()+pack('>II',len(vertices),len(faces)))
        for p in vertices:stream.write(pack('>5f',*p))
        stream.write(pack('>'+str(len(faces))+'H',*faces))
