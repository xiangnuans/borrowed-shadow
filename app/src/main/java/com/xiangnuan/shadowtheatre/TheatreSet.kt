package com.xiangnuan.shadowtheatre

import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Vector3

internal class TheatreSet {
    val root = Entity()
    val surroundings = Entity()
    private val frontFrame = Entity()
    private val optics = OpticalRig()
    private val river = FestivalRiver()
    private var frontPanel: Entity? = null
    private var lastReveal = 0f
    private var previousAngle = Float.NaN
    private var previouslyBehind = false
    private var previousOpeningLight = -1f

    private val timber = litFinish(0x361f1b, 0.55f)
    private val lacquer = litFinish(0x683427, 0.40f)
    private val tarnish = litFinish(0xa7784e, 0.39f, 0.28f)
    private val wornEdge = litFinish(0xe9b769, 0.34f, 0.22f)
    private val lanternPaper = flatFinish(0xeaa865)
    private val lanternCenter = flatFinish(0xffcd8a)
    private val lanternRib = litFinish(0x85512e, 0.58f)
    private val roundedTimber = MeshResource.createBox(Vector3(1f, 1f, 1f), 0.07f)
    private val plainBox = MeshResource.createBox(Vector3(1f, 1f, 1f), 0f)
    private val paperBulb = MeshResource.createSphere(0.043f)
    private val silkCage = MeshResource.createTorus(0.046f, 0.044f)
    private val lanternCap = MeshResource.createCylinder(height = 0.009f, radius = 0.026f)
    private val roomKey = directional(0xffd9ae, 410f, -22f, -29f)
    private val roomFill = directional(0x9bcfc5, 145f, -17f, 56f)

    init {
        pose(root).setPosition(Vector3(-0.018f, 1.59f, -1.18f))
        pose(frontFrame).setPosition(Vector3(0.065f, -1.59f, 1.24f))
        root.addChild(frontFrame)
        root.addChild(optics.root)
        root.addChild(river.root)
        directional(0xffc088, 195f, 8f, 160f)
        box(-0.12f, 1.52f, -2.44f, 5.0f, 3.4f, 0.04f, flatFinish(0x08141b), plainBox, surroundings)
        box(-0.18f, 1.00f, -1.35f, 3.2f, 0.035f, 2.1f, flatFinish(0x1b1512), plainBox, surroundings)
        box(-0.065f, 1.325f, -1.015f, 0.755f, 0.044f, 0.28f, timber)
        box(-0.065f, 1.35f, -1.02f, 0.724f, 0.016f, 0.25f, lacquer)
        box(-0.065f, 1.354f, -0.895f, 0.724f, 0.003f, 0.007f, tarnish)
        box(-0.065f, 1.845f, -1.025f, 0.766f, 0.068f, 0.13f, lacquer)
        box(-0.065f, 1.878f, -1.035f, 0.795f, 0.016f, 0.14f, timber)
        box(-0.065f, 1.817f, -0.956f, 0.745f, 0.0035f, 0.008f, wornEdge)
        box(-0.065f, 1.859f, -0.958f, 0.745f, 0.0027f, 0.006f, tarnish)
        box(-0.065f, 1.833f, -0.957f, 0.662f, 0.018f, 0.007f, timber)
        for (index in -11..11) {
            val x = -0.065f + 0.027f * index
            for (angle in listOf(-35f, 35f)) {
                val inlay = box(x, 1.834f, -0.952f, 0.018f, 0.0018f, 0.003f, tarnish)
                pose(inlay).setEulerAngles(EulerAngles(0f, 0f, angle))
            }
        }

        for (direction in listOf(-1f, 1f)) {
            val side = -0.065f + direction * 0.336f
            box(side, 1.581f, -1.009f, 0.045f, 0.477f, 0.092f, lacquer)
            box(side - direction * 0.018f, 1.584f, -0.960f, 0.004f, 0.474f, 0.005f, tarnish)
            box(side, 1.378f, -1.001f, 0.058f, 0.039f, 0.092f, timber)
            box(side, 1.790f, -0.995f, 0.060f, 0.029f, 0.101f, timber)
            val wing = -0.065f + direction * 0.635f
            box(wing, 1.62f, -1.88f, 0.44f, 1.03f, 0.066f, flatFinish(0x2b1917), plainBox, surroundings)
            for (rib in 0..6) {
                box(wing - 0.18f + rib * 0.061f, 1.62f, -1.843f,
                    0.012f, 1.03f, 0.012f, flatFinish(0x643324), plainBox, surroundings)
            }
        }
        for (side in listOf(-1f,1f)) {
            for(i in 0..4) {
                val x=side*(.68f+.115f*i)
                val z=-1.5f-.18f*i
                box(x,1.54f,z,.058f,.94f,.075f,lacquer,parent=surroundings)
                box(x,1.92f,z,.064f,.012f,.08f,wornEdge,parent=surroundings)
                box(x,1.25f,z,.064f,.012f,.08f,wornEdge,parent=surroundings)
            }
            lantern(side*.67f,1.91f,-1.32f,.52f)
            lantern(side*.74f,1.42f,-1.44f,.55f)
        }
        lantern(-0.45f, 1.68f, -0.97f, 0.84f)
        lantern(0.53f, 1.77f, -1.26f, 0.72f)
    }

