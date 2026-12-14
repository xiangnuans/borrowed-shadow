package com.xiangnuan.shadowtheatre

import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import java.io.FileNotFoundException

private val Lacquer = Color(0xff251814)
private val FrameGold = Color(0xff936b3f)
private val Cream = Color(0xfff3d8a2)
private val Reddish = Color(0xfff1a082)
private val LanternGold = Color(0xfff6ce77)

@Composable
internal fun TheatreStage() {
    val context = LocalContext.current
    val density = LocalDensity.current
    val length = LocalPhysicalLengthConverter.current
    val silk = remember(context) {
        try {
            context.assets.open("stage-silk.jpg").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: FileNotFoundException) {
            null
        }
    }
    val instruments = remember { TheatreSounds(context) }
    DisposableEffect(instruments) { onDispose { instruments.close() } }
    val session = remember { ShadowSession(instruments::play) }
    var frame by remember { mutableStateOf(session.frame) }
    var stage by remember { mutableStateOf<TheatreSet?>(null) }
    var rearView by remember { mutableStateOf(false) }
    var angle by remember { mutableStateOf(0f) }
    var opening by remember { mutableStateOf(0f) }
    var opened by remember { mutableStateOf(false) }
    var settlingAt by remember { mutableStateOf<Float?>(null) }
    var startAfterClosing by remember { mutableStateOf(false) }

    fun turn() { if (opened) rearView = !rearView }

    LaunchedEffect(rearView) {
        val target = if (rearView) -128f else 0f
        val start = angle
        if (start == target) return@LaunchedEffect
        Log.i("ShadowTheatre", if (rearView) "view=Rear" else "view=Front")
        val startTime = withFrameNanos { it }
        do {
            val now = withFrameNanos { it }
            val t = ((now - startTime) / 970_000_000f).coerceIn(0f, 1f)
            val eased = t * t * (3f - 2f * t)
            angle = start + (target - start) * eased
        } while (t < 1f)
        Log.i("ShadowTheatre", if (rearView) "view=RearSettled" else "view=FrontSettled")
    }

    fun advance() {
        if (!opened) {
            settlingAt = 1f
            return
        }
        if (frame.scene == Scene.Ready && opening > 0f) {
            if (!frame.intro.played) return
            startAfterClosing = true
            settlingAt = 0f
            return
        }
        session.advance()
        frame = session.frame
    }

    fun move(x: Float, y: Float, z: Float) {
        if (!opened) return
        session.move(x, y, z)
        frame = session.frame
    }

    LaunchedEffect(settlingAt) {
        val target = settlingAt ?: return@LaunchedEffect
        val start = opening
        val startTime = withFrameNanos { it }
        val duration = if (startAfterClosing) 350_000_000f else 520_000_000f
        do {
            val now = withFrameNanos { it }
            val t = ((now - startTime) / duration).coerceIn(0f, 1f)
            val eased = t * t * (3f - 2f * t)
            opening = start + (target - start) * eased
        } while (t < 1f)
        if (target == 1f && !opened) {
            opened = true
            session.borrow()
            frame = session.frame
            instruments.play(Cue.Borrow)
            Log.i("ShadowTheatre", "entrance=Borrowed")
        } else if (startAfterClosing) {
            startAfterClosing = false
            session.advance()
            frame = session.frame
        }
        settlingAt = null
    }

    val animating = frame.intro.active || frame.scene == Scene.Recording || frame.scene == Scene.Playing ||
        (frame.scene == Scene.Missed && frame.effectTime < 1.25f) ||
        (frame.scene == Scene.Caught && (frame.river.progress < 0.89f || frame.river.ripple > 0f))
    LaunchedEffect(animating) {
        if (!animating) return@LaunchedEffect
        var previous = withFrameNanos { it }
        var remaining = 0f
        while (true) {
            val now = withFrameNanos { it }
            remaining += ((now - previous) / 1e9).toFloat().coerceAtMost(0.12f)
            previous = now
            while (remaining >= ShadowSession.STEP) {
                session.tick()
                remaining -= ShadowSession.STEP
            }
            frame = session.frame
        }
    }

    SpatialView(
        modifier = Modifier.pointerInput(context, density, length) {
            fun meters(value: Float) = with(density) { length.dpToLength(value.toDp(), LengthUnit.Meters) }
            var gripDepth = 0f
            var gripLift = 0f
            detectSpatialDragGesture(
                context,
                targetedToEntity = TargetEntity.any { it.getName() == ShadowOpening.GRIP_NAME },
                onDragStart = { _, input ->
                    gripDepth = 0f
                    gripLift = 0f
                    if (!opened) settlingAt = null
                    Log.i("ShadowTheatre", "grip=Start kind=${input.interactionKind}")
                },
                onDragEnd = {
                    if (!opened) {
                        settlingAt = ShadowOpening.settle(opening, cancelled = false)
                        Log.i("ShadowTheatre", "grip=Release target=$settlingAt depth=$gripDepth lift=$gripLift progress=$opening")
                    }
                },
                onDragCancel = {
                    if (!opened) settlingAt = ShadowOpening.settle(opening, cancelled = true)
                },
            ) { value ->
                val motion = value.dragAmount
                val toward = meters(motion.z)
                if (!opened) {
                    val up = -meters(motion.y)
                    gripDepth += toward
                    gripLift += up
                    opening = ShadowOpening.pull(opening, up, toward)
                } else if (!startAfterClosing) {
                    move(
                        meters(motion.x) / (StageOptics.SCREEN_WIDTH * StageOptics.DEPTH_FACTOR),
                        meters(motion.y) / (StageOptics.SCREEN_HEIGHT * StageOptics.DEPTH_FACTOR),
                        toward / ((StageOptics.SCREEN_Z - StageOptics.LAMP_Z) * StageOptics.DEPTH_FACTOR),
                    )
                }
            }
        },
        initial = { content, panels ->
            val newStage = TheatreSet(context)
            panels.entity(id = "reverse-silk")?.let { newStage.attachCurtain(it, rear = true) }
            panels.entity(id = "curtain")?.let { newStage.attachCurtain(it, rear = false) }
            content.addEntity(newStage.surroundings)
            content.addEntity(newStage.root)
            panels.entity(id = "backstage")?.let { backstage ->
                checkNotNull(backstage.components[TransformComponent::class.java])
                    .setPosition(Vector3(0.46f, 1.545f, -1.00f))
                content.addEntity(backstage)
            }
            stage = newStage
            newStage.update(frame, angle, opening)
            Log.i("ShadowTheatre", "Theatre stage attached")
        },
        update = { _, _ -> stage?.update(frame, angle, opening) },
        attachments = {
            AttachmentPanel(id = "reverse-silk") {
                Canvas(Modifier.width(678.dp).height(342.dp)) {
                    scale(-1f, 1f) { drawCurtain(frame, opening, silk) }
                }
            }
            AttachmentPanel(id = "curtain") { Curtain(frame, opening, opened, silk, ::advance, ::move, ::turn) }
            AttachmentPanel(id = "backstage") {
                if (rearView) Backstage(frame, rearView, ::advance, ::move, ::turn)
                else Box(Modifier.width(190.dp).then(theatreKeys(::advance, ::move, ::turn)).padding(13.dp)) {
                    if (opened) Text("转台", color = Cream, fontSize = 14.sp,
                        modifier = Modifier.background(Lacquer, RoundedCornerShape(7.dp))
                            .clickable(role = Role.Button, onClick = ::turn).padding(horizontal = 13.dp, vertical = 9.dp))
                }
            }
        },
    )
}

