package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class ButterflyBeatTest {
    private fun CanalRun.advance(n:Int){
        repeat(n){
            tick(1/90f)
            if(act<Act.BOAT)assertTrue(beat.pose(this) in ButterflyBeat.START..(379f/24f))
        }
    }
    private fun CanalRun.feint(){
        begin();drag(-.16f,0f,0f);advance(70)
        assertEquals(Act.POUNCE,act)
        drag(.22f,.08f,0f);advance(46)
        assertEquals(Act.TEASE,act)
        assertTrue(active)
        assertEquals(1,misses)
    }
    @Test fun sneezeIsTimedToTheBodyAndFiresOnce(){
        val events=mutableListOf<Cue>()
        val r=CanalRun{events+=it}
        r.feint();assertFalse(r.beat.alive)
        r.advance(42);assertTrue(r.beat.alive)
        r.advance(400)
        assertEquals(listOf(Cue.Bite,Cue.Sneeze,Cue.Flutter),events)
        assertEquals(Act.TEASE,r.act)
    }
    @Test fun leadButterflyPerchesOnHeldPearlAndOpensCup(){
        val r=CanalRun()
        r.feint();r.advance(190)
        r.drag(-.05f,.07f,.03f)
        val perch=checkNotNull(WingPose.at(r,0))
        assertEquals(r.x,perch.x,.001f)
        assertEquals(r.y+.037f,perch.y,.001f)
        r.drag(.232f-r.x,-.118f-r.y,-r.z);r.advance(1)
        assertEquals(Act.CROSS,r.act)
        r.advance(360);assertEquals(Act.BOAT,r.act)
        assertNull(WingPose.at(r,0))
        r.reset();assertFalse(r.beat.alive)
        assertNull(WingPose.at(r,0))
        assertEquals(151f/24f,r.beat.pose(r),.001f)
    }
    @Test fun shadowCannotBeCheatedByGoingStraightToCup(){
        val r=CanalRun()
        r.begin();r.drag(.132f,-.118f,0f);r.advance(300)
        assertEquals(Act.TEASE,r.act)
        assertFalse(r.beat.atCup)
        r.drag(-.29f,.118f,0f);r.advance(200)
        assertEquals(Act.STOLEN,r.act)
        assertFalse(r.beat.alive)
        r.begin();r.drag(.16f,-.11f,0f);r.advance(120)
        assertTrue(r.beat.alive);assertEquals(Act.TEA,r.act)
    }
    @Test fun repeatedDodgeHasFreshTiming(){
        val r=CanalRun()
        r.feint();r.advance(155)
        r.drag(-.22f,-.08f,0f);r.advance(70)
        r.drag(.22f,0f,0f);r.advance(81)
        assertEquals(2,r.misses)
        assertTrue(r.beat.bloom in 0f.. .23f)
        for(i in 0 until WingPose.COUNT){
            r.advance(4)
            val pose=checkNotNull(WingPose.at(r,i))
            assertTrue(pose.scale.isFinite()&&pose.z<.5f)
        }
    }
}
