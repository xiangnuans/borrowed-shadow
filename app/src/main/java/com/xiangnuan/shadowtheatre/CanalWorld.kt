package com.xiangnuan.shadowtheatre

import android.content.Context
import android.util.Log
import com.pico.spatial.core.ecs.animation.AnimationPlaybackController
import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.ecs.resource.*
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.math.Vector4
import java.io.DataInputStream
import kotlin.math.*

private fun Entity.pose()=checkNotNull(components[TransformComponent::class.java])
private fun Entity.at(x:Float,y:Float,z:Float)=apply{pose().setPosition(Vector3(x,y,z))}
private fun Entity.size(x:Float,y:Float=x,z:Float=x)=apply{pose().setScaleVector(Vector3(x,y,z))}
private fun Entity.turn(x:Float=0f,y:Float=0f,z:Float=0f)=apply{pose().setEulerAngles(EulerAngles(x,y,z))}
private fun Entity.child()=Entity().also{addChild(it)}
private fun Entity.model(mesh:MeshResource,mat:Material)=child().also{it.components.set(ModelComponent(mesh,mat))}
private fun textured(file:String,tint:Int=0xffffff)=flatFinish(tint).apply{setBaseColorTexture(TextureResource(file))}
private fun smooth(v:Float)=v.coerceIn(0f,1f).let{it*it*(3-2*it)}
private fun readParts(context:Context,file:String="canal-mesh.dat"):Map<String,List<MeshResource>>{
    val pieces=mutableMapOf<String,MutableList<MeshResource>>()
    DataInputStream(context.assets.open(file).buffered()).use{data->
        check(data.readInt()==0x4a4e3031)
        repeat(data.readInt().also{check(it in 1..80)}){i->
            val key=data.readUTF()
            val nv=data.readInt();val ni=data.readInt()
            check(nv in 3..65000 && ni in 3..500000 && ni%3==0)
            val uv=ArrayList<Vector2>(nv)
            val verts=List(nv){
                val v=Vector3(data.readFloat()*.001f,data.readFloat()*.001f,data.readFloat()*.001f)
                uv.add(Vector2(data.readFloat(),data.readFloat()));v
            }
            val triangles=List(ni){data.readUnsignedShort().also{check(it<nv)}}
            // Analytic normal and tangent along the continuous shoulder UVs.
            // Keep the dorsal seam smooth; the tail shares the same parameter space.
            val model=if(key=="brocade" || key=="peduncle"){
                val normals=ArrayList<Vector3>(nv)
                val tangents=ArrayList<Vector4>(nv)
                for(texel in uv){
                    val u=texel.x.coerceIn(.002f,.998f)
                    val a=texel.y*2f*PI.toFloat()
                    val k=sin(PI.toFloat()*u)
                    val slope=.49f*k.pow(-.51f)*PI.toFloat()*cos(PI.toFloat()*u)*(1.26f-.78f*u)-
                        .78f*k.pow(.49f)+1.51875f*u.pow(8)
                    val ty=16f*slope*cos(a)+3f*PI.toFloat()*cos(PI.toFloat()*u)
                    val tz=12f*slope*sin(a)
                    val ny=cos(a);val nz=sin(a)*4f/3f
                    val nx=(ny*ty+nz*tz)/83f
                    val ln=sqrt(nx*nx+ny*ny+nz*nz);val lt=sqrt(83f*83f+ty*ty+tz*tz)
                    normals.add(Vector3(nx/ln,ny/ln,nz/ln))
                    tangents.add(Vector4(-83f/lt,ty/lt,tz/lt,1f))
                }
                MeshModel(verts,triangles,normals,tangents,uv)
            }else MeshModel(verts,triangles,uv0=uv)
            val mesh=MeshResource.createWithMeshModel(model,name="canal-$key-$i")
            pieces.getOrPut(key){mutableListOf()}.add(mesh)
        }
    }
    return pieces
}

internal class CanalWorld(context:Context){
    val root=Entity()
    private val space=root.child().at(0f,0f,-StageSeat.DISTANCE).apply { enabled=false }
    // Keep the attachment alive. Disabling its parent drops panel focus on OS 6.
    fun hideForAlignment() { space.enabled = false }

    fun place(seat:StageSeat){
        root.at(seat.x,seat.y,seat.z).turn(y=seat.yaw)
        space.enabled=true

    }
    private val room=space.child()
    private val canal=space.child()
    private val parts=readParts(context)
    private val enamel=textured("canal-pigment.png")
    private val lamp=flatFinish(0xffdf7c)
    private val gold=flatFinish(0xb57733)
    private val amber=flatFinish(0xffac47)
    private val blue=flatFinish(0x85bdc4)
    private val ink=flatFinish(0x25120b)
    private val ring=MeshResource.createTorus(.036f,.0348f)
    private val sphere=MeshResource.createSphere(.018f)
    private val unit=MeshResource.createBox(Vector3(1f,1f,1f),0f)
    private val soft=MeshResource.createWithMeshModel(MeshModel(
        listOf(Vector3(-1f,0f,-1f),Vector3(1f,0f,-1f),Vector3(1f,0f,1f),Vector3(-1f,0f,1f)),
        listOf(0,2,1,0,3,2),uv0=listOf(Vector2(0f,0f),Vector2(1f,0f),Vector2(1f,1f),Vector2(0f,1f))
    ),name="soft-falloff")
    private fun wash(r:Float,g:Float,b:Float,a:Float)=UnlitMaterial.create(BlendingMode.TRANSPARENT).apply{
        setCullingMode(MaterialCullingMode.NONE)
        setApplyToneMapping(false)
        setDepthWrite(false)
        setBaseColorTexture(TextureResource("canal-soft.png"))
        setBaseColor(Color4(r,g,b,a))
    }
    private val dark=wash(.013f,.004f,.002f,.77f)
    private val candle=wash(1f,.40f,.038f,.39f)
    private val finale=space.child()
    private val guest=finale.child().turn(y=-27f)

    private val pearlBounce=finale.child()

    // Keep the indoor key intact. The river has a blue rim behind the mane
    // and a reflected amber fill low down, facing the snout and the belly.
    private val moonRig=finale.child()
    private val waterFill=moonRig.child()
    private val stageRig=finale.child()
    // The rigged dragon and lacquered fish share the same key and edge lights.
    init {
        fun light(color:Int,lux:Float,tilt:Float,yaw:Float,rig:Entity=stageRig){
            rig.child().turn(tilt,yaw).components.set(DirectionalLightComponent(pigment(color),lux,false))
        }
        light(0xffe4c8, 1350f, -36f, 28f)
        light(0xb9ddda, 540f, -19f, -54f)
        light(0xffc98b, 1490f, -35f, 149f)
        light(0xffdbb0,1100f,-29f,38f,moonRig)
        light(0x90cfe7,650f,-20f,-57f,moonRig)
        light(0xbef5ff,2450f,-44f,165f,moonRig)
        waterFill.components.set(PointLightComponent(pigment(0xffae57),62f,.76f))
        pearlBounce.components.set(PointLightComponent(pigment(0xffb052),33f,.64f))
    }
    private val rig=try {
        context.assets.open("yuxie.glb").use { stream ->
            Entity.load(stream, ModelFormat.GLTF)
        }.also {
            guest.addChild(it)
            Log.i("Yuxie","Loaded clips="+it.getAnimationResources().size)
        }
    } catch (error:Exception) {
        Log.e("Yuxie","Could not load the embedded model",error)
        null
    }
    private var motion:AnimationPlaybackController?=null
    private var loggedPose=-1

