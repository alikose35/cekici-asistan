package io.github.alikose35.cekiciasistan

import android.app.Application
import io.github.alikose35.cekiciasistan.notify.Channels

const val LOG_TAG = "CekiciAsistan"

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Channels.createAll(this)
    }
}
