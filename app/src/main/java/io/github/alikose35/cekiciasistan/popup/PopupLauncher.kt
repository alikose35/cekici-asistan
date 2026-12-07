package io.github.alikose35.cekiciasistan.popup

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.appScope
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.canShowPopupNow
import io.github.alikose35.cekiciasistan.data.appStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object PopupLauncher {
    /** Popup sadece yeni bekleyen arama eklenince veya kilit açılınca açılır; başka zaman sadece bildirim güncellenir. */
    @Volatile private var due = false

    /** Popup bu süre içinde ekranda görünmezse (Android engellediyse) bildirim sesli çalar. */
    private const val CONFIRM_MS = 3_000L

    fun markDue() {
        due = true
    }

    fun refresh(context: Context, state: AppState, callIdle: Boolean) {
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        val show = due && canShowPopupNow(
            callIdle = callIdle,
            keyguardLocked = keyguard.isKeyguardLocked,
            screenOn = power.isInteractive,
            hasPending = state.pending.isNotEmpty(),
            overlayAllowed = Settings.canDrawOverlays(context),
            popupEnabled = state.popupEnabled,
        )
        Log.i(LOG_TAG, "refresh bekleyen=${state.pending.size} aramaYok=$callIdle sırada=$due göster=$show")
        PendingNotifier.update(context, state, alert = !show)
        if (!show) return
        due = false
        try {
            context.startActivity(PopupActivity.intent(context))
        } catch (e: Exception) {
            Log.w(LOG_TAG, "popup açılamadı", e)
        }
        // Android arka plandan açılışı engellerse hata vermez. Popup görünürse numaraları "duyuruldu" işaretler ve
        // bu güncelleme sessiz kalır; görünmezse bildirim sesli çalar.
        val app = context.applicationContext
        appScope.launch {
            delay(CONFIRM_MS)
            PendingNotifier.update(app, app.appStore.data.first(), alert = true)
        }
    }
}
