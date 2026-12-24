package com.xiangnuan.shadowtheatre

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter

@Composable
internal fun CanalStage(){
    val context=LocalContext.current
    val density=LocalDensity.current
    val length=LocalPhysicalLengthConverter.current
    val sound=remember { TheatreSounds(context) }
    val score=remember { CanalScore(context) }
    val foreground=LaunchActivity.foreground.value
    var music by remember { mutableStateOf(true) }
    DisposableEffect(sound){onDispose{score.close();sound.close()}}
    val run=remember {
        lateinit var game:CanalRun
        game=CanalRun { cue -> if(!score.play(cue,game))sound.play(cue) }
        game
    }
    LaunchedEffect(foreground){
        score.resume(foreground)
        sound.resume(foreground)
        if(!foreground)run.release()
    }
    var hint by remember { mutableStateOf(run.hint) }
    var layer by remember { mutableStateOf<CanalWorld?>(null) }
    var alignment by remember { mutableIntStateOf(0) }
    LaunchedEffect(layer,alignment,foreground){
        if(!foreground)return@LaunchedEffect
        val world=layer?:return@LaunchedEffect
        run.release()
        world.hideForAlignment()
        hint="请平视前方，稍候片刻"
        val seat=audienceSeat()
        world.place(seat)
        hint=run.hint
        Log.i("Canal","Aligned stable head pose")
        var last=withFrameNanos{it}
        var old:Act?=null
        var pending=0f
        while(true){
            val now=withFrameNanos{it}
            pending+=((now-last)/1e9f).coerceAtMost(.12f)
            last=now
            while(pending>=1/90f){run.tick(1/90f);pending-=1/90f}
            hint=run.hint
            if(old!=run.act){
                old=run.act
                Log.i("Canal","act=$old lit=${run.lit} misses=${run.misses}")
            }
            score.mix(run,music)
            world.draw(run)
        }
    }
    SpatialView(modifier=Modifier.pointerInput(context,density,length){
        fun meters(v:Float)=with(density){length.dpToLength(v.toDp(),LengthUnit.Meters)}
        detectSpatialDragGesture(context,
            targetedToEntity=TargetEntity.any{it.getName()=="canal-pearl"},
            onDragStart={_,_->
                run.begin()
                sound.play(Cue.Lock)
            },
            onDragEnd={run.release()},
            onDragCancel={run.release()}
        ){value->
            val m=value.dragAmount
            run.drag(meters(m.x)*1.55f,-meters(m.y)*1.55f,meters(m.z)*1.55f)
        }
    },initial={content,panels->
        val world=CanalWorld(context)
        world.hideForAlignment()
        content.addEntity(world.root)
        panels.entity(id="guide")?.let{world.attach(it)}
        layer=world
    },update={_,_->},attachments={
        AttachmentPanel(id="guide"){
            val request=remember{FocusRequester()}
            LaunchedEffect(Unit){request.requestFocus()}
            val canAlign=hint.isNotEmpty() && run.act==Act.TEASE
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            Box(Modifier.focusRequester(request).onPreviewKeyEvent{event->
                if(event.type!=KeyEventType.KeyDown)return@onPreviewKeyEvent false
                val d=CanalRun.STEP
                fun move(x:Float,y:Float,z:Float){
                    run.begin();run.drag(x,y,z)
                    Log.i("Canal","move=${run.x},${run.y},${run.z}")
                }
                when(event.key){
                    Key.DirectionLeft -> move(-d,0f,0f)
                    Key.DirectionRight -> move(d,0f,0f)
                    Key.DirectionUp -> move(0f,d,0f)
                    Key.DirectionDown -> move(0f,-d,0f)
                    Key.W -> move(0f,0f,-d)
                    Key.S -> move(0f,0f,d)
                    Key.Spacebar -> if(run.act==Act.DONE) run.reset() else run.release()
                    Key.M -> music=!music
                    Key.R -> alignment++
                    Key.Tab -> run.angle=if(run.angle==0f) -22f else 0f
                    else -> return@onPreviewKeyEvent false
                };true
            }.focusable().clickable(enabled=canAlign || run.act==Act.DONE){
                if(run.act==Act.DONE && run.seal.age>=4.8f) run.reset() else if(run.act==Act.TEASE) alignment++
            }
                .background(if(hint.isEmpty())Color.Transparent else Color(0xcb171a1b),RoundedCornerShape(20.dp))
                .padding(horizontal=17.dp,vertical=7.dp)){
                Text(if(canAlign) "$hint · 点此归位" else hint,color=Color(0xffffe2ad),fontSize=17.sp)
            }
            if(hint.isNotEmpty()){
                Box(Modifier.clickable{music=!music}
                    .background(Color(0xcb171a1b),RoundedCornerShape(20.dp))
                    .padding(horizontal=12.dp,vertical=7.dp)){
                    Text(if(music)"♫ 配乐" else "配乐关",color=Color(0xffffe2ad),fontSize=17.sp)
                }
            }
            }
        }
    })
}
