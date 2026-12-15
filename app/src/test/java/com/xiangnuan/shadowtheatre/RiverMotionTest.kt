package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class RiverMotionTest {
    @Test fun stillBoatLeavesNoFoam(){
        assertEquals(0f,RiverMotion.wake(0f,0f),0f)
        assertEquals(0f,RiverMotion.wake(.005f,-.002f),0f)
        assertEquals(RiverMotion.wake(.12f,0f),RiverMotion.wake(0f,-.12f),1e-6f)
        assertEquals(1f,RiverMotion.wake(.4f,0f),0f)
    }
    @Test fun centralLotusClearsTheMooredBow(){
        val rest=RiverMotion.drift(.02f,1f,true)
        assertTrue(rest>.14f)
        assertTrue(RiverMotion.drift(.02f,0f,true)<.072f)
        assertEquals(0f,RiverMotion.drift(.2f,1f,true),0f)
    }
    @Test fun lotusOpensOutsideIn(){
        for(j in 0..20){
            val bud=RiverMotion.petalAngle(j,-1f,0f)
            val near=RiverMotion.petalAngle(j,-1f,1f)
            val open=RiverMotion.petalAngle(j,1.2f,0f)
            assertTrue(bud>near && near>open)
            assertTrue(open in 0f..41f)
        }
        assertTrue(RiverMotion.petalAngle(0,.24f,0f)<65f)
        assertEquals(75f,RiverMotion.petalAngle(14,.24f,0f),0f)
    }
    @Test fun startledFishDoesNotJumpBetweenTailPoses(){
        var phase=0f
        repeat(900){ i->
            val next=RiverMotion.swimPhase(1/90f,if(i%17==0).8f else 0f,phase)
            val turn=(next-phase+6.2831855f)%6.2831855f
            assertTrue(turn in .099f.. .234f)
            phase=next
        }
    }
}
