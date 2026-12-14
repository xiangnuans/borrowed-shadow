package com.xiangnuan.shadowtheatre

import kotlin.math.abs
import kotlin.math.sin

internal data class RiverFrame(
    val aim: Point = Point(0f, 0f),
    val progress: Float = 0.08f,
    val gate: Int = 0,
    val leadingSide: Int = 1,
    val lights: Int = 0,
    val bump: Float = 0f,
    val ripple: Float = 0f,
    val clock: Float = 0f,
) {
    val complete: Boolean get() = gate == 3
    val targetSide: Int get() = when (gate) {
        0 -> leadingSide
        1 -> -leadingSide
        else -> 0
    }
    val boat: StagePoint get() = StagePoint(
        riverCentre(progress) + aim.x * 0.84f - targetSide * 0.008f * bump,
        riverSurface(progress) + 0.015f + 0.0035f * sin(clock * 5.8f),
        StageOptics.SCREEN_Z + 0.012f + 0.68f * progress - 0.021f * bump,
    )
}

internal fun riverCentre(t: Float) = 0.066f * sin(t * 5.3f) - 0.025f

internal fun riverSurface(t: Float) = -0.139f - 0.10f * t

internal class LanternRun(private val cue: (Cue) -> Unit) {
    var frame = RiverFrame()
        private set
    private var settledTicks = 0
    private var touchedBank = false
    private var startedSteering = false

    fun reset(leadingSide: Int) {
        frame = RiverFrame(leadingSide = leadingSide)
        settledTicks = 0
        touchedBank = false
        startedSteering = false
    }

    fun steer(dx: Float, dy: Float, dz: Float) {
        val old = frame.aim
        val aim = Point((old.x + dx * 0.5f).coerceIn(-0.18f, 0.18f),
            (old.y + dy * 0.25f - dz * 0.14f).coerceIn(-0.07f, 0.07f))
        if (!startedSteering && aim != old) {
            startedSteering = true
            cue(Cue.Follow)
        }
        frame = frame.copy(aim = aim)
    }

    fun tick() {
        val next = frame.copy(bump = (frame.bump - 0.075f).coerceAtLeast(0f),
            ripple = (frame.ripple - 0.032f).coerceAtLeast(0f), clock = frame.clock + ShadowSession.STEP)
        if (next.complete) {
            frame = next.copy(progress = (next.progress + 0.004f).coerceAtMost(0.89f))
            return
        }
        val line = marks[next.gate]
        if (next.progress < line) {
            frame = next.copy(progress = (next.progress + 0.0052f).coerceAtMost(line))
            return
        }
        val target = next.targetSide
        val onLine = if (target == 0) abs(next.aim.x) <= 0.040f else next.aim.x * target >= 0.087f
        if (onLine) {
            settledTicks++
            if (settledTicks >= 12) {
                val light = 1 shl (target + 1)
                frame = next.copy(gate = next.gate + 1, lights = next.lights or light, bump = 0f, ripple = 1f)
                settledTicks = 0
                touchedBank = false
                cue(if (frame.complete) Cue.Harbour else Cue.Lantern)
                return
            }
        } else {
            settledTicks = 0
            if (!touchedBank && startedSteering) {
                touchedBank = true
                frame = next.copy(bump = 1f)
                cue(Cue.Bank)
                return
            }
        }
        frame = next
    }

    companion object {
        private val marks = floatArrayOf(0.28f, 0.55f, 0.78f)
        fun marker(progress: Int) = marks[progress]
    }
}