    private fun controller(): AnimationPlaybackController? {
        motion?.let{return it}
        val actor=rig?:return null
        val clips=actor.getAnimationResources()
        if(clips.isEmpty())return null
        return actor.playAnimation(clips.first()).also{
            it.pause()
            motion=it
            Log.i("Yuxie","skins="+actor.findSkinnedMeshEntity(true).size+" duration="+it.getDuration())
        }
    }
    private fun perform(r:CanalRun):Boolean{
        val playback=controller()?:return false
        if(playback.getDuration()<ButterflyBeat.START+9.48f)return false
        playback.setTime(r.beat.pose(r))
        val stance=OpeningStance.at(r)
        guest.at(stance.x,stance.y,stance.z)
            .turn(y=stance.yaw,z=stance.pitch).size(stance.scale)
        bodyShade.at(stance.shadeX,-.207f,stance.shadeZ)
        pawShade.size(.001f+.079f*stance.contact,1f,.001f+.068f*stance.contact)
        return true
    }
    private fun presentDragon(elapsed:Float,r:CanalRun){
        if (elapsed<0f){
            guest.at(0f,-9f,0f)
            motion?.let{it.stop(); it.close()}
            motion=null
            loggedPose=-1
            return
        }
        val controller=controller()
        if (controller==null) {
            val k=smooth(elapsed/3f)
            dragon.at(.08f*k,.11f+.08f*k,-1f+k).size(.08f+.92f*k)
            head.turn(z=7f*sin(elapsed*3f))
            return
        }
        val pose=FlightPose.at(elapsed)
        controller.setTime(min(FlightPose.LENGTH,controller.getDuration())*pose.phase)
        val bend=r.gaze*68f
        val swivel=-27f-r.facingPearl*72f
        val above=PondOptics.retreat(elapsed)
        guest.at(pose.x-r.facingPearl*.18f-.122f*above,
            pose.y+.157f*above+r.gaze*.055f,pose.z-.042f*above)
            .turn(y=swivel,z=bend*.67f).size(pose.scale*(1f-.18f*above))
        waterFill.at(pose.x+.12f+.055f*sin(r.time*1.4f),
            -.084f+.016f*cos(r.time*2.2f),pose.z+.245f)
        if(elapsed.toInt()!=loggedPose && elapsed<9f){
            loggedPose=elapsed.toInt()
            Log.i("Yuxie","tick=$loggedPose time="+controller.getTime())
        }
    }

    private val waterTexture=TextureResource("tea-ripple.png")
    private val fishMeshes=readParts(context,"koi.dat")
    private val silk=textured("koi-silk.png")
    private val scaleMap=TextureResource("carp-n.png")
    private val coats=List(2){i->
        val pigment=TextureResource("carp-$i.png")
        litFinish(0xfff9eb,.31f,.09f).apply{
            setBaseColorTexture(pigment)
            setNormalTexture(scaleMap)
            setNormalScale(.78f)
            setEmissiveTexture(pigment)
            setEmissiveColor(Color4(.085f,.089f,.105f,1f))
        }
    }
    private val finSilk=veilMaterial("carp-fin.png").apply{setBaseColor(Color4(.84f,.73f,.68f,.93f))}
    private val foamTexture=TextureResource("pond-spray.png")
    private val reflectionSkins=List(2){TextureResource("carp-$it.png")}
    private val school=canal.child()

