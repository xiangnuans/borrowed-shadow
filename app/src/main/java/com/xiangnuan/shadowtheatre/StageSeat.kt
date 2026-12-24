package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** World-space origin of the set. Only yaw is inherited, never head tilt. */
internal data class StageSeat(val x:Float,val y:Float,val z:Float,val yaw:Float) {
    companion object {
        const val DESK_Y=-.209f
        const val WATER_Y=-.201f
        const val DROP=.065f
        const val DISTANCE=.94f
        fun fromHead(x:Float,y:Float,z:Float,forwardX:Float,forwardZ:Float):StageSeat? {
            if(!x.isFinite() || !y.isFinite() || !z.isFinite() ||
                !forwardX.isFinite() || !forwardZ.isFinite() ||
                hypot(forwardX,forwardZ)<.20f) return null
            val yaw=atan2(-forwardX,-forwardZ)*180f/PI.toFloat()
            return StageSeat(x,y-DROP,z,yaw)
        }
    }
}

/**
 * Use a fixed reference over the whole settling interval. Checking only the
 * previous frame would let a slowly changing tracking origin pass as stable.
 */
internal class SeatWindow {
    private var first: StageSeat? = null
    private var since = 0L
    private var last = 0L
    private var samples = 0

    fun observe(seat: StageSeat?, nowMs: Long): StageSeat? {
        if (seat == null) {
            first = null
            return null
        }
        val a = first
        if (a == null || nowMs - last !in 0L..180L ||
            abs(seat.y - a.y) > .035f ||
            hypot(seat.x - a.x, seat.z - a.z) > .045f ||
            abs((seat.yaw - a.yaw + 540f) % 360f - 180f) > 7f) {
            first = seat
            since = nowMs
            samples = 0
        }
        last = nowMs
        samples++
        // An origin at zero is legal (eye-level tracking). Give the runtime
        // extra time to replace a startup identity with its floor-relative pose.
        val delay = if (abs(seat.y + StageSeat.DROP) < .001f) 650L else 180L
        return seat.takeIf { samples >= 4 && nowMs - since >= delay }
    }
}
