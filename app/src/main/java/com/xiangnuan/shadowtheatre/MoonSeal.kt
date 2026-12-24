package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** One continuous stroke in the player's vertical plane. Discard tiny hand jitter,
 * and distinguish a closed loop from simply pulling the pearl back and forth. */
internal class MoonSeal {
    private var startX=0f
    private var startY=0f
    private var lastX=0f
    private var lastY=0f
    private var twiceArea=0f
    private var length=0f
    private var drawing=false
    var age=Float.POSITIVE_INFINITY
        private set
    var direction=1f
        private set
    var count=0
        private set
    val weight get()=if(age>=4.8f) 0f else
        PondOptics.ease(age/.88f)*(1-PondOptics.ease((age-3.45f)/1.35f))

    fun reset(){
        age=Float.POSITIVE_INFINITY
        count=0
        drawing=false
    }

    fun begin(x:Float,y:Float){
        if(age<4.8f)return
        startX=x;startY=y;lastX=x;lastY=y
        twiceArea=0f;length=0f;drawing=true
    }
    fun release(){ drawing=false }
    fun tick(dt:Float){ age+=dt }
    fun sample(x:Float,y:Float):Boolean{
        if(!drawing)return false
        val d=hypot(x-lastX,y-lastY)
        if(d<.006f)return false
        length+=d
        twiceArea+=(lastX-startX)*(y-startY)-(lastY-startY)*(x-startX)
        lastX=x;lastY=y
        val gap=hypot(x-startX,y-startY)
        val perimeter=length+gap
        if(length>.27f && gap<min(.05f,length*.13f) && abs(twiceArea)>.012f &&
            2*PI*abs(twiceArea)>.55*perimeter*perimeter){
            direction=sign(twiceArea)
            age=0f;count++;drawing=false
            return true
        }
        if(length>1.7f || (length>.3f && gap<.023f))begin(x,y)
        return false
    }
}