    private inner class Splash {
        val base=school.child()
        private val lip=waterMaterial(false).apply{setBaseColorTexture(foamTexture)}
        private val curl=base.model(fishMeshes.getValue("crown").first(),lip)
        private val broken=Crest(base,"spindrift")
        private val ringlet=Crest(base)
        private val echo=Crest(base)
        private var on=true
        fun draw(t:Float,x:Float,z:Float,energy:Float){
            val live=t in 0f..WaterContact.LIFETIME && energy>0f
            if(on!=live){on=live;base.enabled=live}
            if(!live)return
            val alpha=WaterContact.fade(t)
            val r=WaterContact.radius(t)*(.63f+.37f*energy)
            val k=WaterContact.crown(t)
            base.at(x,PondOptics.RIVER+.0026f,z)
            val spread=(.48f+2.6f*min(.37f,t))*energy
            curl.at(0f,-.002f,0f).turn(y=t*36f+x*257f)
                .size(spread,.001f+energy*k*1.54f,spread)
            lip.setBaseColor(Color4(.81f,.99f,1f,.91f*k))
            broken.plane.turn(y=x*234f+t*6f).size(r*16f,1f,r*15f)
            broken.light(alpha*alpha*energy*.87f)
            ringlet.plane.size(r,1f,r*.96f)
            ringlet.light(alpha*energy*.91f)
            echo.plane.at(0f,.0002f,0f).turn(y=64f).size(r*.68f,1f,r*.73f)
            echo.light(alpha*energy*.69f*smooth(t/.18f))
        }
    }
    private val firstBreak=Splash()
    private val secondBreak=Splash()
    private inner class Carp(val i:Int){
        val spine=school.child()
        val arch=spine.child()
        val coat=coats[if(i%3==1)1 else 0]
        val flank=arch.model(fishMeshes.getValue("brocade").first(),coat)
        val trim=arch.model(fishMeshes.getValue("trim").first(),silk)
        val hip=arch.child().at(-.013f,0f,0f)
        val muscle=hip.model(fishMeshes.getValue("peduncle").first(),coat).at(.013f,0f,0f)
        val veil=hip.model(fishMeshes.getValue("veil").first(),finSilk).at(-.026f,0f,0f)
        val fins=List(2){j->
            val side=if(j==0)-1f else 1f
            arch.model(fishMeshes.getValue("fin").first(),finSilk)
                .at(.019f,-.002f,side*.009f).size(1f,1f,side)
        }
        val skim=Crest(school)
        val aura=school.model(soft,candle).turn(x=90f)
        val stroke=CarpStroke(i)
        val contact=WaterContact()
        val splash=Splash()
        val mirror=waterMaterial(false).apply{setBaseColorTexture(reflectionSkins[if(i%3==1)1 else 0])}
        val shine=school.model(fishMeshes.getValue("carpReflection").first(),mirror)
        val under=school.model(soft,dark)

        private var visible=true
        fun swim(r:CanalRun){
            val pose=CarpFlight.at(r,i)
            if(visible!=(pose!=null)){
                visible=pose!=null
                spine.enabled=visible; aura.enabled=visible; shine.enabled=visible;under.enabled=visible;skim.plane.enabled=visible
            }
            if(pose==null){
                splash.draw(-1f,0f,0f,0f)
                return
            }
            contact.sample(r.time,pose)
            splash.draw(r.time-contact.impact,contact.x,contact.z,contact.energy)
            stroke.sample(r.time,r.swimPhase,pose)
            spine.at(pose.x,pose.y,pose.z).turn(y=stroke.yaw).size(max(.001f,pose.size))
            arch.turn(x=stroke.roll,z=stroke.pitch)
            hip.turn(y=stroke.hip)
            veil.turn(y=stroke.tail,z=stroke.lift)
            fins.forEachIndexed{j,fin->
                val sign=if(j==0)-1f else 1f
                fin.turn(x=sign*stroke.fan+stroke.roll*.35f,y=sign*stroke.sweep)
            }
            aura.at(pose.x,pose.y,pose.z-.022f).size(.036f*pose.size)
            val close=smooth((-.134f-pose.y)/.055f)
            skim.plane.at(pose.x,-.197f,pose.z).turn(y=stroke.yaw).size(.089f,1f,.034f)
            skim.light(close*.57f*pose.size)
            val h=PondOptics.reflectionFraction(pose.y-PondOptics.RIVER)
            val weight=(1f-h)*pose.size
            val cx=pose.x*(1-h)+.003f*sin(r.swimPhase+i*1.7f)
            val cz=pose.z+(PondOptics.EYE_Z-pose.z)*h
            val side=cos(stroke.yaw*.0174533f)
            val breadth=(.36f+.64f*abs(side))*weight
            val length=(PondOptics.EYE_Z-pose.z)/-PondOptics.RIVER
            val depth=weight*length*(1f-h)*(.75f+.11f*sin(r.time*5.6f+i))
            shine.at(cx,-.1993f,cz).size(if(side<0f)-breadth else breadth,1f,depth)
            mirror.setBaseColor(Color4(.64f,.75f,.78f,min(.36f,.35f*weight)))
            val shade=.001f+close*.068f*pose.size
            under.at(pose.x,-.1989f,pose.z).turn(y=stroke.yaw).size(shade,1f,.46f*shade)

        }
    }
    private val fish=List(CarpFlight.COUNT){Carp(it)}
    private val ripples=List(3){Crest(school)}
    private val ice=flatFinish(0xb1e2ed)
    private val edge=flatFinish(0xffedc7)
    private val spray=List(39){school.model(sphere,when(it%4){0->edge;1->blue;else->ice})}
    private val lureLight=school.model(soft,candle)
    private val pearlInk=List(23){school.model(sphere,if(it%4==0)amber else lamp)}
    private fun fishLight(r:CanalRun){
        pearlInk.forEachIndexed{i,spark->
            val ink=r.trace.strength
            val seal=r.seal.weight
            if(seal>.01f){
                val a=i*2f*PI.toFloat()/pearlInk.size+r.seal.direction*r.seal.age*.68f
                val pulse=.5f+.5f*cos(3*a-r.time*5f)
                spark.at(.057f+.178f*cos(a),.006f+.093f*sin(a),.044f+.062f*sin(a))
                    .size(seal*(.045f+.098f*pulse))
            }else if(ink<.025f){
                spark.at(0f,-8f,0f)
            }else{
                val p=r.trace.behind(i*4)
                val fade=1f-i/24f
                val phase=r.time*4f+i*2.4f
                val drift=.012f*(1f-fade)
                spark.at(p.x+drift*cos(phase),p.y+drift*sin(phase),p.z)
                    .size(ink*fade*(.119f+.043f*cos(phase)))
            }
        }
        fish.forEach{it.swim(r)}
        val wet=r.act==Act.LURE && (r.dipped || r.startled>0f)
        val rising=r.act==Act.LEAP
        val px=if(rising)r.leapX else r.x
        val pz=if(rising)r.leapZ else r.z
        val power=if(wet || rising)1f else .42f
        lureLight.at(px,-.192f,pz).size(power*.114f,1f,power*.153f)
        ripples.forEachIndexed{i,e->
            val phase=(r.time*.79f+i/3f)%1f
            val scale=(.023f+phase*.161f)*power
            e.plane.at(px,-.196f,pz).turn(y=i*51f+r.time*14f).size(scale,1f,scale*.93f)
            e.light(if(r.act==Act.DONE)0f else power*(1-phase)*.86f,i!=1)
        }
        val age=if(rising)r.leapTime else -1f
        firstBreak.draw(age,r.leapX,r.leapZ,1.18f)
        secondBreak.draw(age-.51f,r.leapX-.037f,r.leapZ+.016f,.78f)
        spray.forEachIndexed{i,e->
            if(r.seal.weight>.01f){
                val a=i*2f*PI.toFloat()/spray.size-r.seal.direction*r.seal.age*.51f
                val size=r.seal.weight*(.052f+.063f*cos(a*4+4*r.time).pow(2))
                e.at(.057f+.246f*cos(a),.006f+.138f*sin(a),.044f+.062f*sin(a))
                    .turn(z=a*57.3f).size(size,2f*size,size)
                return@forEachIndexed
            }
            val t=age-(i%7)*.18f
            val a=i*2.39996f
            val velocity=.57f+.39f*cos(a*3f)+.19f*cos(a*5f)
            val dy=WaterContact.height(t,velocity)
            if(dy<=0f){
                e.at(0f,-8f,0f)
            }else{
                val d=.019f+(.19f+.17f*sin(a*4f))*t
                val size=(.087f+.053f*sin(a*9f))*smooth(dy/.009f)
                e.at(px+d*cos(a),PondOptics.RIVER+dy,pz+d*sin(a))
                    .turn(z=-24f*cos(a)).size(size,size*(1f+abs(velocity-5.8f*t)),size)
            }
        }
    }

