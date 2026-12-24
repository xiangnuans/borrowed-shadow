package com.xiangnuan.shadowtheatre

import android.os.SystemClock
import android.util.Log
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

// Never use latestData before start: it can be the identity, not a headset pose.
private suspend fun sampleSeat(): StageSeat? {
    val tracker = HMDTrackingProvider()
    val window = SeatWindow()
    return try {
        tracker.start()
        withTimeoutOrNull(3200L) {
            tracker.dataFlow.mapNotNull { data ->
                val p = data.hmdPose.position
                val q = data.hmdPose.rotation
                val seat = if (!q.isFinite() || q.length() !in .90f..1.10f) null else {
                    val f = q.rotateVector(Vector3(0f, 0f, -1f))
                    if (hypot(f.x, f.z) < .20f) {
                        val right = q.rotateVector(Vector3(1f, 0f, 0f))
                        StageSeat.fromHead(p.x, p.y, p.z, right.z, -right.x)
                    } else StageSeat.fromHead(p.x, p.y, p.z, f.x, f.z)
                }
                window.observe(seat, SystemClock.elapsedRealtime())
            }.first()
        }
    } finally {
        tracker.stop()
    }
}

internal suspend fun audienceSeat(): StageSeat {
    var attempts = 0
    while (true) {
        val result = try {
            sampleSeat()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            if (attempts == 0) Log.w("Canal", "Tracking not ready", error)
            null
        }
        if (result != null) return result
        if (attempts++ == 0) Log.w("Canal", "Waiting for stable tracking")
        delay(300L)
    }
}
