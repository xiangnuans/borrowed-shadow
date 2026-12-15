package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class CarpStrokeTest {
    private fun fish(yaw:Float,y:Float=-.19f)=CarpFlight(0f,y,0f,yaw,0f,1f)

    @Test fun turnCrossesSeamWithoutSpinning(){
        val s=CarpStroke(0)
        s.sample(0f,0f,fish(179f))
        repeat(30){s.sample((it+1)/90f,0f,fish(-179f));assertTrue(abs(s.yaw)>175f)}
    }
    @Test fun bankIsBoundedAndTailFollowsTurn(){
        val a=CarpStroke(2);val b=CarpStroke(2)
        a.sample(0f,0f,fish(0f));b.sample(0f,0f,fish(0f))
        a.sample(.02f,.18f,fish(165f));b.sample(.02f,.18f,fish(0f))
        assertTrue(a.yaw in 7f..14f)
        assertTrue(a.roll>b.roll)
        assertTrue(b.hip-a.hip>b.tail-a.tail)
        a.reset();a.sample(.025f,0f,fish(-75f))
        assertEquals(-75f,a.yaw,3.5f)
    }
    @Test fun wrappingPhaseHasNoFinSnap(){
        val a=CarpStroke(3);val b=CarpStroke(3)
        a.sample(2f,2f*PI.toFloat(),fish(0f));b.sample(2f,0f,fish(0f))
        assertEquals(a.fan,b.fan,.001f);assertEquals(a.lift,b.lift,.001f)
        assertEquals(a.sweep,b.sweep,.001f);assertEquals(a.tail,b.tail,.001f)
    }
    @Test fun submergedFishBeatsHarderThanGlidingFish(){
        val wet=CarpStroke(1);val dry=CarpStroke(1)
        var water=0f;var air=0f
        repeat(180){
            wet.sample(it/90f,it*.1f,fish(0f));dry.sample(it/90f,it*.1f,fish(0f,.08f))
            water+=abs(wet.tail);air+=abs(dry.tail)
        }
        assertTrue(water>1.8f*air)
    }
}