    private val butterfly=readParts(context,"butterfly.dat")
    private val goldLeaf=textured("kingfisher.png")
    private val veil=room.child()
    private val gleam=wash(1f,.51f,.08f,.44f)
    private inner class Butterfly(val i:Int){
        val pivot=veil.child()
        val body=pivot.model(butterfly.getValue("husk").first(),goldLeaf)
        val left=pivot.model(butterfly.getValue("foil").first(),goldLeaf).size(-1f,1f,1f)
        val right=pivot.model(butterfly.getValue("foil").first(),goldLeaf)
        val glow=pivot.model(soft,gleam).at(0f,0f,-.01f).size(.088f).turn(x=90f)
        fun draw(r:CanalRun){
            val f=WingPose.at(r,i)
            if(f==null){pivot.at(0f,-8f,0f);return}
            val t=r.beat.bloom
            val wing=34f+32f*sin(20f*t+1.85f*i)
            pivot.at(f.x,f.y,f.z).size(f.scale).turn(x=-14f+12f*cos(6*t+i),y=24f*sin(5*t+i),z=f.roll)
            left.turn(y=wing);right.turn(y=-wing)
        }
    }
    private val wings=List(WingPose.COUNT){Butterfly(it)}
    private val dust=List(31){veil.model(sphere,if(it%3==0)amber else lamp)}
    private val flare=veil.model(soft,gleam).turn(x=90f)
    private var wasLit=true
    private fun scatter(r:CanalRun){
        val b=r.beat
        if(b.alive!=wasLit){veil.enabled=b.alive;wasLit=b.alive}
        if(!b.alive)return
        wings.forEach{it.draw(r)}
        val t=b.bloom
        val fade=if(r.act==Act.CROSS)1-smooth(r.age/.58f) else 1f
        val burst=sin(PI.toFloat()*min(1f,t/.45f)).coerceAtLeast(0f)
        flare.at(b.fromX,b.fromY,.123f).size(.001f+.198f*burst)
        dust.forEachIndexed{i,e->
            val a=i*2.4f
            val u=(t*.72f+i*.031f)%1f
            val k=smooth(t/1.45f)
            val jet=min(1f,t/.91f)
            val x=b.fromX+(.218f+.282f*cos(a))*jet
            val y=b.fromY+(.28f+.27f*sin(a))*jet-.171f*jet*jet
            val dx=b.followX+.268f*cos(a+u*4)*u
            val dy=b.followY+.22f*u+.063f*sin(a+t*3)
            val size=(.081f+.097f*abs(cos(a)))*((1-k)+k*sin(PI.toFloat()*u))*fade
            e.at(x+(dx-x)*k,y+(dy-y)*k,.146f+.132f*cos(a+u*3)).size(.001f+size)
        }
    }
    private val dragon=space.child()
    private val head=part(dragon,"head")
    private val jaw=part(head,"jaw").at(.042f,-.013f,0f)
    private val eyes=part(head,"eyes").at(.075f,.017f,0f)
    private val paw=part(dragon,"paw").at(-.031f,-.115f,-.045f)
    private val shadow=part(room,"head",ink)
    private val bite=part(shadow,"jaw",ink).at(.042f,-.013f,0f)
    // A single material and gesture target survive all scene changes and replays.
    private fun motherOfPearl()=litFinish(0xffb549,.21f,.12f).apply{
        setEmissiveColor(Color4(.52f,.225f,.033f,1f))
    }
    private val pearl=space.model(sphere,motherOfPearl())
    private val pearlLight=pearl.model(sphere,flatFinish(0xfffce5)).at(-.006f,.009f,.014f).size(.14f)
    private val pearlGlint=pearl.model(sphere,flatFinish(0xffecaa)).at(.004f,-.009f,.0147f).size(.066f)
    private val shine=pearl.model(soft,candle).turn(x=90f).size(.063f)
    private val glint=room.model(soft,candle)
    private val filigree=pearl.model(ring,gold).size(.63f)
    private val halo=pearl.model(ring,amber).size(.76f)
    private val cup=room.child().at(.232f,-.135f,0f)
    private val glaze=litFinish(0xfff7ee,.24f,.075f).apply{
        val map=TextureResource("celadon.png")
        setBaseColorTexture(map)
        setEmissiveTexture(map)
        setEmissiveColor(Color4(.11f,.115f,.12f,1f))
    }
    private val bowl=cup.model(Celadon.mesh(false),glaze)
    private val infusion=cup.model(Celadon.mesh(true),textured("infusion.png"))
    private val lip=cup.model(ring,litFinish(0xe5af63,.28f,.57f))
        .at(0f,.0009f,0f).size(2.28f,1.35f,2.28f)
    private val steep=Crest(cup)
    private val steamMat=veilMaterial("river-mist.png")
    private val steam=List(3){cup.model(soft,steamMat).turn(x=90f)}
    private val teaGleam=cup.model(soft,candle).at(0f,-.004f,0f)
    private fun steepTea(r:CanalRun,fade:Float){
        val t=r.time
        val near=smooth(1f-hypot(r.x-.232f,r.y+.118f)/.25f)
        val phase=(t*.71f)%1f
        val radius=.008f+.063f*phase
        steep.plane.at(0f,-.0052f,0f).size(radius,1f,radius)
        steep.light((.19f+.66f*near)*sin(phase*PI.toFloat())*fade,true)
        infusion.turn(y=9f*sin(.91f*t))
        teaGleam.size(.015f+.065f*near,1f,.015f+.065f*near)
        steamMat.setBaseColor(Color4(.94f,.84f,.64f,.14f*fade))
        steam.forEachIndexed{i,s->
            val u=(t*.36f+i/3f)%1f
            val w=.001f+.075f*sin(u*PI.toFloat())
            s.at(.017f*cos(t+i*2)+.025f*u,.011f+.119f*u,.009f*sin(i*2.4f))
                .turn(x=90f,z=74f+17f*sin(t+i)).size(w,1f,w*.48f)
        }
    }
    private val overFlow=room.child()
    private val rippleMaterials=List(4){
        UnlitMaterial.create(BlendingMode.TRANSPARENT).apply{
            setCullingMode(MaterialCullingMode.NONE)
            setApplyToneMapping(false)
            setBaseColorTexture(TextureResource("tea-ripple.png"))
        }
    }
    private val wavelets=rippleMaterials.map{overFlow.model(soft,it)}
    private val moonGlow=overFlow.model(soft,candle)
    private val cupShadow=room.child()
    private val roomShadow=room.child()
    private val bodyShade=roomShadow.model(soft,dark).at(-.272f,-.207f,-.06f).size(.33f,1f,.19f)
    private val pawShade=roomShadow.model(soft,dark).at(OpeningStance.toeX,-.206f,OpeningStance.toeZ).size(.08f,1f,.068f)
    private val portal=room.child()
    private val reflection=Crest(canal)
    private val iris=shadow.model(sphere,amber).at(.074f,.016f,.096f).size(.67f,.22f,.74f)
    private val tail=part(shadow,"body",ink).turn(z=-27f)
    private val boat=part(canal,"boat")
    private val keel=canal.model(soft,dark)
    // Same curved surface as the painted moon (872,79 in a 1672 x 941 atlas).
    // A reticle at hand depth slips sideways under binocular parallax.
    private val moonAngle=(872f/1672f-.5f)*1.68f
    private val moonHeight=StageSeat.WATER_Y+2.75f*PondOptics.skyline(79f/941f)
    private val target=canal.model(ring,lamp).turn(x=90f)
    private val skyLamps=List(19){i->
        canal.model(fishMeshes.getValue("sky").first(),silk).size(.87f+(i%5)*.085f)
    }
    private val lake=backdrop(canal,"canal.jpg",true)
    private fun waterMaterial(wave:Boolean)=UnlitMaterial.create(BlendingMode.TRANSPARENT).apply{
        setCullingMode(MaterialCullingMode.NONE)
        setApplyToneMapping(false)
        setDepthWrite(false)
        if(wave)setBaseColorTexture(waterTexture)
    }
    private inner class Crest(parent:Entity,key:String?=null){
        val material=waterMaterial(key==null)
        val plane=parent.model(if(key==null)soft else fishMeshes.getValue(key).first(),material)
        fun light(alpha:Float,warm:Boolean=false){
            val a=alpha.coerceIn(0f,1f)
            material.setBaseColor(if(warm)Color4(1f,.56f,.18f,a)else Color4(.54f,.88f,.95f,a))
        }
    }
    private fun veilMaterial(file:String)=UnlitMaterial.create(BlendingMode.TRANSPARENT).apply{
        setCullingMode(MaterialCullingMode.NONE)
        setDepthWrite(false)
        setApplyToneMapping(false)
        setBaseColorTexture(TextureResource(file))
    }

