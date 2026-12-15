package com.xiangnuan.shadowtheatre

import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class OpeningStanceTest {
    private fun checkContact(run:CanalRun){
        val s=OpeningStance.at(run)
        assertEquals(1f,s.contact,.0001f)
        val a=Math.toRadians(s.pitch.toDouble())
        val h=Math.toRadians(s.yaw.toDouble())
        val x=-.91423*s.scale
        val z=.49273*s.scale
        val side=cos(h)*x+sin(h)*z
        assertEquals(OpeningStance.toeX.toDouble(),s.x+cos(a)*side+sin(a)*3*s.scale,.00002)
        assertEquals(-.208,s.y+sin(a)*side-cos(a)*3*s.scale,.00002)
        assertEquals(OpeningStance.toeZ.toDouble(),s.z-sin(h)*x+cos(h)*z,.00002)
    }
    @Test fun pawHoldsAsPlayerMovesPearl(){
        val r=CanalRun()
        r.begin()
        for(d in listOf(1f,-1f,1f)){
            r.drag(.2f*d,.22f*d,.09f*d)
            repeat(60){r.tick(1/90f);checkContact(r)}
        }
    }
    @Test fun capturedPearlDoesNotPlantTheAirbornePaw(){
        val r=CanalRun()
        r.begin();r.drag(-.16f,0f,0f)
        repeat(120) {
            r.tick(1/90f)
            if(r.act==Act.STOLEN){
                assertEquals(0f,r.age,.0001f)
                assertEquals(0f,OpeningStance.at(r).contact,.0001f)
                return
            }
        }
        fail("Expected a capture")
    }
    @Test fun pushOffThenLandAfterMissing(){
        val r=CanalRun()
        r.begin();r.drag(-.16f,0f,0f)
        repeat(63){r.tick(1/90f);checkContact(r)}
        assertEquals(Act.POUNCE,r.act)
        r.drag(.22f,.08f,0f)
        repeat(35){r.tick(1/90f)}
        val leap=OpeningStance.at(r)
        assertEquals(0f,leap.contact,.001f)
        assertTrue(leap.shadeX>-.23f)
        repeat(150){r.tick(1/90f)}
        assertEquals(1,r.misses)
        checkContact(r)
        assertTrue(r.beat.pose(r) in ButterflyBeat.START..6.5f)
    }
}
