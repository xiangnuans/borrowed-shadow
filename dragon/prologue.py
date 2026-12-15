"""Extra Blender take. Invoked by atelier.py in 'prologue' mode.
Keep the bridge scene in frames 1..144; place short interactive poses beyond it.
Frame 151 = 6.25 s. Times below are relative to that frame.
"""
def pulse(t,c,w):
    return exp(-((t-c)/w)**2)
scene.frame_end=379
for frame,name in [(151,'偷看'),(223,'嗅珠'),(247,'扑'),(261,'扑空'),(268,'喷嚏'),
                   (301,'影子衔珠'),(319,'拔河'),(343,'蝶引入盏')]:
    scene.timeline_markers.new(name,frame=frame)
for f in range(151,380):
    u=(f-151)/24
    # Both miss and capture depart from the same extended, open-jawed pose.
    v=u-4.55 if u<6.25 else u-6.25
    caught=u>=6.25
    idle=1-smooth(2.96,3.24,u)
    prance=pulse(u,1.43,.42)*idle
    focus=smooth(3,4,u)*(1-smooth(4,4.32,u))
    leap=smooth(4.03,4.39,u)*(1-smooth(0,.31,v))
    inhale=pulse(v,.205,.128) if v>=0 and not caught else 0
    sneeze=pulse(v,.39,.102) if v>=0 and not caught else 0
    wobble=sin((v-.42)*17)*pulse(v,.64,.32) if v>.42 and not caught else 0
    peek=pulse(v,.97,.254) if v>=0 and not caught else 0
    stolen=smooth(0,.71,v) if caught else 0
    pull=smooth(7,8,u)*(1-smooth(8,8.19,u))
    snap=pulse(u,8.21,.126)
    guide=smooth(8.15,8.68,u)
    guard=stolen*(1-guide)
    b=tau*(u%3)/3
    blink=max(pulse(u,.46,.071),pulse(u,2.37,.084),pulse(u,4.02,.063),
              pulse(u,4.94,.125),pulse(u,6.42,.094),pulse(u,8.164,.096))
    surge=.16*prance-.24*focus+.49*leap-.17*inhale+.36*sneeze-.19*peek+.11*pull-.2*snap
    loc=V((surge,-.27*prance-.32*leap-.24*peek-.1*guard,
           .057*sin(b)*idle+.09*prance+.072*focus-.07*leap+.213*inhale-
           .153*sneeze+.109*peek+.22*guard-.12*pull+.208*snap-.073*guide))
    pose[base].location=rest[base].inverted()@loc
    pose[base].keyframe_insert('location',frame=f,group=base)
    turn(base,rot(),f)
    turn(head,rot(.075*prance+.16*wobble-.16*peek+.12*guard-.23*pull,
        .111*idle+.032*sin(b)*idle+.015*prance-.059*focus+.009*leap-.296*inhale+.249*sneeze
        +.157*peek-.262*guard+.117*pull-.20*snap+.125*guide,
        -.56-.21*prance+.27*focus-.04*leap-.2*inhale+.14*wobble-.50*peek-.14*guard+
        .158*pull-.25*snap+.21*guide),f)
    turn(jaw,rot(y=.017+.029*(1+sin(b*2))*idle+.355*leap+.12*inhale+.442*sneeze+
        .074*peek+.123*guard+.178*pull+.143*snap),f)
    turn(frill,rot(y=.18*sin(2*b-.3)+.30*leap-.42*sneeze),f)
    last=Q()
    for i,name in enumerate(spine):
        d=(i+.5)*step
        beat=2*b-.91*d
        # The neck dips into the chest, then climbs away from the player.
        # Keep the pelvis behind the shoulders in projection. The old loop
        # reversed the tangent, bringing the hind feet back under the muzzle.
        lift=smooth(1.13,2.97,d)-smooth(3.30,5.40,d)
        incline=(-.68+.46*smooth(.34,1.70,d)+1.04*lift
                 -.38*smooth(4.35,6.1,d)+.88*smooth(7.17,10.2,d))
        heading=(-.56+.16*smooth(.33,1.66,d)-.25*smooth(2.18,4.84,d)
                 +.56*smooth(5.1,7.1,d)+.71*smooth(7.3,10.1,d))
        q=rot(.054*sin(beat),
              incline+.087*sin(beat)-.13*leap*exp(-d*.54)+.18*pulse(v,.39+.093*d,.16),
              heading+.069*sin(b-.91*d)-.11*prance*exp(-d*.78))
        turn(name,last.inverted()@q,f);last=q
    for s,side in [(-1,'R'),(1,'L')]:
        openEye=1+.14*prance+.19*peek+.10*guard-.39*focus-.23*pull
        for key in ['Lids.','Gaze.']:
            bone=pose[key+side]
            wink=.69*pulse(v,.726,.158) if s<0 and not caught else 0
            bone.scale=(1,1,openEye*(1-.98*max(blink,wink)))
            bone.keyframe_insert('scale',frame=f,group=key+side)
        eye=pose['Gaze.'+side]
        eye.location=rest[eye.name].inverted()@V((.026*focus-.045*peek-.031*prance,.0,
            .029*guard-.016*guide+.011*sin(2*b)))
        eye.keyframe_insert('location',frame=f,group=eye.name)
        turn('Brow.'+side,rot(y=.19*prance-.18*focus-.13*blink+.26*peek+.23*guard-.19*pull),f)
        turn('Mane.'+side,rot(0,.105*sin(2*b-.34)+.18*leap-.27*sneeze,.122*s*cos(b)),f)
        turn('Ear.'+side,rot(s*(.32*peek+.14*prance-.21*focus),.1*sin(2*b)+.34*blink,
            s*(.23*prance+.25*peek-.32*leap-.2*pull)),f)
        for i in range(4):
            whip=pulse(v,.42+.044*i,.124) if not caught else pulse(u,8.23+.048*i,.153)
            turn('Vibrissa.'+side+'.'+str(i),rot(.067*s*cos(2*b-i),
                .088*sin(2*b-.8*i)+.1*leap-.163*whip,.071*s*cos(2*b-.8*i)),f)
        for pair in range(2):
            k=('Fore' if pair==0 else 'Hind')+'.'+side
            reach=(.38*prance+.40*leap+.87*guard+.18*peek+.13*guide) if pair==0 and s<0 else 0
            phase=b+pair*2.61+s*1.56
            # Let the near forearm reach past the chest rather than behind the mane.
            sweep=(.07 if s<0 else -.41) if pair==0 else .18
            turn(k+'.Upper',rot(s*.034,sweep-.13*sin(phase)-.66*reach+.16*pull,0),f)
            turn(k+'.Lower',rot(y=.19*sin(phase+.9)-.42*reach+.24*(pair==0)),f)
            turn(k+'.Palm',rot(s*.2,.21+.24*cos(phase)+.4*reach-.28*pull),f)
