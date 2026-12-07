package io.github.alikose35.cekiciasistan.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import io.github.alikose35.cekiciasistan.core.AppState

/** Uygulamanın tek durum deposu (süreç başına tek örnek). */
val Context.appStore: DataStore<AppState> by dataStore(fileName = "app_state.json", serializer = AppStateSerializer)

suspend fun DataStore<AppState>.edit(f: (AppState) -> AppState): AppState = updateData { f(it) }
