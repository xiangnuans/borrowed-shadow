"""Bake shared brocade fish meshes in millimetres. Run with Python 3, no packages."""
import math as m
from pathlib import Path
from struct import pack
import zlib

out=Path(__file__).resolve().parents[1]/'app/src/main/assets'
# red lacquer, vermilion, silk, bronze, gold thread, pupil, glint, indigo, amber
palette=['a51e19','eb4420','ffe4b5','a95a21','ffc351','1d1014','fffada','284649','ff8c28']
def chunk(name,data):
    return pack('>I',len(data))+name+data+pack('>I',zlib.crc32(name+data))
pixels=bytearray()
for hexcode in reversed(palette):
    rgb=bytes.fromhex(hexcode)
    for _ in range(4):
        pixels.append(0)
        for i in range(256):
            v=i/192
            pixels.extend(min(255,round(c*(.26+.83*v)+max(v-1,0)*240)) for c in rgb)
(out/'koi-silk.png').write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',pack('>IIBBBBB',256,len(palette)*4,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(pixels,9))+chunk(b'IEND',b''))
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
start('brocade')
def body(u,v):
    a=m.tau*v
    x,y,z=surface(u,a)
    n=m.cos(a)
    patch=m.sin(15*u+1.7*m.sin(3*a))+.45*m.cos(33*u+a)
    c=2 if n<-.52 or patch<-.25 else (0 if patch<.13 else 1)
    if .43<u<.66 and patch>.74 and n>.07:c=7
    if u<.2:c=1 if n>.28 else 2
    h=.58+.41*n+.29*abs(m.sin(a))+.35*max(0,m.cos(a-.72))**14
    return x,y,z,c,h
grid(52,36,body)
# Slightly raised gilt arcs follow the flank on both sides.
for s in [-1,1]:
    for row in range(5):
        for col in range(9):
            u0=.27+col*.068+.034*(row%2)
            def scale(u,v):
                a=s*(.40+row*.34+.35*u)
                x,y,z=surface(u0+.028*m.sin(m.pi*u)+v*.005,a)
                return x,y+.32*m.cos(a),z+.32*m.sin(a),4,.84+.34*m.sin(m.pi*u)
            grid(5,1,scale)
    for offset,c,r in [(0,3,3.65),(1,4,3.05),(2,5,2.38)]:
        bead((32.7,4,8.6*s+offset*s),(r,r,2),c)
    bead((33.4,4.95,12.46*s),(.78,.78,.57),6)
    # Ventral and pectoral silk fins.
    for k in [0,1]:
        def wing(u,v):
            w=(.5-v)*m.sin(m.pi*u)**.65
            return (21-30*k-33*u+10*w,-3-11*u+w*20-4*k+3*m.sin(5*u),
                    s*(9+16*u+5*w))
        def side(u,v):
            x,y,z=wing(u,v)
            return x,y,z,4 if v in (0,1) else 1,.45+.56*v+.22*m.cos(34*v)
        grid(12,10,side)
    def barb(u,v):
        return 42-15*u, -2-9*m.sin(2.35*u)+v*.7*(1-u),s*(3+9*u),4,.89
    grid(12,1,barb)
bead((43.1,-.9,0),(1.55,1.65,3.9),8)
def crest(u,v):
    x,y,z=surface(.21+.65*u,0)
    return x-13*v,y-1+v*(3+10*m.sin(u*m.pi)**.7),z+2*v*m.sin(5*u),4 if v==1 else 1,.67+.19*m.cos(60*u)+v*.25
grid(30,5,crest)
start('veil')
for s in [-1,1]:
    def tail(u,v):
        f=m.sin(m.pi*u)**.72
        w=f*(.5-v)
        x=-u*(40+19*v)+5*w
        y=s*(1.3+u*(4+17*v)+5*f+4*v*f)
        z=3*m.sin(6*u)*u+3.6*w
        c=4 if v in (0,1) else (2 if u>.78 or v<.12 else 1)
        return x,y,z,c,.74+.23*m.sin(42*v)+.23*m.cos(5*u)
    grid(18,16,tail)
bead((0,0,0),(4,3.2,2.6),4)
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
with (out/'koi.dat').open('wb') as stream:
    stream.write(pack('>II',0x4a4e3031,len(shapes)))
    for name,vertices,faces in shapes:
        print(name,len(vertices),len(faces)//3)
        stream.write(pack('>H',len(name))+name.encode()+pack('>II',len(vertices),len(faces)))
        for p in vertices:stream.write(pack('>5f',*p))
        stream.write(pack('>'+str(len(faces))+'H',*faces))
