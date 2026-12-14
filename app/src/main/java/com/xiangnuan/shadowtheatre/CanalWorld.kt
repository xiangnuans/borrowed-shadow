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
            val mesh=MeshResource.createWithMeshModel(MeshModel(verts,triangles,uv0=uv),name="canal-$key-$i")
            pieces.getOrPut(key){mutableListOf()}.add(mesh)
        }
    }
    return pieces
}

internal class CanalWorld(context:Context){
    val root=Entity()
    private val space=root.child().at(0f,1.59f,-.94f)
    private val room=space.child()
    private val canal=space.child()
    private val parts=readParts(context)
    private val enamel=textured("canal-pigment.png")
    private val lamp=flatFinish(0xffdf7c)
    private val gold=flatFinish(0xb57733)
    private val amber=flatFinish(0xffac47)
    private val blue=flatFinish(0x85bdc4)
    private val ink=flatFinish(0x25120b)
    private val bud=textured("canal-pigment.png",0xe7a6b2)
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
        setBaseColorTexture(TextureResource("canal-soft.png"))
        setBaseColor(Color4(r,g,b,a))
    }
    private val dark=wash(.013f,.004f,.002f,.77f)
    private val candle=wash(1f,.40f,.038f,.39f)
    private val finale=canal.child()
    private val guest=finale.child().turn(y=-27f)

    // The river scenery has baked colour. Only the skinned PBR actor receives these lights.
    init {
        fun light(color:Int,lux:Float,tilt:Float,yaw:Float){
            finale.child().turn(tilt,yaw).components.set(DirectionalLightComponent(pigment(color),lux,false))
        }
        light(0xffdfb9, 910f, -36f, 28f)
        light(0xaedffa, 440f, -19f, -54f)
        light(0xffbb74, 960f, -35f, 149f)
        finale.child().at(.19f,-.09f,.21f).components.set(PointLightComponent(pigment(0xffaf60),64f,.64f))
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

    private fun presentDragon(elapsed:Float,r:CanalRun){
        if (elapsed<0f){
            guest.at(0f,-9f,0f)
            motion?.let{it.stop(); it.close()}
            motion=null
            loggedPose=-1
            return
        }
        if (rig==null || (motion==null && rig.getAnimationResources().isEmpty())) {
            val k=smooth(elapsed/3f)
            dragon.at(.08f*k,.11f+.08f*k,-1f+k).size(.08f+.92f*k)
            head.turn(z=7f*sin(elapsed*3f))
            return
        }
        val controller=motion?:run{
            val actor=checkNotNull(rig)
            val clips=actor.getAnimationResources()
            Log.i("Yuxie","clips="+clips.size+" skins="+actor.findSkinnedMeshEntity(true).size)
            actor.playAnimation(clips.first()).also{
                it.pause()
                Log.i("Yuxie","duration="+it.getDuration())
                motion=it
            }
        }
        val pose=FlightPose.at(elapsed)
        controller.setTime(controller.getDuration()*pose.phase)
        val bend=r.gaze*68f
        val swivel=-27f-r.facingPearl*72f
        guest.at(pose.x-r.facingPearl*.23f,pose.y+r.gaze*.12f,pose.z)
            .turn(y=swivel,z=bend).size(pose.scale)
        if(elapsed.toInt()!=loggedPose && elapsed<9f){
            loggedPose=elapsed.toInt()
            Log.i("Yuxie","tick=$loggedPose time="+controller.getTime())
        }
    }

    private val fishMeshes=readParts(context,"koi.dat")
    private val silk=textured("koi-silk.png")
    private val school=canal.child()
    private inner class Carp(val i:Int){
        val spine=school.child()
        val arch=spine.child()
        val flank=arch.model(fishMeshes.getValue("brocade").first(),silk)
        val veil=arch.model(fishMeshes.getValue("veil").first(),silk).at(-.039f,0f,0f)
        val aura=school.model(soft,candle).turn(x=90f)
        val shine=school.model(soft,candle)
        private var visible=true
        fun swim(r:CanalRun){
            val pose=CarpFlight.at(r,i)
            if(visible!=(pose!=null)){
                visible=pose!=null
                spine.enabled=visible; aura.enabled=visible; shine.enabled=visible
            }
            if(pose==null)return
            val flick=r.time*(if(r.startled>0f)25f else 11f)+i*1.7f
            spine.at(pose.x,pose.y,pose.z).turn(y=pose.yaw+5f*sin(flick)).size(max(.001f,pose.size))
            arch.turn(x=9f*sin(flick*.48f),z=pose.pitch)
            veil.turn(y=29f*sin(flick-.76f),z=5f*sin(flick*.8f))
            aura.at(pose.x,pose.y,pose.z-.022f).size(.069f*pose.size)
            val h=max(0f,.064f-(pose.y+.19f)*.13f)*pose.size
            shine.at(pose.x,-.193f,pose.z).turn(y=pose.yaw).size(.001f+1.58f*h,1f,.001f+h*.64f)
        }
    }
    private val fish=List(CarpFlight.COUNT){Carp(it)}
    private val ripples=List(3){school.model(ring,if(it==1)blue else lamp)}
    private val spray=List(21){school.model(sphere,if(it%3==0)blue else lamp)}
    private val lureLight=school.model(soft,candle)
    private fun fishLight(r:CanalRun){
        fish.forEach{it.swim(r)}
        val wet=r.act==Act.LURE && (r.dipped || r.startled>0f)
        val rising=r.act==Act.LEAP
        val px=if(rising)r.leapX else r.x
        val pz=if(rising)r.leapZ else r.z
        val power=if(wet || rising)1f else .42f
        lureLight.at(px,-.192f,pz).size(power*.114f,1f,power*.153f)
        ripples.forEachIndexed{i,e->
            val phase=(r.time*.79f+i/3f)%1f
            val scale=(.46f+phase*3.03f)*power
            e.at(px,if(phase>.91f || r.act==Act.DONE)-8f else -.191f,pz)
                .size(scale,.64f,scale)
        }
        spray.forEachIndexed{i,e->
            val t=r.leapTime-(i%7)*.175f
            if(!rising || t !in 0f..1.02f){
                e.at(0f,-8f,0f)
            }else{
                val a=i*2.39996f
                val dy=(.65f+.21f*sin(a*9f))*t-1.03f*t*t
                val size=if(dy<0f).001f else (.23f+.095f*cos(a))*(1-t)
                e.at(px+.224f*t*cos(a),-.178f+dy,pz+.16f*t*sin(a))
                    .size(size,size*1.8f,size)
            }
        }
    }

    private val dragon=space.child()
    private val head=part(dragon,"head")
    private val jaw=part(head,"jaw").at(.042f,-.013f,0f)
    private val eyes=part(head,"eyes").at(.075f,.017f,0f)
    private val paw=part(dragon,"paw").at(-.031f,-.115f,-.045f)
    private val shadow=part(room,"head",ink)
    private val bite=part(shadow,"jaw",ink).at(.042f,-.013f,0f)
    private val pearl=space.model(sphere,lamp)
    private val shine=pearl.model(soft,candle).turn(x=90f).size(.063f)
    private val glint=room.model(soft,candle)
    private val filigree=pearl.model(ring,gold).size(.63f)
    private val halo=pearl.model(ring,amber).size(.76f)
    private val cup=part(room,"cup").at(.232f,-.135f,0f).size(.62f)
    private val impact=room.model(ring,lamp)
    private val reed=flatFinish(0x1e382b)
    private val porcelainBlue=flatFinish(0x254667)
    private val portal=room.child()
    private val reflection=canal.model(ring,lamp)
    private val iris=shadow.model(sphere,amber).at(.074f,.016f,.096f).size(.67f,.22f,.74f)
    private val tail=part(shadow,"body",ink).turn(z=-27f)
    private val boat=part(canal,"boat")
    private val keel=canal.model(soft,dark)
    private val wakes=List(4){canal.model(ring,blue)}
    private val target=canal.model(ring,lamp).turn(x=90f)
    private val skyLamps=List(30){i->
        canal.model(fishMeshes.getValue("sky").first(),silk).size(.87f+(i%5)*.085f)
    }
    private inner class Flower{
        val base=canal.child()
        val leaves=part(base,"leaf",reed)
        val petals=List(16){i->
            val socket=base.child().turn(y=i*45f+if(i>=8)22.5f else 0f)
            socket.model(parts.getValue("petal").first(),bud).size(if(i<8).89f else .66f)
        }
        val seed=base.model(sphere,lamp)
        val glow=base.model(soft,candle).turn(x=90f).at(0f,.03f,.009f)
        val reflected=base.model(soft,candle).at(0f,-.004f,.045f)
        var bright=false
        fun draw(run:CanalRun,i:Int){
            val place=CanalRun.pools[i]
            val since=run.time-run.litAt[i]
            val lit=run.litAt[i]>=0
            val k=if(lit)smooth(since/.72f)else 0f
            val vx=place.x-run.boatX;val vz=place.z-run.boatZ
            val dist=hypot(vx,vz)
            val drift=.075f*(1-dist/.19f).coerceAtLeast(0f)
            base.at(place.x+drift*(if(i==0)-1 else 1),-.19f+.003f*sin(run.time*2.7f+i),place.z+drift*.41f)
            if(lit!=bright){
                bright=lit
                petals.forEach{e->e.components.set(ModelComponent(parts.getValue("petal").first(),if(lit)enamel else bud))}
            }
            glow.size(.001f+k*(.074f+.005f*sin(run.time*7+i)))
            reflected.size(.001f+.053f*k,1f,.001f+(.15f+.02f*cos(run.time*4+i))*k)
            seed.at(0f,.027f,0f).size(.12f+.45f*k,.22f+.77f*k,.12f+.45f*k)
            petals.forEachIndexed{j,p->p.turn(z=42f-(if(j<8)54f else 30f)*k+1.8f*sin(run.time*2+j))}
        }
    }
    private val flowers=List(3){Flower()}

    private fun part(parent:Entity,key:String,mat:Material=enamel):Entity{
        val p=parent.child()
        parts.getValue(key).forEach{p.model(it,mat)}
        return p
    }
    private val cloth:Entity
    private fun backdrop(parent:Entity,file:String,river:Boolean):Entity{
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
            val floor=if(river)-.201f else -.209f
            // Match the aspect of the painted moon. Only the outer border
            // stretches to fill the peripheral view when the player turns.
            val elevation=when {
                !river -> max(0f,1f-v/edge)*.893f
                j==0 -> .879f
                v<.125f -> .642f-.923f*(v-.048f)
                else -> max(0f,.571f*(edge-v)/(edge-.125f))
            }
            val height=floor+back*elevation
            for(i in 0..cols){
                val u=i.toFloat()/cols
                val rim=max(0f,(abs(u-.5f)-.435f)/.065f)
                val a=(u-.5f)*(if(river)1.68f else 1.53f)+sign(u-.5f)*.52f*rim*rim
                vertices.add(Vector3(distance*sin(a),height,.94f-distance*cos(a)))
                uv.add(Vector2(u,1f-v))
                if(i<cols&&j<rows){
                    val n=j*(cols+1)+i
                    faces.addAll(listOf(n,n+cols+1,n+1,n+1,n+cols+1,n+cols+2))
                }
            }
        }
        return parent.model(MeshResource.createWithMeshModel(MeshModel(vertices,faces,uv0=uv),name=file),textured(file))
    }
    init{
        // A small physical lens above the cup, expanding from the surface.
        val disk=ArrayList<Vector3>()
        val tex=ArrayList<Vector2>()
        val idx=ArrayList<Int>()
        for(i in -1..64){
            val u=if(i<0)0f else cos(i*PI.toFloat()/32)
            val v=if(i<0)0f else sin(i*PI.toFloat()/32)
            disk.add(Vector3(u,v,0f));tex.add(Vector2(.5f+.28f*u,.5f+.5f*v))
            if(i>0)idx.addAll(listOf(0,i,i+1))
        }
        portal.model(MeshResource.createWithMeshModel(MeshModel(disk,idx,uv0=tex),name="portal"),textured("canal.jpg"))
        listOf(-.037f,-.041f,-.099f).forEachIndexed{i,y->
            cup.model(ring,porcelainBlue).size(if(i<2)3.74f else 2.51f,.33f,if(i<2)3.74f else 2.51f).at(0f,y,0f)
        }
        room.model(soft,dark).at(.23f,-.207f,.004f).size(.142f,1f,.116f)
        room.model(soft,dark).at(-.335f,-.207f,.009f).size(.315f,1f,.173f)
        room.model(soft,dark).at(-.222f,-.206f,.063f).size(.092f,1f,.061f)
        part(dragon,"body")
        cloth=backdrop(room,"studio.jpg",false)
        backdrop(canal,"canal.jpg",true)
        pearl.setName("canal-pearl")
        pearl.components.set(CollisionComponent(collisionShape=listOf(ShapeResource.createSphere(.043f)),physicsMaterial=PhysicsMaterialResource()))
        pearl.components.set(InteractableComponent())
        pearl.components.set(HoverEffectComponent())
        draw(CanalRun())
    }
    fun attach(panel:Entity){
        panel.at(.248f,1.942f,-.85f).size(1.17f)
        root.addChild(panel)
    }
    private var last:Act?=null
    private var angle=0f
    fun draw(r:CanalRun){
        val t=r.time;val age=r.age
        val afloat=r.act>=Act.BOAT
        val crossing=r.act==Act.CROSS
        angle+=(r.angle-angle)*.10f
        space.turn(y=angle)
        if(last!=r.act){
            last=r.act
            if(!afloat)presentDragon(-1f,r)
            room.enabled = !afloat
            canal.enabled = afloat
            finale.enabled = r.act>=Act.RETURN
            school.enabled = r.act>=Act.LURE
            room.at(0f,if(afloat)-10f else 0f,0f)
            canal.at(0f,if(afloat)0f else -10f,0f)
        }
        val flying=r.act==Act.RETURN
        val py=if(r.act==Act.MOON)-.158f+(r.y+.158f)*1.50f else r.y
        if(flying){
            val u=smooth((age-5.24f)/.76f)
            pearl.at(.285f-.165f*u,if(u<=0f)-7f else .123f-.111f*u+.058f*sin(u*PI.toFloat()),.032f+.043f*u)
                .size(.08f+1.22f*u)
        }else{
            pearl.at(r.x,py,r.z)
            pearl.size(when{
                r.act==Act.MOON -> 1.77f
                r.act==Act.LURE && r.bite -> 1.62f+.16f*sin(t*12f)
                r.act>=Act.LURE -> 1.30f
                else -> 1f
            })
        }
        filigree.turn(t*49f,t*32f)
        halo.turn(-t*29f,t*53f)
        if(!afloat){
            glint.at(r.x,-.205f,r.z).size(.13f+.24f*r.y)
            val interest=(1-hypot(r.x+.065f,r.y-.033f)/.235f).coerceIn(0f,1f)
            dragon.at(-.217f,.049f+.004f*sin(t*2.4f),-.04f).size(.78f).turn(y=-6f)
            val tilt=atan2(r.y-.043f,max(.08f,r.x+.22f))*37f
            head.at(interest*.025f,interest*.014f,0f).turn(4f,-16f+8f*interest,tilt+3f*sin(t*2))
            jaw.turn(z=-3f-14f*interest-3f*sin(3*t))
            eyes.size(1f,if(t%3.8f<.15f).09f else 1f,1f)
            paw.turn(z=9f+27f*interest+7f*sin(t*2.7f))
            val strike=when(r.act){
                Act.POUNCE->smooth(age/.5f)
                Act.STOLEN->1-smooth(age/.6f)
                else->0f
            }
            val retreat=if(r.act==Act.TEA)smooth(age/.72f) else if(crossing)1f else 0f
            val sx=if(r.act==Act.STOLEN)1.61f*r.x-.405f else -.41f+.079f*cos(t)
            val sy=if(r.act==Act.STOLEN)1.61f*r.y+.148f else .48f-.33f*strike
            shadow.at(sx-retreat*2.5f,sy,-.60f).size(2.39f,2.39f,.049f).turn(z=-16f)
            iris.size(.67f,if(t%4f<.14f).03f else .26f,.7f)
            bite.turn(z=-9f-20f*r.tension-17f*strike)
            val wave=if(crossing)smooth(age/1.6f)else 0f
            // Lower the tabletop behind the expanding lens so the lower
            // half stays circular as the player passes through it.
            cloth.at(0f,-.53f*smooth((wave-.22f)/.78f),0f)
            val cx=.232f*(1-wave);val cy=-.126f+.15f*wave
            val radius=.085f+wave*.79f
            impact.at(cx,cy,.025f+wave*.22f).turn(x=-90f*wave).size(radius/.036f)
            portal.at(cx,if(crossing)cy else -10f,.021f+wave*.22f).turn(x=90f*(1-wave)).size(radius*.985f)
            if(crossing)pearl.size(max(.02f,1f-wave*3))
        }else{
            val bow=r.facing*(180f/PI.toFloat())
            boat.at(r.boatX,-.188f+.002f*sin(t*2.7f),r.boatZ).size(.59f).turn(2f*sin(t*3),bow,1.5f*sin(t*2))
            keel.at(r.boatX,-.199f,r.boatZ).turn(y=bow).size(.155f,1f,.067f)
            flowers.forEachIndexed{i,f->f.draw(r,i)}
            wakes.forEachIndexed{i,e->
                val k=(t*.62f+i*.25f)%1
                e.at(r.boatX-r.speedX*k*.49f,-.196f,r.boatZ-r.speedZ*k*.49f).size(.51f+2.02f*k,1f,.42f+k)
            }
            target.at(.011f,if(r.act==Act.MOON).427f else -9f,.03f).size(1.23f+.11f*sin(5*t))
            reflection.at(0f,if(r.act==Act.MOON)-.19f else -9f,.03f).size(1.53f+.34f*sin(4*t))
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