    // A cylindrical cloud bank masks the edge of the town panorama. The fog
    // travels in front of it and the near willow sprays have their own parallax.
    private fun ceiling():Entity {
        val verts=ArrayList<Vector3>()
        val uv=ArrayList<Vector2>()
        val faces=ArrayList<Int>()
        for(i in 0..80){
            val a=(i/80f-.5f)*1.91f
            for(j in 0..1){
                verts.add(Vector3(2.62f*sin(a),1.18f+j*1.36f,.94f-2.62f*cos(a)))
                uv.add(Vector2(i/80f,j.toFloat()))
            }
            if(i<80){
                val n=2*i
                faces.addAll(listOf(n,n+1,n+2,n+1,n+3,n+2))
            }
        }
        val mat=veilMaterial("night-fall.png")
        return lake.model(MeshResource.createWithMeshModel(MeshModel(verts,faces,uv0=uv),name="cloud-vault"),mat)
    }
    private val vault=ceiling()
    private val hazeMaterial=veilMaterial("river-mist.png").apply{setBaseColor(Color4(.66f,.89f,1f,.16f))}
    private val banks=List(3){lake.model(soft,hazeMaterial).turn(x=90f)}
    private val branches=List(4){lake.model(fishMeshes.getValue("willow").first(),silk)}
    private val archMist=List(3){
        val material=veilMaterial("river-mist.png")
        lake.model(soft,material).turn(x=90f) to material
    }
    private val breaths=List(3){Crest(lake)}
    private val bridgeGlow=lake.model(soft,wash(.32f,.74f,.88f,.27f)).turn(x=90f)
    // As the dragon leaves the arch, open the mist in two directions and
    // propagate a wake towards the viewer. The residual rings stay on the river.
    private fun crossingWind(r:CanalRun){
        val t=r.time
        val age=if(r.act>=Act.RETURN)r.flightTime else -1f
        val wind=smooth((age-.16f)/1.48f)*(1f-smooth((age-1.74f)/4.2f))
        bridgeGlow.at(.02f,-.002f,-1.675f).size(.56f+.31f*wind,1f,.42f+.22f*wind)
        archMist.forEachIndexed{i,(sheet,mat)->
            val side=if(i%2==0)-1f else 1f
            val x=side*(.12f+i*.072f+.58f*wind)+.16f*sin(.25f*t+i*2f)
            sheet.at(x,-.087f+.032f*sin(t*.5f+i)+wind*.055f,-1.61f+.21f*i+.34f*wind)
                .size(.91f-.085f*i,1f,.134f+.04f*cos(t*.23f+i)+wind*.078f)
            mat.setBaseColor(Color4(.47f,.82f,1f,.19f-i*.031f+.10f*wind))
        }
        breaths.forEachIndexed{i,c->
            val u=(age-.27f-.39f*i)/2.07f
            if(u<=0f || u>=1f){c.light(0f);return@forEachIndexed}
            val k=sin(u*PI.toFloat())
            c.plane.at(.045f-.06f*i,-.1998f+i*.00016f,-1.49f+.39f*i)
                .size(.096f+u*.84f,1f,.11f+.51f*u)
            c.light(.46f*k*k)
        }
    }
    private fun evening(t:Float){
        vault.at(.042f*sin(t*.093f),.014f*cos(t*.07f),0f)
        banks.forEachIndexed{i,b->
            val side=if(i==1)1f else -1f
            b.at(if(i==2).21f*sin(t*.094f) else side*(.77f+.13f*cos(t*.15f+i)),
                -.099f+.021f*cos(t*.27f+i),-1.29f+i*.22f)
                .size(if(i==2)1.02f else .83f,.17f,.089f+.023f*sin(t*.19f+i))
        }
        branches.forEachIndexed{i,b->
            val side=if(i%2==0)-1f else 1f
            val near=i>1
            b.at(side*(if(near).55f else .89f),if(near).892f else 1.26f,if(near)-.085f else -.61f)
                .turn(x=3f*sin(t*.53f+i),y=side*17f,z=-side*9f+2.4f*sin(t*.79f+i*1.2f))
                .size(if(near).94f else 1.36f)
        }
    }
    // Reflect the actual window and bridge texture into horizontal water strips.
    // The two independent phases move the ripples without moving the banks.
    private inner class Quay(val index:Int){
        val surface=veilMaterial("canal.jpg")
        val sheet:Entity
        init{
            val v=ArrayList<Vector3>();val uv=ArrayList<Vector2>();val f=ArrayList<Int>()
            val cols=56
            for(j in 0..128){
                val a=j/128f
                val d=2.745f/(1f+7.9f*a)
                for(i in 0..cols){
                    val u=i.toFloat()/cols
                    val yaw=(u-.5f)*1.74f
                    val ridge=sin(1.34f*j+2.7f*index+sin(15f*u+index))+
                        .47f*sin(j*3.04f+cos(27f*u))
                    v.add(Vector3(d*sin(yaw),-.20074f+index*.00009f,.94f-d*cos(yaw)))
                    uv.add(Vector2(u+.0053f*ridge*(.18f+a),.56f+.347f*a+.018f*ridge*(.22f+a)))
                    if(i<cols && j<128){
                        val n=j*(cols+1)+i
                        f.addAll(listOf(n,n+1,n+cols+1,n+1,n+cols+2,n+cols+1))
                    }
                }
            }
            sheet=lake.model(MeshResource.createWithMeshModel(MeshModel(v,f,uv0=uv),name="quay-$index"),surface)
        }
        fun drift(t:Float){
            val phase=t*1.68f+index*PI.toFloat()
            sheet.at(.0029f*sin(phase),0f,.005f*cos(phase*.9f))
            surface.setBaseColor(Color4(.44f,.67f,.78f,.117f+.068f*sin(phase)))
        }
    }
    private val quays=List(2){Quay(it)}
    // Each flower sends a string of small lamps out from under the arch.
    // Travel stays along the banks, outside the path used to steer the boat.
    private val lampAura=wash(1f,.36f,.061f,.57f)
    private val lampWash=wash(1f,.32f,.057f,.32f)
    private inner class RiverLamp(val index:Int){
        private val anchor=lake.child()
        private val lantern=anchor.model(fishMeshes.getValue("float").first(),silk)
        private val flame=anchor.model(soft,lampAura).turn(x=90f)
        private val pool=anchor.model(soft,lampWash)
        private val trail=Crest(anchor,"lanternglint")
        private var on=true
        fun drift(r:CanalRun){
            val start=r.litAt[index%3]
            val t=r.time
            val delay=index/3*1.22f
            val age=t-start-delay
            val lit=start>=0f && age>0f
            if(on!=lit){anchor.enabled=lit;on=lit}
            if(!lit)return
            val phase=age/(19f+2.1f*(index%4))
            val p=phase%1f
            val a=t*1.24f+index*4.97f
            val side=if(index%2==0)-1f else 1f
            val x=side*(.045f+p*(.89f+.083f*sin(index*5f)))+.058f*sin(a*.21f+4*p)
            val z=-1.65f+1.24f*p+.043f*cos(a*.29f)
            val k=.001f+(.76f+.14f*sin(index*12.2f)+p*.38f)*smooth(p*10f)*smooth((1f-p)*7f)
            anchor.at(x,PondOptics.RIVER+.002f,z).size(k)
            lantern.at(0f,.002f*sin(a),0f).turn(3.2f*cos(a),index*67f+t*4,4.4f*sin(a))
            val pulse=1f+.065f*sin(5*a)+.054f*cos(a*3.4f)
            flame.at(0f,.028f,.022f).size(.094f*pulse)
            pool.at(0f,.0003f,.093f).size(.054f,1f,.23f*pulse)
            trail.plane.at(.003f*cos(a),.0007f,0f).size(.68f,1f,(.94f-z)*.87f*pulse)
            trail.light(.53f+.22f*sin(2*a),true)
        }
    }
    private val procession=List(12){RiverLamp(it)}
    private val skiffMirror=Crest(canal,"mirror")
    private val beadMirror=Crest(canal,"lanternglint")
    private val caustic=canal.model(soft,wash(1f,.52f,.093f,.26f))
    private fun reflectedLights(r:CanalRun){
        val t=r.time
        val hull=PondOptics.reflectionFraction(.018f)
        skiffMirror.plane.at(r.boatX*(1-hull),-.1991f,r.boatZ+(.94f-r.boatZ)*hull-.034f)
            .size(1.3f+.52f*abs(cos(r.facing)),1f,1f+.12f*sin(4*t))
        skiffMirror.material.setBaseColor(Color4(.12f,.046f,.016f,.48f))
        val py=if(r.act==Act.MOON)-.158f+(r.y+.158f)*1.50f else r.y
        val h=PondOptics.reflectionFraction(py+.201f)
        val x=r.x*(1-h)
        val z=r.z+(.94f-r.z)*h
        val strength=if(r.act==Act.RETURN)0f else (1f-.84f*h)
        beadMirror.plane.at(x+.004f*cos(3*t),-.197f,z-.046f).size(.74f-.30f*h,1f,.82f+.11f*sin(4*t))
        beadMirror.light(strength*(.72f+.19f*cos(6*t)),true)
        caustic.at(x,-.198f,z).size(.001f+.048f*strength,1f,.001f+.115f*strength)
    }
    private val moonlight=List(3){Crest(lake,"silver")}
    private val wakes=List(2){Crest(canal,"wake")}
    private fun surface(r:CanalRun){
        val t=r.time
        evening(t)
        crossingWind(r)
        procession.forEach{it.drift(r)}
        quays.forEach{it.drift(t)}
        if(r.act>=Act.BOAT)reflectedLights(r) else {
            skiffMirror.light(0f)
            beadMirror.light(0f)
            caustic.at(0f,-8f,0f)
        }
        moonlight.forEachIndexed{i,g->
            val phase=t*(1.7f+i*.24f)+i*2.1f
            val s=.95f+.053f*sin(phase*.63f)
            g.plane.at(.024f*sin(phase*.69f),-.2004f+i*.00022f,.028f*cos(phase*.8f))
                .size(s,1f,1.04f+.044f*cos(phase))
            g.light(.063f+.050f*sin(phase))
        }
        if(r.act<Act.BOAT)return
        val wake=RiverMotion.wake(r.speedX,r.speedZ)
        wakes.forEachIndexed{i,g->
            val phase=(t*1.82f+i*.5f)%1f
            g.plane.at(r.boatX,-.198f,r.boatZ).turn(y=r.facing*57.29578f)
                .size(.69f+.62f*phase,1f,.76f+phase*.86f)
            g.light(wake*.62f*sin(phase*PI.toFloat()))
        }
    }

