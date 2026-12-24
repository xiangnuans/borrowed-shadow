package com.xiangnuan.shadowtheatre

import kotlin.math.*

internal enum class Act { TEASE, POUNCE, STOLEN, TEA, CROSS, BOAT, MOON, RETURN, LURE, LEAP, DONE }
internal data class Mooring(val x: Float, val z: Float)

internal class CanalRun(private val cue: (Cue) -> Unit = {}) {
    var act = Act.TEASE
        private set
    var beat=ButterflyBeat()
        private set
    var age = 0f
    var time = 0f
    var x = .10f
    var y = 0f
    var z = 0f
    var angle = 0f
    var active = false
    var tension = 0f
    var misses = 0
    var boatX = 0f
    var boatZ = .06f
    var facing = 0f
    var speedX = 0f
    var speedZ = 0f
    var lit = 0
    val litAt = FloatArray(3){ -1f }
    var ripples=0
        private set
    var dipped=false
        private set
    var bite=false
        private set
    var startled=0f
        private set
    var gaze=0f
        private set
    var facingPearl=0f
        private set
    var flightTime=0f
        private set
    var swimPhase=0f
        private set
    var leapTime=0f
        private set
    var leapY=0f
        private set
    var leapX=0f
        private set
    var leapZ=0f
        private set
    val trace = PearlTrace()
    val seal = MoonSeal()
    val melody = IntArray(3)
    var echo = 0
        private set
    var grip = 0f
        private set
    var shoalX=0f
        private set
    var shoalY=0f
        private set
    var shoalZ=0f
        private set
    var escapeFrom:CarpFlight?=null
        private set
    private var lastBloom = 0f
    private var markX = 0f
    private var markY = 0f
    private var markZ = 0f
    companion object {
        val pools = listOf(Mooring(-.26f,-.12f),Mooring(.0f,.16f),Mooring(.26f,-.12f))
        const val STEP = .04f
    }
    private fun enter(next: Act, sound: Cue) {
        act=next;age=0f;tension=0f;active=false
        cue(sound)
    }
    private fun setPearl(a:Float,b:Float,c:Float){x=a;y=b;z=c}
    fun reset(){
        trace.clear(0f,0f,0f)
        seal.reset();melody.fill(0);echo=0;grip=0f
        beat=ButterflyBeat()
        escapeFrom=null; shoalX=0f; shoalY=0f; shoalZ=0f
        dipped=false; bite=false; ripples=0; startled=0f
        swimPhase=0f
        flightTime=0f; leapTime=0f; leapY=0f; gaze=0f; facingPearl=0f; angle=0f
        time=0f;misses=0;litAt.fill(-1f);lit=0
        boatX=0f;boatZ=.06f;speedX=0f;speedZ=0f;facing=0f
        setPearl(.10f,0f,0f); enter(Act.TEASE,Cue.Retry)
    }
    fun begin(){
        if(!active && act==Act.DONE)seal.begin(x,y)
        active=true
    }
    fun release(){
        seal.release()
        active=false
        if(act==Act.STOLEN&&tension>0f){tension=0f;cue(Cue.Drop)}
    }
    fun drag(dx:Float,dy:Float,dz:Float){
        if(!active)return
        when(act){
            Act.TEASE, Act.POUNCE, Act.TEA -> setPearl((x+dx).coerceIn(-.36f,.36f),(y+dy).coerceIn(-.19f,.24f),(z+dz).coerceIn(-.12f,.09f))
            Act.STOLEN -> {
                tension=(tension + (.9f*dx-dy+dz)/.18f).coerceIn(0f,1f)
                if(tension>=.999f){
                    beat.reclaimed(this)
                    setPearl(-.05f,0f,0f)
                    enter(Act.TEA,Cue.Catch)
                }
            }
            Act.BOAT -> {
                x=(x+dx).coerceIn(-.36f,.36f)
                z=(z+dz-dy).coerceIn(-.26f,.22f)
            }
            Act.MOON -> {
                x=(x+dx).coerceIn(-.32f,.32f)
                y=(y+dy).coerceIn(-.18f,.30f)
                if(y>=.225f && abs(x)<.075f)enter(Act.RETURN,Cue.Harbour)
            }
            Act.LURE, Act.DONE -> {
                if(act==Act.LURE && dipped && !bite && y+dy>-.065f)
                    escapeFrom=CarpFlight.at(this,0)
                val depth=(z+dz).coerceIn(-.06f,.15f)
                setPearl((x+dx).coerceIn(-.28f,.28f),
                    (y+dy).coerceIn(-.148f,PondOptics.liftLimit(depth)),depth)
                if(act==Act.DONE && seal.sample(x,y)){
                    echo=0
                    cue(Cue.Harbour)
                }
                if(act==Act.LURE){
                    if(!dipped && y<=-.115f){
                        dipped=true
                        cue(Cue.Drop)
                    }
                    if(dipped && !bite && y>-.065f){
                        dipped=false
                        tension=0f
                        startled=.8f
                        ripples++
                        cue(Cue.Bank)
                    }
                    if(bite && y>=PondOptics.CATCH){
                        leapX=x; leapY=y; leapZ=z
                        shoalX=x; shoalY=y; shoalZ=z
                        enter(Act.LEAP,Cue.Harbour)
                        cue(Cue.Splash)
                    }
                }
            }
            else -> Unit
        }
    }
    fun tick(dt:Float){
        time+=dt;age+=dt
        grip+=((if(active)1f else 0f)-grip)*(1-exp(-dt*18f))
        if(act<Act.BOAT)beat.tick(this,dt,cue)
        val follow=1f-exp(-dt*7f)
        if(act>=Act.RETURN)flightTime+=dt
        if(act>=Act.LEAP)leapTime+=dt
        if(act==Act.LEAP){
            y=PondOptics.rebound(leapY,leapTime)
            shoalY=y
        }
        if(act==Act.DONE){
            seal.tick(dt)
            if(seal.count>0 && echo<3 && seal.age>=.48f+echo*.42f){
                echo++
                cue(Cue.Lantern)
            }
            trace.step(x,y,z,dt)
            shoalX+=(x-shoalX)*follow
            shoalY+=(y-shoalY)*follow
            shoalZ+=(z-shoalZ)*follow
        }
        if(act>=Act.LURE){
            swimPhase=RiverMotion.swimPhase(dt,startled,swimPhase)
            // Let the head lead, then let the long neck follow the pearl.
            gaze+=((y-.11f).coerceIn(-.24f,.11f)-gaze)*follow
            facingPearl+=((.16f-x).coerceIn(-.12f,.37f)-facingPearl)*follow
        }
        when(act){
            Act.TEASE -> {
                if(beat.atCup && inCup()){
                    serve();return
                }
                val close=beat.sinceMiss>.59f && hypot(x+.065f,y-.033f)<.078f&&abs(z)<.09f
                tension=(tension+dt*(if(close)1.45f else -3f)).coerceIn(0f,1f)
                if(tension==1f){
                    markX=x;markY=y;markZ=z
                    val held=active
                    enter(Act.POUNCE,Cue.Bite)
                    active=held // a held pearl can still escape
                }
            }
            Act.POUNCE -> if(age>.53f){
                if(hypot(hypot(x-markX,y-markY),z-markZ)>.079f){
                    // Keep the real hand attached through a successful feint.
                    misses++
                    act=Act.TEASE;age=0f;tension=0f
                    beat.flinch()
                }else enter(Act.STOLEN,Cue.Lock)
            }
            Act.STOLEN -> {
                val k=(age/.57f).coerceAtMost(1f)
                setPearl(markX+(.07f-markX)*k+.1f*tension,
                    markY+(.148f-markY)*k-.084f*tension,markZ*(1-k)+.045f*tension)
            }
            Act.TEA -> if(inCup())serve()
            Act.CROSS -> {
                val tide=TeaTide(age)
                val settle=(age/.22f).coerceIn(0f,1f).let{it*it*(3-2*it)}
                setPearl(markX+(tide.x-markX)*settle,markY+(tide.pearlY-markY)*settle,
                    markZ+(tide.z-markZ)*settle)
                if(age-dt<.72f && age>=.72f)cue(Cue.Borrow)
                if(age>=TeaTide.LENGTH)enter(Act.BOAT,Cue.Replay)
            }
            Act.BOAT -> {
                val dx=x-boatX;val dz=z-boatZ
                val gain=if(active)min(5.8f,.40f/max(.001f,hypot(dx,dz)))else 0f
                speedX+=(dx*gain-speedX)*follow;speedZ+=(dz*gain-speedZ)*follow
                if(hypot(speedX,speedZ)>.028f){
                    val diff=atan2(-speedZ,speedX)-facing
                    facing+=atan2(sin(diff),cos(diff))*follow
                }
                boatX=(boatX+speedX*dt).coerceIn(-.36f,.36f)
                boatZ=(boatZ+speedZ*dt).coerceIn(-.26f,.22f)
                pools.forEachIndexed { i,p ->
                    if(litAt[i]<0f&&hypot(p.x-boatX,p.z-boatZ)<.082f){
                        melody[lit]=i;litAt[i]=time;lastBloom=time;lit++;cue(Cue.Lantern)
                    }
                }
                if(lit==3&&time-lastBloom>.95f){
                    setPearl(0f,-.158f,.03f);enter(Act.MOON,Cue.Saved)
                }
            }
            Act.MOON -> if(!active){
                x*=1f-follow;y+=(-.158f-y)*follow
            }
            Act.RETURN -> if(age>=FlightPose.LENGTH){
                setPearl(.12f,.012f,.075f)
                enter(Act.LURE,Cue.Near)
            }
            Act.LURE -> {
                startled=max(0f,startled-dt)
                // The pearl floats when released. A player can re-grip to lift.
                if(dipped && !bite){
                    tension=(tension+dt/1.05f).coerceAtMost(1f)
                    if(tension>=1f){
                        bite=true
                        cue(Cue.Lantern)
                    }
                }
            }
            Act.LEAP -> if(age>=2.45f){
                trace.clear(x,y,z)
                enter(Act.DONE,Cue.Catch)
            }
            Act.DONE -> Unit
        }
    }
    private fun inCup()=hypot(x-.232f,y+.118f)<.072f && abs(z)<.098f
    private fun serve(){
        markX=x;markY=y;markZ=z
        enter(Act.CROSS,Cue.Drop)
    }
    val hint:String get()=when(act){
        Act.TEASE -> when{
            beat.sinceMiss<1.28f -> ""
            tension>.48f -> "它盯上了…"
            beat.atCup -> "带蝶入盏"
            else -> "捏珠靠近鼻尖"
        }
        Act.POUNCE -> "快躲！"
        Act.STOLEN -> when {
            tension>.65f -> "快松口了 · 再拽一下"
            active -> "向右下方拽"
            else -> "松手再捏 · 向右下方拽"
        }
        Act.TEA -> if(z<=-.098f) "往回收一点" else "捏珠入盏"
        Act.CROSS -> ""
        Act.BOAT -> "拖珠引船 · 莲灯  $lit / 3"
        Act.MOON -> when {
            y>.16f && x<=-.075f -> "向右靠近月心"
            y>.16f && x>=.075f -> "向左靠近月心"
            y>.16f && x<=-.075f -> "向右靠近月心"
            else -> "把水中的月亮举回天上"
        }
        Act.RETURN -> ""
        Act.LURE -> when{
            bite -> "咬住了 · 向上提珠"
            dipped -> "等它咬珠…"
            startled>0f -> "惊跑了 · 再点一次水"
            else -> "把月珠轻轻放到水面"
        }
        Act.LEAP -> ""
        Act.DONE -> when {
            seal.age<4.8f -> "七鲤抱月 · 听莲灯回奏"
            trace.strength>.15f -> "连成一圈 · 点此重游"
            else -> "捏珠画圆 · 点此重游"
        }
    }
}
