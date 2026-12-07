package io.github.alikose35.cekiciasistan.core

import kotlinx.serialization.Serializable

/** Aynı numaraya mesaj atıldıktan sonra popup'ın tekrar çıkmadığı süre. */
const val REPEAT_SUPPRESS_MS = 3L * 24 * 60 * 60 * 1000

/** Bekleyen bir aramanın listede kalma süresi. */
const val PENDING_TTL_MS = 24L * 60 * 60 * 1000

@Serializable
enum class CallKind { ANSWERED, MISSED, REJECTED }

/** Popup bekleyen arama. [number] normalize edilmiş biçimdedir. */
@Serializable
data class PendingCall(val number: String, val kind: CallKind, val timeMs: Long)

@Serializable
data class MessageTemplate(val id: String, val title: String, val body: String)

val DEFAULT_TEMPLATES: List<MessageTemplate> = listOf(
    MessageTemplate(
        id = "konum",
        title = "Konum iste",
        body = "Merhaba, motor taşıma için aradığınız için teşekkürler. Motorun bulunduğu konumu buradan WhatsApp ile paylaşabilir misiniz? (📎 → Konum → Mevcut konumu gönder)",
    ),
    MessageTemplate(
        id = "bilgi",
        title = "Bilgi iste",
        body = "Merhaba, motorunuzun marka/modelini ve nereye götürüleceğini yazabilir misiniz? Size hemen fiyat bilgisi vereyim.",
    ),
)

/**
 * Bildirimdeki şablon tuşunun şablonu. Tuş eski kalmış olabilir (şablon sonradan silindi):
 * o zaman null döner ve başka bir şablonun mesajı gönderilmez.
 */
fun directSendTemplate(templates: List<MessageTemplate>, id: String): MessageTemplate? = templates.firstOrNull { it.id == id }

/**
 * Uygulamanın telefonda saklanan tüm durumu. Yeni alan eklenirse mutlaka varsayılan değer verilmeli:
 * eski sürümden güncellenen telefonlarda ayarlar böylece korunur.
 */
@Serializable
data class AppState(
    val popupEnabled: Boolean = true,
    val testMode: Boolean = false,
    val templates: List<MessageTemplate> = DEFAULT_TEMPLATES,
    val ignored: Set<String> = emptySet(),
    val lastMessagedAt: Map<String, Long> = emptyMap(),
    val pending: List<PendingCall> = emptyList(),
    val whatsappPackage: String? = null,
    val lastHandledCallId: Long = -1L,
)
