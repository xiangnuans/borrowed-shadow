package com.xiangnuan.shadowtheatre

import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class FlightPoseTest {
    @Test fun arrivalSlowsBeforeTheHeadTurns() {
        val poses=(0..540).map{FlightPose.at(it/90f)}
        for((a,b) in poses.zipWithNext()){
            assertTrue(b.z>=a.z && b.scale>=a.scale && b.phase>=a.phase)
            assertTrue(b.z-a.z<.008f)
        }
        val held=poses[270]
        assertEquals(held.copy(phase=poses.last().phase),poses.last())
        assertEquals(.5f,held.phase,.001f)
    }
    @Test fun idleNeverRestartsTheApproach() {
        var last=FlightPose.at(FlightPose.LENGTH)
        repeat(2700){
            val p=FlightPose.at(FlightPose.LENGTH+it/90f)
            assertTrue(p.phase in .90f..1f)
            assertTrue(abs(p.phase-last.phase)<.002f)
            assertEquals(last.z,p.z,0f)
            last=p
        }
    }
}
