package com.xiangnuan.shadowtheatre

import org.junit.Assert.*
import org.junit.Test

class CanalRunTest {
    private fun CanalRun.waitSteps(n:Int){repeat(n){tick(1/90f)}}
    private fun CanalRun.aim(a:Float,b:Float,c:Float){
        begin()
        drag(a-x,b-y,c-z)
    }
    private fun CanalRun.steal(){
        aim(-.065f,0f,0f);waitSteps(175)
        assertEquals(Act.STOLEN,act)
    }
    private fun CanalRun.recover(){
        steal();begin();drag(.16f,-.11f,0f)
        assertEquals(Act.TEA,act)
    }
    private fun CanalRun.sail(){
        recover();aim(.232f,-.118f,0f);waitSteps(160)
        assertEquals(Act.BOAT,act)
    }
    @Test fun dodgeAndLooseGrip(){
        val r=CanalRun()
        r.aim(-.065f,0f,0f);r.waitSteps(70)
        assertEquals(Act.POUNCE,r.act)
        r.drag(.21f,0f,0f);r.waitSteps(50)
        assertEquals(1,r.misses);r.steal()
        r.begin();r.drag(.085f,0f,0f)
        r.release();r.waitSteps(50)
        assertEquals(Act.STOLEN,r.act);assertEquals(0f,r.tension,.0001f)
    }
    @Test fun wrongDepthDoesNotOpenCup(){
        val r=CanalRun();r.recover()
        r.aim(.232f,-.118f,-.119f);r.waitSteps(190)
        assertEquals(Act.TEA,r.act)
    }
    @Test fun onlyBoatCanLightFlowers(){
        val r=CanalRun();r.sail()
        r.aim(.26f,r.y,-.12f);r.release();r.waitSteps(500)
        assertEquals(0,r.lit)
    }
    @Test fun everyOrderAndRecovery(){
        for(order in listOf("012","021","102","120","201","210")){
            val events=mutableListOf<Cue>()
            val r=CanalRun{events.add(it)}
            r.sail()
            for(ch in order){
                val p=CanalRun.pools[ch-'0']
                r.aim(p.x,r.y,p.z)
                r.waitSteps(208)
            }
            r.waitSteps(100)
            assertEquals(order,Act.MOON,r.act)
            assertEquals(3,events.count{it==Cue.Lantern})
            r.aim(.25f,.26f,0f);r.release();r.waitSteps(100)
            assertEquals(Act.MOON,r.act)
            assertEquals(-.158f,r.y,.002f)
            r.aim(0f,.26f,0f);r.waitSteps(550)
            assertEquals(Act.DONE,r.act)
            r.reset();assertEquals(Act.TEASE,r.act);assertEquals(0,r.lit)
        }
    }
}
