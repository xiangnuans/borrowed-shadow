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
        recover();aim(.232f,-.118f,0f);waitSteps(360)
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
            assertEquals(order,r.melody.joinToString(""))
            r.aim(.25f,.26f,0f);r.release();r.waitSteps(100)
            assertEquals(Act.MOON,r.act)
            assertEquals(-.158f,r.y,.002f)
            r.aim(0f,.26f,0f);r.waitSteps(550)
            assertEquals(Act.LURE,r.act)
            r.aim(0f,-.14f,0f);r.waitSteps(110)
            r.aim(0f,.12f,0f);r.waitSteps(235)
            assertEquals(Act.DONE,r.act)
            r.begin()
            repeat(3){r.drag(0f,.04f,0f)}
            repeat(4){r.drag(-.04f,0f,0f)}
            repeat(5){r.drag(0f,-.04f,0f)}
            repeat(4){r.drag(.04f,0f,0f)}
            repeat(2){r.drag(0f,.04f,0f)}
            assertEquals(1,r.seal.count)
            r.waitSteps(150)
            assertEquals(3,r.echo)
            assertEquals(7,events.count{it==Cue.Lantern})
            assertEquals(7,(0..6).map{CarpFlight.at(r,it)!!.x}.distinct().size)
            r.reset();assertEquals(Act.TEASE,r.act);assertEquals(0,r.lit)
            assertEquals(0,r.seal.count);assertEquals(0,r.echo)
        }
    }
    private fun CanalRun.summon(){
        sail()
        for(p in CanalRun.pools){
            aim(p.x,y,p.z);waitSteps(205)
        }
        waitSteps(100)
        aim(0f,.25f,0f);waitSteps(570)
        assertEquals(Act.LURE,act)
        assertFalse(active)
    }
    @Test fun inkRemembersTurnsThenFadesAndClears(){
        val r=CanalRun();r.summon()
        r.aim(0f,-.14f,0f);r.waitSteps(110)
        r.aim(0f,.12f,0f);r.waitSteps(230)
        assertEquals(0f,r.trace.strength,0f)
        r.aim(-.26f,.09f,.12f);r.waitSteps(52)
        r.aim(.26f,.14f,-.04f);r.waitSteps(58)
        assertTrue(r.trace.behind(0).x>.21f)
        assertTrue(r.trace.behind(58).x<-.21f)
        assertTrue(r.trace.behind(58).z>.10f)
        assertTrue(CarpFlight.at(r,0)!!.x>CarpFlight.at(r,4)!!.x)
        r.release();r.waitSteps(240)
        assertTrue(r.trace.strength<.01f)
        r.reset()
        assertEquals(0f,r.trace.behind(58).z,0f)
    }
    @Test fun moonGuidesBackFromEitherSide(){
        val r=CanalRun();r.sail()
        for(p in CanalRun.pools){r.aim(p.x,r.y,p.z);r.waitSteps(205)}
        r.aim(-.22f,.26f,0f);assertTrue(r.hint.contains("向右"))
        r.aim(.22f,.26f,0f);assertTrue(r.hint.contains("向左"))
        r.aim(0f,.26f,0f);assertEquals(Act.RETURN,r.act)
    }
    @Test fun noAutomaticWinOrBite(){
        val r=CanalRun();r.summon()
        r.waitSteps(2000)
        assertEquals(Act.LURE,r.act);assertFalse(r.bite)
        r.aim(.27f,.23f,.1f)
        assertEquals(Act.LURE,r.act)
        assertNull(CarpFlight.at(r,1))
    }
    @Test fun earlyLiftScaresFishAndRetryWorks(){
        val cues=mutableListOf<Cue>()
        val r=CanalRun{cues+=it};r.summon()
        r.aim(-.25f,-.148f,.08f);r.waitSteps(33)
        val before=CarpFlight.at(r,0)
        r.aim(.04f,.16f,.02f)
        assertEquals(before,CarpFlight.at(r,0))
        r.waitSteps(165)
        assertEquals(1,r.ripples);assertFalse(r.bite)
        assertEquals(Act.LURE,r.act);assertEquals(Cue.Bank,cues.last())
        r.aim(.12f,-.148f,.03f);r.waitSteps(105)
        assertTrue(r.bite)
        r.aim(.05f,.14f,.06f);assertEquals(Act.LEAP,r.act)
        r.waitSteps(230);assertEquals(Act.DONE,r.act)
        assertEquals(4,cues.count{it==Cue.Lantern})
    }
    @Test fun floatingPearlCanBeReleasedAndRegripped(){
        val r=CanalRun();r.summon()
        r.aim(.01f,-.14f,.02f);r.release();r.waitSteps(120)
        assertTrue(r.bite)
        r.drag(0f,.33f,0f);assertEquals(Act.LURE,r.act)
        r.begin();r.drag(0f,.33f,0f);assertEquals(Act.LEAP,r.act)
        r.waitSteps(240);assertEquals(Act.DONE,r.act)
        r.reset();assertEquals(Act.TEASE,r.act)
        assertFalse(r.bite);assertFalse(r.dipped)
        assertNull(CarpFlight.at(r,0))
        assertEquals(0f,r.flightTime,0f)
    }
    @Test fun liftedPearlResettlesAndCanStillDrawAtAllDepths(){
        for(z in listOf(-.06f,.075f,.15f)){
            val r=CanalRun();r.summon()
            r.aim(-.04f,-.14f,z);r.waitSteps(110)
            r.aim(-.04f,.132f,z)
            assertEquals(Act.LEAP,r.act)
            assertTrue(r.leapY>=PondOptics.CATCH)
            val start=r.y
            var old=start
            repeat(225){
                r.waitSteps(1)
                assertTrue(r.y<=old+.00001f && old-r.y<.003f)
                old=r.y
            }
            assertEquals(Act.DONE,r.act)
            assertEquals(PondOptics.REST,r.y,.0001f)
            assertEquals(r.y,r.trace.behind(0).y,.0001f)
            assertEquals(0f,r.trace.strength,.0001f)
            r.aim(0f,.29f,z)
            assertTrue(r.y/(PondOptics.EYE_Z-r.z)<=.1351f)
            r.waitSteps(40)
            assertTrue(r.trace.strength>.7f)
            r.reset()
            assertEquals(0f,r.leapY,0f)
        }
    }
    @Test fun shoalLeavesRoomForDragonAndMoonAtTheCrest(){
        val r=CanalRun();r.summon()
        r.aim(0f,-.14f,.075f);r.waitSteps(110)
        r.aim(0f,.15f,.075f)
        var highJump=false
        repeat(540){
            r.waitSteps(1)
            for(i in 0 until CarpFlight.COUNT){
                val f=CarpFlight.at(r,i)?:continue
                val d=PondOptics.EYE_Z-f.z
                assertTrue(f.y/d<=.304f)
                if(f.x/d<.085f)assertTrue(f.y/d<=.127f)
                if(i==0 && f.y/d>.23f)highJump=true
            }
        }
        assertTrue(highJump)
    }
    @Test fun shoalClearsOpenLotusesAndBoat(){
        val r=CanalRun();r.summon()
        r.aim(0f,-.14f,.05f);r.waitSteps(110)
        r.aim(.05f,.15f,.12f);r.waitSteps(420)
        var crossings=0
        repeat(540){
            r.waitSteps(1)
            repeat(CarpFlight.COUNT){i->
                val f=checkNotNull(CarpFlight.at(r,i))
                val deck=RiverMotion.clearance(r,f.x,f.z)
                if(deck>-.12f)crossings++
                assertTrue(f.y>=deck-.004f)
            }
        }
        assertTrue(crossings>20)
        assertTrue(RiverMotion.clearance(r,r.boatX,r.boatZ)>-.08f)
        assertTrue(RiverMotion.clearance(r,0f,.16f)>-.10f)
    }

    @Test fun eachFishSkimsWaterWithoutFallingThroughIt(){
        val r=CanalRun();r.summon()
        r.aim(0f,-.14f,.05f);r.waitSteps(110)
        r.aim(.05f,.15f,.12f);r.waitSteps(430)
        val wet=BooleanArray(CarpFlight.COUNT)
        repeat(540){
            r.waitSteps(1)
            for(i in wet.indices){
                val f=checkNotNull(CarpFlight.at(r,i))
                if(f.y<-.158f)wet[i]=true
                if(i!=0 && i!=3)assertTrue(f.y<0f)
                assertTrue(f.y>-.20f)
            }
        }
        assertTrue(wet.all{it})
    }
    @Test fun fishStayFiniteAtTheEdgesAndFollowThePearl(){
        val r=CanalRun();r.summon()
        r.aim(.28f,-.14f,.15f);r.waitSteps(108)
        r.aim(.28f,.22f,.15f)
        repeat(540){
            r.waitSteps(1)
            for(i in 0 until CarpFlight.COUNT){
                val p=CarpFlight.at(r,i)?:continue
                assertTrue(p.x in -.54f.. .54f && p.y in -.20f.. .55f && p.z in -.3f.. .36f)
                assertTrue(p.pitch.isFinite()&&p.yaw.isFinite())
            }
        }
        val before=checkNotNull(CarpFlight.at(r,4))
        r.aim(-.28f,-.14f,-.06f)
        assertEquals(before,CarpFlight.at(r,4))
        r.waitSteps(1)
        assertTrue(r.shoalX in .21f.. .27f)
        r.waitSteps(55)
        assertEquals(r.x,r.shoalX,.01f)
        assertEquals(r.y,r.shoalY,.01f)
        assertEquals(r.z,r.shoalZ,.01f)
        assertEquals(Act.DONE,r.act)
    }
}
