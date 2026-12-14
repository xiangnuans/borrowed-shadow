package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class ShadowSessionTest {
    private fun ShadowSession.waitFrames(n:Int) = repeat(n) {tick()}

    private fun begin(x:Float=.12f,y:Float=-.12f, cues:MutableList<Cue> = mutableListOf()) =
        ShadowSession(cues::add).apply {
            borrow()
            move(x,y)
            move(-x,-y)
            move(0f,0f,-.21f)
            waitFrames(110)
            assertTrue(frame.intro.played)
            advance()
            assertEquals(Scene.Saved,frame.scene)
            advance()
        }

    private fun ShadowSession.aim(depth:Float=if(frame.large) .79f else 1.10f) {
        val p=frame.target
        move(.5f+(p.x-.5f)*depth-frame.red.x,.5f+(p.y-.5f)*depth-frame.red.y,depth-frame.red.depth)
    }
    private fun ShadowSession.take() {
        aim()
        waitFrames(ShadowSession.TRAVEL+ShadowSession.CLASP_TICKS-1)
    }

    @Test fun tensionAndDepthBothNeededAndGripCanRelax() {
        val s=ShadowSession()
        s.borrow()
        s.move(.15f,0f)
        s.waitFrames(120)
        assertFalse(s.frame.intro.played)
        s.move(0f,0f,-.21f)
        s.waitFrames(20)
        s.move(0f,0f,.15f)
        s.tick()
        assertEquals(0f,s.frame.intro.charge)
        s.move(0f,0f,-.2f)
        s.waitFrames(24)
        assertTrue(s.frame.intro.played)
        s.advance()
        assertEquals(Scene.Ready,s.frame.scene)
    }

    @Test fun noInputNeverCatchesEvenWhenBlueParksAtTheOldSpawn() {
        val s=ShadowSession()
        s.borrow()
        s.move(.156f,.02f,-.26f)
        s.waitFrames(115)
        s.advance()
        s.advance()
        s.waitFrames(430)
        assertEquals(Scene.Missed,s.frame.scene)
    }

    @Test fun sameEndpointFourTugsGiveFourAmbushes() {
        val starts=listOf(-.14f,.14f).flatMap{x->listOf(-.12f,.12f).map {y->begin(x,y)}}
        assertEquals(4,starts.map { it.frame.target }.distinct().size)
        assertEquals(4,starts.map { it.frame.path }.distinct().size)
        for(s in starts) {
            val first=s.frame.target
            s.take()
            assertEquals(1,s.frame.beat)
            assertNotEquals(first,s.frame.target)
            s.waitFrames(390)
            assertEquals(Scene.Missed,s.frame.scene)
            s.advance()
            s.take()
            assertEquals(Scene.Caught,s.frame.scene)
        }
    }

    @Test fun matchingPositionWithWrongScaleFails() {
        val s=begin()
        s.aim(1.08f)
        s.waitFrames(185)
        assertTrue(s.frame.proximity>.99f)
        assertFalse(s.frame.sizeReady)
        assertEquals(0f,s.frame.clasp)
        s.aim()
        s.waitFrames(17)
        assertEquals(0,s.frame.beat)
        s.tick()
        assertEquals(1,s.frame.beat)
    }

    @Test fun aMistimedMoveReplaysTheSameRouteAndKeepsTheFirstSeal() {
        val s=begin()
        s.take()
        val route=s.frame.path
        s.waitFrames(390)
        assertEquals(Scene.Missed,s.frame.scene)
        s.advance()
        assertEquals(route,s.frame.path)
        assertEquals(1,s.frame.beat)
        assertEquals(1,s.frame.retryCount)
        s.waitFrames(60)
        assertEquals(route[20],s.frame.blue.shadow())
    }

    @Test fun timingAndSteadinessMatter() {
        val s=begin()
        s.aim()
        s.waitFrames(119)
        assertEquals(0f,s.frame.clasp)
        s.waitFrames(13)
        s.move(-.12f,0f)
        s.tick()
        assertEquals(0f,s.frame.clasp)
        s.aim()
        s.waitFrames(18)
        assertEquals(1,s.frame.beat)
    }

    @Test fun lampHeightAndReachBothAffectProgressAndPosition() {
        val a=LanternRun{}
        val b=LanternRun{}
        a.steer(0f,-.16f,-.21f)
        b.steer(0f,.16f,.21f)
        assertTrue(a.frame.boat.y>b.frame.boat.y)
        assertTrue(a.frame.boat.z<b.frame.boat.z)
        assertTrue(a.frame.raised && a.frame.spanning)
        assertFalse(b.frame.raised || b.frame.spanning)
    }

    @Test fun fullJourneyIncludingDroppedBridgeAndFreshStart() {
        val cues=mutableListOf<Cue>()
        val s=begin(cues=cues)
        s.take()
        s.take()
        s.waitFrames(80)
        s.move(.22f,0f)
        s.waitFrames(90)
        s.move(-.44f,0f)
        s.waitFrames(90)
        s.move(.22f,0f)
        s.waitFrames(200)
        assertEquals(2,s.frame.river.gate)
        assertEquals(0f,s.frame.river.crossing)
        s.move(0f,-.14f)
        s.waitFrames(150)
        assertFalse(s.frame.river.complete)
        s.move(0f,0f,-.21f)
        s.waitFrames(85)
        assertTrue(s.frame.river.crossing>.5f)
        s.move(0f,.18f)
        s.waitFrames(60)
        assertEquals(0f,s.frame.river.crossing)
        s.move(0f,-.14f)
        s.waitFrames(151)
        assertTrue(s.frame.river.complete)
        assertEquals(7,s.frame.river.lights)
        assertEquals(1,cues.count{it==Cue.Harbour})
        s.advance()
        assertEquals(Scene.Ready,s.frame.scene)
        assertEquals(0,s.frame.beat)
        assertTrue(s.frame.path.isEmpty())
        assertEquals(0,s.frame.river.lights)
        assertFalse(s.frame.intro.active)
    }
}
