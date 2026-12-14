package com.xiangnuan.shadowtheatre

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import kotlin.math.PI
import kotlin.math.atan2

internal val jawHinge = Offset(-42f, 3f)
internal val dragonEye = Offset(-34f, -23f)

private val spine = Path().apply {
    moveTo(-60f, 14f)
    cubicTo(-87f, 56f, -120f, 56f, -151f, 30f)
    cubicTo(-184f, 2f, -213f, 14f, -233f, 34f)
    cubicTo(-247f, 47f, -257f, 48f, -280f, 35f)
}

internal val dragonBody = Path().apply {
    moveTo(-60f, 4f)
    cubicTo(-87f, 43f, -120f, 45f, -146f, 22f)
    cubicTo(-179f, -6f, -211f, 3f, -237f, 32f)
    cubicTo(-251f, 47f, -264f, 42f, -281f, 31f)
    lineTo(-284f, 38f)
    cubicTo(-263f, 56f, -247f, 52f, -228f, 38f)
    cubicTo(-207f, 20f, -182f, 17f, -155f, 39f)
    cubicTo(-117f, 70f, -79f, 64f, -53f, 20f)
    close()
}

internal val dragonBelly = Path().apply {
    moveTo(-60f, 13f)
    cubicTo(-88f, 53f, -117f, 52f, -151f, 30f)
    cubicTo(-182f, 7f, -206f, 12f, -234f, 36f)
    cubicTo(-254f, 50f, -269f, 46f, -281f, 34f)
    cubicTo(-267f, 42f, -252f, 43f, -232f, 29f)
    cubicTo(-204f, 8f, -180f, 3f, -148f, 25f)
    cubicTo(-121f, 45f, -88f, 48f, -62f, 10f)
    close()
}

internal val dragonForeleg = Path().apply {
    moveTo(-79f, 25f)
    cubicTo(-78f, 42f, -65f, 41f, -59f, 46f)
    quadraticTo(-56f, 50f, -52f, 57f)
    quadraticTo(-55f, 61f, -51f, 65f)
    quadraticTo(-54f, 60f, -46f, 55f)
    quadraticTo(-43f, 54f, -33f, 52f)
    quadraticTo(-32f, 50f, -30f, 49f)
    quadraticTo(-39f, 47f, -44f, 50f)
    quadraticTo(-41f, 45f, -35f, 45f)
    quadraticTo(-41f, 40f, -48f, 45f)
    cubicTo(-49f, 37f, -58f, 36f, -63f, 30f)
    quadraticTo(-68f, 24f, -79f, 25f)
    close()
}

internal val dragonHindleg = Path().apply {
    moveTo(-175f, 23f)
    cubicTo(-177f, 37f, -189f, 38f, -191f, 48f)
    quadraticTo(-186f, 53f, -178f, 59f)
    quadraticTo(-173f, 56f, -167f, 60f)
    lineTo(-164f, 65f)
    quadraticTo(-171f, 61f, -175f, 65f)
    quadraticTo(-172f, 67f, -169f, 71f)
    quadraticTo(-178f, 67f, -182f, 68f)
    cubicTo(-198f, 64f, -193f, 61f, -204f, 55f)
    cubicTo(-208f, 44f, -193f, 31f, -189f, 20f)
    close()
}

internal val dragonDorsal = Path().apply {
    moveTo(-79f, 23f)
    lineTo(-94f, 19f)
    lineTo(-93f, 31f)
    lineTo(-108f, 25f)
    lineTo(-109f, 34f)
    lineTo(-126f, 27f)
    lineTo(-124f, 34f)
    lineTo(-145f, 16f)
    lineTo(-144f, 23f)
    quadraticTo(-151f, 10f, -163f, 8f)
    quadraticTo(-149f, 20f, -150f, 28f)
    cubicTo(-131f, 51f, -100f, 54f, -82f, 36f)
    close()
}

