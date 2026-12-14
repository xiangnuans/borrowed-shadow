package com.xiangnuan.shadowtheatre

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.math.Vector2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal class LeatherCutout {
    val head = extrude(outline(dragonHead), 0.0027f, "head")
    val jaw = extrude(outline(dragonJaw).map { it - jawHinge }, 0.0022f, "jaw")
    val antlers = antlerPlates.mapIndexed { index, plate -> carve(plate, 0.0036f, "antler-$index") }
    val body = extrude(outline(dragonBody), 0.0024f, "body")
    val tail = extrude(outline(dragonTail), 0.0024f, "tail")
    val mane = manePlates.mapIndexed { index, plate -> carve(plate, 0.0029f, "mane-$index") }
    val belly = extrude(outline(dragonBelly), 0.0008f, "belly")
    val dorsal = extrude(outline(dragonDorsal), 0.0019f, "dorsal")
    val foreleg = extrude(outline(dragonForeleg), 0.0017f, "foreleg")
    val hindleg = extrude(outline(dragonHindleg), 0.0017f, "hindleg")
    val cheek = extrude(outline(dragonCheek), 0.0011f, "cheek")
    val ear = extrude(outline(dragonEar), 0.0012f, "ear")
    val eye = extrude(outline(dragonEyeShape, 1.35f), 0.00085f, "almond-eye")
    val brow = extrude(outline(dragonBrow, 1.35f), 0.00085f, "brow")
    val whisker = layered(whiskers.map { strokedOutline(it, 0.72f, 3f) }, 0.00075f, "whiskers")
    val etching = layered(dragonEtchings.map { strokedOutline(it, 0.49f, 1.6f) }, 0.00050f, "head-incisions")
    val tailEtching = layered(tailEtchings.map { strokedOutline(it, 0.58f, 3f) }, 0.00050f, "tail-incisions")
    val scales = layered(scaleContours(), 0.00048f, "scale-lattice")

    internal data class Relief(val plate: MeshResource, val ruling: MeshResource, val surface: Float)

    private fun carve(design: CarvedPlate, thickness: Float, name: String): Relief = Relief(
        plate = layered(listOf(outline(design.outline, 1.35f)), thickness, name, bevel = 0.70f),
        ruling = layered(design.ruling.map { strokedOutline(it, 0.33f, 1.30f) }, 0.00018f, "$name-incisions"),
        surface = thickness / 2f + 0.000055f,
    )

    private fun outline(path: Path, step: Float = 2.4f): List<Offset> {
        val measure = PathMeasure().apply { setPath(path, true) }
        val count = ceil(measure.length / step).toInt().coerceAtLeast(3)
        return List(count) { index -> measure.getPosition(index * measure.length / count) }
    }

    private fun strokedOutline(path: Path, radius: Float, step: Float): List<Offset> {
        val measure = PathMeasure().apply { setPath(path, false) }
        val count = ceil(measure.length / step).toInt().coerceAtLeast(3)
        val first = ArrayList<Offset>(count + 1)
        val second = ArrayList<Offset>(count + 1)
        for (index in 0..count) {
            val at = index * measure.length / count
            val center = measure.getPosition(at)
            val tangent = measure.getTangent(at.coerceAtMost(measure.length - 0.01f))
            val normal = Offset(-tangent.y, tangent.x)
            val length = sqrt(normal.x * normal.x + normal.y * normal.y)
            check(length > 0f)
            val perpendicular = normal * (radius / length)
            first.add(center + perpendicular)
            second.add(center - perpendicular)
        }
        return first + second.asReversed()
    }

    private fun scaleContours(): List<List<Offset>> {
        val scalePath = strokedOutline(dragonScale, 0.37f, 1.45f)
        return bodyScales.map { mark ->
            val angle = mark.angle * (Math.PI.toFloat() / 180f)
            val x = cos(angle)
            val y = sin(angle)
            scalePath.map { point -> mark.center + Offset(point.x * x - point.y * y, point.x * y + point.y * x) }
        }
    }

    private fun extrude(points: List<Offset>, thickness: Float, name: String) = layered(listOf(points), thickness, name)

    private fun layered(
        contours: List<List<Offset>>, thickness: Float, name: String, bevel: Float = 0f,
    ): MeshResource {
        val scale = StageOptics.CUTOUT_SCALE
        val vertices = mutableListOf<Vector3>()
        val normals = mutableListOf<Vector3>()
        val triangles = mutableListOf<Int>()
        for (contour in contours) {
            val polygon = contour.map { Offset(it.x, -it.y) }
            val count = polygon.size
            val orientation = if (signedArea(polygon) > 0) 1f else -1f
            val outerNormals = polygon.indices.map { index ->
                val edge = polygon[(index + 1) % count] - polygon[index]
                val length = edge.getDistance().coerceAtLeast(0.001f)
                Offset(edge.y, -edge.x) * (orientation / length)
            }
            val inner = if (bevel > 0f) polygon.mapIndexed { index, point ->
                val previous = (index + count - 1) % count
                val next = (index + 1) % count
                val normal = outerNormals[previous] + outerNormals[index]
                val adjacent = minOf((polygon[previous] - point).getDistance(), (polygon[next] - point).getDistance())
                // Limit the inset on the tight turns so the pointed leather tips stay intact.
                point - normal * (minOf(bevel, adjacent * 0.36f) / normal.getDistance().coerceAtLeast(1f))
            } else polygon
            val cap = vertices.size
            for (side in listOf(1f, -1f)) {
                vertices += inner.map { point -> Vector3(point.x * scale, point.y * scale, side * thickness / 2f) }
                normals += List(count) { Vector3(0f, 0f, side) }
            }
            val faces = triangulate(inner)
            triangles += faces.map { it + cap }
            triangles += faces.asReversed().map { it + cap + count }
            val front = vertices.subList(cap, cap + count).toList()
            val back = vertices.subList(cap + count, cap + 2 * count).toList()
            val rings = if (bevel > 0f) listOf(front, ring(polygon, thickness * 0.20f),
                ring(polygon, -thickness * 0.20f), back) else listOf(front, back)
            val walls = rings.zipWithNext()
            for (index in polygon.indices) {
                val next = (index + 1) % count
                val outward = outerNormals[index]
                if (outward == Offset.Zero) continue
                walls.forEachIndexed { surface, (top, bottom) ->
                    val normalZ = if (bevel > 0f) (1 - surface) * 0.5f else 0f
                    val normalXY = sqrt(1f - normalZ * normalZ)
                    val normal = Vector3(outward.x * normalXY, outward.y * normalXY, normalZ)
                    val first = vertices.size
                    vertices += listOf(top[index], bottom[index], bottom[next], top[next])
                    normals += List(4) { normal }
                    val quad = listOf(first, first + 1, first + 2, first, first + 2, first + 3)
                    triangles += if (orientation > 0) quad else quad.asReversed()
                }
            }
        }
        val uv = vertices.map { Vector2((it.x + 0.218f) / 0.251f, 0.5f + it.y / 0.132f) }
        return MeshResource.createWithMeshModel(MeshModel(vertices, triangles, normals, uv0 = uv), name = name)
    }

    private fun ring(polygon: List<Offset>, z: Float) = polygon.map { point ->
        Vector3(point.x * StageOptics.CUTOUT_SCALE, point.y * StageOptics.CUTOUT_SCALE, z)
    }

    private fun signedArea(points: List<Offset>) = points.indices.sumOf { index ->
        val a = points[index]
        val b = points[(index + 1) % points.size]
        (a.x * b.y - b.x * a.y).toDouble()
    }

    private fun triangulate(points: List<Offset>): List<Int> {
        val remaining = if (signedArea(points) > 0) points.indices.toMutableList() else points.indices.reversed().toMutableList()
        val triangles = mutableListOf<Int>()
        while (remaining.size > 3) {
            var ear = -1
            for (index in remaining.indices) {
                val a = remaining[(index + remaining.size - 1) % remaining.size]
                val b = remaining[index]
                val c = remaining[(index + 1) % remaining.size]
                val turn = cross(points[a], points[b], points[c])
                if (turn <= 0.015f) continue
                if (remaining.any { vertex ->
                    vertex != a && vertex != b && vertex != c &&
                        strictlyInside(points[vertex], points[a], points[b], points[c])
                }) continue
                triangles.addAll(listOf(a, b, c))
                ear = index
                break
            }
            if (ear >= 0) {
                remaining.removeAt(ear)
            } else {
                // Flat samples along a carved edge contribute no triangle.
                val flat = remaining.indices.minBy { index ->
                    val a = remaining[(index + remaining.size - 1) % remaining.size]
                    val b = remaining[index]
                    val c = remaining[(index + 1) % remaining.size]
                    kotlin.math.abs(cross(points[a], points[b], points[c]))
                }
                remaining.removeAt(flat)
            }
        }
        triangles.addAll(remaining)
        return triangles
    }

    private fun strictlyInside(p: Offset, a: Offset, b: Offset, c: Offset): Boolean =
        cross(a, b, p) > 0.01f && cross(b, c, p) > 0.01f && cross(c, a, p) > 0.01f

    private fun cross(a: Offset, b: Offset, c: Offset): Float =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
}
