package com.xiangnuan.shadowtheatre

import kotlin.math.abs
import kotlin.math.hypot

internal enum class Scene { Ready, Recording, Saved, Playing, Missed, Caught }
internal enum class Cue { Borrow, Sneeze, Record, Saved, Replay, Guard, Near, Lock, Drop, Retry, Catch, Follow, Bank, Lantern, Harbour }
internal data class Point(val x: Float, val y: Float) {
    fun mix(other: Point, fraction: Float) =
        Point(x + (other.x - x) * fraction, y + (other.y - y) * fraction)
}

internal data class Puppet(val x: Float, val y: Float, val depth: Float) {
    fun move(dx: Float, dy: Float, dz: Float) = Puppet(
        (x + dx).coerceIn(0.16f, 0.84f),
        (y + dy).coerceIn(0.25f, 0.78f),
        (depth + dz).coerceIn(0.68f, 1.16f),
    )

    fun shadow() = StageOptics.shadow(this)
}

internal data class StageFrame(
    val scene: Scene,
    val blue: Puppet,
    val red: Puppet,
    val elapsed: Float,
    val proximity: Float,
    val guard: Float,
    val pearl: Point,
    val effectTime: Float,
    val retryCount: Int,
    val intro: IntroFrame,
    val clasp: Float,
    val river: RiverFrame,
)

internal data class IntroFrame(
    val active: Boolean = false,
    val played: Boolean = false,
    val clock: Float = 0f,
    val look: Float = 0f,
    val momentum: Float = 0f,
    val breath: Float = 0f,
    val sneeze: Float = 0f,
)

internal class ShadowSession(private val onCue: (Cue) -> Unit = {}) {
    companion object {
        const val STEP = 1f / 60f
        const val TAKE_TICKS = 312
        const val CATCH_WINDOW_TICKS = 120
        const val X_STEP = 0.028f
        const val Y_STEP = 0.034f
        const val DEPTH_STEP = 0.07f
        const val CLASP_TICKS = 17
        private const val CATCH_DISTANCE = 0.023f
        private const val NEAR_DISTANCE = 0.085f
        private const val GUARD_DISTANCE = 0.13f
        private val BLUE_START = Puppet(0.226f, 0.530f, 1f)
        private val RED_START = Puppet(0.770f, 0.568f, 1.10f)
    }

    private val recording = ArrayList<Puppet>(TAKE_TICKS + 1)
    private var scene = Scene.Ready
    private var blue = BLUE_START
    private var red = RED_START
    private var tick = 0
    private var effectTime = 0f
    private var retryCount = 0
    private var near = false
    private var guarding = false
    private var guard = 0f
    private var claspTicks = 0
    private var intro = IntroFrame()
    private var sideTravel = 0f
    private var quietTicks = 0
    private var lookedSide = 1
    private val river = LanternRun(onCue)
    private var transferFrom = BLUE_START.shadow()

    val frame: StageFrame
        get() {
            val lampPoint = blue.shadow()
            val distance = distanceBetweenShadows()
            val proximity = if (scene == Scene.Playing && handoffOpen()) {
                (1f - distance / NEAR_DISTANCE).coerceIn(0f, 1f)
            } else 0f
            val pearl = when (scene) {
                Scene.Caught -> lampPointForTransfer()
                Scene.Missed -> lampPoint.copy(y = (lampPoint.y + 1.8f * effectTime * effectTime).coerceAtMost(1.2f))
                else -> lampPoint.copy(x = lampPoint.x - 0.031f * guard, y = lampPoint.y - 0.032f * guard)
            }
            return StageFrame(scene, blue, red, tick * STEP, proximity, guard, pearl, effectTime, retryCount,
                intro, claspTicks.toFloat() / CLASP_TICKS, river.frame)
        }

    fun borrow() { intro = IntroFrame(active = true) }

    fun advance() {
        when (scene) {
            Scene.Ready -> if (!intro.active || intro.played) startRecording()
            Scene.Caught -> if (river.frame.complete) startRecording()
            Scene.Saved -> {
                tick = 0
                red = RED_START
                blue = recording.first()
                scene = Scene.Playing
                onCue(Cue.Replay)
            }
            Scene.Missed -> {
                tick = TAKE_TICKS - CATCH_WINDOW_TICKS
                blue = recording[tick]
                effectTime = 0f
                near = false
                claspTicks = 0
                retryCount++
                scene = Scene.Playing
                onCue(Cue.Retry)
            }
            Scene.Recording, Scene.Playing -> Unit
        }
    }

