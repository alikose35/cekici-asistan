package io.github.alikose35.cekiciasistan.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import io.github.alikose35.cekiciasistan.core.AppState
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

/**
 * [AppState]'i JSON olarak saklar. Bilinmeyen alanlar yok sayılır, eksik alanlar varsayılanı alır.
 *
 * Bozuk dosya [CorruptionException] verir; deponun bozulma işleyicisi onu varsayılanla değiştirir (Store.kt).
 * Okuma hatası (IOException) ise olduğu gibi yukarı çıkar: "boş ayar" sayılsaydı sonraki yazma
 * Ali'nin şablonlarını ve listelerini varsayılanlarla ezerdi.
 */
object AppStateSerializer : Serializer<AppState> {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: AppState = AppState()

    override suspend fun readFrom(input: InputStream): AppState {
        val text = input.readBytes().decodeToString()
        return try {
            json.decodeFromString(AppState.serializer(), text)
        } catch (e: IllegalArgumentException) { // SerializationException de bunun alt türü
            throw CorruptionException("app_state.json okunamadı", e)
        }
    }

    override suspend fun writeTo(t: AppState, output: OutputStream) {
        output.write(json.encodeToString(AppState.serializer(), t).encodeToByteArray())
    }
}
