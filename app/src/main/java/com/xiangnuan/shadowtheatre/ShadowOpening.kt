package com.xiangnuan.shadowtheatre

import kotlin.math.abs

internal object ShadowOpening {
    const val GRIP_NAME = "ShadowTheatreGrip"
    const val RELEASE_THRESHOLD = 0.68f
    private const val PULL_RANGE_METERS = 0.16f

    fun pull(progress: Float, up: Float, toward: Float): Float {
        val distance = if (abs(toward) > 0.0005f) toward else up * 0.55f
        return (progress + distance / PULL_RANGE_METERS).coerceIn(0f, 1f)
    }

    fun settle(progress: Float, cancelled: Boolean): Float =
        if (!cancelled && progress >= RELEASE_THRESHOLD) 1f else 0f
}