internal val dragonTail = Path().apply {
    moveTo(-268f, 39f)
    cubicTo(-278f, 29f, -283f, 15f, -287f, 8f)
    quadraticTo(-297f, 2f, -311f, 6f)
    quadraticTo(-302f, 14f, -297f, 25f)
    quadraticTo(-305f, 18f, -317f, 23f)
    quadraticTo(-303f, 31f, -298f, 43f)
    quadraticTo(-306f, 42f, -319f, 52f)
    cubicTo(-304f, 48f, -294f, 60f, -284f, 47f)
    quadraticTo(-278f, 42f, -268f, 39f)
    close()
}

internal val dragonHead = Path().apply {
    moveTo(-84f, 11f)
    quadraticTo(-77f, 4f, -79f, -9f)
    cubicTo(-73f, -31f, -58f, -37f, -46f, -32f)
    quadraticTo(-36f, -41f, -24f, -32f)
    cubicTo(-18f, -30f, -16f, -20f, -7f, -19f)
    quadraticTo(1f, -22f, 8f, -17f)
    quadraticTo(10f, -13f, 6f, -9f)
    cubicTo(-3f, -6f, -12f, -11f, -18f, -8f)
    lineTo(-21f, -2f)
    lineTo(-26f, -8f)
    quadraticTo(-35f, -10f, -41f, 3f)
    cubicTo(-46f, 14f, -55f, 23f, -70f, 24f)
    quadraticTo(-75f, 20f, -85f, 22f)
    lineTo(-81f, 16f)
    close()
}

internal val dragonJaw = Path().apply {
    moveTo(-49f, 3f)
    cubicTo(-39f, -4f, -32f, 1f, -21f, 3f)
    quadraticTo(-8f, 5f, 3f, -1f)
    lineTo(7f, -1f)
    quadraticTo(3f, 9f, -9f, 12f)
    cubicTo(-27f, 12f, -43f, 23f, -49f, 12f)
    close()
}

internal data class CarvedPlate(val outline: Path, val ruling: List<Path>)

internal val manePlates = listOf(
    CarvedPlate(Path().apply {
        moveTo(-74f, -3f)
        cubicTo(-90f, -3f, -98f, 11f, -110f, 14f)
        cubicTo(-120f, 17f, -135f, 12f, -143f, 29f)
        cubicTo(-132f, 22f, -125f, 26f, -114f, 24f)
        cubicTo(-101f, 22f, -95f, 27f, -84f, 19f)
        quadraticTo(-90f, 30f, -96f, 35f)
        cubicTo(-74f, 31f, -63f, 17f, -66f, 7f)
        close()
    }, listOf(
        Path().apply { moveTo(-136f, 24f); cubicTo(-125f, 18f, -115f, 24f, -102f, 17f); quadraticTo(-89f, 10f, -81f, 4f) },
        Path().apply { moveTo(-121f, 22f); cubicTo(-110f, 23f, -103f, 22f, -93f, 16f) },
        Path().apply { moveTo(-89f, 29f); quadraticTo(-75f, 19f, -73f, 11f) },
    )),
    CarvedPlate(Path().apply {
        moveTo(-68f, -30f)
        cubicTo(-88f, -43f, -103f, -20f, -124f, -33f)
        cubicTo(-131f, -37f, -142f, -44f, -155f, -36f)
        cubicTo(-137f, -38f, -133f, -23f, -118f, -20f)
        cubicTo(-108f, -16f, -100f, -20f, -95f, -19f)
        cubicTo(-109f, -12f, -117f, -14f, -124f, -16f)
        cubicTo(-113f, -4f, -94f, -7f, -82f, -16f)
        quadraticTo(-71f, -19f, -63f, -15f)
        close()
    }, listOf(
        Path().apply { moveTo(-148f, -36f); cubicTo(-133f, -37f, -128f, -22f, -111f, -24f); quadraticTo(-94f, -26f, -82f, -29f) },
        Path().apply { moveTo(-102f, -22f); cubicTo(-90f, -22f, -89f, -28f, -78f, -26f) },
        Path().apply { moveTo(-118f, -13f); quadraticTo(-106f, -9f, -93f, -16f) },
    )),
    CarvedPlate(Path().apply {
        moveTo(-63f, -22f)
        cubicTo(-81f, -28f, -92f, -20f, -107f, -12f)
        cubicTo(-124f, -3f, -133f, -12f, -147f, -5f)
        quadraticTo(-156f, 0f, -160f, 1f)
        cubicTo(-145f, 4f, -145f, -2f, -130f, 2f)
        cubicTo(-109f, 11f, -102f, -5f, -87f, -5f)
        cubicTo(-94f, 1f, -103f, 4f, -108f, 13f)
        cubicTo(-92f, 6f, -85f, 10f, -76f, 1f)
        quadraticTo(-64f, -6f, -61f, -17f)
        close()
    }, listOf(
        Path().apply { moveTo(-153f, 0f); cubicTo(-135f, -7f, -129f, 4f, -114f, -3f); cubicTo(-98f, -9f, -93f, -19f, -80f, -18f) },
        Path().apply { moveTo(-130f, 0f); cubicTo(-109f, 7f, -92f, -16f, -76f, -15f) },
        Path().apply { moveTo(-103f, 9f); quadraticTo(-89f, 4f, -79f, -4f) },
    )),
)

