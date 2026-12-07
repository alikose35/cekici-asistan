package io.github.alikose35.cekiciasistan

import android.app.Application
import io.github.alikose35.cekiciasistan.notify.Channels

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Channels.createAll(this)
    }
}
