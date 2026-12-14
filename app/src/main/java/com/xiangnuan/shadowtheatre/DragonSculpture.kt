package com.xiangnuan.shadowtheatre

import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Geometry for the solid figures that emerge from the silk. Dimensions follow the paper rig. */
internal class DragonSculpture {
    private val spine = rings(listOf(
        form(-309f, -26f, -7f, 0.4f), form(-282f, -36f, -8f, 3.4f),
        form(-254f, -43f, -6f, 5.5f), form(-224f, -30f, 3f, 8f),
        form(-194f, -10f, 8f, 10f, 13f), form(-164f, -24f, 6f, 9.5f, 11f),
        form(-132f, -46f, -1f, 13.5f, 16f), form(-103f, -34f, -6f, 14f, 16f),
        form(-83f, -13f, -4f, 11.5f, 13f), form(-68f, 7f, 0f, 11f, 11f),
    ), 7)
    private val skull = rings(listOf(
        form(-79f, 1f, 0f, 7f, 9f), form(-65f, 8f, 0f, 13f, 16f),
        form(-52f, 10f, 0f, 15f, 18f), form(-37f, 9f, 0f, 13f, 13f),
        form(-24f, 8f, 0f, 9f, 8.5f), form(-12f, 9f, 0f, 8f, 7f),
        form(-1f, 10f, 0f, 9f, 8f), form(6f, 9f, 0f, 5f, 5f),
        form(8f, 9f, 0f, 0.3f),
    ), 5)
    private val lower = rings(listOf(
        form(-66f, -2f, 0f, 2f, 4f), form(-48f, -6f, 0f, 11f, 6f),
        form(-32f, -9f, 0f, 9f, 4f), form(-17f, -7f, 0f, 6f, 3.5f),
        form(-3f, -5f, 0f, 6.3f, 4.2f), form(4f, -4f, 0f, 3.7f, 3f),
        form(6f, -3f, 0f, 0.3f),
    ), 5)
    val body = sculpt("dragon-body") {
        tube(spine, 24)
        for ((side, z) in listOf(1f to 1f, -1f to -1f)) {
            sweep(
                form(-194f + side * 7f, -20f, z * 8f, 6f, 7f),
                form(-207f + side * 8f, -34f, z * 13f, 5f),
                form(-203f + side * 8f, -48f, z * 16f, 3f),
                form(-184f + side * 7f, -58f, z * 19f, 3.3f),
            )
            sweep(
                form(-90f + side * 6f, -15f, z * 9f, 6.5f),
                form(-78f + side * 6f, -34f, z * 15f, 4f),
                form(-61f + side * 6f, -34f, z * 18f, 3f),
                form(-46f + side * 3f, -42f, z * 20f, 2.9f),
            )
            for (digit in -1..1) {
                val offset = digit * 2.4f
                sweep(
                    form(-184f + side * 7f, -58f, z * 19f + offset, 1.8f),
                    form(-176f + side * 9f, -59f, z * 22f + offset * 1.9f, 1.45f),
                    form(-173f + side * 9f, -63f, z * 23f + offset * 2.2f, 0.25f),
                )
                sweep(
                    form(-46f + side * 3f, -42f, z * 20f + offset, 1.6f),
                    form(-37f + side * 4f, -41f, z * 23f + offset * 1.8f, 1.2f),
                    form(-34f + side * 4f, -46f, z * 25f + offset * 2.0f, 0.15f),
                )
            }
        }
    }
    val scaleCoats = List(3) { coat ->
        sculpt("dragon-scales-$coat") {
            for (row in 1 until spine.lastIndex - 3 step 2) {
                for (column in -7..7) {
                    if ((row * 7 + column * column * 2 + 18) % 3 != coat) continue
                    val phase = if (row % 4 == 1) -0.075f else 0.075f
                    scale(spine, row, column * 0.41f + phase, 0.224f)
                }
            }
        }
    }
    val belly = sculpt("dragon-belly") {
        for (index in 6 until spine.lastIndex - 1 step 2) {
            val ring = spine[index]
            val band = ring.form.copy(center = ring.form.center - ring.up * (ring.form.height * .89f),
                width = ring.form.width * .53f, height = 1.8f)
            val rib = Ring(band, ring.up, ring.front)
            val across = (spine[index + 1].form.center - ring.form.center) * .43f
            tube(listOf(
                rib.copy(form = band.copy(center = band.center - across, width = band.width * .90f, height = 1.35f)),
                rib,
                rib.copy(form = band.copy(center = band.center + across, width = band.width * .90f, height = 1.35f)),
            ), 12)
        }
    }
    val head = sculpt("dragon-head") {
        tube(skull, 28)
        for (side in listOf(-1f, 1f)) {
            val z = side
            sweep(form(-61f, 12f, z * 10f, 4f), form(-73f, 19f, z * 15f, 3.1f, 5f),
                form(-85f, 24f, z * 21f, 1f, 3f), form(-89f, 26f, z * 22f, .23f))
            sweep(form(-56f, 21f, z * 10f, 3.6f), form(-44f, 20f, z * 13f, 3f),
                form(-36f, 18f, z * 11f, 2f), form(-28f, 15f, z * 9f, .3f))
            sweep(form(-66f, -1f, z * 10f, 3.4f), form(-53f, 1f, z * 15f, 3.6f),
                form(-43f, 4f, z * 14f, 2.4f), form(-34f, 2f, z * 11f, .5f))
            sweep(form(-30f, 10f, z * 7f, 2.6f), form(-16f, 14f, z * 6f, 2.3f),
                form(-3f, 15f, z * 6f, 3f), form(3f, 13f, z * 4f, .5f))
            for (row in 6..21 step 2) {
                for (column in listOf(-1, 0, 1)) {
                    scale(skull, row, (if (z > 0f) 0f else PI.toFloat()) + column * .38f, .15f, 0.55f)
                }
            }
        }
    }
    val mane = sculpt("dragon-mane") {
        for (side in listOf(-1f, 1f)) {
            for (strand in 0..5) {
                val y = strand * 5.2f
                val z = side * (8f + 1.7f * (strand % 3))
                sweep(
                    form(-58f - strand * 1.7f, 21f - y, z * .9f, 2.8f, 4.1f),
                    form(-85f - strand * 1.1f, 26f - y - strand, z, 2.4f, 4.1f),
                    form(-111f + strand * 1.1f, 21f - y * 1.48f, z * 1.30f, 1.9f, 3f),
                    form(-137f + strand * 4.7f, 26f - y * 1.62f + (strand % 2) * 4f, z * 1.55f, .25f, .4f),
                )
            }
        }
        for (index in 6 until spine.lastIndex - 4 step 3) {
            val ring = spine[index]
            val base = ring.form.center + ring.up * (ring.form.height * .86f)
            val back = (spine[index - 2].form.center - ring.form.center).normalized()
            tube(rings(listOf(
                Form(base, 1.8f, 2.5f), Form(base + ring.up * 4f + back * 2f, 1.5f, 2.1f),
                Form(base + ring.up * 7f + back * 7f, .35f, .6f),
            ), 3), 10)
        }
    }
    val ridges = sculpt("dragon-facial-ridges") {
        for (side in listOf(-1f, 1f)) {
            val z = side
            sweep(form(-65f, 26f, z * 9f, 0.5f), form(-54f, 24f, z * 12.5f, 2.6f, 3.5f),
                form(-43f, 21f, z * 14.6f, 2.0f, 2.6f), form(-34f, 18.5f, z * 12.2f, 1.7f, 1.4f),
                form(-27f, 16f, z * 10f, .3f))
            sweep(form(-32f, 14f, z * 11f, .25f), form(-43f, 12f, z * 14.9f, 1.1f),
                form(-51f, 12f, z * 15.4f, 1.45f), form(-58f, 16f, z * 14.8f, .3f))
            sweep(form(-19f, 8f, z * 7.6f, .25f), form(-9f, 6f, z * 9.2f, 1.7f),
                form(1f, 6f, z * 7.2f, 1.65f), form(7f, 8f, z * 3.6f, .15f))
            sweep(form(-5f, 9f, z * 8.6f, 1.4f), form(-2f, 14.5f, z * 8.2f, 2f),
                form(2f, 14f, z * 7f, 1.9f), form(6f, 10.7f, z * 5.5f, 1.3f),
                form(4f, 8f, z * 6.5f, .3f))
        }
    }
    val horns = sculpt("dragon-antlers") {
        for (side in listOf(-1f, 1f)) {
            val z = side
            val shift = if (z > 0f) 0f else 4f
            sweep(form(-58f + shift, 21f, z * 8f, 5f), form(-67f + shift, 35f, z * 11f, 4.1f),
                form(-89f + shift, 42f, z * 17f, 3.5f), form(-113f + shift, 47f, z * 21f, 2.4f),
                form(-129f + shift, 61f, z * 27f, 1.6f), form(-145f + shift, 67f, z * 30f, .18f))
            sweep(form(-91f + shift, 42f, z * 17f, 2.5f), form(-101f + shift, 56f, z * 19f, 1.7f),
                form(-105f + shift, 71f, z * 21f, .6f), form(-111f + shift, 73f, z * 24f, .15f))
            sweep(form(-72f + shift, 36f, z * 12f, 2.6f), form(-76f + shift, 53f, z * 14f, 1.75f),
                form(-76f + shift, 63f, z * 17f, .8f), form(-81f + shift, 69f, z * 20f, .15f))
        }
    }
    val maneGrain = sculpt("dragon-mane-carving") {
        for (side in listOf(-1f, 1f)) {
            for (strand in 0..5) {
                val y = strand * 5.2f
                val z = side * (8f + 1.7f * (strand % 3))
                sweep(
                    form(-69f - strand * 1.2f, 24f - y, z * .98f + side * 2.9f, .53f),
                    form(-86f - strand, 27f - y - strand, z + side * 2.25f, .66f),
                    form(-109f + strand, 21.4f - y * 1.48f, z * 1.30f + side * 1.84f, .43f),
                    form(-130f + strand * 4.5f, 24.5f - y * 1.61f + (strand % 2) * 3.3f, z * 1.50f + side * .7f, .10f),
                )
            }
        }
    }
    val whiskers = sculpt("dragon-whiskers") {
        for (side in listOf(-1f, 1f)) {
            val z = side
            sweep(form(-8f, 8f, z * 7f, 1.65f), form(10f, 17f, z * 14f, 1.15f),
                form(25f, 27f, z * 16f, .8f), form(42f, 29f, z * 12f, .44f),
                form(51f, 23f, z * 8f, .15f))
            sweep(form(-18f, 4f, z * 6f, 1.5f), form(-3f, -3f, z * 12f, 1.05f),
                form(16f, 2f, z * 13f, .65f), form(30f, -4f, z * 10f, .17f))
        }
    }
    val hornBands = sculpt("etched-antler-collars") {
        for (s in listOf(1f,-1f)) for(i in 0..3) {
            val x = -61f-i*1.65f+(if(s<0)4f else 0f)
            val y = 25f+i*2.2f
            val z = (9f+i*.6f)*s
            val radius = 5.05f-.13f*i
            sweep(form(x,y,z,radius),form(x-.55f,y+.74f,z+.18f*s,radius+.42f),
                form(x-1.1f,y+1.48f,z+.4f*s,radius))
        }
    }
    val barbels = sculpt("flame-beard") {
        for (s in listOf(1f,-1f)) for(i in 0..6) {
            val x=-38f-i*4.8f
            val z=(11f+i*.83f)*s
            val w=i%3*3f
            sweep(form(x,3f,z*.82f,2f,3.2f),form(x-11f,1f+w*.5f,z,2f,3.4f),
                form(x-22f,-4f+w,z*1.28f,1.5f,2.1f),form(x-33f,-5f+w*1.2f,z*1.6f,.18f))
        }
    }
    val fin = sculpt("tail-plume") {
        for(i in -3..3) {
            val v=i*3f
            sweep(form(-258f,-42f+v*.28f,-6f,2.2f),form(-275f,-39f+v,-8f+v*.32f,2f,3.4f),
                form(-292f,-36f+v*1.5f,-9f+v*.5f,1.3f,2.9f),
                form(-316f+2f*i*i,-24f+v*1.75f,-6f+v*.52f,.13f))
        }
    }
    val claws = sculpt("curled-claws") {
        for (s in listOf(1f,-1f)) for(i in -1..1) {
            val z=25f*s+5.28f*i
            sweep(form(-37f+4f*s,-41f,z,1.55f),form(-33f+4f*s,-44f,z,1.2f),
                form(-34f+4f*s,-50f,z,.8f),form(-37f+4f*s,-52f,z,.15f))
        }
    }
    val jaw = sculpt("dragon-lower-jaw", jawPivot) { tube(lower, 24) }
    val mouth = sculpt("dragon-palate", jawPivot) {
        sweep(form(-53f, -1f, 0f, 9.7f, 2.5f), form(-31f, -5f, 0f, 7.4f, 2.8f),
            form(-10f, -4f, 0f, 5.2f, 1.8f), form(3f, -1f, 0f, 2.6f, .4f))
    }
    val fangs = sculpt("dragon-fangs") {
        for (z in listOf(-1f, 1f)) {
            sweep(form(-10f, 3f, z * 6.2f, 1.5f), form(-9f, 0f, z * 6.2f, 1.05f),
                form(-9.5f, -3.6f, z * 6f, .1f))
            sweep(form(-21f, 2f, z * 6.0f, 1.2f), form(-20f, -1f, z * 5.7f, .78f),
                form(-21f, -2.2f, z * 5.5f, .1f))
        }
    }