internal val antlerPlates = listOf(
    CarvedPlate(Path().apply {
        moveTo(-51f, -29f)
        cubicTo(-57f, -48f, -73f, -51f, -88f, -64f)
        cubicTo(-99f, -74f, -95f, -86f, -109f, -90f)
        cubicTo(-100f, -90f, -92f, -85f, -91f, -77f)
        quadraticTo(-88f, -68f, -79f, -65f)
        cubicTo(-82f, -74f, -78f, -79f, -83f, -85f)
        cubicTo(-74f, -83f, -78f, -70f, -71f, -64f)
        cubicTo(-58f, -59f, -46f, -48f, -44f, -34f)
        close()
    }, listOf(
        Path().apply { moveTo(-104f, -89f); cubicTo(-91f, -85f, -98f, -74f, -85f, -65f); quadraticTo(-72f, -58f, -63f, -51f) },
        Path().apply { moveTo(-79f, -81f); quadraticTo(-77f, -74f, -76f, -69f) },
    )),
    CarvedPlate(Path().apply {
        moveTo(-65f, -28f)
        cubicTo(-74f, -48f, -94f, -47f, -112f, -55f)
        cubicTo(-132f, -63f, -127f, -76f, -143f, -75f)
        cubicTo(-130f, -81f, -124f, -69f, -120f, -66f)
        quadraticTo(-115f, -61f, -107f, -61f)
        cubicTo(-119f, -69f, -110f, -75f, -125f, -82f)
        cubicTo(-109f, -82f, -115f, -67f, -97f, -60f)
        quadraticTo(-90f, -57f, -85f, -57f)
        cubicTo(-94f, -63f, -91f, -71f, -100f, -76f)
        cubicTo(-91f, -76f, -89f, -70f, -86f, -64f)
        cubicTo(-77f, -55f, -62f, -57f, -56f, -43f)
        quadraticTo(-53f, -35f, -53f, -32f)
        close()
    }, listOf(
        Path().apply { moveTo(-137f, -76f); cubicTo(-125f, -77f, -128f, -63f, -113f, -59f); cubicTo(-97f, -52f, -75f, -53f, -62f, -38f) },
        Path().apply { moveTo(-119f, -81f); cubicTo(-110f, -79f, -116f, -69f, -104f, -62f) },
        Path().apply { moveTo(-95f, -74f); quadraticTo(-89f, -67f, -87f, -62f) },
        Path().apply { moveTo(-105f, -55.5f); cubicTo(-89f, -51f, -72f, -48f, -66f, -39f) },
        Path().apply { moveTo(-91f, -55f); quadraticTo(-92f, -53f, -95f, -52f) },
        Path().apply { moveTo(-81f, -53f); quadraticTo(-82f, -50f, -85f, -49f) },
        Path().apply { moveTo(-72f, -49f); quadraticTo(-74f, -46f, -77f, -45f) },
        Path().apply { moveTo(-65f, -43f); quadraticTo(-67f, -40f, -70f, -39f) },
    )),
)

internal val dragonEar = Path().apply {
    moveTo(-62f, -19f)
    quadraticTo(-81f, -18f, -88f, -31f)
    quadraticTo(-66f, -35f, -57f, -23f)
    close()
}

