package com.xiangnuan.shadowtheatre

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

internal enum class Scene { Ready, Saved, Playing, Missed, Caught }
internal enum class Cue { Borrow, Bite, Sneeze, Saved, Replay, Guard, Near, Lock, Drop, Retry, Catch, Follow, Bank, Lantern, Harbour, Flutter, Splash }
internal data class Point(val x: Float, val y: Float) {
    fun mix(other: Point, fraction: Float) =
        Point(x + (other.x - x) * fraction, y + (other.y - y) * fraction)
}
internal data class Puppet(val x: Float, val y: Float, val depth: Float) {
    fun move(dx: Float, dy: Float, dz: Float) = Puppet(
        (x + dx).coerceIn(.16f,.84f), (y + dy).coerceIn(.25f,.78f), (depth + dz).coerceIn(.68f,1.16f))
    fun shadow() = StageOptics.shadow(this)
}

internal data class IntroFrame(
    val active: Boolean = false, val played: Boolean = false, val clock: Float = 0f,
    val look: Float = 0f, val momentum: Float = 0f, val breath: Float = 0f,
    val sneeze: Float = 0f, val tension: Float = 0f, val charge: Float = 0f,
)
internal data class StageFrame(
    val scene: Scene, val blue: Puppet, val red: Puppet, val elapsed: Float,
    val proximity: Float, val guard: Float, val pearl: Point, val effectTime: Float,
    val retryCount: Int, val intro: IntroFrame, val clasp: Float, val river: RiverFrame,
    val beat: Int, val target: Point, val path: List<Point>, val open: Boolean,
) {
    val large get() = target.y < .5f
    val sizeReady get() = if (large) red.depth <= .87f else red.depth >= .99f
    val remaining get() = (ShadowSession.TAKE_TICKS * ShadowSession.STEP - elapsed).coerceAtLeast(0f)
}

internal class ShadowSession(private val onCue: (Cue) -> Unit = {}) {
    companion object {
        const val STEP = 1f/60f
        const val TAKE_TICKS = 390
        const val TRAVEL = 120
        const val X_STEP = .028f
        const val Y_STEP = .034f
        const val DEPTH_STEP = .07f
        const val CLASP_TICKS = 18
        private val BLUE_START = Puppet(.60f,.48f,1f)
        private val RED_START = Puppet(.756f,.5f,1.04f)
    }
    private var scene = Scene.Ready
    private var blue = BLUE_START
    private var red = RED_START
    private var intro = IntroFrame()
    private var tick = 0
    private var effectTime = 0f
    private var retries = 0
    private var clasp = 0
    private var beat = 0
    private var heat = 0
    private var near = false
    private var side = 1
    private var high = false
    private var longestX = 0f
    private var longestY = 0f
    private var path = emptyList<Point>()
    private val trace = mutableListOf<Point>()
    private val river = LanternRun(onCue)
    private val target get() = Point(.5f + .135f * side * (if (beat == 0) 1 else -1),
        if (high == (beat == 0)) .34f else .65f)
    private fun gap(): Float {
        val d = red.shadow()
        return hypot(d.x - target.x,(d.y - target.y)*.72f)
    }
    val frame: StageFrame get() {
        val chase = scene == Scene.Playing
        val open = chase && tick >= TRAVEL
        val proximity = if (chase) (1f-gap()/.12f).coerceIn(0f,1f) else 0f
        val pearl = when(scene) {
            Scene.Missed -> target.copy(y = (target.y + effectTime*effectTime*1.8f).coerceAtMost(1.25f))
            Scene.Caught -> target.mix(red.shadow(), (effectTime/.28f).coerceIn(0f,1f))
            else -> blue.shadow()
        }
        return StageFrame(scene,blue,red,tick*STEP,proximity,
            if (chase && !open) proximity else 0f,pearl,effectTime,retries,intro,
            clasp.toFloat()/CLASP_TICKS,river.frame,beat,target,path,open)
    }

    fun borrow() {
        if(scene != Scene.Ready || intro.active) return
        intro = IntroFrame(active=true)
        trace.add(Point(0f,0f))
    }

    fun advance() {
        when(scene) {
            Scene.Ready -> if (intro.played && intro.sneeze <= 0f) {
                intro = IntroFrame()
                scene = Scene.Saved
                buildPath()
                onCue(Cue.Saved)
            }
            Scene.Saved -> {
                red = RED_START
                scene = Scene.Playing
                onCue(Cue.Replay)
            }
            Scene.Missed -> {
                retries++
                effectTime = 0f
                tick = 0
                near = false
                clasp = 0
                blue = poseAt(path.first())
                scene = Scene.Playing
                onCue(Cue.Retry)
            }
            Scene.Caught -> if (river.frame.complete) {
                trace.clear()
                path = emptyList()
                side = 1
                high = false
                longestX = 0f
                longestY = 0f
                blue = BLUE_START
                red = RED_START
                river.reset(1)
                near = false
                beat = 0
                tick = 0
                heat = 0
                effectTime = 0f
                clasp = 0
                retries = 0
                scene = Scene.Ready
                intro = IntroFrame()
            }
            Scene.Playing -> Unit
        }
    }

