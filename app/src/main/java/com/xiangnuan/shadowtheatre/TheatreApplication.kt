package com.xiangnuan.shadowtheatre

import android.app.Application
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultStage
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.launch
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

class LaunchActivity : SpatialLaunchActivity()

class TheatreApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::theatre)
    }
}

private fun theatre(scope: SpatialAppScope) = with(scope) {
    DefaultStage {
        PicoTheme { TheatreStage() }
    }
}
