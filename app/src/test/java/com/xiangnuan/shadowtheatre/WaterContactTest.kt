package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class WaterContactTest {
    private fun fish(x:Float,y:Float) = CarpFlight(x,y,.1f,0f,0f,1f)
    @Test fun impactStaysAtTheEntryPoint(){
        val spray=WaterContact()
        spray.sample(0f,fish(0f,-.151f))
        spray.sample(.11f,fish(.03f,-.188f))
        assertEquals(.11f,spray.impact,0f)
        spray.sample(.81f,fish(.19f,-.196f))
        assertEquals(.03f,spray.x,0f)
        assertEquals(.11f,spray.impact,0f)
        spray.sample(.92f,fish(.24f,-.135f))
        spray.sample(1.06f,fish(.28f,-.186f))
        assertEquals(.28f,spray.x,0f)
        spray.reset()
        assertEquals(0f,spray.energy,0f)
    }
    @Test fun slowBrushMakesLessSprayThanDive(){
        fun hit(y:Float):Float{
            val spray=WaterContact()
            spray.sample(0f,fish(0f,y))
            spray.sample(.09f,fish(0f,-.185f))
            return spray.energy
        }
        assertTrue(hit(-.18f) in .31f.. .7f)
        assertTrue(hit(-.18f)<hit(-.11f))
    }
    @Test fun waterSettlesAndRipplesTravelOutward(){
        var radius=0f
        repeat(107){
            val age=it/90f
            val r=WaterContact.radius(age)
            assertTrue(r>radius)
            radius=r
            assertTrue(WaterContact.crown(age) in 0f..1f)
        }
        assertEquals(0f,WaterContact.fade(WaterContact.LIFETIME),0f)
        assertEquals(0f,WaterContact.crown(.38f),0f)
        for(i in 1..12){
            val v=i*.1f
            assertEquals(0f,WaterContact.height(-.1f,v),0f)
            assertTrue(WaterContact.height(v/5.8f,v)>0f)
            assertEquals(0f,WaterContact.height(v/2.9f+.001f,v),0f)
        }
    }
}