    fun move(dx: Float, dy: Float, dz: Float = 0f) {
        when(scene) {
            Scene.Ready -> {
                if (!intro.active || intro.played) return
                val old = blue
                blue = Puppet((blue.x+dx).coerceIn(.415f,.785f),
                    (blue.y+dy).coerceIn(.29f,.67f), (blue.depth+dz).coerceIn(.68f,1.16f))
                val x = blue.x-BLUE_START.x
                val y = blue.y-BLUE_START.y
                if (abs(x) > longestX) { longestX = abs(x); side = if(x>0) 1 else -1 }
                if (abs(y) > longestY) { longestY = abs(y); high = y < 0f }
                val tension = (maxOf(longestX,longestY)/.107f).coerceIn(0f,1f)
                if (intro.tension<1f && tension==1f) onCue(Cue.Bite)
                intro = intro.copy(look=((blue.x-old.x)*32f).coerceIn(-1f,1f),
                    momentum=(dx*22f).coerceIn(-1f,1f), tension=tension,
                    breath=((1f-blue.depth)/.32f).coerceIn(0f,1f))
                val point = Point(x,y)
                val last = trace.last()
                if (hypot(point.x-last.x, point.y-last.y)>.008f) {
                    // Thin old samples without ever discarding the first pose.
                    if (trace.size >= 128) for (i in 125 downTo 1 step 2) trace.removeAt(i)
                    trace.add(point)
                }
            }
            Scene.Playing -> red = red.move(dx,dy,dz)
            Scene.Caught -> if (effectTime >= .78f) river.steer(dx,dy,dz)
            else -> Unit
        }
    }

    // Retain the gesture's shape, fitting it between the two actual hiding places.
    private fun buildPath() {
        val end = target
        val start = if (beat==0) Point(.255f,.47f) else Point(1f-end.x,.99f-end.y)
        val samples = if (beat==0) trace else trace.asReversed()
        path = List(41) { i ->
            val t = i/40f
            val index = t*samples.lastIndex
            val k = index.toInt()
            val sample = samples[k].mix(samples[minOf(k+1,samples.lastIndex)],index-k)
            val base = start.mix(end, t)
            val weight = sin(t * 3.1415927f)
            if (i==40) end else Point((base.x+sample.x*weight*.93f).coerceIn(.17f,.83f),
                (base.y+sample.y*weight*1.15f-weight*.07f).coerceIn(.25f,.72f))
        }
        blue = poseAt(start)
    }
    private fun poseAt(point:Point) = Puppet(point.x,point.y,1f)
    fun tick() {
        when(scene) {
            Scene.Ready -> if(intro.active) {
                if (!intro.played) {
                    heat = if (intro.tension == 1f && blue.depth <= .801f) heat+1 else 0
                    if (heat==24) {
                        intro = intro.copy(played=true,sneeze=1f)
                        onCue(Cue.Sneeze)
                    }
                }
                intro = intro.copy(clock=(intro.clock+STEP)%60f, momentum=intro.momentum*.93f,
                    look=intro.look*.95f,charge=heat/24f,sneeze=(intro.sneeze-STEP*.78f).coerceAtLeast(0f))
            }
            Scene.Playing -> {
                tick++
                val index = (tick.toFloat()/TRAVEL).coerceAtMost(1f)*path.lastIndex
                val i = index.toInt()
                blue = poseAt(path[i].mix(path[minOf(i+1,path.lastIndex)],index-i))
                val gap = gap()
                if (!near && gap<.075f) { near=true; onCue(if (tick < TRAVEL) Cue.Guard else Cue.Near) }
                if (gap>.10f) near=false
                if (tick >= TRAVEL && gap<=.054f && frame.sizeReady) {
                    if (clasp++ == 0) onCue(Cue.Lock)
                    if (clasp >= CLASP_TICKS) {
                        if(beat==0) {
                            beat=1
                            tick=0
                            clasp=0
                            near=false
                            buildPath()
                            onCue(Cue.Lantern)
                        } else {
                            scene = Scene.Caught
                            river.reset(side)
                            onCue(Cue.Catch)
                        }
                        return
                    }
                } else clasp=0
                if(tick>=TAKE_TICKS) {
                    scene=Scene.Missed
                    onCue(Cue.Drop)
                }
            }
            Scene.Caught -> {
                effectTime = (effectTime+STEP).coerceAtMost(2f)
                if(effectTime>=.95f) river.tick()
            }
            Scene.Missed -> effectTime=(effectTime+STEP).coerceAtMost(2f)
            Scene.Saved -> Unit
        }
    }
}
