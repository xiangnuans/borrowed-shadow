package com.xiangnuan.shadowtheatre

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

private val InkBlue = Color(0xff1c4a45)
private val InkRed = Color(0xff8e2d27)
private val Paper = Color(0xfff5d99b)
private val Gold = Color(0xffffd25e)
private val DarkGold = Color(0xffb47730)
private val BackdropInk = Color(0xff96603b)

internal fun DrawScope.drawCurtain(frame: StageFrame, opening: Float, silk: ImageBitmap?) {
    scale(size.width / 600f, size.height / 320f, pivot = Offset.Zero) {
        drawRoundRect(Color(0xff442a1c), size = Size(600f, 320f), cornerRadius = CornerRadius(9f))
        drawRoundRect(
            Brush.radialGradient(
                listOf(Color(0xffffedca), Color(0xffeee0b6), Color(0xffbd9360)),
                center = Offset(309f, 113f), radius = 366f,
            ),
            topLeft = Offset(5f, 5f), size = Size(590f, 310f), cornerRadius = CornerRadius(6f),
        )

        clipRect(7f, 7f, 593f, 310f) {
            if (silk == null) {
                drawBackdrop()
            } else {
                drawImage(silk, dstOffset = IntOffset(7, 7), dstSize = IntSize(586, 303))
                drawRect(Brush.verticalGradient(
                    listOf(Color(0xff60371e).copy(alpha = 0.20f), Color.Transparent, Color(0xff2b241b).copy(alpha = 0.16f)),
                    startY = 8f, endY = 310f,
                ))
            }
            drawSilkEdges()
            if (frame.guard > 0f) {
                val source = frame.pearl.onPaper()
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xffaa492c).copy(alpha = 0.36f * frame.guard), Color.Transparent),
                        center = source, radius = 96f,
                    ),
                    radius = 96f,
                    center = source,
                )
            }
            val catchMotion = if (frame.scene == Scene.Caught) {
                sin(frame.effectTime * 17f) * (1f - frame.effectTime / 0.62f).coerceIn(0f, 1f)
            } else 0f
            drawDragon(frame.blue, InkBlue.copy(alpha = 1f - opening * 0.62f), facesRight = true, guard = frame.guard,
                jaw = 3f + 19f * frame.intro.breath + 34f * frame.intro.sneeze + 9f * frame.clasp,
                recoil = catchMotion * 0.7f,
            )
            if (frame.scene in listOf(Scene.Playing, Scene.Missed, Scene.Caught)) {
                drawDragon(frame.red, InkRed, facesRight = false,
                    jaw = 5f + 20f * frame.proximity * (1f - frame.clasp), recoil = catchMotion)
            }
            if (frame.proximity > 0f) {
                val source = frame.blue.shadow().onPaper()
                val target = frame.red.shadow().onPaper()
                val bridge = Path().apply {
                    moveTo(source.x, source.y)
                    quadraticTo((source.x + target.x) / 2f, minOf(source.y, target.y) - 8f, target.x, target.y)
                }
                drawPath(bridge, Gold.copy(alpha = frame.proximity * 0.54f),
                    style = Stroke(5f, cap = StrokeCap.Round))
                drawPath(bridge, DarkGold.copy(alpha = frame.proximity * 0.94f),
                    style = Stroke(1.15f, cap = StrokeCap.Round))
                drawCircle(DarkGold.copy(alpha = frame.proximity * 0.8f), 5f, target, style = Stroke(1.25f))
                if (frame.clasp > 0f) {
                    drawArc(Gold, -90f, frame.clasp * 360f, false,
                        topLeft = target - Offset(10f, 10f), size = Size(20f, 20f),
                        style = Stroke(2.3f, cap = StrokeCap.Round))
                }
            }
            drawPearl(frame)
            if (frame.scene == Scene.Ready && opening > 0f) {
                val source = frame.blue.shadow().onPaper()
                val strength = sin(opening * PI.toFloat() * 0.76f)
                val falloff = opening * opening
                drawRect(Brush.radialGradient(
                    0f to Color.Transparent,
                    0.52f to Color(0xff33241d).copy(alpha = 0.17f * falloff),
                    1f to Color(0xff211912).copy(alpha = 0.66f * falloff),
                    center = source + Offset(-52f, -9f), radius = 375f,
                ))
                drawRect(Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xff1c1711).copy(alpha = 0.52f * falloff)),
                    startX = 350f, endX = 589f,
                ))
                drawCircle(
                    Brush.radialGradient(
                        listOf(Gold.copy(alpha = 0.60f * strength), Color.Transparent),
                        center = source, radius = 75f,
                    ),
                    radius = 75f,
                    center = source,
                )
                repeat(3) { band ->
                    val radius = 12f + 11f * band + opening * 32f
                    drawOval(
                        DarkGold.copy(alpha = 0.32f * strength / (band + 1f)),
                        topLeft = source - Offset(radius, radius * 0.72f),
                        size = Size(radius * 2f, radius * 1.44f),
                        style = Stroke(1.1f),
                    )
                }
            }
        }
        drawRoundRect(DarkGold, topLeft = Offset(10f, 10f), size = Size(580f, 300f),
            cornerRadius = CornerRadius(4f), style = Stroke(1.3f))
        drawTimeline(frame)
    }
}

