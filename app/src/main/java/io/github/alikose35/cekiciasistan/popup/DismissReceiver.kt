package io.github.alikose35.cekiciasistan.popup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.alikose35.cekiciasistan.appScope
import io.github.alikose35.cekiciasistan.core.removePending
import io.github.alikose35.cekiciasistan.data.appStore
import io.github.alikose35.cekiciasistan.data.edit
import kotlinx.coroutines.launch

/** Bildirimdeki "Kapat": numarayı bekleyen listeden çıkarır. */
class DismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val number = intent.getStringExtra(EXTRA_NUMBER) ?: return
        val result = goAsync()
        appScope.launch {
            try {
                val state = context.appStore.edit { it.removePending(number) }
                PendingNotifier.update(context, state, alert = false)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        const val EXTRA_NUMBER = "number"
    }
}
