package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** A short memory of the pearl in stage space, written by the 90 Hz simulation.
 * Filter the hand once here so the fish and visible ink share the same path. */
internal class PearlTrace {
    data class Knot(val x: Float, val y: Float, val z: Float)
    private val knots = Array(128) { Knot(0f, 0f, 0f) }
    private var head = 0
    private var idle = 2f
    var strength = 0f
        private set

    fun clear(x: Float, y: Float, z: Float) {
        knots.fill(Knot(x, y, z))
        idle = 2f
        strength = 0f
    }

    fun step(x: Float, y: Float, z: Float, dt: Float) {
        val p = knots[head]
        val dx = x-p.x
        val dy = y-p.y
        val dz = z-p.z
        val distance = sqrt(dx*dx + dy*dy + dz*dz)
        idle = if (distance > .003f) 0f else idle+dt
        val gain = min(1f-exp(-17f*dt), 1.1f*dt/max(.001f, distance))
        head = (head+1) % knots.size
        knots[head] = Knot(p.x+dx*gain, p.y+dy*gain, p.z+dz*gain)
        val target = if (idle < .45f) 1f else 0f
        strength += (target-strength)*(1f-exp(-dt*if (target>0) 5f else 3f))
    }

    fun behind(frames: Int) = knots[(head+knots.size-frames.coerceIn(0,knots.lastIndex))%knots.size]
}
