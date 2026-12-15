package com.xiangnuan.shadowtheatre

import kotlin.math.*

internal object RiverMotion {
    private fun ease(v:Float)=v.coerceIn(0f,1f).let{it*it*(3-2*it)}

    fun wake(vx:Float,vz:Float) = ease((hypot(vx,vz)-.009f)/.27f)

    // The centre berth faces the bow. Leave more room for an open flower
    // there, without moving the unlit target away as a player approaches.
    fun drift(distance:Float,opening:Float,centre:Boolean):Float {
        val bud=.072f*ease(1f-distance/.131f)
        val reach=if(centre).154f else .103f
        return bud+(reach*ease(1f-distance/.189f)-bud)*opening
    }

    // Centre height of the swimming fish in metres. Leave room for its belly
    // over the flower and for its tail on the approach to the cabin.
    fun clearance(r:CanalRun,x:Float,z:Float):Float{
        val boat=hypot(x-r.boatX,z-r.boatZ)
        var y=PondOptics.RIVER+.129f*ease((.19f-boat)/.138f)
        CanalRun.pools.forEachIndexed{i,place->
            val drift=drift(hypot(place.x-r.boatX,place.z-r.boatZ),1f,i==1)
            val dx=x-place.x-(if(i==0)-drift else drift)
            val dz=z-place.z-.26f*drift
            val opening=ease((.161f-hypot(dx,dz))/.124f)
            y=max(y,PondOptics.RIVER+.111f*opening)
        }
        return y
    }

    fun petalAngle(index:Int,seconds:Float,approach:Float):Float {
        val row=index/7
        val open=ease((seconds-.13f*row-.035f*(index%4))/.74f)
        val closed=65f+row*5f-approach*6f
        val relaxed=3f+row*17f+3f*sin(index*9f)
        return closed+(relaxed-closed)*open
    }

    // Integrate frequency rather than multiplying absolute time on a startle.
    fun swimPhase(seconds:Float,startled:Float,previous:Float):Float {
        val speed=9f+12f*ease(startled/.8f)
        return (previous+speed*seconds)%(2f*PI.toFloat())
    }
}
