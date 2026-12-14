package com.xiangnuan.shadowtheatre

import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4

internal fun pigment(rgb: Int) = Color4(
    ((rgb shr 16) and 255) / 255f,
    ((rgb shr 8) and 255) / 255f,
    (rgb and 255) / 255f,
    1f,
)

internal fun litFinish(rgb: Int, roughness: Float, metallic: Float = 0f) =
    PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setCullingMode(MaterialCullingMode.NONE)
        setBaseColor(pigment(rgb))
        setRoughness(roughness)
        setMetallic(metallic)
    }

internal fun flatFinish(rgb: Int) = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
    setApplyToneMapping(false)
    setCullingMode(MaterialCullingMode.NONE)
    setBaseColor(pigment(rgb))
}
