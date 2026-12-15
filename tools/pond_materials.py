"""Bake original UV maps for the pond meshes. All inputs are analytic fields."""
import math as m
import zlib
from struct import pack
from pathlib import Path

OUT = Path(__file__).resolve().parents[1] / 'app/src/main/assets'
def chunk(tag,data):
    return pack('>I',len(data))+tag+data+pack('>I',zlib.crc32(tag+data))
def write(name,w,h,sample):
    raw=bytearray()
    for j in range(h):
        raw.append(0)
        for i in range(w):
            raw.extend(max(0,min(255,round(c))) for c in sample((i+.5)/w,1-(j+.5)/h))
    png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',pack('>IIBBBBB',w,h,8,6,0,0,0))
    (OUT/(name+'.png')).write_bytes(png+chunk(b'IDAT',zlib.compress(raw,8))+chunk(b'IEND',b''))

def ease(v):
    k=max(0,min(1,v))
    return k*k*(3-2*k)

def mix(a,b,f):
    return tuple(x+(y-x)*f for x,y in zip(a,b))

def scale(u,v):
    # Stagger the pockets down both shoulders. Concave seam and pearly lip.
    row=v*26
    j=int(row)
    t=row-j-.5
    x=(u*20+.5*(j%2)+.92*t*t+.08*m.sin(10*v*m.tau))%1
    k=ease((u-.19)*12)*ease((1-u)*7)
    return x,t,k
def pigment(u,v,gold):
    a=m.tau*v
    n=m.cos(a)
    x,t,k=scale(u,v)
    freckle=m.sin(97*u+7*m.cos(18*a))*.06+.03*m.cos(179*u+31*a)
    field=.79*m.sin(16*u+1.12*m.sin(2*a))+.48*m.cos(33*u+a)+.26*m.sin(4*a+10*u)
    field+=.53*n+.17*m.sin(6*a+44*u)+freckle
    base=mix((178,188,177),(252,237,204),.62+.34*m.cos(a*2))
    scarlet=(233,143,23) if gold else (196,34,11)
    ink=(105,50,19) if gold else (26,34,37)
    red=ease((field+.02)*6)*ease((n+.64)*6)
    color=mix(base,scarlet,red)
    color=mix(color,ink,ease((m.cos(23*u-3*a)+.53*n+.32*m.cos(36*u+5*a)-1.07)*7)*ease((u-.25)*14))
    # Gill cover and soft rim of nacre at each scale.
    gill=.215+.041*m.cos(a*2)
    line=m.exp(-((u-gill)/.006)**2)*m.sin(a)**2
    rim=m.exp(-((x-.84)/.088)**2)*(1-2.8*t*t)
    pocket=m.exp(-((x-.99)/.075)**2)
    gain=.91+.07*n+(.042*m.sin(63*a+104*u)-.23*pocket-.26*t*t)*k-.30*line
    flash=(.17+.16*m.cos(a-1.4))*k*rim
    return (*(c*gain+(255-c*.22)*flash for c in color),255)

def normal(u,v):
    x,t,k=scale(u,v)
    dx=k*(.24*m.sin(x*m.tau)-.21*m.exp(-((x-.79)/.1)**2))
    dy=k*(.32*t+dx*t)
    return 127+127*dx,127+127*dy,127+127*m.sqrt(1-dx*dx-dy*dy),255

def silk(u,v):
    ray=(.5+.5*m.cos(2*m.pi*(v*17+.17*m.sin(u*5+v*7))))**5
    edge=ease((u-.54)*2.35)
    color=mix((134,26,11),(249,130,66),.43+.44*u)
    color=mix(color,(245,217,165),edge*.85)
    alpha=231-103*edge+ray*36
    return (*(c*(.81+.19*m.cos(7*v))+ray*57 for c in color),alpha)

def hash2(i,j):
    return (m.sin(i*127.1+j*311.7)*43758.5453)%1
def noise(u,v):
    i,j=m.floor(u),m.floor(v)
    a=ease(u-i)
    b=ease(v-j)
    def row(y):return hash2(i,y)*(1-a)+hash2(i+1,y)*a
    return row(j)*(1-b)+row(j+1)*b
def mist(u,v):
    f=sum(noise(u*11*2**i,v*3.2*2**i)*(.53**i) for i in range(5))
    edge=m.sin(m.pi*u)**.7*m.sin(m.pi*v)**1.4
    return 132+37*f,176+25*f,181+18*f,255*ease(f-.38)*edge
def clouds(u,v):
    f=sum(noise(u*7*2**i,v*2.5*2**i)*(.57**i) for i in range(6))
    horizon=ease(v*2.65)
    light=m.exp(-((u-.52)**2*34+v*v*4))
    g=light*(.2+.43*f)+.13*f
    return 3+48*g,13+91*g,23+93*g,255*horizon
if __name__=='__main__':
    for variant in (0,1):
        write('carp-'+str(variant),512,384,lambda u,v:pigment(u,v,variant))
    write('carp-n',512,384,normal)
    write('carp-fin',256,256,silk)
    write('river-mist',384,96,mist)
    write('night-fall',512,160,clouds)
