"""Bake a compact colour ramp for the sculpted wood, horn and enamel surfaces."""
from pathlib import Path
import struct
import zlib
import random
import math

def block(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

def bake(name, tones):
    out=Path(__file__).resolve().parents[1]/'app/src/main/assets'
    rng=random.Random(9551)
    ramp=[bytes.fromhex(c) for c in tones.split()]
    pixels=bytearray()
    for y in range(128):
        pixels.append(0)
        for x in range(256):
            t=x/255*(len(ramp)-1)
            i=min(len(ramp)-2,int(t))
            f=t-i
            grain=rng.gauss(0,3)+1.9*math.sin(.81*y+.4*math.sin(.3*x))
            for a,b in zip(ramp[i],ramp[i+1]):
                pixels.append(max(0,min(255,round(a+(b-a)*f+grain))))
    header=struct.pack(">IIBBBBB",256,128,8,2,0,0,0)
    (out/(name+'.png')).write_bytes(b'\x89PNG\r\n\x1a\n'+block(b'IHDR',header)+
        block(b'IDAT',zlib.compress(pixels,9))+block(b'IEND',b''))

bake('jade','040e15 081e23 103831 1f5346 376f58 6ca783 b5c394 fbe4b4')
bake('mane','1e0c0a 38110d 5e1b11 842713 a33b19 cb5526 e68846 ffd097')
bake('horn','190e0b 3e2115 673716 945226 c88c44 f2bf6b ffd58a fff3c3')
