package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** Stage coordinates in metres. Models face +X and turn about their centre of mass. */
internal data class CarpFlight(val x:Float,val y:Float,val z:Float,val yaw:Float,
                               val pitch:Float,val size:Float) {
    companion object {
        const val COUNT=7
        private const val DEG=57.29578f
        private fun ease(t:Float)=t.coerceIn(0f,1f).let{it*it*(3f-2f*it)}
        private data class Point(val x:Float,val y:Float,val z:Float)
        private fun orbit(r:CanalRun,i:Int,t:Float):Point {
            val free=arc(r,i,t)
            val k=r.seal.weight
            val path=if(k<=0f)free else {
                val a=i*(2f*PI.toFloat()/COUNT)+r.seal.direction*(r.seal.age+t-r.leapTime)*1.16f
                // A tilted living wreath below the dragon, in front of the bridge.
                val x=.057f+.209f*cos(a)
                val y=.006f+.114f*sin(a)
                val z=.044f+.062f*sin(a)+.022f*cos(2*a)
                Point(free.x+(x-free.x)*k,free.y+(y-free.y)*k,free.z+(z-free.z)*k)
            }
            // After launch the flower heads have settled. Clear the shifted
            // petals and the cabin on a continuous arc, retaining the hand's X/Z.
            val p=if(path.y<-.05f && t>2.15f){
                val deck=RiverMotion.clearance(r,path.x,path.z)
                val diff=max(0f,deck-path.y)
                path.copy(y=path.y+diff*ease(diff/.014f)*ease((t-2.15f)/.45f))
            }else path
            // The dragon holds the upper left. Curve the shoal underneath
            // its chin, with the tallest jump on the open side of the arch.
            val depth=PondOptics.EYE_Z-p.z
            val right=ease((p.x/depth-.085f)/.155f)
            val shoulder=.085f*depth
            if(p.y<=shoulder)return p
            val rise=(.041f+.177f*right)*depth
            return p.copy(y=shoulder+rise*tanh((p.y-shoulder)/rise))
        }
        private fun arc(r:CanalRun,i:Int,t:Float):Point {
            // Offset the surges, then let each fish skim the water at the
            // bottom of its arc. Keep the first leap continuous when the hand moves.
            val cycle=1.22f*t-i*(2f*PI.toFloat()/COUNT)-.74f
            val a=cycle+.12f*sin(2*cycle+.43f*i)+.048f*sin(t*2.7f+i)
            val radius=.309f+.026f*sin(i*2f)+.018f*sin(1.47f*t+i)
            val skim=max(0f,-sin(a)).pow(8)*ease((t-2.45f)/1.6f)
            val x=radius*cos(a)+.48f*r.shoalX
            val air=.069f+.49f*r.shoalY+.179f*sin(a)+.034f*sin(2*a)
            // After the first flourish, five fish return to the canal. Only
            // the two leaders keep a long arc. The hand can lift all seven.
            val settle=ease((t-2.34f)/1.23f)
            val crestHeight=(.11f+.022f*cos(i*2.6f))*max(0f,sin(a+.9f)).pow(3)
            val skimHeight=-.188f+.010f*sin(3f*a)+crestHeight
            // A slack line brings both leaders back down. They breach briefly,
            // then the pearl trace can draw the full school into the air again.
            val breach=max(0f,sin(a+.34f)).pow(4)
            val cruise=if(i==0 || i==3) -.188f+.008f*sin(3*a)+.226f*breach else skimHeight
            val level=air+(cruise-air)*settle
            val y=level+(-.195f-level)*skim
            val z=-.014f+.44f*r.shoalZ+.188f*sin(a+.62f)+.021f*sin(2*a+i)
            val u=t-i*.201f
            // Leave room between the fish even at a pause or a sharp turn.
            if(r.act==Act.DONE && u>=1.48f && r.trace.strength>.001f){
                val lag=8+i*14
                val p=r.trace.behind(lag)
                val next=r.trace.behind(lag-2)
                val advance=((t-r.leapTime)/.018f).coerceIn(0f,1f)
                val weight=.85f*r.trace.strength*ease((r.age-i*.075f)/.38f)
                val tx=p.x+(next.x-p.x)*advance+.041f*cos(a)
                val ty=p.y+(next.y-p.y)*advance+.038f*sin(a)+.018f
                val tz=p.z+(next.z-p.z)*advance+.049f*sin(a+.62f)
                return Point(x+(tx-x)*weight,y+(ty-y)*weight,z+(tz-z)*weight)
            }
            val k=ease(u/1.48f)
            // Stagger the fish. The first one launches from the pearl,
            // the others break the water where the player dipped it.
            val fromX=if(i==0) r.leapX-.045f else r.leapX+.036f*sin(i*17f)
            val fromY=if(i==0) r.leapY-.041f else -.174f
            val crest=sin(PI.toFloat()*(u/1.48f).coerceIn(0f,1f))
            return Point(fromX+(x-fromX)*k+(if(i==0).102f else -.094f)*crest,
                max(-.198f,fromY+(y-fromY)*k+.189f*crest),
                r.leapZ+(z-r.leapZ)*k+.046f*crest)
        }
        fun at(r:CanalRun,i:Int):CarpFlight? {
            if(r.act<Act.LURE)return null
            if(r.act==Act.LURE){
                if(i>0)return null
                val k=ease(r.tension)
                val u=1f-r.startled/.8f
                val escape=sin(PI.toFloat()*u).coerceAtLeast(0f)
                val lift=if(r.bite)ease((r.y+.15f)/.25f) else 0f
                val x=-.213f+.085f*sin(r.age*1.5f)-.09f*escape
                val bob=.007f*cos(r.age*4f)
                val hookY=if(r.bite) r.y else min(r.y,-.115f)
                val target=CarpFlight(x+(r.x-.045f-x)*k,
                    -.176f+bob*(1-k)+(.176f+hookY-.016f-.025f*lift)*k,
                    -.075f+(r.z+.075f)*k+.038f*sin(r.age*3f)*(1-k),
                    -26f*(1-k)+137f*escape,12f*k+27f*lift,
                    (.97f+.39f*k)*ease(r.age/.46f))
                val start=r.escapeFrom
                if(start==null || r.startled<=0f)return target
                val kOut=ease(u)
                fun blend(a:Float,b:Float)=a+(b-a)*kOut
                return CarpFlight(blend(start.x,target.x),blend(start.y,target.y)-.024f*escape,
                    blend(start.z,target.z)-.043f*escape,blend(start.yaw,target.yaw)+66f*escape,
                    blend(start.pitch,target.pitch)-21f*escape,blend(start.size,target.size))
            }
            val t=r.leapTime
            val u=t-i*.201f
            if(u<=0 && i>0)return null
            val p=orbit(r,i,t)
            val next=orbit(r,i,t+.018f)
            val dx=next.x-p.x
            val dz=next.z-p.z
            val yaw=atan2(-dz,dx)*DEG
            val pitch=atan2(next.y-p.y,hypot(dx,dz))*DEG
            return CarpFlight(p.x,p.y,p.z,yaw,pitch,
                if(i==0)1.36f-.16f*ease(u) else (.80f+.12f*sin(i*16f))*ease(u/.31f))
        }
    }
}
