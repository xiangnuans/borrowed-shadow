"""Extra Blender take. Invoked by atelier.py in 'prologue' mode.
Keep the bridge scene in frames 1..144; place short interactive poses beyond it.
Frame 151 = 151 / 24 s in the exported clip. Times below are relative to that frame.
"""
def pulse(t,c,w):
    return exp(-((t-c)/w)**2)
# Rest-space vectors are in Blender units. During the wind-up the wrist is
# stationary. The elbow bends in the shoulder/wrist/pole plane, with no scale.
palm_down=rot(.285,.345)
toe=V((.679,-.13,-.434))
plant=V((-1.40,-.49,-3.0-(palm_down@toe).z))

def brace(k,shoulder,parent,turns,weight):
    a,b,_=bones[k+'.Upper']
    _,c,_=bones[k+'.Lower']
    # Lift the wrist before the arm swings through. Interpolating angles alone
    # would send the toe through the tabletop for two frames on push-off.
    wrist=plant+V((0,0,.22*sin(pi*weight)))
    axis=wrist-shoulder
    d=axis.length
    if d>=(b-a).length+(c-b).length and weight>.99:
        raise ValueError(f"Unreachable wrist at frame {f}")
    axis.normalize()
    pole=V((-1,-.48,0))
    normal=(pole-axis*pole.dot(axis)).normalized()
    along=((b-a).length_squared-(c-b).length_squared+d*d)/(2*d)
    elbow=shoulder+axis*along+normal*sqrt(max(0,(b-a).length_squared-along*along))
    up=(b-a).rotation_difference(elbow-shoulder)
    low=(c-b).rotation_difference(wrist-elbow)
    targets=[parent.inverted()@up,up.inverted()@low,low.inverted()@palm_down]
    return [free.slerp(goal,weight) for free,goal in zip(turns,targets)]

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
    if not caught and v>0:
        idle=smooth(1.16,1.45,v)
    prance=pulse(u,1.43,.42)*idle
    focus=smooth(3,4,u)*(1-smooth(4,4.32,u))
    # Push off just before the jaws open, overshoot, then recoil. Match the
    # silhouette and the phase of secondary motions at both branch points.
    drive=smooth(4.06,4.33,u)
    leap=drive*(1-smooth(.015,.28,v))
    load=smooth(3.06,3.87,u)*(1-smooth(4.03,4.25,u))
    thrust=pulse(u,4.31,.079)
    landing=smooth(.97,1.39,v) if not caught else 0
    grip=1-smooth(4.055,4.29,u)+landing
    settle=pulse(v,1.23,.12) if not caught else 0
    inhale=pulse(v,.205,.128) if v>=0 and not caught else 0
    sneeze=pulse(v,.39,.102) if v>=0 and not caught else 0
    wobble=sin((v-.42)*17)*pulse(v,.64,.32) if v>.42 and not caught else 0
    peek=pulse(v,.97,.254) if v>=0 and not caught else 0
    stolen=smooth(0,.71,v) if caught else 0
    pull=smooth(7,8,u)*(1-smooth(8,8.19,u))
    snap=pulse(u,8.21,.126)
    guide=smooth(8.15,8.68,u)
    guard=stolen*(1-guide)
    phase_time=u if not caught else u-1.70
    b=tau*phase_time/3
    blink=max(pulse(u,.46,.071),pulse(u,2.37,.084),pulse(u,4.02,.063),
              pulse(u,4.94,.125),pulse(u,6.42,.094),pulse(u,8.164,.096))
    surge=.09*prance-.43*load+.55*leap+.13*thrust-.23*inhale+.37*sneeze-.19*peek+.11*pull-.2*snap
    loc=V((surge,-.12*prance-.21*leap-.24*peek-.1*guard,
           -.45*grip-.31*load-.075*settle+.031*sin(b)*idle+.04*prance-.10*leap+.213*inhale-
           .153*sneeze+.109*peek+.22*guard-.12*pull+.208*snap-.073*guide))
    pose[base].location=rest[base].inverted()@loc
    pose[base].keyframe_insert('location',frame=f,group=base)
    turn(base,rot(),f)
    turn(head,rot(.075*prance+.16*wobble-.16*peek+.12*guard-.23*pull,
        -.036*grip+.021*sin(b)*idle+.045*prance-.155*load+.084*leap-.296*inhale+.249*sneeze
        +.157*peek-.262*guard+.117*pull-.20*snap+.125*guide,
        -.56-.21*prance+.27*focus-.04*leap-.2*inhale+.14*wobble-.50*peek-.14*guard+
        .158*pull-.25*snap+.21*guide),f)
    turn(jaw,rot(y=.017+.029*(1+sin(b*2))*idle+.393*smooth(4.16,4.35,u)*(1-smooth(0,.21,v))+.12*inhale+.442*sneeze+
        .074*peek+.123*guard+.178*pull+.143*snap),f)
    turn(frill,rot(y=.18*sin(2*b-.3)+.30*leap-.42*sneeze),f)
    last=Q()
    joint=loc.copy()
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
        # Shoulder extension leads the travelling crest, then the spine brakes.
        wave=pulse(u,4.24+.078*d,.115) if not caught else pulse(v,-.31+.078*d,.115)
        tension_wave=load*(.19*exp(-((d-2.15)/1.25)**2)-.18*exp(-((d-4.6)/1.4)**2))
        q=rot(.042*sin(beat),
              incline+.052*sin(beat)+tension_wave-.25*wave+.12*thrust*exp(-d*.7)
              +(.18*pulse(v,.39+.093*d,.16) if not caught else 0),
              heading+.069*sin(b-.91*d)-.11*prance*exp(-d*.78))
        if name==bones['Fore.R.Upper'][2]:
            shoulder=joint+q@(bones['Fore.R.Upper'][0]-bones[name][0])
            shoulder_frame=q
        joint+=q@V((-step,0,0))
        turn(name,last.inverted()@q,f);last=q
    for s,side in [(-1,'R'),(1,'L')]:
        openEye=.95+.13*prance+.22*peek+.10*guard-.26*focus-.20*pull
        for key in ['Lids.','Gaze.']:
            bone=pose[key+side]
            wink=.69*pulse(v,.726,.158) if s<0 and not caught else 0
            bone.scale=(1,1,openEye*(1-.98*max(blink,wink)))
            bone.keyframe_insert('scale',frame=f,group=key+side)
        eye=pose['Gaze.'+side]
        # Fixate first; the muzzle follows. A quick glance back follows a miss.
        glance=(pulse(u,.81,.20)-.7*pulse(u,1.55,.27))*idle
        side_look=.021*focus-.032*peek-.019*prance+.016*glance
        eye.location=rest[eye.name].inverted()@V((side_look,-s*.45*side_look,
            .023*guard-.014*guide+.013*glance+.008*sin(2*b)-.009*focus))
        eye.keyframe_insert('location',frame=f,group=eye.name)
        turn('Brow.'+side,rot(y=.19*prance-.18*focus-.13*blink+.26*peek+.23*guard-.19*pull),f)
        turn('Mane.'+side,rot(0,.055*sin(2*b-.34+s*.21)+.166*leap-.095*load-.12*pulse(v,.13,.094)-.15*sneeze,.063*s*cos(b)),f)
        def gust(clock):
            # Identical history up to jaw contact, then recoil or tug.
            k=clock-4.55
            pitch=.124*pulse(clock,4.35,.17)-.07*pulse(clock,3.92,.23)
            yaw=.086*pulse(clock,1.33,.24)-.092*pulse(clock,1.75,.29)
            if k>0 and caught:
                pitch+=.17*pulse(k,1.93,.14)-.12*pulse(k,2.17,.22)
                yaw+=.14*pulse(k,1.87,.21)
            elif k>0:
                pitch+=.17*pulse(k,.25,.094)-.24*pulse(k,.46,.116)+.09*pulse(k,.76,.19)
                yaw+=.23*pulse(k,.89,.175)-.19*pulse(k,1.22,.184)
            fade=1 if caught else 1-smooth(1.16,1.45,v)
            return pitch*fade,yaw*fade
        flutter(side,s,f,phase_time,gust)
        turn('Ear.'+side,rot(s*(.32*peek+.14*prance-.21*focus),.1*sin(2*b)+.34*blink,
            s*(.23*prance+.25*peek-.32*leap-.2*pull)),f)
        for i in range(4):
            whip=pulse(v,.42+.044*i,.124) if not caught else pulse(u,8.23+.048*i,.153)
            turn('Vibrissa.'+side+'.'+str(i),rot(.067*s*cos(2*b-i),
                .088*sin(2*b-.8*i)+.16*smooth(4.12+.032*i,4.28+.032*i,u)*(1-smooth(0,.23,v))-.163*whip,.071*s*cos(2*b-.8*i)),f)
        for pair in range(2):
            k=('Fore' if pair==0 else 'Hind')+'.'+side
            reach=(.38*prance+.56*leap+.87*guard+.18*peek+.13*guide) if pair==0 and s<0 else 0
            phase=b+pair*2.61+s*1.56
            # Let the near forearm reach past the chest rather than behind the mane.
            sweep=(.07 if s<0 else -.41) if pair==0 else .18
            swing=smooth(4.19,4.42,u)*(1-smooth(.035,.32,v))
            row=(.21*swing-.19*load) if pair==0 and s>0 else 0
            turns=[rot(s*.034,sweep-.13*sin(phase)-.66*reach+.16*pull-row,0),
                   rot(y=.19*sin(phase+.9)-.42*reach+.24*(pair==0)-.21*row),
                   rot(s*.2,.21+.24*cos(phase)+.4*reach-.28*pull)]
            if k=='Fore.R' and grip>0:
                turns=brace(k,shoulder,shoulder_frame,turns,grip)
            for segment,rotation in zip(('Upper','Lower','Palm'),turns):
                turn(k+'.'+segment,rotation,f)
