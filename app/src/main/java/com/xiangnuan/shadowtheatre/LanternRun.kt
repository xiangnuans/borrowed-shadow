package com.xiangnuan.shadowtheatre

import kotlin.math.abs
import kotlin.math.sin

internal data class RiverFrame(
    val aim:Point=Point(0f,0f), val reach:Float=0f, val progress:Float=.08f, val gate:Int=0,
    val leadingSide:Int=1, val lights:Int=0, val bump:Float=0f,
    val ripple:Float=0f, val clock:Float=0f, val crossing:Float=0f,
) {
    val complete get() = gate==3
    val targetSide get() = when(gate) { 0->leadingSide; 1->-leadingSide; else -> 0 }
    val centered get() = abs(aim.x)<.044f
    val raised get() = aim.y <= -.032f
    val spanning get() = reach>=.62f
    val boat:StagePoint get() = StagePoint(
        riverCentre(progress)+aim.x*.84f-targetSide*.008f*bump,
        riverSurface(progress)+.015f+.0035f*sin(clock*5.8f)-aim.y*.70f,
        StageOptics.SCREEN_Z+.012f+.68f*progress-.021f*bump-reach*.052f)
}
internal fun riverCentre(t: Float) = .066f*sin(t*5.3f)-.025f
internal fun riverSurface(t: Float) = -.139f-.10f*t

internal class LanternRun(private val cue:(Cue)->Unit) {
    var frame=RiverFrame()
        private set
    private var settled=0
    private var touched=false
    private var started=false
    fun reset(leadingSide:Int) {
        frame=RiverFrame(leadingSide=leadingSide)
        settled=0
        touched=false
        started=false
    }
    fun steer(dx:Float,dy:Float,dz:Float) {
        if (frame.complete) return
        val aim=Point((frame.aim.x+dx*.5f).coerceIn(-.147f,.147f),
            (frame.aim.y+dy*.35f).coerceIn(-.063f,.012f))
        val reach=(frame.reach-dz*3.6f).coerceIn(0f,1f)
        if (!started && (aim!=frame.aim || reach!=frame.reach)) { cue(Cue.Follow);started=true }
        frame=frame.copy(aim=aim,reach=reach)
    }
    fun tick() {
        val next=frame.copy(bump=(frame.bump-.075f).coerceAtLeast(0f),
            ripple=(frame.ripple-.018f).coerceAtLeast(0f), clock=frame.clock+ShadowSession.STEP)
        if(next.complete) {
            frame=next.copy(progress=(next.progress+.001f).coerceAtMost(.89f))
            return
        }
        val line=marks[next.gate]
        if(next.progress<line) {
            frame=next.copy(progress=(next.progress+.004f).coerceAtMost(line))
            return
        }
        val target=next.targetSide
        val aligned=if (target==0) next.centered && next.raised && next.spanning else next.aim.x*target>=.087f
        if(aligned) {
            settled++
            if(settled>=if(target==0) 144 else 16) {
                frame=next.copy(gate=next.gate+1,lights=next.lights or (1 shl (target+1)),
                    bump=0f,ripple=1f,crossing=if(target==0) 1f else 0f)
                settled=0
                touched=false
                cue(if(frame.complete) Cue.Harbour else Cue.Lantern)
                return
            }
        } else {
            if(target!=0) settled=0 else settled=(settled-2).coerceAtLeast(0)
            if(!touched && started) { touched=true;cue(Cue.Bank);frame=next.copy(bump=1f);return }
        }
        frame=next.copy(crossing=if(target==0) settled/144f else 0f)
    }
    companion object {
        private val marks=floatArrayOf(.28f,.48f,.65f)
        fun marker(index:Int)=marks[index]
    }
}