internal val dragonCheek = Path().apply {
    moveTo(-56f, -10f)
    cubicTo(-61f, -4f, -64f, 12f, -73f, 16f)
    quadraticTo(-63f, 20f, -54f, 13f)
    quadraticTo(-50f, 7f, -44f, -8f)
    quadraticTo(-48f, -16f, -56f, -10f)
    close()
}

internal val dragonBrow = Path().apply {
    moveTo(-47f, -25f)
    quadraticTo(-36f, -37f, -23f, -28f)
    quadraticTo(-32f, -29f, -45f, -23f)
    close()
}

internal val dragonEyeShape = Path().apply {
    moveTo(-7.4f, 1.8f)
    cubicTo(-2f, -3.8f, 2f, -3.4f, 6.7f, -0.4f)
    cubicTo(2f, 3f, -3f, 3.6f, -7.4f, 1.8f)
    close()
}

internal val whiskers = listOf(
    Path().apply { moveTo(0f, -13f); cubicTo(16f, -32f, 25f, -35f, 39f, -29f); quadraticTo(45f, -26f, 46f, -30f) },
    Path().apply { moveTo(-4f, -11f); cubicTo(11f, -20f, 28f, -23f, 34f, -16f); quadraticTo(36f, -11f, 42f, -10f) },
    Path().apply { moveTo(-40f, 14f); cubicTo(-51f, 28f, -45f, 42f, -28f, 45f); quadraticTo(-35f, 40f, -34f, 35f) },
)

internal val dragonEtchings = listOf(
    Path().apply { moveTo(-71f, -20f); quadraticTo(-65f, -29f, -59f, -32f) },
    Path().apply { moveTo(-57f, -12f); quadraticTo(-67f, -11f, -66f, -4f); quadraticTo(-65f, 0f, -60f, -1f) },
    Path().apply { moveTo(-57f, 3f); quadraticTo(-62f, 11f, -71f, 13f) },
    Path().apply { moveTo(-23f, -24f); quadraticTo(-16f, -16f, -6f, -15f); quadraticTo(1f, -18f, 5f, -14f) },
    Path().apply { moveTo(-52f, -24f); quadraticTo(-43f, -32f, -34f, -32f) },
    Path().apply {
        moveTo(-65f, 5f)
        cubicTo(-62f, 10f, -54f, 9f, -53f, 3f)
        quadraticTo(-52f, -1f, -56f, -1f)
        quadraticTo(-59f, -1f, -58f, 2f)
    },
    Path().apply { moveTo(-74f, -29f); quadraticTo(-68f, -30f, -62f, -25f) },
    Path().apply { moveTo(-15f, -16f); quadraticTo(-11f, -13f, -9f, -14f) },
)

internal val tailEtchings = listOf(
    Path().apply { moveTo(-309f, 10f); quadraticTo(-294f, 12f, -286f, 34f); quadraticTo(-282f, 41f, -277f, 42f) },
    Path().apply { moveTo(-311f, 24f); quadraticTo(-295f, 26f, -289f, 43f) },
    Path().apply { moveTo(-308f, 48f); quadraticTo(-295f, 47f, -287f, 46f) },
)

internal val dragonScale = Path().apply {
    moveTo(-4.2f, -2.9f)
    quadraticTo(2.2f, -3.6f, 4.7f, 0f)
    quadraticTo(2.7f, 3.6f, -4.2f, 2.9f)
}

internal data class ScaleMark(val center: Offset, val angle: Float)

internal val bodyScales: List<ScaleMark> = PathMeasure().run {
    setPath(spine, false)
    (1..17).flatMap { index ->
        val at = length * (0.04f + index * .052f)
        listOf(-4.1f, 4.1f).mapIndexed { row, spread ->
            val distance = (at + row * 3.7f).coerceAtMost(length - 0.1f)
            val center = getPosition(distance)
            val tangent = getTangent(distance)
            val taper = 1f - (index / 17f) * 0.34f
            val normal = Offset(-tangent.y, tangent.x)
            ScaleMark(center + normal * spread * taper, atan2(tangent.y, tangent.x) * 180f / PI.toFloat() + 180f)
        }
    }
}
