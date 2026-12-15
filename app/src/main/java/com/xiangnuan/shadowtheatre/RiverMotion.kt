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
