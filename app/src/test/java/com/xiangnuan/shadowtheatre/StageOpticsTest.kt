package com.xiangnuan.shadowtheatre

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StageOpticsTest {
    @Test
    fun modelAlwaysStaysBetweenLensAndCloth() {
        for (depth in listOf(0.68f, 0.90f, 1.16f)) {
            val model = StageOptics.cutout(Puppet(0.27f, 0.38f, depth))
            assertTrue(model.z > StageOptics.LAMP_Z && model.z < StageOptics.SCREEN_Z)
        }
    }

    @Test
    fun pointOnClothAndCutoutLieOnSameRayFromLens() {
        val puppet = Puppet(0.27f, 0.38f, 0.89f)
        val model = StageOptics.cutout(puppet)
        val projection = StageOptics.onScreen(puppet.shadow())
        val cameraZ = StageOptics.LAMP_Z
        assertEquals(model.x / (model.z - cameraZ), projection.x / (projection.z - cameraZ), 0.0001f)
        assertEquals(model.y / (model.z - cameraZ), projection.y / (projection.z - cameraZ), 0.0001f)
        assertTrue(model.x > projection.x)
    }
}
