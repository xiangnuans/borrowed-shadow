package com.xiangnuan.shadowtheatre

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import kotlin.math.cos
import kotlin.math.sin

internal class FestivalRiver {
    val root = Entity()
    private val water = flatFinish(0xd5dfd5).apply {
        setBaseColorTexture(TextureResource("stage-river.jpg"))
    }
    private val stone = TextureResource("river-stone.jpg")
    private val distantRock = rock(0x8c9ca4)
    private val nearRock = rock(0x85a591)
    private val ochreRock = rock(0xac8d67)
    private val lanternBase = litFinish(0x75412c, 0.44f)
    private val lanternDusk = litFinish(0xbaa27d, 0.74f)
    private val lanternPaper = litFinish(0xffcc7b, 0.73f).apply { setEmissiveColor(pigment(0xa65d22)) }
    private val wick = flatFinish(0xffeca9)
    private val rippleTint = flatFinish(0xd5af63)
    private val reed = litFinish(0x68745a, 0.84f)
    private val mountains = ridgeMesh()
    private val cup = MeshResource.createCylinder(height = 0.009f, radius = 0.014f)
    private val shade = lanternShade()
    private val flame = MeshResource.createSphere(0.0065f)
    private val lanterns: List<RiverLantern>
    private val runner: RiverLantern
    private val warmGlow = Entity().also(root::addChild)
    private val rings: List<Entity>
    private val gateRings: List<Entity>
    private var lastBloom = -1f
    private var lastFrame: RiverFrame? = null

    init {
        piece(root, riverbed(), water)

        for (side in listOf(-1f, 1f)) {
            repeat(9) { index ->
                val t = 0.035f + index * 0.096f
                val drift = ((index * 7 + if (side > 0f) 4 else 0) % 9) / 9f
                val bank = banks(t)
                val x = bank.first + side * (bank.second + 0.016f + 0.048f * drift)
                val material = when (index % 4) {
                    1 -> ochreRock
                    2 -> distantRock
                    else -> nearRock
                }
                val cliff = piece(root, mountains, material)
                pose(cliff).setPosition(Vector3(x, riverSurface(t) - 0.005f, 0.68f * t))
                pose(cliff).setScaleVector(Vector3(0.092f + 0.054f * drift, 0.019f + drift * 0.081f, 0.096f + 0.062f * drift))
                pose(cliff).setEulerAngles(EulerAngles(0f, 49f * index * side, 0f))
            }
        }
        piece(root, riverReeds(), reed)
        lanterns = List(7) { paperLamp() }
        runner = paperLamp()
        warmGlow.components.set(PointLightComponent(pigment(0xffb86d), 19f, 0.39f))
        val trackRing = MeshResource.createTorus(0.020f, 0.0193f)
        rings = List(3) { piece(root, trackRing, rippleTint) }
        gateRings = List(2) { piece(root, trackRing, rippleTint) }
        (rings + gateRings).forEach { pose(it).setEulerAngles(EulerAngles(90f, 0f, 0f)) }
        update(0f, RiverFrame())
    }

