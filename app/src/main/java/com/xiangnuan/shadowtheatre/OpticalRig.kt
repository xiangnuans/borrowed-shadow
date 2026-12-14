package com.xiangnuan.shadowtheatre

import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal class OpticalRig {
    val root = Entity()
    private val wood = litFinish(0x523022, 0.52f)
    private val bronze = litFinish(0x95643a, 0.39f, 0.36f)
    private val brass = litFinish(0xe8af61, 0.27f, 0.38f)
    private val black = flatFinish(0x271c16)
    private val lampLight = flatFinish(0xffdf96)
    private val emboss = litFinish(0xe7bd77, 0.38f, 0.23f).apply { setEmissiveColor(pigment(0x3c280e)) }
    private val scaleGilt = litFinish(0xcfaa6e, 0.51f, 0.13f).apply { setEmissiveColor(pigment(0x241c10)) }
    private val antlerMetal = litFinish(0xc08e52, 0.44f, 0.30f)
    private val rearAntler = litFinish(0x98664a, 0.41f, 0.18f)
    private val frontAntler = litFinish(0xe5ad63, 0.32f, 0.26f)
    private val incisions = litFinish(0xbe8e58, 0.49f, 0.19f).apply { setEmissiveColor(pigment(0x2f1c0e)) }
    private val eyeAmber = flatFinish(0xba8d51)
    private val beamLight = flatFinish(0x9b794a)
    private val pearlLight = flatFinish(0xfabd57)
    private val hide = TextureResource("puppet-hide.jpg")
    private val blue = dyedHide(0x568c83)
    private val blueBorder = dyedHide(0x315a51)
    private val blueInlay = dyedHide(0x91ae72)
    private val red = dyedHide(0xaf5440)
    private val redBorder = dyedHide(0x71372b)
    private val redInlay = dyedHide(0xc77b50)
    private val lacquer = dyedHide(0x975438)
    private val oldVermilion = dyedHide(0xac6543)
    private val timber = MeshResource.createBox(Vector3(1f, 1f, 1f), 0.05f)
    private val pin = MeshResource.createCylinder(height = 0.006f, radius = 0.0045f)
    private val pupil = MeshResource.createSphere(0.00136f)
    private val tinySphere = MeshResource.createSphere(0.0023f)
    private val puppetPieces = LeatherCutout()
    private val sculpture = DragonSculpture()
    private val jadeRamp = TextureResource("jade.png")
    private val flameRamp = TextureResource("mane.png")
    private val hornRamp = TextureResource("horn.png")
    private fun enamel(texture:TextureResource,tint:Int=0xffffff) =
        flatFinish(tint).apply { setBaseColorTexture(texture) }
    private val copperHorn = enamel(hornRamp,0xcdb392)
    private val terracottaMane = enamel(flameRamp)
    private val grainEdge = enamel(flameRamp,0xffe3ad)
    private val carvedRidges = enamel(hornRamp)
    private val bone = sculptedFinish(0xbcb088, 0x2c2618, 0.58f)
    private val ochreBelly = enamel(hornRamp)
    private val palate = sculptedFinish(0x4d1918, 0x110505, 0.42f)
    private val iris = sculptedFinish(0xfc9727, 0xb94d0d, 0.29f)
    private val emitter = StagePoint(0f, 0f, StageOptics.LAMP_Z)
    private val bluePuppet = puppet(blue, blueBorder, blueInlay, facing = 1f)
    private val redPuppet = puppet(red, redBorder, redInlay, facing = -1f)

    private val blueRay = List(15) { part(root, tinySphere, beamLight) }
    private val redRay = List(15) { part(root, tinySphere, beamLight) }
    private val pearl = part(root, MeshResource.createSphere(0.0066f), pearlLight)
    private val grip = part(root, MeshResource.createSphere(0.012f), lampLight)
    private val gripRim = part(grip, MeshResource.createTorus(0.014f, 0.010f), brass)
    private val breathDust = List(12) { part(root, tinySphere, pearlLight) }
    private val pulledTail = List(15) { part(root, tinySphere, pearlLight) }
    private val bridgeTile = MeshResource.createBox(Vector3(1f,1f,1f), .08f)
    private val bridge = List(23) { part(root, bridgeTile, if(it%4==0) brass else bronze) }
    private val beads = List(23) { part(root, tinySphere, lampLight) }

    private val puppetKey = Entity().also(root::addChild)
    private val keyLight = PointLightComponent(pigment(0xffcd91), 32f, 0.59f)
    private var lastBlue: Puppet? = null
    private var lastRed: Puppet? = null
    private var lastPhase: Scene? = null
    private var previousBehind = false
    private var lastOpening = -1f
    private var lastGuard = -1f


    init {
        grip.setName(ShadowOpening.GRIP_NAME)
        grip.components.set(CollisionComponent(
            collisionShape = listOf(ShapeResource.createSphere(0.030f)),
            physicsMaterial = PhysicsMaterialResource(),
        ))
        grip.components.set(InteractableComponent())
        grip.components.set(HoverEffectComponent())
        puppetKey.components.set(keyLight)
        place(puppetKey, hidden)

        transform(gripRim).setEulerAngles(EulerAngles(90f, 0f, 0f))
        for (side in listOf(-1f, 1f)) {
            box(root, wood, StagePoint(side * 0.298f, -0.232f, -0.056f), Vector3(0.027f, 0.036f, 0.713f))
            box(root, bronze, StagePoint(side * 0.298f, -0.212f, -0.056f), Vector3(0.012f, 0.004f, 0.671f))
            box(root, wood, StagePoint(side * 0.298f, -0.292f, -0.345f), Vector3(0.035f, 0.11f, 0.037f))
        }
        box(root, wood, StagePoint(0f, -0.235f, -0.36f), Vector3(0.625f, 0.043f, 0.121f))
        box(root, black, StagePoint(0f, -0.219f, -0.36f), Vector3(0.58f, 0.009f, 0.113f))
        for (index in -7..7) {
            box(root, brass, StagePoint(index * 0.032f, -0.213f, -0.314f),
                Vector3(0.003f, 0.002f, if (index % 2 == 0) 0.017f else 0.010f))
        }
        addLamp()
    }

    fun update(frame: StageFrame, opening: Float, behind: Boolean) {
        val activeRed = frame.scene == Scene.Playing || frame.scene == Scene.Missed || frame.scene == Scene.Caught
        val pulling = frame.scene == Scene.Ready && opening > 0f
        val showKey = !behind && (pulling || frame.scene == Scene.Caught)
        val intro = frame.intro
        val finale = if (frame.scene == Scene.Caught && !behind) {
            val t = ((frame.effectTime - 0.22f) / 0.54f).coerceIn(0f, 1f)
            t * t * (3f - 2f * t)
        } else 0f
        val bluePosition = StageOptics.cutout(frame.blue)
        val redPosition = StageOptics.cutout(frame.red)
        val blueShadow = StageOptics.onScreen(frame.blue.shadow())
        val redShadow = StageOptics.onScreen(frame.red.shadow())
        val activeShadow = StageOptics.onScreen(if (activeRed) frame.red.shadow() else frame.blue.shadow())
        val aim = frame.river.aim
        val riverPearl = frame.river.boat.copy(y = frame.river.boat.y + 0.017f)
        val steering = aim.x / 0.18f
        val impact = if (frame.scene == Scene.Caught) {
            sin(frame.effectTime * 17f) * (1f - frame.effectTime / 0.65f).coerceIn(0f, 1f)
        } else 0f
        val eased = opening * opening * (3f - 2f * opening)
        val front = activeShadow.copy(
            x = activeShadow.x + (.114f + (frame.blue.x-.6f)*.24f -activeShadow.x)*eased,
            y = activeShadow.y + (-.013f + (.48f-frame.blue.y)*.14f -activeShadow.y)*eased,
            z = StageOptics.SCREEN_Z + .025f + (.166f-.08f*intro.breath)*opening,
        )
        val light = if (pulling) front else riverPearl
        place(puppetKey, if (showKey) light.copy(x = light.x - .095f, y = light.y + .13f, z = light.z + .17f) else hidden)
        toggleSculpture(bluePuppet, if (behind) 0f else if(pulling) opening else finale)
        toggleSculpture(redPuppet, 0f)
        val river = frame.river
        val bridgeActive = !behind && frame.scene == Scene.Caught && river.gate >= 2
        val span = .063f + river.reach*.119f
        val rise = .012f - river.aim.y*1.10f
        val centre = -.033f + river.aim.x*.57f
        fun crossingPoint(u:Float) = StagePoint(centre + span*u, -.168f + rise*(1f-u*u), .697f+.018f*u)
        if (bridgeActive || frame.scene!=lastPhase || behind) {
            bridge.forEachIndexed { i, tile ->
                val u=(i-11)/11f
                val at=crossingPoint(u)
                place(tile,if (bridgeActive) at else hidden)
                place(beads[i],if(bridgeActive) at.copy(y=at.y+.007f,z=at.z+.017f) else hidden)
                if(bridgeActive) {
                    transform(tile).setScaleVector(Vector3(kotlin.math.hypot(span,2f*rise*u)*.088f,.005f,.032f))
                    transform(tile).setEulerAngles(EulerAngles(0f,0f,kotlin.math.atan2(-2f*rise*u,span)*57.29578f))
                    val spark=if(i/22f<=river.crossing) 1.55f else .6f
                    transform(beads[i]).setScaleVector(Vector3(spark,spark,spark))
                }
            }
        }
        val gripPosition = when {
            frame.scene == Scene.Saved || frame.river.complete -> hidden
            behind -> hidden
            frame.scene != Scene.Caught -> front.copy(x=front.x+.021f*eased,y=front.y-.008f*eased)
            frame.effectTime >= 0.78f -> riverPearl
            else -> hidden
        }
        place(grip, gripPosition)
        val gripScale = when {
            frame.scene == Scene.Playing -> .53f
            frame.scene == Scene.Caught -> 0.85f
            pulling -> 1f - 0.28f * eased
            else -> 1f
        }
        transform(grip).setScaleVector(Vector3(gripScale, gripScale, gripScale))
        if (pulling || frame.scene == Scene.Caught || lastBlue != frame.blue || lastPhase != frame.scene ||
            lastOpening != opening || lastGuard != frame.guard || behind != previousBehind) {
            val position = if (pulling) front.copy(
                x = front.x - intro.momentum * 0.010f - 0.031f * intro.sneeze,
                y = front.y + 0.005f * sin(intro.clock * 3.4f) + 0.013f * intro.breath + 0.021f * intro.sneeze,
            ) else bluePosition.copy(
                x = bluePosition.x - 0.012f * frame.guard - 0.017f * impact +
                    (blueShadow.x - 0.092f - bluePosition.x + aim.x * 0.49f) * finale,
                y = bluePosition.y + (blueShadow.y + 0.062f - bluePosition.y - aim.y * 0.81f) * finale + 0.012f * impact,
                z = bluePosition.z + (0.585f - bluePosition.z) * finale,
            )
            val u = (river.crossing*2f-1f)*.86f
            val infant = crossingPoint(u).let {
                it.copy(x=it.x+.045f,y=it.y+.036f+.006f*sin(river.clock*9f),z=it.z+.005f)
            }
            place(bluePuppet.root, when {
                bridgeActive -> infant
                finale > 0f -> hidden
                else -> position
            })
            val size = when {
                bridgeActive -> .60f
                pulling -> 1f + .51f*eased + intro.breath*.22f
                else -> 1f
            }
            transform(bluePuppet.root).setScaleVector(Vector3(size,size,size))
            val yaw = -19f*eased - 9f*intro.look - 7f*intro.breath
            val pitch = (-1f + sin(intro.clock*3f)*2f + intro.breath*5f)*eased +
                8f*frame.guard - 6f*intro.momentum + 9f*intro.sneeze
            transform(bluePuppet.root).setEulerAngles(if(bridgeActive)
                EulerAngles(0f,-16f,-21f*u+4f*sin(river.clock*9f)) else EulerAngles(0f,yaw,pitch))
            projectRay(blueRay, blueShadow, behind && frame.scene != Scene.Ready)
            val tail = position.copy(x=position.x-.195f*size,y=position.y-(.017f+.0035f*pitch)*size,
                z=position.z+.0034f*yaw*size)
            val bite = StageOptics.onScreen(Point((108f+34f*intro.tension)/600f,.62f))
            pulledTail.forEachIndexed { index, mark ->
                val f = (index + 1f) / (pulledTail.size + 1f)
                val link = StagePoint(bite.x+(tail.x-bite.x)*f,
                    bite.y+(tail.y-bite.y)*f-.016f*sin(f*3.14f)*(1f-intro.tension),
                    bite.z+(tail.z-bite.z)*f+.007f)
                place(mark, if(pulling && !behind && !intro.played && opening>.5f) link else hidden)
            }
        }
        val blinkPhase = intro.clock % 2.8f
        val blink = if (intro.active) (1f - abs(blinkPhase - 2.1f) * 12f).coerceIn(0f, 1f) else 0f
        poseFace(bluePuppet, intro.look + steering * finale, maxOf(blink, intro.sneeze * .95f, frame.guard * .56f),
            4f + 24f * intro.breath + 32f * intro.sneeze + 14f * frame.clasp,
            8f * intro.breath - 13f * intro.sneeze + impact * 9f)
        breathDust.forEachIndexed { i, fleck ->
            val age = 1f - intro.sneeze
            val spread = i * 2.39996f
            val drift = (0.015f + (i % 4) * 0.011f) * age
            val at = front.copy(x = front.x + 0.018f + age * 0.116f + cos(spread) * drift,
                y = front.y + sin(spread) * drift - 0.055f * age * age, z = front.z + 0.018f * age)
            place(fleck, if (intro.sneeze > 0f && !behind) at else hidden)
            if (intro.sneeze > 0f) {
                val scale = (0.42f + i % 3 * 0.24f) * intro.sneeze
                transform(fleck).setScaleVector(Vector3(scale, scale, scale))
            }
        }
        val redFinalPosition = redPosition.copy(
            x = redPosition.x + (redShadow.x + 0.10f - redPosition.x + aim.x * 0.49f) * finale + 0.027f * impact,
            y = redPosition.y + (redShadow.y + 0.062f - redPosition.y - aim.y * 0.81f) * finale + 0.010f * impact,
            z = redPosition.z + (0.585f - redPosition.z) * finale,
        )
        if (frame.scene == Scene.Caught || lastRed != frame.red || lastPhase != frame.scene || behind != previousBehind) {
            place(redPuppet.root, if (activeRed && finale==0f) redFinalPosition else hidden)
            transform(redPuppet.root).setEulerAngles(EulerAngles(0f, (27f + steering * 21f) * finale, (-14f - steering * 13f) * finale))
            projectRay(redRay, redShadow, activeRed && behind)
        }
        if (activeRed) poseFace(redPuppet, -steering * finale, abs(impact) * 0.62f,
            4f + 24f * frame.proximity * (1f - frame.clasp) + abs(impact) * 21f, -16f * impact)
        previousBehind = behind
        lastBlue = frame.blue
        lastRed = frame.red
        lastPhase = frame.scene
        lastOpening = opening
        lastGuard = frame.guard
        val pearlPosition = when (frame.scene) {
            Scene.Missed -> hidden
            Scene.Caught -> when {
                frame.effectTime >= 0.78f && !behind -> hidden
                finale > 0f -> {
                    val centre = StageOptics.onScreen(frame.pearl)
                    val fall = ((frame.effectTime - 0.31f) / 0.47f).coerceIn(0f, 1f)
                    centre.copy(x = centre.x + (riverPearl.x - centre.x) * fall,
                        y = centre.y + (riverPearl.y - centre.y) * fall * fall + 0.048f * sin(fall * 3.14159f),
                        z = centre.z + (riverPearl.z - centre.z) * fall)
                }
                frame.effectTime > 0.27f -> redPosition
                else -> StageOptics.onScreen(frame.pearl)
            }
            else -> if (pulling) hidden
                else bluePosition.copy(x = bluePosition.x - 0.018f * frame.guard, y = bluePosition.y + 0.012f * frame.guard)
        }
        place(pearl, pearlPosition)
    }

    private fun addLamp() {
        val lens = part(root, MeshResource.createSphere(0.026f), lampLight)
        place(lens, emitter.copy(z = emitter.z - 0.007f))
        transform(lens).setScaleVector(Vector3(1f, 1f, 0.39f))
        for ((depth, radius, tint) in listOf(
            Triple(-0.016f, 0.038f, brass),
            Triple(-0.041f, 0.048f, bronze),
            Triple(-0.085f, 0.037f, black),
        )) {
            val cylinder = part(root, MeshResource.createCylinder(height = 0.030f, radius = radius), tint)
            place(cylinder, emitter.copy(z = emitter.z + depth))
            transform(cylinder).setEulerAngles(EulerAngles(90f, 0f, 0f))
        }
        val frame = part(root, MeshResource.createTorus(0.0335f, 0.0255f), brass)
        place(frame, emitter.copy(z = emitter.z - 0.002f))
        transform(frame).setEulerAngles(EulerAngles(90f, 0f, 0f))
        box(root, bronze, StagePoint(0f, -0.121f, -0.379f), Vector3(0.021f, 0.164f, 0.021f))
        box(root, bronze, StagePoint(0f, -0.203f, -0.379f), Vector3(0.107f, 0.012f, 0.089f))
    }

    private fun dyedHide(pigment: Int) = litFinish(pigment, 0.58f).apply { setBaseColorTexture(hide) }

    private fun sculptedFinish(rgb: Int, ambient: Int, roughness: Float) =
        litFinish(rgb, roughness).apply { setEmissiveColor(pigment(ambient)) }

    private fun puppet(tint: Material, darker: Material, inlay: Material, facing: Float): PuppetRig {
        val anchor = Entity().also(root::addChild)
        transform(anchor).setScaleVector(Vector3(facing, 1f, 1f))
        val puppet = Entity().also(anchor::addChild)
        place(part(puppet, puppetPieces.hindleg, darker), StagePoint(0f, 0f, -0.0018f))
        place(part(puppet, puppetPieces.dorsal, darker), StagePoint(0f, 0f, -0.0013f))
        part(puppet, puppetPieces.body, tint)
        part(puppet, puppetPieces.tail, darker)
        place(part(puppet, puppetPieces.belly, inlay), StagePoint(0f, 0f, 0.0015f))
        place(part(puppet, puppetPieces.foreleg, inlay), StagePoint(0f, 0f, 0.0021f))
        place(part(puppet, puppetPieces.scales, scaleGilt), StagePoint(0f, 0f, 0.0021f))
        place(part(puppet, puppetPieces.tailEtching, scaleGilt), StagePoint(0f, 0f, 0.0017f))
        val scale = StageOptics.CUTOUT_SCALE
        val neck = Entity().also(puppet::addChild)
        val head = Entity().also(neck::addChild)
        place(neck, StagePoint(-58f * scale, 0f, 0.002f))
        place(head, StagePoint(58f * scale, 0f, 0f))
        placeReliefs(head, puppetPieces.mane, listOf(darker, lacquer, if (facing > 0f) tint else oldVermilion),
            rearDepth = -0.0050f, layerGap = 0.0017f)
        placeReliefs(head, puppetPieces.antlers, listOf(rearAntler, frontAntler),
            rearDepth = -0.0056f, layerGap = 0.0031f)
        part(head, puppetPieces.head, tint)
        val jawPivot = part(head, puppetPieces.jaw, darker)
        place(jawPivot, StagePoint(jawHinge.x * scale, -jawHinge.y * scale, 0.0014f))
        place(part(head, puppetPieces.ear, inlay), StagePoint(0f, 0f, 0.0024f))
        place(part(head, puppetPieces.cheek, inlay), StagePoint(0f, 0f, 0.0021f))
        place(part(head, puppetPieces.etching, emboss), StagePoint(0f, 0f, 0.0028f))
        place(part(head, puppetPieces.whisker, antlerMetal), StagePoint(0f, 0f, 0.0029f))
        val brow = part(head, puppetPieces.brow, darker)
        place(brow, StagePoint(0f, 0f, 0.0032f))
        val eyePivot = Entity().also(head::addChild)
        place(eyePivot, StagePoint(dragonEye.x * scale, -dragonEye.y * scale, 0.0031f))
        part(eyePivot, puppetPieces.eye, eyeAmber)
        val gaze = Entity().also(eyePivot::addChild)
        val darkDot = part(gaze, pupil, black)
        place(darkDot, StagePoint(0f, 0f, 0.00085f))
        transform(darkDot).setScaleVector(Vector3(0.67f, 1.11f, 0.60f))
        val glint = part(gaze, pupil, lampLight)
        place(glint, StagePoint(-0.00035f, 0.00047f, 0.00165f))
        transform(glint).setScaleVector(Vector3(0.32f, 0.31f, 0.23f))
        val nostril = part(head, pupil, black)
        place(nostril, StagePoint(0.0015f, 0.0093f, 0.0018f))
        transform(nostril).setScaleVector(Vector3(1.25f, 0.55f, 0.34f))
        addRivet(head, jawHinge.x * scale, -jawHinge.y * scale, 0.29f)
        addRivet(puppet, -71f * scale, -31f * scale, 0.40f)
        addRivet(puppet, -186f * scale, -22f * scale, 0.37f)
        addRod(puppet, -71f * scale, -31f * scale, -0.032f, 0.145f)
        addRod(puppet, -186f * scale, -22f * scale, -0.016f, 0.126f)
        return PuppetRig(anchor, puppet, neck, jawPivot, eyePivot, gaze, brow,
            buildSculpture(anchor, facing > 0f))
    }

    private fun buildSculpture(anchor: Entity, green: Boolean): SolidRig {
        val figure = Entity().also(anchor::addChild)
        val ramp = if(green) jadeRamp else flameRamp
        val skin = enamel(ramp)
        part(figure, sculpture.body, skin)
        part(figure, sculpture.belly, ochreBelly)
        val tones = listOf(0xd7eeef, 0xffecbd, 0xe5ffed)
        sculpture.scaleCoats.forEachIndexed { index, mesh ->
            part(figure, mesh, enamel(ramp,tones[index]))
        }
        val neck = Entity().also(figure::addChild)
        place(neck, sculptPoint(-67f, 1f, 0f))
        val head = Entity().also(neck::addChild)
        place(head, sculptPoint(67f, -1f, 0f))
        part(head, sculpture.head, skin)
        part(head, sculpture.ridges, carvedRidges)
        part(head, sculpture.horns, copperHorn)
        part(head, sculpture.hornBands, brass)
        part(head, sculpture.barbels, grainEdge)
        part(figure, sculpture.fin, terracottaMane)
        part(figure, sculpture.claws, brass)
        part(head, sculpture.mane, terracottaMane)
        part(head, sculpture.maneGrain, grainEdge)
        part(head, sculpture.whiskers, ochreBelly)
        part(head, sculpture.fangs, bone)
        val pivot = DragonSculpture.jawPivot
        val jaw = Entity().also(head::addChild)
        place(jaw, sculptPoint(pivot.x, pivot.y + 1.8f, pivot.z))
        part(jaw, sculpture.jaw, skin)
        part(jaw, sculpture.mouth, palate)
        val eyes = listOf(-1f, 1f).map { side ->
            val eye = Entity().also(head::addChild)
            place(eye, sculptPoint(-42.5f, 15.9f, side * 13.6f))
            transform(eye).setEulerAngles(EulerAngles(0f, side * 8f, side * 10f))
            oval(eye, palate, Vector3(2.68f, 1.44f, .81f))
            val amber = oval(eye, iris, Vector3(1.89f, 1.06f, .83f))
            place(amber, StagePoint(.00044f, 0f, .00060f * side))
            val slit = oval(eye, black, Vector3(0.54f, 0.95f, 0.60f))
            place(slit, StagePoint(0.0006f, 0f, 0.0021f * side))
            val glint = oval(eye, lampLight, Vector3(0.18f, 0.22f, 0.21f))
            place(glint, StagePoint(0.0008f, 0.0005f, 0.00265f * side))
            val nostril = oval(head, black, Vector3(1.65f, 0.92f, 0.58f))
            place(nostril, sculptPoint(0.3f, 12.3f, side * 8.1f))
            transform(nostril).setEulerAngles(EulerAngles(0f, side * 33f, -16f))
            eye
        }
        place(figure, hidden)
        return SolidRig(figure, neck, jaw, eyes)
    }

    private fun oval(parent: Entity, material: Material, size: Vector3) = part(parent, pupil, material).also {
        transform(it).setScaleVector(size)
    }

    private fun sculptPoint(x: Float, y: Float, z: Float): StagePoint {
        val scale = StageOptics.CUTOUT_SCALE
        return StagePoint(x * scale, y * scale, z * scale)
    }

    private fun toggleSculpture(puppet: PuppetRig, emergence: Float) {
        val solid = emergence > 0.43f
        if (puppet.solid != solid) {
            puppet.solid = solid
            val visible = StagePoint(0f, 0f, 0f)
            place(puppet.paper, if (solid) hidden else visible)
            place(puppet.model.figure, if (solid) visible else hidden)
        }
        if (solid) {
            val release = ((emergence - .43f) / .40f).coerceIn(0f, 1f)
            val thickness = .40f + .60f * release * release * (3f - 2f * release)
            transform(puppet.model.figure).setScaleVector(Vector3(1f, 1f, thickness))
        }
    }

    private fun placeReliefs(
        head: Entity, reliefs: List<LeatherCutout.Relief>, finishes: List<Material>, rearDepth: Float, layerGap: Float,
    ) {
        reliefs.forEachIndexed { index, relief ->
            val depth = rearDepth + index * layerGap
            place(part(head, relief.plate, finishes[index]), StagePoint(0f, 0f, depth))
            place(part(head, relief.ruling, incisions), StagePoint(0f, 0f, depth + relief.surface))
        }
    }

    private fun poseFace(puppet: PuppetRig, look: Float, blink: Float, jaw: Float, tilt: Float) {
        if (puppet.solid) {
            val model = puppet.model
            transform(model.neck).setEulerAngles(EulerAngles(0f, 12f * look, tilt * 0.8f))
            transform(model.jaw).setEulerAngles(EulerAngles(0f, 0f, -(jaw - 4f) * 0.80f))
            for (eye in model.eyes) {
                transform(eye).setScaleVector(Vector3(1f, (1f - 0.92f * blink).coerceAtLeast(.08f), 1f))
            }
            return
        }
        transform(puppet.neck).setEulerAngles(EulerAngles(0f, 7f * look, tilt))
        transform(puppet.jaw).setEulerAngles(EulerAngles(0f, 0f, -jaw))
        transform(puppet.eye).setScaleVector(Vector3(1f, (1f - 0.92f * blink).coerceAtLeast(.08f), 1f))
        place(puppet.gaze, StagePoint(0.0008f + 0.0012f * look.coerceIn(-1f, 1f), 0f, 0f))
        place(puppet.brow, StagePoint(0f, -0.0011f * blink, 0.0032f))
    }

    private data class PuppetRig(val root: Entity, val paper: Entity, val neck: Entity, val jaw: Entity,
        val eye: Entity, val gaze: Entity, val brow: Entity, val model: SolidRig, var solid: Boolean = false)

    private data class SolidRig(val figure: Entity, val neck: Entity, val jaw: Entity, val eyes: List<Entity>)

    private fun addRivet(puppet: Entity, x: Float, y: Float, size: Float) {
        val rivet = part(puppet, pin, brass)
        place(rivet, StagePoint(x, y, 0.0024f))
        transform(rivet).setScaleVector(Vector3(size, 0.39f, size))
        transform(rivet).setEulerAngles(EulerAngles(90f, 0f, 0f))
    }

    private fun addRod(puppet: Entity, x: Float, y: Float, offset: Float, length: Float) {
        val rod = part(puppet, MeshResource.createCylinder(height = length, radius = 0.00125f), wood)
        place(rod, StagePoint(x + offset / 2f, y - length / 2f + 0.003f, -0.003f))
        transform(rod).setEulerAngles(EulerAngles(0f, 0f, if (offset < -0.02f) -12f else -7f))
        box(puppet, black, StagePoint(x + offset, y - length, -0.003f), Vector3(0.0048f, 0.017f, 0.0048f))
    }

    private fun projectRay(marks: List<Entity>, screen: StagePoint, visible: Boolean) {
        marks.forEachIndexed { index, point ->
            val f = (index + 1f) / (marks.size + 2f)
            val position = StagePoint(screen.x * f, screen.y * f, emitter.z + (screen.z - emitter.z) * f)
            place(point, if (visible) position else hidden)
        }
    }

    private fun box(parent: Entity, material: Material, position: StagePoint, scale: Vector3) {
        val box = part(parent, timber, material)
        place(box, position)
        transform(box).setScaleVector(scale)
    }

    private fun part(parent: Entity, mesh: MeshResource, material: Material): Entity =
        Entity().also { entity ->
            entity.components.set(ModelComponent(mesh, material))
            parent.addChild(entity)
        }

    private fun place(entity: Entity, position: StagePoint) {
        transform(entity).setPosition(Vector3(position.x, position.y, position.z))
    }

    private fun transform(entity: Entity) = checkNotNull(entity.components[TransformComponent::class.java])

    private companion object {
        val hidden = StagePoint(0f, -4f, 0f)
    }
}
