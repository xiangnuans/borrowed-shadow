"""Make a pierced kingfisher and gilt butterfly, one articulated half per wing.
Geometry coordinates are millimetres. The shared palette is baked along U.
"""
from math import sin,cos,pi,tau
from pathlib import Path
from struct import pack
import zlib
out=Path(__file__).resolve().parents[1]/'app/src/main/assets'
colors='3D1C0A B8641E FDB638 FFE78A FFF6C0 064051 11BAAD A8FEDE EF5F18'.split()
def chunk(k,b):
    return pack('>I',len(b))+k+b+pack('>I',zlib.crc32(k+b))
pixels=bytearray()
for c in reversed(colors):
    for _ in range(4):
        pixels.append(0)
        for i in range(128):
            pixels.extend(min(255,round(v*(.46+i/142)+max(0,i-93)*1.75)) for v in bytes.fromhex(c))
(out/'kingfisher.png').write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',pack('>IIBBBBB',128,4*len(colors),8,2,0,0,0))+chunk(b'IDAT',zlib.compress(pixels,9))+chunk(b'IEND',b''))
shapes=[]
def start(name):
    global verts,indices
    verts=[];indices=[]
    shapes.append((name,verts,indices))
def grid(n,m,fn):
    p=len(verts)
    for i in range(n+1):
        for j in range(m+1):
            x,y,z,c,h=fn(i/n,j/m)
            verts.append((x,y,z,max(.02,min(.98,h)),(c+.5)/len(colors)))
            if i<n and j<m:
                a=p+i*(m+1)+j
                indices.extend((a,a+1,a+m+1,a+m+1,a+1,a+m+2))
def dot(x,y,z,w,h,d,c):
    def at(u,v):
        a=tau*u;b=pi*(v-.5)
        return x+w*cos(a)*cos(b),y+h*sin(b),z+d*sin(a)*cos(b),c,.48+.23*sin(b)+.26*sin(a)
    grid(9,5,at)
start("husk")
dot(0,0,0,2.3,12,1.9,0)
dot(0,6,1,2.8,5,2,2)
dot(0,11,1,2,2.1,2,1)
for side in [-1,1]:
    grid(12,1,lambda t,v:(side*(1+9*t*t+v*.7),11+11*t,2+t*3,3,.79))
    dot(side*10,22,5,1,1,.8,4)
for y in (-8,-4,0):dot(0,y,0,2.4,.63,2,3)
start("foil")
# Each cell has a curved leading edge, black separation, translucent-looking enamel,
# a fleck of light, and scalloped gold edges. Open slots between the long vanes.
for back,span,rows in [(False,41,7),(True,30,5)]:
    def surface(u,v):
        a=(.805-.995*v) if not back else (-.16-.99*v)
        l=span*(1-.19*v+.042*sin(rows*v*pi)**2)
        if back:l+=19*max(0,1-abs(v-.72)*6)**2
        x=1+u*l*cos(a)
        y=(3 if not back else -1)+u*l*sin(a)+4*u*u*(1-v)
        z=3.6*sin(pi*u)+2.8*u*cos(4*v)+(-1.8 if back else 0)
        return x,y,z
    def cell(a,b,col,lo,hi,layer):
        def fn(u,v):
            w=lo+(hi-lo)*v
            if layer>0:w+=(.5-v)*(.09+.5*(2*u-1)**4)*(hi-lo)
            x,y,z=surface(a+(b-a)*u,w)
            return x,y,z+.23*layer,col,.43+.45*sin(pi*u)+.12*cos(6*v)
        grid(9,4,fn)
    for k in range(rows):
        lo=k/rows;hi=(k+1)/rows
        cell(0,1,1,lo,hi,0)
        cell(.07,.968,3,lo,hi,1)
        cell(.14,.88,5 if k%3==1 else 8,lo+.015,hi-.015,2)
        cell(.19,.79,6 if k%3==1 else 2,lo+.029,hi-.029,3)
        cell(.48,.73,7 if k%3==1 else 4,lo+.048,hi-.048,4)
        x,y,z=surface(.918,(lo+hi)/2)
        dot(x,y,z+.7,1,1,.5,4)
with (out/'butterfly.dat').open('wb') as f:
    f.write(pack('>II',0x4a4e3031,len(shapes)))
    for name,pts,idx in shapes:
        print(name,len(pts),len(idx)//3)
        f.write(pack('>H',len(name))+name.encode()+pack('>II',len(pts),len(idx)))
        for p in pts:f.write(pack('>5f',*p))
        f.write(pack('>'+str(len(idx))+'H',*idx))
