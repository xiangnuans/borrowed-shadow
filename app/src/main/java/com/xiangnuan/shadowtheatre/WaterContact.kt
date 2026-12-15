package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** All dimensions in stage metres, measured from the waterline.
 * The wake belongs to the point of impact, not to the moving fish. */
internal class WaterContact {
    var impact = -10f
        private set
    var x = 0f
        private set
    var z = 0f
        private set
    var energy = 0f
        private set
    private var wet = false
    private var previousY = 0f
    private var lastTime = -10f

    fun reset(){
        wet=false
        impact=-10f
        lastTime=-10f
        energy=0f
    }
    fun sample(time:Float, fish:CarpFlight){
        val dt=time-lastTime
        val height=fish.y-PondOptics.RIVER
        val belly=.016f*fish.size
        if(height>belly+.009f)wet=false
        if(!wet && height<=belly+.003f && dt in .0001f.. .29f && time-impact>.48f){
            val speed=(previousY-fish.y)/dt
            if(speed>.008f){
                wet=true
                impact=time
                x=fish.x
                z=fish.z
                energy=(.31f+2.9f*speed).coerceIn(.31f,.93f)
            }
        }
        previousY=fish.y
        lastTime=time
    }
    companion object {
        const val LIFETIME=1.18f
        fun radius(t:Float)=.021f+.219f*t-.065f*t*t
        fun fade(t:Float)=1f-PondOptics.ease(t/LIFETIME)
        fun crown(t:Float):Float{
            val p=(t/.37f).coerceIn(0f,1f)
            return 4f*p*(1f-p)
        }
        // Gravity scales with the miniature set so each tiny splash reads
        // clearly. Droplets finish at the original river level.
        fun height(t:Float,velocity:Float)=max(0f,t*(velocity-2.9f*t))
    }
}
