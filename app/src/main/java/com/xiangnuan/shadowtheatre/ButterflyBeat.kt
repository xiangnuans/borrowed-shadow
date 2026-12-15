package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** Clocks for the hand-driven opening. The rig has two takes in one skin.
 * The GLB retains absolute Blender timestamps, including the first frame. */
internal class ButterflyBeat {
    companion object {
        const val START=151f/24f
    }
    var sinceMiss=Float.POSITIVE_INFINITY
        private set
    var bloom=Float.POSITIVE_INFINITY
        private set
    var atCup=false
        private set
    var pitch=0f
        private set
    var yaw=0f
        private set
    var followX=0f
        private set
    var followY=0f
        private set
    var followZ=0f
        private set
    var fromX=0f
        private set
    var fromY=0f
        private set
    val alive get()=bloom.isFinite()
    private fun burst(x:Float,y:Float) {
        fromX=x;fromY=y;bloom=0f;atCup=false
    }
    fun flinch(){sinceMiss=0f}
    fun reclaimed(r:CanalRun){
        sinceMiss=Float.POSITIVE_INFINITY
        if(!alive)burst(r.x,r.y)
    }
    fun tick(r:CanalRun,dt:Float,cue:(Cue)->Unit){
        val prev=sinceMiss
        sinceMiss+=dt
        bloom+=dt
        if(prev<.36f && sinceMiss>=.36f && r.act==Act.TEASE){
            burst(.012f,.026f)
            cue(Cue.Sneeze)
        }
        val ease=1f-exp(-dt*9f)
        val wake=if(r.act==Act.TEASE && sinceMiss>.74f)1f else 0f
        val a=atan2(r.y-.045f,max(.10f,r.x+.275f))
        pitch+=(wake*(a*30f).coerceIn(-19f,24f)-pitch)*ease
        yaw+=(wake*(r.z*96f+.058f*100f*(r.x-.1f))-yaw)*ease
        followX+=(r.x-followX)*ease
        followY+=(r.y-followY)*ease
        followZ+=(r.z-followZ)*ease
        if(alive && !atCup && bloom>.86f){
            cue(Cue.Flutter)
            atCup=true
        }
    }
    fun pose(r:CanalRun):Float {
        val t=when(r.act){
            Act.TEASE -> when{
                sinceMiss<1.46f -> 4.55f+sinceMiss
                r.tension>.001f -> 3f+r.tension
                else -> (r.age - if(sinceMiss.isFinite()) 1.46f else 0f)%3f
            }
            Act.POUNCE -> 4f+min(r.age,.54f)
            Act.STOLEN -> 6.25f+min(.75f,r.age)+r.tension
            Act.TEA -> 8f+min(1.47f,r.age)
            else -> 9.48f
        }
        return START+t
    }
}

internal data class WingPose(val x:Float,val y:Float,val z:Float,val roll:Float,val scale:Float){
    companion object {
        const val COUNT=11
        private fun ease(t:Float)=t.coerceIn(0f,1f).let{it*it*(3f-2f*it)}
        fun at(r:CanalRun,i:Int):WingPose?{
            val b=r.beat
            val t=b.bloom-.031f*i
            if(!b.alive || t<=0f || r.act>=Act.BOAT)return null
            val a=i*2.39996f
            val u=ease(t/.85f)
            val w=sin(u*PI.toFloat())
            val k=ease((t-.59f)/.89f)
            val drift=sin(t*3.2f+a)
            val circle=a+t*(1.41f+.11f*(i%3))
            val fold=if(r.act==Act.CROSS)ease((r.age-.025f*i)/.51f) else 0f
            val x=b.fromX+(.196f+.269f*cos(a)-b.fromX)*u+.096f*w
            val y=b.fromY+(.179f+.192f*sin(a)-b.fromY)*u+.103f*w
            val z=(.175f+.106f*cos(a*2))*u+(.138f+if(i==0).19f else 0f)*w
            // One alights on the pearl. Three mark the cup. The rest trace the hand.
            val perch=i==0
            val home=i in 1..3
            val tx=when{perch->r.x;home->.232f+.077f*cos(circle);else->b.followX+(.106f+.036f*(i%4))*cos(circle)}
            val ty=when{perch->r.y+.037f;home->-.083f+.028f*drift;else->b.followY+.109f+.122f*sin(circle)}
            val tz=when{perch->r.z+.018f;home->.073f*sin(circle);else->b.followZ+.088f+.104f*drift}
            val xx=x+(tx-x)*k
            val yy=y+(ty-y)*k
            val zz=z+(tz-z)*k
            val scale=(if(perch)1.27f else .64f+.17f*cos(5f*i))*(1f+.43f*w)*ease(t/.16f)
            return WingPose(xx+(.232f-xx)*fold,yy+(-.118f-yy)*fold,zz*(1-fold),
                32f*sin(a+t*2f)+34f*w*cos(a),max(.002f,scale*(1-fold)))
        }
    }
}
