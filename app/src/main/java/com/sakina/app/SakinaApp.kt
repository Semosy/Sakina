package com.sakina.app

import android.app.Application
import com.sakina.app.audio.SoundEngine
import com.sakina.app.data.Prefs

class SakinaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.load(this)
        SoundEngine.init(this)
    }
}