    fun update(time: Float, frame: RiverFrame) {
        val aim = frame.aim
        val t = ((time - 0.24f) / 0.72f).coerceIn(0f, 1f)
        val bloom = t * t * (3f - 2f * t)
        if (bloom == lastBloom && frame == lastFrame) return
        val lightingChanged = frame.lights != lastFrame?.lights
        lastBloom = bloom
        lastFrame = frame
        pose(root).setPosition(Vector3(0f, if (bloom > 0f) 0f else -4f, StageOptics.SCREEN_Z + 0.012f))
        pose(root).setScaleVector(Vector3(0.74f + 0.26f * bloom, 1f, maxOf(0.025f, bloom)))
        lanterns.forEachIndexed { index, lantern ->
            val fromBank = if (index % 2 == 0) 1f else -1f
            val downstream = 0.12f + 0.115f * index
            val shore = banks(downstream)
            val zone = if (index == 2) 0b010 else if (fromBank > 0f) 0b100 else 0b001
            val lit = frame.lights and zone != 0
            if (lightingChanged) updateLamp(lantern, lit)
            val x = shore.first + fromBank * shore.second * (0.62f + index % 3 * 0.063f)
            val current = 0.0035f * sin(frame.clock * 3.4f + index)
            pose(lantern.boat).setPosition(Vector3(x + current, riverSurface(downstream) + 0.013f + current, 0.68f * downstream))
            val scale = 0.76f + index % 3 * .105f
            pose(lantern.boat).setScaleVector(Vector3(scale, scale, scale))
            pose(lantern.boat).setEulerAngles(EulerAngles(2.5f * sin(frame.clock * 2.4f + index),
                index * 22f, 3f * cos(frame.clock * 2.9f + index)))
        }
        val boat = frame.boat
        val depth = boat.z - StageOptics.SCREEN_Z - 0.012f
        if (lightingChanged) updateLamp(runner, true)
        pose(runner.boat).setPosition(Vector3(boat.x, if (time >= .73f) boat.y else -4f, depth))
        pose(runner.boat).setEulerAngles(EulerAngles(3f * sin(frame.clock * 5.2f), aim.x * 100f, -24f * frame.bump))
        pose(warmGlow).setPosition(Vector3(boat.x, boat.y + 0.053f, depth))
        val lampsLighting = frame.complete || frame.ripple > 0f
        checkNotNull(warmGlow.components[PointLightComponent::class.java]).intensity = if (lampsLighting) 23f + frame.ripple * 45f else 19f
        rings.forEachIndexed { index, ring ->
            val age = (frame.clock * 1.4f + index / 3f) % 1f
            val large = 0.35f + age * 0.85f + frame.ripple * 0.64f
            pose(ring).setPosition(Vector3(boat.x, if (time >= .78f) boat.y - 0.012f else -4f, depth - age * .065f))
            pose(ring).setScaleVector(Vector3(large, large * .65f, 1f))
        }
        val gate = LanternRun.marker(frame.gate.coerceAtMost(2))
        gateRings.forEachIndexed { index, ring ->
            val scale = (1f + index * 0.48f) * (1f + 0.22f * sin(frame.clock * 6f))
            pose(ring).setPosition(Vector3(riverCentre(gate) + frame.targetSide * .108f,
                if (frame.gate >= 2) -4f else riverSurface(gate) + .004f, gate * .68f))
            pose(ring).setScaleVector(Vector3(scale, scale, 1f))
        }
    }

    private fun paperLamp(): RiverLantern {
        val boat = Entity().also(root::addChild)
        val base = piece(boat, cup, lanternBase)
        pose(base).setScaleVector(Vector3(1.27f, .62f, 1.27f))
        val silk = piece(boat, shade, lanternPaper)
        val unlitPaper = piece(boat, shade, lanternDusk)
        val spark = piece(boat, flame, wick)
        pose(spark).setPosition(Vector3(0f, .020f, 0f))
        pose(spark).setScaleVector(Vector3(.41f, .78f, .41f))
        return RiverLantern(boat, unlitPaper, listOf(silk, spark))
    }

    private fun updateLamp(lantern: RiverLantern, lit: Boolean) {
        visible(lantern.unlitPaper, !lit)
        lantern.glowing.forEach { visible(it, lit) }
    }

    private fun banks(t: Float) = Pair(
        riverCentre(t),
        0.18f + 0.074f * t + 0.016f * sin(t * 17f),
    )

    private fun riverbed(): MeshResource {
        val samples = 24
        val vertices = (0..samples).flatMap { sample ->
            val t = sample.toFloat() / samples
            val (center, width) = banks(t)
            val sweep = 0.008f * sin(t * 15f)
            listOf(-1f, 1f).map { edge -> Vector3(center + edge * width + sweep, riverSurface(t), 0.68f * t) }
        }
        val uv = (0..samples).flatMap { sample ->
            val t = sample.toFloat() / samples
            listOf(Vector2(0f, t), Vector2(1f, t))
        }
        val faces = (0 until samples).flatMap { index ->
            val start = index * 2
            listOf(start, start + 2, start + 1, start + 1, start + 2, start + 3)
        }
        return MeshResource.createWithMeshModel(MeshModel(vertices, faces, uv0 = uv), name = "river")
    }

