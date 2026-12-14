package com.xiangnuan.shadowtheatre

import android.content.Context
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import java.io.DataInputStream

/** The reference-facing opening surface. The articulated model remains available for the other views. */
internal class DragonOpeningDepth(context: Context) {
    val mesh = DataInputStream(context.assets.open("dragon-opening-depth.dat").buffered()).use { source ->
        check(source.readInt() == 0x44524731)
        val vertexCount = source.readInt()
        val indexCount = source.readInt()
        check(vertexCount in 3..65_000 && indexCount in 3..390_000 && indexCount % 3 == 0)
        val vertices = ArrayList<Vector3>(vertexCount)
        val uv = ArrayList<Vector2>(vertexCount)
        repeat(vertexCount) {
            vertices += Vector3(source.readFloat(), source.readFloat(), source.readFloat())
            uv += Vector2(source.readFloat(), source.readFloat())
        }
        val triangles = List(indexCount) { source.readInt().also { check(it in vertices.indices) } }
        MeshResource.createWithMeshModel(MeshModel(vertices, triangles, uv0 = uv), name = "dragon-opening-depth")
    }
    val finish = UnlitMaterial.create(BlendingMode.MASKED).apply {
        setCullingMode(MaterialCullingMode.NONE)
        setOpacityThreshold(0.39f)
        setApplyToneMapping(false)
        setBaseColorTexture(TextureResource("dragon-opening-color.png"))
    }
}
