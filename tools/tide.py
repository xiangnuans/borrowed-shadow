"""Two broken, feathered wave crests, sampled on a horizontal quad."""
from pathlib import Path
from math import sin,exp,hypot,atan2
from struct import pack
import zlib
def chunk(k,b):
    return pack('>I',len(b))+k+b+pack('>I',zlib.crc32(k+b))
pixels=bytearray()
N=384
for j in range(N):
    pixels.append(0)
    for i in range(N):
        x=(i+.5)*2/N-1
        y=(j+.5)*2/N-1
        r=hypot(x,y)
        a=atan2(y,x)
        d=r-.855-.005*sin(9*a)-.007*sin(15*a)
        k=.53+.24*sin(6*a)+.12*sin(31*a)+.095*sin(74*a)
        amp=(.76*exp(-(d/.010)**2)+.25*exp(-(d/.048)**2)+.49*exp(-((d+.073)/.007)**2))
        pixels.extend((255,255,255,round(255*min(1,k*amp))))
out=Path(__file__).resolve().parents[1]/'app/src/main/assets/tea-ripple.png'
out.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',pack('>IIBBBBB',N,N,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(pixels,9))+chunk(b'IEND',b''))
