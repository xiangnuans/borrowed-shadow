"""Bake the celadon and tea UVs for the lathed vessel. No source images."""
from pathlib import Path
from struct import pack
import math as m
import zlib

out = Path(__file__).resolve().parents[1] / "app/src/main/assets"

def chunk(tag, data):
    return pack(">I",len(data))+tag+data+pack(">I",zlib.crc32(tag+data))

def bake(name,w,h,fn):
    pixels = bytearray()
    for j in range(h):
        pixels.append(0)
        for i in range(w):
            pixels.extend(max(0,min(255,round(c))) for c in fn((i+.5)/w,1-(j+.5)/h))
    png = b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',pack('>IIBBBBB',w,h,8,2,0,0,0))
    (out/name).write_bytes(png+chunk(b'IDAT',zlib.compress(pixels,9))+chunk(b'IEND',b''))

def glaze(u,v):
    a=m.tau*u
    fleck=3*m.sin(211*a+54*v)*m.sin(695*v-13*a)
    depth=.63+.37*m.sin(v*1.54)
    base=(154,206,191)
    x=(u*12+.5)%1-.5
    y=(v-.475)*1.9
    # Cobalt lotus petals around the belly, a second row offset by half a petal.
    for offset in [0,.5]:
        f=(x+offset+.5)%1-.5
        t=y+.395-.14*(offset==0)
        if 0<t<.82:
            width=.368*m.sin(m.pi*t/.82)**.72
            if abs(f)<width:
                edge=abs(f)/width
                base=(27,69,84) if edge>.84 else (47+74*t,111+63*t,119+54*t)
                if abs(f)<.015 or abs(edge-.64)<.043: base=(207,193,134)
    if .774<v<.864:
        base=(22,67,80)
        if abs(v-.822-.023*m.cos(36*a))<.006 or abs(v-.822+.023*m.cos(36*a))<.006:
            base=(221,184,108)
    if min(abs(v-z) for z in (.093,.19,.746,.893,.977))<.009:base=(34,69,72)
    if abs(v-.932)<.011 or abs(v-.225)<.009:base=(224,172,89)
    return [c*depth+fleck+6*m.sin(12*a+v*3)+2*m.cos(184*v) for c in base]

def infusion(u,v):
    x,y=2*u-1,2*v-1
    r=m.hypot(x,y)
    shimmer=1+.018*m.sin(43*r+4*x)+.02*m.sin(y*97+x*16)
    rim=m.exp(-((r-.961)/.017)**2)
    edge=m.exp(-((r-.841)/.18)**2)
    sky=m.exp(-((x+.25)/.6)**2-((y-.61)/.28)**2)
    light=m.exp(-((x+.34)/.14)**2-((y-.47)/.23)**2)
    return [c*shimmer+e*edge+g*rim+s*sky+l*light for c,e,g,s,l in
            [(59,57,111,66,147),(28,25,78,62,145),(12,6,36,52,117)]]

bake("celadon.png",768,256,glaze)
bake("infusion.png",256,256,infusion)
