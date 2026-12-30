package com.flick.flickwave

import android.app.Application
import com.flick.flickwave.debug.CrashReporter
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FlickWaveApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            CrashReporter.install(this)
        }
    }
}