    private fun ridgeMesh(): MeshResource {
        val contour = listOf(1f, 0.76f, 0.94f, 0.68f, 1.03f, 0.84f, 0.90f)
        val heights = listOf(0f, 0.22f, 0.36f, 0.74f)
        val vertices = heights.flatMapIndexed { ring, height ->
            contour.mapIndexed { index, radius ->
                val angle = index * (2f * Math.PI.toFloat() / contour.size) + ring * 0.17f
                val width = radius * (0.60f - ring * 0.135f) * if (ring == 2) 1.15f else 1f
                Vector3(cos(angle) * width - ring * 0.07f, height + (index % 3) * ring * 0.055f, sin(angle) * width)
            }
        } + Vector3(-0.22f, 1f, -0.05f)
        val faces = heights.dropLast(1).indices.flatMap { ring ->
            contour.indices.flatMap { index ->
                val a = ring * contour.size + index
                val b = ring * contour.size + (index + 1) % contour.size
                val c = a + contour.size
                val d = b + contour.size
                listOf(a, c, b, b, c, d)
            }
        } + contour.indices.flatMap { index ->
            val top = (heights.size - 1) * contour.size
            listOf(top + index, vertices.lastIndex, top + (index + 1) % contour.size)
        }
        val uv = vertices.map { Vector2(.5f + it.x * .77f + it.z * .25f, .91f - it.y * .84f + it.z * .18f) }
        return MeshResource.createWithMeshModel(MeshModel(vertices, faces, uv0 = uv), name = "ridge")
    }

    private fun rock(tint: Int) = litFinish(tint, 0.66f).apply { setBaseColorTexture(stone) }

    private fun lanternShade(): MeshResource {
        val petals = 10
        val points = (0 until petals).flatMap { index ->
            val angle = 2f * Math.PI.toFloat() * index / petals
            val tip = angle + Math.PI.toFloat() / petals
            val outer = .015f + index % 2 * .004f
            listOf(Vector3(.011f * cos(angle), .003f, .011f * sin(angle)),
                Vector3(outer * cos(tip), .017f + index % 2 * .006f, outer * sin(tip)))
        }
        val faces = (0 until petals).flatMap { index ->
            val here = index * 2
            val next = ((index + 1) % petals) * 2
            listOf(here, next, here + 1)
        }
        return MeshResource.createWithMeshModel(MeshModel(points, faces), name = "paper-lotus")
    }

    private fun riverReeds(): MeshResource {
        val blades = 52
        val points = (0 until blades).flatMap { index ->
            val t = .13f + ((index * 53) % 83) / 100f
            val bank = banks(t)
            val side = if (index % 2 == 0) 1f else -1f
            val x = bank.first + side * bank.second * (0.89f + .024f * (index % 9))
            val z = .68f * t
            val y = riverSurface(t)
            val h = .020f + (index % 13) * .0031f
            val lean = sin(index * 2.1f) * h * .45f
            listOf(Vector3(x - .0018f, y, z), Vector3(x + .0018f, y, z),
                Vector3(x + .004f + lean * .53f, y + h * .58f, z + .003f),
                Vector3(x + lean, y + h, z + .007f))
        }
        val faces = (0 until blades).flatMap { index ->
            val start = index * 4
            listOf(start, start + 1, start + 2, start, start + 2, start + 3)
        }
        return MeshResource.createWithMeshModel(MeshModel(points, faces), name = "river-reeds")
    }

    private fun piece(parent: Entity, mesh: MeshResource, material: Material) = Entity().also {
        it.components.set(ModelComponent(mesh, material))
        parent.addChild(it)
    }

    private fun pose(entity: Entity) = checkNotNull(entity.components[TransformComponent::class.java])

    private fun visible(entity: Entity, show: Boolean) {
        checkNotNull(entity.components[ModelComponent::class.java]).isVisible = show
    }

    private data class RiverLantern(val boat: Entity, val unlitPaper: Entity, val glowing: List<Entity>)
}
