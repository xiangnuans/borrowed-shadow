package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** Project the reflected point onto the river plane from the centre of the stage.
 * Coordinates in metres. The material breaks it into short wave crests. */
internal object PondOptics {
    const val EYE_Z=.94f
    const val RIVER=-.201f
    const val CATCH=.097f
    const val REST=-.021f
    fun ease(f:Float)=f.coerceIn(0f,1f).let{it*it*(3f-2f*it)}
    fun reflectionFraction(height:Float):Float {
        val h=height.coerceAtLeast(0f)
        return h/(h-RIVER)
    }
    fun liftLimit(z:Float)=(EYE_Z-z)*.135f
    fun rebound(start:Float,seconds:Float)=start+(REST-start)*ease((seconds-.12f)/1.02f)
    fun retreat(seconds:Float)=ease((seconds-4.68f)/1.22f)

    // No stretched first row above the moon. Continue the sky with a separate
    // curved cloud ceiling. Lower the horizon gradually into the water.
    fun skyline(v:Float)=if(v<.125f) .642f-.923f*(v-.048f)
        else max(0f,.571f*(.44f-v)/.315f)
}