    fun move(dx: Float, dy: Float, dz: Float = 0f) {
        when (scene) {
            Scene.Ready -> {
                blue = blue.move(dx, dy, dz)
                if (intro.active && abs(dx) + abs(dy) + abs(dz) > 0.002f) {
                    sideTravel += abs(dx)
                    quietTicks = 0
                    if (abs(dx) > 0.002f && !intro.played) lookedSide = if (dx > 0f) -1 else 1
                    intro = intro.copy(look = (dx * 41f).coerceIn(-1f, 1f), momentum = (dx * 23f).coerceIn(-1f, 1f))
                }
            }
            Scene.Recording -> blue = blue.move(dx, dy, dz)
            Scene.Saved, Scene.Playing, Scene.Missed -> red = red.move(dx, dy, dz)
            Scene.Caught -> {
                if (effectTime >= 0.78f) river.steer(dx, dy, dz)
            }
        }
    }

    fun tick() {
        when (scene) {
            Scene.Recording -> {
                recording.add(blue)
                tick++
                if (tick == TAKE_TICKS) {
                    scene = Scene.Saved
                    onCue(Cue.Saved)
                }
            }
            Scene.Playing -> {
                tick++
                blue = recording[tick]
                val gap = distanceBetweenShadows()
                updateGuard(gap)
                if (handoffOpen()) {
                    if (!near && gap < NEAR_DISTANCE) {
                        near = true
                        onCue(Cue.Near)
                    }
                    if (gap >= NEAR_DISTANCE + 0.01f) near = false
                    if (gap <= CATCH_DISTANCE) {
                        if (claspTicks == 0) onCue(Cue.Lock)
                        claspTicks++
                    } else {
                        claspTicks = 0
                    }
                    if (claspTicks == CLASP_TICKS) {
                        transferFrom = blue.shadow()
                        scene = Scene.Caught
                        river.reset(lookedSide)
                        onCue(Cue.Catch)
                        return
                    }
                }
                if (tick == TAKE_TICKS) {
                    scene = Scene.Missed
                    onCue(Cue.Drop)
                }
            }
            Scene.Caught -> {
                effectTime = (effectTime + STEP).coerceAtMost(2f)
                if (effectTime >= 0.95f) river.tick()
            }
            Scene.Missed -> effectTime = (effectTime + STEP).coerceAtMost(2f)
            Scene.Ready -> if (intro.active) tickIntro()
            Scene.Saved -> Unit
        }
    }

    private fun startRecording() {
        if (scene == Scene.Caught) blue = BLUE_START
        recording.clear()
        recording.add(blue)
        red = RED_START
        tick = 0
        retryCount = 0
        effectTime = 0f
        near = false
        guarding = false
        guard = 0f
        claspTicks = 0
        intro = IntroFrame()
        river.reset(lookedSide)
        scene = Scene.Recording
        onCue(Cue.Record)
    }

    private fun handoffOpen() = tick >= TAKE_TICKS - CATCH_WINDOW_TICKS

    private fun tickIntro() {
        quietTicks++
        val gathering = !intro.played && sideTravel >= 0.075f
        val sneezeNow = gathering && quietTicks >= 26
        if (sneezeNow) onCue(Cue.Sneeze)
        intro = intro.copy(
            played = intro.played || sneezeNow,
            clock = (intro.clock + STEP) % 60f,
            look = intro.look * 0.93f,
            momentum = intro.momentum * 0.87f,
            breath = if (gathering && !sneezeNow) (quietTicks / 26f).coerceAtMost(1f) else 0f,
            sneeze = if (sneezeNow) 1f else (intro.sneeze - STEP * 1.45f).coerceAtLeast(0f),
        )
    }

    private fun updateGuard(gap: Float) {
        if (handoffOpen()) {
            guarding = false
            guard = 0f
            return
        }
        if (!guarding && gap < GUARD_DISTANCE) {
            guarding = true
            onCue(Cue.Guard)
        }
        if (gap > GUARD_DISTANCE + 0.02f) guarding = false
        val target = if (guarding) 1f else 0f
        guard += (target - guard) * 0.24f
        if (guard < 0.01f) guard = 0f
    }

    private fun distanceBetweenShadows(): Float {
        val source = blue.shadow()
        val target = red.shadow()
        return hypot(source.x - target.x, source.y - target.y)
    }

    private fun lampPointForTransfer(): Point {
        val progress = (effectTime / 0.28f).coerceIn(0f, 1f)
        val received = red.shadow().copy(x = red.shadow().x + 0.032f)
        val position = transferFrom.mix(received, progress)
        return position.copy(y = position.y - 0.036f * 4f * progress * (1f - progress))
    }
}
