package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class PondOpticsTest {
    @Test fun projectionKeepsReflectionBetweenEyeAndObject(){
        var last=0f
        for(i in 0..500){
            val h=i/1000f
            val w=PondOptics.reflectionFraction(h)
            assertTrue(w>=last && w<1f)
            assertEquals(h*(1-w),-PondOptics.RIVER*w,.00001f)
            last=w
        }
        assertEquals(0f,PondOptics.reflectionFraction(-.02f),0f)
    }
    @Test fun moonAndSkyMeetWithoutAStretchedTopRow(){
        for(i in 1..440){
            val dh=PondOptics.skyline((i-1)/1000f)-PondOptics.skyline(i/1000f)
            assertTrue(dh in 0f.. .002f)
        }
        assertEquals(0f,PondOptics.skyline(.44f),.0001f)
    }
    @Test fun dragonClearsTheThrowBeforeLureControlStarts(){
        assertEquals(0f,PondOptics.retreat(4.67f),0f)
        assertEquals(1f,PondOptics.retreat(FlightPose.LENGTH),0f)
        for(i in 1..540){
            val delta=PondOptics.retreat(i/90f)-PondOptics.retreat((i-1)/90f)
            assertTrue(delta in 0f.. .014f)
        }
    }
}
