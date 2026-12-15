package com.xiangnuan.shadowtheatre

import kotlin.math.*

/** Pose in metres. The toes, not the neck, are the pivot while the dragon
 * watches the player's hand. Both the rehearsal and the headset use this. */
internal data class OpeningStance(
    val x:Float,val y:Float,val z:Float,val pitch:Float,val yaw:Float,val scale:Float,
    val contact:Float,val shadeX:Float,val shadeZ:Float
) {
    companion object {
        private fun ease(t:Float)=t.coerceIn(0f,1f).let{it*it*(3-2*it)}
        // Centre claw in Blender, converted to Y-up at the 94 mm actor scale.
        private const val X=-.91423f*.094f
        private const val Y=-3f*.094f
        private const val Z=.49273f*.094f
        private const val RAD=(PI/180).toFloat()
        val toeX=-.163f+cos(-5*RAD)*X+sin(-5*RAD)*Z
        val toeZ=-.044f-sin(-5*RAD)*X+cos(-5*RAD)*Z

        fun at(r:CanalRun):OpeningStance {
            val u=r.beat.pose(r)-ButterflyBeat.START
            val exit=if(r.act==Act.CROSS)ease(r.age/1.15f) else 0f
            val steal=if(r.act==Act.STOLEN)ease(r.age/.42f) else 0f
            val recoil=if(r.act==Act.TEA)1-ease(r.age/.55f) else 0f
            val grip=1-ease((u-4.055f)/.235f)+ease((u-5.52f)/.42f)
            // The first captured frame rounds just below 6.25 after subtraction.
            // Use the actual game branch to avoid a one-frame contact flash.
            val caught=r.act>=Act.STOLEN
            val locked=if(caught)0f else grip
            val pitch=r.beat.pitch*(1-.42f*locked)
            val yaw=-5-r.beat.yaw
            val h=yaw*RAD
            val a=pitch*RAD
            val side=cos(h)*X+sin(h)*Z
            val dx=toeX-(cos(a)*side-sin(a)*Y)+.163f
            val dy=Y-(sin(a)*side+cos(a)*Y)
            val dz=toeZ-(-sin(h)*X+cos(h)*Z)+.044f
            val crouch=ease((u-3.06f)/.81f)*(1-ease((u-4.03f)/.22f))
            val after=if(caught)u-6.25f else u-4.55f
            val lunge=ease((u-4.06f)/.27f)*(1-ease((after-.015f)/.265f))
            val x=-.163f+dx*locked+.024f*steal-1.47f*exit
            val z=-.044f+dz*locked-.53f*exit
            return OpeningStance(x,.074f+dy*locked+.036f*steal+.012f*recoil-.17f*exit,
                z,pitch,yaw,.094f-.024f*exit,locked,
                x-.109f-.036f*crouch+.058f*lunge,z-.016f+.025f*lunge)
        }
    }
}