    companion object {
        val jawPivot = Vector3(-47f, -3f, 0f)
    }
}

private data class Form(val center: Vector3, val width: Float, val height: Float) {
    fun interpolate(other: Form, amount: Float) = Form(
        center + (other.center - center) * amount,
        width + (other.width - width) * amount,
        height + (other.height - height) * amount,
    )
}

private fun form(x: Float, y: Float, z: Float, width: Float, height: Float = width) =
    Form(Vector3(x, y, z), width, height)

private data class Ring(val form: Form, val up: Vector3, val front: Vector3) {
    fun normal(angle: Float): Vector3 =
        (up * (sin(angle) / form.height) + front * (cos(angle) / form.width)).normalized()

    fun point(angle: Float) = form.center + up * (sin(angle) * form.height) + front * (cos(angle) * form.width)
}

private fun rings(controls: List<Form>, steps: Int): List<Ring> {
    val sampled = controls.zipWithNext().flatMapIndexed { index, (a, b) ->
        val before = controls[(index - 1).coerceAtLeast(0)]
        val after = controls[(index + 2).coerceAtMost(controls.lastIndex)]
        List(steps) { step ->
            val t = step.toFloat() / steps
            val t2 = t * t
            val t3 = t2 * t
            val start = (b.center - before.center) * .5f
            val end = (after.center - a.center) * .5f
            a.interpolate(b, t).copy(center =
                a.center * (2f * t3 - 3f * t2 + 1f) + b.center * (-2f * t3 + 3f * t2) +
                    start * (t3 - 2f * t2 + t) + end * (t3 - t2))
        }
    } + controls.last()
    return sampled.mapIndexed { index, point ->
        val tangent = (sampled[(index + 1).coerceAtMost(sampled.lastIndex)].center -
            sampled[(index - 1).coerceAtLeast(0)].center).normalized()
        val up = Vector3(-tangent.y, tangent.x, 0f).normalized()
        Ring(point, up, tangent.cross(up).normalized())
    }
}

