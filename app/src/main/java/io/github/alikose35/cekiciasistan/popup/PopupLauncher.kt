package io.github.alikose35.cekiciasistan.popup

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import android.util.Log
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.canShowPopupNow

object PopupLauncher {
    /** Popup sadece yeni bekleyen arama eklenince veya kilit açılınca açılır; başka zaman sadece bildirim güncellenir. */
    @Volatile private var due = false

    fun markDue() {
        due = true
    }

    fun refresh(context: Context, state: AppState, callIdle: Boolean) {
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        val show = due && canShowPopupNow(callIdle, keyguard.isKeyguardLocked, power.isInteractive, state.pending.isNotEmpty())
        Log.i(LOG_TAG, "refresh bekleyen=${state.pending.size} aramaYok=$callIdle sırada=$due göster=$show")
        PendingNotifier.update(context, state, alert = !show)
        if (!show) return
        due = false
        try {
            context.startActivity(PopupActivity.intent(context))
        } catch (e: Exception) {
            Log.w(LOG_TAG, "popup açılamadı, bildirim duruyor", e)
            PendingNotifier.update(context, state, alert = true)
        }
    }
}
