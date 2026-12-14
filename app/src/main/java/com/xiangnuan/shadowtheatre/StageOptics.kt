package com.xiangnuan.shadowtheatre

internal data class StagePoint(val x: Float, val y: Float, val z: Float)

internal object StageOptics {
    const val SCREEN_WIDTH = 0.548f
    const val SCREEN_HEIGHT = 0.278f
    const val SCREEN_Z = 0.31f
    const val LAMP_Z = -0.31f
    const val DEPTH_FACTOR = 0.72f
    const val CUTOUT_SCALE = SCREEN_WIDTH * DEPTH_FACTOR / 600f

    private const val LIGHT_DISTANCE = SCREEN_Z - LAMP_Z

    fun cutout(puppet: Puppet): StagePoint = StagePoint(
        (puppet.x - 0.5f) * SCREEN_WIDTH * DEPTH_FACTOR,
        (0.5f - puppet.y) * SCREEN_HEIGHT * DEPTH_FACTOR,
        LAMP_Z + LIGHT_DISTANCE * DEPTH_FACTOR * puppet.depth,
    )

    fun shadow(puppet: Puppet): Point {
        val model = cutout(puppet)
        val magnification = LIGHT_DISTANCE / (model.z - LAMP_Z)
        return Point(
            0.5f + model.x * magnification / SCREEN_WIDTH,
            0.5f - model.y * magnification / SCREEN_HEIGHT,
        )
    }

    fun onScreen(point: Point): StagePoint = StagePoint(
        (point.x - 0.5f) * SCREEN_WIDTH,
        (0.5f - point.y) * SCREEN_HEIGHT,
        SCREEN_Z,
    )
}
