package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class TeaTideTest {
    @Test fun rippleBeforeCurtainsAndSkiffBeforeHandOff(){
        val start=TeaTide(0f)
        assertEquals(.232f,start.x,1e-6f)
        assertEquals(-.118f,start.pearlY,1e-6f)
        assertEquals(0f,start.size,0f)
        val ripple=TeaTide(.91f)
        assertTrue(ripple.moon==1f&&ripple.spill>0f&&ripple.flood>0f&&ripple.reveal==0f)
        assertTrue(ripple.size>0f&&ripple.sail==0f)
        val end=TeaTide(TeaTide.LENGTH)
        assertEquals(0f,end.x,1e-6f)
        assertEquals(-.188f,end.y,1e-6f)
        assertEquals(.06f,end.z,1e-6f)
        assertEquals(-.102f,end.pearlY,1e-6f)
        assertEquals(.59f,end.size,1e-6f)
        assertEquals(1f,end.pearlScale,1e-6f)
        assertTrue(end.flood==1f&&end.lilies==1f&&end.reveal==1f)
    }
    @Test fun noSingleFrameJumps(){
        var old=TeaTide(0f)
        repeat(360){
            val next=TeaTide((it+1)/90f)
            assertTrue(kotlin.math.abs(next.y-old.y)<.004f)
            assertTrue(kotlin.math.abs(next.x-old.x)<.004f)
            assertTrue(kotlin.math.abs(next.pearlY-old.pearlY)<.004f)
            assertTrue(next.reveal>=old.reveal && next.flood>=old.flood)
            old=next
        }
    }
}
