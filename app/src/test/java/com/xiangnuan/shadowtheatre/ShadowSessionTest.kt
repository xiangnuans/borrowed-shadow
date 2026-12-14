package com.xiangnuan.shadowtheatre

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowSessionTest {
    @Test
    fun blueReplaysEachRecordedPose() {
        val run = ShadowSession()
        run.advance()
        val expected = List(ShadowSession.TAKE_TICKS) { tick ->
            if (tick % 20 == 0) run.move(0.012f, -0.006f, 0.005f)
            run.tick()
            run.frame.blue
        }
        assertEquals(Scene.Saved, run.frame.scene)
        run.advance()
        expected.forEach { pose ->
            run.tick()
            assertEquals(pose, run.frame.blue)
        }
        assertEquals(Scene.Missed, run.frame.scene)
    }

    @Test
    fun movingForwardChangesProjectionAndCatchesOnce() {
        val cues = mutableListOf<Cue>()
        val run = rehearsed(cues)
        run.advance()
        alignRedLaterally(run)
        repeat(220) { run.tick() }
        assertEquals(Scene.Playing, run.frame.scene)
        assertTrue(run.frame.proximity > 0)
        assertEquals(1, cues.count { it == Cue.Near })

        val before = run.frame.red.shadow()
        repeat(3) { run.move(0f, 0f, -ShadowSession.DEPTH_STEP) }
        assertNotEquals(before, run.frame.red.shadow())
        repeat(ShadowSession.CLASP_TICKS - 1) { run.tick() }
        assertEquals(Scene.Playing, run.frame.scene)
        run.tick()
        assertEquals(Scene.Caught, run.frame.scene)

        val transferStart = run.frame.pearl
        run.move(ShadowSession.X_STEP, 0f)
        assertEquals(Point(0f, 0f), run.frame.river.aim)
        repeat(45) { run.tick() }
        assertTrue(run.frame.pearl.x > transferStart.x)
        repeat(10) { run.tick() }
        repeat(20) { run.move(ShadowSession.X_STEP, -ShadowSession.Y_STEP) }
        assertEquals(Point(0.18f, -0.07f), run.frame.river.aim)
        repeat(100) { run.tick() }
        assertEquals(0b100, run.frame.river.lights)
        repeat(24) { run.move(-ShadowSession.X_STEP, 0f) }
        repeat(100) { run.tick() }
        assertEquals(0b101, run.frame.river.lights)
        repeat(11) { run.move(ShadowSession.X_STEP, 0f) }
        repeat(75) { run.tick() }
        assertEquals(0b111, run.frame.river.lights)
        assertEquals(1, cues.count { it == Cue.Follow })
        assertEquals(2, cues.count { it == Cue.Lantern })
        assertEquals(1, cues.count { it == Cue.Harbour })
        run.advance()
        assertEquals(Point(0f, 0f), run.frame.river.aim)
        assertEquals(0, run.frame.river.lights)
        assertEquals(1, cues.count { it == Cue.Catch })
        assertTrue(Cue.Drop !in cues)
    }

    @Test
    fun missDropsThePearlThenRetriesFromTwoSecondsBeforeTheEnd() {
        val cues = mutableListOf<Cue>()
        val run = rehearsed(cues)
        run.advance()
        alignRedLaterally(run)
        repeat(ShadowSession.TAKE_TICKS) { run.tick() }
        assertEquals(Scene.Missed, run.frame.scene)
        val missPoint = run.frame.pearl
        repeat(15) { run.tick() }
        assertTrue(run.frame.pearl.y > missPoint.y)

        run.advance()
        assertEquals(Scene.Playing, run.frame.scene)
        assertEquals(3.2f, run.frame.elapsed, 0.001f)
        assertEquals(1, run.frame.retryCount)
        repeat(3) { run.move(0f, 0f, -ShadowSession.DEPTH_STEP) }
        repeat(ShadowSession.CLASP_TICKS) { run.tick() }
        assertEquals(Scene.Caught, run.frame.scene)
        assertEquals(listOf(Cue.Drop, Cue.Retry, Cue.Catch),
            cues.filter { it == Cue.Drop || it == Cue.Retry || it == Cue.Catch })
    }

    @Test
    fun alignedShadowsCannotCatchBeforeHandoffWindow() {
        val cues = mutableListOf<Cue>()
        val run = rehearsed(cues)
        run.advance()
        alignRedLaterally(run)
        repeat(3) { run.move(0f, 0f, -ShadowSession.DEPTH_STEP) }
        repeat(ShadowSession.TAKE_TICKS - ShadowSession.CATCH_WINDOW_TICKS - 1) { run.tick() }
        assertEquals(Scene.Playing, run.frame.scene)
        assertEquals(0f, run.frame.proximity)
        assertTrue(run.frame.guard > 0.9f)
        assertTrue(run.frame.pearl.x < run.frame.blue.shadow().x)
        assertEquals(1, cues.count { it == Cue.Guard })
        repeat(ShadowSession.CLASP_TICKS) { run.tick() }
        assertEquals(Scene.Caught, run.frame.scene)
        assertEquals(0f, run.frame.guard)
    }

    @Test
    fun pausingAfterMovingTheBorrowedDragonTriggersTheReactionOnce() {
        val cues = mutableListOf<Cue>()
        val run = ShadowSession(cues::add)
        run.borrow()
        run.advance()
        assertEquals(Scene.Ready, run.frame.scene)
        repeat(3) { run.move(ShadowSession.X_STEP, 0f) }
        repeat(15) { run.tick() }
        assertTrue(run.frame.intro.breath > 0.45f)
        assertTrue(!run.frame.intro.played)
        repeat(11) { run.tick() }
        assertTrue(run.frame.intro.played)
        assertEquals(1f, run.frame.intro.sneeze)
        repeat(50) { run.tick() }
        assertEquals(1, cues.count { it == Cue.Sneeze })
        run.advance()
        assertEquals(Scene.Recording, run.frame.scene)
    }

    @Test
    fun aWrongBankReboundsAndTheLanternCanRecover() {
        val cues = mutableListOf<Cue>()
        val river = LanternRun(cues::add)
        river.reset(-1)
        river.steer(.23f, 0f, 0f)
        repeat(90) { river.tick() }
        assertEquals(0, river.frame.gate)
        assertEquals(1, cues.count { it == Cue.Bank })
        river.steer(-.45f, 0f, 0f)
        repeat(15) { river.tick() }
        assertEquals(1, river.frame.gate)
        assertEquals(0b001, river.frame.lights)
    }

    private fun alignRedLaterally(run: ShadowSession) {
        repeat(14) { run.move(-ShadowSession.X_STEP, 0f) }
        repeat(3) { run.move(0f, -ShadowSession.Y_STEP) }
    }

    private fun rehearsed(cues: MutableList<Cue>): ShadowSession {
        return ShadowSession { cues.add(it) }.apply {
            advance()
            repeat(5) { move(ShadowSession.X_STEP, 0f) }
            repeat(2) { move(0f, -ShadowSession.Y_STEP) }
            repeat(ShadowSession.TAKE_TICKS) { tick() }
        }
    }
}
