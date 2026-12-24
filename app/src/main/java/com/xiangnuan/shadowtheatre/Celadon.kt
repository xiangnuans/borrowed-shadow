package com.xiangnuan.shadowtheatre

import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import kotlin.math.*

/** Millimetre section of the foot, fluted belly, turned lip and inside wall.
 * The foot sits on the same 74 mm datum as the claws. */
internal object Celadon {
    val profile=listOf(0 to -74,34 to -74,38 to -73,38 to -68,36 to -65,
        45 to -62,54 to -55,62 to -46,69 to -34,74 to -22,78 to -10,
        82 to -2,82 to 0,80 to 1,78 to 0,74 to -9,0 to -10)
    fun mesh(liquid:Boolean):MeshResource {
        val section=if(liquid)listOf(75 to -6,0 to -6) else profile
        val verts=ArrayList<Vector3>()
        val normals=ArrayList<Vector3>()
        val uv=ArrayList<Vector2>()
        val faces=ArrayList<Int>()
        val sides=96
        section.forEachIndexed { j,(radius,h) ->
            val before=section[max(0,j-1)]
            val after=section[min(j+1,section.lastIndex)]
            val dr=(after.first-before.first).toFloat()
            val dy=(after.second-before.second).toFloat()
            val len=hypot(dr,dy)
            for(i in 0..sides){
                val u=i.toFloat()/sides
                val a=u*2f*PI.toFloat()
                val x=cos(a);val z=sin(a)
                val flute=if(!liquid && j in 5..10) .83f*sin((j-4)*PI.toFloat()/7)*cos(12*a) else 0f
                val r=(radius+flute)*.001f
                verts.add(Vector3(x*r,h*.001f,z*r))
                normals.add(Vector3(x*dy/len,-dr/len,z*dy/len))
                uv.add(if(liquid)Vector2(.5f+x*r/.15f,.5f+z*r/.15f)
                       else Vector2(u,((h+74)/75f).coerceIn(.003f,.997f)))
                if(j>0 && i>0){
                    val n=verts.lastIndex
                    val k=n-sides-1
                    faces.addAll(listOf(k-1,n-1,k,k,n-1,n))
                }
            }
        }
        return MeshResource.createWithMeshModel(MeshModel(verts,faces,normals,uv0=uv),
            name=if(liquid)"tea-surface" else "celadon-lotus")
    }
}
