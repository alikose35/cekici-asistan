package io.github.alikose35.cekiciasistan.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Telefon açılınca ve uygulama güncellenince servisi yeniden başlatır. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            CallWatcherService.start(context)
        }
    }
}