private fun DrawScope.drawSilkEdges() {
    for (edge in listOf(10f, 590f)) {
        val inward = if (edge < 300f) 1f else -1f
        val folds = Path().apply {
            moveTo(edge, 10f)
            quadraticTo(edge + 11f * inward, 36f, edge + 15f * inward, 118f)
            quadraticTo(edge + 11f * inward, 193f, edge + 23f * inward, 294f)
            lineTo(edge, 304f)
            close()
        }
        drawPath(folds, BackdropInk.copy(alpha = 0.16f))
        for (index in 0..2) {
            val start = edge + inward * (6f + index * 2.8f)
            val fold = Path().apply {
                moveTo(start, 18f)
                quadraticTo(start + inward * 9f, 112f, start + inward * (5f + index * 2f), 288f)
            }
            drawPath(fold, BackdropInk.copy(alpha = 0.18f), style = Stroke(0.7f))
        }
    }
}

private val silkWarp = Path().apply {
    for (index in 0..160) {
        val x = ((index * 103) % 599).toFloat()
        val y = ((index * 149) % 303 + 8).toFloat()
        moveTo(x, y)
        quadraticTo(x + 0.45f, y + 3f, x + 0.15f, y + 7f + index % 19)
    }
}

private val silkWeft = Path().apply {
    for (index in 0..182) {
        val x = ((index * 83) % 599).toFloat()
        val y = ((index * 71) % 307 + 7).toFloat()
        moveTo(x, y)
        quadraticTo(x + 7f, y + 0.28f, x + 10f + index % 9, y - 0.22f)
    }
}

private val farRidge = Path().apply {
    moveTo(-9f, 232f)
    cubicTo(18f, 199f, 36f, 219f, 53f, 205f)
    quadraticTo(67f, 193f, 75f, 208f)
    quadraticTo(92f, 206f, 105f, 221f)
    cubicTo(137f, 225f, 151f, 251f, 189f, 252f)
    cubicTo(236f, 252f, 265f, 274f, 307f, 270f)
    cubicTo(349f, 264f, 371f, 245f, 394f, 246f)
    quadraticTo(421f, 232f, 439f, 232f)
    cubicTo(462f, 215f, 473f, 232f, 489f, 217f)
    cubicTo(513f, 211f, 514f, 193f, 535f, 202f)
    quadraticTo(556f, 217f, 569f, 208f)
    quadraticTo(588f, 205f, 608f, 216f)
    lineTo(608f, 323f)
    lineTo(-9f, 323f)
    close()
}

private val nearRidge = Path().apply {
    moveTo(-10f, 241f)
    lineTo(18f, 235f)
    quadraticTo(28f, 224f, 44f, 227f)
    cubicTo(70f, 233f, 64f, 250f, 84f, 242f)
    quadraticTo(103f, 239f, 116f, 253f)
    cubicTo(143f, 254f, 171f, 274f, 202f, 272f)
    cubicTo(241f, 270f, 256f, 290f, 303f, 287f)
    cubicTo(362f, 283f, 391f, 264f, 421f, 272f)
    quadraticTo(450f, 260f, 463f, 261f)
    cubicTo(487f, 233f, 506f, 251f, 524f, 237f)
    quadraticTo(536f, 237f, 555f, 222f)
    quadraticTo(578f, 243f, 605f, 224f)
    lineTo(605f, 320f)
    lineTo(-10f, 320f)
    close()
}