    fun attachCurtain(panel: Entity, rear: Boolean) {
        pose(panel).setPosition(Vector3(0f, if (rear) 0.002f else 0f, if (rear) 0.301f else 0.312f))
        if (rear) {
            pose(panel).setEulerAngles(EulerAngles(0f, 180f, 0f))
        } else {
            frontPanel = panel
        }
        root.addChild(panel)
    }

    fun update(frame: StageFrame, angle: Float, opening: Float) {
        if (previousAngle != angle) {
            pose(root).setEulerAngles(EulerAngles(0f, angle, 0f))
            previousAngle = angle
        }
        val behind = angle < -90f
        if (behind != previouslyBehind) {
            frontPanel?.let {
                pose(it).setPosition(Vector3(0f, if (behind) -4f else 0f, 0.312f))
            }
            previouslyBehind = behind
        }
        val nearLight = if (behind) 0f else opening * opening
        if (nearLight != previousOpeningLight) {
            roomKey.intensity = 410f - 231f * nearLight
            roomFill.intensity = 145f - 103f * nearLight
            previousOpeningLight = nearLight
        }
        val progress = if(frame.scene==Scene.Caught && !behind) (frame.effectTime/1.4f).coerceIn(0f,1f) else 0f
        val reveal=progress*progress*(3f-2f*progress)
        if (lastReveal!=reveal) {
            pose(root).setPosition(Vector3(-.018f,1.59f+.105f*reveal,-1.18f-.165f*reveal))
            lastReveal=reveal
        }
        optics.update(frame, opening, behind)
        river.update(if (frame.scene == Scene.Caught && !behind) frame.effectTime else 0f, frame.river)
    }

    private fun lantern(x: Float, y: Float, z: Float, scale: Float) {
        box(x, y + 0.143f * scale, z, 0.0035f, 0.17f * scale, 0.0035f, tarnish, parent = surroundings)
        model(surroundings, paperBulb, lanternPaper, x, y, z, Vector3(scale, 1.28f * scale, scale))
        model(surroundings, paperBulb, lanternCenter, x, y + 0.003f * scale, z + 0.017f * scale,
            Vector3(0.68f * scale, 1.01f * scale, 0.65f * scale))
        repeat(7) { rib ->
            val cage = model(surroundings, silkCage, lanternRib, x, y, z, Vector3(scale, 1.24f * scale, scale))
            pose(cage).setEulerAngles(EulerAngles(90f, rib * (180f / 7f), 0f))
        }
        for (cap in listOf(-1f, 1f)) {
            model(surroundings, lanternCap, timber, x, y + cap * 0.052f * scale, z, Vector3(scale, scale, scale))
            model(surroundings, lanternCap, tarnish, x, y + cap * 0.058f * scale, z,
                Vector3(0.86f * scale, 0.57f * scale, 0.86f * scale))
        }
        for (strand in -2..2) {
            val tassel = box(x + 0.003f * strand * scale, y - 0.086f * scale, z,
                0.0014f, (0.05f - 0.003f * kotlin.math.abs(strand)) * scale, 0.002f,
                if (strand == 0) wornEdge else lanternRib, parent = surroundings)
            pose(tassel).setEulerAngles(EulerAngles(0f, 0f, strand * 6f))
        }
        val glow = Entity()
        pose(glow).setPosition(Vector3(x, y, z + 0.032f * scale))
        glow.components.set(PointLightComponent(pigment(0xffae61), 37f, 0.7f))
        surroundings.addChild(glow)
    }

    private fun directional(rgb: Int, intensity: Float, tilt: Float, yaw: Float): DirectionalLightComponent {
        val light = Entity()
        pose(light).setEulerAngles(EulerAngles(tilt, yaw, 0f))
        val component = DirectionalLightComponent(pigment(rgb), intensity, false)
        light.components.set(component)
        surroundings.addChild(light)
        return component
    }

    private fun box(
        x: Float, y: Float, z: Float,
        width: Float, height: Float, depth: Float,
        material: Material, mesh: MeshResource = roundedTimber, parent: Entity = frontFrame,
    ) = model(parent, mesh, material, x, y, z, Vector3(width, height, depth))

    private fun model(parent: Entity, mesh: MeshResource, material: Material, x: Float, y: Float, z: Float,
        scale: Vector3,
    ): Entity {
        val piece = Entity()
        piece.components.set(ModelComponent(mesh, material))
        val pose = pose(piece)
        pose.setPosition(Vector3(x, y, z))
        pose.setScaleVector(scale)
        parent.addChild(piece)
        return piece
    }

    private fun pose(entity: Entity) = checkNotNull(entity.components[TransformComponent::class.java])

}
