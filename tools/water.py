"""Synthesize a short fish splash and bake the light on the inside of its lip."""
from array import array
from pathlib import Path
import math as m
import random
import wave
from pond_materials import write, noise, ease

def foam(u,v):
    f=noise(u*61,v*5)*.52+noise(u*137,v*10)*.33+noise(u*11,v*4)*.15
    edge=ease((v-.75+f*.18)*11)
    lace=ease((f+.23*v-.52)*5)
    shine=.16*f+.38*lace+.58*edge
    return (24+225*shine,96+168*shine,120+143*shine,24+(.23+.77*v)*(122*lace+106*edge))

def splash():
    # Stagger turbulent impacts, short bright bubbles and a quieter return.
    rng=random.Random(119)
    rate=24000
    mix=[0.0]*int(rate*1.86)
    for n,offset in enumerate([0,.202,.388,.605,.816,1.01,1.19]):
        gain=(1,.37,.49,.26,.35,.42,.23)[n]
        low=high=0
        start=int(rate*offset)
        for i in range(int(.53*rate)):
            x=rng.uniform(-1,1)
            low+=.085*(x-low)
            high+=.54*(x-high)
            t=i/rate
            mix[start+i]+=gain*(1-m.exp(-t*86))*(low*1.15*m.exp(-t*25)+(high-low)*.44*m.exp(-t*9))
        for j in range(70):
            freq=rng.uniform(420,3900)
            birth=start+int(rate*rng.uniform(.02,.44))
            phase=0
            vol=gain*rng.uniform(.025,.095)*(900/freq)**.72
            for i in range(int(.086*rate)):
                t=i/rate
                phase+=m.tau/rate*freq*(1+2.8*t)
                mix[birth+i]+=vol*m.sin(phase)*(1-m.exp(-t*1400))*m.exp(-t*100)
    peak=max(abs(v) for v in mix)
    path=Path(__file__).resolve().parents[1]/'app/src/main/res/raw/splash.wav'
    with wave.open(str(path),'wb') as w:
        w.setparams((1,2,rate,0,'NONE','not compressed'))
        w.writeframes(array('h',(int(v/peak*19400) for v in mix)).tobytes())

if __name__=='__main__':
    write("pond-spray",256,64,foam)
    splash()
