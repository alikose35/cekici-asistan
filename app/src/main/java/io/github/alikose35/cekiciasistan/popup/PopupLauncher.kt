package io.github.alikose35.cekiciasistan.popup

import android.content.Context
import android.util.Log
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.core.AppState

object PopupLauncher {
    /** Bekleyen aramalara göre bildirimi günceller ve uygunsa popup'ı açar. (Task 7'de doldurulacak.) */
    fun refresh(context: Context, state: AppState, callIdle: Boolean) {
        Log.i(LOG_TAG, "refresh bekleyen=${state.pending.size} aramaYok=$callIdle")
    }
}
