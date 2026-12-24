package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class MoonSealTest {
    private fun draw(seal:MoonSeal,dir:Int,r:Float=.08f):Int {
        seal.begin(r,0f)
        return (1..75).count {
            val a=dir*it*2f*PI.toFloat()/75
            seal.sample(r*cos(a),r*sin(a))
        }
    }

    @Test fun bothDirectionsAndCooldown(){
        val seal=MoonSeal()
        assertEquals(1,draw(seal,1))
        assertEquals(1f,seal.direction,0f)
        assertEquals(0,draw(seal,1))
        seal.tick(1.4f)
        assertEquals(1f,seal.weight,0f)
        seal.tick(4f)
        assertEquals(0f,seal.weight,0f)
        assertEquals(1,draw(seal,-1))
        assertEquals(-1f,seal.direction,0f)
        assertEquals(2,seal.count)
        seal.reset()
        assertEquals(0,seal.count)
        assertEquals(0f,seal.weight,0f)
    }
    @Test fun tremorLineAndInterruptedLoopDoNotFire(){
        val seal=MoonSeal()
        assertEquals(0,draw(seal,1,.014f))
        seal.begin(0f,0f)
        repeat(60){assertFalse(seal.sample(.19f*sin(it*.4f),.002f*cos(it*.3f)))}
        seal.begin(.09f,0f)
        repeat(70){
            if(it==35)seal.release()
            val a=it*2f*PI.toFloat()/70
            assertFalse(seal.sample(.09f*cos(a),.09f*sin(a)))
        }
    }
}