    private inner class Flower{
        val base=canal.child()
        val shade=base.model(soft,dark).at(0f,-.001f,0f).size(.096f,1f,.083f)
        val pads=List(3){base.model(fishMeshes.getValue("pad").first(),silk)}
        val head=base.child()
        val petals=List(21){i->
            val layer=i/7
            val socket=head.child().turn(y=i*360f/7+layer*26f)
            socket.model(fishMeshes.getValue("lotus$layer").first(),silk).size(.97f+.055f*sin(7f*i))
        }
        val calyx=head.model(fishMeshes.getValue("calyx").first(),silk)
        val pollen=head.model(fishMeshes.getValue("pollen").first(),silk)
        val seed=head.model(sphere,lamp)
        val glow=head.model(soft,candle).turn(x=90f).at(0f,.033f,.016f)
        val reflected=base.model(soft,candle).at(0f,.0006f,.05f)
        val glints=Crest(base,"lanternglint")
        val wave=Crest(base)
        fun draw(run:CanalRun,i:Int){
            val place=CanalRun.pools[i]
            val since=run.time-run.litAt[i]
            val lit=run.litAt[i]>=0
            val k=if(lit)smooth(since/.94f)else 0f
            val dist=hypot(place.x-run.boatX,place.z-run.boatZ)
            val approach=smooth(1f-dist/.245f)
            val drift=RiverMotion.drift(dist,k,i==1)
            val t=run.time+i*2.1f
            val breath=.5f+.5f*sin(t*2.7f)
            val spark=(1f-k)*(.017f+.008f*breath+.031f*approach)
            val spread=if(lit)smooth(since/1.33f) else 0f
            val radius=if(lit).064f+.154f*spread else .062f+.009f*breath+.012f*approach
            wave.plane.at(0f,.0014f,0f).turn(y=13*t).size(radius,1f,radius*.96f)
            wave.light(if(lit).88f*(1f-spread) else .17f+.35f*approach,lit)
            base.at(place.x+drift*(if(i==0)-1 else 1),-.197f,place.z+drift*(.68f-.42f*k))
            head.at(0f,.004f+.002f*sin(2.4f*t),0f).turn(3f*sin(t*2f),i*74f,2f*cos(1.7f*t)+5f*approach)
            pads.forEachIndexed{j,p->
                val a=j*2.28f+i*1.7f+.046f*sin(t+j)
                val d=if(j==0).014f else .060f
                p.at(d*cos(a),.0004f*j+.0006f*cos(t*2f+j),d*sin(a))
                    .turn(y=-a*57.29578f+33f).size(1.15f-j*.20f)
            }
            val order=if(run.act==Act.DONE)run.melody.indexOf(i) else -1
            val echoTime=run.seal.age-.48f-order*.42f
            val answer=if(order>=0 && echoTime in 0f..1f)sin(PI.toFloat()*sqrt(echoTime)) else 0f
            glow.size(spark+k*(.089f+.007f*sin(t*5))+.102f*answer)
            if(answer>0f){
                wave.plane.size(.074f+.19f*echoTime,1f,.074f+.19f*echoTime)
                wave.light(.98f*answer,true)
            }
            reflected.size(spark+.055f*k,1f,2f*spark+(.15f+.02f*cos(t*4))*k)
            glints.plane.at(.005f*sin(t*2),.002f,.009f).size(.81f+.11f*cos(3*t),1f,.92f+.12f*sin(4*t))
            glints.light((.16f+.55f*k)*(.84f+.16f*cos(6*t)),true)
            seed.at(0f,.019f+.014f*k,0f).size(.16f+.35f*k,.23f+.52f*k,.16f+.35f*k)
            petals.forEachIndexed{j,p->
                val angle=RiverMotion.petalAngle(j,if(lit)since else -1f,approach)
                p.turn(z=angle+1.7f*sin(t*1.8f+j))
            }
        }
    }
    private val flowers=List(3){Flower()}

