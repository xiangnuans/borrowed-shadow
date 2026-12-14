"""Four struck-gold overtones answering the sneeze. No audio dependencies."""
import wave, math, struct
from pathlib import Path
from math import exp, sin, tau
samples=[]
for i in range(36000):
    t=i/24000
    amp=0
    for start,hz,gain in [(0,659,.35),(.092,880,.23),(.181,988,.22),(.289,1318,.18)]:
        u=t-start
        if u<0:continue
        a=u*hz*tau
        amp+=gain*exp(-4.6*u)*(1-exp(-195*u))*(sin(a)+.56*sin(2.011*a)*exp(-5*u)+.25*sin(4.28*a)*exp(-10*u))
    samples.append(int(amp*28000*min(1,25*(1.5-t))))
with wave.open(str(Path(__file__).resolve().parents[1]/'app/src/main/res/raw/flutter.wav'),'wb') as f:
    f.setparams((1,2,24000,0,'NONE','not compressed'))
    f.writeframes(struct.pack('<%dh'%len(samples),*samples))