private class SculptMesh(private val origin: Vector3) {
    private val vertices = mutableListOf<Vector3>()
    private val normals = mutableListOf<Vector3>()
    private val uv = mutableListOf<Vector2>()
    private val indices = mutableListOf<Int>()

    fun sweep(vararg steps: Form) = tube(rings(steps.toList(), 6), 14)

    fun tube(rings: List<Ring>, sides: Int) {
        val start = vertices.size
        for (ring in rings) {
            for (side in 0 until sides) {
                val angle = 2f * PI.toFloat() * side / sides
                vertex(ring.point(angle), ring.normal(angle))
            }
        }
        for (row in 0 until rings.lastIndex) {
            for (side in 0 until sides) {
                val next = (side + 1) % sides
                val near = start + row * sides
                indices.addAll(listOf(near + side, near + sides + side, near + sides + next,
                    near + side, near + sides + next, near + next))
            }
        }
        for (side in 1 until sides - 1) {
            val end = start + rings.lastIndex * sides
            indices.addAll(listOf(start, start + side + 1, start + side, end, end + side, end + side + 1))
        }
    }

    fun scale(rings: List<Ring>, row: Int, angle: Float, width: Float, relief: Float = 2.12f) {
        val center = rings[row]
        val centerPoint = center.point(angle)
        val normal = center.normal(angle)
        val edge = vertices.size
        val offsets = listOf(-1 to -.45f, 0 to -.95f, 1 to -.82f, 2 to -.39f, 2 to .39f, 1 to .82f,
            0 to .95f, -1 to .45f, -1 to 0f)
        val shell = offsets.map { (along, turn) -> rings[row + along].point(angle + turn * width) }
        for (point in shell) {
            val outward = (point - centerPoint).normalized()
            vertex(point + normal * .09f, (normal * .74f + outward * .72f).normalized())
        }
        val lip = vertices.size
        for (point in shell) {
            val outward = (point - centerPoint).normalized()
            vertex(centerPoint + (point - centerPoint) * .71f + normal * (relief * .70f),
                (normal + outward * .23f).normalized())
        }
        val dome = vertex(centerPoint + normal * relief, normal)
        for (index in offsets.indices) {
            val next = (index + 1) % offsets.size
            indices.addAll(listOf(dome, lip + index, lip + next, lip + index, edge + index, edge + next,
                lip + index, edge + next, lip + next))
        }
    }