private val rockGrain = Path().apply {
    moveTo(7f, 248f); quadraticTo(29f, 246f, 45f, 230f)
    moveTo(29f, 264f); quadraticTo(49f, 252f, 69f, 246f)
    moveTo(43f, 264f); quadraticTo(60f, 261f, 92f, 251f)
    moveTo(75f, 272f); quadraticTo(110f, 257f, 126f, 261f)
    moveTo(476f, 273f); quadraticTo(508f, 266f, 523f, 247f)
    moveTo(494f, 277f); quadraticTo(529f, 263f, 547f, 243f)
    moveTo(523f, 277f); quadraticTo(545f, 266f, 572f, 241f)
    moveTo(542f, 274f); quadraticTo(570f, 265f, 598f, 248f)
    moveTo(178f, 297f); quadraticTo(249f, 289f, 294f, 293f)
    moveTo(351f, 291f); quadraticTo(396f, 283f, 438f, 288f)
}

private val reeds = Path().apply {
    moveTo(548f, 244f)
    quadraticTo(544f, 231f, 548f, 221f)
    moveTo(550f, 245f)
    quadraticTo(551f, 226f, 557f, 217f)
    moveTo(551f, 244f)
    quadraticTo(557f, 235f, 564f, 231f)
    moveTo(555f, 241f)
    quadraticTo(565f, 230f, 573f, 227f)
    moveTo(40f, 249f)
    quadraticTo(38f, 237f, 31f, 233f)
    moveTo(43f, 250f)
    quadraticTo(41f, 233f, 44f, 225f)
    moveTo(45f, 248f)
    quadraticTo(51f, 231f, 59f, 226f)
}

private fun DrawScope.drawBackdrop() {
    drawPath(silkWarp, Color(0x1571482c), style = Stroke(0.52f))
    drawPath(silkWeft, Color(0x25fff9d9), style = Stroke(0.68f))

    val moon = Offset(432f, 71f)
    drawCircle(Color(0x48fff0cb), 39f, moon)
    drawCircle(Color(0x47fff5d8), 34f, moon)
    drawCircle(Color(0x338b634a), 34f, moon, style = Stroke(0.75f))

    drawPath(farRidge, Brush.verticalGradient(listOf(Color(0x46745549), Color(0x0f7e6041)), 195f, 307f))
    drawPath(nearRidge, Brush.verticalGradient(listOf(Color(0x76906344), Color(0x8f68452e)), 224f, 319f))
    drawPath(rockGrain, Color(0x338b6146), style = Stroke(1.0f, cap = StrokeCap.Round))
    drawPath(reeds, Color(0x8a694528), style = Stroke(1.05f, cap = StrokeCap.Round))

    val mist = Path().apply {
        moveTo(19f, 264f)
        cubicTo(118f, 282f, 146f, 254f, 252f, 270f)
        cubicTo(340f, 280f, 383f, 249f, 456f, 258f)
        quadraticTo(534f, 270f, 583f, 254f)
    }
    drawPath(mist, Color(0x36fff1d2), style = Stroke(3.5f, cap = StrokeCap.Round))
    drawPath(mist, Color(0x2efff1d2), style = Stroke(9.5f, cap = StrokeCap.Round))
    drawFrameCorners()
}

private fun DrawScope.drawFrameCorners() {
    for (x in listOf(18f, 582f)) {
        for (y in listOf(18f, 302f)) {
            val xDirection = if (x < 300f) 1f else -1f
            val yDirection = if (y < 160f) 1f else -1f
            scale(xDirection, yDirection, pivot = Offset(x, y)) {
                val line = Path().apply {
                    moveTo(x, y + 25f)
                    lineTo(x, y)
                    lineTo(x + 31f, y)
                    moveTo(x + 5f, y + 17f)
                    lineTo(x + 5f, y + 5f)
                    lineTo(x + 20f, y + 5f)
                    lineTo(x + 20f, y + 9f)
                    lineTo(x + 10f, y + 9f)
                    lineTo(x + 10f, y + 13f)
                }
                drawPath(line, Color(0xa18f603b), style = Stroke(0.95f))
            }
        }
    }
}

private fun Point.onPaper() = Offset(x * 600f, y * 320f)

private fun DrawScope.drawPlate(plate: CarvedPlate, dye: Color, edge: Color, incision: Color) {
    val bounds = plate.outline.getBounds()
    drawPath(plate.outline, Brush.linearGradient(
        listOf(edge, dye, dye, BackdropInk.copy(alpha = dye.alpha)),
        start = bounds.topLeft, end = bounds.bottomRight,
    ))
    drawPath(plate.outline, edge.copy(alpha = 0.52f * dye.alpha), style = Stroke(0.55f))
    plate.ruling.forEach { drawPath(it, incision, style = Stroke(0.52f, cap = StrokeCap.Round)) }
}

