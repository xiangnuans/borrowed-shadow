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
            if (!frame.intro.played || frame.intro.sneeze > 0f) return
            startAfterClosing = true
            settlingAt = 0f
            return
        }
        if (frame.scene == Scene.Caught && frame.river.complete) {
            opened = false
            opening = 0f
            rearView = false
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

    val animating = frame.intro.active || frame.scene == Scene.Playing ||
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
            val newStage = TheatreSet()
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
            if (frame.scene == Scene.Caught) {
                Text(instruction(frame),color=Cream,fontSize=19.sp,fontWeight=FontWeight.SemiBold)
                if(frame.river.complete) {
                    Text("再演一遍",color=LanternGold,fontSize=17.sp,
                        modifier=Modifier.clickable(role=Role.Button) { advance() }.padding(6.dp))
                } else Text("叁  ·  渡 河",color=LanternGold,fontSize=14.sp)
            } else {
            Text("借影成戏", color = Cream, fontSize = 28.sp, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
            Text(when(frame.scene) { Scene.Ready -> "壹  ·  咬 尾"; Scene.Caught -> "叁  ·  渡 河"; else -> "贰  ·  偷 影" }, color = LanternGold.copy(alpha = 0.72f), fontSize = 14.sp, letterSpacing = 3.sp)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(342.dp)) { drawCurtain(frame, opening, silk) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(if (opened) caption(frame) else "有条龙，在等你拉它一把", fontSize = 19.sp, color = when (frame.scene) {
                    Scene.Missed -> Reddish
                    Scene.Caught -> LanternGold
                    else -> Cream
                },
                    fontWeight = FontWeight.SemiBold)
                Text(
                    if (opened) instruction(frame) else "捏住金色光扣，向自己拉，再松手。",
                    fontSize = 15.sp, color = Color(0xffefd6aa),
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
        frame.intro.played -> "它松口了……珠子呢？"
        frame.intro.tension < 1f -> "尾巴被影子咬住了"
        frame.intro.charge > 0f -> "稳住，影子开始发抖了"
        else -> "拽不动？试试把影子放大"
    }
    Scene.Saved -> "那家伙连你的动作都偷走了"
    Scene.Playing -> when {
        frame.clasp > 0f -> "咬住了，稳一下"
        frame.proximity > .25f && !frame.sizeReady -> if (frame.large) "太小了，靠近灯" else "太大了，贴近幕"
        frame.guard > 0f -> "别动，等它自投罗网"
        frame.beat == 0 -> "先封住它的去路"
        else -> "它折回来了！截住龙珠"
    }
    Scene.Missed -> "它从你嘴边溜走了"
    Scene.Caught -> when {
        frame.river.complete -> "这次，有两条影子跟你回家"
        frame.river.gate == 2 -> "水里还有一条小龙"
        else -> "龙珠化作了河灯"
    }
}

private fun instruction(frame: StageFrame) = when (frame.scene) {
    Scene.Ready -> when {
        frame.intro.played -> "看幕上的金线。那是你刚才挣扎的轨迹。"
        frame.intro.tension < 1f -> "捏住龙嘴前的光扣，往任意一侧拉开。"
        else -> "将光扣推向绢幕，让巨影吓它一跳。"
    }
    Scene.Saved -> "执赤龙埋伏在金圈里。黑影会沿着金线来。"
    Scene.Playing -> if (frame.large) "移到高处的金圈，向前推，放大赤龙。" else "移到低处的金圈，往回拉，缩小赤龙。"
    Scene.Missed -> "保留上一关的进度，再试这段轨迹。"
    Scene.Caught -> with(frame.river) { when {
        complete -> "你留在水面上的那道影子，成了它回家的桥。"
        gate < 2 -> if (targetSide>0) "捏住漂灯，往右岸送。" else "捏住漂灯，往左岸送。"
        !centered -> "把灯带回河心。"
        !raised -> "慢慢提灯，让桥拱起来。"
        !spanning -> "向前推灯，让影子连到对岸。"
        else -> "稳住灯，等小龙过桥。"
    } }
}

private fun actionLabel(frame: StageFrame) = when (frame.scene) {
    Scene.Ready -> "追上去".takeIf { frame.intro.played && frame.intro.sneeze <= 0f }
    Scene.Saved -> "设伏"
    Scene.Missed -> "倒回"
    Scene.Caught -> null
    Scene.Playing -> null
}

internal class TheatreSounds(context: Context) : AutoCloseable {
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
    private val flutter = pool.load(context, R.raw.flutter, 1)
    private val splash = pool.load(context, R.raw.splash, 1)
    private val lantern = pool.load(context, R.raw.lantern, 1)

    fun play(cue: Cue) {
        val sample = when (cue) {
            Cue.Borrow, Cue.Near, Cue.Follow -> near
            Cue.Drop -> drop
            Cue.Catch, Cue.Harbour -> gong
            Cue.Sneeze -> sneeze
            Cue.Lock -> clasp
            Cue.Bank -> bank
            Cue.Flutter -> flutter
            Cue.Splash -> splash
            Cue.Lantern -> lantern
            else -> tap
        }
        val pitch = when (cue) {
            Cue.Guard, Cue.Bite, Cue.Harbour -> 0.72f
            else -> 1f
        }
        val stream = pool.play(sample, 0.9f, 0.9f, if (cue == Cue.Catch) 2 else 1, 0, pitch)
        Log.i("ShadowTheatre", "cue=${cue.name} stream=$stream")
    }

    fun resume(active:Boolean){if(active)pool.autoResume() else pool.autoPause()}
    override fun close() = pool.release()
}
