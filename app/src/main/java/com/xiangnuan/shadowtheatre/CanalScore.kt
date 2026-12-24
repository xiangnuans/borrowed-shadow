package com.xiangnuan.shadowtheatre

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import kotlin.math.abs

/** Both stems share a 24-beat period. Keep them running in phase, opening
 * the breath and current as the curtain parts. No I/O on the frame loop. */
internal class CanalScore(context: Context): AutoCloseable {
    private val pool=SoundPool.Builder().setMaxStreams(9).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).build()
    private val loaded=mutableSetOf<Int>()
    private var strings=0
    private var current=0
    private var gain=-1f
    private var live=false
    private var closed=false
    init {
        pool.setOnLoadCompleteListener { _,id,status ->
            if(!closed && status==0)loaded.add(id)
            else if(status!=0)Log.w("CanalScore","Sample unavailable: $status")
        }
    }
    private val silk=pool.load(context,R.raw.silk,1)
    private val river=pool.load(context,R.raw.estuary,1)
    private val chime=pool.load(context,R.raw.chord,1)
    private val bloom=pool.load(context,R.raw.resolve,1)
    private val rates=floatArrayOf(.749154f,1f,1.259921f)
    fun resume(active:Boolean){
        live=active
        if(active)pool.autoResume() else pool.autoPause()
    }
    fun play(cue:Cue,r:CanalRun):Boolean {
        if(!live)return false
        if(cue==Cue.Lantern && (r.act==Act.BOAT || r.act==Act.DONE) && chime in loaded){
            val i=r.melody[(if(r.act==Act.DONE)r.echo else r.lit)-1]
            val stream=pool.play(chime,.86f-.18f*i,.50f+.18f*i,2,0,rates[i])
            Log.i("CanalScore","note=$i echo=${r.echo} stream=$stream")
            return stream!=0
        }
        if(cue==Cue.Harbour && bloom in loaded){
            val stream=pool.play(bloom,.69f,.69f,2,0,1f)
            Log.i("CanalScore","resolve=${r.act} stream=$stream")
            return stream!=0
        }
        return false
    }
    fun mix(r:CanalRun,music:Boolean){
        if(!live || silk !in loaded || river !in loaded)return
        if(strings==0 || current==0){
            strings=pool.play(silk,0f,0f,5,-1,1f)
            current=pool.play(river,0f,0f,5,-1,1f)
            Log.i("CanalScore","strings=$strings river=$current")
            if(strings==0 || current==0){
                if(strings!=0)pool.stop(strings)
                if(current!=0)pool.stop(current)
                return
            }
        }
        val tide=when{
            r.act>=Act.BOAT -> 1f
            r.act==Act.CROSS -> PondOptics.ease(r.age/3.6f)
            else -> 0f
        }
        val level=if(music)tide else -2f
        if(level==gain || (level>0f && level<1f && abs(level-gain)<.004f))return
        gain=level
        val a=if(music).31f-.10f*tide else 0f
        val b=if(music).29f*tide else 0f
        pool.setVolume(strings,a,a*.86f)
        pool.setVolume(current,b*.83f,b)
    }
    override fun close(){
        closed=true
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}
