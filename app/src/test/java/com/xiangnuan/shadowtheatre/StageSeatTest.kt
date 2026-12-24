package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class StageSeatTest {
    @Test fun openingAndRiverStayBelowEyesAtAnyOrigin() {
        for (eye in listOf(0f, 1.0f, 1.20f, 1.65f, 1.91f)) {
            val seat = checkNotNull(StageSeat.fromHead(.4f, eye, -.6f, 0f, -1f))
            assertEquals(.274f, eye - (seat.y + StageSeat.DESK_Y), .0001f)
            assertEquals(.266f, eye - (seat.y + StageSeat.WATER_Y), .0001f)
            assertEquals(.065f, eye - (seat.y + CanalRun().y), .0001f)
            assertEquals(.4f, seat.x, 0f)
            assertEquals(-.6f, seat.z, 0f)
            assertEquals(0f, seat.yaw, .001f)
        }
    }

    @Test fun pitchDoesNotBankOrRaiseTheTable() {
        fun look(x: Float, z: Float) = checkNotNull(StageSeat.fromHead(0f, 1.2f, 0f, x, z))
        assertEquals(look(0f, -1f), look(0f, -.3f))
        assertEquals(-90f, look(1f, 0f).yaw, .001f)
        assertEquals(90f, look(-1f, 0f).yaw, .001f)
        assertEquals(-45f, look(.4f, -.4f).yaw, .001f)
    }

    @Test fun rejectUndefinedPositionAndUnstableHeading() {
        assertNull(StageSeat.fromHead(0f, Float.NaN, 0f, 0f, -1f))
        assertNull(StageSeat.fromHead(0f, 1f, 0f, Float.POSITIVE_INFINITY, -1f))
        assertNull(StageSeat.fromHead(0f, 1f, 0f, .02f, .01f))
    }

    private fun pose(eye: Float = 1.2f, yaw: Float = 0f) =
        StageSeat(0f, eye - StageSeat.DROP, 0f, yaw)

    @Test fun sittingDownCannotLockToTheOldHeight() {
        val window = SeatWindow()
        for (i in 0..45) assertNull(window.observe(pose(1.65f - i * .01f), i * 16L))
        for (i in 46..60) window.observe(pose(), i * 16L)
        assertEquals(pose(), window.observe(pose(), 980))
    }

    @Test fun initialIdentityIsNotImmediatelyAcceptedButEyeOriginIsLegal() {
        val w = SeatWindow()
        for (i in 0..39) assertNull(w.observe(pose(0f), i * 16L))
        assertEquals(pose(0f), w.observe(pose(0f), 660))
        assertNull(w.observe(pose(1.78f), 680))
    }

    @Test fun droppedOrInvalidFramesRestartSettling() {
        val w = SeatWindow()
        for (i in 0..3) assertNull(w.observe(pose(), i * 50L))
        assertNull(w.observe(null, 160))
        assertNull(w.observe(pose(), 200))
        assertNull(w.observe(pose(), 240))
        assertNull(w.observe(pose(), 290))
        assertNull(w.observe(pose(), 600))
        for (i in 1..3) assertNull(w.observe(pose(), 600L + i * 50))
        assertEquals(pose(), w.observe(pose(), 800))
    }

    @Test fun yawSeamIsStableButTurningAndWalkingInvalidateTheWindow() {
        val w = SeatWindow()
        for (i in 0..3) assertNull(w.observe(pose(yaw = if (i%2==0) 179f else -179f), i * 50L))
        assertEquals(pose(yaw = 179f), w.observe(pose(yaw = 179f), 200))
        assertNull(w.observe(pose(yaw = 90f), 210))
        for (i in 1..30) assertNull(w.observe(pose(yaw = 90f).copy(x = .01f*i), 210L+i*16))
    }
}
