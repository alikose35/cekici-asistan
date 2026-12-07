package io.github.alikose35.cekiciasistan

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import io.github.alikose35.cekiciasistan.notify.Channels
import io.github.alikose35.cekiciasistan.update.UpdateWorker

const val LOG_TAG = "CekiciAsistan"

/** Ekran kapansa da yarıda kalmaması gereken kısa işler (durum yazma) için uygulama ömrü boyunca yaşayan kapsam. */
val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Channels.createAll(this)
        UpdateWorker.schedule(this)
    }
}
