package com.biggates.mediaplayer

import android.app.Application
import com.biggates.mediaplayer.player.PlatformMediaPlayer

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        PlatformMediaPlayer.init(this)
    }
}
