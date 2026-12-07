package io.github.alikose35.cekiciasistan.data

import androidx.datastore.core.Serializer
import io.github.alikose35.cekiciasistan.core.AppState
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

/** [AppState]'i JSON olarak saklar. Bilinmeyen alanlar yok sayılır, eksik alanlar varsayılanı alır. */
object AppStateSerializer : Serializer<AppState> {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: AppState = AppState()

    override suspend fun readFrom(input: InputStream): AppState =
        try {
            json.decodeFromString(AppState.serializer(), input.readBytes().decodeToString())
        } catch (e: Exception) {
            defaultValue
        }

    override suspend fun writeTo(t: AppState, output: OutputStream) {
        output.write(json.encodeToString(AppState.serializer(), t).encodeToByteArray())
    }
}
