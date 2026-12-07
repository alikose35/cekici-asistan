package io.github.alikose35.cekiciasistan.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.core.AppState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.io.IOException

/** Uygulamanın tek durum deposu (süreç başına tek örnek). Dosya bozulmuşsa varsayılan ayarlarla yeniden başlar. */
val Context.appStore: DataStore<AppState> by dataStore(
    fileName = "app_state.json",
    serializer = AppStateSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { AppState() },
)

/** Ekranlar için: dosya okunamazsa çökmek yerine boş kalır (null), uygulama yeniden açılınca tekrar denenir. */
fun DataStore<AppState>.uiState(): Flow<AppState?> = data.catch<AppState?> { e ->
    if (e !is IOException) throw e
    Log.e(LOG_TAG, "ayarlar okunamadı", e)
    emit(null)
}

suspend fun DataStore<AppState>.edit(f: (AppState) -> AppState): AppState = updateData { f(it) }