    private fun vertex(point: Vector3, normal: Vector3): Int {
        val index = vertices.size
        vertices.add((point - origin) * StageOptics.CUTOUT_SCALE)
        normals.add(normal)
        // A warm upper key and a narrow rim are baked into the lacquer ramp.
        // Both sides of the puppet have a lit face when viewed from behind.
        val nz = kotlin.math.abs(normal.z)
        val key = (.25f*normal.x + .79f*normal.y + .55f*nz).coerceAtLeast(0f)
        val shine = (.17f*normal.x + .51f*normal.y + .84f*nz).coerceIn(0f,1f)
        val reflection = shine*shine*shine*shine
        val rim = (normal.y*.85f - normal.x*.50f).coerceAtLeast(0f)
        val grit = sin(point.x*2.1f + point.y*.7f + point.z*1.97f)
        val energy = .075f + key*.60f + .32f*reflection*reflection*reflection +
            .21f*rim*rim*rim + grit*.044f
        uv.add(Vector2(energy.coerceIn(.01f,.99f),.50f + .46f*sin(point.x*.073f+point.z*.08f+point.y*.08f)))
        return index
    }

    fun mesh(name: String): MeshResource =
        MeshResource.createWithMeshModel(MeshModel(vertices, indices, normals, uv0 = uv), name = name)
}

private fun sculpt(name: String, origin: Vector3 = Vector3(0f, 0f, 0f), build: SculptMesh.() -> Unit) =
    SculptMesh(origin).apply(build).mesh(name)

private fun Vector3.normalized(): Vector3 {
    val length = sqrt(x * x + y * y + z * z)
    return if (length > .0001f) Vector3(x / length, y / length, z / length) else Vector3(0f, 1f, 0f)
}

private fun Vector3.cross(other: Vector3) = Vector3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