private fun DrawScope.drawDragon(puppet: Puppet, ink: Color, facesRight: Boolean,
    guard: Float = 0f, jaw: Float = 0f, recoil: Float = 0f,
) {
    val origin = puppet.shadow().onPaper()
    val magnification = 1f / puppet.depth
    val shade = if (facesRight) Color(0xff153e39) else Color(0xff6b2621)
    val breakTone = if (facesRight) Color(0xff588c65) else Color(0xffb76343)
    val cutLight = Color(0xffd9b77c).copy(alpha = 0.83f * ink.alpha)
    val incision = cutLight.copy(alpha = 0.59f * ink.alpha)
    val maneDyes = listOf(shade, Color(0xff9a4832), if (facesRight) Color(0xff356660) else Color(0xffb65e3f))
    val hornDyes = listOf(Color(0xff6f4533), Color(0xffa76a38))
    translate(origin.x - guard * 10f + 9f * recoil * if (facesRight) -1f else 1f, origin.y - guard * 5f - 5f * recoil) {
        scale(if (facesRight) magnification else -magnification, magnification, pivot = Offset.Zero) {
            drawLine(BackdropInk.copy(alpha = 0.47f), Offset(-71f, 33f), Offset(-115f, 188f), 1.4f)
            drawLine(BackdropInk.copy(alpha = 0.38f), Offset(-186f, 22f), Offset(-198f, 176f), 1.05f)
            drawPath(dragonHindleg, shade.copy(alpha = ink.alpha))
            drawPath(dragonDorsal, shade.copy(alpha = ink.alpha))
            drawPath(dragonTail, ink)
            drawPath(dragonBody, ink)
            drawPath(dragonBelly, breakTone.copy(alpha = 0.63f * ink.alpha))
            drawPath(dragonForeleg, breakTone.copy(alpha = ink.alpha))
            tailEtchings.forEach { drawPath(it, cutLight, style = Stroke(0.9f, cap = StrokeCap.Round)) }
            for (mark in bodyScales) {
                translate(mark.center.x, mark.center.y) {
                    rotate(mark.angle, pivot = Offset.Zero) {
                        drawPath(dragonScale, incision, style = Stroke(0.69f, cap = StrokeCap.Round))
                    }
                }
            }
            manePlates.forEachIndexed { index, plate ->
                drawPlate(plate, maneDyes[index].copy(alpha = ink.alpha), breakTone.copy(alpha = ink.alpha), incision)
            }
            antlerPlates.forEachIndexed { index, plate ->
                drawPlate(plate, hornDyes[index].copy(alpha = ink.alpha), cutLight, incision)
            }
            drawPath(dragonHead, ink)
            drawPath(dragonEar, breakTone.copy(alpha = ink.alpha))
            drawPath(dragonCheek, breakTone.copy(alpha = 0.82f * ink.alpha))
            drawPath(dragonHead, cutLight, style = Stroke(0.76f))
            rotate(jaw, pivot = jawHinge) {
                drawPath(dragonJaw, shade.copy(alpha = ink.alpha))
                drawPath(dragonJaw, cutLight, style = Stroke(0.72f))
            }
            dragonEtchings.forEach { drawPath(it, cutLight, style = Stroke(0.65f, cap = StrokeCap.Round)) }
            whiskers.forEach { drawPath(it, ink, style = Stroke(1.5f, cap = StrokeCap.Round)) }
            translate(dragonEye.x, dragonEye.y) {
                drawPath(dragonEyeShape, cutLight)
                drawOval(shade, topLeft = Offset(0.2f, -2.1f), size = Size(2.4f, 4.6f))
            }
            drawPath(dragonBrow, shade.copy(alpha = ink.alpha))
            drawCircle(shade.copy(alpha = ink.alpha), 1.35f, Offset(1.3f, -14.2f))
            drawCircle(cutLight, 2.25f, Offset(-71f, 31f), style = Stroke(0.85f))
            drawCircle(cutLight, 2.15f, Offset(-186f, 22f), style = Stroke(0.82f))
        }
    }
}

