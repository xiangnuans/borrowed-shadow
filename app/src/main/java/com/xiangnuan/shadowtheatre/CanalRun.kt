package com.xiangnuan.shadowtheatre

import kotlin.math.*

internal enum class Act { TEASE, POUNCE, STOLEN, TEA, CROSS, BOAT, MOON, RETURN, DONE }
internal data class Mooring(val x: Float, val z: Float)

internal class CanalRun(private val cue: (Cue) -> Unit = {}) {
    var act = Act.TEASE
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
        time=0f;misses=0;litAt.fill(-1f);lit=0
        boatX=0f;boatZ=.06f;speedX=0f;speedZ=0f;facing=0f
        setPearl(.10f,0f,0f); enter(Act.TEASE,Cue.Retry)
    }
    fun begin(){active=true}
    fun release(){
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
            else -> Unit
        }
    }
    fun tick(dt:Float){
        time+=dt;age+=dt
        val follow=1f-exp(-dt*7f)
        when(act){
            Act.TEASE -> {
                val close=hypot(x+.065f,y-.033f)<.078f&&abs(z)<.09f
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
                    misses++;enter(Act.TEASE,Cue.Sneeze)
                }else enter(Act.STOLEN,Cue.Lock)
            }
            Act.STOLEN -> {
                val k=(age/.57f).coerceAtMost(1f)
                setPearl(markX+(.07f-markX)*k+.1f*tension,
                    markY+(.148f-markY)*k-.084f*tension,markZ*(1-k)+.045f*tension)
            }
            Act.TEA -> if(hypot(x-.232f,y+.118f)<.072f&&abs(z)<.098f){
                setPearl(.232f,-.118f,0f);enter(Act.CROSS,Cue.Drop)
            }
            Act.CROSS -> if(age>1.6f){
                setPearl(0f,-.102f,.06f);enter(Act.BOAT,Cue.Replay)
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
                        litAt[i]=time;lastBloom=time;lit++;cue(Cue.Lantern)
                    }
                }
                if(lit==3&&time-lastBloom>.95f){
                    setPearl(0f,-.158f,.03f);enter(Act.MOON,Cue.Saved)
                }
            }
            Act.MOON -> if(!active){
                x*=1f-follow;y+=(-.158f-y)*follow
            }
            Act.RETURN -> if(age>FlightPose.LENGTH)enter(Act.DONE,Cue.Catch)
            Act.DONE -> Unit
        }
    }
    val hint:String get()=when(act){
        Act.TEASE -> if(misses>0)"扑空了，再逗逗它" else "捏住龙珠 · 靠近鼻尖"
        Act.POUNCE -> "快躲"
        Act.STOLEN -> "重新捏珠 · 向右下方拽"
        Act.TEA -> "将龙珠放入茶盏"
        Act.CROSS -> ""
        Act.BOAT -> "拖珠引船 · 莲灯  $lit / 3"
        Act.MOON -> "把水中的月亮举回天上"
        Act.RETURN -> ""
        Act.DONE -> "再游一回"
    }
}
