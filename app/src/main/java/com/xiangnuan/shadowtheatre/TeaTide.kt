package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** The skiff, reflected moon and final grab target share one continuous track. */
internal class TeaTide(val time:Float){
    companion object { const val LENGTH=3.85f }
    private fun ramp(a:Float,b:Float)=((time-a)/(b-a)).coerceIn(0f,1f).let{it*it*(3-2*it)}
    val moon=ramp(.09f,.57f)
    val spill=ramp(.46f,1.43f)
    val flood=ramp(.67f,2.31f)
    val reveal=ramp(1.04f,3.35f)
    val sink=ramp(1.12f,2.31f)
    val sprout=ramp(.66f,1.56f)
    val sail=ramp(1.29f,3.57f)
    val lilies=ramp(2.25f,3.74f)
    val x=.232f*(1-sail)
    val y=-.124f-.064f*sink+.021f*sin(PI.toFloat()*sprout)
    val z=.06f*sail-.09f*sin(PI.toFloat()*sail)
    val heading=38f*sin(PI.toFloat()*sail)
    val size=.59f*sprout*(.65f+.35f*sail)
    val pearlY=-.118f-.012f*moon+.028f*sail+.066f*sin(PI.toFloat()*sail)
    val pearlScale=1-.86f*moon+.86f*ramp(1.35f,3.57f)
    val washY=-.031f*(1-flood)
}