private fun DrawScope.drawPearl(frame: StageFrame) {
    val point = frame.pearl.onPaper()
    if (frame.scene == Scene.Missed && frame.effectTime > 0.52f) return
    val isCaught = frame.scene == Scene.Caught
    val isMissed = frame.scene == Scene.Missed
    val halo = when {
        isCaught -> (1f - frame.effectTime / 1.25f).coerceIn(0f, 1f)
        isMissed -> 0f
        else -> frame.proximity
    }
    val color = if (isMissed) Color(0xffa85445) else Gold
    if (halo > 0f) {
        val radius = 13f + halo * 23f
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = halo * 0.82f), color.copy(alpha = 0f)),
            center = point, radius = radius), radius, point)
        if (isCaught) {
            val expansion = 1f - (1f - frame.effectTime.coerceIn(0f, 1f)) *
                (1f - frame.effectTime.coerceIn(0f, 1f))
            drawCircle(color.copy(alpha = halo * 0.95f), 10f + expansion * 32f, point,
                style = Stroke(2.1f))
            repeat(8) { index ->
                val angle = index * PI.toFloat() / 4f
                val distance = 12f + expansion * 38f
                val ray = Offset(cos(angle), sin(angle))
                drawLine(color.copy(alpha = halo), point + ray * distance, point + ray * (distance + 6f), 2f)
            }
        } else {
            drawCircle(DarkGold.copy(alpha = halo * 0.8f), 11f + halo * 5f, point, style = Stroke(1.7f))
        }
    }
    if (isMissed) {
        drawLine(color.copy(alpha = 0.65f), point.copy(y = point.y - 26f), point, 2.8f, cap = StrokeCap.Round)
    }
    drawCircle(DarkGold, 7.3f, point)
    drawCircle(color, 5.8f, point)
    drawCircle(Paper, 1.8f, point - Offset(1.7f, 1.5f))
}

private fun DrawScope.drawTimeline(frame: StageFrame) {
    val start = 23f
    val length = 554f
    val y = 295f
    val progress = frame.elapsed / (ShadowSession.TAKE_TICKS * ShadowSession.STEP)
    val end = start + length * progress
    val marker = start + length * (1f - ShadowSession.CATCH_WINDOW_TICKS.toFloat() / ShadowSession.TAKE_TICKS)
    drawLine(BackdropInk.copy(alpha = 0.37f), Offset(start, y), Offset(start + length, y), 2f, cap = StrokeCap.Round)
    drawLine(DarkGold.copy(alpha = 0.79f), Offset(marker, y), Offset(start + length, y), 3f, cap = StrokeCap.Round)
    if (progress > 0f) {
        val color = when (frame.scene) {
            Scene.Recording -> InkRed
            Scene.Caught -> DarkGold
            else -> InkBlue
        }
        drawLine(color, Offset(start, y), Offset(end, y), 3f, cap = StrokeCap.Round)
        drawCircle(color, 4.3f, Offset(end, y))
    }
}

internal fun DrawScope.drawDepth(frame: StageFrame) {
    scale(size.width / 150f, size.height / 126f, pivot = Offset.Zero) {
        val lamp = Offset(18f, 61f)
        val screenX = 133f
        drawRoundRect(Color(0xff38241c), size = Size(150f, 126f), cornerRadius = CornerRadius(5f))
        drawLine(Gold.copy(alpha = 0.2f), lamp, Offset(screenX, 18f), 1f)
        drawLine(Gold.copy(alpha = 0.2f), lamp, Offset(screenX, 104f), 1f)
        drawLine(Paper, Offset(screenX, 15f), Offset(screenX, 107f), 2.4f)
        drawCircle(Gold.copy(alpha = 0.24f), 11f, lamp)
        drawCircle(Gold, 4f, lamp)
        fun puppetRay(puppet: Puppet, color: Color) {
            val x = 18f + 115f * (puppet.depth / 1.28f)
            val point = Offset(x, 61f + (puppet.x - 0.50f) * 145f)
            val shadow = Offset(screenX, 61f + (puppet.shadow().x - 0.50f) * 145f)
            drawLine(color.copy(alpha = 0.62f), lamp, point, 1.5f)
            drawLine(color, point, shadow, 1.5f)
            drawCircle(color, 4.8f, point)
            drawCircle(color, 2.9f, shadow)
        }
        puppetRay(frame.blue, Color(0xff8dc2a4))
        if (frame.scene in listOf(Scene.Playing, Scene.Missed, Scene.Caught)) {
            puppetRay(frame.red, Color(0xffed9b71))
        }
    }
}
