package com.xiangnuan.shadowtheatre

import org.junit.Assert.assertEquals
import org.junit.Test

class ShadowOpeningTest {
    @Test
    fun outwardPullOpensAndReturnReducesProgress() {
        val held = ShadowOpening.pull(0f, up = 0f, toward = 0.12f)
        assertEquals(0.75f, held, 0.001f)
        assertEquals(1f, ShadowOpening.settle(held, cancelled = false), 0f)
        assertEquals(0.50f, ShadowOpening.pull(held, up = 0f, toward = -0.04f), 0.001f)
    }

    @Test
    fun shortPullOrCancelledDragReturnsTheShadow() {
        assertEquals(0f, ShadowOpening.settle(0.45f, cancelled = false), 0f)
        assertEquals(0f, ShadowOpening.settle(1f, cancelled = true), 0f)
    }

    @Test
    fun verticalDragIsAvailableWhenDepthInputIsZero() {
        val held = ShadowOpening.pull(0f, up = 0.22f, toward = 0f)
        assertEquals(1f, ShadowOpening.settle(held, cancelled = false), 0f)
        assertEquals(1f, ShadowOpening.pull(1f, up = 0.22f, toward = 0f), 0f)
    }
}