    private fun part(parent:Entity,key:String,mat:Material=enamel):Entity{
        val p=parent.child()
        parts.getValue(key).forEach{p.model(it,mat)}
        return p
    }
    private val paperLamp=textured("studio.jpg")
    private val tableLamp=UnlitMaterial.create(BlendingMode.TRANSPARENT).apply{
        setCullingMode(MaterialCullingMode.NONE)
        setApplyToneMapping(false)
        setBaseColorTexture(TextureResource("studio.jpg"))
    }
    private val curtainL:Entity
    private val curtainR:Entity
    private val desk:Entity

    private fun backdrop(parent:Entity,file:String,river:Boolean,section:Int=0):Entity{
        // Bend the rear cloth around the gaze. At the canal bank turn the UV grid
        // toward the viewer, giving the skiff a real horizontal water surface.
        val vertices=ArrayList<Vector3>();val uv=ArrayList<Vector2>();val faces=ArrayList<Int>()
        val cols=80; val rows=42
        for(j in 0..rows){
            val edge=if(river).44f else .69f
            val v=if(j<18)j/18f*edge else edge+(j-18)/24f*(1f-edge)
            val w=((v-edge)/(1f-edge)).coerceAtLeast(0f)
            val back=if(river)2.75f else 2.44f
            val distance=back/(1f+(if(river)7.35f else 6.32f)*w)
            val floor=if(river) StageSeat.WATER_Y else StageSeat.DESK_Y
            // Match the aspect of the painted moon. Only the outer border
            // stretches to fill the peripheral view when the player turns.
            val elevation=when {
                !river -> max(0f,1f-v/edge)*.893f
                else -> PondOptics.skyline(v)
            }
            val height=floor+back*elevation
            for(i in 0..cols){
                val u=i.toFloat()/cols
                val rim=max(0f,(abs(u-.5f)-.435f)/.065f)
                val a=(u-.5f)*(if(river)1.68f else 1.53f)+sign(u-.5f)*.52f*rim*rim
                vertices.add(Vector3(distance*sin(a),height,StageSeat.DISTANCE-distance*cos(a)))
                uv.add(Vector2(u,1f-v))
                if(i<cols&&j<rows){
                    val n=j*(cols+1)+i
                    if(section==0 || section==1&&j<18&&i<40 ||
                        section==2&&j<18&&i>=40 || section==3&&j>=18)
                        faces.addAll(listOf(n,n+cols+1,n+1,n+1,n+cols+1,n+cols+2))
                }
            }
        }
        return parent.model(MeshResource.createWithMeshModel(MeshModel(vertices,faces,uv0=uv),name="$file-$section"),if(river)textured(file) else if(section==3)tableLamp else paperLamp)
    }
    init{
        // A small lunar reflection stays inside the bowl as the tea spills over.
        val disk=ArrayList<Vector3>()
        val tex=ArrayList<Vector2>()
        val idx=ArrayList<Int>()
        for(i in -1..64){
            val u=if(i<0)0f else cos(i*PI.toFloat()/32)
            val v=if(i<0)0f else sin(i*PI.toFloat()/32)
            disk.add(Vector3(u,v,0f));tex.add(Vector2(.5f+.034f*u,.951f+.047f*v))
            if(i>0)idx.addAll(listOf(0,i,i+1))
        }
        portal.model(MeshResource.createWithMeshModel(MeshModel(disk,idx,uv0=tex),name="portal"),textured("canal.jpg"))
        cupShadow.model(soft,dark).at(.232f,-.2065f,0f).size(.066f,1f,.064f)
        cupShadow.model(soft,dark).at(.23f,-.207f,.004f).size(.142f,1f,.116f)
        part(dragon,"body")
        curtainL=backdrop(room,"studio.jpg",false,1)
        curtainR=backdrop(room,"studio.jpg",false,2)
        desk=backdrop(room,"studio.jpg",false,3)
        pearl.setName("canal-pearl")
        pearl.components.set(CollisionComponent(collisionShape=listOf(ShapeResource.createSphere(.052f)),physicsMaterial=PhysicsMaterialResource()))
        pearl.components.set(InteractableComponent())
        pearl.components.set(HoverEffectComponent())
        draw(CanalRun())
    }
    fun attach(panel:Entity){
        panel.at(.248f,.30f,-.85f).size(1.17f)
        root.addChild(panel)
    }
    private var last:Act?=null
    private var angle=0f
    private var exposure=-1f
    private var floorLight=-1f
    fun draw(r:CanalRun){
        val t=r.time;val age=r.age
        val afloat=r.act>=Act.BOAT
        val crossing=r.act==Act.CROSS
        angle+=(r.angle-angle)*.10f
        space.turn(y=angle)
        if(last!=r.act){
            last=r.act
            if(r.act==Act.BOAT)presentDragon(-1f,r)
            if(crossing || r.act==Act.BOAT){
                keel.at(0f,-8f,0f)
                wakes.forEach{it.light(0f)}
                target.at(0f,-8f,0f)
                reflection.light(0f)
                skyLamps.forEach{it.at(0f,-8f,0f)}
                flowers.forEach{it.base.size(if(crossing).001f else 1f)}
                if(!crossing)lake.at(0f,0f,0f)
            }
            room.enabled = !afloat
            canal.enabled = afloat || crossing
            finale.enabled = !afloat || r.act>=Act.RETURN
            stageRig.enabled=!afloat
            moonRig.enabled=afloat
            if(r.act==Act.LURE)fish.forEach{it.contact.reset();it.stroke.reset()}
            school.enabled = r.act>=Act.LURE
            room.at(0f,if(afloat)-10f else 0f,0f)
            canal.at(0f,if(afloat || crossing)0f else -10f,0f)
        }
        if(afloat || crossing)surface(r)
        val flying=r.act==Act.RETURN
        val py=if(r.act==Act.MOON)-.158f+(r.y+.158f)*1.50f else r.y
        if(flying && age<.52f){
            val k=smooth(age/.52f)
            val h=-.158f+(r.y+.158f)*1.50f
            pearl.at(r.x+(.096f-r.x)*k,h+(moonHeight-h)*k,.03f-1.795f*k)
                .size(.002f+1.77f*(1f-k))
        }else if(flying){
            val u=smooth((age-5.24f)/.76f)
            pearl.at(.174f-.054f*u,if(u<=0f)-7f else .242f-.230f*u+.024f*sin(u*PI.toFloat()),.032f+.043f*u)
                .size(.08f+1.22f*u)
        }else{
            pearl.at(r.x,py,r.z)
            pearl.size(when{
                r.act==Act.MOON -> 1.77f
                r.act==Act.LURE && r.bite -> 1.62f+.16f*sin(t*12f)
                r.act>=Act.LURE -> 1.05f
                else -> 1f
            })
        }
        // Keep the amber reflection above the moving pearl during the prologue.
        // Offset the emitter towards the viewer to avoid a hot spot in the eye.
        if(!afloat)pearlBounce.at(r.x,r.y,r.z+.082f)
        else pearlBounce.at(r.x-.105f,py+.116f,r.z+.153f)
        filigree.turn(t*26f,t*19f)
        halo.turn(-t*17f,t*31f)
        val detail=if(r.act>=Act.LURE).001f else 1f
        filigree.size(.63f*detail)
        halo.size((.76f+.17f*r.grip+.23f*r.tension)*detail)
        shine.size((if(r.act>=Act.LURE).044f else .061f)+.022f*r.grip+.019f*r.tension)
        if(!afloat){
            glint.at(r.x,-.205f,r.z).size(.13f+.24f*r.y)
            val blackout=if(r.beat.alive) smooth(r.beat.bloom/.26f)*
                (1f-.63f*smooth((r.beat.bloom-1.68f)/1.1f)) else 0f
            if(exposure!=blackout){
                exposure=blackout
                paperLamp.setBaseColor(Color4(.87f-.787f*blackout,.84f-.672f*blackout,.86f-.444f*blackout,1f))
            }
            scatter(r)
            if(perform(r)){
                dragon.at(0f,-9f,0f)
            }else{
                val interest=(1-hypot(r.x+.065f,r.y-.033f)/.235f).coerceIn(0f,1f)
                dragon.at(-.217f,.049f+.004f*sin(t*2.4f),-.04f).size(.78f).turn(y=-6f)
                val tilt=atan2(r.y-.043f,max(.08f,r.x+.22f))*37f
                head.at(interest*.025f,interest*.014f,0f).turn(4f,-16f+8f*interest,tilt+3f*sin(t*2))
                jaw.turn(z=-3f-14f*interest-3f*sin(3*t))
                eyes.size(1f,if(t%3.8f<.15f).09f else 1f,1f)
                paw.turn(z=9f+27f*interest+7f*sin(t*2.7f))
            }
            val strike=when(r.act){
                Act.POUNCE->smooth(age/.5f)
                Act.STOLEN->1-smooth(age/.6f)
                Act.TEASE->1-smooth(r.beat.sinceMiss/.48f)
                else->0f
            }
            val retreat=if(r.act==Act.TEA)smooth(age/.72f) else if(crossing && r.misses>0).17f+.83f*smooth(age/.6f) else if(crossing)1f else if(r.beat.alive && r.act==Act.TEASE).17f*smooth(r.beat.bloom) else 0f
            val sx=if(r.act==Act.STOLEN)1.61f*r.x-.405f else -.41f+.079f*cos(t)
            val sy=if(r.act==Act.STOLEN)1.61f*r.y+.148f else .588f-.438f*strike
            shadow.at(sx-retreat*2.5f,sy,-.60f).size(2.39f,2.39f,.049f).turn(z=-16f)
            iris.size(.67f,if(t%4f<.14f).03f else .26f+.19f*strike,.7f)
            shadow.turn(z=-16f+3f*sin(2f*t)-8f*strike)
            bite.turn(z=-9f-20f*r.tension-17f*strike)
            val tide=TeaTide(if(crossing)age else 0f)
            // Draw the cloth towards the proscenium as it gathers. Otherwise
            // the edges pass behind the curved canal panorama mid-pull.
            val shift=1.71f*tide.reveal
            val fold=1f-.72f*tide.reveal
            curtainL.at(-shift,0f,.63f*tide.reveal).size(fold,1f,1f)
            curtainR.at(shift,0f,.63f*tide.reveal).size(fold,1f,1f)
            if(floorLight!=tide.flood){
                floorLight=tide.flood
                tableLamp.setBaseColor(Color4(.87f-.79f*tide.flood,.84f-.49f*tide.flood,
                    .86f-.24f*tide.flood,1f-tide.flood))
            }
            desk.at(0f,if(tide.flood>=1f)-8f else 0f,0f)
            lake.at(0f,tide.washY,0f)
            val cupY=-.135f-.116f*tide.sink
            cup.at(.232f,cupY,0f).size(1f-.83f*tide.sink)
            steepTea(r,1f-tide.spill)
            cupShadow.at(0f,-.20f*tide.sink,0f)
            roomShadow.at(0f,if(crossing)-.22f*smooth(age/.58f) else 0f,0f)
            val radius=.082f*tide.moon*(1-tide.sink)
            portal.at(.232f,if(crossing)cupY+.009f else -8f,0f)
                .turn(x=90f).size(max(.0001f,radius))
            overFlow.at(0f,if(crossing)0f else -8f,0f)
            moonGlow.at(.232f,cupY+.012f,0f).size(.001f+radius*1.74f)
            if(crossing){
                pearl.size(tide.pearlScale)
                wavelets.forEachIndexed{i,e->
                    val u=(age-.31f-i*.266f)/1.74f
                    val ringRadius=.018f+.079f*smooth(u/.16f)+.81f*smooth((u-.15f)/.85f)
                    val opacity=(1f-smooth((u-.28f)/.68f))*.94f
                    rippleMaterials[i].setBaseColor(if(i==0)Color4(1f,.73f,.28f,opacity)
                        else Color4(.47f,.86f,1f,opacity))
                    val h=-.124f-.079f*smooth((u-.13f)/.09f)+.009f*tide.flood
                    e.at(.232f,if(u in 0f..1f)h else -8f,0f)
                        .turn(y=i*83f+age*6f).size(ringRadius,1f,ringRadius*.97f)
                }
                boat.at(tide.x,tide.y+.002f*sin(t*2.7f),tide.z).size(max(.0001f,tide.size))
                    .turn(2f*sin(t*3),tide.heading,1.5f*sin(t*2))
                flowers.forEachIndexed{i,f->f.draw(r,i);f.base.size(max(.0001f,tide.lilies))}
                keel.at(tide.x,tide.y-.011f,tide.z).turn(y=tide.heading)
                    .size(.001f+.154f*tide.sail,1f,.001f+.066f*tide.sail)
            }
        }else{
            val bow=r.facing*(180f/PI.toFloat())
            boat.at(r.boatX,-.188f+.002f*sin(t*2.7f),r.boatZ).size(.59f).turn(2f*sin(t*3),bow,1.5f*sin(t*2))
            keel.at(r.boatX,-.199f,r.boatZ).turn(y=bow).size(.155f,1f,.067f)
            flowers.forEachIndexed{i,f->f.draw(r,i)}
            target.at(2.72f*sin(moonAngle),if(r.act==Act.MOON)moonHeight-.015f else -9f,
                StageSeat.DISTANCE-2.72f*cos(moonAngle)).size(3.94f+.22f*sin(3*t))
            reflection.plane.at(0f,-.195f,.03f).size(.076f+.017f*sin(4*t))
            reflection.light(if(r.act==Act.MOON).83f else 0f,true)
            dragon.at(0f,-8f,0f)
            val elapsed=if(r.act>=Act.RETURN)r.flightTime else -1f
            if(elapsed>=0f)presentDragon(elapsed,r)
            if(r.act>=Act.LURE)fishLight(r)
            skyLamps.forEachIndexed{i,e->
                val u=elapsed-(i*7%31)*.084f
                e.at(.98f*sin(i*47.2f)+.03f*sin(t+i),if(u<0)-6f else -.15f+(u*(.093f+.009f*(i%7)))%1.4f,
                    -.3f-(i%5)*.21f).turn(y=t*22f+i*39,z=5f*cos(t+i))
            }
        }
    }
}
