package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** Body-frame motion, in degrees. A turn propagates aft and decays as the fish glides. */
internal class CarpStroke(private val index:Int) {
    private var last = Float.NaN
    private var heading = 0f
    private var bend = 0f
    private var lag = 0f
    var yaw=0f; private set
    var pitch=0f; private set
    var roll=0f; private set
    var hip=0f; private set
    var tail=0f; private set
    var lift=0f; private set
    var fan=0f; private set
    var sweep=0f; private set

    fun reset(){last=Float.NaN}
    fun sample(time:Float,phase:Float,p:CarpFlight){
        val dt=time-last
        if(dt==0f)return
        last=time
        if(dt.isNaN() || dt<0f || dt>.32f){
            heading=p.yaw
            pitch=p.pitch
            bend=0f
            lag=0f
        }else{
            // Unwrap at the -180/180 seam. Limit the rate at the top of a leap
            // where tiny changes in horizontal velocity can reverse the tangent.
            val delta=(p.yaw-heading+540f)%360f-180f
            val step=(delta*(1f-exp(-20f*dt))).coerceIn(-520f*dt,520f*dt)
            heading=(heading+step+540f)%360f-180f
            pitch+=(p.pitch-pitch)*(1f-exp(-18f*dt))
            bend+=((step/(305f*dt)).coerceIn(-1f,1f)-bend)*(1f-exp(-12f*dt))
            lag+=(bend-lag)*(1f-exp(-9f*dt))
        }
        // The supplied phase wraps at 2π. Only integer harmonics of it are continuous.
        val beat=phase+index*1.7f+.53f*sin(.84f*time+index)
        val wet=1f-PondOptics.ease((p.y+.174f)/.114f)
        val pulse=.5f+.5f*cos(3.13f*time+index*1.9f)
        val effort=.32f+.48f*wet+.16f*pulse+.22f*abs(bend)
        yaw=heading+2.7f*effort*sin(beat)
        roll=20f*bend+4.5f*sin(time*4.7f+index)*effort
        hip=13f*effort*sin(beat-.92f)-16f*bend
        tail=24f*effort*sin(beat-1.94f)-17f*lag
        lift=6f*cos(beat-.57f)*effort-.11f*pitch
        fan=-13f+11f*effort*sin(beat+.48f)-8f*abs(bend)
        sweep=8f*cos(beat+.48f)*effort
    }
}
