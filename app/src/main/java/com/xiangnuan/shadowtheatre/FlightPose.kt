package com.xiangnuan.shadowtheatre

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos

/** Stage coordinates in metres. The clip already includes the Flight bone's travel. */
internal data class FlightPose(val x:Float,val y:Float,val z:Float,val scale:Float,val phase:Float) {
    companion object {
        const val LENGTH=6f
        fun at(elapsed:Float):FlightPose{
            val t=elapsed.coerceAtLeast(0f)
            val a=(t/2.98f).coerceAtMost(1f)
            val k=a*a*(3f-2f*a)
            val arc=sin(k*PI.toFloat())
            // Hold the last pose with a gentle ease through the last few frames.
            // Never loop back to the bridge while waiting for a restart.
            val phase=if(t<LENGTH)t/LENGTH else 1f-.049f*(1f-cos(2.18f*(t-LENGTH)))
            // Lead with the shoulder as the long muzzle swings right at 2.4 s.
            val bank=sin(PI.toFloat()*((t-1.67f)/1.31f).coerceIn(0f,1f))
            return FlightPose(.091f+.009f*k-.121f*arc-.065f*bank, .021f+.124f*k+.086f*arc,
                -1.41f+1.318f*k,.016f+.062f*k,phase.coerceAtMost(.9999f))
        }
    }
}
