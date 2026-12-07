package io.github.alikose35.cekiciasistan.data

import io.github.alikose35.cekiciasistan.A
import io.github.alikose35.cekiciasistan.B
import io.github.alikose35.cekiciasistan.C
import io.github.alikose35.cekiciasistan.NOW
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.CallKind
import io.github.alikose35.cekiciasistan.core.DEFAULT_TEMPLATES
import io.github.alikose35.cekiciasistan.core.PendingCall
import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

class AppStateSerializerTest {
    private fun read(s: String) = runBlocking { AppStateSerializer.readFrom(s.byteInputStream()) }

    @Test fun roundTrip() {
        val st = AppState(
            popupEnabled = false, testMode = true, ignored = setOf(A), lastMessagedAt = mapOf(B to NOW),
            pending = listOf(PendingCall(C, CallKind.REJECTED, NOW)), whatsappPackage = "com.whatsapp", lastHandledCallId = 42,
        )
        val out = ByteArrayOutputStream()
        runBlocking { AppStateSerializer.writeTo(st, out) }
        assertEquals(st, read(out.toString(Charsets.UTF_8)))
    }

    @Test fun missingFieldsUseDefaults() = assertEquals(AppState(testMode = true), read("""{"testMode":true}"""))
    @Test fun unknownKeysIgnored() = assertEquals(AppState(popupEnabled = false), read("""{"popupEnabled":false,"futureField":1}"""))
    // Bozuk dosya: DataStore'un bozulma işleyicisi varsayılanla değiştirir (Store.kt).
    @Test fun corruptIsReportedAsCorruption() {
        assertThrows(CorruptionException::class.java) { read("not json") }
    }

    // Geçici okuma hatası "boş dosya" sayılmamalı; yoksa sonraki yazma gerçek şablonları ezerdi.
    @Test fun readErrorIsNotTreatedAsEmpty() {
        val failing = object : InputStream() {
            override fun read(): Int = throw IOException("disk okunamadı")
        }
        assertThrows(IOException::class.java) { runBlocking { AppStateSerializer.readFrom(failing) } }
    }

    @Test fun defaultTemplateCopyKonum() = assertEquals(
        "Merhaba, motor taşıma için aradığınız için teşekkürler. Motorun bulunduğu konumu buradan WhatsApp ile paylaşabilir misiniz? (📎 → Konum → Mevcut konumu gönder)",
        DEFAULT_TEMPLATES[0].body,
    )

    @Test fun defaultTemplateCopyBilgi() = assertEquals(
        "Merhaba, motorunuzun marka/modelini ve nereye götürüleceğini yazabilir misiniz? Size hemen fiyat bilgisi vereyim.",
        DEFAULT_TEMPLATES[1].body,
    )
}