@Composable
private fun Curtain(
    frame: StageFrame, opening: Float, opened: Boolean, silk: ImageBitmap?,
    advance: () -> Unit, move: (Float, Float, Float) -> Unit, turn: () -> Unit,
) {
    val keys = theatreKeys(advance, move, turn)
    val border = RoundedCornerShape(8.dp)
    Column(
        Modifier.width(710.dp).background(Lacquer, border).border(1.dp, FrameGold, border)
            .then(keys)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("借影成戏", color = Cream, fontSize = 28.sp, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
            Text("双龙戏珠", color = LanternGold.copy(alpha = 0.72f), fontSize = 14.sp, letterSpacing = 3.sp)
        }
        Canvas(Modifier.fillMaxWidth().height(342.dp)) { drawCurtain(frame, opening, silk) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(if (opened) caption(frame) else "绢幕上的一点金光", fontSize = 19.sp, color = when (frame.scene) {
                    Scene.Missed -> Reddish
                    Scene.Caught -> LanternGold
                    else -> Cream
                },
                    fontWeight = FontWeight.SemiBold)
                Text(
                    if (opened) instruction(frame) else "捏住金色光扣，向自己拉，再松手。",
                    fontSize = 13.sp, color = Color(0xffcbb394),
                )
            }
            (if (opened) actionLabel(frame) else "借光")?.let { label ->
                Box(Modifier.background(Color(0xff5b2d26), RoundedCornerShape(7.dp))
                    .clickable(role = Role.Button) { advance() }.padding(horizontal = 15.dp, vertical = 12.dp)) {
                    Text(label, color = Cream, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun Backstage(
    frame: StageFrame, rearView: Boolean, advance: () -> Unit,
    move: (Float, Float, Float) -> Unit, turn: () -> Unit,
) {
    val keys = theatreKeys(advance, move, turn)
    val border = RoundedCornerShape(8.dp)
    Column(
        Modifier.width(190.dp).background(Lacquer, border).border(1.dp, FrameGold, border)
            .then(keys)
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Text("幕后", color = Cream, fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text("灯、偶与幕的距离", color = Color(0xffcbb394), fontSize = 12.sp)
        Canvas(Modifier.fillMaxWidth().height(110.dp)) { drawDepth(frame) }
        Text("捏住光扣　移动影偶", color = Cream, fontSize = 12.sp)
        Text("前后拖动　改变影子", color = Cream, fontSize = 13.sp)
        val corner = RoundedCornerShape(5.dp)
        Box(Modifier.fillMaxWidth().background(Color(0xff5b2d26), corner)
            .clickable(role = Role.Button, onClick = turn).padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (rearView) "Tab · 回台前" else "Tab · 看幕后", color = Cream, fontSize = 13.sp)
        }
    }
}

@Composable
private fun theatreKeys(
    advance: () -> Unit, move: (Float, Float, Float) -> Unit, turn: () -> Unit,
): Modifier {
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    return Modifier.focusRequester(focus).onPreviewKeyEvent { event ->
        val x = ShadowSession.X_STEP
        val y = ShadowSession.Y_STEP
        val z = ShadowSession.DEPTH_STEP
        when {
            event.key == Key.Spacebar -> {
                if (event.type == KeyEventType.KeyUp) advance()
                true
            }
            event.key == Key.Tab -> {
                if (event.type == KeyEventType.KeyUp) turn()
                true
            }
            event.type != KeyEventType.KeyDown -> false
            else -> when (event.key) {
                Key.DirectionLeft -> { move(-x, 0f, 0f); true }
                Key.DirectionRight -> { move(x, 0f, 0f); true }
                Key.DirectionUp -> { move(0f, -y, 0f); true }
                Key.DirectionDown -> { move(0f, y, 0f); true }
                Key.W -> { move(0f, 0f, -z); true }
                Key.S -> { move(0f, 0f, z); true }
                else -> false
            }
        }
    }.focusable()
}

private fun caption(frame: StageFrame) = when (frame.scene) {
    Scene.Ready -> when {
        frame.intro.sneeze > 0.14f -> "啊嚏！"
        frame.intro.played -> "青龙等你开锣"
        frame.intro.breath > 0.25f -> "它屏住了气"
        else -> "青龙在打量你"
    }
    Scene.Recording -> "正在录青龙"
    Scene.Saved -> "青龙已就位"
    Scene.Playing -> when {
        frame.guard > 0.15f -> "青龙把珠子收了回去"
        frame.clasp > 0f -> "稳住，别松"
        frame.proximity > 0f -> "赤龙伸出了下颌"
        frame.retryCount > 0 -> "倒回 2 秒，赤龙再接"
        else -> "青龙重演，赤龙接珠"
    }
    Scene.Missed -> "珠子落空"
    Scene.Caught -> when {
        frame.river.complete -> "灯火到家了"
        frame.river.bump > 0f -> "水流把灯推回来了"
        else -> "珠光落进了河里"
    }
}

private fun instruction(frame: StageFrame) = when (frame.scene) {
    Scene.Ready -> if (frame.intro.played) "给青龙排一段走位，留一拍给下一位。" else "拖一下光扣，再停下来看看它。"
    Scene.Recording -> "让青龙叼着珠子走到幕中，停一拍。"
    Scene.Saved -> "第二遍，操纵赤龙与上一遍的自己搭戏。"
    Scene.Playing -> if (frame.guard > 0.15f) "先等一拍，青龙会再探头。" else "让两只龙嘴的影子咬合，稳住半拍。"
    Scene.Missed -> "回到交接前，青龙沿用原来的走位。"
    Scene.Caught -> when {
        frame.river.complete -> "两岸亮起，最后一盏灯靠了岸。"
        frame.effectTime < 0.95f -> ""
        else -> "捏住漂灯，往水纹亮起的地方送。"
    }
}

private fun actionLabel(frame: StageFrame) = when (frame.scene) {
    Scene.Ready -> "录青龙".takeIf { frame.intro.played }
    Scene.Saved -> "重演"
    Scene.Missed -> "倒回两秒"
    Scene.Caught -> "再演一遍".takeIf { frame.river.complete }
    Scene.Recording, Scene.Playing -> null
}

private class TheatreSounds(context: Context) : AutoCloseable {
    private val pool = SoundPool.Builder().setMaxStreams(3)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val tap = pool.load(context, R.raw.tap, 1)
    private val near = pool.load(context, R.raw.near, 1)
    private val drop = pool.load(context, R.raw.drop, 1)
    private val gong = pool.load(context, R.raw.gong, 1)
    private val sneeze = pool.load(context, R.raw.sneeze, 1)
    private val clasp = pool.load(context, R.raw.clasp, 1)
    private val bank = pool.load(context, R.raw.bank, 1)
    private val lantern = pool.load(context, R.raw.lantern, 1)

    fun play(cue: Cue) {
        val sample = when (cue) {
            Cue.Borrow, Cue.Near, Cue.Follow -> near
            Cue.Drop -> drop
            Cue.Catch, Cue.Harbour -> gong
            Cue.Sneeze -> sneeze
            Cue.Lock -> clasp
            Cue.Bank -> bank
            Cue.Lantern -> lantern
            else -> tap
        }
        val pitch = when (cue) {
            Cue.Guard, Cue.Harbour -> 0.72f
            else -> 1f
        }
        val stream = pool.play(sample, 0.9f, 0.9f, if (cue == Cue.Catch) 2 else 1, 0, pitch)
        Log.i("ShadowTheatre", "cue=${cue.name} stream=$stream")
    }

    override fun close() = pool.release()
}
