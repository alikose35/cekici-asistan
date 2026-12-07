package io.github.alikose35.cekiciasistan.core

enum class LogType { INCOMING, MISSED, REJECTED, OUTGOING, BLOCKED, OTHER }

/** Arama kaydından okunan tek satır. [numberAllowed] false ise numara gizlidir. */
data class CallLogEntry(
    val id: Long,
    val rawNumber: String?,
    val type: LogType,
    val timeMs: Long,
    val numberAllowed: Boolean,
)

/** `CallLog.Calls.TYPE` değerlerini eşler (1 gelen, 2 giden, 3 cevapsız, 5 reddedilen, 6 engellenen). */
fun mapCallLogType(type: Int): LogType = when (type) {
    1 -> LogType.INCOMING
    2 -> LogType.OUTGOING
    3 -> LogType.MISSED
    5 -> LogType.REJECTED
    6 -> LogType.BLOCKED
    else -> LogType.OTHER
}

/**
 * Bu arama için popup gösterilecek mi? Gösterilecekse bekleyen listeye eklenecek kaydı döner.
 * Sadece cevaplanan (konuşulan) aramalar sorulur: cevapsız ve reddedilen aramalar Ali'nin kararıyla (2026-12-08)
 * hiç tepki almaz, çünkü herkes çekici için aramaz.
 * [isContact] null ise rehber okunamamıştır; arkadaşlara popup çıkmaması için kişi sayılır.
 */
fun decidePopup(entry: CallLogEntry, isContact: Boolean?, state: AppState, nowMs: Long): PendingCall? {
    if (!state.popupEnabled) return null
    if (entry.type != LogType.INCOMING) return null
    val kind = CallKind.ANSWERED
    if (!entry.numberAllowed) return null
    val number = PhoneNumbers.normalize(entry.rawNumber) ?: return null
    if (!PhoneNumbers.isTurkishMobile(number)) return null
    if (nowMs - entry.timeMs > PENDING_TTL_MS) return null
    if (isContact != false && !state.testMode) return null
    if (number in state.ignored) return null
    val lastMessaged = state.lastMessagedAt[number]
    if (lastMessaged != null && nowMs - lastMessaged < REPEAT_SUPPRESS_MS) return null
    return PendingCall(number, kind, entry.timeMs)
}

/**
 * [lastHandledId]'den sonraki kayıtları id sırasıyla ve yeni imleci döner.
 * İlk çalıştırmada (imleç < 0) geçmiş kayıtlar işlenmez, sadece imleç en son kayda taşınır.
 * Arama kaydındaki en büyük id imleçten küçükse kayıt sıfırlanmış/taşınmıştır (yeni telefon, silinen kayıt deposu):
 * imleç geri çekilir, yoksa yeni aramalar hiç görülmezdi. Boş kayıt bilgi vermez, imleç korunur.
 */
fun selectNewEntries(lastHandledId: Long, entries: List<CallLogEntry>): Pair<List<CallLogEntry>, Long> {
    val maxId = entries.maxOfOrNull { it.id }
    if (lastHandledId < 0) return Pair(emptyList(), maxId ?: 0L)
    if (maxId != null && maxId < lastHandledId) return Pair(emptyList(), maxId)
    val fresh = entries.filter { it.id > lastHandledId }.sortedBy { it.id }
    return Pair(fresh, maxOf(lastHandledId, maxId ?: lastHandledId))
}

/**
 * Popup sadece arama yokken, ekran açık ve kilit açıkken gösterilir. "Diğer uygulamaların üzerinde göster" izni yoksa
 * Android popup'ı sessizce engeller; o zaman hiç denenmez, sesli bildirim kalır. Popup anahtarı kapalıysa da açılmaz.
 */
fun canShowPopupNow(
    callIdle: Boolean,
    keyguardLocked: Boolean,
    screenOn: Boolean,
    hasPending: Boolean,
    overlayAllowed: Boolean,
    popupEnabled: Boolean,
): Boolean = callIdle && !keyguardLocked && screenOn && hasPending && overlayAllowed && popupEnabled

/** `AudioManager` modları: 1 çalıyor, 2 GSM araması, 3 internet araması (WhatsApp vb.), 4 arama süzme, 5-6 yönlendirme. */
private val CALL_AUDIO_MODES = setOf(1, 2, 3, 4, 5, 6)

/**
 * Şu an bir görüşme var mı? Telefon durumu izni yoksa emin olunamaz; popup bir aramanın üstüne çıkmasın diye
 * "arama var" sayılır (sadece bildirim kalır). İzin olsa da WhatsApp gibi internet aramaları ses modundan anlaşılır.
 */
fun callActive(phoneStateGranted: Boolean, telecomInCall: Boolean, audioMode: Int): Boolean =
    !phoneStateGranted || telecomInCall || audioMode in CALL_AUDIO_MODES

/**
 * Bekleyen arama bildirimi ses çıkarsın mı? [announced] daha önce sesle ya da ekrandaki popup'la Ali'ye duyurulmuş
 * numaralardır. Sessiz güncelleme (popup açılmaya çalışılırken) numarayı duyurulmuş saymaz; popup gerçekten
 * görünmezse sonraki sesli güncelleme çalar. Dönüş: (ses çıksın mı, yeni duyurulmuş küme).
 */
fun notificationRing(pending: Set<String>, announced: Set<String>, alert: Boolean): Pair<Boolean, Set<String>> {
    val still = announced intersect pending
    val ring = alert && (pending - still).isNotEmpty()
    return ring to (if (ring) pending else still)
}
