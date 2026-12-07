package io.github.alikose35.cekiciasistan

import android.app.Application
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import io.github.alikose35.cekiciasistan.core.guardedScope
import io.github.alikose35.cekiciasistan.notify.Channels
import io.github.alikose35.cekiciasistan.update.UpdateWorker

const val LOG_TAG = "CekiciAsistan"

/** Ekran kapansa da yarıda kalmaması gereken kısa işler (durum yazma) için uygulama ömrü boyunca yaşayan kapsam. */
val appScope: CoroutineScope = guardedScope(Dispatchers.Default) { Log.e(LOG_TAG, "arka plan işi hata verdi", it) }

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Channels.createAll(this)
        UpdateWorker.schedule(this)
    }
}
